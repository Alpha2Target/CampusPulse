// App shell: login, role based navigation, hash router.
import { api, onUnauthorized } from './api.js';
import { esc, icon, logoSvg, toast, withBusy, loadingHtml } from './ui.js';
import { adminNav, adminPages } from './admin.js';
import { studentNav, studentPages } from './student.js';

const app = document.getElementById('app');
let user = null;

function renderLogin(notice = '') {
  user = null;
  let mode = 'admin';
  app.innerHTML = `
    <main class="login">
      <section class="login-brand">
        <div class="logo">${logoSvg}<span>CampusPulse</span></div>
        <div>
          <h1>Know who can apply before they do.</h1>
          <p class="lead">Placement drives, eligibility rules and every application in one place. CGPA, backlogs, branch and deadlines are checked against live records.</p>
        </div>
        <div class="verdicts" aria-hidden="true">
          <div class="verdict ok"><strong>Eligible</strong><span>Meets CGPA, branch, backlog and batch requirements.</span></div>
          <div class="verdict no"><strong>Not eligible</strong><span>CGPA 6.40 is below the minimum of 7.00. You have 2 backlog(s); this drive allows at most 0.</span></div>
        </div>
        <div class="login-foot">Placement eligibility and tracking for campus placement cells.</div>
      </section>
      <section class="login-panel">
        <div class="login-box">
          <h2>Sign in</h2>
          <p>Use the account issued by your placement cell.</p>
          <div class="role-switch" role="group" aria-label="Account type">
            <button type="button" data-mode="admin" aria-pressed="true">Placement cell</button>
            <button type="button" data-mode="student" aria-pressed="false">Student</button>
          </div>
          <form id="login-form" novalidate>
            <div class="form-error ${notice ? '' : 'hidden'}" data-error>${esc(notice)}</div>
            <div class="field"><label for="username" data-user-label>Username</label>
              <input id="username" name="username" type="text" autocomplete="username" required autofocus></div>
            <div class="field"><label for="password">Password</label>
              <input id="password" name="password" type="password" autocomplete="current-password" required></div>
            <button class="btn block" type="submit">Sign in</button>
          </form>
          <div class="demo-hint" data-hint></div>
        </div>
      </section>
    </main>`;

  const label = app.querySelector('[data-user-label]');
  const hint = app.querySelector('[data-hint]');
  const setMode = (m) => {
    mode = m;
    app.querySelectorAll('[data-mode]').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.mode === m)));
    label.textContent = m === 'admin' ? 'Username' : 'Student ID';
    hint.innerHTML = m === 'admin'
      ? 'Default demo admin: <code>admin</code> / <code>Admin@123</code>. Set your own in application.properties.'
      : 'Demo student: <code>CP2025001</code> / <code>Student@123</code>. Log in with your Student ID.';
  };
  app.querySelectorAll('[data-mode]').forEach((b) => b.addEventListener('click', () => setMode(b.dataset.mode)));
  setMode(mode);

  const form = app.querySelector('#login-form');
  const errorBox = app.querySelector('[data-error]');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = form.username.value.trim();
    const password = form.password.value;
    if (!username || !password) {
      errorBox.textContent = 'Enter your username and password';
      errorBox.classList.remove('hidden');
      return;
    }
    errorBox.classList.add('hidden');
    try {
      user = await withBusy(form.querySelector('button[type=submit]'), () => api.post('/api/auth/login', { username, password }));
      location.hash = '#/dashboard';
      renderShell();
    } catch (err) {
      errorBox.textContent = err.message;
      errorBox.classList.remove('hidden');
    }
  });
}

function renderShell() {
  const isAdmin = user.role === 'ADMIN';
  const nav = isAdmin ? adminNav : studentNav;
  app.innerHTML = `
    <div class="shell">
      <aside class="sidebar">
        <div class="logo">${logoSvg}<span>CampusPulse</span></div>
        <nav class="nav" aria-label="Main">
          ${nav.map((n) => `<button type="button" data-nav="${n.key}">${icon(n.icon)}<span>${esc(n.label)}</span></button>`).join('')}
        </nav>
        <div class="sidebar-foot">
          <span class="who">${esc(user.displayName || user.username)}</span>
          <span class="role">${isAdmin ? 'Placement cell admin' : 'Student, ' + esc(user.username)}</span>
          <button type="button" class="btn sm" data-logout>Sign out</button>
        </div>
      </aside>
      <main class="main" id="view" tabindex="-1"></main>
    </div>`;
  app.querySelectorAll('[data-nav]').forEach((b) => b.addEventListener('click', () => {
    location.hash = '#/' + b.dataset.nav;
  }));
  app.querySelector('[data-logout]').addEventListener('click', logout);
  route();
}

let routeToken = 0;
async function route() {
  if (!user) return;
  const pages = user.role === 'ADMIN' ? adminPages : studentPages;
  let key = (location.hash.replace(/^#\//, '') || 'dashboard').split('?')[0];
  if (!pages[key]) key = 'dashboard';
  app.querySelectorAll('[data-nav]').forEach((b) => {
    if (b.dataset.nav === key) b.setAttribute('aria-current', 'page');
    else b.removeAttribute('aria-current');
  });
  const view = document.getElementById('view');
  if (!view) return;
  const token = ++routeToken;
  view.innerHTML = loadingHtml();
  try {
    await pages[key](view, user);
  } catch (err) {
    if (token !== routeToken || !user) return;
    view.innerHTML = `<div class="card"><div class="empty"><h3>Could not load this page</h3><p>${esc(err.message)}</p>
      <p style="margin-top:14px"><button class="btn secondary" data-retry>Try again</button></p></div></div>`;
    view.querySelector('[data-retry]').addEventListener('click', route);
  }
}

async function logout() {
  try {
    await api.post('/api/auth/logout');
  } catch (e) {
    // the session may already be gone; either way we return to the login page
  }
  location.hash = '';
  renderLogin();
}

window.addEventListener('hashchange', route);

onUnauthorized(() => {
  if (user) {
    document.getElementById('modal-root').innerHTML = '';
    renderLogin('Your session has expired. Please sign in again.');
  }
});

(async function start() {
  app.innerHTML = loadingHtml('Starting CampusPulse');
  try {
    user = await api.get('/api/auth/me');
    renderShell();
  } catch (err) {
    if (err.status === 401) {
      renderLogin();
    } else {
      renderLogin(err.status === 0 ? err.message : '');
      if (err.status !== 0) toast(err.message, 'error');
    }
  }
})();
