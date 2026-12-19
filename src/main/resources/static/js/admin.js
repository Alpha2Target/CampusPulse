// Admin experience: dashboard, students, companies, drives, applications, reports.
import { api } from './api.js';
import {
  esc, toast, openModal, fieldHtml, formModal, safeDelete, statusBadge, fmtDate, fmtDateTime, fmtLpa, deadlineInfo,
  debounce, loadingHtml, emptyHtml, STATUSES, STATUS_LABEL, withBusy,
} from './ui.js';

const BRANCHES = ['CSE', 'IT', 'ECE', 'EEE', 'ME', 'CE'];

const query = (params) => {
  const q = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== '' && v !== null && v !== undefined) q.set(k, v);
  });
  const s = q.toString();
  return s ? '?' + s : '';
};

const stat = (label, value, sub = '', cls = '') =>
  `<div class="card stat ${cls}"><div class="label">${esc(label)}</div><div class="value num">${esc(value)}</div>${sub ? `<div class="sub">${esc(sub)}</div>` : ''}</div>`;

// ------------------------------------------------------------- dashboard

async function dashboard(view) {
  view.innerHTML = loadingHtml('Loading statistics');
  const d = await api.get('/api/admin/dashboard');
  const totalApps = Math.max(d.totalApplications, 1);

  const statusBars = STATUSES.map((s) => {
    const count = d.statusCounts[s] || 0;
    return `<div class="bar-row"><div class="bar-top"><span>${esc(STATUS_LABEL[s])}</span><strong class="num">${count}</strong></div>
      <div class="bar"><span class="s-${s}" style="width:${(count * 100) / totalApps}%"></span></div></div>`;
  }).join('');

  const branchBars = d.branchStats.length
    ? d.branchStats.map((b) => `<div class="bar-row"><div class="bar-top"><span>${esc(b.branch)}</span><strong class="num">${b.placedStudents} of ${b.totalStudents} placed (${b.placementPercentage}%)</strong></div>
        <div class="bar"><span style="width:${b.placementPercentage}%"></span></div></div>`).join('')
    : '<p class="muted">Add students to see branch-wise placement.</p>';

  const recent = d.recentApplications.length
    ? `<div class="table-wrap"><table><thead><tr><th>Student</th><th>Drive</th><th>Status</th><th>Updated</th></tr></thead><tbody>${d.recentApplications
        .map((a) => `<tr><td><strong>${esc(a.studentName)}</strong><div class="sub">${esc(a.studentCode)}</div></td>
          <td>${esc(a.companyName)}<div class="sub">${esc(a.jobRole)}</div></td><td>${statusBadge(a.status)}</td><td>${fmtDateTime(a.updatedAt)}</td></tr>`)
        .join('')}</tbody></table></div>`
    : emptyHtml('No applications yet', 'Applications appear here as students apply.');

  view.innerHTML = `
    <div class="page-head"><div><h1>Dashboard</h1><p>Live placement statistics from the database.</p></div>
      <div class="actions"><a class="btn secondary" href="#/reports">Download reports</a></div></div>
    <div class="stats">
      ${stat('Students', d.totalStudents)}
      ${stat('Companies', d.totalCompanies, '', 'blue')}
      ${stat('Placement drives', d.totalDrives, `${d.openDrives} open now`, 'violet')}
      ${stat('Applications', d.totalApplications, '', 'amber')}
      ${stat('Shortlisted', d.shortlisted, '', 'blue')}
      ${stat('Selected', d.selected, `${d.placedStudents} students placed`, 'green')}
      ${stat('Placement rate', d.placementPercentage + '%', 'Placed students over all students', 'green')}
      ${stat('Average package', d.averagePackageLpa.toFixed(2) + ' LPA', `Highest ${d.highestPackageLpa.toFixed(2)} LPA`, 'violet')}
    </div>
    <div class="grid-2">
      <div class="stack">
        <div class="card card-pad"><h3>Recent application activity</h3><div style="margin-top:12px">${recent}</div></div>
      </div>
      <div class="stack">
        <div class="card card-pad"><h3>Applications by status</h3><div class="bars">${statusBars}</div></div>
        <div class="card card-pad"><h3>Placement by branch</h3><div class="bars">${branchBars}</div></div>
      </div>
    </div>`;
}

// -------------------------------------------------------------- students

function studentFields(s = {}, editing = false) {
  return `
    <div class="form-grid">
      ${fieldHtml({ name: 'studentCode', label: 'Student ID', value: s.studentCode, required: true, hint: 'Also used as the login username', attrs: 'maxlength="30" pattern="[A-Za-z0-9_\\-]+" title="Letters, digits, - and _ only"' })}
      ${fieldHtml({ name: 'name', label: 'Full name', value: s.name, required: true, attrs: 'maxlength="100"' })}
      ${fieldHtml({ name: 'email', label: 'Email', type: 'email', value: s.email, required: true, attrs: 'maxlength="120"' })}
      ${fieldHtml({ name: 'phone', label: 'Phone', type: 'tel', value: s.phone, attrs: 'maxlength="20" pattern="[0-9+\\- ]{7,20}" title="7 to 20 digits"' })}
      ${fieldHtml({ name: 'branch', label: 'Branch', value: s.branch, required: true, list: 'branch-options', attrs: 'maxlength="40"' })}
      ${fieldHtml({ name: 'graduationYear', label: 'Graduation year', type: 'number', value: s.graduationYear ?? new Date().getFullYear() + 1, required: true, attrs: 'min="2000" max="2100"' })}
      ${fieldHtml({ name: 'cgpa', label: 'CGPA', type: 'number', value: s.cgpa, required: true, attrs: 'min="0" max="10" step="0.01"' })}
      ${fieldHtml({ name: 'backlogs', label: 'Active backlogs', type: 'number', value: s.backlogs ?? 0, required: true, attrs: 'min="0" max="50"' })}
      ${fieldHtml({ name: 'skills', label: 'Skills', value: s.skills, full: true, hint: 'Comma separated, for example Java, SQL, React', attrs: 'maxlength="500"' })}
      ${fieldHtml({ name: 'password', label: editing ? 'Reset password' : 'Initial password', type: 'password', required: !editing, full: true, hint: editing ? 'Leave blank to keep the current password' : 'At least 8 characters. The student can change it after logging in.', attrs: 'minlength="8" maxlength="72" autocomplete="new-password"' })}
    </div>
    <datalist id="branch-options">${BRANCHES.map((b) => `<option value="${b}">`).join('')}</datalist>`;
}

const studentPayload = (v) => ({
  studentCode: v.studentCode,
  name: v.name,
  email: v.email,
  phone: v.phone,
  branch: v.branch,
  cgpa: Number(v.cgpa),
  backlogs: Number(v.backlogs),
  skills: v.skills,
  graduationYear: Number(v.graduationYear),
  password: v.password || null,
});

async function students(view) {
  view.innerHTML = `
    <div class="page-head"><div><h1>Students</h1><p>Add, edit and review student records.</p></div>
      <div class="actions"><button class="btn" data-add>Add student</button></div></div>
    <div class="toolbar">
      <div class="grow"><input type="search" data-f="search" placeholder="Search by name, ID, email or skill" aria-label="Search students"></div>
      <select data-f="branch" aria-label="Branch"><option value="">All branches</option></select>
      <input type="number" data-f="minCgpa" min="0" max="10" step="0.1" placeholder="Min CGPA" aria-label="Minimum CGPA" style="width:130px">
      <input type="number" data-f="maxCgpa" min="0" max="10" step="0.1" placeholder="Max CGPA" aria-label="Maximum CGPA" style="width:130px">
    </div>
    <div class="card"><div class="table-wrap" data-table>${loadingHtml()}</div></div>`;

  const table = view.querySelector('[data-table]');
  const branchSelect = view.querySelector('[data-f=branch]');
  const filters = { search: '', branch: '', minCgpa: '', maxCgpa: '' };
  let rows = [];
  let branchesLoaded = false;

  async function load() {
    rows = await api.get('/api/admin/students' + query(filters));
    if (!branchesLoaded) {
      const all = new Set(BRANCHES);
      rows.forEach((r) => all.add(r.branch));
      all.forEach((b) => branchSelect.insertAdjacentHTML('beforeend', `<option value="${esc(b)}">${esc(b)}</option>`));
      branchesLoaded = true;
    }
    render();
  }

  function render() {
    if (!rows.length) {
      table.innerHTML = emptyHtml('No students found', 'Change the filters or add a student.');
      return;
    }
    table.innerHTML = `<table><thead><tr><th>Student</th><th>Branch</th><th class="right">CGPA</th><th class="right">Backlogs</th><th>Batch</th><th>Placement</th><th class="right">Actions</th></tr></thead><tbody>
      ${rows.map((s) => `<tr>
        <td><strong>${esc(s.name)}</strong><div class="sub">${esc(s.studentCode)}</div></td>
        <td>${esc(s.branch)}</td><td class="right num">${s.cgpa.toFixed(2)}</td><td class="right num">${s.backlogs}</td>
        <td class="num">${s.graduationYear}</td>
        <td>${s.placed ? '<span class="badge ok">Placed</span>' : '<span class="badge neutral">Not placed</span>'}</td>
        <td class="right"><div class="row-actions">
          <button class="btn ghost sm" data-act="view" data-id="${s.id}">View</button>
          <button class="btn ghost sm" data-act="edit" data-id="${s.id}">Edit</button>
          <button class="btn ghost sm" data-act="delete" data-id="${s.id}">Delete</button></div></td></tr>`).join('')}</tbody></table>`;
  }

  const reload = () => load().catch((e) => toast(e.message, 'error'));
  const debounced = debounce(reload, 250);
  view.querySelectorAll('[data-f]').forEach((input) =>
    input.addEventListener(input.tagName === 'SELECT' ? 'change' : 'input', () => {
      filters[input.dataset.f] = input.value.trim();
      debounced();
    }));

  function openForm(existing) {
    formModal({
      title: existing ? 'Edit student' : 'Add student',
      submitText: existing ? 'Save changes' : 'Add student',
      wide: true,
      fieldsHtml: studentFields(existing || {}, Boolean(existing)),
      onSubmit: async (v, modal) => {
        const body = studentPayload(v);
        if (existing) await api.put(`/api/admin/students/${existing.id}`, body);
        else await api.post('/api/admin/students', body);
        modal.close();
        toast(existing ? 'Student updated' : 'Student added');
        reload();
      },
    });
  }

  async function showProfile(s) {
    const modal = openModal({ title: s.name, wide: true, bodyHtml: loadingHtml(), footerHtml: '<button type="button" class="btn secondary" data-close>Close</button>' });
    try {
      const apps = (await api.get('/api/admin/applications' + query({ search: s.studentCode }))).filter((a) => a.studentId === s.id);
      modal.body.innerHTML = `
        <div class="profile-grid">
          ${[['Student ID', s.studentCode], ['Email', s.email], ['Phone', s.phone || 'Not provided'], ['Branch', s.branch], ['CGPA', s.cgpa.toFixed(2)],
            ['Active backlogs', s.backlogs], ['Graduation year', s.graduationYear], ['Skills', s.skills || 'None listed'], ['Placement', s.placed ? 'Placed' : 'Not placed yet']]
            .map(([k, v]) => `<div class="kv"><div class="k">${esc(k)}</div><div class="v">${esc(v)}</div></div>`).join('')}
        </div>
        <h3 style="margin:24px 0 10px">Applications</h3>
        ${apps.length ? `<div class="table-wrap"><table><thead><tr><th>Company</th><th>Role</th><th>Package</th><th>Status</th></tr></thead><tbody>${apps
          .map((a) => `<tr><td>${esc(a.companyName)}</td><td>${esc(a.jobRole)}</td><td>${fmtLpa(a.packageLpa)}</td><td>${statusBadge(a.status)}</td></tr>`).join('')}</tbody></table></div>`
          : '<p class="muted">This student has not applied to any drive yet.</p>'}`;
    } catch (e) {
      modal.body.innerHTML = `<div class="form-error">${esc(e.message)}</div>`;
    }
  }

  view.querySelector('[data-add]').addEventListener('click', () => openForm(null));
  table.addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-act]');
    if (!btn) return;
    const s = rows.find((r) => String(r.id) === btn.dataset.id);
    if (!s) return;
    if (btn.dataset.act === 'view') showProfile(s);
    if (btn.dataset.act === 'edit') openForm(s);
    if (btn.dataset.act === 'delete') {
      try {
        if (await safeDelete(api, `/api/admin/students/${s.id}`, s.name)) {
          toast('Student deleted');
          reload();
        }
      } catch (err) {
        toast(err.message, 'error');
      }
    }
  });
  await load();
}

// ------------------------------------------------------------- companies

async function companies(view) {
  view.innerHTML = `
    <div class="page-head"><div><h1>Companies</h1><p>Recruiters who visit the campus.</p></div>
      <div class="actions"><button class="btn" data-add>Add company</button></div></div>
    <div class="toolbar"><div class="grow"><input type="search" data-search placeholder="Search by name, industry or description" aria-label="Search companies"></div></div>
    <div class="card"><div class="table-wrap" data-table>${loadingHtml()}</div></div>`;
  const table = view.querySelector('[data-table]');
  let rows = [];
  let search = '';

  async function load() {
    rows = await api.get('/api/admin/companies' + query({ search }));
    if (!rows.length) {
      table.innerHTML = emptyHtml('No companies found', 'Add the first company to start creating drives.');
      return;
    }
    table.innerHTML = `<table><thead><tr><th>Company</th><th>Industry</th><th>Website</th><th class="right">Drives</th><th class="right">Actions</th></tr></thead><tbody>
      ${rows.map((c) => `<tr>
        <td><strong>${esc(c.name)}</strong><div class="sub">${esc((c.description || '').slice(0, 90))}${(c.description || '').length > 90 ? '...' : ''}</div></td>
        <td>${esc(c.industry)}</td>
        <td>${c.website && /^https?:\/\//i.test(c.website) ? `<a href="${esc(c.website)}" target="_blank" rel="noopener noreferrer">${esc(c.website.replace(/^https?:\/\//i, ''))}</a>` : esc(c.website || '')}</td>
        <td class="right num">${c.driveCount}</td>
        <td class="right"><div class="row-actions">
          <button class="btn ghost sm" data-act="edit" data-id="${c.id}">Edit</button>
          <button class="btn ghost sm" data-act="delete" data-id="${c.id}">Delete</button></div></td></tr>`).join('')}</tbody></table>`;
  }
  const reload = () => load().catch((e) => toast(e.message, 'error'));

  function openForm(existing) {
    const c = existing || {};
    formModal({
      title: existing ? 'Edit company' : 'Add company',
      submitText: existing ? 'Save changes' : 'Add company',
      fieldsHtml: `<div class="form-grid">
        ${fieldHtml({ name: 'name', label: 'Company name', value: c.name, required: true, attrs: 'maxlength="150"' })}
        ${fieldHtml({ name: 'industry', label: 'Industry', value: c.industry, required: true, attrs: 'maxlength="80"' })}
        ${fieldHtml({ name: 'website', label: 'Website', type: 'url', value: c.website, full: true, hint: 'Include https://', attrs: 'maxlength="200"' })}
        ${fieldHtml({ name: 'description', label: 'Description', type: 'textarea', value: c.description, full: true, attrs: 'maxlength="2000"' })}</div>`,
      onSubmit: async (v, modal) => {
        const body = { name: v.name, industry: v.industry, website: v.website, description: v.description };
        if (existing) await api.put(`/api/admin/companies/${existing.id}`, body);
        else await api.post('/api/admin/companies', body);
        modal.close();
        toast(existing ? 'Company updated' : 'Company added');
        reload();
      },
    });
  }

  view.querySelector('[data-search]').addEventListener('input', debounce((e) => {
    search = e.target.value.trim();
    reload();
  }, 250));
  view.querySelector('[data-add]').addEventListener('click', () => openForm(null));
  table.addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-act]');
    if (!btn) return;
    const c = rows.find((r) => String(r.id) === btn.dataset.id);
    if (!c) return;
    if (btn.dataset.act === 'edit') openForm(c);
    if (btn.dataset.act === 'delete') {
      try {
        if (await safeDelete(api, `/api/admin/companies/${c.id}`, c.name)) {
          toast('Company deleted');
          reload();
        }
      } catch (err) {
        toast(err.message, 'error');
      }
    }
  });
  await load();
}

// ---------------------------------------------------------------- drives

async function drives(view) {
  view.innerHTML = `
    <div class="page-head"><div><h1>Placement drives</h1><p>Each drive carries its own eligibility rules, checked automatically.</p></div>
      <div class="actions"><button class="btn" data-add>Create drive</button></div></div>
    <div class="toolbar">
      <div class="grow"><input type="search" data-f="search" placeholder="Search by company, role or skill" aria-label="Search drives"></div>
      <select data-f="companyId" aria-label="Company"><option value="">All companies</option></select>
      <select data-f="state" aria-label="State"><option value="">Open and closed</option><option value="open">Open</option><option value="closed">Closed</option></select>
    </div>
    <div class="card"><div class="table-wrap" data-table>${loadingHtml()}</div></div>`;
  const table = view.querySelector('[data-table]');
  const companySelect = view.querySelector('[data-f=companyId]');
  const filters = { search: '', companyId: '', state: '' };
  let rows = [];
  let companyList = [];

  async function loadCompanies() {
    companyList = await api.get('/api/admin/companies');
    companySelect.insertAdjacentHTML('beforeend', companyList.map((c) => `<option value="${c.id}">${esc(c.name)}</option>`).join(''));
  }

  async function load() {
    rows = await api.get('/api/admin/drives' + query(filters));
    if (!rows.length) {
      table.innerHTML = emptyHtml('No drives found', companyList.length ? 'Create a drive or change the filters.' : 'Add a company first, then create its drive.');
      return;
    }
    table.innerHTML = `<table><thead><tr><th>Drive</th><th class="right">Package</th><th class="right">Min CGPA</th><th>Branches</th><th class="right">Max backlogs</th><th>Deadline</th><th class="right">Applicants</th><th class="right">Actions</th></tr></thead><tbody>
      ${rows.map((d) => {
        const dl = deadlineInfo(d.deadline);
        return `<tr>
          <td><strong>${esc(d.jobRole)}</strong><div class="sub">${esc(d.companyName)}</div></td>
          <td class="right num">${d.packageLpa.toFixed(2)} LPA</td><td class="right num">${d.minCgpa.toFixed(2)}</td>
          <td>${esc(d.eligibleBranches.split(',').join(', '))}${d.graduationYear ? `<div class="sub">Batch ${d.graduationYear}</div>` : ''}</td>
          <td class="right num">${d.maxBacklogs}</td>
          <td><span class="badge ${d.open ? 'ok' : 'neutral'}">${d.open ? 'Open' : 'Closed'}</span><div class="sub deadline ${dl.cls}">${esc(dl.text)}</div></td>
          <td class="right num">${d.applicationCount}</td>
          <td class="right"><div class="row-actions">
            <button class="btn ghost sm" data-act="eligibility" data-id="${d.id}">Eligibility</button>
            <button class="btn ghost sm" data-act="edit" data-id="${d.id}">Edit</button>
            <button class="btn ghost sm" data-act="delete" data-id="${d.id}">Delete</button></div></td></tr>`;
      }).join('')}</tbody></table>`;
  }
  const reload = () => load().catch((e) => toast(e.message, 'error'));
  const debounced = debounce(reload, 250);
  view.querySelectorAll('[data-f]').forEach((input) =>
    input.addEventListener(input.tagName === 'SELECT' ? 'change' : 'input', () => {
      filters[input.dataset.f] = input.value.trim();
      debounced();
    }));

  function openForm(existing) {
    if (!companyList.length) {
      toast('Add a company before creating a drive', 'error');
      return;
    }
    const d = existing || {};
    const defaultDeadline = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10);
    formModal({
      title: existing ? 'Edit placement drive' : 'Create placement drive',
      submitText: existing ? 'Save changes' : 'Create drive',
      wide: true,
      fieldsHtml: `<div class="form-grid">
        ${fieldHtml({ name: 'companyId', label: 'Company', value: d.companyId, required: true, options: companyList.map((c) => ({ value: c.id, label: c.name })) })}
        ${fieldHtml({ name: 'jobRole', label: 'Job role', value: d.jobRole, required: true, attrs: 'maxlength="120"' })}
        ${fieldHtml({ name: 'minCgpa', label: 'Minimum CGPA', type: 'number', value: d.minCgpa ?? 6, required: true, attrs: 'min="0" max="10" step="0.01"' })}
        ${fieldHtml({ name: 'maxBacklogs', label: 'Maximum backlogs', type: 'number', value: d.maxBacklogs ?? 0, required: true, attrs: 'min="0" max="50"' })}
        ${fieldHtml({ name: 'packageLpa', label: 'Package (LPA)', type: 'number', value: d.packageLpa, required: true, attrs: 'min="0.1" step="0.01"' })}
        ${fieldHtml({ name: 'deadline', label: 'Application deadline', type: 'date', value: d.deadline ?? defaultDeadline, required: true, hint: 'Students can apply up to and including this date' })}
        ${fieldHtml({ name: 'eligibleBranches', label: 'Eligible branches', value: d.eligibleBranches ?? 'ALL', full: true, hint: 'Comma separated, for example CSE, IT. Use ALL for every branch.', attrs: 'maxlength="300"' })}
        ${fieldHtml({ name: 'graduationYear', label: 'Graduation batch', type: 'number', value: d.graduationYear ?? '', hint: 'Leave empty to allow any batch', attrs: 'min="2000" max="2100"' })}
        ${fieldHtml({ name: 'requiredSkills', label: 'Required skills', value: d.requiredSkills, hint: 'Comma separated. Shown to students as a skills match; does not block applying.', attrs: 'maxlength="500"' })}
        ${fieldHtml({ name: 'description', label: 'Job description', type: 'textarea', value: d.description, full: true, attrs: 'maxlength="2000"' })}</div>`,
      onSubmit: async (v, modal) => {
        const body = {
          companyId: Number(v.companyId),
          jobRole: v.jobRole,
          minCgpa: Number(v.minCgpa),
          eligibleBranches: v.eligibleBranches,
          maxBacklogs: Number(v.maxBacklogs),
          packageLpa: Number(v.packageLpa),
          description: v.description,
          deadline: v.deadline,
          requiredSkills: v.requiredSkills,
          graduationYear: v.graduationYear ? Number(v.graduationYear) : null,
        };
        if (existing) await api.put(`/api/admin/drives/${existing.id}`, body);
        else await api.post('/api/admin/drives', body);
        modal.close();
        toast(existing ? 'Drive updated' : 'Drive created');
        reload();
      },
    });
  }

  async function showEligibility(drive) {
    const modal = openModal({
      title: `Eligibility: ${drive.companyName}, ${drive.jobRole}`,
      wide: true,
      bodyHtml: loadingHtml('Checking every student'),
      footerHtml: '<button type="button" class="btn secondary" data-close>Close</button>',
    });
    try {
      const list = await api.get(`/api/admin/drives/${drive.id}/eligibility`);
      const eligibleCount = list.filter((s) => s.eligible).length;
      const draw = (onlyEligible) => {
        const shown = onlyEligible ? list.filter((s) => s.eligible) : list;
        modal.body.innerHTML = `
          <div class="toolbar" style="justify-content:space-between">
            <p><strong>${eligibleCount}</strong> of ${list.length} students are eligible.</p>
            <label><input type="checkbox" data-only ${onlyEligible ? 'checked' : ''}> Show eligible students only</label></div>
          ${shown.length ? `<div class="table-wrap"><table><thead><tr><th>Student</th><th>Branch</th><th class="right">CGPA</th><th class="right">Backlogs</th><th>Verdict</th><th>Application</th></tr></thead><tbody>
            ${shown.map((s) => `<tr><td><strong>${esc(s.name)}</strong><div class="sub">${esc(s.studentCode)}</div></td><td>${esc(s.branch)}</td>
              <td class="right num">${s.cgpa.toFixed(2)}</td><td class="right num">${s.backlogs}</td>
              <td>${s.eligible ? '<span class="badge ok">Eligible</span>' : `<span class="badge bad">Not eligible</span><div class="sub">${s.reasons.map(esc).join('<br>')}</div>`}</td>
              <td>${s.applicationStatus ? statusBadge(s.applicationStatus) : '<span class="muted">Not applied</span>'}</td></tr>`).join('')}</tbody></table></div>`
            : emptyHtml('Nobody matches', 'No student currently meets the criteria for this drive.')}`;
        modal.body.querySelector('[data-only]').addEventListener('change', (e) => draw(e.target.checked));
      };
      draw(false);
    } catch (e) {
      modal.body.innerHTML = `<div class="form-error">${esc(e.message)}</div>`;
    }
  }

  view.querySelector('[data-add]').addEventListener('click', () => openForm(null));
  table.addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-act]');
    if (!btn) return;
    const d = rows.find((r) => String(r.id) === btn.dataset.id);
    if (!d) return;
    if (btn.dataset.act === 'eligibility') showEligibility(d);
    if (btn.dataset.act === 'edit') openForm(d);
    if (btn.dataset.act === 'delete') {
      try {
        if (await safeDelete(api, `/api/admin/drives/${d.id}`, `${d.companyName} ${d.jobRole}`)) {
          toast('Drive deleted');
          reload();
        }
      } catch (err) {
        toast(err.message, 'error');
      }
    }
  });
  await loadCompanies();
  await load();
}

// ---------------------------------------------------------- applications

async function applications(view) {
  view.innerHTML = `
    <div class="page-head"><div><h1>Applications</h1><p>Review candidates and move them through the pipeline.</p></div>
      <div class="actions"><button class="btn secondary" data-export>Export CSV</button></div></div>
    <div class="toolbar">
      <div class="grow"><input type="search" data-f="search" placeholder="Search by student, ID, company or role" aria-label="Search applications"></div>
      <select data-f="status" aria-label="Status"><option value="">All statuses</option>${STATUSES.map((s) => `<option value="${s}">${esc(STATUS_LABEL[s])}</option>`).join('')}</select>
      <select data-f="driveId" aria-label="Drive"><option value="">All drives</option></select>
      <select data-f="branch" aria-label="Branch"><option value="">All branches</option>${BRANCHES.map((b) => `<option value="${b}">${b}</option>`).join('')}</select>
      <input type="number" data-f="minCgpa" min="0" max="10" step="0.1" placeholder="Min CGPA" aria-label="Minimum CGPA" style="width:130px">
    </div>
    <div class="card"><div class="table-wrap" data-table>${loadingHtml()}</div></div>`;
  const table = view.querySelector('[data-table]');
  const filters = { search: '', status: '', driveId: '', branch: '', minCgpa: '' };
  let rows = [];

  async function loadDrives() {
    const list = await api.get('/api/admin/drives');
    view.querySelector('[data-f=driveId]').insertAdjacentHTML('beforeend',
      list.map((d) => `<option value="${d.id}">${esc(d.companyName)}, ${esc(d.jobRole)}</option>`).join(''));
  }

  async function load() {
    rows = await api.get('/api/admin/applications' + query(filters));
    if (!rows.length) {
      table.innerHTML = emptyHtml('No applications match', 'Applications appear here when students apply to a drive.');
      return;
    }
    table.innerHTML = `<table><thead><tr><th>Student</th><th>Drive</th><th class="right">Package</th><th>Status</th><th>Applied</th><th class="right">Actions</th></tr></thead><tbody>
      ${rows.map((a) => `<tr>
        <td><strong>${esc(a.studentName)}</strong><div class="sub">${esc(a.studentCode)}, ${esc(a.branch)}, CGPA ${a.cgpa.toFixed(2)}</div></td>
        <td>${esc(a.companyName)}<div class="sub">${esc(a.jobRole)}</div></td>
        <td class="right num">${a.packageLpa.toFixed(2)}</td>
        <td>${statusBadge(a.status)}${a.adminNotes ? `<div class="sub">${esc(a.adminNotes.length > 60 ? a.adminNotes.slice(0, 60) + '...' : a.adminNotes)}</div>` : ''}</td>
        <td class="sub">${fmtDate(a.appliedAt)}</td>
        <td class="right"><div class="row-actions">
          <button class="btn secondary sm" data-act="set" data-status="SHORTLISTED" data-id="${a.id}" ${a.status === 'SHORTLISTED' ? 'disabled' : ''}>Shortlist</button>
          <button class="btn secondary sm" data-act="set" data-status="SELECTED" data-id="${a.id}" ${a.status === 'SELECTED' ? 'disabled' : ''}>Select</button>
          <button class="btn secondary sm" data-act="set" data-status="REJECTED" data-id="${a.id}" ${a.status === 'REJECTED' ? 'disabled' : ''}>Reject</button>
          <button class="btn ghost sm" data-act="notes" data-id="${a.id}">Update</button></div></td></tr>`).join('')}</tbody></table>`;
  }
  const reload = () => load().catch((e) => toast(e.message, 'error'));
  const debounced = debounce(reload, 250);
  view.querySelectorAll('[data-f]').forEach((input) =>
    input.addEventListener(input.tagName === 'SELECT' ? 'change' : 'input', () => {
      filters[input.dataset.f] = input.value.trim();
      debounced();
    }));

  view.querySelector('[data-export]').addEventListener('click', async (e) => {
    try {
      await withBusy(e.currentTarget, () => api.download('/api/admin/reports/applications.csv' + query(filters), 'campuspulse-applications.csv'));
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  function openUpdate(a) {
    formModal({
      title: `Update application: ${a.studentName}`,
      submitText: 'Save update',
      fieldsHtml: `<p class="muted" style="margin-bottom:14px">${esc(a.companyName)}, ${esc(a.jobRole)}. Notes are internal and are not shown to students.</p>
        ${fieldHtml({ name: 'status', label: 'Status', value: a.status, required: true, options: STATUSES.map((s) => ({ value: s, label: STATUS_LABEL[s] })) })}
        ${fieldHtml({ name: 'adminNotes', label: 'Admin notes', type: 'textarea', value: a.adminNotes, attrs: 'maxlength="1000"' })}`,
      onSubmit: async (v, modal) => {
        await api.patch(`/api/admin/applications/${a.id}/status`, { status: v.status, adminNotes: v.adminNotes });
        modal.close();
        toast('Application updated');
        reload();
      },
    });
  }

  table.addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-act]');
    if (!btn) return;
    const a = rows.find((r) => String(r.id) === btn.dataset.id);
    if (!a) return;
    if (btn.dataset.act === 'notes') openUpdate(a);
    if (btn.dataset.act === 'set') {
      try {
        await withBusy(btn, () => api.patch(`/api/admin/applications/${a.id}/status`, { status: btn.dataset.status }));
        toast(`${a.studentName} is now ${STATUS_LABEL[btn.dataset.status].toLowerCase()}`);
        reload();
      } catch (err) {
        toast(err.message, 'error');
      }
    }
  });
  await loadDrives();
  await load();
}

// --------------------------------------------------------------- reports

async function reports(view) {
  const card = (title, text, key, file) => `<div class="card card-pad"><h3>${esc(title)}</h3><p class="muted" style="margin:6px 0 16px">${esc(text)}</p>
    <button class="btn" data-report="${key}" data-file="${file}">Download CSV</button></div>`;
  view.innerHTML = `
    <div class="page-head"><div><h1>Reports</h1><p>CSV files open directly in Excel and Google Sheets.</p></div></div>
    <div class="stats" style="grid-template-columns:repeat(auto-fit,minmax(280px,1fr))">
      ${card('Placement report', 'Every selected candidate with company, role and package.', 'placements', 'campuspulse-placements.csv')}
      ${card('Applications report', 'All applications with status, notes and timestamps.', 'applications', 'campuspulse-applications.csv')}
      ${card('Student report', 'Full student list with CGPA, backlogs, skills and placement state.', 'students', 'campuspulse-students.csv')}
    </div>
    <p class="muted">To export a filtered set of applications, use the Export CSV button on the Applications page.</p>`;
  view.querySelectorAll('[data-report]').forEach((btn) =>
    btn.addEventListener('click', async () => {
      try {
        await withBusy(btn, () => api.download(`/api/admin/reports/${btn.dataset.report}.csv`, btn.dataset.file));
        toast('Report downloaded');
      } catch (err) {
        toast(err.message, 'error');
      }
    }));
}

export const adminNav = [
  { key: 'dashboard', label: 'Dashboard', icon: 'grid' },
  { key: 'students', label: 'Students', icon: 'users' },
  { key: 'companies', label: 'Companies', icon: 'building' },
  { key: 'drives', label: 'Drives', icon: 'briefcase' },
  { key: 'applications', label: 'Applications', icon: 'inbox' },
  { key: 'reports', label: 'Reports', icon: 'download' },
];
export const adminPages = { dashboard, students, companies, drives, applications, reports };
