/* Public website: builds the shared header/footer and fills each page from /api/public/*. */
(() => {
  const { $, $$, esc, api, toast, busy, showErrors, label, qs, avatar, roleHome, signOut } = U;
  const S = { settings: {}, catalog: [], me: { authenticated: false }, cms: { homepage: {}, about: {}, testimonials: [], faqs: [], announcements: [], previewMode: false } };
  const set = k => (S.settings[k] || '').trim();
  const cname = () => set('company.name') || 'Chitrangan Enterprises';
  const DEFAULT_LOGO = '<svg viewBox="0 0 64 64" aria-hidden="true"><rect width="64" height="64" rx="14" fill="#1E3243"/><path d="M12 36 32 15l20 21" fill="none" stroke="#CC9B68" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/><path d="M19 33v18h26V33" fill="none" stroke="#F8F6F1" stroke-width="4"/><rect x="28" y="38" width="8" height="13" fill="#B56F3C"/></svg>';
  const brandLogo = () => set('company.logoUrl') ? `<img src="${esc(set('company.logoUrl'))}" alt="${esc(cname())}" style="width:44px;height:44px;object-fit:contain;border-radius:10px;background:#fff;padding:3px">` : DEFAULT_LOGO;
  const icon = c => esc(c.icon || 'bi-grid');
  const countServices = () => S.catalog.reduce((n, c) => n + c.services.length, 0);
  const rows = t => (t || '').split('\n').map(l => l.trim()).filter(Boolean).map(l => l.split('|').map(s => s.trim()));
  const initials = n => (n || '?').split(/\s+/).slice(0, 2).map(w => w[0]).join('').toUpperCase();

  function header() {
    const el = $('#site-header'); if (!el) return;
    const here = location.pathname === '/' ? '/index.html' : location.pathname;
    const link = (href, text) => `<li class="nav-item"><a class="nav-link ${here === href ? 'active' : ''}" href="${href}">${text}</a></li>`;
    const cats = S.catalog.map(c => `<li><a class="dropdown-item" href="/services.html#${esc(c.slug)}"><i class="bi ${icon(c)}"></i>${esc(c.name)}</a></li>`).join('');
    const m = S.me, dash = roleHome(m.role);
    const account = m.authenticated
      ? `<li class="nav-item dropdown"><a class="nav-link dropdown-toggle nav-user-btn" href="#" data-bs-toggle="dropdown">${avatar(m.profilePhotoUrl, m.name, 'avatar-sm')} <span>${esc((m.name || '').split(' ')[0])}</span></a><ul class="dropdown-menu dropdown-menu-end"><li><a class="dropdown-item" href="${dash}"><i class="bi bi-speedometer2"></i>My dashboard</a></li><li><a class="dropdown-item" href="${dash}#/profile"><i class="bi bi-person-badge"></i>Profile & photo</a></li><li><hr class="dropdown-divider"></li><li><a class="dropdown-item" href="#" id="signOutLink"><i class="bi bi-box-arrow-right"></i>Sign out</a></li></ul></li>`
      : link('/login.html', 'Sign in');
    el.innerHTML = `<nav class="navbar navbar-expand-lg site-nav"><div class="container">
      <a class="navbar-brand brand" href="/index.html">${brandLogo()}<span><b>${esc(cname())}</b><small>Pune, since ${esc(set('company.established') || '2012')}</small></span></a>
      <button class="navbar-toggler border-0" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav" aria-label="Menu"><span class="navbar-toggler-icon"></span></button>
      <div class="collapse navbar-collapse" id="mainNav"><ul class="navbar-nav ms-auto align-items-lg-center">
        ${link('/index.html', 'Home')}${link('/about.html', 'About')}
        <li class="nav-item dropdown"><a class="nav-link dropdown-toggle ${here === '/services.html' || here === '/service.html' ? 'active' : ''}" href="/services.html" data-bs-toggle="dropdown" aria-expanded="false">Services</a><ul class="dropdown-menu">${cats}<li><hr class="dropdown-divider"></li><li><a class="dropdown-item" href="/services.html"><i class="bi bi-grid"></i>All services</a></li></ul></li>
        ${link('/projects.html', 'Projects')}${link('/team.html', 'Team')}${link('/contact.html', 'Contact')}${account}
        <li class="nav-item ms-lg-2 mt-2 mt-lg-0"><a class="btn btn-bronze btn-sm" href="/quote.html">Request a quotation</a></li>
      </ul></div></div></nav>`;
    const so = $('#signOutLink'); if (so) so.addEventListener('click', e => { e.preventDefault(); signOut(); });
  }

  function footer() {
    const el = $('#site-footer'); if (!el) return;
    const contact = [
      set('company.address') && `<li><i class="bi bi-geo-alt"></i> ${esc(set('company.address'))}</li>`,
      set('company.phone') && `<li><i class="bi bi-telephone"></i> ${esc(set('company.phone'))}</li>`,
      set('company.email') && `<li><i class="bi bi-envelope"></i> ${esc(set('company.email'))}</li>`,
      set('company.hours') && `<li><i class="bi bi-clock"></i> ${esc(set('company.hours'))}</li>`
    ].filter(Boolean).join('');
    el.innerHTML = `<footer class="site-footer"><div class="container"><div class="row g-4">
      <div class="col-lg-4"><a class="brand mb-3" href="/index.html">${brandLogo()}<span><b>${esc(cname())}</b><small>Since ${esc(set('company.established') || '2012')}</small></span></a><p>${esc(set('company.description') || (set('company.tagline') + '. Structural fabrication, precision metalworking, CNC machining, civil construction and turnkey interiors across Pune.'))}</p><div class="d-flex gap-3 mt-2">${[['social.facebook','bi-facebook','Facebook'],['social.instagram','bi-instagram','Instagram'],['social.linkedin','bi-linkedin','LinkedIn'],['social.youtube','bi-youtube','YouTube']].filter(([k])=>set(k)).map(([k,ic,lb])=>`<a href="${esc(set(k))}" target="_blank" rel="noopener" aria-label="${lb}" style="color:#CC9B68;font-size:1.15rem"><i class="bi ${ic}"></i></a>`).join('')}</div></div>
      <div class="col-6 col-lg-2"><h4>Company</h4><ul><li><a href="/about.html">About us</a></li><li><a href="/projects.html">Projects</a></li><li><a href="/team.html">Our team</a></li><li><a href="/contact.html">Contact</a></li></ul></div>
      <div class="col-6 col-lg-3"><h4>Services</h4><ul>${S.catalog.slice(0, 6).map(c => `<li><a href="/services.html#${esc(c.slug)}">${esc(c.name)}</a></li>`).join('')}<li><a href="/services.html">All services</a></li></ul></div>
      <div class="col-lg-3"><h4>Visit us</h4><ul>${contact}${set('company.phoneAlt') ? `<li><i class="bi bi-telephone-plus"></i> ${esc(set('company.phoneAlt'))}</li>` : ''}</ul></div></div>
      <div class="foot-bottom"><span>${esc(set('company.copyright') || ('© ' + new Date().getFullYear() + ' ' + cname() + '. All rights reserved.'))}${set('company.footerNote') ? ' &middot; ' + esc(set('company.footerNote')) : ''}</span><span><a href="/privacy.html">Privacy policy</a> &nbsp;|&nbsp; <a href="/terms.html">Terms and conditions</a></span></div></div></footer>`;
    const wa = set('company.whatsapp');
    if (wa) document.body.insertAdjacentHTML('beforeend', `<a class="wa-float" href="https://wa.me/${esc(wa)}" target="_blank" rel="noopener" aria-label="Chat on WhatsApp"><i class="bi bi-whatsapp"></i></a>`);
  }

  const tile = g => `<button class="g-item" data-id="${g.id}" type="button"><img src="${esc(g.imageUrl)}" alt="${esc(g.title)}" loading="lazy"><span class="g-cap"><b>${esc(g.title)}</b><span>${esc(g.category)}</span></span></button>`;

  const pages = {
    async home() {
      const hp = S.cms.homepage || {};
      const est = set('company.established') || '2012';
      $('#heroSince').innerHTML = `<i class="bi bi-patch-check-fill"></i> ${esc(hp.heroBadge || hp.heroEyebrow || ('Serving Pune since ' + est))}`;
      const hh = hp.heroHeading || hp.heroTitle; if (hh && $('#heroHeading')) $('#heroHeading').textContent = hh;
      if (hp.heroSubtitle && $('#heroSubtitle')) $('#heroSubtitle').textContent = hp.heroSubtitle;
      const hi = hp.heroImageUrl || hp.heroImage; if (hi && $('#heroMainImg')) $('#heroMainImg').src = hi;
      if (hp.primaryCtaText && $('#heroPrimaryCta')) { $('#heroPrimaryCta').textContent = hp.primaryCtaText; if (hp.primaryCtaUrl) $('#heroPrimaryCta').href = hp.primaryCtaUrl; }
      if (hp.secondaryCtaText && $('#heroSecondaryCta')) { $('#heroSecondaryCta').textContent = hp.secondaryCtaText; if (hp.secondaryCtaUrl) $('#heroSecondaryCta').href = hp.secondaryCtaUrl; }

      // Promotional banner or active announcements
      const banners = [];
      if (hp.promoBannerEnabled && hp.promoBannerText) banners.push({ text: hp.promoBannerText, cta: hp.promoBannerCtaText, url: hp.promoBannerCtaUrl });
      (S.cms.announcements || []).forEach(a => banners.push({ text: `${a.title}: ${a.message}`, cta: a.linkText, url: a.linkUrl }));
      if (banners.length) {
        const b = banners[0];
        const hdr = $('#site-header');
        if (hdr) hdr.insertAdjacentHTML('afterend', `<div style="background:#1E3243;color:#F8F6F1;padding:.55rem 1rem;font-size:.88rem;text-align:center"><i class="bi bi-megaphone-fill me-2" style="color:#CC9B68"></i>${esc(b.text)}${b.cta && b.url ? ` <a href="${esc(b.url)}" class="ms-2 fw-semibold" style="color:#E7B882;text-decoration:underline">${esc(b.cta)}</a>` : ''}</div>`);
      }

      if (Array.isArray(hp.stats) && hp.stats.length >= 4 && hp.stats[0].value) {
        const fEls = $$('.facts-row .fact');
        hp.stats.slice(0, 4).forEach((st, i) => {
          if (fEls[i]) { $('b', fEls[i]).textContent = st.value; $('span', fEls[i]).textContent = st.label || ''; }
        });
      } else {
        $('#factYear').textContent = est;
        $('#factCats').textContent = S.catalog.length; $('#factSvcs').textContent = countServices();
        $('#factPlace').textContent = (set('company.locations') || 'Pune').split(',')[0].trim() + ', Pune';
      }

      const vis = hp.sectionsVisible || {};
      if ($('#servicesSection')) $('#servicesSection').hidden = vis.services === false;
      $('#schedule').innerHTML = S.catalog.map(c => `<a class="sched-row" href="/services.html#${esc(c.slug)}"><i class="bi ${icon(c)} sched-ico"></i><span class="sched-name">${esc(c.name)}</span><span class="sched-desc">${esc(c.description || '')}</span><span class="sched-count">${c.services.length} services <i class="bi bi-arrow-right"></i></span></a>`).join('');

      const g = await api('/api/public/gallery');
      if (g.length && vis.projects !== false) {
        const pick = (g.filter(x => x.featured).length ? g.filter(x => x.featured) : g).slice(0, 6);
        $('#featuredGrid').innerHTML = pick.map(tile).join(''); $('#featuredSection').hidden = false;
        $('#featuredGrid').addEventListener('click', () => { location.href = '/projects.html'; });
      }
      const team = rows(set('team.entries')).slice(0, 4);
      if (team.length && vis.team !== false) { $('#teamGrid').innerHTML = team.map(t => `<div class="t-card"><div class="avatar">${esc(initials(t[0]))}</div><h3>${esc(t[0])}</h3><div class="role">${esc(t[1] || '')}</div><p>${esc(t[2] || '')}</p></div>`).join(''); $('#teamSection').hidden = false; }

      const cmsTm = S.cms.testimonials || [];
      if (vis.testimonials !== false) {
        if (cmsTm.length) {
          $('#testiGrid').innerHTML = cmsTm.slice(0, 6).map(t => `<div class="col-md-4"><div class="quote-card h-100"><div class="d-flex align-items-center gap-2 mb-2">${avatar(t.photoUrl, t.authorName, 'avatar-sm')}<div><b class="d-block small">${esc(t.authorName)}</b><small class="text-grey">${esc([t.roleOrCompany, t.projectOrPlace].filter(Boolean).join(' · '))}</small></div></div><div class="text-warning small mb-2">${'★'.repeat(t.rating || 5)}</div><p>${esc(t.quote)}</p></div></div>`).join('');
          $('#testiSection').hidden = false;
        } else {
          const tm = rows(set('testimonials.entries')).slice(0, 3);
          if (tm.length) { $('#testiGrid').innerHTML = tm.map(t => `<div class="col-md-4"><div class="quote-card h-100"><p>${esc(t[0])}</p><footer>${esc(t[1] || '')}${t[2] ? ', ' + esc(t[2]) : ''}</footer></div></div>`).join(''); $('#testiSection').hidden = false; }
        }
      }

      const faqs = S.cms.faqs || [];
      if (faqs.length && vis.faqs !== false && $('#faqAccordion')) {
        $('#faqAccordion').innerHTML = faqs.map((q, idx) => `
          <div class="accordion-item">
            <h3 class="accordion-header"><button class="accordion-button ${idx ? 'collapsed' : ''}" type="button" data-bs-toggle="collapse" data-bs-target="#faqC${q.id}">${esc(q.question)}</button></h3>
            <div id="faqC${q.id}" class="accordion-collapse collapse ${idx ? '' : 'show'}" data-bs-parent="#faqAccordion"><div class="accordion-body">${esc(q.answer)}</div></div>
          </div>`).join('');
        $('#faqSection').hidden = false;
      }
    },

    about() {
      const ab = S.cms.about || {};
      $('#aboutCats').innerHTML = S.catalog.map(c => `<li><b>${esc(c.name)}</b> <span class="text-grey">- ${esc(c.description || '')}</span></li>`).join('');
      if ($('#aboutLocations')) $('#aboutLocations').textContent = set('company.locations');
      if ($('#aboutEst')) $('#aboutEst').textContent = set('company.established') || '2012';
      if (ab.intro && $('#aboutIntro')) $('#aboutIntro').textContent = ab.intro;
      if (ab.history && $('#aboutHistory')) $('#aboutHistory').textContent = ab.history;
      const ai = ab.imageUrl || ab.companyImage; if (ai && $('#aboutPhoto')) $('#aboutPhoto').style.backgroundImage = `url('${ai}')`;
      const cards = [];
      if (ab.mission) cards.push(['bi-bullseye', 'Our Mission', `<p class="mb-0">${esc(ab.mission)}</p>`]);
      if (ab.vision) cards.push(['bi-eye', 'Our Vision', `<p class="mb-0">${esc(ab.vision)}</p>`]);
      if (ab.infrastructure) cards.push(['bi-building-gear', 'Infrastructure & Workshop', `<p class="mb-0">${esc(ab.infrastructure)}</p>`]);
      if (ab.teamIntro) cards.push(['bi-people', 'Our Team', `<p class="mb-0">${esc(ab.teamIntro)}</p>`]);
      if (Array.isArray(ab.achievements) && ab.achievements.length) cards.push(['bi-trophy', 'Key Achievements', `<ul class="mb-0 ps-3">${ab.achievements.map(x => `<li>${esc(x)}</li>`).join('')}</ul>`]);
      if (Array.isArray(ab.certifications) && ab.certifications.length) cards.push(['bi-award', 'Quality & Certifications', `<ul class="mb-0 ps-3">${ab.certifications.map(x => `<li>${esc(x)}</li>`).join('')}</ul>`]);
      if (cards.length && $('#aboutCmsGrid')) {
        $('#aboutCmsGrid').innerHTML = cards.map(([ic, title, body]) => `<div class="col-md-6"><div class="panel-card h-100"><h3 class="h5 mb-2"><i class="bi ${ic} text-bronze me-2"></i>${title}</h3>${body}</div></div>`).join('');
        $('#aboutCmsExtra').hidden = false;
      }
    },

    services() {
      const render = term => {
        const t = term.trim().toLowerCase();
        const html = S.catalog.map(c => {
          const list = c.services.filter(s => !t || s.name.toLowerCase().includes(t) || c.name.toLowerCase().includes(t));
          if (!list.length) return '';
          return `<section class="svc-block" id="${esc(c.slug)}"><div class="row g-3"><div class="col-lg-4"><span class="rule"></span><h2><i class="bi ${icon(c)} text-bronze me-2"></i>${esc(c.name)}</h2><p>${esc(c.description || '')}</p></div><div class="col-lg-8 pt-lg-4">${list.map(s => `<a class="svc-chip" href="/service.html?slug=${encodeURIComponent(s.slug)}">${esc(s.name)}</a>`).join('')}</div></div></section>`;
        }).join('');
        $('#svcList').innerHTML = html || '<div class="empty"><i class="bi bi-search"></i>No services match your search.</div>';
      };
      $('#catNav').innerHTML = S.catalog.map(c => `<a href="#${esc(c.slug)}">${esc(c.name)}</a>`).join('');
      render('');
      $('#svcSearch').addEventListener('input', U.debounce(e => render(e.target.value), 150));
      if (location.hash) setTimeout(() => { const t = document.getElementById(location.hash.slice(1)); if (t) t.scrollIntoView(); }, 50);
    },

    async service() {
      const slug = qs('slug'); const body = $('#svcBody');
      try {
        const s = await api('/api/public/services/' + encodeURIComponent(slug || ''));
        document.title = s.name + ' | ' + cname();
        $('#svcTitle').textContent = s.name; $('#svcCrumb').textContent = s.name;
        $('#svcCat').innerHTML = `<a href="/services.html#${esc(s.categorySlug)}">${esc(s.categoryName)}</a>`;
        $('#svcDesc').textContent = s.description || `Tell us what you need. We will review your requirement, visit the site if required and send an itemised quotation for ${s.name.toLowerCase()}.`;
        $('#svcCta').href = '/quote.html?service=' + encodeURIComponent(s.slug);
        const cat = S.catalog.find(c => c.slug === s.categorySlug);
        $('#svcRelated').innerHTML = (cat ? cat.services.filter(x => x.id !== s.id) : []).map(x => `<a class="svc-chip" href="/service.html?slug=${encodeURIComponent(x.slug)}">${esc(x.name)}</a>`).join('') || '<span class="text-grey">No other services in this category.</span>';
      } catch (e) {
        body.innerHTML = `<div class="empty"><i class="bi bi-exclamation-circle"></i>${esc(e.message)}<div class="mt-3"><a class="btn btn-line" href="/services.html">See all services</a></div></div>`;
      }
    },

    async projects() {
      const items = await api('/api/public/gallery');
      const grid = $('#gGrid');
      const showcase = [
        { id: 's1', title: 'Industrial Steel Warehouse & Mezzanine', category: 'Structural Fabrication', description: 'Turnkey structural steel shed and multi-level mezzanine engineered and erected by Chitrangan Enterprises.', imageUrl: '/images/structural.jpg' },
        { id: 's2', title: 'Precision TIG Stainless Steel Railings', category: 'Welding & Metalwork', description: 'Heavy-gauge brushed SS 304 railing fabricated with precision TIG welds.', imageUrl: '/images/welding.jpg' },
        { id: 's3', title: 'CNC Laser-Cut Heavy Steel Components', category: 'CNC Machining', description: 'Tight-tolerance base plates and mechanical brackets cut on CNC plasma/laser tables.', imageUrl: '/images/cnc.jpg' },
        { id: 's4', title: 'Architectural Steel & Glass Staircase', category: 'Custom Fabrication', description: 'Custom structural stringer staircase with tempered glass balustrades and hardwood treads.', imageUrl: '/images/staircase.jpg' },
        { id: 's5', title: 'Fabrication Workshop & Assembly Bay', category: 'Manufacturing', description: 'In-house structural beam fabrication, press-brake forming and surface finishing bay.', imageUrl: '/images/hero.jpg' },
        { id: 's6', title: 'Heavy Structural Frames Ready for Dispatch', category: 'Industrial Projects', description: 'Quality-inspected fabricated trusses and frames prepared for on-site erection.', imageUrl: '/images/cta.jpg' }
      ];
      const all = items.length ? items : showcase;
      const cats = [...new Set(all.map(i => i.category))];
      const draw = cat => { const list = cat ? all.filter(i => i.category === cat) : all; grid.innerHTML = list.map(tile).join(''); };
      $('#gFilters').innerHTML = ['All', ...cats].map((c, i) => `<button type="button" class="${i === 0 ? 'on' : ''}" data-cat="${i === 0 ? '' : esc(c)}">${esc(c)}</button>`).join('');
      $('#gFilters').addEventListener('click', e => { const b = e.target.closest('button'); if (!b) return; $$('#gFilters button').forEach(x => x.classList.remove('on')); b.classList.add('on'); draw(b.dataset.cat); });
      grid.addEventListener('click', e => {
        const b = e.target.closest('.g-item'); if (!b) return; const g = all.find(i => String(i.id) === b.dataset.id); if (!g) return;
        $('#lbImg').src = g.imageUrl; $('#lbImg').alt = g.title; $('#lbTitle').textContent = g.title; $('#lbMeta').textContent = g.category; $('#lbDesc').textContent = g.description || '';
        bootstrap.Modal.getOrCreateInstance($('#lightbox')).show();
      });
      draw('');
    },

    team() {
      const t = rows(set('team.entries'));
      if (t.length) $('#teamList').innerHTML = t.map(x => `<div class="t-card"><div class="avatar">${esc(initials(x[0]))}</div><h3>${esc(x[0])}</h3><div class="role">${esc(x[1] || '')}</div><p>${esc(x[2] || '')}</p></div>`).join('');
      else { $('#teamList').hidden = true; $('#disciplines').hidden = false; }
    },

    contact() {
      const wa = set('company.whatsapp');
      const items = [
        ['bi-geo-alt', 'Office', set('company.address')], ['bi-signpost-split', 'We serve', set('company.locations')],
        ['bi-telephone', 'Phone', set('company.phone')], ['bi-envelope', 'Email', set('company.email')], ['bi-clock', 'Working hours', set('company.hours')]
      ].filter(i => i[2]);
      $('#contactInfo').innerHTML = items.map(i => `<li><i class="bi ${i[0]}"></i><div><small>${i[1]}</small>${esc(i[2])}</div></li>`).join('') +
        (wa ? `<li><i class="bi bi-whatsapp"></i><div><small>WhatsApp</small><a href="https://wa.me/${esc(wa)}" target="_blank" rel="noopener">Chat with us</a></div></li>` : '');
      if (set('company.mapEmbedUrl')) { $('#mapBox').innerHTML = `<iframe class="map-frame" src="${esc(set('company.mapEmbedUrl'))}" loading="lazy" referrerpolicy="no-referrer-when-downgrade" title="Office location map"></iframe>`; }
      const f = $('#contactForm');
      f.addEventListener('submit', async e => {
        e.preventDefault();
        await busy($('button[type=submit]', f), async () => {
          try {
            const r = await api('/api/public/contact', { method: 'POST', body: { name: f.elements.name.value, email: f.elements.email.value, phone: f.elements.phone.value, message: f.elements.message.value } });
            toast(r.message); f.reset();
          } catch (err) { showErrors(f, err); }
        });
      });
    },

    quote() {
      const gate = $('#quoteGate'), form = $('#quoteForm'), m = S.me;
      if (!m.authenticated) {
        gate.innerHTML = `<div class="panel-card"><h2 class="h4">Sign in to request a quotation</h2><p class="text-grey">An account lets you attach site details, receive an itemised quotation, download PDFs, approve online and track your project.</p><a class="btn btn-bronze me-2" href="/login.html?next=${encodeURIComponent('/quote.html' + location.search)}">Sign in</a><a class="btn btn-line" href="/register.html">Create an account</a></div>`; return;
      }
      if (m.role !== 'CUSTOMER') { gate.innerHTML = '<div class="alert-lite">Only customer accounts can submit quotation enquiries. Sign in with a customer account to use the customer workflow.</div>'; return; }
      gate.hidden = true; form.hidden = false;
      $('#svcPicker').innerHTML = S.catalog.map(c => `<details class="svc-pick"><summary><span><i class="bi ${icon(c)} text-bronze me-2"></i>${esc(c.name)}</span><span class="cnt">${c.services.length} services</span></summary><div class="opts">${c.services.map(s => `<div class="form-check"><input class="form-check-input svc-cb" type="checkbox" id="s${s.id}" value="${s.id}" data-slug="${esc(s.slug)}"><label class="form-check-label" for="s${s.id}">${esc(s.name)}</label></div>`).join('')}</div></details>`).join('');
      const pre = qs('service');
      if (pre) { const cb = $$('.svc-cb').find(c => c.dataset.slug === pre); if (cb) { cb.checked = true; cb.closest('details').open = true; } }
      form.addEventListener('submit', async e => {
        e.preventDefault();
        const ids = $$('.svc-cb:checked').map(c => Number(c.value));
        if (!ids.length) return toast('Please select at least one service.', 'error');
        const files = Array.from($('#files').files);
        if (files.length > 3) return toast('You can attach up to 3 files.', 'error');
        if (files.some(x => x.size > 5 * 1024 * 1024)) return toast('Each file must be 5 MB or smaller.', 'error');
        const v = n => form.elements[n].value;
        const fd = new FormData();
        fd.append('data', new Blob([JSON.stringify({ serviceIds: ids, title: v('title'), description: v('description'), siteAddress: v('siteAddress'), priority: v('priority') })], { type: 'application/json' }));
        files.forEach(x => fd.append('files', x));
        await busy($('button[type=submit]', form), async () => {
          try {
            const r = await api('/api/customer/enquiries', { method: 'POST', body: fd });
            toast('Enquiry ' + r.enquiryNo + ' submitted. We will review it shortly.');
            setTimeout(() => { location.href = '/portal/index.html#/enquiries/' + r.id; }, 900);
          } catch (err) { showErrors(form, err); }
        });
      });
    },

    login() {
      const p = new URLSearchParams(location.search), note = $('#loginNotice');
      if (p.get('registered')) { note.className = 'alert-lite ok mb-3'; note.textContent = 'Account created. Please sign in.'; }
      if (p.get('denied')) { note.className = 'alert-lite bad mb-3'; note.textContent = 'That page needs a different type of account. Please sign in with the right one.'; }
      if (S.me.authenticated) { note.className = 'alert-lite mb-3'; note.innerHTML = `You are signed in as ${esc(S.me.name)}. <a href="${roleHome(S.me.role)}">Go to your dashboard</a>.`; }
      const f = $('#loginForm');
      f.addEventListener('submit', async e => {
        e.preventDefault();
        await busy($('button[type=submit]', f), async () => {
          try {
            const r = await api('/api/auth/login', { method: 'POST', form: { email: f.elements.email.value.trim(), password: f.elements.password.value }, noRedirect: true });
            const next = p.get('next'); let to = r.redirect;
            if (next && next.startsWith('/') && !next.startsWith('//')) {
              if (r.role === 'ADMIN' && next.startsWith('/admin')) to = next;
              if (r.role === 'CUSTOMER' && (next.startsWith('/portal') || next.startsWith('/quote.html'))) to = next;
              if (r.role === 'EMPLOYEE' && next.startsWith('/employee')) to = next;
              if (r.role === 'SUPPLIER' && next.startsWith('/supplier')) to = next;
            }
            location.href = to;
          } catch (err) { showErrors(f, err); }
        });
      });
    },

    register() {
      const f = $('#registerForm');
      const photoInp = $('#rPhoto'), prev = $('#rPhotoPrev'), clearBtn = $('#rPhotoClear');
      if (photoInp && prev) {
        photoInp.addEventListener('change', () => {
          const file = photoInp.files[0];
          if (!file) return;
          if (file.size > 5 * 1024 * 1024) { toast('Profile photo must be 5 MB or smaller.', 'error'); photoInp.value = ''; return; }
          if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) { toast('Only JPG, PNG or WebP images are allowed.', 'error'); photoInp.value = ''; return; }
          prev.src = URL.createObjectURL(file);
          if (clearBtn) clearBtn.hidden = false;
        });
        if (clearBtn) clearBtn.addEventListener('click', () => { photoInp.value = ''; prev.src = '/images/default-avatar.svg'; clearBtn.hidden = true; });
      }
      f.addEventListener('submit', async e => {
        e.preventDefault();
        if (f.elements.password.value !== f.elements.confirm.value) return toast('The two passwords do not match.', 'error');
        const payload = { fullName: f.elements.fullName.value, email: f.elements.email.value.trim(), phone: f.elements.phone.value, companyName: f.elements.companyName.value, password: f.elements.password.value };
        await busy($('button[type=submit]', f), async () => {
          try {
            const file = photoInp && photoInp.files[0];
            if (file) {
              const fd = new FormData();
              fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
              fd.append('photo', file);
              await api('/api/auth/register', { method: 'POST', noRedirect: true, body: fd });
            } else {
              await api('/api/auth/register', { method: 'POST', noRedirect: true, body: payload });
            }
            location.href = '/login.html?registered=1';
          } catch (err) { showErrors(f, err); }
        });
      });
    }
  };

  async function boot() {
    const isPrev = new URLSearchParams(location.search).get('preview') === '1';
    try {
      const [cms, cat, me] = await Promise.all([
        api('/api/public/cms' + (isPrev ? '?preview=true' : '')),
        api('/api/public/catalog'),
        api('/api/auth/me')
      ]);
      S.cms = cms || S.cms;
      S.settings = (cms && cms.settings) ? cms.settings : {};
      S.catalog = cat || [];
      S.me = me || { authenticated: false };
    } catch (e) { console.error(e); toast('Could not load site data. Please refresh.', 'error'); }
    if (S.cms.previewMode) {
      document.body.insertAdjacentHTML('afterbegin', '<div style="background:#B56F3C;color:#fff;padding:.45rem 1rem;text-align:center;font-size:.85rem;font-weight:600"><i class="bi bi-eye-fill me-1"></i> Admin Draft Preview Mode — Only visible to administrators. <a href="/admin/index.html#/cms/homepage" style="color:#fff;text-decoration:underline;margin-left:.75rem">Return to CMS</a></div>');
    } else if (!isPrev) {
      api('/api/public/visit', { method: 'POST', body: { path: location.pathname }, noRedirect: true }).catch(() => {});
    }
    header(); footer();
    const ca = $('#ctaAddress'); if (ca) ca.textContent = set('company.address');
    const fn = pages[document.body.dataset.page];
    if (fn) { try { await fn(); } catch (e) { console.error(e); toast(e.message, 'error'); } }
    if (!document.querySelector('link[href="/css/chatbot.css"]')) {
      const l = document.createElement('link');
      l.rel = 'stylesheet'; l.href = '/css/chatbot.css';
      document.head.appendChild(l);
    }
    if (!document.querySelector('script[src="/js/chatbot.js"]')) {
      const s = document.createElement('script');
      s.src = '/js/chatbot.js'; s.defer = true;
      document.body.appendChild(s);
    }
  }
  document.addEventListener('DOMContentLoaded', boot);
})();
