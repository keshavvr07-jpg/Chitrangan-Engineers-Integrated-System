/* Admin console Phase 2-5 modules: Employees, Suppliers, Tasks, Inventory & Stock, Purchase Orders, Invoices & Payments, Notifications, Profile. */
(() => {
  const { $, $$, esc, money, fdate, fdt, label, pill, empty, spinner, debounce, avatar, api, toast, busy, showErrors } = U;
  const { view, table, btn, opts, setBadge, pager, statusOpts } = A._adm;

  // ---------------------------------------------------------------- PHASE 2: EMPLOYEES
  A.route('/employees', 'Employees', async () => {
    const st = { q: '', page: 0 };
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Employees</h2>
      <input id="fq" class="form-control form-control-sm search ms-auto" type="search" placeholder="Search name, email, department">
      <button class="btn btn-bronze btn-sm" id="addEmp"><i class="bi bi-person-plus"></i> Add Employee</button></div><div id="list"></div></div>`;

    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/employees?q=${encodeURIComponent(st.q)}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(u => `<tr>
        <td><div class="d-flex align-items-center gap-2">${avatar(u.profilePhotoUrl, u.fullName, 'avatar-sm')}<div><b>${esc(u.fullName)}</b><div class="text-grey small">${esc(u.email)}</div></div></div></td>
        <td>${esc(u.designation || '—')}<div class="text-grey small">${esc(u.department || '')}</div></td>
        <td>${esc(u.specialization || '—')}</td>
        <td>${esc(u.phone)}</td>
        <td>${u.enabled ? pill('ACCEPTED', 'Active') : pill('REJECTED', 'Disabled')}</td>
        <td class="text-end text-nowrap">${btn('edit', u.id, 'View / Edit')} ${btn('del', u.id, 'Delete', 'btn-danger-soft')}</td></tr>`).join(''),
        ['Employee', 'Role / Dept', 'Specialization', 'Phone', 'Status', '']) + pager(p) : empty('bi-person-badge', 'No employees added yet.');
      $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#list').onclick = async ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return;
        const u = p.content.find(x => String(x.id) === b.dataset.id); if (!u) return;
        if (b.dataset.act === 'del') {
          if (await A.confirm('Delete employee?', `Delete ${u.fullName}? Employees with assigned tasks should be disabled instead.`, 'Delete', true)) {
            try { await api('/api/admin/employees/' + u.id, { method: 'DELETE' }); toast('Employee deleted.'); load(); } catch (err) { toast(err.message, 'error'); }
          }
          return;
        }
        const pw = A.profilePhotoCard(u, { uploadUrl: `/api/admin/users/${u.id}/profile-photo`, removeUrl: `/api/admin/users/${u.id}/profile-photo`, onUpdate: () => { A.modal.hide(); load(); } });
        A.modal.show('Edit employee', `${pw.html}<hr class="my-3"><form id="empF" novalidate><div class="row g-3">
          <div class="col-md-6"><label class="form-label">Email</label><input class="form-control" value="${esc(u.email)}" disabled></div>
          <div class="col-md-6"><label class="form-label">Full name</label><input class="form-control" name="fullName" value="${esc(u.fullName)}" required maxlength="100"></div>
          <div class="col-md-6"><label class="form-label">Phone</label><input class="form-control" name="phone" value="${esc(u.phone)}" required maxlength="20"></div>
          <div class="col-md-6"><label class="form-label">Department</label><input class="form-control" name="department" value="${esc(u.department || '')}" maxlength="80"></div>
          <div class="col-md-6"><label class="form-label">Designation</label><input class="form-control" name="designation" value="${esc(u.designation || '')}" maxlength="80"></div>
          <div class="col-md-6"><label class="form-label">Specialization</label><input class="form-control" name="specialization" value="${esc(u.specialization || '')}" maxlength="150"></div>
          <div class="col-12"><label class="form-label">Address</label><textarea class="form-control" name="address" rows="2" maxlength="500">${esc(u.address || '')}</textarea></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="empEn" name="enabled" ${u.enabled ? 'checked' : ''}><label class="form-check-label" for="empEn">Account active</label></div></div>
        </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="empSave">Save changes</button>', 'modal-lg');
        pw.bind();
        $('#empSave').onclick = async e2 => {
          const f = $('#empF');
          await busy(e2.currentTarget, async () => {
            try {
              await api('/api/admin/employees/' + u.id, { method: 'PUT', body: { fullName: f.elements.fullName.value, phone: f.elements.phone.value, department: f.elements.department.value, designation: f.elements.designation.value, specialization: f.elements.specialization.value, address: f.elements.address.value, enabled: f.elements.enabled.checked } });
              A.modal.hide(); toast('Employee updated.'); load();
            } catch (err) { showErrors(f, err); }
          });
        };
      };
    };

    $('#addEmp').onclick = () => {
      A.modal.show('Onboard new employee', `<form id="newEmpF" novalidate><div class="row g-3">
        <div class="col-12"><div class="photo-uploader">
          <img class="avatar-img avatar-lg" id="nePrev" src="/images/default-avatar.svg" alt="Preview">
          <div><label class="form-label mb-1">Profile photo (optional)</label><input class="form-control form-control-sm" id="nePhoto" type="file" accept="image/jpeg,image/png,image/webp"><div class="form-text">JPG, PNG or WebP up to 5 MB.</div></div>
        </div></div>
        <div class="col-md-6"><label class="form-label">Full name *</label><input class="form-control" name="fullName" required maxlength="100"></div>
        <div class="col-md-6"><label class="form-label">Email *</label><input class="form-control" name="email" type="email" required maxlength="150"></div>
        <div class="col-md-6"><label class="form-label">Phone *</label><input class="form-control" name="phone" required maxlength="20"></div>
        <div class="col-md-6"><label class="form-label">Initial password *</label><input class="form-control" name="password" type="password" required placeholder="8+ chars, letters & numbers"></div>
        <div class="col-md-4"><label class="form-label">Department</label><input class="form-control" name="department" placeholder="e.g. Fabrication" maxlength="80"></div>
        <div class="col-md-4"><label class="form-label">Designation</label><input class="form-control" name="designation" placeholder="e.g. Senior Welder" maxlength="80"></div>
        <div class="col-md-4"><label class="form-label">Specialization</label><input class="form-control" name="specialization" placeholder="e.g. TIG / MIG Welding" maxlength="150"></div>
        <div class="col-12"><label class="form-label">Address</label><textarea class="form-control" name="address" rows="2" maxlength="500"></textarea></div>
      </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="neSave">Create Employee</button>', 'modal-lg');
      $('#nePhoto').onchange = e => { const fl = e.target.files[0]; if (fl) $('#nePrev').src = URL.createObjectURL(fl); };
      $('#neSave').onclick = async ev => {
        const f = $('#newEmpF'), photo = $('#nePhoto').files[0];
        if (photo && photo.size > 5 * 1024 * 1024) return toast('Photo must be 5 MB or smaller.', 'error');
        const payload = { fullName: f.elements.fullName.value, email: f.elements.email.value, phone: f.elements.phone.value, password: f.elements.password.value, department: f.elements.department.value, designation: f.elements.designation.value, specialization: f.elements.specialization.value, address: f.elements.address.value };
        await busy(ev.currentTarget, async () => {
          try {
            if (photo) {
              const fd = new FormData();
              fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
              fd.append('photo', photo);
              await api('/api/admin/employees', { method: 'POST', body: fd });
            } else {
              await api('/api/admin/employees', { method: 'POST', body: payload });
            }
            A.modal.hide(); toast('Employee created.'); load();
          } catch (err) { showErrors(f, err); }
        });
      };
    };
    $('#fq').oninput = debounce(e => { st.q = e.target.value; st.page = 0; load(); });
    await load();
  });

  // ---------------------------------------------------------------- PHASE 2: SUPPLIERS
  A.route('/suppliers', 'Suppliers', async () => {
    const st = { q: '', page: 0 };
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Suppliers</h2>
      <input id="fq" class="form-control form-control-sm search ms-auto" type="search" placeholder="Search supplier, company, GST">
      <button class="btn btn-bronze btn-sm" id="addSup"><i class="bi bi-plus-lg"></i> Add Supplier</button></div><div id="list"></div></div>`;

    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/suppliers?q=${encodeURIComponent(st.q)}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(u => `<tr>
        <td><div class="d-flex align-items-center gap-2">${avatar(u.profilePhotoUrl, u.fullName, 'avatar-sm')}<div><b>${esc(u.companyName || u.fullName)}</b><div class="text-grey small">${esc(u.contactPerson || u.fullName)} &middot; ${esc(u.email)}</div></div></div></td>
        <td>${esc(u.specialization || '—')}</td>
        <td>${esc(u.gstNumber || '—')}</td>
        <td>${esc(u.phone)}</td>
        <td>${u.enabled ? pill('ACCEPTED', 'Active') : pill('REJECTED', 'Disabled')}</td>
        <td class="text-end text-nowrap">${btn('edit', u.id, 'Edit')} ${btn('del', u.id, 'Delete', 'btn-danger-soft')}</td></tr>`).join(''),
        ['Supplier', 'Materials Supplied', 'GSTIN', 'Phone', 'Status', '']) + pager(p) : empty('bi-truck', 'No suppliers added yet.');
      $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#list').onclick = async ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return;
        const u = p.content.find(x => String(x.id) === b.dataset.id); if (!u) return;
        if (b.dataset.act === 'del') {
          if (await A.confirm('Delete supplier?', `Delete ${u.companyName || u.fullName}?`, 'Delete', true)) {
            try { await api('/api/admin/suppliers/' + u.id, { method: 'DELETE' }); toast('Supplier deleted.'); load(); } catch (err) { toast(err.message, 'error'); }
          }
          return;
        }
        A.modal.show('Edit supplier', `<form id="supF" novalidate><div class="row g-3">
          <div class="col-md-6"><label class="form-label">Company name *</label><input class="form-control" name="companyName" value="${esc(u.companyName || '')}" required maxlength="150"></div>
          <div class="col-md-6"><label class="form-label">Account holder name *</label><input class="form-control" name="fullName" value="${esc(u.fullName)}" required maxlength="100"></div>
          <div class="col-md-6"><label class="form-label">Contact person</label><input class="form-control" name="contactPerson" value="${esc(u.contactPerson || '')}" maxlength="100"></div>
          <div class="col-md-6"><label class="form-label">Phone *</label><input class="form-control" name="phone" value="${esc(u.phone)}" required maxlength="20"></div>
          <div class="col-md-6"><label class="form-label">Materials / Specialization</label><input class="form-control" name="specialization" value="${esc(u.specialization || '')}" maxlength="150"></div>
          <div class="col-md-6"><label class="form-label">GST Number</label><input class="form-control" name="gstNumber" value="${esc(u.gstNumber || '')}" maxlength="30"></div>
          <div class="col-12"><label class="form-label">Address</label><textarea class="form-control" name="address" rows="2" maxlength="500">${esc(u.address || '')}</textarea></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="supEn" name="enabled" ${u.enabled ? 'checked' : ''}><label class="form-check-label" for="supEn">Account active</label></div></div>
        </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="supSave">Save</button>', 'modal-lg');
        $('#supSave').onclick = async e2 => {
          const f = $('#supF');
          await busy(e2.currentTarget, async () => {
            try {
              await api('/api/admin/suppliers/' + u.id, { method: 'PUT', body: { fullName: f.elements.fullName.value, phone: f.elements.phone.value, companyName: f.elements.companyName.value, contactPerson: f.elements.contactPerson.value, specialization: f.elements.specialization.value, gstNumber: f.elements.gstNumber.value, address: f.elements.address.value, enabled: f.elements.enabled.checked } });
              A.modal.hide(); toast('Supplier saved.'); load();
            } catch (err) { showErrors(f, err); }
          });
        };
      };
    };

    $('#addSup').onclick = () => {
      A.modal.show('Add supplier', `<form id="newSupF" novalidate><div class="row g-3">
        <div class="col-md-6"><label class="form-label">Company name *</label><input class="form-control" name="companyName" required maxlength="150"></div>
        <div class="col-md-6"><label class="form-label">Account holder name *</label><input class="form-control" name="fullName" required maxlength="100"></div>
        <div class="col-md-6"><label class="form-label">Email *</label><input class="form-control" name="email" type="email" required maxlength="150"></div>
        <div class="col-md-6"><label class="form-label">Phone *</label><input class="form-control" name="phone" required maxlength="20"></div>
        <div class="col-md-6"><label class="form-label">Initial password *</label><input class="form-control" name="password" type="password" required placeholder="8+ chars, letters & numbers"></div>
        <div class="col-md-6"><label class="form-label">Contact person</label><input class="form-control" name="contactPerson" maxlength="100"></div>
        <div class="col-md-6"><label class="form-label">Materials supplied</label><input class="form-control" name="specialization" placeholder="e.g. MS Plates, SS Pipes" maxlength="150"></div>
        <div class="col-md-6"><label class="form-label">GST Number</label><input class="form-control" name="gstNumber" maxlength="30"></div>
        <div class="col-12"><label class="form-label">Address</label><textarea class="form-control" name="address" rows="2" maxlength="500"></textarea></div>
      </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="nsSave">Create Supplier</button>', 'modal-lg');
      $('#nsSave').onclick = async ev => {
        const f = $('#newSupF');
        await busy(ev.currentTarget, async () => {
          try {
            await api('/api/admin/suppliers', { method: 'POST', body: { fullName: f.elements.fullName.value, email: f.elements.email.value, phone: f.elements.phone.value, password: f.elements.password.value, companyName: f.elements.companyName.value, contactPerson: f.elements.contactPerson.value, specialization: f.elements.specialization.value, gstNumber: f.elements.gstNumber.value, address: f.elements.address.value } });
            A.modal.hide(); toast('Supplier added.'); load();
          } catch (err) { showErrors(f, err); }
        });
      };
    };
    $('#fq').oninput = debounce(e => { st.q = e.target.value; st.page = 0; load(); });
    await load();
  });

  // ---------------------------------------------------------------- PHASE 2: EMPLOYEE TASKS
  A.route('/tasks', 'Employee Tasks', async () => {
    const [emps, prjPage] = await Promise.all([api('/api/admin/employees/all'), api('/api/admin/projects?size=100')]);
    const projs = prjPage.content || [];
    const st = { status: '', page: 0 };
    const TASK_ST = ['PENDING', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'CANCELLED'];
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Employee tasks</h2>
      <select id="ts" class="form-select form-select-sm ms-auto" style="width:auto"><option value="">All statuses</option>${statusOpts(TASK_ST, '')}</select>
      <button class="btn btn-bronze btn-sm" id="addTask"><i class="bi bi-plus-lg"></i> Assign Task</button></div><div id="list"></div></div>`;

    const empOpts = cur => emps.map(e => `<option value="${e.id}" ${String(e.id) === String(cur) ? 'selected' : ''}>${esc(e.fullName)}${e.designation ? ' (' + esc(e.designation) + ')' : ''}</option>`).join('');
    const prjOpts = cur => '<option value="">— Standalone / Workshop task —</option>' + projs.map(p => `<option value="${p.id}" ${String(p.id) === String(cur) ? 'selected' : ''}>${esc(p.projectNo)} — ${esc(p.title)}</option>`).join('');

    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/tasks?status=${st.status}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(t => `<tr>
        <td><b>${esc(t.taskNo)}</b></td>
        <td><b>${esc(t.title)}</b>${t.projectNo ? `<div class="text-grey small">${esc(t.projectNo)} &middot; ${esc(t.projectTitle || '')}</div>` : ''}</td>
        <td><div class="d-flex align-items-center gap-2">${avatar(t.assignedToPhotoUrl, t.assignedToName, 'avatar-sm')}<span>${esc(t.assignedToName)}</span></div></td>
        <td>${pill(t.priority)}</td>
        <td>${pill(t.status)}</td>
        <td>${fdate(t.dueDate)}</td>
        <td class="text-end text-nowrap">${btn('edit', t.id, 'Edit')} ${btn('del', t.id, 'Delete', 'btn-danger-soft')}</td></tr>`).join(''),
        ['Task', 'Title & Project', 'Assigned To', 'Priority', 'Status', 'Due Date', '']) + pager(p) : empty('bi-list-check', 'No tasks assigned yet.');
      $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#list').onclick = async ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return;
        const t = p.content.find(x => String(x.id) === b.dataset.id); if (!t) return;
        if (b.dataset.act === 'del') {
          if (await A.confirm('Delete task?', `Delete ${t.taskNo}?`, 'Delete', true)) {
            try { await api('/api/admin/tasks/' + t.id, { method: 'DELETE' }); toast('Task deleted.'); load(); } catch (err) { toast(err.message, 'error'); }
          }
          return;
        }
        A.modal.show(`Edit ${t.taskNo}`, `<form id="tf" novalidate><div class="row g-3">
          <div class="col-12"><label class="form-label">Title *</label><input class="form-control" name="title" value="${esc(t.title)}" required maxlength="150"></div>
          <div class="col-md-6"><label class="form-label">Assign to *</label><select class="form-select" name="assignedToId">${empOpts(t.assignedToId)}</select></div>
          <div class="col-md-6"><label class="form-label">Project (optional)</label><select class="form-select" name="projectId">${prjOpts(t.projectId)}</select></div>
          <div class="col-md-4"><label class="form-label">Priority</label><select class="form-select" name="priority">${statusOpts(['LOW', 'NORMAL', 'HIGH', 'URGENT'], t.priority)}</select></div>
          <div class="col-md-4"><label class="form-label">Status</label><select class="form-select" name="status">${statusOpts(TASK_ST, t.status)}</select></div>
          <div class="col-md-4"><label class="form-label">Due date</label><input class="form-control" name="dueDate" type="date" value="${esc(t.dueDate || '')}"></div>
          <div class="col-12"><label class="form-label">Description</label><textarea class="form-control" name="description" rows="2" maxlength="2000">${esc(t.description || '')}</textarea></div>
          <div class="col-12"><label class="form-label">Work notes</label><textarea class="form-control" name="workNotes" rows="2" maxlength="2000">${esc(t.workNotes || '')}</textarea></div>
        </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="tSave">Save</button>', 'modal-lg');
        $('#tSave').onclick = async e2 => {
          const f = $('#tf');
          await busy(e2.currentTarget, async () => {
            try {
              await api('/api/admin/tasks/' + t.id, { method: 'PUT', body: { title: f.elements.title.value, description: f.elements.description.value, assignedToId: Number(f.elements.assignedToId.value), projectId: f.elements.projectId.value ? Number(f.elements.projectId.value) : null, priority: f.elements.priority.value, status: f.elements.status.value, dueDate: f.elements.dueDate.value || null, workNotes: f.elements.workNotes.value } });
              A.modal.hide(); toast('Task saved.'); load();
            } catch (err) { showErrors(f, err); }
          });
        };
      };
    };

    $('#addTask').onclick = () => {
      if (!emps.length) return toast('Add at least one active employee first.', 'error');
      A.modal.show('Assign new task', `<form id="ntf" novalidate><div class="row g-3">
        <div class="col-12"><label class="form-label">Task title *</label><input class="form-control" name="title" required maxlength="150" placeholder="e.g. TIG welding of stainless steel hopper"></div>
        <div class="col-md-6"><label class="form-label">Assign to employee *</label><select class="form-select" name="assignedToId">${empOpts('')}</select></div>
        <div class="col-md-6"><label class="form-label">Link to project (optional)</label><select class="form-select" name="projectId">${prjOpts('')}</select></div>
        <div class="col-md-6"><label class="form-label">Priority</label><select class="form-select" name="priority">${statusOpts(['LOW', 'NORMAL', 'HIGH', 'URGENT'], 'NORMAL')}</select></div>
        <div class="col-md-6"><label class="form-label">Due date</label><input class="form-control" name="dueDate" type="date"></div>
        <div class="col-12"><label class="form-label">Instructions / specifications</label><textarea class="form-control" name="description" rows="3" maxlength="2000"></textarea></div>
      </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="ntSave">Assign Task</button>', 'modal-lg');
      $('#ntSave').onclick = async ev => {
        const f = $('#ntf');
        await busy(ev.currentTarget, async () => {
          try {
            await api('/api/admin/tasks', { method: 'POST', body: { title: f.elements.title.value, description: f.elements.description.value, assignedToId: Number(f.elements.assignedToId.value), projectId: f.elements.projectId.value ? Number(f.elements.projectId.value) : null, priority: f.elements.priority.value, dueDate: f.elements.dueDate.value || null } });
            A.modal.hide(); toast('Task assigned and employee notified.'); load();
          } catch (err) { showErrors(f, err); }
        });
      };
    };
    $('#ts').onchange = e => { st.status = e.target.value; st.page = 0; load(); };
    await load();
  });

  // ---------------------------------------------------------------- PHASE 3: INVENTORY & STOCK
  A.route('/inventory', 'Inventory & Stock', async () => {
    const [sum, sups, txPage] = await Promise.all([
      api('/api/admin/inventory/summary'),
      api('/api/admin/suppliers/all'),
      api('/api/admin/inventory/transactions?size=10')
    ]);
    const st = { q: '', lowOnly: false, page: 0 };
    const supOpts = cur => '<option value="">— No default supplier —</option>' + sups.map(s => `<option value="${s.id}" ${String(s.id) === String(cur) ? 'selected' : ''}>${esc(s.companyName || s.fullName)}</option>`).join('');
    const alertBanner = sum.lowStockCount ? `<div class="alert-lite bad mb-3"><i class="bi bi-exclamation-triangle-fill"></i> <b>${sum.lowStockCount} material${sum.lowStockCount === 1 ? '' : 's'} at or below reorder level:</b> ${sum.lowStockItems.slice(0, 4).map(m => `${esc(m.name)} (${Number(m.currentStock)} ${esc(m.unit)})`).join(', ')}</div>` : '';

    view().innerHTML = `${alertBanner}
      <div class="stat-grid">
        ${A.stat(sum.totalMaterials, 'Tracked materials')}
        ${A.stat(sum.lowStockCount, 'Low-stock alerts', null, sum.lowStockCount ? 'accent-amber' : 'accent-sage')}
        ${A.stat(sum.openPurchaseOrders, 'Open purchase orders', '#/purchase-orders')}
        ${A.stat(money(sum.totalStockValue), 'Estimated stock value', null, 'accent-copper')}
      </div>
      <div class="panel"><div class="panel-h"><h2>Materials catalogue</h2>
        <div class="form-check form-switch ms-auto me-2 mb-0"><input class="form-check-input" type="checkbox" id="lowSw"><label class="form-check-label small" for="lowSw">Low stock only</label></div>
        <input id="mq" class="form-control form-control-sm search" type="search" placeholder="Search SKU or material">
        <button class="btn btn-bronze btn-sm" id="addMat"><i class="bi bi-plus-lg"></i> Add Material</button>
      </div><div id="matList"></div></div>
      <div class="panel"><div class="panel-h"><h2>Recent stock movements</h2></div>
        ${txPage.content.length ? table(txPage.content.map(t => `<tr><td>${fdt(t.createdAt)}</td><td><b>${esc(t.materialSku)}</b> &middot; ${esc(t.materialName)}</td><td>${pill(t.type)}</td><td class="text-end">${Number(t.quantity)}</td><td class="text-end fw-semibold">${Number(t.balanceAfter)}</td><td class="text-grey small">${esc(t.referenceNo || '')} ${esc(t.notes || '')}</td></tr>`).join(''),
          ['When', 'Material', 'Type', 'Qty', 'Balance', 'Reference / Notes']) : empty('bi-arrow-left-right', 'No stock transactions recorded yet.')}
      </div>`;

    const matForm = m => `<form id="mf" novalidate><div class="row g-3">
      <div class="col-md-4"><label class="form-label">SKU *</label><input class="form-control" name="sku" value="${esc(m ? m.sku : '')}" required maxlength="40" placeholder="e.g. MS-PLATE-10MM"></div>
      <div class="col-md-8"><label class="form-label">Material name *</label><input class="form-control" name="name" value="${esc(m ? m.name : '')}" required maxlength="150"></div>
      <div class="col-md-4"><label class="form-label">Category *</label><input class="form-control" name="category" value="${esc(m ? m.category : 'Raw Steel')}" required maxlength="80"></div>
      <div class="col-md-4"><label class="form-label">Unit *</label><input class="form-control" name="unit" value="${esc(m ? m.unit : 'kg')}" required maxlength="30" placeholder="kg, sheets, pcs, m"></div>
      <div class="col-md-4"><label class="form-label">Unit price (₹) *</label><input class="form-control" name="unitPrice" type="number" min="0" step="0.01" value="${m ? m.unitPrice : 0}" required></div>
      <div class="col-md-4"><label class="form-label">${m ? 'Current stock' : 'Opening stock'} *</label><input class="form-control" name="currentStock" type="number" min="0" step="0.001" value="${m ? m.currentStock : 0}" ${m ? 'readonly' : ''} required></div>
      <div class="col-md-4"><label class="form-label">Reorder level *</label><input class="form-control" name="reorderLevel" type="number" min="0" step="0.001" value="${m ? m.reorderLevel : 10}" required></div>
      <div class="col-md-4"><label class="form-label">Storage bay / location</label><input class="form-control" name="location" value="${esc(m ? m.location || '' : '')}" maxlength="120" placeholder="Rack A2"></div>
      <div class="col-md-8"><label class="form-label">Preferred supplier</label><select class="form-select" name="supplierId">${supOpts(m ? m.supplierId : '')}</select></div>
      <div class="col-md-4 d-flex align-items-end"><div class="form-check"><input class="form-check-input" type="checkbox" id="matAct" name="active" ${!m || m.active ? 'checked' : ''}><label class="form-check-label" for="matAct">Active</label></div></div>
      <div class="col-12"><label class="form-label">Description / grade</label><textarea class="form-control" name="description" rows="2" maxlength="500">${esc(m ? m.description || '' : '')}</textarea></div>
    </div></form>`;

    const load = async () => {
      $('#matList').innerHTML = spinner();
      const p = await api(`/api/admin/materials?q=${encodeURIComponent(st.q)}&lowStockOnly=${st.lowOnly}&page=${st.page}&size=15`);
      $('#matList').innerHTML = p.content.length ? table(p.content.map(m => `<tr>
        <td><b>${esc(m.sku)}</b><div class="text-grey small">${esc(m.location || '')}</div></td>
        <td><b>${esc(m.name)}</b><div class="text-grey small">${esc(m.category)}${m.supplierName ? ' &middot; ' + esc(m.supplierName) : ''}</div></td>
        <td class="text-end"><b>${Number(m.currentStock)} ${esc(m.unit)}</b><div class="text-grey small">Min ${Number(m.reorderLevel)}</div></td>
        <td class="text-end">${money(m.unitPrice)}</td>
        <td>${m.lowStock ? pill('LOW_STOCK', 'Low Stock') : pill('ACCEPTED', 'In Stock')}</td>
        <td class="text-end text-nowrap">${btn('stock', m.id, '<i class="bi bi-arrow-down-up"></i> Stock', 'btn-bronze')} ${btn('edit', m.id, 'Edit')}</td></tr>`).join(''),
        ['SKU', 'Material', 'Stock', 'Unit Price', 'Status', '']) + pager(p) : empty('bi-box-seam', 'No materials match.');
      $$('[data-p]', $('#matList')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#matList').onclick = ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return;
        const m = p.content.find(x => String(x.id) === b.dataset.id); if (!m) return;
        if (b.dataset.act === 'stock') {
          A.modal.show(`Adjust stock — ${m.name}`, `<p class="text-grey small">Current balance: <b>${Number(m.currentStock)} ${esc(m.unit)}</b> (Reorder level: ${Number(m.reorderLevel)})</p>
            <form id="stf" novalidate><div class="row g-3">
              <div class="col-md-6"><label class="form-label">Transaction type</label><select class="form-select" name="type"><option value="STOCK_IN">Stock In (Add)</option><option value="STOCK_OUT">Stock Out (Issue / Consume)</option><option value="ADJUSTMENT">Set Exact Balance (Audit)</option></select></div>
              <div class="col-md-6"><label class="form-label">Quantity (${esc(m.unit)}) *</label><input class="form-control" name="quantity" type="number" min="0.001" step="0.001" required></div>
              <div class="col-md-6"><label class="form-label">Reference (Job / Challan / PO)</label><input class="form-control" name="referenceNo" maxlength="80"></div>
              <div class="col-md-6"><label class="form-label">Notes</label><input class="form-control" name="notes" maxlength="500"></div>
            </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="stGo">Record movement</button>');
          $('#stGo').onclick = async e2 => {
            const f = $('#stf');
            await busy(e2.currentTarget, async () => {
              try {
                await api(`/api/admin/materials/${m.id}/stock`, { method: 'POST', body: { type: f.elements.type.value, quantity: Number(f.elements.quantity.value), referenceNo: f.elements.referenceNo.value, notes: f.elements.notes.value } });
                A.modal.hide(); toast('Stock updated.'); A.reload();
              } catch (err) { showErrors(f, err); }
            });
          };
          return;
        }
        A.modal.show(`Edit ${m.sku}`, matForm(m), '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="mSave">Save material</button>', 'modal-lg');
        $('#mSave').onclick = async e2 => {
          const f = $('#mf');
          await busy(e2.currentTarget, async () => {
            try {
              await api('/api/admin/materials/' + m.id, { method: 'PUT', body: { sku: f.elements.sku.value, name: f.elements.name.value, category: f.elements.category.value, unit: f.elements.unit.value, currentStock: Number(f.elements.currentStock.value), reorderLevel: Number(f.elements.reorderLevel.value), unitPrice: Number(f.elements.unitPrice.value), supplierId: f.elements.supplierId.value ? Number(f.elements.supplierId.value) : null, location: f.elements.location.value, description: f.elements.description.value, active: f.elements.active.checked } });
              A.modal.hide(); toast('Material updated.'); A.reload();
            } catch (err) { showErrors(f, err); }
          });
        };
      };
    };

    $('#addMat').onclick = () => {
      A.modal.show('Add material', matForm(null), '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="mSave">Add Material</button>', 'modal-lg');
      $('#mSave').onclick = async ev => {
        const f = $('#mf');
        await busy(ev.currentTarget, async () => {
          try {
            await api('/api/admin/materials', { method: 'POST', body: { sku: f.elements.sku.value, name: f.elements.name.value, category: f.elements.category.value, unit: f.elements.unit.value, currentStock: Number(f.elements.currentStock.value), reorderLevel: Number(f.elements.reorderLevel.value), unitPrice: Number(f.elements.unitPrice.value), supplierId: f.elements.supplierId.value ? Number(f.elements.supplierId.value) : null, location: f.elements.location.value, description: f.elements.description.value, active: f.elements.active.checked } });
            A.modal.hide(); toast('Material added.'); A.reload();
          } catch (err) { showErrors(f, err); }
        });
      };
    };
    $('#lowSw').onchange = e => { st.lowOnly = e.target.checked; st.page = 0; load(); };
    $('#mq').oninput = debounce(e => { st.q = e.target.value; st.page = 0; load(); });
    await load();
  });

  // ---------------------------------------------------------------- PHASE 3: PURCHASE ORDERS
  A.route('/purchase-orders', 'Purchase Orders', async () => {
    const [sups, mats] = await Promise.all([api('/api/admin/suppliers/all'), api('/api/admin/materials/all')]);
    const st = { status: '', page: 0 };
    const PO_ST = ['ORDERED', 'RECEIVED', 'CANCELLED'];
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Purchase orders</h2>
      <select id="ps" class="form-select form-select-sm ms-auto" style="width:auto"><option value="">All statuses</option>${statusOpts(PO_ST, '')}</select>
      <button class="btn btn-bronze btn-sm" id="addPo"><i class="bi bi-plus-lg"></i> New Purchase Order</button></div><div id="list"></div></div>`;

    const load = async () => {
      $('#list').innerHTML = spinner();
      const p = await api(`/api/admin/purchase-orders?status=${st.status}&page=${st.page}&size=15`);
      $('#list').innerHTML = p.content.length ? table(p.content.map(po => `<tr>
        <td><b>${esc(po.poNo)}</b></td>
        <td><b>${esc(po.supplierCompany || po.supplierName)}</b></td>
        <td>${fdate(po.orderDate)}<div class="text-grey small">Exp ${fdate(po.expectedDate)}</div></td>
        <td>${pill(po.status)}</td>
        <td class="text-end fw-semibold">${money(po.totalAmount)}</td>
        <td class="text-end text-nowrap">${btn('view', po.id, 'Details')} ${po.status === 'ORDERED' ? btn('recv', po.id, '<i class="bi bi-check2-circle"></i> Receive', 'btn-bronze') + ' ' + btn('cancel', po.id, 'Cancel', 'btn-danger-soft') : ''}</td></tr>`).join(''),
        ['PO No.', 'Supplier', 'Dates', 'Status', 'Total', '']) + pager(p) : empty('bi-cart-check', 'No purchase orders yet.');
      $$('[data-p]', $('#list')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#list').onclick = async ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return;
        const po = p.content.find(x => String(x.id) === b.dataset.id); if (!po) return;
        if (b.dataset.act === 'recv') {
          if (await A.confirm('Mark PO as received?', `Receiving ${po.poNo} will automatically add linked material quantities to inventory stock.`, 'Confirm Receipt')) {
            try { await api(`/api/admin/purchase-orders/${po.id}/receive`, { method: 'POST', body: {} }); toast('PO received and inventory updated.'); load(); } catch (err) { toast(err.message, 'error'); }
          }
          return;
        }
        if (b.dataset.act === 'cancel') {
          if (await A.confirm('Cancel purchase order?', `Cancel ${po.poNo}?`, 'Cancel PO', true)) {
            try { await api(`/api/admin/purchase-orders/${po.id}/cancel`, { method: 'POST', body: {} }); toast('PO cancelled.'); load(); } catch (err) { toast(err.message, 'error'); }
          }
          return;
        }
        const items = po.items.map(i => `<tr><td>${esc(i.materialSku || '—')}</td><td>${esc(i.description)}</td><td class="text-end">${Number(i.quantity)} ${esc(i.unit || '')}</td><td class="text-end">${money(i.unitPrice)}</td><td class="text-end">${money(i.amount)}</td></tr>`).join('');
        A.modal.show(po.poNo, `<div class="mb-3">${pill(po.status)} <span class="text-grey small ms-2">Supplier: <b>${esc(po.supplierCompany || po.supplierName)}</b> &middot; Ordered ${fdate(po.orderDate)}</span></div>
          ${table(items, ['SKU', 'Description', 'Qty', 'Unit Price', 'Amount'])}
          <div class="sum mt-3"><div class="total"><span>Order Total</span><span>${money(po.totalAmount)}</span></div></div>
          ${po.notes ? `<div class="note mt-3"><b>Notes:</b> ${esc(po.notes)}</div>` : ''}`, '', 'modal-lg');
      };
    };

    $('#addPo').onclick = () => {
      if (!sups.length) return toast('Add at least one active supplier first.', 'error');
      const matSel = () => '<option value="">— Custom item —</option>' + mats.map(m => `<option value="${m.id}" data-name="${esc(m.name)}" data-unit="${esc(m.unit)}" data-price="${m.unitPrice}">${esc(m.sku)} — ${esc(m.name)}</option>`).join('');
      const row = () => `<tr><td><select class="form-select form-select-sm po-mat">${matSel()}</select></td><td><input class="form-control form-control-sm po-desc" placeholder="Item description" required></td><td style="width:90px"><input class="form-control form-control-sm po-qty" type="number" min="0.001" step="0.001" value="1"></td><td style="width:80px"><input class="form-control form-control-sm po-unit" value="kg"></td><td style="width:120px"><input class="form-control form-control-sm po-rate" type="number" min="0" step="0.01" value="0"></td><td><button type="button" class="btn btn-danger-soft btn-sm po-del">&times;</button></td></tr>`;
      A.modal.show('Create purchase order', `<form id="pof" novalidate><div class="row g-3 mb-3">
        <div class="col-md-6"><label class="form-label">Supplier *</label><select class="form-select" name="supplierId">${sups.map(s => `<option value="${s.id}">${esc(s.companyName || s.fullName)}</option>`).join('')}</select></div>
        <div class="col-md-3"><label class="form-label">Order date</label><input class="form-control" name="orderDate" type="date" value="${new Date().toISOString().slice(0, 10)}"></div>
        <div class="col-md-3"><label class="form-label">Expected delivery</label><input class="form-control" name="expectedDate" type="date"></div>
      </div>
      <div class="tbl-wrap"><table class="tbl"><thead><tr><th>Material (optional)</th><th>Description</th><th>Qty</th><th>Unit</th><th>Rate (₹)</th><th></th></tr></thead><tbody id="poBody">${row()}</tbody></table></div>
      <button type="button" class="btn btn-soft btn-sm mt-2" id="poAddRow"><i class="bi bi-plus-lg"></i> Add item</button>
      <div class="mt-3"><label class="form-label">Notes</label><textarea class="form-control" name="notes" rows="2" maxlength="1000"></textarea></div></form>`,
      '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="poSave">Issue Purchase Order</button>', 'modal-xl');
      const mb = $('#appModalBody');
      mb.onchange = ev => {
        const s = ev.target.closest('.po-mat'); if (!s) return;
        const opt = s.selectedOptions[0]; const tr = s.closest('tr');
        if (opt && opt.value) { $('.po-desc', tr).value = opt.dataset.name; $('.po-unit', tr).value = opt.dataset.unit; $('.po-rate', tr).value = opt.dataset.price; }
      };
      mb.onclick = ev => {
        if (ev.target.closest('#poAddRow')) $('#poBody').insertAdjacentHTML('beforeend', row());
        if (ev.target.closest('.po-del') && $$('#poBody tr').length > 1) ev.target.closest('tr').remove();
      };
      $('#poSave').onclick = async ev => {
        const f = $('#pof');
        const items = $$('#poBody tr').map(tr => ({ materialId: $('.po-mat', tr).value ? Number($('.po-mat', tr).value) : null, description: $('.po-desc', tr).value.trim(), quantity: Number($('.po-qty', tr).value), unit: $('.po-unit', tr).value.trim(), unitPrice: Number($('.po-rate', tr).value) }));
        await busy(ev.currentTarget, async () => {
          try {
            await api('/api/admin/purchase-orders', { method: 'POST', body: { supplierId: Number(f.elements.supplierId.value), orderDate: f.elements.orderDate.value || null, expectedDate: f.elements.expectedDate.value || null, notes: f.elements.notes.value, items } });
            A.modal.hide(); toast('Purchase order issued and supplier notified.'); load();
          } catch (err) { toast(err.message, 'error'); }
        });
      };
    };
    $('#ps').onchange = e => { st.status = e.target.value; st.page = 0; load(); };
    await load();
  });

  // ---------------------------------------------------------------- PHASE 4: FINANCE (INVOICES & PAYMENTS)
  A.route('/finance', 'Invoices & Payments', async () => {
    const [sum, custPage, payPage] = await Promise.all([
      api('/api/admin/finance/summary'),
      api('/api/admin/customers?size=100'),
      api('/api/admin/payments?size=10')
    ]);
    const custs = custPage.content || [];
    const st = { status: '', page: 0 };
    const INV_ST = ['UNPAID', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'CANCELLED'];

    view().innerHTML = `<div class="stat-grid">
      ${A.stat(sum.totalInvoices, 'Total invoices')}
      ${A.stat(money(sum.totalBilled), 'Total billed')}
      ${A.stat(money(sum.totalCollected), 'Total collected', null, 'accent-sage')}
      ${A.stat(money(sum.totalOutstanding), 'Outstanding balance', null, Number(sum.totalOutstanding) > 0 ? 'accent-amber' : '')}
    </div>
    <div class="panel"><div class="panel-h"><h2>Customer invoices</h2>
      <select id="is" class="form-select form-select-sm ms-auto" style="width:auto"><option value="">All statuses</option>${statusOpts(INV_ST, '')}</select>
      <button class="btn btn-bronze btn-sm" id="addInv"><i class="bi bi-plus-lg"></i> New Invoice</button></div><div id="invList"></div></div>
    <div class="panel"><div class="panel-h"><h2>Recent payments received</h2></div>
      ${payPage.content.length ? table(payPage.content.map(p => `<tr><td><b>${esc(p.paymentNo)}</b></td><td>${esc(p.invoiceNo)}</td><td>${esc(p.customerName)}</td><td>${fdate(p.paymentDate)}</td><td>${label(p.method)}</td><td class="text-grey small">${esc(p.referenceNo || '—')}</td><td class="text-end fw-semibold text-success">${money(p.amount)}</td></tr>`).join(''),
        ['Receipt', 'Invoice', 'Customer', 'Date', 'Method', 'Reference', 'Amount']) : empty('bi-cash-coin', 'No payments recorded yet.')}
    </div>`;

    const load = async () => {
      $('#invList').innerHTML = spinner();
      const p = await api(`/api/admin/invoices?status=${st.status}&page=${st.page}&size=15`);
      $('#invList').innerHTML = p.content.length ? table(p.content.map(i => `<tr>
        <td><b>${esc(i.invoiceNo)}</b>${i.projectNo ? `<div class="text-grey small">${esc(i.projectNo)}</div>` : ''}</td>
        <td><b>${esc(i.customerName)}</b><div class="text-grey small">${esc(i.customerEmail)}</div></td>
        <td>${fdate(i.issueDate)}<div class="text-grey small">Due ${fdate(i.dueDate)}</div></td>
        <td>${pill(i.status)}</td>
        <td class="text-end">${money(i.totalAmount)}</td>
        <td class="text-end fw-semibold">${money(i.balanceAmount)}</td>
        <td class="text-end text-nowrap">
          ${btn('view', i.id, 'Details')}
          ${['UNPAID', 'PARTIALLY_PAID', 'OVERDUE'].includes(i.status) ? btn('pay', i.id, '<i class="bi bi-cash"></i> Pay', 'btn-bronze') : ''}
          <a class="btn btn-soft btn-sm" href="/api/admin/invoices/${i.id}/pdf" target="_blank"><i class="bi bi-file-earmark-pdf"></i> PDF</a>
        </td></tr>`).join(''),
        ['Invoice', 'Customer', 'Dates', 'Status', 'Total', 'Balance', '']) + pager(p) : empty('bi-receipt', 'No invoices yet. Create one here or directly from an accepted quotation.');
      $$('[data-p]', $('#invList')).forEach(b => b.onclick = () => { st.page = Number(b.dataset.p); load(); });
      $('#invList').onclick = async ev => {
        const b = ev.target.closest('button[data-act]'); if (!b) return;
        const inv = p.content.find(x => String(x.id) === b.dataset.id); if (!inv) return;
        if (b.dataset.act === 'pay') {
          A.modal.show(`Record payment — ${inv.invoiceNo}`, `<p class="text-grey small">Customer: <b>${esc(inv.customerName)}</b> &middot; Balance due: <b>${money(inv.balanceAmount)}</b></p>
            <form id="payF" novalidate><div class="row g-3">
              <div class="col-md-6"><label class="form-label">Amount (₹) *</label><input class="form-control" name="amount" type="number" min="0.01" max="${inv.balanceAmount}" step="0.01" value="${inv.balanceAmount}" required></div>
              <div class="col-md-6"><label class="form-label">Payment date</label><input class="form-control" name="paymentDate" type="date" value="${new Date().toISOString().slice(0, 10)}"></div>
              <div class="col-md-6"><label class="form-label">Method *</label><select class="form-select" name="method"><option value="BANK_TRANSFER">Bank Transfer (NEFT/RTGS/IMPS)</option><option value="UPI">UPI</option><option value="CHEQUE">Cheque</option><option value="CASH">Cash</option><option value="CARD">Card</option></select></div>
              <div class="col-md-6"><label class="form-label">Reference / UTR / Cheque No.</label><input class="form-control" name="referenceNo" maxlength="100"></div>
              <div class="col-12"><label class="form-label">Notes</label><input class="form-control" name="notes" maxlength="500"></div>
            </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="payGo">Record Payment</button>');
          $('#payGo').onclick = async e2 => {
            const f = $('#payF');
            await busy(e2.currentTarget, async () => {
              try {
                await api(`/api/admin/invoices/${inv.id}/payments`, { method: 'POST', body: { amount: Number(f.elements.amount.value), paymentDate: f.elements.paymentDate.value || null, method: f.elements.method.value, referenceNo: f.elements.referenceNo.value, notes: f.elements.notes.value } });
                A.modal.hide(); toast('Payment recorded.'); A.reload();
              } catch (err) { showErrors(f, err); }
            });
          };
          return;
        }
        const itemsHtml = inv.items.map(it => `<tr><td>${esc(it.description)}</td><td class="text-end">${Number(it.quantity)} ${esc(it.unit || '')}</td><td class="text-end">${money(it.unitRate)}</td><td class="text-end">${money(it.amount)}</td></tr>`).join('');
        const paysHtml = inv.payments.length ? inv.payments.map(x => `<tr><td><b>${esc(x.paymentNo)}</b></td><td>${fdate(x.paymentDate)}</td><td>${label(x.method)}</td><td>${esc(x.referenceNo || '—')}</td><td class="text-end">${money(x.amount)}</td></tr>`).join('') : '<tr><td colspan="5" class="text-grey text-center py-3">No payments yet.</td></tr>';
        A.modal.show(inv.invoiceNo, `<div class="d-flex flex-wrap justify-content-between gap-2 mb-3">
          <div>${pill(inv.status)} <span class="text-grey small ms-2">${esc(inv.customerName)} &middot; Issued ${fdate(inv.issueDate)} &middot; Due ${fdate(inv.dueDate)}</span></div>
          <a class="btn btn-bronze btn-sm" href="/api/admin/invoices/${inv.id}/pdf" target="_blank"><i class="bi bi-file-earmark-pdf"></i> Download Tax Invoice PDF</a>
        </div>
        ${table(itemsHtml, ['Description', 'Qty', 'Rate', 'Amount'])}
        <div class="sum mt-3"><div><span>Subtotal</span><span>${money(inv.subtotal)}</span></div><div><span>GST (${Number(inv.gstPercent)}%)</span><span>${money(inv.gstAmount)}</span></div><div class="total"><span>Invoice Total</span><span>${money(inv.totalAmount)}</span></div><div><span>Paid</span><span>${money(inv.paidAmount)}</span></div><div><span><b>Balance Due</b></span><span><b>${money(inv.balanceAmount)}</b></span></div></div>
        <h3 class="h6 mt-4 mb-2">Payments</h3>${table(paysHtml, ['Receipt', 'Date', 'Method', 'Reference', 'Amount'])}`, '', 'modal-lg');
      };
    };

    $('#addInv').onclick = () => {
      if (!custs.length) return toast('No customers found.', 'error');
      const row = () => `<tr><td><input class="form-control form-control-sm in-desc" placeholder="Fabrication work / item description" required></td><td style="width:90px"><input class="form-control form-control-sm in-qty" type="number" min="0.001" step="0.001" value="1"></td><td style="width:80px"><input class="form-control form-control-sm in-unit" value="lot"></td><td style="width:130px"><input class="form-control form-control-sm in-rate" type="number" min="0" step="0.01" value="0"></td><td><button type="button" class="btn btn-danger-soft btn-sm in-del">&times;</button></td></tr>`;
      A.modal.show('Create tax invoice', `<form id="invF" novalidate><div class="row g-3 mb-3">
        <div class="col-md-5"><label class="form-label">Customer *</label><select class="form-select" name="customerId">${custs.map(c => `<option value="${c.id}">${esc(c.fullName)} (${esc(c.email)})</option>`).join('')}</select></div>
        <div class="col-md-2"><label class="form-label">GST % *</label><input class="form-control" name="gstPercent" type="number" min="0" max="100" step="0.01" value="18"></div>
        <div class="col-md-2"><label class="form-label">Issue date</label><input class="form-control" name="issueDate" type="date" value="${new Date().toISOString().slice(0, 10)}"></div>
        <div class="col-md-3"><label class="form-label">Due date</label><input class="form-control" name="dueDate" type="date" value="${new Date(Date.now() + 15 * 864e5).toISOString().slice(0, 10)}"></div>
      </div>
      <div class="tbl-wrap"><table class="tbl"><thead><tr><th>Description</th><th>Qty</th><th>Unit</th><th>Rate (₹)</th><th></th></tr></thead><tbody id="inBody">${row()}</tbody></table></div>
      <button type="button" class="btn btn-soft btn-sm mt-2" id="inAddRow"><i class="bi bi-plus-lg"></i> Add line</button>
      <div class="mt-3"><label class="form-label">Notes / Payment terms</label><textarea class="form-control" name="notes" rows="2" maxlength="1500"></textarea></div></form>`,
      '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="inSave">Create Invoice</button>', 'modal-xl');
      $('#appModalBody').onclick = ev => {
        if (ev.target.closest('#inAddRow')) $('#inBody').insertAdjacentHTML('beforeend', row());
        if (ev.target.closest('.in-del') && $$('#inBody tr').length > 1) ev.target.closest('tr').remove();
      };
      $('#inSave').onclick = async ev => {
        const f = $('#invF');
        const items = $$('#inBody tr').map(tr => ({ description: $('.in-desc', tr).value.trim(), quantity: Number($('.in-qty', tr).value), unit: $('.in-unit', tr).value.trim(), unitRate: Number($('.in-rate', tr).value) }));
        await busy(ev.currentTarget, async () => {
          try {
            await api('/api/admin/invoices', { method: 'POST', body: { customerId: Number(f.elements.customerId.value), issueDate: f.elements.issueDate.value || null, dueDate: f.elements.dueDate.value || null, gstPercent: Number(f.elements.gstPercent.value), notes: f.elements.notes.value, items } });
            A.modal.hide(); toast('Invoice created and customer notified.'); A.reload();
          } catch (err) { toast(err.message, 'error'); }
        });
      };
    };
    $('#is').onchange = e => { st.status = e.target.value; st.page = 0; load(); };
    await load();
  });

  // ---------------------------------------------------------------- PHASE 5: NOTIFICATIONS & ADMIN PROFILE
  A.route('/notifications', 'Notifications', () => A.renderNotifications(view()));
  A.route('/profile', 'My Profile & Photo', () => A.renderProfilePage(view()));

  // Boot Admin Console once all routes are registered
  A.start('Admin console').then(() => api('/api/admin/dashboard').then(d => setBadge(d.unreadMessages)).catch(() => {}));
})();
