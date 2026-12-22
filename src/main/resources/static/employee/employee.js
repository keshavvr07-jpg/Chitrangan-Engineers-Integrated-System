/* Employee portal: assigned tasks, status updates, work history, team directory, notifications, and profile photo settings. */
(() => {
  const { $, esc, fdate, fdt, label, pill, empty, avatar, api, toast, busy } = U;
  const view = () => $('#view');
  const table = (rows, head) => `<div class="tbl-wrap"><table class="tbl"><thead><tr>${head.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows}</tbody></table></div>`;
  const STATUS_LIST = ['PENDING', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED'];

  function openTaskModal(t) {
    const opts = STATUS_LIST.map(s => `<option value="${s}" ${s === t.status ? 'selected' : ''}>${label(s)}</option>`).join('');
    A.modal.show(`${t.taskNo} — ${t.title}`, `
      <div class="mb-3 d-flex flex-wrap gap-2 align-items-center">${pill(t.status)} ${pill(t.priority)} ${t.projectNo ? `<span class="pill tone-grey"><i class="bi bi-building"></i> ${esc(t.projectNo)}</span>` : ''}</div>
      ${t.description ? `<p class="mb-3" style="white-space:pre-wrap">${esc(t.description)}</p>` : ''}
      <dl class="kv mb-3">
        <dt>Assigned by</dt><dd>${esc(t.assignedBy || 'Admin')}</dd>
        <dt>Due date</dt><dd>${fdate(t.dueDate)}</dd>
        ${t.projectTitle ? `<dt>Project</dt><dd>${esc(t.projectTitle)}</dd>` : ''}
      </dl>
      <form id="tsf" novalidate>
        <div class="mb-3"><label class="form-label" for="tst">Update status</label><select class="form-select" id="tst" name="status">${opts}</select></div>
        <div class="mb-0"><label class="form-label" for="tsn">Work notes / shop-floor progress</label><textarea class="form-control" id="tsn" name="workNotes" rows="3" maxlength="2000" placeholder="Record welding progress, inspection checks, material usage, or blockers...">${esc(t.workNotes || '')}</textarea></div>
      </form>`,
      `<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="tsSave">Save update</button>`);
    $('#tsSave').onclick = async ev => {
      await busy(ev.currentTarget, async () => {
        try {
          await api(`/api/employee/tasks/${t.id}/status`, { method: 'PUT', body: { status: $('#tst').value, workNotes: $('#tsn').value } });
          A.modal.hide(); toast('Task status updated.'); A.reload();
        } catch (err) { toast(err.message, 'error'); }
      });
    };
  }

  function taskRows(list, showAction = true) {
    return list.map(t => `<tr>
      <td><b>${esc(t.taskNo)}</b></td>
      <td><b>${esc(t.title)}</b>${t.projectNo ? `<div class="text-grey small">${esc(t.projectNo)} &middot; ${esc(t.projectTitle || '')}</div>` : ''}${t.workNotes ? `<div class="text-grey small mt-1"><i class="bi bi-chat-square-text"></i> ${esc(t.workNotes.slice(0, 90))}${t.workNotes.length > 90 ? '…' : ''}</div>` : ''}</td>
      <td>${pill(t.priority)}</td>
      <td>${pill(t.status)}</td>
      <td>${fdate(t.dueDate)}</td>
      ${showAction ? `<td class="text-end"><button class="btn btn-bronze btn-sm js-upd" data-id="${t.id}">Update</button></td>` : `<td>${fdt(t.completedAt)}</td>`}
    </tr>`).join('');
  }

  A.route('/', 'Overview', async () => {
    const d = await api('/api/employee/dashboard');
    const welcome = `<div class="welcome-banner">
      ${avatar(A.me.profilePhotoUrl, A.me.name, 'avatar-lg js-my-avatar')}
      <div>
        <h2>Welcome, ${esc(A.me.name)}</h2>
        <p>Review your assigned fabrication and engineering tasks, log shop-floor progress, and keep your profile photo up to date.</p>
      </div>
      <div class="ms-auto d-flex flex-wrap gap-2">
        <a class="btn btn-bronze btn-sm" href="#/tasks"><i class="bi bi-list-check"></i> All Tasks</a>
        <a class="btn btn-soft btn-sm" href="#/profile"><i class="bi bi-camera"></i> Profile Photo</a>
      </div>
    </div>`;
    view().innerHTML = `${welcome}
      <div class="stat-grid">
        ${A.stat(d.totalTasks, 'Total assigned tasks', '#/tasks')}
        ${A.stat(d.pendingTasks, 'Pending start', '#/tasks', d.pendingTasks ? 'accent-amber' : '')}
        ${A.stat(d.inProgressTasks, 'In progress', '#/tasks', 'accent-copper')}
        ${A.stat(d.completedTasks, 'Completed', '#/history', 'accent-sage')}
      </div>
      <div class="panel"><div class="panel-h"><h2>Active tasks</h2><a class="btn btn-soft btn-sm ms-auto" href="#/tasks">View all</a></div>
        ${d.activeTasks.length ? table(taskRows(d.activeTasks), ['Task No.', 'Task & Project', 'Priority', 'Status', 'Due Date', '']) : empty('bi-check2-circle', 'No active tasks right now. Great job!')}
      </div>`;
    view().onclick = ev => {
      const b = ev.target.closest('.js-upd'); if (!b) return;
      const t = d.activeTasks.find(x => String(x.id) === b.dataset.id); if (t) openTaskModal(t);
    };
  });

  A.route('/tasks', 'Assigned Tasks', async () => {
    const list = await api('/api/employee/tasks');
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>All assigned tasks</h2><input class="form-control form-control-sm search ms-auto" id="tq" type="search" placeholder="Search tasks..."></div>
      ${list.length ? table(taskRows(list), ['Task No.', 'Task & Project', 'Priority', 'Status', 'Due Date', '']) : empty('bi-list-check', 'No tasks have been assigned to you yet.')}</div>`;
    if (list.length) A.filterTable($('#tq'), $('table', view()));
    view().onclick = ev => {
      const b = ev.target.closest('.js-upd'); if (!b) return;
      const t = list.find(x => String(x.id) === b.dataset.id); if (t) openTaskModal(t);
    };
  });

  A.route('/history', 'Work History', async () => {
    const list = await api('/api/employee/history');
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Completed work history</h2></div>
      ${list.length ? table(taskRows(list, false), ['Task No.', 'Task & Project', 'Priority', 'Status', 'Due Date', 'Completed']) : empty('bi-clock-history', 'Completed tasks will appear in your work history here.')}</div>`;
  });

  A.route('/team', 'Team Directory', async () => {
    const list = await api('/api/employee/colleagues');
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>Chitrangan Enterprises Team</h2><span class="text-grey small ms-auto">${list.length} team member${list.length === 1 ? '' : 's'}</span></div>
      <div class="panel-b">${list.length ? `<div class="row g-3">${list.map(u => `<div class="col-md-6 col-xl-4"><div class="d-flex align-items-center gap-3 p-3 rounded-3 border" style="background:var(--ivory)">
        ${avatar(u.profilePhotoUrl, u.fullName, 'avatar-md')}
        <div class="min-w-0">
          <b class="d-block text-truncate" style="color:var(--navy)">${esc(u.fullName)}</b>
          <div class="small text-bronze fw-semibold">${esc(u.designation || 'Engineering Staff')}</div>
          <div class="small text-grey text-truncate">${esc(u.department || 'Fabrication & Production')}${u.specialization ? ' &middot; ' + esc(u.specialization) : ''}</div>
        </div>
      </div></div>`).join('')}</div>` : empty('bi-people', 'No colleagues listed yet.')}</div></div>`;
  });

  A.route('/notifications', 'Notifications', () => A.renderNotifications(view()));

  A.route('/profile', 'Profile & Photo', async () => {
    const u = await api('/api/account/profile');
    await A.renderProfilePage(view(), [
      ['Department', u.department],
      ['Designation', u.designation],
      ['Specialization', u.specialization]
    ]);
  });

  A.start('Employee portal');
})();
