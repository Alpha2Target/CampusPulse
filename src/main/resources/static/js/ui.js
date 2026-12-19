// Shared UI helpers: escaping, toasts, modals, forms, formatting.

export const esc = (value) =>
  String(value ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

export const STATUSES = ['APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'SELECTED', 'REJECTED'];
export const STATUS_LABEL = {
  APPLIED: 'Applied',
  UNDER_REVIEW: 'Under review',
  SHORTLISTED: 'Shortlisted',
  SELECTED: 'Selected',
  REJECTED: 'Rejected',
};

export const statusBadge = (status) => `<span class="badge ${esc(status)}">${esc(STATUS_LABEL[status] || status)}</span>`;

const ICONS = {
  grid: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
  users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6"/><circle cx="17.5" cy="9" r="2.5"/><path d="M17 14c2.6 0 4.5 1.8 4.5 4.5"/>',
  building: '<rect x="5" y="3" width="14" height="18" rx="1.5"/><path d="M9 7h2M13 7h2M9 11h2M13 11h2M9 15h2M13 15h2"/>',
  briefcase: '<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M9 7V5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2M3 13h18"/>',
  inbox: '<path d="M3 13l3-8h12l3 8v6a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z"/><path d="M3 13h5l1 3h6l1-3h5"/>',
  download: '<path d="M12 3v12M7 10l5 5 5-5M4 20h16"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7"/>',
};
export const icon = (name) =>
  `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONS[name] || ''}</svg>`;

export const logoSvg = `<svg viewBox="0 0 32 32" aria-hidden="true"><rect width="32" height="32" rx="8" fill="#0f766e"/><path d="M4 17h6l3-8 5 15 3-7h7" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg>`;

export const loadingHtml = (text = 'Loading') => `<div class="loading"><div class="spinner"></div><span>${esc(text)}</span></div>`;
export const emptyHtml = (title, text = '') => `<div class="empty"><h3>${esc(title)}</h3><p>${esc(text)}</p></div>`;

export function toast(message, type = 'success') {
  const root = document.getElementById('toasts');
  const node = document.createElement('div');
  node.className = 'toast' + (type === 'error' ? ' error' : '');
  node.textContent = message;
  root.appendChild(node);
  setTimeout(() => node.remove(), type === 'error' ? 6500 : 3800);
}

export function debounce(fn, wait = 250) {
  let timer;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => fn(...args), wait);
  };
}

export function parseDate(value) {
  if (!value) return null;
  return new Date(value.length === 10 ? value + 'T00:00:00' : value);
}
export function fmtDate(value) {
  const d = parseDate(value);
  return d ? d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : '';
}
export function fmtDateTime(value) {
  const d = parseDate(value);
  return d ? d.toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '';
}
export const fmtLpa = (value) => `${Number(value).toFixed(2)} LPA`;

/** Returns {cls, text} describing how close a deadline (yyyy-MM-dd, inclusive) is. */
export function deadlineInfo(dateStr) {
  const end = new Date(dateStr + 'T23:59:59');
  const days = Math.ceil((end - new Date()) / 86400000);
  if (days < 0) return { cls: 'over', text: `Closed on ${fmtDate(dateStr)}` };
  if (days === 0) return { cls: 'soon', text: 'Closes today' };
  if (days <= 3) return { cls: 'soon', text: `Closes in ${days} day${days === 1 ? '' : 's'}` };
  return { cls: '', text: `Closes ${fmtDate(dateStr)}` };
}

// ------------------------------------------------------------------ modals

export function openModal({ title, bodyHtml, footerHtml = '', wide = false }) {
  const root = document.getElementById('modal-root');
  const back = document.createElement('div');
  back.className = 'modal-back';
  back.innerHTML = `
    <div class="modal ${wide ? 'wide' : ''}" role="dialog" aria-modal="true" aria-label="${esc(title)}">
      <div class="modal-head"><h2>${esc(title)}</h2><button type="button" class="icon-btn" data-close aria-label="Close">&times;</button></div>
      <div class="modal-body">${bodyHtml}</div>
      ${footerHtml ? `<div class="modal-foot">${footerHtml}</div>` : ''}
    </div>`;
  root.appendChild(back);
  const onKey = (e) => {
    if (e.key === 'Escape') close();
  };
  function close() {
    back.remove();
    document.removeEventListener('keydown', onKey);
  }
  document.addEventListener('keydown', onKey);
  back.addEventListener('mousedown', (e) => {
    if (e.target === back) close();
  });
  back.querySelectorAll('[data-close]').forEach((b) => b.addEventListener('click', close));
  const first = back.querySelector('input:not([type=hidden]), select, textarea');
  if (first) first.focus();
  return { el: back, close, body: back.querySelector('.modal-body') };
}

export function confirmDialog({ title, message, confirmText = 'Confirm', danger = false }) {
  return new Promise((resolve) => {
    let answered = false;
    const modal = openModal({
      title,
      bodyHtml: `<p>${esc(message)}</p>`,
      footerHtml: `<button type="button" class="btn secondary" data-close>Cancel</button><button type="button" class="btn ${danger ? 'danger' : ''}" data-ok>${esc(confirmText)}</button>`,
    });
    const ok = modal.el.querySelector('[data-ok]');
    ok.focus();
    ok.addEventListener('click', () => {
      answered = true;
      modal.close();
      resolve(true);
    });
    const watcher = new MutationObserver(() => {
      if (!document.body.contains(modal.el)) {
        watcher.disconnect();
        if (!answered) resolve(false);
      }
    });
    watcher.observe(document.getElementById('modal-root'), { childList: true });
  });
}

export async function withBusy(button, fn) {
  const original = button.innerHTML;
  button.disabled = true;
  button.innerHTML = '<span class="spinner"></span> Working';
  try {
    return await fn();
  } finally {
    button.disabled = false;
    button.innerHTML = original;
  }
}

// ------------------------------------------------------------------- forms

export function fieldHtml({ name, label, type = 'text', value = '', required = false, hint = '', attrs = '', full = false, options = null, list = '' }) {
  const id = 'fld-' + name;
  const req = required ? 'required' : '';
  let control;
  if (options) {
    control = `<select id="${id}" name="${name}" ${req} ${attrs}>${options
      .map((o) => `<option value="${esc(o.value)}" ${String(o.value) === String(value) ? 'selected' : ''}>${esc(o.label)}</option>`)
      .join('')}</select>`;
  } else if (type === 'textarea') {
    control = `<textarea id="${id}" name="${name}" ${req} ${attrs}>${esc(value)}</textarea>`;
  } else {
    control = `<input id="${id}" name="${name}" type="${type}" value="${esc(value)}" ${req} ${attrs} ${list ? `list="${list}"` : ''}>`;
  }
  return `<div class="field ${full ? 'full' : ''}"><label for="${id}">${esc(label)}${required ? '' : ' <span class="muted">(optional)</span>'}</label>${control}${hint ? `<span class="hint">${esc(hint)}</span>` : ''}<span class="err"></span></div>`;
}

export function readForm(form) {
  const out = {};
  new FormData(form).forEach((v, k) => {
    out[k] = typeof v === 'string' ? v.trim() : v;
  });
  return out;
}

export function showFormError(form, err) {
  form.querySelectorAll('.field.invalid').forEach((f) => {
    f.classList.remove('invalid');
    const e = f.querySelector('.err');
    if (e) e.textContent = '';
  });
  if (err && err.fieldErrors) {
    Object.entries(err.fieldErrors).forEach(([name, message]) => {
      const input = form.elements[name];
      const field = input && input.closest ? input.closest('.field') : null;
      if (field) {
        field.classList.add('invalid');
        const e = field.querySelector('.err');
        if (e) e.textContent = message;
      }
    });
  }
  const box = form.querySelector('[data-form-error]');
  if (box) {
    box.textContent = (err && err.message) || 'Something went wrong';
    box.classList.remove('hidden');
    box.scrollIntoView({ block: 'nearest' });
  }
}

/** Opens a modal containing a validated form. onSubmit(values, modal) should close the modal on success. */
export function formModal({ title, fieldsHtml, submitText, wide = false, onSubmit }) {
  const formId = 'form-' + Math.random().toString(36).slice(2, 9);
  const modal = openModal({
    title,
    wide,
    bodyHtml: `<form id="${formId}"><div class="form-error hidden" data-form-error></div>${fieldsHtml}</form>`,
    footerHtml: `<button type="button" class="btn secondary" data-close>Cancel</button><button type="submit" form="${formId}" class="btn">${esc(submitText)}</button>`,
  });
  const form = modal.el.querySelector('form');
  const submit = modal.el.querySelector('button[type=submit]');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!form.checkValidity()) {
      form.reportValidity();
      return;
    }
    try {
      await withBusy(submit, () => onSubmit(readForm(form), modal));
    } catch (err) {
      showFormError(form, err);
    }
  });
  return modal;
}

/**
 * Delete with a safety net: the server refuses to delete records that still have dependants
 * (HTTP 409 "Deleting will remove ..."); we then ask again and retry with force=true.
 */
export async function safeDelete(api, url, name) {
  const first = await confirmDialog({ title: `Delete ${name}?`, message: 'This cannot be undone.', confirmText: 'Delete', danger: true });
  if (!first) return false;
  try {
    await api.del(url);
    return true;
  } catch (err) {
    if (err.status === 409 && /will remove/i.test(err.message)) {
      const second = await confirmDialog({ title: 'Delete related records too?', message: err.message, confirmText: 'Delete everything', danger: true });
      if (!second) return false;
      await api.del(url + '?force=true');
      return true;
    }
    throw err;
  }
}
