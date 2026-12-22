/* Shared dashboard shell: hash router, modal helper, profile photo manager, notifications, quotation rendering. */
(() => {
  const { $, $$, esc, money, fdate, fdt, label, pill, spinner, empty, avatar, api, toast, busy, showErrors, signOut } = U;
  const A = { routes: [], navCounts: {} };

  A.route = (pattern, title, fn) => A.routes.push({ re: new RegExp('^' + pattern.replace(/:\w+/g, '([^/]+)') + '$'), title, fn });

  async function render() {
    const path = (location.hash.slice(1) || '/').split('?')[0];
    const r = A.routes.find(x => x.re.test(path));
    const view = $('#view');
    $$('.side-nav a').forEach(a => { const h = a.getAttribute('href').replace('#', ''); a.classList.toggle('active', h === '/' ? path === '/' : path === h || path.startsWith(h + '/')); });
    $('#sidebar').classList.remove('open'); $('#scrim').classList.remove('on');
    if (!r) { view.innerHTML = '<div class="empty"><i class="bi bi-compass"></i>That page does not exist.</div>'; return; }
    $('#pageTitle').textContent = r.title; document.title = r.title + ' | ' + (A.appName || 'Chitrangan Enterprises');
    view.onclick = null; view.onchange = null; view.oninput = null;
    view.innerHTML = spinner();
    try { await r.fn(...path.match(r.re).slice(1)); }
    catch (e) { console.error(e); view.innerHTML = `<div class="alert-lite bad"><b>Could not load this page.</b> ${esc(e.message)}</div>`; }
    window.scrollTo(0, 0);
  }
  A.reload = render;

  A.refreshUserChrome = (u) => {
    if (!u) return;
    if (u.fullName || u.name) {
      const n = u.fullName || u.name;
      A.me.name = n;
      const un = $('#userName'); if (un) un.textContent = n;
      const tn = $('#topUserName'); if (tn) tn.textContent = n.split(' ')[0];
    }
    if (u.profilePhotoUrl) {
      A.me.profilePhotoUrl = u.profilePhotoUrl;
      A.me.hasProfilePhoto = !!u.hasProfilePhoto;
      $$('.js-my-avatar').forEach(img => { img.src = u.profilePhotoUrl; });
    }
  };

  A.refreshNotifBadge = async () => {
    try {
      const r = await api('/api/account/notifications/unread-count', { noRedirect: true });
      const n = r ? r.unread : 0;
      $$('.js-notif-badge').forEach(b => { b.textContent = n > 99 ? '99+' : String(n); b.hidden = n <= 0; });
    } catch (e) { /* ignore */ }
  };

  A.start = async name => {
    A.appName = name;
    const me = await api('/api/auth/me', { noRedirect: true });
    if (!me.authenticated) { location.href = '/login.html?next=' + encodeURIComponent(location.pathname + location.hash); return; }
    A.me = me;
    const un = $('#userName'); if (un) un.textContent = me.name;
    const ue = $('#userEmail'); if (ue) ue.textContent = me.email;
    const tn = $('#topUserName'); if (tn) tn.textContent = (me.name || '').split(' ')[0];
    $$('.js-my-avatar').forEach(img => { img.src = me.profilePhotoUrl || '/images/default-avatar.svg'; });
    $('#signOut').addEventListener('click', e => { e.preventDefault(); signOut(); });
    $('#menuBtn').addEventListener('click', () => { $('#sidebar').classList.toggle('open'); $('#scrim').classList.toggle('on'); });
    $('#scrim').addEventListener('click', () => { $('#sidebar').classList.remove('open'); $('#scrim').classList.remove('on'); });
    window.addEventListener('hashchange', render);
    await A.refreshNotifBadge();
    await render();
  };

  A.modal = {
    show(title, body, footer = '', size = '') {
      const mb = $('#appModalBody'); mb.onclick = null; mb.oninput = null; mb.onchange = null;
      $('#appModalTitle').textContent = title; mb.innerHTML = body; $('#appModalFooter').innerHTML = footer;
      $('#appModalFooter').style.display = footer ? '' : 'none';
      $('#appModalDialog').className = 'modal-dialog modal-dialog-centered modal-dialog-scrollable ' + size;
      bootstrap.Modal.getOrCreateInstance($('#appModal')).show();
    },
    hide() { bootstrap.Modal.getOrCreateInstance($('#appModal')).hide(); }
  };

  A.confirm = (title, message, ok = 'Confirm', danger = false) => new Promise(resolve => {
    A.modal.show(title, `<p class="mb-0">${esc(message)}</p>`, `<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn ${danger ? 'btn-danger-soft' : 'btn-bronze'}" id="cfmYes">${esc(ok)}</button>`);
    let yes = false;
    $('#cfmYes').addEventListener('click', () => { yes = true; resolve(true); A.modal.hide(); });
    $('#appModal').addEventListener('hidden.bs.modal', () => { if (!yes) resolve(false); }, { once: true });
  });

  A.bar = pct => `<div class="bar" role="progressbar" aria-valuenow="${pct}" aria-valuemin="0" aria-valuemax="100"><i style="width:${pct}%"></i></div>`;
  A.stat = (n, text, href, cls = '') => `<${href ? 'a href="' + href + '"' : 'div'} class="stat ${cls}"><b>${n}</b><span>${esc(text)}</span></${href ? 'a' : 'div'}>`;
  A.effective = q => q.expired ? 'EXPIRED' : q.status;
  A.filterTable = (input, table) => input.addEventListener('input', () => { const t = input.value.toLowerCase(); $$('tbody tr', table).forEach(r => { r.hidden = !r.textContent.toLowerCase().includes(t); }); });

  /** Reusable Profile Photo upload/preview/replace/remove widget for self or admin user management. */
  A.profilePhotoCard = (u, { uploadUrl = '/api/account/profile-photo', removeUrl = '/api/account/profile-photo', onUpdate } = {}) => {
    const id = 'pp_' + Math.random().toString(36).slice(2, 7);
    const html = `<div class="photo-uploader" id="${id}">
      <img class="avatar-img avatar-xl" id="${id}_prev" src="${esc(u.profilePhotoUrl || '/images/default-avatar.svg')}" alt="${esc(u.fullName)}" onerror="this.onerror=null;this.src='/images/default-avatar.svg'">
      <div class="flex-grow-1">
        <div class="fw-semibold mb-1">${u.hasProfilePhoto ? 'Current profile photo' : 'No profile photo uploaded'}</div>
        <div class="text-grey small mb-2">JPG, PNG or WebP &middot; max 5 MB. Preview updates before you save.</div>
        <div class="d-flex flex-wrap gap-2 align-items-center">
          <input type="file" id="${id}_file" accept="image/jpeg,image/png,image/webp" class="d-none">
          <label for="${id}_file" class="btn btn-soft btn-sm mb-0"><i class="bi bi-image"></i> Choose photo</label>
          <button type="button" class="btn btn-bronze btn-sm" id="${id}_save" hidden><i class="bi bi-cloud-upload"></i> Save photo</button>
          ${u.hasProfilePhoto ? `<button type="button" class="btn btn-danger-soft btn-sm" id="${id}_del"><i class="bi bi-trash"></i> Remove</button>` : ''}
        </div>
      </div>
    </div>`;
    const bind = () => {
      const inp = $('#' + id + '_file'), prev = $('#' + id + '_prev'), saveBtn = $('#' + id + '_save'), delBtn = $('#' + id + '_del');
      let selectedFile = null;
      if (inp) inp.addEventListener('change', () => {
        const f = inp.files[0]; if (!f) return;
        if (f.size > 5 * 1024 * 1024) { toast('Profile photo must be 5 MB or smaller.', 'error'); inp.value = ''; return; }
        if (!['image/jpeg', 'image/png', 'image/webp'].includes(f.type)) { toast('Only JPG, PNG or WebP images are allowed.', 'error'); inp.value = ''; return; }
        selectedFile = f;
        prev.src = URL.createObjectURL(f);
        saveBtn.hidden = false;
      });
      if (saveBtn) saveBtn.addEventListener('click', async () => {
        if (!selectedFile) return;
        const fd = new FormData(); fd.append('photo', selectedFile);
        await busy(saveBtn, async () => {
          try {
            const updated = await api(uploadUrl, { method: 'POST', body: fd });
            toast('Profile photo saved.');
            if (uploadUrl === '/api/account/profile-photo') A.refreshUserChrome(updated);
            if (onUpdate) onUpdate(updated);
          } catch (err) { toast(err.message, 'error'); }
        });
      });
      if (delBtn) delBtn.addEventListener('click', async () => {
        if (!await A.confirm('Remove profile photo?', 'Revert to the default avatar?', 'Remove photo', true)) return;
        await busy(delBtn, async () => {
          try {
            const updated = await api(removeUrl, { method: 'DELETE' });
            toast('Profile photo removed.');
            if (removeUrl === '/api/account/profile-photo') A.refreshUserChrome(updated);
            if (onUpdate) onUpdate(updated);
          } catch (err) { toast(err.message, 'error'); }
        });
      });
    };
    return { html, bind };
  };

  /** Shared Notifications screen for Admin, Customer, Employee, and Supplier dashboards. */
  A.renderNotifications = async (container) => {
    const list = await api('/api/account/notifications?limit=50');
    const iconMap = {
      TASK_ASSIGNED: 'bi-list-check', TASK_UPDATED: 'bi-check2-square',
      QUOTATION_SENT: 'bi-file-earmark-text', QUOTATION_DECIDED: 'bi-hand-thumbs-up',
      LOW_STOCK: 'bi-exclamation-triangle', PURCHASE_ORDER: 'bi-cart-check',
      INVOICE_CREATED: 'bi-receipt', PAYMENT_RECORDED: 'bi-cash-coin'
    };
    const unread = list.filter(n => !n.read).length;
    container.innerHTML = `<div class="panel"><div class="panel-h"><h2>Notifications ${unread ? `<span class="pill tone-bronze ms-1">${unread} unread</span>` : ''}</h2>
      ${unread ? '<button class="btn btn-soft btn-sm ms-auto" id="markAllRead"><i class="bi bi-check-all"></i> Mark all read</button>' : ''}</div>
      ${list.length ? list.map(n => `<div class="notif-item ${n.read ? '' : 'unread'}" data-nid="${n.id}">
        <div class="notif-ico"><i class="bi ${iconMap[n.type] || 'bi-bell'}"></i></div>
        <div class="flex-grow-1">
          <div class="d-flex flex-wrap justify-content-between gap-2"><b>${esc(n.title)}</b><small class="text-grey">${fdt(n.createdAt)}</small></div>
          <div class="text-grey small mt-1">${esc(n.message)}</div>
          <div class="mt-2 d-flex gap-2 align-items-center">
            ${n.link ? `<a class="btn btn-soft btn-sm" href="${esc(n.link)}">Open</a>` : ''}
            ${!n.read ? `<button class="btn btn-link btn-sm p-0 text-decoration-none js-read" data-id="${n.id}">Mark as read</button>` : '<span class="text-grey small">Read</span>'}
          </div>
        </div>
      </div>`).join('') : empty('bi-bell-slash', 'You have no notifications yet.')}</div>`;
    const allBtn = $('#markAllRead', container);
    if (allBtn) allBtn.onclick = async () => { await api('/api/account/notifications/read-all', { method: 'POST' }); await A.refreshNotifBadge(); A.reload(); };
    container.onclick = async ev => {
      const b = ev.target.closest('.js-read'); if (!b) return;
      await api('/api/account/notifications/' + b.dataset.id + '/read', { method: 'POST' });
      await A.refreshNotifBadge();
      A.reload();
    };
  };

  /** Shared Profile & Password screen with Profile Photo upload/replace/remove. */
  A.renderProfilePage = async (container, extraReadOnly = []) => {
    const u = await api('/api/account/profile');
    const photoWidget = A.profilePhotoCard(u, { onUpdate: () => A.reload() });
    const extras = extraReadOnly.filter(([, v]) => v).map(([k, v]) => `<div class="col-md-6"><label class="form-label">${esc(k)}</label><input class="form-control" value="${esc(v)}" disabled></div>`).join('');
    container.innerHTML = `<div class="row g-3">
      <div class="col-12"><div class="panel"><div class="panel-h"><h2>Profile photo</h2></div><div class="panel-b">${photoWidget.html}</div></div></div>
      <div class="col-lg-7"><div class="panel"><div class="panel-h"><h2>Your details</h2></div><div class="panel-b"><form id="pf" novalidate><div class="row g-3">
        <div class="col-md-6"><label class="form-label">Email (sign-in)</label><input class="form-control" value="${esc(u.email)}" disabled></div>
        <div class="col-md-6"><label class="form-label">Role</label><input class="form-control" value="${esc(label(u.role))}" disabled></div>
        ${extras}
        <div class="col-md-6"><label class="form-label" for="pn">Full name</label><input class="form-control" id="pn" name="fullName" value="${esc(u.fullName)}" required maxlength="100"></div>
        <div class="col-md-6"><label class="form-label" for="pp">Phone</label><input class="form-control" id="pp" name="phone" value="${esc(u.phone)}" required maxlength="20"></div>
        <div class="col-12"><label class="form-label" for="pc">Company</label><input class="form-control" id="pc" name="companyName" value="${esc(u.companyName || '')}" maxlength="150"></div>
        <div class="col-12"><label class="form-label" for="pa">Address</label><textarea class="form-control" id="pa" name="address" rows="2" maxlength="500">${esc(u.address || '')}</textarea></div>
        <div class="col-12"><button class="btn btn-bronze" type="submit">Save changes</button></div>
      </div></form></div></div></div>
      <div class="col-lg-5"><div class="panel"><div class="panel-h"><h2>Change password</h2></div><div class="panel-b"><form id="pw" novalidate>
        <div class="mb-3"><label class="form-label" for="cp">Current password</label><input class="form-control" id="cp" name="currentPassword" type="password" required autocomplete="current-password"></div>
        <div class="mb-3"><label class="form-label" for="np">New password</label><input class="form-control" id="np" name="newPassword" type="password" required autocomplete="new-password"><div class="form-text">8+ characters with letters and numbers.</div></div>
        <button class="btn btn-charcoal" type="submit">Update password</button>
      </form></div></div></div>
    </div>`;
    photoWidget.bind();
    $('#pf').onsubmit = async ev => {
      ev.preventDefault(); const f = ev.target;
      await busy($('button', f), async () => {
        try {
          const updated = await api('/api/account/profile', { method: 'PUT', body: { fullName: f.elements.fullName.value, phone: f.elements.phone.value, companyName: f.elements.companyName.value, address: f.elements.address.value } });
          toast('Your details have been saved.');
          A.refreshUserChrome(updated);
        } catch (err) { showErrors(f, err); }
      });
    };
    $('#pw').onsubmit = async ev => {
      ev.preventDefault(); const f = ev.target;
      await busy($('button', f), async () => {
        try {
          await api('/api/account/password', { method: 'POST', body: { currentPassword: f.elements.currentPassword.value, newPassword: f.elements.newPassword.value } });
          toast('Password updated.'); f.reset();
        } catch (err) { showErrors(f, err); }
      });
    };
  };

  A.quoteTable = q => {
    const rows = q.items.map(i => `<tr><td>${label(i.costType)}</td><td>${esc(i.description)}</td><td class="text-end">${Number(i.quantity)}${i.unit ? ' ' + esc(i.unit) : ''}</td><td class="text-end">${money(i.unitRate)}</td><td class="text-end">${money(i.amount)}</td></tr>`).join('');
    const line = (l, v, minus) => Number(v) ? `<div><span>${l}</span><span>${minus ? '− ' : ''}${money(v)}</span></div>` : '';
    return `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Type</th><th>Description</th><th class="text-end">Qty</th><th class="text-end">Rate</th><th class="text-end">Amount</th></tr></thead><tbody>${rows}</tbody></table></div>
      <div class="sum mt-3"><div><span>Material cost</span><span>${money(q.materialCost)}</span></div><div><span>Labour cost</span><span>${money(q.labourCost)}</span></div>
      ${line('Transportation', q.transportation)}${line('Installation', q.installation)}${line('Other charges', q.otherCharges)}${line('Discount', q.discount, true)}
      <div><span>Subtotal</span><span>${money(q.subtotal)}</span></div><div><span>GST (${Number(q.gstPercent)}%)</span><span>${money(q.gstAmount)}</span></div>
      <div class="total"><span>Total</span><span>${money(q.total)}</span></div></div>`;
  };

  A.quoteBox = (q, foot = '') => {
    const eff = A.effective(q);
    const notes = [
      q.validUntil ? `<span class="text-grey small">Valid until ${fdate(q.validUntil)}</span>` : '',
      q.terms ? `<div class="note"><b>Terms:</b> ${esc(q.terms)}</div>` : '',
      q.customerComment ? `<div class="note"><b>Customer comment:</b> ${esc(q.customerComment)}</div>` : '',
      q.overrideReason ? `<div class="note warn"><b>Admin override</b> by ${esc(q.overriddenBy)} on ${fdt(q.overriddenAt)}. Reason: ${esc(q.overrideReason)}</div>` : '',
      q.decidedAt && !q.overrideReason ? `<div class="text-grey small mt-2">Decision recorded ${fdt(q.decidedAt)}${q.decidedBy ? ' by ' + esc(q.decidedBy) : ''}.</div>` : ''
    ].join('');
    return `<div class="quote-box ${['SENT', 'ACCEPTED'].includes(q.status) ? 'live' : ''}" data-q="${q.id}"><div class="qh"><div><b>${esc(q.quotationNo)}</b> <span class="text-grey">&middot; Revision ${q.revisionNo}</span></div><div>${pill(eff)}</div></div>
      <div class="qb">${A.quoteTable(q)}<div class="mt-3">${notes}</div></div>${foot ? `<div class="qf">${foot}</div>` : ''}</div>`;
  };

  window.A = A;
})();
