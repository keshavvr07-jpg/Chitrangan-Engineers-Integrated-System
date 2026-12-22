/* Customer portal. Every call below is limited by the server to the signed-in customer's own records. */
(() => {
  const { $, $$, esc, money, fdate, fdt, label, pill, empty, avatar, api, toast, busy, bytes } = U;
  const view = () => $('#view');
  const goto = h => { location.hash = h; };

  function table(rows, head, cls = '') { return `<div class="tbl-wrap"><table class="tbl ${cls}"><thead><tr>${head.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows}</tbody></table></div>`; }
  const clickRows = el => { el.onclick = e => { const r = e.target.closest('tr[data-href]'); if (r && !e.target.closest('a,button')) goto(r.dataset.href); }; };
  const enquiryRows = list => list.map(e => `<tr class="click" data-href="#/enquiries/${e.id}"><td><b>${esc(e.enquiryNo)}</b></td><td>${esc(e.title)}<div class="text-grey small">${esc(e.services.length > 90 ? e.services.slice(0, 90) + '…' : e.services)}</div></td><td>${pill(e.status)}</td><td>${fdate(e.createdAt)}</td></tr>`).join('');
  const projectRows = list => list.map(p => `<tr class="click" data-href="#/projects/${p.id}"><td><b>${esc(p.projectNo)}</b></td><td>${esc(p.title)}</td><td>${pill(p.status)}</td><td style="min-width:140px">${A.bar(p.progressPercent)}<small class="text-grey">${p.progressPercent}%</small></td><td>${fdate(p.expectedCompletion)}</td></tr>`).join('');
  const PHEAD = ['No.', 'Project', 'Status', 'Progress', 'Expected finish'];

  A.route('/', 'Overview', async () => {
    const [d, enq, prj, inv] = await Promise.all([
      api('/api/customer/dashboard'),
      api('/api/customer/enquiries'),
      api('/api/customer/projects'),
      api('/api/customer/invoices')
    ]);
    const unpaid = inv.filter(i => ['UNPAID', 'PARTIALLY_PAID', 'OVERDUE'].includes(i.status)).length;
    const welcome = `<div class="welcome-banner">
      ${avatar(A.me.profilePhotoUrl, A.me.name, 'avatar-lg js-my-avatar')}
      <div>
        <h2>Welcome back, ${esc(A.me.name)}</h2>
        <p>Track your fabrication enquiries, review itemised quotations, monitor project milestones, and download tax invoices.</p>
      </div>
      <div class="ms-auto d-flex flex-wrap gap-2">
        <a class="btn btn-bronze btn-sm" href="/quote.html"><i class="bi bi-plus-lg"></i> New Enquiry</a>
        <a class="btn btn-soft btn-sm" href="#/profile"><i class="bi bi-camera"></i> Profile Photo</a>
      </div>
    </div>`;
    const awaiting = d.awaiting.length ? `<div class="panel" style="border-top:3px solid var(--copper)"><div class="panel-h"><h2><i class="bi bi-bell text-bronze"></i> Quotations awaiting your decision</h2></div><div class="panel-b">${d.awaiting.map(a => `<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 py-2 border-bottom"><div><b>${esc(a.title)}</b><div class="text-grey small">${esc(a.quotationNo)} &middot; valid until ${fdate(a.validUntil)}</div></div><div class="d-flex align-items-center gap-3"><b>${money(a.total)}</b><a class="btn btn-bronze btn-sm" href="#/enquiries/${a.enquiryId}">Review quotation</a></div></div>`).join('')}</div></div>` : '';
    view().innerHTML = `${welcome}${awaiting}
      <div class="stat-grid">
        ${A.stat(d.enquiries, 'Enquiries sent', '#/enquiries')}
        ${A.stat(d.awaitingDecision, 'Quotations to review', '#/enquiries', d.awaitingDecision ? 'accent-copper' : '')}
        ${A.stat(d.activeProjects, 'Active projects', '#/projects', 'accent-sage')}
        ${A.stat(unpaid, 'Open invoices', '#/invoices', unpaid ? 'accent-amber' : '')}
      </div>
      <div class="panel"><div class="panel-h"><h2>Recent enquiries</h2><a class="btn btn-bronze btn-sm ms-auto" href="/quote.html"><i class="bi bi-plus-lg"></i> New enquiry</a></div>
      ${enq.length ? table(enquiryRows(enq.slice(0, 5)), ['No.', 'Enquiry', 'Status', 'Sent']) : empty('bi-inbox', 'You have not sent an enquiry yet. <a href="/quote.html">Request your first quotation</a>.')}</div>
      <div class="panel"><div class="panel-h"><h2>Your projects</h2></div>${prj.length ? table(projectRows(prj.slice(0, 5)), PHEAD) : empty('bi-building', 'Projects appear here after you approve a quotation and we set up the work.')}</div>`;
    clickRows(view());
  });

  A.route('/enquiries', 'Enquiries & Quotes', async () => {
    const list = await api('/api/customer/enquiries');
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>All enquiries</h2><input class="form-control form-control-sm search ms-auto" id="q" type="search" placeholder="Search enquiries"><a class="btn btn-bronze btn-sm" href="/quote.html"><i class="bi bi-plus-lg"></i> New enquiry</a></div>
      ${list.length ? table(enquiryRows(list), ['No.', 'Enquiry', 'Status', 'Sent'], 'js-t') : empty('bi-inbox', 'No enquiries yet. <a href="/quote.html">Send your first one</a>.')}</div>`;
    if (list.length) A.filterTable($('#q'), $('.js-t'));
    clickRows(view());
  });

  A.route('/enquiries/:id', 'Enquiry', async id => {
    const e = await api('/api/customer/enquiries/' + id);
    $('#pageTitle').textContent = e.enquiryNo;
    const files = e.attachments.map(a => `<a class="d-block" href="/api/customer/enquiries/${e.id}/attachments/${a.id}"><i class="bi bi-paperclip"></i> ${esc(a.originalName)} <span class="text-grey small">(${bytes(a.sizeBytes)})</span></a>`).join('') || '<span class="text-grey">None</span>';
    const actions = q => {
      const pdf = `<a class="btn btn-soft btn-sm" href="/api/customer/quotations/${q.id}/pdf" target="_blank"><i class="bi bi-file-earmark-pdf"></i> Download PDF</a>`;
      if (q.status === 'SENT' && !q.expired) return `${pdf}<button class="btn btn-bronze btn-sm" data-act="ACCEPT" data-id="${q.id}"><i class="bi bi-check2-circle"></i> Accept quotation</button><button class="btn btn-soft btn-sm" data-act="REQUEST_REVISION" data-id="${q.id}">Request changes</button><button class="btn btn-danger-soft btn-sm" data-act="REJECT" data-id="${q.id}">Decline</button>`;
      if (q.expired) return `${pdf}<span class="text-grey small align-self-center">This quotation has expired. Please contact us for a renewed quotation.</span>`;
      if (q.status === 'ACCEPTED' && e.projectId) return `${pdf}<a class="btn btn-bronze btn-sm" href="#/projects/${e.projectId}"><i class="bi bi-building"></i> View project</a>`;
      if (q.status === 'ACCEPTED') return `${pdf}<span class="text-grey small align-self-center">Accepted. We will set up your project shortly.</span>`;
      if (q.status === 'REVISION_REQUESTED') return `${pdf}<span class="text-grey small align-self-center">You asked for changes. A revised quotation will appear here.</span>`;
      return pdf;
    };
    const quotes = e.quotations.length ? e.quotations.map(q => A.quoteBox(q, actions(q))).join('') : empty('bi-hourglass-split', 'We are reviewing your enquiry. Your itemised quotation will appear here as soon as it is ready.');
    view().innerHTML = `<a href="#/enquiries" class="btn btn-soft btn-sm mb-3"><i class="bi bi-arrow-left"></i> All enquiries</a>
      <div class="panel"><div class="panel-h"><h2>${esc(e.title)}</h2><span class="ms-auto">${pill(e.status)}</span></div><div class="panel-b"><dl class="kv">
        <dt>Services</dt><dd>${esc(e.services)}</dd><dt>Description</dt><dd style="white-space:pre-wrap">${esc(e.description)}</dd><dt>Site address</dt><dd style="white-space:pre-wrap">${esc(e.siteAddress)}</dd>
        <dt>Priority</dt><dd>${label(e.priority)}</dd><dt>Sent</dt><dd>${fdt(e.createdAt)}</dd><dt>Attachments</dt><dd>${files}</dd></dl></div></div>
      <h2 class="h5 mb-3">Quotations</h2>${quotes}`;
    view().onclick = async ev => {
      const b = ev.target.closest('button[data-act]'); if (!b) return;
      const q = e.quotations.find(x => String(x.id) === b.dataset.id), act = b.dataset.act;
      const send = async comment => { await api(`/api/customer/quotations/${q.id}/decision`, { method: 'POST', body: { decision: act, comment } }); toast(act === 'ACCEPT' ? 'Quotation accepted. Thank you!' : act === 'REJECT' ? 'Quotation declined.' : 'Your request for changes has been sent.'); A.reload(); };
      if (act === 'ACCEPT') { if (await A.confirm('Accept this quotation?', `Accept ${q.quotationNo} (revision ${q.revisionNo}) for ${money(q.total)}? Once accepted, the amounts cannot be changed.`, 'Accept quotation')) { try { await send(null); } catch (err) { toast(err.message, 'error'); } } return; }
      const need = act === 'REQUEST_REVISION';
      A.modal.show(need ? 'What should we change?' : 'Decline this quotation', `<label class="form-label" for="cmt">${need ? 'Your requested changes' : 'Reason (optional)'}</label><textarea class="form-control" id="cmt" rows="4" maxlength="1000"></textarea>`,
        `<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn ${need ? 'btn-bronze' : 'btn-danger-soft'}" id="cmtGo">${need ? 'Send request' : 'Decline quotation'}</button>`);
      $('#cmtGo').onclick = async ev2 => {
        const c = $('#cmt').value.trim(); if (need && !c) return toast('Please describe what you would like changed.', 'error');
        await busy(ev2.currentTarget, async () => { try { await send(c || null); A.modal.hide(); } catch (err) { toast(err.message, 'error'); } });
      };
    };
  });

  A.route('/projects', 'My Projects', async () => {
    const list = await api('/api/customer/projects');
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>All projects</h2></div>${list.length ? table(projectRows(list), PHEAD) : empty('bi-building', 'No projects yet. A project is created after you accept a quotation.')}</div>`;
    clickRows(view());
  });

  A.route('/projects/:id', 'Project', async id => {
    const p = await api('/api/customer/projects/' + id);
    $('#pageTitle').textContent = p.projectNo;
    const ms = p.milestones.length ? p.milestones.map(m => `<div class="ms ${m.completed ? 'done' : ''}"><i class="bi ${m.completed ? 'bi-check-circle-fill text-bronze' : 'bi-circle text-grey'}"></i><span>${esc(m.title)}</span><small class="ms-auto text-grey">${m.completed ? 'Done ' + fdate(m.completedAt) : (m.dueDate ? 'Due ' + fdate(m.dueDate) : '')}</small></div>`).join('') : '<span class="text-grey">Milestones will be added as the project is planned.</span>';
    const ups = p.updates.map(u => `<li><b>${esc(u.message)}</b><br><small>${fdt(u.createdAt)} &middot; ${u.progressPercent}% complete</small></li>`).join('');
    view().innerHTML = `<a href="#/projects" class="btn btn-soft btn-sm mb-3"><i class="bi bi-arrow-left"></i> All projects</a>
      <div class="panel"><div class="panel-h"><h2>${esc(p.title)}</h2><span class="ms-auto">${pill(p.status)}</span></div><div class="panel-b">
        <div class="mb-3"><div class="d-flex justify-content-between mb-1"><b>Overall progress</b><b>${p.progressPercent}%</b></div>${A.bar(p.progressPercent)}</div>
        <dl class="kv"><dt>Site address</dt><dd style="white-space:pre-wrap">${esc(p.siteAddress)}</dd><dt>Start date</dt><dd>${fdate(p.startDate)}</dd><dt>Expected completion</dt><dd>${fdate(p.expectedCompletion)}</dd>
        ${p.actualCompletion ? `<dt>Completed</dt><dd>${fdate(p.actualCompletion)}</dd>` : ''}<dt>Contract value</dt><dd>${money(p.contractValue)}</dd><dt>Based on</dt><dd><a href="#/enquiries/${p.enquiryId}">${esc(p.quotationNo)} (${esc(p.enquiryNo)})</a></dd></dl></div></div>
      <div class="row g-3"><div class="col-lg-5"><div class="panel"><div class="panel-h"><h2>Milestones</h2></div><div class="panel-b">${ms}</div></div></div>
      <div class="col-lg-7"><div class="panel"><div class="panel-h"><h2>Progress updates</h2></div><div class="panel-b"><ul class="timeline">${ups || '<li>No updates yet.</li>'}</ul></div></div></div></div>`;
  });

  A.route('/invoices', 'Invoices & Payments', async () => {
    const list = await api('/api/customer/invoices');
    const totalBilled = list.filter(i => i.status !== 'CANCELLED').reduce((s, i) => s + Number(i.totalAmount || 0), 0);
    const totalPaid = list.filter(i => i.status !== 'CANCELLED').reduce((s, i) => s + Number(i.paidAmount || 0), 0);
    const totalBal = list.filter(i => i.status !== 'CANCELLED').reduce((s, i) => s + Number(i.balanceAmount || 0), 0);
    const rows = list.map(i => `<tr>
      <td><b>${esc(i.invoiceNo)}</b>${i.projectNo ? `<div class="text-grey small">${esc(i.projectNo)}</div>` : ''}</td>
      <td>${fdate(i.issueDate)}<div class="text-grey small">Due ${fdate(i.dueDate)}</div></td>
      <td>${pill(i.status)}</td>
      <td class="text-end">${money(i.totalAmount)}</td>
      <td class="text-end text-success">${money(i.paidAmount)}</td>
      <td class="text-end fw-semibold">${money(i.balanceAmount)}</td>
      <td class="text-end text-nowrap">
        <button class="btn btn-soft btn-sm js-inv-view" data-id="${i.id}">Details</button>
        <a class="btn btn-bronze btn-sm" href="/api/customer/invoices/${i.id}/pdf" target="_blank"><i class="bi bi-file-earmark-pdf"></i> PDF</a>
      </td></tr>`).join('');
    view().innerHTML = `<div class="stat-grid">
      ${A.stat(money(totalBilled), 'Total billed')}
      ${A.stat(money(totalPaid), 'Total paid', null, 'accent-sage')}
      ${A.stat(money(totalBal), 'Balance due', null, totalBal > 0 ? 'accent-amber' : '')}
    </div>
    <div class="panel"><div class="panel-h"><h2>Your invoices</h2></div>
      ${list.length ? table(rows, ['Invoice', 'Date', 'Status', 'Total', 'Paid', 'Balance', '']) : empty('bi-receipt', 'No invoices issued yet.')}
    </div>`;
    view().onclick = ev => {
      const b = ev.target.closest('.js-inv-view'); if (!b) return;
      const inv = list.find(x => String(x.id) === b.dataset.id); if (!inv) return;
      const itemsHtml = inv.items.map(it => `<tr><td>${esc(it.description)}</td><td class="text-end">${Number(it.quantity)} ${esc(it.unit || '')}</td><td class="text-end">${money(it.unitRate)}</td><td class="text-end">${money(it.amount)}</td></tr>`).join('');
      const paysHtml = inv.payments.length ? inv.payments.map(p => `<tr><td><b>${esc(p.paymentNo)}</b></td><td>${fdate(p.paymentDate)}</td><td>${label(p.method)}</td><td>${esc(p.referenceNo || '—')}</td><td class="text-end">${money(p.amount)}</td></tr>`).join('') : '<tr><td colspan="5" class="text-grey text-center py-3">No payments recorded yet.</td></tr>';
      A.modal.show(inv.invoiceNo, `
        <div class="d-flex flex-wrap justify-content-between gap-2 mb-3">
          <div>${pill(inv.status)} <span class="text-grey small ms-2">Issued ${fdate(inv.issueDate)} &middot; Due ${fdate(inv.dueDate)}</span></div>
          <a class="btn btn-bronze btn-sm" href="/api/customer/invoices/${inv.id}/pdf" target="_blank"><i class="bi bi-file-earmark-pdf"></i> Download Tax Invoice PDF</a>
        </div>
        ${table(itemsHtml, ['Description', 'Qty', 'Rate', 'Amount'])}
        <div class="sum mt-3">
          <div><span>Subtotal</span><span>${money(inv.subtotal)}</span></div>
          <div><span>GST (${Number(inv.gstPercent)}%)</span><span>${money(inv.gstAmount)}</span></div>
          <div class="total"><span>Invoice Total</span><span>${money(inv.totalAmount)}</span></div>
          <div><span>Paid</span><span>${money(inv.paidAmount)}</span></div>
          <div><span><b>Balance Due</b></span><span><b>${money(inv.balanceAmount)}</b></span></div>
        </div>
        <h3 class="h6 mt-4 mb-2">Payment history</h3>
        ${table(paysHtml, ['Receipt', 'Date', 'Method', 'Reference', 'Amount'])}
        ${inv.notes ? `<div class="note mt-3"><b>Notes:</b> ${esc(inv.notes)}</div>` : ''}`, '', 'modal-lg');
    };
  });

  A.route('/notifications', 'Notifications', () => A.renderNotifications(view()));

  A.route('/profile', 'Profile & Photo', () => A.renderProfilePage(view()));

  A.start('Customer portal');
})();
