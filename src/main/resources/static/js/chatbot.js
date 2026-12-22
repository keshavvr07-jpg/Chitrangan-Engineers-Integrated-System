/* Chitrangan Enterprises - Floating AI Assistant Widget (Multilingual EN/HI/MR, RAG sources, Confirmed Enquiry, Human Handover) */
(() => {
  if (document.body && document.body.dataset.noChatbot === '1') return;
  if (location.pathname.startsWith('/admin')) return;
  const TOKEN_KEY = 'ce_ai_session_token';
  const LANG_KEY = 'ce_ai_lang';

  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const fmtText = s => esc(s).replace(/\*\*(.+?)\*\*/g, '<b>$1</b>');

  function getCsrf() {
    const m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return m ? decodeURIComponent(m[1]) : '';
  }

  async function req(url, opts = {}) {
    const headers = { ...(opts.headers || {}) };
    if (opts.body !== undefined) headers['Content-Type'] = 'application/json';
    if (opts.method && opts.method !== 'GET') {
      let tok = getCsrf();
      if (!tok) { try { await fetch('/api/csrf', { credentials: 'same-origin' }); tok = getCsrf(); } catch {} }
      if (tok) headers['X-XSRF-TOKEN'] = tok;
    }
    const res = await fetch(url, {
      method: opts.method || 'GET',
      credentials: 'same-origin',
      headers,
      body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined
    });
    if (res.status === 204) return null;
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.message || 'Request failed');
    return data;
  }

  let cfg = null;
  let sessionToken = localStorage.getItem(TOKEN_KEY) || '';
  let language = localStorage.getItem(LANG_KEY) || 'auto';
  let isOpen = false;
  let sending = false;

  async function init() {
    try {
      cfg = await req('/api/public/ai/config');
      if (!cfg || !cfg.enabled) return;
    } catch { return; }

    const root = document.createElement('div');
    root.id = 'ceAiWidget';
    root.innerHTML = `
      <button type="button" class="ce-chat-fab" id="ceChatFab" aria-label="Open AI Assistant" title="Ask ${esc(cfg.companyName)} AI Assistant">
        <i class="bi bi-chat-dots-fill"></i><span class="ce-fab-dot"></span>
      </button>
      <section class="ce-chat-panel" id="ceChatPanel" aria-label="AI Assistant Chat">
        <header class="ce-chat-head">
          <div class="ce-chat-avatar"><i class="bi bi-stars"></i></div>
          <div class="ce-chat-title">
            <b>${esc(cfg.companyName)} AI</b>
            <small>${cfg.liveAiConfigured ? 'Live AI Assistant · EN / HI / MR' : 'Smart Company Assistant · EN / HI / MR'}</small>
          </div>
          <button type="button" class="ce-chat-hbtn" id="ceChatNew" title="New conversation"><i class="bi bi-plus-square"></i></button>
          <button type="button" class="ce-chat-hbtn" id="ceChatClear" title="Clear conversation"><i class="bi bi-trash3"></i></button>
          <button type="button" class="ce-chat-hbtn" id="ceChatClose" title="Close"><i class="bi bi-x-lg"></i></button>
        </header>
        <div class="ce-chat-toolbar">
          <select id="ceChatLang" aria-label="Language">
            <option value="auto" ${language === 'auto' ? 'selected' : ''}>Auto Detect</option>
            <option value="en" ${language === 'en' ? 'selected' : ''}>English</option>
            <option value="hi" ${language === 'hi' ? 'selected' : ''}>हिन्दी (Hindi)</option>
            <option value="mr" ${language === 'mr' ? 'selected' : ''}>मराठी (Marathi)</option>
          </select>
          <button type="button" class="ce-chat-tbtn" id="ceBtnEnquiry"><i class="bi bi-file-earmark-text me-1"></i>Submit Enquiry</button>
          <button type="button" class="ce-chat-tbtn" id="ceBtnSupport"><i class="bi bi-headset me-1"></i>Human Support</button>
        </div>
        <div class="ce-chat-body" id="ceChatBody"></div>
        <form class="ce-chat-foot" id="ceChatForm">
          <textarea id="ceChatInput" rows="1" maxlength="2000" placeholder="Ask about services, projects, quotes (EN/HI/MR)..."></textarea>
          <button type="submit" class="ce-send-btn" id="ceChatSend" aria-label="Send"><i class="bi bi-send-fill"></i></button>
        </form>
      </section>`;
    document.body.appendChild(root);

    const fab = document.getElementById('ceChatFab');
    const panel = document.getElementById('ceChatPanel');
    const body = document.getElementById('ceChatBody');
    const input = document.getElementById('ceChatInput');
    const sendBtn = document.getElementById('ceChatSend');

    const scrollBottom = () => { body.scrollTop = body.scrollHeight; };

    function renderWelcome() {
      const chips = (cfg.suggestedQuestions || []).map(q => `<button type="button" class="ce-chip" data-q="${esc(q)}">${esc(q)}</button>`).join('');
      const div = document.createElement('div');
      div.className = 'ce-welcome';
      div.innerHTML = `<p>${esc(cfg.welcomeMessage)}</p><div class="ce-chips">${chips}</div>`;
      body.appendChild(div);
      div.onclick = e => {
        const b = e.target.closest('.ce-chip[data-q]'); if (!b) return;
        send(b.dataset.q);
      };
    }

    function appendMessage(m) {
      const isBot = m.sender !== 'USER';
      const el = document.createElement('div');
      el.className = 'ce-msg ' + (isBot ? 'bot' : 'user');
      const sourcesHtml = isBot && Array.isArray(m.sources) && m.sources.length
        ? `<div class="ce-sources">${m.sources.slice(0, 3).map(s => `<a class="ce-src" href="${esc(s.url || '#')}" target="_self"><i class="bi bi-link-45deg"></i>${esc(s.category)}: ${esc(s.title.length > 26 ? s.title.slice(0, 25) + '…' : s.title)}</a>`).join('')}</div>`
        : '';
      const metaHtml = isBot && m.id
        ? `<div class="ce-msg-meta">
            <button type="button" class="ce-mact" data-copy="1" title="Copy response"><i class="bi bi-clipboard"></i></button>
            <button type="button" class="ce-mact ${m.feedback === 'UP' ? 'on' : ''}" data-fb="UP" data-mid="${m.id}" title="Helpful"><i class="bi bi-hand-thumbs-up"></i></button>
            <button type="button" class="ce-mact ${m.feedback === 'DOWN' ? 'on' : ''}" data-fb="DOWN" data-mid="${m.id}" title="Needs improvement"><i class="bi bi-hand-thumbs-down"></i></button>
           </div>`
        : '';
      el.innerHTML = `<div class="ce-bubble">${fmtText(m.content)}</div>${sourcesHtml}${metaHtml}`;
      el.onclick = async e => {
        const cp = e.target.closest('[data-copy]');
        if (cp) { navigator.clipboard?.writeText(m.content); cp.innerHTML = '<i class="bi bi-check2"></i>'; setTimeout(() => cp.innerHTML = '<i class="bi bi-clipboard"></i>', 1200); return; }
        const fb = e.target.closest('[data-fb]');
        if (fb) {
          try {
            await req(`/api/public/ai/messages/${fb.dataset.mid}/feedback?sessionToken=${encodeURIComponent(sessionToken)}`, { method: 'POST', body: { rating: fb.dataset.fb } });
            el.querySelectorAll('[data-fb]').forEach(x => x.classList.remove('on'));
            fb.classList.add('on');
          } catch {}
        }
      };
      body.appendChild(el);
      scrollBottom();
    }

    function appendQuickActions(list, suggestEnq, suggestSup) {
      if ((!list || !list.length) && !suggestEnq && !suggestSup) return;
      const w = document.createElement('div');
      w.className = 'ce-chips';
      let html = '';
      if (suggestEnq) html += `<button type="button" class="ce-chip" data-act="enquiry" style="border-color:#B56F3C;color:#8D5126"><i class="bi bi-file-earmark-text me-1"></i>Prepare &amp; Submit Enquiry</button>`;
      if (suggestSup) html += `<button type="button" class="ce-chip" data-act="support" style="border-color:#1E3243;color:#1E3243"><i class="bi bi-headset me-1"></i>Request Callback</button>`;
      (list || []).slice(0, 3).forEach(q => { html += `<button type="button" class="ce-chip" data-q="${esc(q)}">${esc(q)}</button>`; });
      w.innerHTML = html;
      w.onclick = e => {
        const b = e.target.closest('button'); if (!b) return;
        if (b.dataset.act === 'enquiry') { openEnquiryCard(); return; }
        if (b.dataset.act === 'support') { openSupportCard(); return; }
        if (b.dataset.q) send(b.dataset.q);
      };
      body.appendChild(w);
      scrollBottom();
    }

    function openEnquiryCard() {
      const card = document.createElement('div');
      card.className = 'ce-inline-card';
      card.innerHTML = `
        <h4><i class="bi bi-file-earmark-text me-1" style="color:#B56F3C"></i>Project Enquiry Form</h4>
        <div id="ceEnqStep1">
          <input class="form-control" name="customerName" placeholder="Your Full Name *" required>
          <input class="form-control" name="companyName" placeholder="Company Name (optional)">
          <input class="form-control" name="email" type="email" placeholder="Email Address *" required>
          <input class="form-control" name="phone" placeholder="Phone Number *" required>
          <input class="form-control" name="serviceName" placeholder="Required Service (e.g. Structural Steel) *" required>
          <textarea class="form-control" name="description" rows="2" placeholder="Project Description *" required></textarea>
          <textarea class="form-control" name="additionalRequirements" rows="2" placeholder="Additional Requirements (optional)"></textarea>
          <div class="d-flex gap-2 mt-2">
            <button type="button" class="btn btn-bronze btn-sm flex-grow-1" id="ceEnqReview">Review Summary</button>
            <button type="button" class="btn btn-soft btn-sm" id="ceEnqCancel">Cancel</button>
          </div>
        </div>
        <div id="ceEnqStep2" hidden></div>`;
      body.appendChild(card); scrollBottom();
      const val = n => card.querySelector(`[name="${n}"]`).value.trim();
      card.querySelector('#ceEnqCancel').onclick = () => card.remove();
      card.querySelector('#ceEnqReview').onclick = () => {
        const data = {
          customerName: val('customerName'), companyName: val('companyName'), email: val('email'),
          phone: val('phone'), serviceName: val('serviceName'), description: val('description'),
          additionalRequirements: val('additionalRequirements')
        };
        if (!data.customerName || !data.email || !data.phone || !data.serviceName || !data.description) {
          alert('Please fill in all required fields marked with *.'); return;
        }
        const s2 = card.querySelector('#ceEnqStep2');
        card.querySelector('#ceEnqStep1').hidden = true;
        s2.hidden = false;
        s2.innerHTML = `
          <div class="p-2 rounded mb-2" style="background:#F8F6F1;border:1px solid #E5DFD3">
            <div><b>Name:</b> ${esc(data.customerName)}</div>
            ${data.companyName ? `<div><b>Company:</b> ${esc(data.companyName)}</div>` : ''}
            <div><b>Email:</b> ${esc(data.email)}</div>
            <div><b>Phone:</b> ${esc(data.phone)}</div>
            <div><b>Service:</b> ${esc(data.serviceName)}</div>
            <div><b>Project:</b> ${esc(data.description)}</div>
            ${data.additionalRequirements ? `<div><b>Notes:</b> ${esc(data.additionalRequirements)}</div>` : ''}
          </div>
          <p class="small text-muted mb-2">Please confirm to submit this enquiry to ${esc(cfg.companyName)}. Quotation pricing is provided only after team review.</p>
          <div class="d-flex gap-2">
            <button type="button" class="btn btn-bronze btn-sm flex-grow-1" id="ceEnqConfirm">Confirm &amp; Submit</button>
            <button type="button" class="btn btn-soft btn-sm" id="ceEnqBack">Edit</button>
          </div>`;
        s2.querySelector('#ceEnqBack').onclick = () => { s2.hidden = true; card.querySelector('#ceEnqStep1').hidden = false; };
        s2.querySelector('#ceEnqConfirm').onclick = async e => {
          e.target.disabled = true; e.target.textContent = 'Submitting...';
          try {
            const r = await req('/api/public/ai/enquiries', { method: 'POST', body: { ...data, sessionToken, confirmed: true } });
            card.remove();
            appendMessage({ sender: 'ASSISTANT', content: r.message });
          } catch (err) {
            e.target.disabled = false; e.target.textContent = 'Confirm & Submit';
            alert(err.message || 'Could not submit enquiry.');
          }
        };
      };
    }

    function openSupportCard() {
      const card = document.createElement('div');
      card.className = 'ce-inline-card';
      const hrs = cfg.humanSupportAvailable
        ? `Team available${cfg.humanSupportHours ? ' (' + esc(cfg.humanSupportHours) + ')' : ''}.`
        : 'Leave your details below and our team will get back to you.';
      card.innerHTML = `
        <h4><i class="bi bi-headset me-1" style="color:#1E3243"></i>Human Support / Callback</h4>
        <p class="small text-muted mb-2">${hrs}${cfg.contactPhone ? ' Phone: ' + esc(cfg.contactPhone) : ''}</p>
        <input class="form-control" name="customerName" placeholder="Your Name *" required>
        <input class="form-control" name="phone" placeholder="Phone Number">
        <input class="form-control" name="email" type="email" placeholder="Email Address">
        <textarea class="form-control" name="message" rows="2" placeholder="How can our team help? *" required></textarea>
        <div class="d-flex gap-2 mt-2">
          <button type="button" class="btn btn-bronze btn-sm flex-grow-1" id="ceSupSend">Send Request</button>
          <button type="button" class="btn btn-soft btn-sm" id="ceSupCancel">Cancel</button>
        </div>`;
      body.appendChild(card); scrollBottom();
      card.querySelector('#ceSupCancel').onclick = () => card.remove();
      card.querySelector('#ceSupSend').onclick = async e => {
        const val = n => card.querySelector(`[name="${n}"]`).value.trim();
        if (!val('customerName') || !val('message')) { alert('Please enter your name and message.'); return; }
        e.target.disabled = true;
        try {
          await req('/api/public/ai/support', { method: 'POST', body: { sessionToken, customerName: val('customerName'), phone: val('phone'), email: val('email'), preferredLanguage: language === 'auto' ? 'en' : language, message: val('message') } });
          card.remove();
          appendMessage({ sender: 'ASSISTANT', content: 'Your callback request has been saved and our administrators have been notified. Thank you for reaching out!' });
        } catch (err) { e.target.disabled = false; alert(err.message || 'Could not send request.'); }
      };
    }

    async function loadHistory() {
      body.innerHTML = '';
      if (sessionToken) {
        try {
          const hist = await req('/api/public/ai/history?sessionToken=' + encodeURIComponent(sessionToken));
          if (hist && hist.length) { hist.forEach(appendMessage); return; }
        } catch { sessionToken = ''; localStorage.removeItem(TOKEN_KEY); }
      }
      renderWelcome();
    }

    async function send(text) {
      const msg = (text || '').trim();
      if (!msg || sending) return;
      sending = true; sendBtn.disabled = true;
      input.value = ''; input.style.height = 'auto';
      appendMessage({ sender: 'USER', content: msg });
      const typ = document.createElement('div');
      typ.className = 'ce-typing'; typ.innerHTML = '<i></i><i></i><i></i>';
      body.appendChild(typ); scrollBottom();
      try {
        const res = await req('/api/public/ai/chat', {
          method: 'POST',
          body: { sessionToken: sessionToken || null, message: msg, language }
        });
        typ.remove();
        if (res.sessionToken) { sessionToken = res.sessionToken; localStorage.setItem(TOKEN_KEY, sessionToken); }
        appendMessage(res.assistantMessage);
        appendQuickActions(res.quickActions, res.suggestEnquiry, res.suggestHumanSupport);
      } catch (err) {
        typ.remove();
        appendMessage({ sender: 'ASSISTANT', content: err.message || 'Sorry, I could not process that message right now.' });
      } finally {
        sending = false; sendBtn.disabled = false; input.focus();
      }
    }

    const toggle = async show => {
      isOpen = show !== undefined ? show : !isOpen;
      panel.classList.toggle('open', isOpen);
      if (isOpen && !body.children.length) await loadHistory();
      if (isOpen) setTimeout(() => input.focus(), 180);
    };

    fab.onclick = () => toggle();
    document.getElementById('ceChatClose').onclick = () => toggle(false);
    document.getElementById('ceChatLang').onchange = e => { language = e.target.value; localStorage.setItem(LANG_KEY, language); };
    document.getElementById('ceBtnEnquiry').onclick = openEnquiryCard;
    document.getElementById('ceBtnSupport').onclick = openSupportCard;
    document.getElementById('ceChatNew').onclick = () => {
      sessionToken = ''; localStorage.removeItem(TOKEN_KEY);
      body.innerHTML = ''; renderWelcome();
    };
    document.getElementById('ceChatClear').onclick = async () => {
      if (sessionToken) { try { await req('/api/public/ai/clear?sessionToken=' + encodeURIComponent(sessionToken), { method: 'POST' }); } catch {} }
      body.innerHTML = ''; renderWelcome();
    };
    document.getElementById('ceChatForm').onsubmit = e => { e.preventDefault(); send(input.value); };
    input.addEventListener('keydown', e => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send(input.value); } });
    input.addEventListener('input', () => { input.style.height = 'auto'; input.style.height = Math.min(input.scrollHeight, 92) + 'px'; });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
