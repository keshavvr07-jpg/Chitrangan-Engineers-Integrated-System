/* Shared helpers for every page: DOM shortcuts, formatting, API calls (with CSRF), toasts. */
(() => {
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const money = n => n == null ? '—' : '₹' + Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  const parseDate = d => { const s = String(d); return s.length === 10 ? new Date(s + 'T00:00:00') : new Date(s.replace(/(\.\d{3})\d+/, '$1')); };
  const fdate = d => d ? parseDate(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';
  const fdt = d => d ? parseDate(d).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';
  const label = s => s ? String(s).toLowerCase().replace(/_/g, ' ').replace(/^./, c => c.toUpperCase()) : '';
  const TONE = {
    NEW: 'grey', PLANNED: 'grey', DRAFT: 'grey', SUPERSEDED: 'grey', CLOSED: 'grey', LOW: 'grey', NORMAL: 'grey', PENDING: 'grey',
    IN_REVIEW: 'bronze', QUOTATION_SENT: 'bronze', SENT: 'bronze', IN_PROGRESS: 'bronze', ORDERED: 'bronze', ADJUSTMENT: 'bronze',
    HIGH: 'amber', REVISION_REQUESTED: 'amber', ON_HOLD: 'amber', PARTIALLY_PAID: 'amber', UNPAID: 'amber', LOW_STOCK: 'amber',
    ACCEPTED: 'green', COMPLETED: 'green', PROJECT_CREATED: 'green', RECEIVED: 'green', PAID: 'green', STOCK_IN: 'green',
    URGENT: 'red', REJECTED: 'red', CANCELLED: 'red', EXPIRED: 'red', OVERDUE: 'red', STOCK_OUT: 'red'
  };
  const pill = (status, text) => `<span class="pill tone-${TONE[status] || 'grey'}">${esc(text || label(status))}</span>`;
  const spinner = (t = 'Loading…') => `<div class="loading-block"><span class="spinner-lite"></span>${esc(t)}</div>`;
  const empty = (icon, text) => `<div class="empty"><i class="bi ${icon}"></i>${text}</div>`;
  const debounce = (fn, ms = 300) => { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; };
  const qs = k => new URLSearchParams(location.search).get(k);
  const bytes = n => n > 1048576 ? (n / 1048576).toFixed(1) + ' MB' : Math.max(1, Math.round(n / 1024)) + ' KB';
  const avatar = (url, name = 'User', cls = 'avatar-sm') => `<img class="avatar-img ${cls}" src="${esc(url || '/images/default-avatar.svg')}" alt="${esc(name)}" onerror="this.onerror=null;this.src='/images/default-avatar.svg'">`;

  function roleHome(role) {
    if (role === 'ADMIN') return '/admin/index.html';
    if (role === 'EMPLOYEE') return '/employee/index.html';
    if (role === 'SUPPLIER') return '/supplier/index.html';
    return '/portal/index.html';
  }

  function toast(msg, type = 'success') {
    let box = $('#toasts');
    if (!box) { box = document.createElement('div'); box.id = 'toasts'; document.body.appendChild(box); }
    const t = document.createElement('div');
    t.className = 'toast-lite ' + type; t.setAttribute('role', 'status'); t.textContent = msg;
    box.appendChild(t);
    setTimeout(() => { t.style.opacity = '0'; t.style.transition = 'opacity .3s'; setTimeout(() => t.remove(), 300); }, type === 'error' ? 6000 : 3500);
  }

  /** Every write first asks the server for a fresh CSRF token and sends it in the header it names. */
  async function api(url, opts = {}) {
    const method = (opts.method || 'GET').toUpperCase();
    const headers = { Accept: 'application/json' };
    let body;
    if (opts.body instanceof FormData) body = opts.body;
    else if (opts.form) body = new URLSearchParams(opts.form);
    else if (opts.body !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(opts.body); }
    if (method !== 'GET') {
      const t = await (await fetch('/api/csrf', { credentials: 'same-origin' })).json();
      headers[t.headerName] = t.token;
    }
    const res = await fetch(url, { method, headers, body, credentials: 'same-origin' });
    const text = await res.text();
    let data = null;
    if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
    if (!res.ok) {
      if (res.status === 401 && !opts.noRedirect && !/login\.html$/.test(location.pathname)) {
        location.href = '/login.html?next=' + encodeURIComponent(location.pathname + location.hash);
      }
      const err = new Error((data && (data.message || data.detail)) || 'Something went wrong (' + res.status + ').');
      err.status = res.status; err.fields = (data && data.errors) || {};
      throw err;
    }
    return data;
  }

  async function busy(btn, fn) {
    const html = btn.innerHTML; btn.disabled = true; btn.innerHTML = '<span class="spinner-lite"></span> ' + html;
    try { return await fn(); } finally { btn.disabled = false; btn.innerHTML = html; }
  }

  function showErrors(form, err) {
    $$('.is-invalid', form).forEach(e => e.classList.remove('is-invalid'));
    $$('.invalid-feedback.js', form).forEach(e => e.remove());
    Object.entries(err.fields || {}).forEach(([k, m]) => {
      const el = form.querySelector('[name="' + k + '"]');
      if (el) { el.classList.add('is-invalid'); const d = document.createElement('div'); d.className = 'invalid-feedback js'; d.textContent = m; el.insertAdjacentElement('afterend', d); }
    });
    toast(err.message, 'error');
  }

  async function signOut() { try { await api('/api/auth/logout', { method: 'POST', noRedirect: true }); } catch (e) { /* ignore */ } location.href = '/index.html'; }

  window.U = { $, $$, esc, money, fdate, fdt, label, pill, spinner, empty, debounce, qs, bytes, avatar, roleHome, toast, api, busy, showErrors, signOut, TONE };
})();
