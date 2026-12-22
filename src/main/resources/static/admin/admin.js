/* Admin console core: Dashboard with analytics & charts, Enquiries & Quotations, Projects, Customers (with photos), Catalog, Gallery, Messages, Settings, Activity. */
(() => {
  const { $, $$, esc, money, fdate, fdt, label, pill, empty, spinner, debounce, avatar, api, toast, busy, showErrors, bytes } = U;
  const view = () => $('#view');
  const goto = h => { location.hash = h; };
  const table = (rows, head, cls = '') => `<div class="tbl-wrap"><table class="tbl ${cls}"><thead><tr>${head.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows}</tbody></table></div>`;
  const clickRows = el => { el.onclick = e => { const r = e.target.closest('tr[data-href]'); if (r && !e.target.closest('a,button')) goto(r.dataset.href); }; };
  const hashParam = k => new URLSearchParams(location.hash.split('?')[1] || '').get(k) || '';
  const btn = (act, id, text, cls = 'btn-soft') => `<button type="button" class="btn ${cls} btn-sm" data-act="${act}" data-id="${id}">${text}</button>`;
  const opts = (list, cur) => list.map(([v, t]) => `<option value="${v}" ${String(v) === String(cur) ? 'selected' : ''}>${esc(t)}</option>`).join('');
  const setBadge = n => { const b = $('#msgBadge'); if (b) { b.hidden = !n; b.textContent = n; } };
  const pager = p => `<div class="d-flex align-items-center justify-content-between p-3 border-top"><span class="text-grey small">${p.totalElements} record${p.totalElements === 1 ? '' : 's'} &middot; page ${p.totalPages ? p.page + 1 : 0} of ${p.totalPages}</span><div class="btn-group"><button class="btn btn-soft btn-sm" data-p="${p.page - 1}" ${p.page <= 0 ? 'disabled' : ''}>Previous</button><button class="btn btn-soft btn-sm" data-p="${p.page + 1}" ${p.page + 1 >= p.totalPages ? 'disabled' : ''}>Next</button></div></div>`;
  const ENQ_STATUS = ['NEW', 'IN_REVIEW', 'QUOTATION_SENT', 'ACCEPTED', 'REJECTED', 'PROJECT_CREATED', 'CLOSED'];
  const PRJ_STATUS = ['PLANNED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'CANCELLED'];
  const statusOpts = (list, cur) => opts(list.map(s => [s, label(s)]), cur);

  // Share helpers with admin-modules.js
  A._adm = { view, goto, table, clickRows, hashParam, btn, opts, setBadge, pager, statusOpts };

  // ---------------------------------------------------------------- dashboard
  A.route('/', 'Dashboard', async () => {
    const [d, an] = await Promise.all([api('/api/admin/dashboard'), api('/api/admin/analytics')]);
    setBadge(d.unreadMessages);
    const rec = d.recent.map(a => `<li><b>${esc(label(a.action))}</b> ${a.details ? '<span class="text-grey">&mdash; ' + esc(a.details) + '</span>' : ''}<br><small>${fdt(a.createdAt)} &middot; ${esc(a.actor)}</small></li>`).join('');
    const welcome = `<div class="welcome-banner">
      ${avatar(A.me.profilePhotoUrl, A.me.name, 'avatar-lg js-my-avatar')}
      <div>
        <h2>Chitrangan Enterprises Operations</h2>
        <p>Live overview across customers, staff, fabrication projects, inventory, purchase orders, and GST billing.</p>
      </div>
      <div class="ms-auto d-flex flex-wrap gap-2">
        <a class="btn btn-bronze btn-sm" href="#/enquiries"><i class="bi bi-inbox"></i> Enquiries</a>
        <a class="btn btn-soft btn-sm" href="#/inventory"><i class="bi bi-box-seam"></i> Inventory</a>
        <a class="btn btn-soft btn-sm" href="#/finance"><i class="bi bi-receipt"></i> Billing</a>
      </div>
    </div>`;
    view().innerHTML = `${welcome}
      <div class="stat-grid">
        ${A.stat(d.customers, 'Customers', '#/customers')}
        ${A.stat(an.employees, 'Employees', '#/employees')}
        ${A.stat(an.suppliers, 'Suppliers', '#/suppliers')}
        ${A.stat(d.newEnquiries, 'New enquiries', '#/enquiries?status=NEW', d.newEnquiries ? 'accent-copper' : '')}
        ${A.stat(d.pendingQuotations, 'Pending quotations', '#/enquiries?status=QUOTATION_SENT')}
        ${A.stat(d.activeProjects, 'Active projects', '#/projects', 'accent-sage')}
        ${A.stat(an.openTasks, 'Open employee tasks', '#/tasks')}
        ${A.stat(an.lowStockMaterials, 'Low-stock alerts', '#/inventory', an.lowStockMaterials ? 'accent-amber' : '')}
        ${A.stat(an.openPurchaseOrders, 'Open purchase orders', '#/purchase-orders')}
        ${A.stat(money(an.totalBilled), 'Total billed', '#/finance')}
        ${A.stat(money(an.totalCollected), 'Collected payments', '#/finance', 'accent-sage')}
        ${A.stat(money(an.totalOutstanding), 'Outstanding balance', '#/finance', Number(an.totalOutstanding) > 0 ? 'accent-amber' : '')}
      </div>
      <div class="row g-3 mb-3">
        <div class="col-lg-7"><div class="panel mb-0"><div class="panel-h"><h2>Operations overview</h2></div><div class="panel-b"><div class="chart-wrap"><canvas id="opsChart"></canvas></div></div></div></div>
        <div class="col-lg-5"><div class="panel mb-0"><div class="panel-h"><h2>Billing &amp; collections</h2></div><div class="panel-b"><div class="chart-wrap"><canvas id="finChart"></canvas></div></div></div></div>
      </div>
      <div class="panel"><div class="panel-h"><h2>Recent activity</h2><a class="ms-auto small" href="#/activity">Full log</a></div><div class="panel-b">${rec ? `<ul class="timeline">${rec}</ul>` : empty('bi-clock-history', 'Nothing has happened yet.')}</div></div>`;
    if (window.Chart) {
      new Chart($('#opsChart'), {
        type: 'bar',
        data: {
          labels: ['Enquiries', 'Active Projects', 'Open Tasks', 'Low Stock', 'Open POs', 'Invoices'],
          datasets: [{
            label: 'Count',
            data: [d.enquiries, d.activeProjects, an.openTasks, an.lowStockMaterials, an.openPurchaseOrders, an.totalInvoices],
            backgroundColor: ['#1E3243', '#2E6A4E', '#B56F3C', '#A6631B', '#4A6275', '#6E4A2E'],
            borderRadius: 6
          }]
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } }
      });
      const col = Number(an.totalCollected || 0), out = Number(an.totalOutstanding || 0);
      new Chart($('#finChart'), {
        type: 'doughnut',
        data: {
          labels: ['Collected (₹)', 'Outstanding (₹)'],
          datasets: [{ data: (col === 0 && out === 0) ? [1, 0] : [col, out], backgroundColor: (col === 0 && out === 0) ? ['#E7E2D8', '#E7E2D8'] : ['#2E6A4E', '#B56F3C'], borderWidth: 0 }]
        },
        options: { responsive: true, maintainAspectRatio: false, cutout: '64%', plugins: { legend: { position: 'bottom' } } }
      });
    }
  });

  // ---------------------------------------------------------------- enquiries
  A.route('/enquiries', 'Enquiries & Quotes', async () => {
    const st = { status: hashParam('status'), q: '', page: 0 };
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Enquiries</h2><select id="fs" class="form-select form-select-sm ms-auto" style="width:auto"><option value="">All statuses</option>${statusOpts(ENQ_STATUS, st.status)}</select><input id="fq" class="form-control form-control-sm search" type="search" placeholder="Search number, title, customer"></div><div id="list"></div></div>`;
    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/enquiries?status=${st.status}&q=${encodeURIComponent(st.q)}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(e => `<tr class="click" data-href="#/enquiries/${e.id}"><td><b>${esc(e.enquiryNo)}</b></td><td>${esc(e.title)}<div class="text-grey small">${esc(e.services.length > 80 ? e.services.slice(0, 80) + '…' : e.services)}</div></td><td>${esc(e.customerName)}<div class="text-grey small">${esc(e.customerEmail)}</div></td><td>${pill(e.status)}</td><td>${pill(e.priority)}</td><td>${fdate(e.createdAt)}</td></tr>`).join(''), ['No.', 'Enquiry', 'Customer', 'Status', 'Priority', 'Received']) + pager(p) : empty('bi-inbox', 'No enquiries match.');
      clickRows($('#list')); $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
    };
    $('#fs').onchange = e => { st.status = e.target.value; st.page = 0; load(); };
    $('#fq').oninput = debounce(e => { st.q = e.target.value; st.page = 0; load(); });
    await load();
  });

  A.route('/enquiries/:id', 'Enquiry', async id => { drawEnquiry(await api('/api/admin/enquiries/' + id)); });

  function drawEnquiry(e) {
    $('#pageTitle').textContent = e.enquiryNo;
    const manual = ['NEW', 'IN_REVIEW', 'CLOSED'];
    const stOpts = [...new Set([e.status, ...manual])].map(s => `<option value="${s}" ${s === e.status ? 'selected' : ''} ${manual.includes(s) ? '' : 'disabled'}>${label(s)}</option>`).join('');
    const files = e.attachments.map(a => `<a class="d-block" href="/api/admin/enquiries/${e.id}/attachments/${a.id}"><i class="bi bi-paperclip"></i> ${esc(a.originalName)} <span class="text-grey small">(${bytes(a.sizeBytes)})</span></a>`).join('') || '<span class="text-grey">None</span>';
    const actions = q => {
      const b = [`<a class="btn btn-soft btn-sm" href="/api/admin/quotations/${q.id}/pdf" target="_blank"><i class="bi bi-file-earmark-pdf"></i> PDF</a>`];
      if (q.status === 'DRAFT') b.push(btn('edit', q.id, 'Edit draft'), btn('send', q.id, 'Send to customer', 'btn-bronze'));
      if (['SENT', 'REJECTED', 'REVISION_REQUESTED'].includes(q.status)) b.push(btn('revise', q.id, q.expired ? 'Renew (new revision)' : 'New revision'));
      if (q.status === 'SENT') b.push(btn('override', q.id, 'Decide on customer’s behalf', 'btn-line'));
      if (q.status === 'ACCEPTED') {
        b.push(e.projectId ? `<a class="btn btn-bronze btn-sm" href="#/projects/${e.projectId}">Open project ${esc(e.projectNo)}</a>` : btn('project', q.id, 'Create project', 'btn-bronze'));
        b.push(btn('invoice', q.id, '<i class="bi bi-receipt"></i> Create Invoice', 'btn-charcoal'));
      }
      return b.join('');
    };
    const quotes = e.quotations.length ? e.quotations.map(q => A.quoteBox(q, actions(q))).join('') : empty('bi-receipt', 'No quotation yet.');
    const canQuote = e.quotations.length === 0 && e.status !== 'CLOSED';
    view().innerHTML = `<a href="#/enquiries" class="btn btn-soft btn-sm mb-3"><i class="bi bi-arrow-left"></i> All enquiries</a>
      <div class="row g-3"><div class="col-xl-8">
        <div class="panel"><div class="panel-h"><h2>${esc(e.title)}</h2><span class="ms-auto">${pill(e.status)} ${pill(e.priority)}</span></div><div class="panel-b"><dl class="kv">
          <dt>Services</dt><dd>${esc(e.services)}</dd><dt>Description</dt><dd style="white-space:pre-wrap">${esc(e.description)}</dd><dt>Site address</dt><dd style="white-space:pre-wrap">${esc(e.siteAddress)}</dd>
          <dt>Received</dt><dd>${fdt(e.createdAt)}</dd><dt>Attachments</dt><dd>${files}</dd></dl></div></div>
        <div class="panel"><div class="panel-h"><h2>Quotations</h2>${canQuote ? '<button class="btn btn-bronze btn-sm ms-auto" data-act="create" data-id="0"><i class="bi bi-plus-lg"></i> Create quotation</button>' : ''}</div><div class="panel-b">${quotes}</div></div>
      </div><div class="col-xl-4">
        <div class="panel"><div class="panel-h"><h2>Customer</h2></div><div class="panel-b"><b>${esc(e.customerName)}</b><div><a href="mailto:${esc(e.customerEmail)}">${esc(e.customerEmail)}</a></div><div>${esc(e.customerPhone)}</div></div></div>
        <div class="panel"><div class="panel-h"><h2>Manage enquiry</h2></div><div class="panel-b"><form id="ef" novalidate><div class="row g-3">
          <div class="col-6"><label class="form-label" for="efs">Status</label><select class="form-select" id="efs" name="status">${stOpts}</select></div>
          <div class="col-6"><label class="form-label" for="efp">Priority</label><select class="form-select" id="efp" name="priority">${statusOpts(['LOW', 'NORMAL', 'HIGH', 'URGENT'], e.priority)}</select></div>
          <div class="col-12"><label class="form-label" for="eff">Follow-up date</label><input class="form-control" id="eff" name="followUpDate" type="date" value="${esc(e.followUpDate || '')}"></div>
          <div class="col-12"><label class="form-label" for="efr">Internal remarks (customer cannot see)</label><textarea class="form-control" id="efr" name="adminRemarks" rows="4" maxlength="2000">${esc(e.adminRemarks || '')}</textarea></div>
          <div class="col-12"><button class="btn btn-charcoal" type="submit">Save</button></div></div></form>
          <div class="form-text mt-2">Statuses such as Quotation sent, Accepted and Project created change automatically as the workflow moves.</div></div></div>
      </div></div>`;
    $('#ef').onsubmit = async ev => { ev.preventDefault(); const f = ev.target; await busy($('button', f), async () => { try { drawEnquiry(await api('/api/admin/enquiries/' + e.id, { method: 'PUT', body: { status: f.elements.status.value, priority: f.elements.priority.value, followUpDate: f.elements.followUpDate.value || null, adminRemarks: f.elements.adminRemarks.value } })); toast('Enquiry saved.'); } catch (err) { showErrors(f, err); } }); };
    view().onclick = async ev => {
      const b = ev.target.closest('button[data-act]'); if (!b) return;
      const q = e.quotations.find(x => String(x.id) === b.dataset.id), act = b.dataset.act;
      const run = async (fn, ok) => { try { await fn(); toast(ok); drawEnquiry(await api('/api/admin/enquiries/' + e.id)); } catch (err) { toast(err.message, 'error'); } };
      if (act === 'create') return builder(e, null);
      if (act === 'edit') return builder(e, q);
      if (act === 'send') { if (await A.confirm('Send to customer?', `${q.quotationNo} revision ${q.revisionNo} (${money(q.total)}) will become visible to the customer and can no longer be edited.`, 'Send quotation')) run(() => api(`/api/admin/quotations/${q.id}/send`, { method: 'POST', body: {} }), 'Quotation sent to the customer.'); return; }
      if (act === 'revise') { if (await A.confirm('Create a new revision?', 'A copy of this quotation is created as an editable draft. The customer keeps seeing the current one until you send the revision, which they must approve again.', 'Create revision')) run(() => api(`/api/admin/quotations/${q.id}/revise`, { method: 'POST', body: {} }), 'Draft revision created. Edit it and send when ready.'); return; }
      if (act === 'override') return overrideModal(e, q);
      if (act === 'project') return projectModal(e, q);
      if (act === 'invoice') {
        if (await A.confirm('Generate tax invoice?', `Create an invoice from ${q.quotationNo} for ${money(q.total)}?`, 'Generate Invoice')) {
          try {
            const inv = await api(`/api/admin/quotations/${q.id}/invoice`, { method: 'POST', body: {} });
            toast(`Invoice ${inv.invoiceNo} created.`);
            goto('#/finance');
          } catch (err) { toast(err.message, 'error'); }
        }
      }
    };
  }

  function overrideModal(e, q) {
    A.modal.show('Decide on the customer’s behalf', `<div class="alert-lite mb-3">Use this only when the customer has confirmed outside the portal (for example by phone). Your name, the time and your reason are recorded in the audit log and shown on the quotation.</div>
      <div class="mb-3"><label class="form-label" for="ovd">Decision</label><select class="form-select" id="ovd"><option value="ACCEPTED">Mark as accepted</option><option value="REJECTED">Mark as rejected</option></select></div>
      <div><label class="form-label" for="ovr">Reason (required, at least 10 characters)</label><textarea class="form-control" id="ovr" rows="3" maxlength="500"></textarea></div>`,
      '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="ovGo">Record decision</button>');
    $('#ovGo').onclick = async ev => { await busy(ev.currentTarget, async () => { try { await api(`/api/admin/quotations/${q.id}/override`, { method: 'POST', body: { decision: $('#ovd').value, reason: $('#ovr').value } }); A.modal.hide(); toast('Decision recorded.'); drawEnquiry(await api('/api/admin/enquiries/' + e.id)); } catch (err) { toast(err.message, 'error'); } }); };
  }

  function projectModal(e, q) {
    A.modal.show('Create project', `<p class="text-grey">From ${esc(q.quotationNo)} revision ${q.revisionNo}. Contract value ${money(q.total)} is copied from the accepted quotation and will not change.</p>
      <div class="row g-3"><div class="col-12"><label class="form-label" for="pt">Project title</label><input class="form-control" id="pt" value="${esc(e.title)}" maxlength="150"></div>
      <div class="col-md-6"><label class="form-label" for="ps">Start date</label><input class="form-control" id="ps" type="date"></div><div class="col-md-6"><label class="form-label" for="pe">Expected completion</label><input class="form-control" id="pe" type="date"></div>
      <div class="col-12"><label class="form-label" for="pa">Site address</label><textarea class="form-control" id="pa" rows="2" maxlength="500">${esc(e.siteAddress)}</textarea></div></div>`,
      '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="pjGo">Create project</button>');
    $('#pjGo').onclick = async ev => { await busy(ev.currentTarget, async () => { try { const p = await api(`/api/admin/quotations/${q.id}/project`, { method: 'POST', body: { title: $('#pt').value, startDate: $('#ps').value || null, expectedCompletion: $('#pe').value || null, siteAddress: $('#pa').value } }); A.modal.hide(); toast('Project ' + p.projectNo + ' created.'); goto('#/projects/' + p.id); } catch (err) { toast(err.message, 'error'); } }); };
  }

  // ---- quotation builder
  function builder(e, q) {
    const d = q || { items: [{ costType: 'MATERIAL', description: '', quantity: 1, unit: '', unitRate: '' }], transportation: 0, installation: 0, otherCharges: 0, discount: 0, gstPercent: 18, validUntil: new Date(Date.now() + 15 * 864e5).toISOString().slice(0, 10), terms: '' };
    const row = i => `<tr><td><select class="form-select form-select-sm it-type"><option value="MATERIAL" ${i.costType === 'MATERIAL' ? 'selected' : ''}>Material</option><option value="LABOUR" ${i.costType === 'LABOUR' ? 'selected' : ''}>Labour</option></select></td>
      <td><input class="form-control form-control-sm it-desc" value="${esc(i.description)}" maxlength="300" placeholder="Description"></td><td style="width:90px"><input class="form-control form-control-sm it-qty" type="number" min="0.001" step="0.001" value="${esc(i.quantity)}"></td>
      <td style="width:90px"><input class="form-control form-control-sm it-unit" value="${esc(i.unit || '')}" maxlength="30" placeholder="unit"></td><td style="width:120px"><input class="form-control form-control-sm it-rate" type="number" min="0" step="0.01" value="${esc(i.unitRate)}"></td>
      <td class="text-end it-amt" style="width:110px">0.00</td><td><button type="button" class="btn btn-danger-soft btn-sm it-del" aria-label="Remove line">&times;</button></td></tr>`;
    const num = id => Number($('#' + id).value) || 0;
    A.modal.show((q ? 'Edit draft ' + q.quotationNo + ' rev ' + q.revisionNo : 'New quotation for ' + e.enquiryNo),
      `<div class="tbl-wrap"><table class="tbl item-table"><thead><tr><th>Type</th><th>Description</th><th>Qty</th><th>Unit</th><th>Rate (₹)</th><th class="text-end">Amount</th><th></th></tr></thead><tbody id="itemBody">${d.items.map(row).join('')}</tbody></table></div>
       <button type="button" class="btn btn-soft btn-sm mt-2" id="addRow"><i class="bi bi-plus-lg"></i> Add line</button>
       <div class="row g-3 mt-2"><div class="col-6 col-md-3"><label class="form-label" for="qTrans">Transportation</label><input class="form-control" id="qTrans" type="number" min="0" step="0.01" value="${esc(d.transportation)}"></div>
       <div class="col-6 col-md-3"><label class="form-label" for="qInst">Installation</label><input class="form-control" id="qInst" type="number" min="0" step="0.01" value="${esc(d.installation)}"></div>
       <div class="col-6 col-md-3"><label class="form-label" for="qOther">Other charges</label><input class="form-control" id="qOther" type="number" min="0" step="0.01" value="${esc(d.otherCharges)}"></div>
       <div class="col-6 col-md-3"><label class="form-label" for="qDisc">Discount</label><input class="form-control" id="qDisc" type="number" min="0" step="0.01" value="${esc(d.discount)}"></div>
       <div class="col-6 col-md-3"><label class="form-label" for="qGst">GST %</label><input class="form-control" id="qGst" type="number" min="0" max="100" step="0.01" value="${esc(d.gstPercent)}"></div>
       <div class="col-6 col-md-3"><label class="form-label" for="qValid">Valid until</label><input class="form-control" id="qValid" type="date" value="${esc(d.validUntil || '')}"></div>
       <div class="col-12 col-md-6"><div class="sum" id="liveSum" style="margin:0"></div></div>
       <div class="col-12"><label class="form-label" for="qTerms">Terms (shown to the customer)</label><textarea class="form-control" id="qTerms" rows="2" maxlength="2000" placeholder="Payment schedule, scope exclusions, warranty">${esc(d.terms || '')}</textarea></div></div>`,
      '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-charcoal" id="qSave">Save draft</button><button class="btn btn-bronze" id="qSend">Save and send to customer</button>', 'modal-xl');
    const recalc = () => {
      let mat = 0, lab = 0;
      $$('#itemBody tr').forEach(r => { const a = (Number($('.it-qty', r).value) || 0) * (Number($('.it-rate', r).value) || 0); $('.it-amt', r).textContent = a.toFixed(2); if ($('.it-type', r).value === 'LABOUR') lab += a; else mat += a; });
      const sub = mat + lab + num('qTrans') + num('qInst') + num('qOther') - num('qDisc'), gst = sub * num('qGst') / 100;
      $('#liveSum').innerHTML = `<div><span>Material</span><span>${money(mat)}</span></div><div><span>Labour</span><span>${money(lab)}</span></div><div><span>Subtotal</span><span>${money(sub)}</span></div><div><span>GST</span><span>${money(gst)}</span></div><div class="total"><span>Total (preview)</span><span>${money(sub + gst)}</span></div>`;
    };
    const body = $('#appModalBody');
    body.oninput = recalc;
    body.onclick = ev => { if (ev.target.closest('.it-del')) { if ($$('#itemBody tr').length > 1) { ev.target.closest('tr').remove(); recalc(); } } if (ev.target.closest('#addRow')) { $('#itemBody').insertAdjacentHTML('beforeend', row({ costType: 'MATERIAL', description: '', quantity: 1, unit: '', unitRate: '' })); recalc(); } };
    recalc();
    const payload = () => ({ items: $$('#itemBody tr').map(r => ({ costType: $('.it-type', r).value, description: $('.it-desc', r).value.trim(), quantity: $('.it-qty', r).value, unit: $('.it-unit', r).value.trim(), unitRate: $('.it-rate', r).value })), transportation: num('qTrans'), installation: num('qInst'), otherCharges: num('qOther'), discount: num('qDisc'), gstPercent: $('#qGst').value, validUntil: $('#qValid').value || null, terms: $('#qTerms').value });
    const save = send => async ev => {
      await busy(ev.currentTarget, async () => {
        try {
          const saved = q ? await api('/api/admin/quotations/' + q.id, { method: 'PUT', body: payload() }) : await api(`/api/admin/enquiries/${e.id}/quotations`, { method: 'POST', body: payload() });
          if (send) await api(`/api/admin/quotations/${saved.id}/send`, { method: 'POST', body: {} });
          A.modal.hide(); toast(send ? 'Quotation saved and sent to the customer.' : 'Draft saved.'); drawEnquiry(await api('/api/admin/enquiries/' + e.id));
        } catch (err) { toast(err.message, 'error'); }
      });
    };
    $('#qSave').onclick = save(false); $('#qSend').onclick = save(true);
  }

  // ---------------------------------------------------------------- projects
  A.route('/projects', 'Projects', async () => {
    const st = { status: '', q: '', page: 0 };
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Projects</h2><select id="fs" class="form-select form-select-sm ms-auto" style="width:auto"><option value="">All statuses</option>${statusOpts(PRJ_STATUS, '')}</select><input id="fq" class="form-control form-control-sm search" type="search" placeholder="Search number, title, customer"></div><div id="list"></div></div>`;
    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/projects?status=${st.status}&q=${encodeURIComponent(st.q)}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(x => `<tr class="click" data-href="#/projects/${x.id}"><td><b>${esc(x.projectNo)}</b></td><td>${esc(x.title)}</td><td>${esc(x.customerName)}</td><td>${pill(x.status)}</td><td style="min-width:140px">${A.bar(x.progressPercent)}<small class="text-grey">${x.progressPercent}%</small></td><td>${fdate(x.expectedCompletion)}</td><td class="text-end">${money(x.contractValue)}</td></tr>`).join(''), ['No.', 'Project', 'Customer', 'Status', 'Progress', 'Expected finish', 'Contract value']) + pager(p) : empty('bi-building', 'No projects yet. Create one from an accepted quotation on an enquiry.');
      clickRows($('#list')); $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
    };
    $('#fs').onchange = e => { st.status = e.target.value; st.page = 0; load(); };
    $('#fq').oninput = debounce(e => { st.q = e.target.value; st.page = 0; load(); });
    await load();
  });

  A.route('/projects/:id', 'Project', async id => { drawProject(await api('/api/admin/projects/' + id)); });

  function drawProject(p) {
    $('#pageTitle').textContent = p.projectNo;
    const ups = p.updates.map(u => `<li class="${u.visibleToCustomer ? '' : 'hid'}"><b>${esc(u.message)}</b><br><small>${fdt(u.createdAt)} &middot; ${u.progressPercent}% &middot; ${esc(u.author)}${u.visibleToCustomer ? '' : ' &middot; <i class="bi bi-eye-slash"></i> internal'}</small></li>`).join('');
    const ms = p.milestones.map(m => `<div class="ms ${m.completed ? 'done' : ''}"><input type="checkbox" data-ms="${m.id}" ${m.completed ? 'checked' : ''} aria-label="Done"><span>${esc(m.title)}</span><small class="ms-auto text-grey">${m.dueDate ? 'Due ' + fdate(m.dueDate) : ''}</small></div>`).join('') || '<span class="text-grey">No milestones yet.</span>';
    view().innerHTML = `<a href="#/projects" class="btn btn-soft btn-sm mb-3"><i class="bi bi-arrow-left"></i> All projects</a>
      <div class="panel"><div class="panel-h"><h2>${esc(p.title)}</h2><span class="ms-auto">${pill(p.status)}</span></div><div class="panel-b"><div class="d-flex justify-content-between mb-1"><b>Progress</b><b>${p.progressPercent}%</b></div>${A.bar(p.progressPercent)}
        <dl class="kv mt-3"><dt>Customer</dt><dd>${esc(p.customerName)}</dd><dt>Contract value</dt><dd>${money(p.contractValue)} <span class="text-grey small">(from ${esc(p.quotationNo)}, enquiry <a href="#/enquiries/${p.enquiryId}">${esc(p.enquiryNo)}</a>)</span></dd></dl></div></div>
      <div class="row g-3"><div class="col-xl-7">
        <div class="panel"><div class="panel-h"><h2>Post a progress update</h2></div><div class="panel-b"><form id="uf" novalidate><div class="row g-3">
          <div class="col-12"><label class="form-label" for="um">What was done?</label><textarea class="form-control" id="um" name="message" rows="3" maxlength="1500" required></textarea></div>
          <div class="col-md-4"><label class="form-label" for="up">Overall progress %</label><input class="form-control" id="up" name="progressPercent" type="number" min="0" max="100" value="${p.progressPercent}" required></div>
          <div class="col-md-8 d-flex align-items-end"><div class="form-check"><input class="form-check-input" type="checkbox" id="uv" name="visibleToCustomer" checked><label class="form-check-label" for="uv">Show this update to the customer</label></div></div>
          <div class="col-12"><button class="btn btn-bronze" type="submit">Post update</button></div></div></form></div></div>
        <div class="panel"><div class="panel-h"><h2>Updates</h2></div><div class="panel-b"><ul class="timeline">${ups}</ul></div></div>
      </div><div class="col-xl-5">
        <div class="panel"><div class="panel-h"><h2>Milestones</h2></div><div class="panel-b">${ms}<form id="mf" class="row g-2 mt-2" novalidate><div class="col-7"><input class="form-control form-control-sm" name="title" placeholder="New milestone" maxlength="150" required></div><div class="col-5"><input class="form-control form-control-sm" name="dueDate" type="date"></div><div class="col-12"><button class="btn btn-soft btn-sm" type="submit">Add milestone</button></div></form></div></div>
        <div class="panel"><div class="panel-h"><h2>Project details</h2></div><div class="panel-b"><form id="pf" novalidate><div class="row g-3">
          <div class="col-12"><label class="form-label" for="pt">Title</label><input class="form-control" id="pt" name="title" value="${esc(p.title)}" maxlength="150" required></div>
          <div class="col-12"><label class="form-label" for="pd">Description</label><textarea class="form-control" id="pd" name="description" rows="3" maxlength="3000">${esc(p.description)}</textarea></div>
          <div class="col-12"><label class="form-label" for="pa">Site address</label><textarea class="form-control" id="pa" name="siteAddress" rows="2" maxlength="500">${esc(p.siteAddress)}</textarea></div>
          <div class="col-12"><label class="form-label" for="ps">Status</label><select class="form-select" id="ps" name="status">${statusOpts(PRJ_STATUS, p.status)}</select></div>
          <div class="col-4"><label class="form-label" for="p1">Start</label><input class="form-control" id="p1" name="startDate" type="date" value="${esc(p.startDate || '')}"></div>
          <div class="col-4"><label class="form-label" for="p2">Expected</label><input class="form-control" id="p2" name="expectedCompletion" type="date" value="${esc(p.expectedCompletion || '')}"></div>
          <div class="col-4"><label class="form-label" for="p3">Completed</label><input class="form-control" id="p3" name="actualCompletion" type="date" value="${esc(p.actualCompletion || '')}"></div>
          <div class="col-12"><button class="btn btn-charcoal" type="submit">Save details</button></div></div></form></div></div>
      </div></div>`;
    const sub = (sel, fn) => { $(sel).onsubmit = async ev => { ev.preventDefault(); const f = ev.target; await busy($('button[type=submit]', f), async () => { try { drawProject(await fn(f)); } catch (err) { showErrors(f, err); } }); }; };
    sub('#uf', async f => { const r = await api(`/api/admin/projects/${p.id}/updates`, { method: 'POST', body: { message: f.elements.message.value, progressPercent: Number(f.elements.progressPercent.value), visibleToCustomer: f.elements.visibleToCustomer.checked } }); toast('Update posted.'); return r; });
    sub('#mf', async f => { const r = await api(`/api/admin/projects/${p.id}/milestones`, { method: 'POST', body: { title: f.elements.title.value, dueDate: f.elements.dueDate.value || null } }); toast('Milestone added.'); return r; });
    sub('#pf', async f => { const r = await api('/api/admin/projects/' + p.id, { method: 'PUT', body: { title: f.elements.title.value, description: f.elements.description.value, siteAddress: f.elements.siteAddress.value, status: f.elements.status.value, startDate: f.elements.startDate.value || null, expectedCompletion: f.elements.expectedCompletion.value || null, actualCompletion: f.elements.actualCompletion.value || null } }); toast('Project saved.'); return r; });
    view().onchange = async ev => { const c = ev.target.closest('input[data-ms]'); if (!c) return; try { drawProject(await api(`/api/admin/projects/${p.id}/milestones/${c.dataset.ms}/toggle`, { method: 'POST', body: {} })); } catch (err) { toast(err.message, 'error'); } };
  }

  // ---------------------------------------------------------------- customers (with profile photos)
  A.route('/customers', 'Customers', async () => {
    const st = { q: '', page: 0 };
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Customers</h2><input id="fq" class="form-control form-control-sm search ms-auto" type="search" placeholder="Search name, email, phone"></div><div id="list"></div></div>`;
    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/customers?q=${encodeURIComponent(st.q)}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(c => `<tr>
        <td><div class="d-flex align-items-center gap-2">${avatar(c.profilePhotoUrl, c.fullName, 'avatar-sm')}<div><b>${esc(c.fullName)}</b><div class="text-grey small">${esc(c.companyName || '')}</div></div></div></td>
        <td>${esc(c.email)}</td><td>${esc(c.phone)}</td>
        <td>${c.enabled ? pill('ACCEPTED', 'Active') : pill('REJECTED', 'Disabled')}</td>
        <td>${fdate(c.createdAt)}</td>
        <td class="text-end text-nowrap">${btn('edit', c.id, 'View / Edit')} ${btn('del', c.id, 'Delete', 'btn-danger-soft')}</td></tr>`).join(''), ['Customer', 'Email', 'Phone', 'Account', 'Joined', '']) + pager(p) : empty('bi-people', 'No customers found.');
      $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#list').onclick = async ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return; const c = p.content.find(x => String(x.id) === b.dataset.id);
        if (b.dataset.act === 'del') { if (await A.confirm('Delete customer?', `Delete ${c.fullName}? Customers with enquiries cannot be deleted; disable the account instead.`, 'Delete', true)) { try { await api('/api/admin/customers/' + c.id, { method: 'DELETE' }); toast('Customer deleted.'); load(); } catch (err) { toast(err.message, 'error'); } } return; }
        const pw = A.profilePhotoCard(c, { uploadUrl: `/api/admin/users/${c.id}/profile-photo`, removeUrl: `/api/admin/users/${c.id}/profile-photo`, onUpdate: () => { A.modal.hide(); load(); } });
        A.modal.show('Customer profile', `${pw.html}<hr class="my-3"><form id="cf" novalidate><div class="row g-3">
          <div class="col-12"><label class="form-label">Email</label><input class="form-control" value="${esc(c.email)}" disabled></div>
          <div class="col-md-6"><label class="form-label" for="cn">Full name</label><input class="form-control" id="cn" name="fullName" value="${esc(c.fullName)}" maxlength="100"></div>
          <div class="col-md-6"><label class="form-label" for="cp">Phone</label><input class="form-control" id="cp" name="phone" value="${esc(c.phone)}" maxlength="20"></div>
          <div class="col-12"><label class="form-label" for="cc">Company</label><input class="form-control" id="cc" name="companyName" value="${esc(c.companyName || '')}" maxlength="150"></div>
          <div class="col-12"><label class="form-label" for="ca">Address</label><textarea class="form-control" id="ca" name="address" rows="2" maxlength="500">${esc(c.address || '')}</textarea></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="ce" name="enabled" ${c.enabled ? 'checked' : ''}><label class="form-check-label" for="ce">Account enabled (untick to block sign-in)</label></div></div></div></form>`,
          '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="cSave">Save details</button>', 'modal-lg');
        pw.bind();
        $('#cSave').onclick = async e2 => { const f = $('#cf'); await busy(e2.currentTarget, async () => { try { await api('/api/admin/customers/' + c.id, { method: 'PUT', body: { fullName: f.elements.fullName.value, phone: f.elements.phone.value, companyName: f.elements.companyName.value, address: f.elements.address.value, enabled: f.elements.enabled.checked } }); A.modal.hide(); toast('Customer saved.'); load(); } catch (err) { showErrors(f, err); } }); };
      };
    };
    $('#fq').oninput = debounce(e => { st.q = e.target.value; st.page = 0; load(); });
    await load();
  });

  // ---------------------------------------------------------------- service catalogue
  A.route('/catalog', 'Services', async () => {
    const cats = await api('/api/admin/catalog');
    const catOpts = cats.map(c => [c.id, c.name]);
    view().innerHTML = `<div class="d-flex flex-wrap gap-2 align-items-center mb-3"><button class="btn btn-bronze btn-sm" data-act="addCat"><i class="bi bi-plus-lg"></i> Add category</button><span class="text-grey small">Inactive services stay on file but cannot be chosen in new enquiries.</span></div>
      ${cats.map(c => `<div class="panel"><div class="panel-h"><h2><i class="bi ${esc(c.icon || 'bi-grid')} text-bronze"></i> ${esc(c.name)}</h2>${c.active ? pill('ACCEPTED', 'Visible') : pill('REJECTED', 'Hidden')}<span class="text-grey small">${c.services.length} services</span><span class="ms-auto d-flex gap-2">${btn('editCat', c.id, 'Edit category')}${btn('addSvc', c.id, '<i class="bi bi-plus-lg"></i> Add service', 'btn-bronze')}</span></div>
      ${c.services.length ? table(c.services.map(s => `<tr><td><div class="d-flex align-items-center gap-2">${s.imageUrl ? `<img src="${esc(s.imageUrl)}" alt="" style="width:36px;height:36px;object-fit:cover;border-radius:8px;border:1px solid var(--line)">` : ''}<div><b>${esc(s.name)}</b> ${s.featured ? pill('IN_PROGRESS', 'Featured') : ''}</div></div></td><td>${s.active ? pill('ACCEPTED', 'Active') : pill('DRAFT', 'Inactive')}</td><td class="text-grey small">Quotation-based</td><td class="text-end text-nowrap">${btn('toggle', s.id, s.active ? 'Deactivate' : 'Activate')} ${btn('editSvc', s.id, 'Edit')} ${btn('delSvc', s.id, 'Delete', 'btn-danger-soft')}</td></tr>`).join(''), ['Service', 'Status', 'Pricing', '']) : empty('bi-tools', 'No services in this category yet.')}</div>`).join('')}`;
    const allSvc = cats.flatMap(c => c.services);
    const catForm = c => `<form id="catf" novalidate><div class="row g-3"><div class="col-12"><label class="form-label" for="kn">Name</label><input class="form-control" id="kn" name="name" value="${esc(c ? c.name : '')}" maxlength="100"></div>
      <div class="col-md-6"><label class="form-label" for="ki">Icon (Bootstrap Icons name)</label><input class="form-control" id="ki" name="icon" value="${esc(c ? c.icon || '' : 'bi-grid')}" maxlength="60"></div><div class="col-md-6"><label class="form-label" for="ks">Sort order</label><input class="form-control" id="ks" name="sortOrder" type="number" value="${c ? c.sortOrder : cats.length + 1}"></div>
      <div class="col-12"><label class="form-label" for="kd">Description</label><textarea class="form-control" id="kd" name="description" rows="2" maxlength="1000">${esc(c ? c.description || '' : '')}</textarea></div>
      <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="ka" name="active" ${!c || c.active ? 'checked' : ''}><label class="form-check-label" for="ka">Visible on the website</label></div></div></div></form>`;
    const svcForm = (s, catId) => `<form id="svcf" novalidate><div class="row g-3"><div class="col-12"><label class="form-label" for="sc">Category</label><select class="form-select" id="sc" name="categoryId">${opts(catOpts, s ? s.categoryId : catId)}</select></div>
      <div class="col-12"><label class="form-label" for="sn">Name</label><input class="form-control" id="sn" name="name" value="${esc(s ? s.name : '')}" maxlength="150"></div>
      <div class="col-12"><label class="form-label" for="sd">Description (shown on the service page)</label><textarea class="form-control" id="sd" name="description" rows="3" maxlength="2000">${esc(s ? s.description || '' : '')}</textarea></div>
      <div class="col-12"><label class="form-label" for="si">Service Image URL (optional)</label><div class="input-group"><input class="form-control" id="si" name="imageUrl" value="${esc(s ? s.imageUrl || '' : '')}" maxlength="500" placeholder="/api/public/media/... or /images/..."><button type="button" class="btn btn-soft" id="pickSvcImg"><i class="bi bi-images"></i> Library</button></div></div>
      <div class="col-md-4"><label class="form-label" for="so">Sort order</label><input class="form-control" id="so" name="sortOrder" type="number" value="${s ? s.sortOrder : 99}"></div>
      <div class="col-md-4 d-flex align-items-end"><div class="form-check"><input class="form-check-input" type="checkbox" id="sa" name="active" ${!s || s.active ? 'checked' : ''}><label class="form-check-label" for="sa">Active</label></div></div>
      <div class="col-md-4 d-flex align-items-end"><div class="form-check"><input class="form-check-input" type="checkbox" id="sf" name="featured" ${s && s.featured ? 'checked' : ''}><label class="form-check-label" for="sf">Featured</label></div></div></div></form>`;
    const save = (url, method, formId, bodyFn) => async ev => { const f = $(formId); await busy(ev.currentTarget, async () => { try { await api(url, { method, body: bodyFn(f) }); A.modal.hide(); toast('Saved.'); A.reload(); } catch (err) { showErrors(f, err); } }); };
    const catBody = f => ({ name: f.elements.name.value, icon: f.elements.icon.value, sortOrder: Number(f.elements.sortOrder.value) || 0, description: f.elements.description.value, active: f.elements.active.checked });
    const svcBody = f => ({ categoryId: Number(f.elements.categoryId.value), name: f.elements.name.value, description: f.elements.description.value, sortOrder: Number(f.elements.sortOrder.value) || 0, active: f.elements.active.checked, imageUrl: f.elements.imageUrl.value || null, featured: f.elements.featured.checked });
    const footer = '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="mSave">Save</button>';
    view().onclick = async ev => {
      const b = ev.target.closest('button[data-act]'); if (!b) return; const id = Number(b.dataset.id), act = b.dataset.act;
      if (act === 'addCat') { A.modal.show('Add category', catForm(null), footer); $('#mSave').onclick = save('/api/admin/categories', 'POST', '#catf', catBody); }
      if (act === 'editCat') { const c = cats.find(x => x.id === id); A.modal.show('Edit category', catForm(c), footer); $('#mSave').onclick = save('/api/admin/categories/' + id, 'PUT', '#catf', catBody); }
      if (act === 'addSvc') { A.modal.show('Add service', svcForm(null, id), footer); if ($('#pickSvcImg') && A.pickMedia) $('#pickSvcImg').onclick = () => A.pickMedia(u => { $('#si').value = u; }); $('#mSave').onclick = save('/api/admin/services', 'POST', '#svcf', svcBody); }
      if (act === 'editSvc') { const s = allSvc.find(x => x.id === id); A.modal.show('Edit service', svcForm(s), footer); if ($('#pickSvcImg') && A.pickMedia) $('#pickSvcImg').onclick = () => A.pickMedia(u => { $('#si').value = u; }); $('#mSave').onclick = save('/api/admin/services/' + id, 'PUT', '#svcf', svcBody); }
      if (act === 'toggle') { const s = allSvc.find(x => x.id === id); try { await api(`/api/admin/services/${id}/active?value=${!s.active}`, { method: 'POST', body: {} }); toast(s.active ? 'Service deactivated.' : 'Service activated.'); A.reload(); } catch (err) { toast(err.message, 'error'); } }
      if (act === 'delSvc') { const s = allSvc.find(x => x.id === id); if (await A.confirm('Delete service?', `Delete "${s.name}"? Services used in enquiries cannot be deleted; deactivate them instead.`, 'Delete', true)) { try { await api('/api/admin/services/' + id, { method: 'DELETE' }); toast('Service deleted.'); A.reload(); } catch (err) { toast(err.message, 'error'); } } }
    };
  });

  // ---------------------------------------------------------------- gallery
  A.route('/gallery', 'Gallery', async () => {
    const items = await api('/api/admin/gallery');
    view().innerHTML = `<div class="d-flex flex-wrap gap-2 align-items-center mb-3"><button class="btn btn-bronze btn-sm" data-act="add"><i class="bi bi-plus-lg"></i> Add project</button><span class="text-grey small">JPG, PNG or WEBP, up to 5 MB. Published projects appear on the website.</span></div>
      ${items.length ? `<div class="g-admin">${items.map(g => `<div class="g-card"><img src="${esc(g.imageUrl)}" alt="${esc(g.title)}" loading="lazy"><div class="b"><b>${esc(g.title)}</b><div class="text-grey small mb-2">${esc(g.category)}</div><div class="mb-2">${g.published ? pill('ACCEPTED', 'Published') : pill('DRAFT', 'Hidden')} ${g.featured ? pill('IN_PROGRESS', 'Featured') : ''}</div><div class="d-flex gap-2">${btn('edit', g.id, 'Edit')}${btn('del', g.id, 'Delete', 'btn-danger-soft')}</div></div></div>`).join('')}</div>` : empty('bi-images', 'No gallery projects yet. Add your first project with a photograph.')}`;
    const form = g => `<form id="gf" novalidate><div class="row g-3"><div class="col-12"><label class="form-label" for="gt">Title</label><input class="form-control" id="gt" name="title" value="${esc(g ? g.title : '')}" maxlength="150"></div>
      <div class="col-md-6"><label class="form-label" for="gc">Category</label><input class="form-control" id="gc" name="category" value="${esc(g ? g.category : '')}" maxlength="100" list="gcats" placeholder="Structural Fabrication, CNC Machining"><datalist id="gcats">${[...new Set(items.map(i => i.category))].map(c => `<option value="${esc(c)}">`).join('')}</datalist></div>
      <div class="col-md-6"><label class="form-label" for="gcs">Completion Status</label><select class="form-select" id="gcs" name="completionStatus"><option value="Completed" ${!g || g.completionStatus === 'Completed' ? 'selected' : ''}>Completed</option><option value="In Progress" ${g && g.completionStatus === 'In Progress' ? 'selected' : ''}>In Progress</option><option value="Commissioned" ${g && g.completionStatus === 'Commissioned' ? 'selected' : ''}>Commissioned</option></select></div>
      <div class="col-md-6"><label class="form-label" for="gcd">Completion Date</label><input class="form-control" id="gcd" name="completionDate" type="date" value="${esc(g && g.completionDate ? g.completionDate : '')}"></div>
      <div class="col-md-6"><label class="form-label" for="gso">Display Order</label><input class="form-control" id="gso" name="sortOrder" type="number" value="${g ? (g.sortOrder || 0) : 0}"></div>
      <div class="col-12"><label class="form-label" for="gd">Description</label><textarea class="form-control" id="gd" name="description" rows="3" maxlength="2000">${esc(g ? g.description || '' : '')}</textarea></div>
      <div class="col-12"><label class="form-label" for="gi">${g ? 'Replace cover image (optional)' : 'Cover Image *'}</label><input class="form-control" id="gi" name="image" type="file" accept=".jpg,.jpeg,.png,.webp"><img id="gp" class="mt-2 rounded" alt="" style="max-width:100%;max-height:160px;display:${g ? 'block' : 'none'}" ${g ? `src="${esc(g.imageUrl)}"` : ''}></div>
      <div class="col-12"><label class="form-label" for="gm">Additional Project Photos (optional, multi-select)</label><input class="form-control" id="gm" name="moreImages" type="file" accept=".jpg,.jpeg,.png,.webp" multiple>${g && g.extraImages && g.extraImages.length ? `<div class="small text-grey mt-1">${g.extraImages.length} additional photo(s) attached.</div>` : ''}</div>
      <div class="col-6"><div class="form-check"><input class="form-check-input" type="checkbox" id="gp1" name="published" ${!g || g.published ? 'checked' : ''}><label class="form-check-label" for="gp1">Published</label></div></div><div class="col-6"><div class="form-check"><input class="form-check-input" type="checkbox" id="gf1" name="featured" ${g && g.featured ? 'checked' : ''}><label class="form-check-label" for="gf1">Featured on home page</label></div></div></div></form>`;
    const open = g => {
      A.modal.show(g ? 'Edit project' : 'Add project', form(g), '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="gSave">Save</button>');
      $('#gi').onchange = e => { const f = e.target.files[0]; if (f) { $('#gp').src = URL.createObjectURL(f); $('#gp').style.display = 'block'; } };
      $('#gSave').onclick = async ev => {
        const f = $('#gf'), file = f.elements.image.files[0];
        if (file && file.size > 5 * 1024 * 1024) return toast('The image must be 5 MB or smaller.', 'error');
        const fd = new FormData(); fd.append('title', f.elements.title.value); fd.append('category', f.elements.category.value); fd.append('description', f.elements.description.value);
        fd.append('published', f.elements.published.checked); fd.append('featured', f.elements.featured.checked);
        fd.append('completionStatus', f.elements.completionStatus.value || 'Completed');
        if (f.elements.completionDate.value) fd.append('completionDate', f.elements.completionDate.value);
        fd.append('sortOrder', f.elements.sortOrder.value || '0');
        if (file) fd.append('image', file);
        Array.from(f.elements.moreImages.files || []).forEach(mf => fd.append('moreImages', mf));
        await busy(ev.currentTarget, async () => { try { await api(g ? '/api/admin/gallery/' + g.id : '/api/admin/gallery', { method: g ? 'PUT' : 'POST', body: fd }); A.modal.hide(); toast('Gallery saved.'); A.reload(); } catch (err) { showErrors(f, err); } });
      };
    };
    view().onclick = async ev => {
      const b = ev.target.closest('button[data-act]'); if (!b) return; const g = items.find(x => String(x.id) === b.dataset.id);
      if (b.dataset.act === 'add') open(null); if (b.dataset.act === 'edit') open(g);
      if (b.dataset.act === 'del' && await A.confirm('Delete project?', `Delete "${g.title}" and its image from the gallery?`, 'Delete', true)) { try { await api('/api/admin/gallery/' + g.id, { method: 'DELETE' }); toast('Deleted.'); A.reload(); } catch (err) { toast(err.message, 'error'); } }
    };
  });

  // ---------------------------------------------------------------- messages
  A.route('/messages', 'Contact messages', async () => {
    const list = await api('/api/admin/messages'); setBadge(list.filter(m => !m.seen).length);
    view().innerHTML = list.length ? list.map(m => `<div class="msg-card ${m.seen ? '' : 'unseen'}"><div class="d-flex flex-wrap justify-content-between gap-2"><div><b>${esc(m.name)}</b> ${m.seen ? '' : pill('IN_REVIEW', 'New')}<div class="small"><a href="mailto:${esc(m.email)}">${esc(m.email)}</a>${m.phone ? ' &middot; ' + esc(m.phone) : ''}</div></div><small class="text-grey">${fdt(m.createdAt)}</small></div><p class="my-3" style="white-space:pre-wrap">${esc(m.message)}</p><div class="d-flex gap-2">${btn('seen', m.id, m.seen ? 'Mark as unread' : 'Mark as read')}${btn('del', m.id, 'Delete', 'btn-danger-soft')}</div></div>`).join('') : empty('bi-chat-left-text', 'No messages yet.');
    view().onclick = async ev => {
      const b = ev.target.closest('button[data-act]'); if (!b) return; const m = list.find(x => String(x.id) === b.dataset.id);
      try {
        if (b.dataset.act === 'seen') { await api(`/api/admin/messages/${m.id}/seen?value=${!m.seen}`, { method: 'POST', body: {} }); A.reload(); }
        if (b.dataset.act === 'del' && await A.confirm('Delete message?', `Delete the message from ${m.name}?`, 'Delete', true)) { await api('/api/admin/messages/' + m.id, { method: 'DELETE' }); toast('Message deleted.'); A.reload(); }
      } catch (err) { toast(err.message, 'error'); }
    };
  });

  // ---------------------------------------------------------------- settings
  A.route('/settings', 'Company settings', async () => {
    const s = await api('/api/admin/settings');
    const f = (k, l, extra = '') => `<div class="col-md-6"><label class="form-label" for="${k}">${l}</label><input class="form-control" id="${k}" name="${k}" value="${esc(s[k] || '')}" ${extra}></div>`;
    view().innerHTML = `<form id="sf" novalidate><div class="panel"><div class="panel-h"><h2>Company details shown on the website &amp; PDFs</h2></div><div class="panel-b"><div class="alert-lite mb-3">Company name, address, phone, email, and GSTIN appear on your public website and branded PDF quotations and tax invoices.</div><div class="row g-3">
      ${f('company.name', 'Company name', 'maxlength="100"')}${f('company.tagline', 'Tagline', 'maxlength="150"')}${f('company.established', 'Established (year)', 'maxlength="4"')}${f('company.gstin', 'GSTIN (for tax invoices)', 'maxlength="30" placeholder="27XXXXX0000X1Z5"')}
      ${f('company.locations', 'Areas served (comma separated)', 'maxlength="300"')}${f('company.hours', 'Working hours', 'maxlength="150"')}
      <div class="col-12"><label class="form-label" for="company.address">Office &amp; workshop address</label><textarea class="form-control" id="company.address" name="company.address" rows="2" maxlength="500">${esc(s['company.address'] || '')}</textarea></div>
      ${f('company.phone', 'Phone', 'maxlength="30"')}${f('company.email', 'Email', 'type="email" maxlength="150"')}${f('company.whatsapp', 'WhatsApp number with country code (digits only)', 'maxlength="20" placeholder="91XXXXXXXXXX"')}
      <div class="col-12"><label class="form-label" for="company.mapEmbedUrl">Google Maps embed URL</label><input class="form-control" id="company.mapEmbedUrl" name="company.mapEmbedUrl" value="${esc(s['company.mapEmbedUrl'] || '')}" maxlength="500" placeholder="https://www.google.com/maps/embed?pb=..."></div></div></div></div>
      <div class="panel"><div class="panel-h"><h2>Team and testimonials (optional)</h2></div><div class="panel-b"><div class="row g-3">
      <div class="col-lg-6"><label class="form-label" for="team.entries">Team members: one per line as <code>Name | Role | Short bio</code></label><textarea class="form-control" id="team.entries" name="team.entries" rows="6" maxlength="4000">${esc(s['team.entries'] || '')}</textarea></div>
      <div class="col-lg-6"><label class="form-label" for="testimonials.entries">Testimonials: one per line as <code>Quote | Name | Project or place</code></label><textarea class="form-control" id="testimonials.entries" name="testimonials.entries" rows="6" maxlength="4000">${esc(s['testimonials.entries'] || '')}</textarea></div></div></div></div>
      <button class="btn btn-bronze" type="submit">Save settings</button></form>`;
    $('#sf').onsubmit = async ev => { ev.preventDefault(); const form = ev.target; const body = {}; $$('input[name],textarea[name]', form).forEach(el => { body[el.name] = el.value; }); await busy($('button[type=submit]', form), async () => { try { await api('/api/admin/settings', { method: 'PUT', body }); toast('Settings saved.'); } catch (err) { toast(err.message, 'error'); } }); };
  });

  // ---------------------------------------------------------------- activity
  A.route('/activity', 'Activity log', async () => {
    const st = { page: 0 };
    view().innerHTML = '<div class="panel"><div class="panel-h"><h2>Audit trail</h2><span class="text-grey small">Important actions with who did them and when.</span></div><div id="list"></div></div>';
    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/activity?page=${st.page}&size=30`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(a => `<tr><td class="text-nowrap">${fdt(a.createdAt)}</td><td>${esc(a.actor)}</td><td><b>${esc(label(a.action))}</b></td><td class="text-grey">${esc(a.details || '')}</td></tr>`).join(''), ['When', 'Who', 'Action', 'Details']) + pager(p) : empty('bi-clock-history', 'No activity recorded yet.');
      $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
    };
    await load();
  });

  // ---------------------------------------------------------------- Upgraded Admin Shell: Collapsible Sidebar, Submenu & Global Search
  const shell = $('#appShell'), colBtn = $('#collapseSidebarBtn');
  if (shell && colBtn) {
    if (localStorage.getItem('ce_admin_collapsed') === '1') shell.classList.add('collapsed');
    colBtn.onclick = () => {
      shell.classList.toggle('collapsed');
      localStorage.setItem('ce_admin_collapsed', shell.classList.contains('collapsed') ? '1' : '0');
    };
  }
  const cmsBtn = $('#cmsGroupBtn'), cmsGrp = $('#cmsGroup');
  if (cmsBtn && cmsGrp) {
    cmsBtn.onclick = () => {
      cmsGrp.classList.toggle('open');
      cmsBtn.setAttribute('aria-expanded', cmsGrp.classList.contains('open') ? 'true' : 'false');
    };
  }
  const gsInput = $('#globalSearchInput'), gsBox = $('#globalSearchResults');
  if (gsInput && gsBox) {
    const runGs = debounce(async () => {
      const q = gsInput.value.trim();
      if (q.length < 2) { gsBox.hidden = true; return; }
      try {
        const hits = await api('/api/admin/search?q=' + encodeURIComponent(q));
        gsBox.innerHTML = hits.length
          ? hits.map(h => `<a class="gs-item" href="${esc(h.href)}"><span class="gs-type">${esc(h.type)}</span><div class="min-w-0"><b class="d-block text-truncate">${esc(h.title)}</b>${h.subtitle ? `<small class="text-truncate">${esc(h.subtitle)}</small>` : ''}</div></a>`).join('')
          : '<div class="p-3 text-center text-grey small">No matching records found.</div>';
        gsBox.hidden = false;
      } catch { gsBox.hidden = true; }
    }, 220);
    gsInput.addEventListener('input', runGs);
    gsInput.addEventListener('focus', () => { if (gsInput.value.trim().length >= 2) gsBox.hidden = false; });
    gsBox.addEventListener('click', () => { gsBox.hidden = true; gsInput.value = ''; });
    document.addEventListener('click', e => { if (!e.target.closest('.global-search')) gsBox.hidden = true; });
  }
})();
