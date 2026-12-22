/* Advanced Admin Analytics Dashboard (Section 11): real MySQL-driven KPIs, previous-period deltas, 7 interactive Chart.js charts, filters, auto-refresh, PDF & CSV exports. */
(() => {
  const { $, $$, esc, money, fdate, empty, spinner, avatar, api, toast } = U;
  const view = () => $('#view');
  let charts = [];
  let refreshTimer = null;

  const clearCharts = () => { charts.forEach(c => { try { c.destroy(); } catch {} }); charts = []; };
  const stopAutoRefresh = () => { if (refreshTimer) { clearInterval(refreshTimer); refreshTimer = null; } };
  window.addEventListener('hashchange', () => { if (!location.hash.startsWith('#/analytics')) { stopAutoRefresh(); clearCharts(); } });

  function deltaBadge(d) {
    if (!d || d.changePercent === null || d.changePercent === undefined) return '<span class="delta-pill flat">No prior period</span>';
    const v = Number(d.changePercent);
    if (v > 0) return `<span class="delta-pill up"><i class="bi bi-arrow-up-right"></i> +${v.toFixed(1)}% vs prev</span>`;
    if (v < 0) return `<span class="delta-pill down"><i class="bi bi-arrow-down-right"></i> ${v.toFixed(1)}% vs prev</span>`;
    return '<span class="delta-pill flat">0.0% vs prev</span>';
  }

  function kpi(val, label, sub, deltaHtml, href, accent = '') {
    const tag = href ? `a href="${href}"` : 'div';
    const end = href ? '</a>' : '</div>';
    return `<${tag} class="stat ${accent}"><b>${val}</b><span>${label}</span>${sub ? `<div class="text-grey small mt-1">${sub}</div>` : ''}${deltaHtml ? `<div>${deltaHtml}</div>` : ''}${end}`;
  }

  A.route('/analytics', 'Analytics & Reports', async () => {
    stopAutoRefresh();
    const st = { range: 'MONTH', from: '', to: '', autoRefresh: false };

    view().innerHTML = `
      <div class="panel">
        <div class="panel-b py-3">
          <div class="d-flex flex-wrap align-items-center gap-2">
            <div class="btn-group" role="group" id="rangeGroup">
              <button type="button" class="btn btn-sm btn-soft" data-range="TODAY">Today</button>
              <button type="button" class="btn btn-sm btn-soft" data-range="WEEK">Weekly</button>
              <button type="button" class="btn btn-sm btn-bronze" data-range="MONTH">Monthly</button>
              <button type="button" class="btn btn-sm btn-soft" data-range="YEAR">Yearly</button>
              <button type="button" class="btn btn-sm btn-soft" data-range="ALL">All Time</button>
              <button type="button" class="btn btn-sm btn-soft" data-range="CUSTOM">Custom</button>
            </div>
            <div class="d-flex align-items-center gap-2" id="customDates" hidden>
              <input type="date" id="anFrom" class="form-control form-control-sm" style="width:auto">
              <span class="text-grey small">to</span>
              <input type="date" id="anTo" class="form-control form-control-sm" style="width:auto">
              <button type="button" id="applyCustom" class="btn btn-bronze btn-sm">Apply</button>
            </div>
            <div class="ms-auto d-flex flex-wrap align-items-center gap-2">
              <div class="form-check form-switch mb-0 me-2">
                <input class="form-check-input" type="checkbox" id="autoRefreshChk">
                <label class="form-check-label small text-grey" for="autoRefreshChk">Auto-refresh (60s)</label>
              </div>
              <button type="button" class="btn btn-soft btn-sm" id="refreshBtn" title="Refresh now"><i class="bi bi-arrow-clockwise"></i> Refresh</button>
              <a class="btn btn-soft btn-sm" id="exportCsvBtn" href="#"><i class="bi bi-file-earmark-spreadsheet"></i> Export Excel/CSV</a>
              <a class="btn btn-bronze btn-sm" id="exportPdfBtn" href="#" target="_blank"><i class="bi bi-file-earmark-pdf"></i> Download PDF</a>
            </div>
          </div>
          <div class="small text-grey mt-2" id="periodBanner">Loading live database metrics...</div>
        </div>
      </div>
      <div id="analyticsBody">${spinner()}</div>`;

    const queryStr = () => {
      const p = new URLSearchParams({ range: st.range });
      if (st.range === 'CUSTOM' && st.from && st.to) { p.set('from', st.from); p.set('to', st.to); }
      return p.toString();
    };

    const load = async () => {
      const qs = queryStr();
      $('#exportCsvBtn').href = '/api/admin/analytics/export/csv?' + qs;
      $('#exportPdfBtn').href = '/api/admin/analytics/export/pdf?' + qs;
      try {
        const d = await api('/api/admin/analytics/detailed?' + qs);
        render(d);
      } catch (err) {
        $('#analyticsBody').innerHTML = empty('bi-exclamation-triangle', err.message || 'Could not load analytics.');
      }
    };

    const render = d => {
      clearCharts();
      $('#periodBanner').innerHTML = `<i class="bi bi-calendar3 text-bronze me-1"></i> Showing live database records from <b>${esc(d.fromDate)}</b> to <b>${esc(d.toDate)}</b> &middot; Compared against <b>${esc(d.prevFromDate)}</b> to <b>${esc(d.prevToDate)}</b>`;

      const taskPct = d.totalTasks > 0 ? Math.round((d.completedTasks * 100) / d.totalTasks) : 0;

      $('#analyticsBody').innerHTML = `
        <div class="stat-grid">
          ${kpi(money(d.revenueBilled.current), 'Revenue Billed (Period)', `Collected: ${money(d.revenueCollected.current)}`, deltaBadge(d.revenueBilled), '#/finance', 'accent-sage')}
          ${kpi(money(d.revenueCollected.current), 'Payments Collected', `Paid: ${d.paidInvoices} &middot; Unpaid: ${d.unpaidInvoices}`, deltaBadge(d.revenueCollected), '#/finance', 'accent-sage')}
          ${kpi(money(d.outstandingPayments), 'Outstanding Payments', `${d.unpaidInvoices} unpaid / partial invoices`, '', '#/finance', Number(d.outstandingPayments) > 0 ? 'accent-amber' : '')}
          ${kpi(d.totalCustomers, 'Total Customers', `New in period: ${d.newCustomers.current}`, deltaBadge(d.newCustomers), '#/customers')}
          ${kpi(d.enquiries.current, 'Enquiries (Period)', `Quotations: ${d.quotations.current}`, deltaBadge(d.enquiries), '#/enquiries', 'accent-copper')}
          ${kpi(d.quotations.current, 'Quotations (Period)', `Acc: ${d.acceptedQuotations} &middot; Pend: ${d.pendingQuotations} &middot; Rej: ${d.rejectedQuotations}`, deltaBadge(d.quotations), '#/enquiries')}
          ${kpi(d.activeProjects, 'Active Projects', `Completed: ${d.completedProjects}`, '', '#/projects', 'accent-sage')}
          ${kpi(`${taskPct}%`, 'Task Completion', `${d.completedTasks} of ${d.totalTasks} tasks done`, '', '#/tasks')}
          ${kpi(d.totalEmployees, 'Total Employees', `Suppliers: ${d.totalSuppliers}`, '', '#/employees')}
          ${kpi(d.totalMaterials, 'Inventory Items', `Low stock: ${d.lowStockMaterials}`, '', '#/inventory', d.lowStockMaterials > 0 ? 'accent-red' : '')}
          ${kpi(d.totalPurchaseOrders, 'Purchase Orders', `Open POs: ${d.openPurchaseOrders}`, '', '#/purchase-orders')}
          ${kpi(d.websiteVisits.current, 'Website Visits (Period)', 'Tracked public page views', deltaBadge(d.websiteVisits), '', 'accent-copper')}
        </div>

        <div class="row g-3 mb-3">
          <div class="col-lg-8">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-graph-up text-bronze me-1"></i> Monthly Revenue &amp; Growth (Line)</h2><span class="ms-auto small text-grey">Billed vs Collected (₹)</span></div>
              <div class="panel-b" id="revLineWrap"><div class="chart-wrap"><canvas id="revLineChart"></canvas></div></div>
            </div>
          </div>
          <div class="col-lg-4">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-pie-chart text-bronze me-1"></i> Quotation Status (Donut)</h2></div>
              <div class="panel-b" id="quoteDonutWrap"><div class="chart-wrap"><canvas id="quoteDonutChart"></canvas></div></div>
            </div>
          </div>
        </div>

        <div class="row g-3 mb-3">
          <div class="col-lg-7">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-bar-chart text-bronze me-1"></i> Monthly Quotations &amp; Enquiries (Bar)</h2></div>
              <div class="panel-b" id="qeBarWrap"><div class="chart-wrap"><canvas id="qeBarChart"></canvas></div></div>
            </div>
          </div>
          <div class="col-lg-5">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-diagram-3 text-bronze me-1"></i> Project Categories (Pie)</h2></div>
              <div class="panel-b" id="projPieWrap"><div class="chart-wrap"><canvas id="projPieChart"></canvas></div></div>
            </div>
          </div>
        </div>

        <div class="row g-3 mb-3">
          <div class="col-lg-6">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-activity text-bronze me-1"></i> Sales &amp; Collection Trends (Area)</h2></div>
              <div class="panel-b" id="salesAreaWrap"><div class="chart-wrap-sm"><canvas id="salesAreaChart"></canvas></div></div>
            </div>
          </div>
          <div class="col-lg-6">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-box-seam text-bronze me-1"></i> Inventory Stock Levels</h2><a class="ms-auto small" href="#/inventory">Manage stock</a></div>
              <div class="panel-b" id="invBarWrap"><div class="chart-wrap-sm"><canvas id="invBarChart"></canvas></div></div>
            </div>
          </div>
        </div>

        <div class="row g-3">
          <div class="col-lg-6">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-person-check text-bronze me-1"></i> Employee Task Completion (Progress)</h2><a class="ms-auto small" href="#/tasks">All tasks</a></div>
              <div class="panel-b" id="empProgWrap"></div>
            </div>
          </div>
          <div class="col-lg-6">
            <div class="panel mb-0 h-100">
              <div class="panel-h"><h2><i class="bi bi-eye text-bronze me-1"></i> Website Visitor &amp; Registration Trend</h2></div>
              <div class="panel-b" id="visitWrap"><div class="chart-wrap-sm"><canvas id="visitChart"></canvas></div></div>
            </div>
          </div>
        </div>`;

      if (!window.Chart) return;
      const ms = d.monthlySeries || [];
      const labels = ms.map(p => p.label);

      // 1. Line Chart: Monthly Revenue & Growth
      const hasRev = ms.some(p => Number(p.revenue) > 0 || Number(p.collected) > 0);
      if (hasRev) {
        charts.push(new Chart($('#revLineChart'), {
          type: 'line',
          data: {
            labels,
            datasets: [
              { label: 'Billed Revenue (₹)', data: ms.map(p => Number(p.revenue || 0)), borderColor: '#1E3243', backgroundColor: 'rgba(30,50,67,.08)', tension: 0.32, borderWidth: 2.5, pointRadius: 4 },
              { label: 'Collected Payments (₹)', data: ms.map(p => Number(p.collected || 0)), borderColor: '#2E6A4E', backgroundColor: 'rgba(46,106,78,.08)', tension: 0.32, borderWidth: 2.5, pointRadius: 4 }
            ]
          },
          options: { responsive: true, maintainAspectRatio: false, interaction: { mode: 'index', intersect: false }, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } }
        }));
      } else {
        $('#revLineWrap').innerHTML = empty('bi-graph-up', 'No revenue or invoice records in this period yet.');
      }

      // 2. Donut Chart: Quotation Status
      const qEntries = Object.entries(d.quotationStatusCounts || {});
      const qTotal = qEntries.reduce((a, [, v]) => a + Number(v || 0), 0);
      if (qTotal > 0) {
        charts.push(new Chart($('#quoteDonutChart'), {
          type: 'doughnut',
          data: {
            labels: qEntries.map(([k]) => k),
            datasets: [{ data: qEntries.map(([, v]) => v), backgroundColor: ['#2E6A4E', '#B56F3C', '#B43A3A'], borderWidth: 0 }]
          },
          options: { responsive: true, maintainAspectRatio: false, cutout: '64%', plugins: { legend: { position: 'bottom' } } }
        }));
      } else {
        $('#quoteDonutWrap').innerHTML = empty('bi-pie-chart', 'No quotations recorded in this period.');
      }

      // 3. Bar Chart: Monthly Quotations & Enquiries
      const hasQE = ms.some(p => p.quotations > 0 || p.enquiries > 0);
      if (hasQE) {
        charts.push(new Chart($('#qeBarChart'), {
          type: 'bar',
          data: {
            labels,
            datasets: [
              { label: 'Enquiries', data: ms.map(p => p.enquiries), backgroundColor: '#1E3243', borderRadius: 6 },
              { label: 'Quotations', data: ms.map(p => p.quotations), backgroundColor: '#B56F3C', borderRadius: 6 }
            ]
          },
          options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } }
        }));
      } else {
        $('#qeBarWrap').innerHTML = empty('bi-bar-chart', 'No enquiries or quotations in the last 6 months.');
      }

      // 4. Pie Chart: Project Categories
      const pEntries = Object.entries(d.projectCategoryCounts || {});
      if (pEntries.length > 0) {
        charts.push(new Chart($('#projPieChart'), {
          type: 'pie',
          data: {
            labels: pEntries.map(([k]) => k),
            datasets: [{ data: pEntries.map(([, v]) => v), backgroundColor: ['#1E3243', '#B56F3C', '#2E6A4E', '#4A6275', '#C88450', '#6E4A2E', '#7A8C99'], borderWidth: 1, borderColor: '#fff' }]
          },
          options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
        }));
      } else {
        $('#projPieWrap').innerHTML = empty('bi-diagram-3', 'No projects created yet.');
      }

      // 5. Area Chart: Sales Trends
      if (hasRev) {
        charts.push(new Chart($('#salesAreaChart'), {
          type: 'line',
          data: {
            labels,
            datasets: [
              { label: 'Sales Trend (₹)', data: ms.map(p => Number(p.revenue || 0)), borderColor: '#B56F3C', backgroundColor: 'rgba(181,111,60,.22)', fill: true, tension: 0.35, borderWidth: 2 }
            ]
          },
          options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } }
        }));
      } else {
        $('#salesAreaWrap').innerHTML = empty('bi-activity', 'No sales trend data yet.');
      }

      // 6. Inventory Stock-Level Chart
      const inv = d.inventoryLevels || [];
      if (inv.length > 0) {
        charts.push(new Chart($('#invBarChart'), {
          type: 'bar',
          data: {
            labels: inv.map(m => m.name.length > 16 ? m.name.slice(0, 15) + '…' : m.name),
            datasets: [
              { label: 'Current Stock', data: inv.map(m => Number(m.currentStock || 0)), backgroundColor: inv.map(m => m.lowStock ? '#B43A3A' : '#2E6A4E'), borderRadius: 5 },
              { label: 'Reorder Level', data: inv.map(m => Number(m.reorderLevel || 0)), backgroundColor: '#D6CFC2', borderRadius: 5 }
            ]
          },
          options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } }
        }));
      } else {
        $('#invBarWrap').innerHTML = empty('bi-box-seam', 'No active inventory materials.');
      }

      // 7. Employee Task Completion Progress
      const emp = d.employeeProgress || [];
      if (emp.length > 0) {
        $('#empProgWrap').innerHTML = emp.map(e => `
          <div class="d-flex align-items-center gap-3 mb-3">
            ${avatar(e.profilePhotoUrl, e.name, 'avatar-sm')}
            <div class="flex-grow-1 min-w-0">
              <div class="d-flex justify-content-between small mb-1">
                <b class="text-truncate">${esc(e.name)}</b>
                <span class="text-grey">${e.completedTasks}/${e.totalTasks} tasks (${e.completionPercent}%)</span>
              </div>
              <div class="bar"><i style="width:${e.completionPercent}%"></i></div>
            </div>
          </div>`).join('');
      } else {
        $('#empProgWrap').innerHTML = empty('bi-person-check', 'No employee tasks assigned yet.');
      }

      // 8. Website Visits & New Customers Trend
      const hasVis = ms.some(p => p.visits > 0 || p.newCustomers > 0);
      if (hasVis) {
        charts.push(new Chart($('#visitChart'), {
          type: 'line',
          data: {
            labels,
            datasets: [
              { label: 'Website Visits', data: ms.map(p => p.visits), borderColor: '#1E3243', backgroundColor: 'rgba(30,50,67,.12)', fill: true, tension: 0.3 },
              { label: 'New Customers', data: ms.map(p => p.newCustomers), borderColor: '#B56F3C', tension: 0.3, borderDash: [4, 4] }
            ]
          },
          options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } }
        }));
      } else {
        $('#visitWrap').innerHTML = empty('bi-eye', 'Website visits will appear here as visitors browse public pages.');
      }
    };

    $('#rangeGroup').onclick = e => {
      const b = e.target.closest('button[data-range]'); if (!b) return;
      st.range = b.dataset.range;
      $$('#rangeGroup button').forEach(x => { x.classList.remove('btn-bronze'); x.classList.add('btn-soft'); });
      b.classList.remove('btn-soft'); b.classList.add('btn-bronze');
      $('#customDates').hidden = st.range !== 'CUSTOM';
      if (st.range !== 'CUSTOM') load();
    };
    $('#applyCustom').onclick = () => {
      st.from = $('#anFrom').value; st.to = $('#anTo').value;
      if (!st.from || !st.to) return toast('Select both start and end dates.', 'error');
      load();
    };
    $('#refreshBtn').onclick = () => load();
    $('#autoRefreshChk').onchange = e => {
      stopAutoRefresh();
      st.autoRefresh = e.target.checked;
      if (st.autoRefresh) refreshTimer = setInterval(load, 60000);
    };

    await load();
  });
})();
