/* Admin AI Chatbot Management Console (#/ai-chatbot):
   Analytics, Conversation History & Search, Collected Enquiries, Human Support Requests, RAG Knowledge Sources, AI Configuration. */
(() => {
  const { $, $$, esc, fdt, pill, empty, spinner, api, toast, busy, showErrors } = U;
  const view = () => $('#view');

  A.route('/ai-chatbot', 'AI Chatbot Management', async () => {
    let tab = 'analytics';

    view().innerHTML = `
      <ul class="nav nav-pills flex-wrap gap-2 mb-3" id="aiTabs">
        <li class="nav-item"><button class="nav-link active" data-tab="analytics"><i class="bi bi-graph-up me-1"></i>Analytics</button></li>
        <li class="nav-item"><button class="nav-link" data-tab="conversations"><i class="bi bi-chat-left-dots me-1"></i>Conversations</button></li>
        <li class="nav-item"><button class="nav-link" data-tab="enquiries"><i class="bi bi-file-earmark-text me-1"></i>AI Enquiries</button></li>
        <li class="nav-item"><button class="nav-link" data-tab="support"><i class="bi bi-headset me-1"></i>Human Support</button></li>
        <li class="nav-item"><button class="nav-link" data-tab="knowledge"><i class="bi bi-book me-1"></i>Knowledge Base (RAG)</button></li>
        <li class="nav-item"><button class="nav-link" data-tab="config"><i class="bi bi-sliders me-1"></i>AI Settings</button></li>
      </ul>
      <div id="aiTabBody">${spinner()}</div>`;

    const body = () => $('#aiTabBody');

    const loadTab = async t => {
      tab = t;
      $$('#aiTabs .nav-link').forEach(b => b.classList.toggle('active', b.dataset.tab === t));
      body().innerHTML = spinner();
      try {
        if (t === 'analytics') await renderAnalytics();
        if (t === 'conversations') await renderConversations();
        if (t === 'enquiries') await renderEnquiries();
        if (t === 'support') await renderSupport();
        if (t === 'knowledge') await renderKnowledge();
        if (t === 'config') await renderConfig();
      } catch (err) {
        body().innerHTML = empty('bi-exclamation-triangle', err.message || 'Could not load AI module.');
      }
    };

    async function renderAnalytics() {
      const a = await api('/api/admin/ai/analytics');
      const statusBadge = a.liveAiConfigured
        ? pill('ACCEPTED', `Live AI Connected (${a.activeProvider} / ${a.activeModel})`)
        : pill('IN_REVIEW', 'Fallback Mode (Set AI_API_KEY env var)');
      body().innerHTML = `
        <div class="cms-status-bar">
          <div>${statusBadge}</div>
          <span class="small text-grey ms-auto">Tokens: <b>${a.totalPromptTokens + a.totalCompletionTokens}</b> (${a.totalPromptTokens} in / ${a.totalCompletionTokens} out) &middot; Est. Cost: <b>$${Number(a.estimatedTotalCostUsd || 0).toFixed(4)}</b></span>
        </div>
        <div class="stat-grid">
          ${A.stat(a.totalConversations, 'Total Conversations')}
          ${A.stat(a.dailyConversations, 'Today\'s Conversations', '', 'accent-copper')}
          ${A.stat(a.monthlyConversations, 'This Month', '', 'accent-sage')}
          ${A.stat(a.uniqueUsers, 'Unique Users')}
          ${A.stat(a.avgMessagesPerConversation, 'Avg Messages / Conv')}
          ${A.stat(a.unansweredMessages, 'Unanswered Questions', '', a.unansweredMessages ? 'accent-amber' : '')}
          ${A.stat(a.openSupportRequests, 'Open Support Requests', '', a.openSupportRequests ? 'accent-red' : '')}
          ${A.stat(a.totalEnquiriesCollected, 'AI Enquiries Collected', '', 'accent-sage')}
          ${A.stat(a.satisfactionPercent !== null ? a.satisfactionPercent + '%' : '—', 'Satisfaction Rate', '', 'accent-sage')}
        </div>
        <div class="row g-3">
          <div class="col-lg-6">
            <div class="panel mb-0"><div class="panel-h"><h2>Most Frequently Asked Questions</h2></div>
            <div class="panel-b">${a.topQuestions.length ? `<ul class="list-group list-group-flush">${a.topQuestions.map(q => `<li class="list-group-item d-flex justify-content-between align-items-center px-0"><span>${esc(q.question)}</span><span class="badge bg-light text-dark border">${q.count}</span></li>`).join('')}</ul>` : empty('bi-chat-quote', 'No questions recorded yet.')}</div></div>
          </div>
          <div class="col-lg-6">
            <div class="panel mb-0"><div class="panel-h"><h2>Most Requested Services (AI Enquiries)</h2></div>
            <div class="panel-b">${a.topServices.length ? `<ul class="list-group list-group-flush">${a.topServices.map(s => `<li class="list-group-item d-flex justify-content-between align-items-center px-0"><span>${esc(s.service)}</span><span class="badge bg-light text-dark border">${s.count}</span></li>`).join('')}</ul>` : empty('bi-tools', 'No AI enquiries submitted yet.')}</div></div>
          </div>
        </div>`;
    }

    async function renderConversations() {
      body().innerHTML = `
        <div class="panel"><div class="panel-h">
          <h2>Conversation History</h2>
          <input id="cQ" class="form-control form-control-sm ms-auto" style="max-width:220px" placeholder="Search title or user...">
          <select id="cType" class="form-select form-select-sm" style="width:auto"><option value="">All Users</option><option value="CUSTOMER">Customers</option><option value="GUEST">Guests</option></select>
          <select id="cFlag" class="form-select form-select-sm" style="width:auto"><option value="">All Conversations</option><option value="support">Needs Human Support</option><option value="unanswered">Unanswered</option></select>
        </div><div id="cTable"></div></div>`;
      const loadList = async () => {
        const flag = $('#cFlag').value;
        const p = new URLSearchParams();
        if ($('#cQ').value.trim()) p.set('q', $('#cQ').value.trim());
        if ($('#cType').value) p.set('userType', $('#cType').value);
        if (flag === 'support') p.set('needsSupport', 'true');
        if (flag === 'unanswered') p.set('unanswered', 'true');
        const list = await api('/api/admin/ai/conversations?' + p.toString());
        $('#cTable').innerHTML = list.length ? `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Conversation</th><th>User</th><th>Lang</th><th>Msgs</th><th>Flags</th><th>Last Active</th><th></th></tr></thead><tbody>
          ${list.map(c => `<tr><td><b>${esc(c.title || 'New chat')}</b></td><td>${esc(c.userName || 'Guest')}${c.userEmail ? `<div class="small text-grey">${esc(c.userEmail)}</div>` : ''}</td><td>${esc(c.language.toUpperCase())}</td><td>${c.messageCount}</td><td>${c.needsHumanSupport ? pill('REJECTED', 'Support') : ''} ${c.flaggedUnanswered ? pill('IN_REVIEW', 'Unanswered') : ''}</td><td class="small text-grey">${fdt(c.lastMessageAt)}</td><td><button class="btn btn-soft btn-sm" data-cid="${c.id}">View</button></td></tr>`).join('')}
        </tbody></table></div>` : empty('bi-chat-left-dots', 'No conversations match your filter.');
        $('#cTable').onclick = async e => {
          const b = e.target.closest('button[data-cid]'); if (!b) return;
          const d = await api('/api/admin/ai/conversations/' + b.dataset.cid);
          A.modal.show(`Conversation #${d.summary.id} (${d.summary.userName || 'Guest'})`,
            d.messages.map(m => `<div class="p-2 mb-2 rounded" style="background:${m.sender === 'USER' ? '#F1F5F8' : '#FAF8F3'};border:1px solid #E5DFD3">
              <div class="d-flex justify-content-between small text-grey mb-1"><b>${m.sender}</b><span>${fdt(m.createdAt)} ${m.provider ? '· ' + esc(m.provider) : ''} ${m.feedback ? '· ' + (m.feedback === 'UP' ? '👍' : '👎') : ''}</span></div>
              <div style="white-space:pre-wrap;font-size:.88rem">${esc(m.content)}</div>
            </div>`).join(''),
            '<button class="btn btn-soft" data-bs-dismiss="modal">Close</button>', 'modal-lg');
        };
      };
      $('#cQ').oninput = U.debounce(loadList, 250);
      $('#cType').onchange = loadList;
      $('#cFlag').onchange = loadList;
      await loadList();
    }

    async function renderEnquiries() {
      const list = await api('/api/admin/ai/enquiries');
      body().innerHTML = `<div class="panel"><div class="panel-h"><h2>Confirmed Enquiries Collected via AI</h2></div>
        ${list.length ? `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Customer</th><th>Service</th><th>Description</th><th>Linked #</th><th>Date</th></tr></thead><tbody>
          ${list.map(e => `<tr><td><b>${esc(e.customerName)}</b><div class="small text-grey">${esc(e.email)} · ${esc(e.phone)}</div></td><td>${esc(e.serviceName)}</td><td class="small">${esc(e.description)}</td><td>${e.linkedEnquiryNo ? pill('ACCEPTED', e.linkedEnquiryNo) : pill('IN_REVIEW', e.status)}</td><td class="small text-grey">${fdt(e.createdAt)}</td></tr>`).join('')}
        </tbody></table></div>` : empty('bi-file-earmark-text', 'No enquiries submitted through the AI chatbot yet.')}</div>`;
    }

    async function renderSupport() {
      const list = await api('/api/admin/ai/support');
      body().innerHTML = `<div class="panel"><div class="panel-h"><h2>Human Support &amp; Callback Requests</h2></div>
        ${list.length ? `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Customer</th><th>Request &amp; Context</th><th>Status</th><th>Date</th><th></th></tr></thead><tbody>
          ${list.map(h => `<tr><td><b>${esc(h.customerName)}</b><div class="small text-grey">${esc(h.phone || '')} ${esc(h.email || '')}</div></td><td class="small">${esc(h.message)}${h.contextSummary ? `<details class="mt-1"><summary class="text-bronze">Chat context</summary><pre class="small mb-0 mt-1" style="white-space:pre-wrap">${esc(h.contextSummary)}</pre></details>` : ''}</td><td>${h.status === 'RESOLVED' ? pill('ACCEPTED', 'Resolved') : h.status === 'IN_PROGRESS' ? pill('IN_PROGRESS', 'In Progress') : pill('REJECTED', 'Open')}</td><td class="small text-grey">${fdt(h.createdAt)}</td><td><button class="btn btn-soft btn-sm" data-sid="${h.id}">Manage</button></td></tr>`).join('')}
        </tbody></table></div>` : empty('bi-headset', 'No human support requests yet.')}</div>`;
      body().onclick = e => {
        const b = e.target.closest('button[data-sid]'); if (!b) return;
        const h = list.find(x => String(x.id) === b.dataset.sid);
        A.modal.show('Manage Support Request #' + h.id, `<form id="supF"><div class="mb-3"><label class="form-label">Status</label><select class="form-select" name="status"><option value="OPEN" ${h.status === 'OPEN' ? 'selected' : ''}>Open</option><option value="IN_PROGRESS" ${h.status === 'IN_PROGRESS' ? 'selected' : ''}>In Progress</option><option value="RESOLVED" ${h.status === 'RESOLVED' ? 'selected' : ''}>Resolved</option></select></div><div class="mb-2"><label class="form-label">Admin Notes</label><textarea class="form-control" name="adminNotes" rows="3">${esc(h.adminNotes || '')}</textarea></div></form>`,
          '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="supSave">Update</button>');
        $('#supSave').onclick = async ev => {
          const f = $('#supF');
          await busy(ev.currentTarget, async () => {
            await api('/api/admin/ai/support/' + h.id, { method: 'PUT', body: { status: f.elements.status.value, adminNotes: f.elements.adminNotes.value } });
            A.modal.hide(); toast('Support request updated.'); renderSupport();
          });
        };
      };
    }

    async function renderKnowledge() {
      const list = await api('/api/admin/ai/knowledge');
      body().innerHTML = `<div class="panel"><div class="panel-h"><h2>Custom Knowledge Sources (RAG)</h2><span class="text-grey small">Company Info, Services, Gallery, About Us &amp; FAQs are indexed automatically from MySQL.</span><button class="btn btn-bronze btn-sm ms-auto" id="addKs"><i class="bi bi-plus-lg"></i> Add Source</button></div>
        ${list.length ? `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Title</th><th>Category</th><th>Status</th><th>Updated</th><th></th></tr></thead><tbody>
          ${list.map(k => `<tr><td><b>${esc(k.title)}</b><div class="small text-grey">${esc(k.content.slice(0, 110))}${k.content.length > 110 ? '…' : ''}</div></td><td>${esc(k.category)}</td><td>${k.active ? pill('ACCEPTED', 'Active') : pill('DRAFT', 'Inactive')}</td><td class="small text-grey">${fdt(k.updatedAt)}</td><td class="text-end text-nowrap"><button class="btn btn-soft btn-sm" data-edit="${k.id}">Edit</button> <button class="btn btn-danger-soft btn-sm" data-del="${k.id}">Delete</button></td></tr>`).join('')}
        </tbody></table></div>` : empty('bi-book', 'No custom knowledge sources added yet. Add policies, warranty notes, or facility specs here.')}</div>`;

      const openKs = k => {
        A.modal.show(k ? 'Edit Knowledge Source' : 'Add Knowledge Source', `<form id="ksF"><div class="row g-3">
          <div class="col-md-8"><label class="form-label">Title *</label><input class="form-control" name="title" value="${esc(k ? k.title : '')}" required></div>
          <div class="col-md-4"><label class="form-label">Category *</label><select class="form-select" name="category"><option ${!k || k.category === 'Policy' ? 'selected' : ''}>Policy</option><option ${k && k.category === 'Facility' ? 'selected' : ''}>Facility</option><option ${k && k.category === 'Process' ? 'selected' : ''}>Process</option><option ${k && k.category === 'FAQ' ? 'selected' : ''}>FAQ</option></select></div>
          <div class="col-12"><label class="form-label">Content *</label><textarea class="form-control" name="content" rows="5" required>${esc(k ? k.content : '')}</textarea></div>
          <div class="col-12"><label class="form-label">Reference URL (optional)</label><input class="form-control" name="sourceUrl" value="${esc(k ? k.sourceUrl || '' : '')}" placeholder="/about.html"></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="ksAct" name="active" ${!k || k.active ? 'checked' : ''}><label class="form-check-label" for="ksAct">Active in AI Knowledge Base</label></div></div>
        </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="ksSave">Save</button>', 'modal-lg');
        $('#ksSave').onclick = async ev => {
          const f = $('#ksF');
          await busy(ev.currentTarget, async () => {
            try {
              await api(k ? '/api/admin/ai/knowledge/' + k.id : '/api/admin/ai/knowledge', {
                method: k ? 'PUT' : 'POST',
                body: { title: f.elements.title.value, category: f.elements.category.value, content: f.elements.content.value, sourceUrl: f.elements.sourceUrl.value, active: f.elements.active.checked }
              });
              A.modal.hide(); toast('Knowledge source saved.'); renderKnowledge();
            } catch (err) { showErrors(f, err); }
          });
        };
      };
      $('#addKs').onclick = () => openKs(null);
      body().onclick = async e => {
        const ed = e.target.closest('button[data-edit]'); if (ed) { openKs(list.find(x => String(x.id) === ed.dataset.edit)); return; }
        const dl = e.target.closest('button[data-del]'); if (dl && await A.confirm('Delete knowledge source?', 'Remove this source from AI retrieval?', 'Delete', true)) {
          await api('/api/admin/ai/knowledge/' + dl.dataset.del, { method: 'DELETE' });
          toast('Deleted.'); renderKnowledge();
        }
      };
    }

    async function renderConfig() {
      const c = await api('/api/admin/ai/config');
      body().innerHTML = `
        <div class="cms-status-bar">
          <div><b>Environment Provider:</b> ${esc(c.envProvider)} &middot; <b>Default Model:</b> ${esc(c.envModel)}</div>
          <div class="ms-auto">${c.apiKeyConfigured ? pill('ACCEPTED', 'API Key Configured (Hidden)') : pill('IN_REVIEW', 'API Key Not Set')}</div>
        </div>
        <div class="alert-lite mb-3 small">For security, secret API keys (<code>AI_API_KEY</code>) are read only from server environment variables or <code>config/local.env</code> and are never displayed here.</div>
        <form id="aiCfgF"><div class="panel"><div class="panel-h"><h2>Chatbot Behaviour &amp; Safety Settings</h2></div><div class="panel-b"><div class="row g-3">
          <div class="col-md-6"><div class="form-check form-switch"><input class="form-check-input" type="checkbox" id="aiEn" name="enabled" ${c.enabled ? 'checked' : ''}><label class="form-check-label" for="aiEn">Enable AI Chatbot on website</label></div></div>
          <div class="col-md-6"><div class="form-check form-switch"><input class="form-check-input" type="checkbox" id="aiHum" name="humanSupportAvailable" ${c.humanSupportAvailable ? 'checked' : ''}><label class="form-check-label" for="aiHum">Human Support Agents Currently Available</label></div></div>
          <div class="col-12"><label class="form-label">Welcome Message</label><textarea class="form-control" name="welcomeMessage" rows="2" required>${esc(c.welcomeMessage)}</textarea></div>
          <div class="col-md-4"><label class="form-label">Supported Languages (CSV)</label><input class="form-control" name="supportedLanguages" value="${esc(c.supportedLanguages)}"></div>
          <div class="col-md-4"><label class="form-label">Model Override (optional)</label><input class="form-control" name="modelOverride" value="${esc(c.modelOverride)}" placeholder="${esc(c.envModel)}"></div>
          <div class="col-md-4"><label class="form-label">Human Support Hours</label><input class="form-control" name="humanSupportHours" value="${esc(c.humanSupportHours)}"></div>
          <div class="col-12"><label class="form-label">Response Behaviour Instructions</label><textarea class="form-control" name="behaviorInstructions" rows="3">${esc(c.behaviorInstructions)}</textarea></div>
          <div class="col-md-6"><label class="form-label">Rate Limit (messages / min / user)</label><input class="form-control" type="number" min="3" max="120" name="rateLimitPerMinute" value="${c.rateLimitPerMinute}"></div>
          <div class="col-md-6"><label class="form-label">Conversation Retention (days)</label><input class="form-control" type="number" min="7" max="365" name="retentionDays" value="${c.retentionDays}"></div>
        </div></div></div>
        <button type="submit" class="btn btn-bronze"><i class="bi bi-check2-circle"></i> Save AI Settings</button></form>`;
      $('#aiCfgF').onsubmit = async ev => {
        ev.preventDefault();
        const f = ev.target;
        await busy($('button[type=submit]', f), async () => {
          try {
            await api('/api/admin/ai/config', {
              method: 'PUT',
              body: {
                enabled: f.elements.enabled.checked,
                humanSupportAvailable: f.elements.humanSupportAvailable.checked,
                welcomeMessage: f.elements.welcomeMessage.value,
                supportedLanguages: f.elements.supportedLanguages.value,
                modelOverride: f.elements.modelOverride.value,
                humanSupportHours: f.elements.humanSupportHours.value,
                behaviorInstructions: f.elements.behaviorInstructions.value,
                rateLimitPerMinute: Number(f.elements.rateLimitPerMinute.value) || 20,
                retentionDays: Number(f.elements.retentionDays.value) || 90
              }
            });
            toast('AI chatbot settings saved.');
          } catch (err) { toast(err.message, 'error'); }
        });
      };
    }

    $('#aiTabs').onclick = e => {
      const b = e.target.closest('button[data-tab]'); if (!b) return;
      loadTab(b.dataset.tab);
    };
    await loadTab('analytics');
  });
})();
