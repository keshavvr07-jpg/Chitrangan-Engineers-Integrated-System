/* Supplier portal: purchase orders, order details, notifications, and account settings. */
(() => {
  const { $, esc, money, fdate, pill, empty, avatar, api } = U;
  const view = () => $('#view');
  const table = (rows, head) => `<div class="tbl-wrap"><table class="tbl"><thead><tr>${head.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows}</tbody></table></div>`;

  function showPoModal(po) {
    const items = po.items.map(i => `<tr><td>${esc(i.materialSku || '—')}</td><td>${esc(i.description)}</td><td class="text-end">${Number(i.quantity)} ${esc(i.unit || '')}</td><td class="text-end">${money(i.unitPrice)}</td><td class="text-end">${money(i.amount)}</td></tr>`).join('');
    A.modal.show(`Purchase Order ${po.poNo}`, `
      <div class="d-flex flex-wrap gap-2 align-items-center mb-3">${pill(po.status)} <span class="text-grey small">Ordered ${fdate(po.orderDate)} &middot; Expected ${fdate(po.expectedDate)}</span></div>
      ${po.receivedDate ? `<div class="alert-lite mb-3">Received at Chitrangan Enterprises workshop on <b>${fdate(po.receivedDate)}</b>.</div>` : ''}
      ${table(items, ['SKU', 'Item', 'Qty', 'Unit Price', 'Amount'])}
      <div class="sum mt-3"><div class="total"><span>Order Total</span><span>${money(po.totalAmount)}</span></div></div>
      ${po.notes ? `<div class="note mt-3"><b>Notes:</b> ${esc(po.notes)}</div>` : ''}`, '', 'modal-lg');
  }

  const poRows = list => list.map(po => `<tr>
    <td><b>${esc(po.poNo)}</b></td>
    <td>${fdate(po.orderDate)}</td>
    <td>${fdate(po.expectedDate)}</td>
    <td>${pill(po.status)}</td>
    <td class="text-end fw-semibold">${money(po.totalAmount)}</td>
    <td class="text-end"><button class="btn btn-soft btn-sm js-po" data-id="${po.id}">View items</button></td>
  </tr>`).join('');

  A.route('/', 'Overview', async () => {
    const d = await api('/api/supplier/dashboard');
    const welcome = `<div class="welcome-banner">
      ${avatar(A.me.profilePhotoUrl, A.me.name, 'avatar-lg js-my-avatar')}
      <div>
        <h2>Welcome, ${esc(A.me.name)}</h2>
        <p>View purchase orders from Chitrangan Enterprises, check delivery schedules, and manage your supplier account.</p>
      </div>
      <div class="ms-auto d-flex flex-wrap gap-2">
        <a class="btn btn-bronze btn-sm" href="#/orders"><i class="bi bi-cart-check"></i> Purchase Orders</a>
        <a class="btn btn-soft btn-sm" href="#/profile"><i class="bi bi-person"></i> Profile</a>
      </div>
    </div>`;
    view().innerHTML = `${welcome}
      <div class="stat-grid">
        ${A.stat(d.totalPurchaseOrders, 'Total purchase orders', '#/orders')}
        ${A.stat(d.pendingOrders, 'Pending delivery', '#/orders', d.pendingOrders ? 'accent-amber' : '')}
        ${A.stat(d.receivedOrders, 'Completed / Received', '#/orders', 'accent-sage')}
        ${A.stat(money(d.totalOrderValue), 'Total order value', '#/orders', 'accent-copper')}
      </div>
      <div class="panel"><div class="panel-h"><h2>Recent purchase orders</h2><a class="btn btn-soft btn-sm ms-auto" href="#/orders">View all</a></div>
        ${d.recentOrders.length ? table(poRows(d.recentOrders), ['PO No.', 'Order Date', 'Expected Delivery', 'Status', 'Total', '']) : empty('bi-cart-check', 'No purchase orders have been issued yet.')}
      </div>`;
    view().onclick = ev => {
      const b = ev.target.closest('.js-po'); if (!b) return;
      const po = d.recentOrders.find(x => String(x.id) === b.dataset.id); if (po) showPoModal(po);
    };
  });

  A.route('/orders', 'Purchase Orders', async () => {
    const list = await api('/api/supplier/purchase-orders');
    view().innerHTML = `<div class="panel"><div class="panel-h"><h2>All purchase orders</h2><input class="form-control form-control-sm search ms-auto" id="pq" type="search" placeholder="Search PO number..."></div>
      ${list.length ? table(poRows(list), ['PO No.', 'Order Date', 'Expected Delivery', 'Status', 'Total', '']) : empty('bi-cart-check', 'No purchase orders found.')}</div>`;
    if (list.length) A.filterTable($('#pq'), $('table', view()));
    view().onclick = ev => {
      const b = ev.target.closest('.js-po'); if (!b) return;
      const po = list.find(x => String(x.id) === b.dataset.id); if (po) showPoModal(po);
    };
  });

  A.route('/notifications', 'Notifications', () => A.renderNotifications(view()));

  A.route('/profile', 'Supplier Profile', async () => {
    const u = await api('/api/account/profile');
    await A.renderProfilePage(view(), [
      ['Contact Person', u.contactPerson],
      ['GST Number', u.gstNumber],
      ['Supply Category / Specialization', u.specialization]
    ]);
  });

  A.start('Supplier portal');
})();
