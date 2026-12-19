// Student experience: dashboard, drives with eligibility verdicts, applications, profile.
import { api } from './api.js';
import {
  esc, toast, openModal, fieldHtml, formModal, confirmDialog, statusBadge, fmtDate, fmtDateTime, fmtLpa, deadlineInfo,
  debounce, loadingHtml, emptyHtml, STATUSES, STATUS_LABEL, withBusy,
} from './ui.js';

const stat = (label, value, sub = '', cls = '') =>
  `<div class="card stat ${cls}"><div class="label">${esc(label)}</div><div class="value num">${esc(value)}</div>${sub ? `<div class="sub">${esc(sub)}</div>` : ''}</div>`;

/** One drive with the student's personal verdict. The verdict comes from the server's eligibility engine. */
function driveCard(v) {
  const d = v.drive;
  const dl = deadlineInfo(d.deadline);
  let strip;
  if (v.applied) {
    strip = `<div class="verdict-strip done"><strong>You have applied</strong>Current status: ${statusBadge(v.applicationStatus)}</div>`;
  } else if (v.eligible) {
    strip = `<div class="verdict-strip ok"><strong>You are eligible</strong>You meet every requirement for this drive.${v.skillMatchPercent !== null && v.skillMatchPercent !== undefined ? ` Skills match: ${v.skillMatchPercent}%.` : ''}</div>`;
  } else {
    strip = `<div class="verdict-strip no"><strong>Not eligible</strong><ul>${v.reasons.map((r) => `<li>${esc(r)}</li>`).join('')}</ul></div>`;
  }
  const action = !v.applied && v.eligible
    ? `<button class="btn sm" data-apply="${d.id}">Apply now</button>`
    : '';
  return `<article class="card drive">
    <div class="drive-top">
      <div class="company">${esc(d.companyName)}</div>
      <h3>${esc(d.jobRole)}</h3>
      <div class="chips">
        <span class="chip pay">${fmtLpa(d.packageLpa)}</span>
        <span class="chip">Min CGPA ${d.minCgpa.toFixed(2)}</span>
        <span class="chip">Max backlogs ${d.maxBacklogs}</span>
        <span class="chip">${esc(d.eligibleBranches === 'ALL' ? 'All branches' : d.eligibleBranches.split(',').join(', '))}</span>
        ${d.graduationYear ? `<span class="chip">Batch ${d.graduationYear}</span>` : ''}
      </div>
    </div>
    ${d.description ? `<p class="drive-desc">${esc(d.description)}</p>` : ''}
    ${d.requiredSkills ? `<p class="drive-desc muted">Skills: ${esc(d.requiredSkills)}</p>` : ''}
    ${strip}
    <div class="drive-foot"><span class="deadline ${dl.cls}">${esc(dl.text)}</span>${action}</div>
  </article>`;
}

async function applyTo(drive, reload) {
  const ok = await confirmDialog({
    title: `Apply to ${drive.companyName}?`,
    message: `You are applying for ${drive.jobRole}. You cannot apply to the same drive twice.`,
    confirmText: 'Submit application',
  });
  if (!ok) return;
  try {
    await api.post(`/api/student/drives/${drive.id}/apply`);
    toast('Application submitted');
  } catch (err) {
    toast(err.message, 'error');
  }
  reload();
}

// ------------------------------------------------------------- dashboard

async function dashboard(view, user) {
  view.innerHTML = loadingHtml('Loading your dashboard');
  const d = await api.get('/api/student/dashboard');
  const p = d.profile;
  const total = Math.max(d.appliedCount, 1);
  const bars = STATUSES.map((s) => {
    const count = d.statusCounts[s] || 0;
    return `<div class="bar-row"><div class="bar-top"><span>${esc(STATUS_LABEL[s])}</span><strong class="num">${count}</strong></div>
      <div class="bar"><span class="s-${s}" style="width:${(count * 100) / total}%"></span></div></div>`;
  }).join('');

  const recommended = d.recommendedDrives.length
    ? `<div class="drive-list">${d.recommendedDrives.map(driveCard).join('')}</div>`
    : `<div class="card">${emptyHtml('No open drives to apply to', 'Drives you are eligible for and have not applied to will show up here.')}</div>`;
  const recent = d.recentApplications.length
    ? `<div class="table-wrap"><table><thead><tr><th>Company</th><th>Role</th><th>Status</th><th>Applied</th></tr></thead><tbody>${d.recentApplications
        .map((a) => `<tr><td><strong>${esc(a.companyName)}</strong></td><td>${esc(a.jobRole)}</td><td>${statusBadge(a.status)}</td><td class="sub">${fmtDate(a.appliedAt)}</td></tr>`).join('')}</tbody></table></div>`
    : '<p class="muted">You have not applied to any drive yet.</p>';

  view.innerHTML = `
    <div class="page-head"><div><h1>Hello, ${esc(p.name.split(' ')[0])}</h1>
      <p>${esc(p.branch)}, CGPA ${p.cgpa.toFixed(2)}, ${p.backlogs} active backlog${p.backlogs === 1 ? '' : 's'}, batch ${p.graduationYear}.</p></div>
      <div class="actions"><a class="btn" href="#/drives">Browse drives</a></div></div>
    <div class="stats">
      ${stat('Open drives', d.openDrives, 'Accepting applications', 'blue')}
      ${stat('You can apply to', d.eligibleDrives, 'Eligible and not applied yet', 'green')}
      ${stat('Applications', d.appliedCount, '', 'amber')}
      ${stat('Placement', p.placed ? 'Placed' : 'In progress', p.placed ? 'Congratulations on your offer' : 'Keep applying to eligible drives', 'violet')}
    </div>
    <div class="grid-2">
      <div class="stack">
        <h3>Recommended for you</h3>${recommended}
      </div>
      <div class="stack">
        <div class="card card-pad"><h3>Application status</h3><div class="bars">${bars}</div></div>
        <div class="card card-pad"><h3>Recent applications</h3><div style="margin-top:12px">${recent}</div></div>
      </div>
    </div>`;
  view.querySelectorAll('[data-apply]').forEach((btn) => btn.addEventListener('click', () => {
    const v = d.recommendedDrives.find((x) => String(x.drive.id) === btn.dataset.apply);
    if (v) applyTo(v.drive, () => dashboard(view, user));
  }));
}

// ---------------------------------------------------------------- drives

async function drives(view) {
  view.innerHTML = `
    <div class="page-head"><div><h1>Placement drives</h1><p>Every drive shows whether you are eligible, and exactly why not if you are not.</p></div></div>
    <div class="toolbar">
      <div class="grow"><input type="search" data-search placeholder="Search by company, role or skill" aria-label="Search drives"></div>
      <select data-filter aria-label="Filter drives">
        <option value="all">All drives</option><option value="eligible">Eligible, not applied</option>
        <option value="applied">Applied</option><option value="ineligible">Not eligible</option></select>
    </div>
    <div data-list>${loadingHtml()}</div>`;
  let all = [];
  let search = '';
  let filter = 'all';
  const list = view.querySelector('[data-list]');

  function render() {
    const needle = search.toLowerCase();
    const shown = all.filter((v) => {
      const d = v.drive;
      const matchesText = !needle || [d.companyName, d.jobRole, d.requiredSkills, d.description].some((t) => (t || '').toLowerCase().includes(needle));
      const matchesFilter = filter === 'all'
        || (filter === 'eligible' && v.eligible && !v.applied)
        || (filter === 'applied' && v.applied)
        || (filter === 'ineligible' && !v.eligible && !v.applied);
      return matchesText && matchesFilter;
    });
    list.innerHTML = shown.length
      ? `<div class="drive-list">${shown.map(driveCard).join('')}</div>`
      : `<div class="card">${emptyHtml('No drives match', 'Change the search or filter.')}</div>`;
  }
  async function load() {
    all = await api.get('/api/student/drives');
    render();
  }
  view.querySelector('[data-search]').addEventListener('input', debounce((e) => {
    search = e.target.value.trim();
    render();
  }, 150));
  view.querySelector('[data-filter]').addEventListener('change', (e) => {
    filter = e.target.value;
    render();
  });
  list.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-apply]');
    if (!btn) return;
    const v = all.find((x) => String(x.drive.id) === btn.dataset.apply);
    if (v) applyTo(v.drive, () => load().catch((err) => toast(err.message, 'error')));
  });
  await load();
}

// ---------------------------------------------------------- applications

async function applications(view) {
  view.innerHTML = loadingHtml();
  const rows = await api.get('/api/student/applications');
  view.innerHTML = `
    <div class="page-head"><div><h1>My applications</h1><p>Your complete application history and current status.</p></div>
      <div class="actions"><a class="btn secondary" href="#/drives">Browse drives</a></div></div>
    <div class="card">${rows.length ? `<div class="table-wrap"><table><thead><tr><th>Company</th><th>Role</th><th class="right">Package</th><th>Status</th><th>Applied</th><th>Last update</th></tr></thead><tbody>
      ${rows.map((a) => `<tr><td><strong>${esc(a.companyName)}</strong></td><td>${esc(a.jobRole)}</td><td class="right num">${a.packageLpa.toFixed(2)} LPA</td>
        <td>${statusBadge(a.status)}</td><td class="sub">${fmtDateTime(a.appliedAt)}</td><td class="sub">${fmtDateTime(a.updatedAt)}</td></tr>`).join('')}</tbody></table></div>`
      : emptyHtml('No applications yet', 'Open the Drives page to see which drives you are eligible for.')}</div>`;
}

// --------------------------------------------------------------- profile

async function profile(view) {
  view.innerHTML = loadingHtml();
  const p = await api.get('/api/student/profile');
  const kv = (k, v) => `<div class="kv"><div class="k">${esc(k)}</div><div class="v">${esc(v)}</div></div>`;
  view.innerHTML = `
    <div class="page-head"><div><h1>My profile</h1><p>Academic details are set by the placement cell. You can update your phone number and skills.</p></div>
      <div class="actions"><button class="btn secondary" data-pw>Change password</button><button class="btn" data-edit>Edit contact and skills</button></div></div>
    <div class="card card-pad"><div class="profile-grid">
      ${kv('Name', p.name)}${kv('Student ID', p.studentCode)}${kv('Email', p.email)}${kv('Phone', p.phone || 'Not provided')}
      ${kv('Branch', p.branch)}${kv('CGPA', p.cgpa.toFixed(2))}${kv('Active backlogs', p.backlogs)}${kv('Graduation year', p.graduationYear)}
      ${kv('Skills', p.skills || 'None listed')}${kv('Placement', p.placed ? 'Placed' : 'Not placed yet')}
    </div></div>`;

  view.querySelector('[data-edit]').addEventListener('click', () => formModal({
    title: 'Edit contact and skills',
    submitText: 'Save changes',
    fieldsHtml: `${fieldHtml({ name: 'phone', label: 'Phone', type: 'tel', value: p.phone, attrs: 'maxlength="20" pattern="[0-9+\\- ]{7,20}" title="7 to 20 digits"' })}
      ${fieldHtml({ name: 'skills', label: 'Skills', value: p.skills, hint: 'Comma separated. Used to compute your skills match on drives.', attrs: 'maxlength="500"' })}`,
    onSubmit: async (v, modal) => {
      await api.put('/api/student/profile', { phone: v.phone, skills: v.skills });
      modal.close();
      toast('Profile updated');
      profile(view);
    },
  }));

  view.querySelector('[data-pw]').addEventListener('click', () => formModal({
    title: 'Change password',
    submitText: 'Update password',
    fieldsHtml: `${fieldHtml({ name: 'currentPassword', label: 'Current password', type: 'password', required: true, attrs: 'autocomplete="current-password"' })}
      ${fieldHtml({ name: 'newPassword', label: 'New password', type: 'password', required: true, hint: '8 to 72 characters', attrs: 'minlength="8" maxlength="72" autocomplete="new-password"' })}
      ${fieldHtml({ name: 'confirm', label: 'Confirm new password', type: 'password', required: true, attrs: 'minlength="8" maxlength="72" autocomplete="new-password"' })}`,
    onSubmit: async (v, modal) => {
      if (v.newPassword !== v.confirm) {
        const err = new Error('The new passwords do not match');
        err.fieldErrors = { confirm: 'Passwords do not match' };
        throw err;
      }
      await api.post('/api/auth/change-password', { currentPassword: v.currentPassword, newPassword: v.newPassword });
      modal.close();
      toast('Password updated');
    },
  }));
}

export const studentNav = [
  { key: 'dashboard', label: 'Dashboard', icon: 'grid' },
  { key: 'drives', label: 'Drives', icon: 'briefcase' },
  { key: 'applications', label: 'My applications', icon: 'inbox' },
  { key: 'profile', label: 'My profile', icon: 'user' },
];
export const studentPages = { dashboard, drives, applications, profile };
