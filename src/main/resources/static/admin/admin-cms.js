/* Admin Website Content Management System (Sections 12 & 14):
   Company Info & Logo, Homepage Editor, About Us Editor, Testimonials, FAQs & Announcements, Media Library, Contact & Social Links. */
(() => {
  const { $, $$, esc, fdate, fdt, pill, empty, spinner, avatar, api, toast, busy, showErrors, bytes } = U;
  const view = () => $('#view');

  // ---------------------------------------------------------------- Reusable Media Picker Modal
  A.pickMedia = async onSelect => {
    const list = await api('/api/admin/cms/media');
    const body = `
      <div class="d-flex flex-wrap gap-2 align-items-center mb-3">
        <input type="file" id="mpFile" class="form-control form-control-sm" accept=".jpg,.jpeg,.png,.webp" style="max-width:260px">
        <input type="text" id="mpAlt" class="form-control form-control-sm" placeholder="Alt text (optional)" style="max-width:200px">
        <button type="button" class="btn btn-bronze btn-sm" id="mpUpload"><i class="bi bi-upload"></i> Upload &amp; Select</button>
      </div>
      <div class="media-grid" id="mpGrid">
        ${list.length ? list.map(m => `
          <div class="media-tile" style="cursor:pointer" data-url="${esc(m.url)}">
            <img class="media-thumb" src="${esc(m.url)}" alt="${esc(m.altText || m.originalName)}" loading="lazy">
            <div class="media-body"><div class="media-title">${esc(m.altText || m.originalName)}</div><small class="text-grey">${esc(m.sectionTag || 'general')}</small></div>
          </div>`).join('') : empty('bi-collection', 'No media uploaded yet. Upload an image above.')}
      </div>`;
    A.modal.show('Select image from Media Library', body, '<button class="btn btn-soft" data-bs-dismiss="modal">Close</button>', 'modal-lg');
    $('#mpGrid').onclick = e => {
      const t = e.target.closest('.media-tile[data-url]'); if (!t) return;
      A.modal.hide();
      onSelect(t.dataset.url);
    };
    $('#mpUpload').onclick = async e => {
      const f = $('#mpFile').files[0];
      if (!f) return toast('Choose an image first.', 'error');
      const fd = new FormData();
      fd.append('file', f);
      fd.append('altText', $('#mpAlt').value || '');
      fd.append('sectionTag', 'cms');
      await busy(e.currentTarget, async () => {
        try {
          const m = await api('/api/admin/cms/media', { method: 'POST', body: fd });
          A.modal.hide();
          toast('Image uploaded.');
          onSelect(m.url);
        } catch (err) { toast(err.message, 'error'); }
      });
    };
  };

  // ---------------------------------------------------------------- Company Information & Logo
  A.route('/cms/company', 'Company Information', async () => {
    const s = await api('/api/admin/settings');
    const logoUrl = s['company.logoUrl'] || '';
    const f = (k, l, extra = '') => `<div class="col-md-6"><label class="form-label" for="${k}">${l}</label><input class="form-control" id="${k}" name="${k}" value="${esc(s[k] || '')}" ${extra}></div>`;
    view().innerHTML = `
      <div class="panel">
        <div class="panel-h"><h2>Company Logo</h2><span class="text-grey small">Displayed in public navbar, footer, and branding.</span></div>
        <div class="panel-b">
          <div class="photo-uploader">
            <img id="logoPrev" src="${logoUrl ? esc(logoUrl) : '/favicon.svg'}" alt="Company Logo" style="width:76px;height:76px;object-fit:contain;border-radius:14px;background:#fff;border:1px solid var(--line);padding:6px">
            <div class="flex-grow-1">
              <div class="d-flex flex-wrap gap-2 align-items-center">
                <input type="file" id="logoFile" class="form-control form-control-sm" accept=".jpg,.jpeg,.png,.webp" style="max-width:260px">
                <button type="button" class="btn btn-bronze btn-sm" id="logoUploadBtn"><i class="bi bi-upload"></i> Upload Logo</button>
                ${logoUrl ? '<button type="button" class="btn btn-danger-soft btn-sm" id="logoRemoveBtn"><i class="bi bi-trash"></i> Remove</button>' : ''}
              </div>
              <small class="text-grey d-block mt-1">JPG, PNG or WebP up to 5 MB. Removing restores the default vector emblem.</small>
            </div>
          </div>
        </div>
      </div>
      <form id="compForm" novalidate>
        <div class="panel">
          <div class="panel-h"><h2>Brand Identity &amp; Footer</h2></div>
          <div class="panel-b"><div class="row g-3">
            ${f('company.name', 'Company Name', 'maxlength="100"')}
            ${f('company.tagline', 'Company Tagline', 'maxlength="150"')}
            ${f('company.established', 'Established Year', 'maxlength="4"')}
            ${f('company.gstin', 'GSTIN (for PDF invoices)', 'maxlength="30"')}
            <div class="col-12"><label class="form-label" for="company.description">Company Description</label><textarea class="form-control" id="company.description" name="company.description" rows="3" maxlength="1000">${esc(s['company.description'] || '')}</textarea></div>
            ${f('company.copyright', 'Copyright Notice', 'maxlength="200"')}
            ${f('company.footerNote', 'Footer Note', 'maxlength="300"')}
          </div></div>
        </div>
        <button type="submit" class="btn btn-bronze"><i class="bi bi-check2-circle"></i> Save Company Information</button>
        <a href="/index.html" target="_blank" class="btn btn-soft ms-2"><i class="bi bi-box-arrow-up-right"></i> View Live Website</a>
      </form>`;

    $('#logoUploadBtn').onclick = async e => {
      const file = $('#logoFile').files[0];
      if (!file) return toast('Choose a logo image first.', 'error');
      const fd = new FormData(); fd.append('file', file);
      await busy(e.currentTarget, async () => {
        try { await api('/api/admin/cms/company-logo', { method: 'POST', body: fd }); toast('Company logo updated.'); A.reload(); }
        catch (err) { toast(err.message, 'error'); }
      });
    };
    const remBtn = $('#logoRemoveBtn');
    if (remBtn) remBtn.onclick = async () => {
      if (await A.confirm('Remove company logo?', 'Revert to the default vector logo across the website?', 'Remove', true)) {
        await api('/api/admin/cms/company-logo', { method: 'DELETE' });
        toast('Logo removed.'); A.reload();
      }
    };
    $('#compForm').onsubmit = async ev => {
      ev.preventDefault();
      const body = {}; $$('input[name],textarea[name]', ev.target).forEach(el => { body[el.name] = el.value; });
      await busy($('button[type=submit]', ev.target), async () => {
        try { await api('/api/admin/settings', { method: 'PUT', body }); toast('Company information saved.'); }
        catch (err) { toast(err.message, 'error'); }
      });
    };
  });

  // ---------------------------------------------------------------- Homepage Editor (Draft / Publish / Preview)
  A.route('/cms/homepage', 'Homepage Editor', async () => {
    const blk = await api('/api/admin/cms/blocks/homepage');
    const d = blk.draft || {};
    const stats = Array.isArray(d.stats) && d.stats.length ? d.stats : [
      { value: '2012', label: 'Established' }, { value: '10+', label: 'Service Divisions' },
      { value: '250+', label: 'Projects Delivered' }, { value: 'Pune', label: 'Industrial Hub' }
    ];
    const vis = d.sectionsVisible || { services: true, projects: true, team: true, testimonials: true, faqs: true };
    const order = Array.isArray(d.sectionOrder) ? d.sectionOrder.join(', ') : 'services, projects, team, testimonials, faqs';

    view().innerHTML = `
      <div class="cms-status-bar">
        <div>
          ${blk.hasUnpublishedChanges ? pill('IN_REVIEW', 'Unpublished Draft') : pill('ACCEPTED', 'Published')}
          <span class="small text-grey ms-2">${blk.publishedAt ? 'Last published ' + fdt(blk.publishedAt) : 'Not published yet'}</span>
        </div>
        <div class="ms-auto d-flex flex-wrap gap-2">
          <a class="btn btn-soft btn-sm" href="/index.html?preview=1" target="_blank"><i class="bi bi-eye"></i> Preview Draft</a>
          <button type="button" class="btn btn-soft btn-sm" id="hpDiscard" ${blk.hasUnpublishedChanges ? '' : 'disabled'}>Discard Draft</button>
          <button type="button" class="btn btn-charcoal btn-sm" id="hpSaveDraft"><i class="bi bi-save"></i> Save Draft</button>
          <button type="button" class="btn btn-bronze btn-sm" id="hpPublish"><i class="bi bi-cloud-upload"></i> Save &amp; Publish</button>
        </div>
      </div>

      <form id="hpForm" novalidate>
        <div class="panel">
          <div class="panel-h"><h2>Hero Banner</h2></div>
          <div class="panel-b"><div class="row g-3">
            <div class="col-md-6"><label class="form-label">Hero Badge</label><input class="form-control" name="heroBadge" value="${esc(d.heroBadge || d.heroEyebrow || '')}"></div>
            <div class="col-md-6">
              <label class="form-label">Hero Background Image URL</label>
              <div class="input-group">
                <input class="form-control" id="hpHeroImg" name="heroImageUrl" value="${esc(d.heroImageUrl || d.heroImage || '/images/hero.jpg')}">
                <button type="button" class="btn btn-soft" id="pickHeroImg"><i class="bi bi-images"></i> Library</button>
              </div>
            </div>
            <div class="col-12"><label class="form-label">Hero Heading</label><input class="form-control" name="heroHeading" value="${esc(d.heroHeading || d.heroTitle || '')}"></div>
            <div class="col-12"><label class="form-label">Hero Description</label><textarea class="form-control" name="heroSubtitle" rows="2">${esc(d.heroSubtitle || '')}</textarea></div>
            <div class="col-md-3"><label class="form-label">Primary Button Text</label><input class="form-control" name="primaryCtaText" value="${esc(d.primaryCtaText || d.primaryBtnText || 'Request a Quotation')}"></div>
            <div class="col-md-3"><label class="form-label">Primary Button Link</label><input class="form-control" name="primaryCtaUrl" value="${esc(d.primaryCtaUrl || d.primaryBtnUrl || '/quote.html')}"></div>
            <div class="col-md-3"><label class="form-label">Secondary Button Text</label><input class="form-control" name="secondaryCtaText" value="${esc(d.secondaryCtaText || d.secondaryBtnText || 'Explore Services')}"></div>
            <div class="col-md-3"><label class="form-label">Secondary Button Link</label><input class="form-control" name="secondaryCtaUrl" value="${esc(d.secondaryCtaUrl || d.secondaryBtnUrl || '/services.html')}"></div>
          </div></div>
        </div>

        <div class="panel">
          <div class="panel-h"><h2>Promotional Banner</h2></div>
          <div class="panel-b"><div class="row g-3 align-items-end">
            <div class="col-12"><div class="form-check form-switch"><input class="form-check-input" type="checkbox" id="promoOn" name="promoBannerEnabled" ${d.promoBannerEnabled ? 'checked' : ''}><label class="form-check-label" for="promoOn">Display promotional banner at top of homepage</label></div></div>
            <div class="col-md-6"><label class="form-label">Banner Text</label><input class="form-control" name="promoBannerText" value="${esc(d.promoBannerText || d.promoText || '')}" placeholder="e.g. Fast-track structural fabrication slots open for Q1"></div>
            <div class="col-md-3"><label class="form-label">Link Label</label><input class="form-control" name="promoBannerCtaText" value="${esc(d.promoBannerCtaText || d.promoLinkText || 'Get Quote')}"></div>
            <div class="col-md-3"><label class="form-label">Link URL</label><input class="form-control" name="promoBannerCtaUrl" value="${esc(d.promoBannerCtaUrl || d.promoLinkUrl || '/quote.html')}"></div>
          </div></div>
        </div>

        <div class="panel">
          <div class="panel-h"><h2>Company Statistics Bar</h2></div>
          <div class="panel-b"><div class="row g-3">
            ${stats.slice(0, 4).map((st, i) => `
              <div class="col-md-3">
                <label class="form-label small">Stat ${i + 1} Value</label>
                <input class="form-control mb-1" name="statVal${i}" value="${esc(st.value || '')}">
                <input class="form-control form-control-sm" name="statLbl${i}" value="${esc(st.label || '')}" placeholder="Label">
              </div>`).join('')}
          </div></div>
        </div>

        <div class="panel">
          <div class="panel-h"><h2>Homepage Sections Visibility &amp; Ordering</h2></div>
          <div class="panel-b">
            <div class="d-flex flex-wrap gap-4 mb-3">
              ${[['services', 'Featured Services'], ['projects', 'Featured Projects'], ['team', 'Team Section'], ['testimonials', 'Customer Testimonials'], ['faqs', 'FAQs Section']].map(([k, l]) => `
                <div class="form-check"><input class="form-check-input" type="checkbox" id="vis_${k}" name="vis_${k}" ${vis[k] !== false ? 'checked' : ''}><label class="form-check-label" for="vis_${k}">${l}</label></div>`).join('')}
            </div>
            <label class="form-label">Section Display Order (comma-separated: <code>services, projects, team, testimonials, faqs</code>)</label>
            <input class="form-control" name="sectionOrder" value="${esc(order)}">
          </div>
        </div>
      </form>`;

    $('#pickHeroImg').onclick = () => A.pickMedia(url => { $('#hpHeroImg').value = url; });

    const collect = () => {
      const f = $('#hpForm').elements;
      return {
        heroBadge: f.heroBadge.value, heroHeading: f.heroHeading.value, heroSubtitle: f.heroSubtitle.value,
        heroImageUrl: f.heroImageUrl.value,
        primaryCtaText: f.primaryCtaText.value, primaryCtaUrl: f.primaryCtaUrl.value,
        secondaryCtaText: f.secondaryCtaText.value, secondaryCtaUrl: f.secondaryCtaUrl.value,
        promoBannerEnabled: f.promoBannerEnabled.checked, promoBannerText: f.promoBannerText.value,
        promoBannerCtaText: f.promoBannerCtaText.value, promoBannerCtaUrl: f.promoBannerCtaUrl.value,
        stats: [0, 1, 2, 3].map(i => ({ value: f['statVal' + i].value, label: f['statLbl' + i].value })),
        sectionsVisible: {
          services: f.vis_services.checked, projects: f.vis_projects.checked, team: f.vis_team.checked,
          testimonials: f.vis_testimonials.checked, faqs: f.vis_faqs.checked
        },
        sectionOrder: f.sectionOrder.value.split(',').map(x => x.trim()).filter(Boolean)
      };
    };

    $('#hpSaveDraft').onclick = async e => {
      await busy(e.currentTarget, async () => {
        await api('/api/admin/cms/blocks/homepage', { method: 'PUT', body: collect() });
        toast('Homepage draft saved. Click Preview Draft to inspect.'); A.reload();
      });
    };
    $('#hpPublish').onclick = async e => {
      await busy(e.currentTarget, async () => {
        await api('/api/admin/cms/blocks/homepage', { method: 'PUT', body: collect() });
        await api('/api/admin/cms/blocks/homepage/publish', { method: 'POST', body: {} });
        toast('Homepage published live!'); A.reload();
      });
    };
    $('#hpDiscard').onclick = async () => {
      if (await A.confirm('Discard unpublished draft?', 'Revert draft back to the currently published homepage?', 'Discard', true)) {
        await api('/api/admin/cms/blocks/homepage/discard', { method: 'POST', body: {} });
        toast('Draft discarded.'); A.reload();
      }
    };
  });

  // ---------------------------------------------------------------- About Us Editor
  A.route('/cms/about', 'About Us Editor', async () => {
    const blk = await api('/api/admin/cms/blocks/about');
    const d = blk.draft || {};
    const toLines = v => Array.isArray(v) ? v.join('\n') : (v || '');

    view().innerHTML = `
      <div class="cms-status-bar">
        <div>
          ${blk.hasUnpublishedChanges ? pill('IN_REVIEW', 'Unpublished Draft') : pill('ACCEPTED', 'Published')}
          <span class="small text-grey ms-2">${blk.publishedAt ? 'Last published ' + fdt(blk.publishedAt) : 'Not published yet'}</span>
        </div>
        <div class="ms-auto d-flex flex-wrap gap-2">
          <a class="btn btn-soft btn-sm" href="/about.html?preview=1" target="_blank"><i class="bi bi-eye"></i> Preview Draft</a>
          <button type="button" class="btn btn-soft btn-sm" id="abDiscard" ${blk.hasUnpublishedChanges ? '' : 'disabled'}>Discard Draft</button>
          <button type="button" class="btn btn-charcoal btn-sm" id="abSaveDraft"><i class="bi bi-save"></i> Save Draft</button>
          <button type="button" class="btn btn-bronze btn-sm" id="abPublish"><i class="bi bi-cloud-upload"></i> Save &amp; Publish</button>
        </div>
      </div>

      <form id="abForm" novalidate>
        <div class="panel"><div class="panel-h"><h2>Story, Mission &amp; Vision</h2></div><div class="panel-b"><div class="row g-3">
          <div class="col-12"><label class="form-label">Company Introduction</label><textarea class="form-control" name="intro" rows="3">${esc(d.intro || '')}</textarea></div>
          <div class="col-12"><label class="form-label">Company History</label><textarea class="form-control" name="history" rows="3">${esc(d.history || '')}</textarea></div>
          <div class="col-md-6"><label class="form-label">Mission</label><textarea class="form-control" name="mission" rows="3">${esc(d.mission || '')}</textarea></div>
          <div class="col-md-6"><label class="form-label">Vision</label><textarea class="form-control" name="vision" rows="3">${esc(d.vision || '')}</textarea></div>
        </div></div></div>

        <div class="panel"><div class="panel-h"><h2>Achievements, Certifications, Infrastructure &amp; Team</h2></div><div class="panel-b"><div class="row g-3">
          <div class="col-md-6"><label class="form-label">Achievements (one per line)</label><textarea class="form-control" name="achievements" rows="4">${esc(toLines(d.achievements))}</textarea></div>
          <div class="col-md-6"><label class="form-label">Certifications (one per line)</label><textarea class="form-control" name="certifications" rows="4">${esc(toLines(d.certifications))}</textarea></div>
          <div class="col-md-6"><label class="form-label">Infrastructure &amp; Workshop Details</label><textarea class="form-control" name="infrastructure" rows="3">${esc(d.infrastructure || '')}</textarea></div>
          <div class="col-md-6"><label class="form-label">Team Overview</label><textarea class="form-control" name="teamIntro" rows="3">${esc(d.teamIntro || '')}</textarea></div>
          <div class="col-12">
            <label class="form-label">Company Photograph URL</label>
            <div class="input-group">
              <input class="form-control" id="abImg" name="imageUrl" value="${esc(d.imageUrl || d.companyImage || '/images/hero.jpg')}">
              <button type="button" class="btn btn-soft" id="pickAbImg"><i class="bi bi-images"></i> Choose from Media Library</button>
            </div>
          </div>
        </div></div></div>
      </form>`;

    $('#pickAbImg').onclick = () => A.pickMedia(url => { $('#abImg').value = url; });

    const collect = () => {
      const f = $('#abForm').elements;
      return {
        intro: f.intro.value, history: f.history.value, mission: f.mission.value, vision: f.vision.value,
        achievements: f.achievements.value.split('\n').map(s => s.trim()).filter(Boolean),
        certifications: f.certifications.value.split('\n').map(s => s.trim()).filter(Boolean),
        infrastructure: f.infrastructure.value, teamIntro: f.teamIntro.value, imageUrl: f.imageUrl.value
      };
    };

    $('#abSaveDraft').onclick = async e => {
      await busy(e.currentTarget, async () => {
        await api('/api/admin/cms/blocks/about', { method: 'PUT', body: collect() });
        toast('About Us draft saved.'); A.reload();
      });
    };
    $('#abPublish').onclick = async e => {
      await busy(e.currentTarget, async () => {
        await api('/api/admin/cms/blocks/about', { method: 'PUT', body: collect() });
        await api('/api/admin/cms/blocks/about/publish', { method: 'POST', body: {} });
        toast('About Us published live!'); A.reload();
      });
    };
    $('#abDiscard').onclick = async () => {
      if (await A.confirm('Discard About Us draft?', 'Revert draft back to the published version?', 'Discard', true)) {
        await api('/api/admin/cms/blocks/about/discard', { method: 'POST', body: {} });
        toast('Draft discarded.'); A.reload();
      }
    };
  });

  // ---------------------------------------------------------------- Testimonials Management
  A.route('/cms/testimonials', 'Testimonials', async () => {
    const list = await api('/api/admin/cms/testimonials');
    view().innerHTML = `
      <div class="d-flex flex-wrap gap-2 align-items-center mb-3">
        <button class="btn btn-bronze btn-sm" data-act="add"><i class="bi bi-plus-lg"></i> Add Testimonial</button>
        <span class="text-grey small">Published testimonials appear on the public homepage.</span>
      </div>
      ${list.length ? `<div class="row g-3">${list.map(t => `
        <div class="col-md-6 col-xl-4">
          <div class="panel h-100 mb-0">
            <div class="panel-b d-flex flex-column h-100">
              <div class="d-flex align-items-center gap-2 mb-2">
                ${avatar(t.photoUrl, t.authorName, 'avatar-sm')}
                <div class="min-w-0">
                  <b class="d-block text-truncate">${esc(t.authorName)}</b>
                  <small class="text-grey d-block text-truncate">${esc([t.roleOrCompany, t.projectOrPlace].filter(Boolean).join(' · '))}</small>
                </div>
                <span class="ms-auto">${t.published ? pill('ACCEPTED', 'Published') : pill('DRAFT', 'Hidden')}</span>
              </div>
              <div class="text-warning small mb-2">${'★'.repeat(t.rating || 5)}${'☆'.repeat(5 - (t.rating || 5))}</div>
              <p class="small flex-grow-1 mb-3">"${esc(t.quote)}"</p>
              <div class="d-flex gap-2">
                <button class="btn btn-soft btn-sm" data-act="edit" data-id="${t.id}">Edit</button>
                <button class="btn btn-danger-soft btn-sm" data-act="del" data-id="${t.id}">Delete</button>
              </div>
            </div>
          </div>
        </div>`).join('')}</div>` : empty('bi-chat-quote', 'No testimonials added yet.')}`;

    const open = t => {
      A.modal.show(t ? 'Edit Testimonial' : 'Add Testimonial', `
        <form id="tf" novalidate><div class="row g-3">
          <div class="col-md-6"><label class="form-label">Customer Name *</label><input class="form-control" name="authorName" value="${esc(t ? t.authorName : '')}" required></div>
          <div class="col-md-6"><label class="form-label">Role / Company</label><input class="form-control" name="roleOrCompany" value="${esc(t ? t.roleOrCompany || '' : '')}"></div>
          <div class="col-md-6"><label class="form-label">Project / Location</label><input class="form-control" name="projectOrPlace" value="${esc(t ? t.projectOrPlace || '' : '')}"></div>
          <div class="col-md-3"><label class="form-label">Rating (1-5)</label><input class="form-control" type="number" min="1" max="5" name="rating" value="${t ? t.rating : 5}"></div>
          <div class="col-md-3"><label class="form-label">Order</label><input class="form-control" type="number" name="sortOrder" value="${t ? t.sortOrder : 0}"></div>
          <div class="col-12"><label class="form-label">Testimonial Quote *</label><textarea class="form-control" name="quote" rows="3" required>${esc(t ? t.quote : '')}</textarea></div>
          <div class="col-12"><label class="form-label">Customer Photo (optional, JPG/PNG/WebP)</label><input class="form-control" type="file" name="photo" accept=".jpg,.jpeg,.png,.webp"></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="tPub" name="published" ${!t || t.published ? 'checked' : ''}><label class="form-check-label" for="tPub">Published on public website</label></div></div>
        </div></form>`,
        '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="tSave">Save</button>', 'modal-lg');
      $('#tSave').onclick = async e => {
        const f = $('#tf');
        const payload = {
          authorName: f.elements.authorName.value, roleOrCompany: f.elements.roleOrCompany.value,
          projectOrPlace: f.elements.projectOrPlace.value, quote: f.elements.quote.value,
          rating: Number(f.elements.rating.value) || 5, sortOrder: Number(f.elements.sortOrder.value) || 0,
          published: f.elements.published.checked
        };
        const photo = f.elements.photo.files[0];
        await busy(e.currentTarget, async () => {
          try {
            if (photo) {
              const fd = new FormData();
              fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
              fd.append('photo', photo);
              await api(t ? '/api/admin/cms/testimonials/' + t.id : '/api/admin/cms/testimonials', { method: t ? 'PUT' : 'POST', body: fd });
            } else {
              await api(t ? '/api/admin/cms/testimonials/' + t.id : '/api/admin/cms/testimonials', { method: t ? 'PUT' : 'POST', body: payload });
            }
            A.modal.hide(); toast('Testimonial saved.'); A.reload();
          } catch (err) { showErrors(f, err); }
        });
      };
    };

    view().onclick = async e => {
      const b = e.target.closest('button[data-act]'); if (!b) return;
      const t = list.find(x => String(x.id) === b.dataset.id);
      if (b.dataset.act === 'add') open(null);
      if (b.dataset.act === 'edit') open(t);
      if (b.dataset.act === 'del' && await A.confirm('Delete testimonial?', `Remove testimonial by ${t.authorName}?`, 'Delete', true)) {
        await api('/api/admin/cms/testimonials/' + t.id, { method: 'DELETE' });
        toast('Deleted.'); A.reload();
      }
    };
  });

  // ---------------------------------------------------------------- FAQs & Announcements
  A.route('/cms/faqs', 'FAQs & Announcements', async () => {
    const [faqs, anns] = await Promise.all([api('/api/admin/cms/faqs'), api('/api/admin/cms/announcements')]);
    view().innerHTML = `
      <div class="panel">
        <div class="panel-h"><h2><i class="bi bi-megaphone text-bronze me-1"></i> Website Announcements</h2><button class="btn btn-bronze btn-sm ms-auto" data-act="addAnn"><i class="bi bi-plus-lg"></i> Add Announcement</button></div>
        <div class="panel-b">
          ${anns.length ? `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Title &amp; Message</th><th>Schedule</th><th>Status</th><th></th></tr></thead><tbody>
            ${anns.map(a => `<tr><td><b>${esc(a.title)}</b><div class="small text-grey">${esc(a.message)}</div></td><td class="small text-grey">${a.startDate || 'Always'} &rarr; ${a.endDate || 'Ongoing'}</td><td>${a.active ? pill('ACCEPTED', 'Active') : pill('DRAFT', 'Inactive')}</td><td class="text-end text-nowrap"><button class="btn btn-soft btn-sm" data-act="editAnn" data-id="${a.id}">Edit</button> <button class="btn btn-danger-soft btn-sm" data-act="delAnn" data-id="${a.id}">Delete</button></td></tr>`).join('')}
          </tbody></table></div>` : empty('bi-megaphone', 'No announcements yet.')}
        </div>
      </div>

      <div class="panel">
        <div class="panel-h"><h2><i class="bi bi-question-circle text-bronze me-1"></i> Frequently Asked Questions (FAQs)</h2><button class="btn btn-bronze btn-sm ms-auto" data-act="addFaq"><i class="bi bi-plus-lg"></i> Add FAQ</button></div>
        <div class="panel-b">
          ${faqs.length ? `<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Question</th><th>Category</th><th>Status</th><th></th></tr></thead><tbody>
            ${faqs.map(q => `<tr><td><b>${esc(q.question)}</b><div class="small text-grey">${esc(q.answer.length > 120 ? q.answer.slice(0, 120) + '…' : q.answer)}</div></td><td>${esc(q.category || 'General')}</td><td>${q.published ? pill('ACCEPTED', 'Published') : pill('DRAFT', 'Hidden')}</td><td class="text-end text-nowrap"><button class="btn btn-soft btn-sm" data-act="editFaq" data-id="${q.id}">Edit</button> <button class="btn btn-danger-soft btn-sm" data-act="delFaq" data-id="${q.id}">Delete</button></td></tr>`).join('')}
          </tbody></table></div>` : empty('bi-question-circle', 'No FAQs added yet.')}
        </div>
      </div>`;

    const openFaq = q => {
      A.modal.show(q ? 'Edit FAQ' : 'Add FAQ', `<form id="ff" novalidate><div class="row g-3">
        <div class="col-12"><label class="form-label">Question *</label><input class="form-control" name="question" value="${esc(q ? q.question : '')}" required></div>
        <div class="col-12"><label class="form-label">Answer *</label><textarea class="form-control" name="answer" rows="4" required>${esc(q ? q.answer : '')}</textarea></div>
        <div class="col-md-6"><label class="form-label">Category</label><input class="form-control" name="category" value="${esc(q ? q.category || 'General' : 'General')}"></div>
        <div class="col-md-6"><label class="form-label">Display Order</label><input class="form-control" type="number" name="sortOrder" value="${q ? q.sortOrder : 0}"></div>
        <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="fqPub" name="published" ${!q || q.published ? 'checked' : ''}><label class="form-check-label" for="fqPub">Published</label></div></div>
      </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="fSave">Save</button>');
      $('#fSave').onclick = async e => {
        const f = $('#ff');
        await busy(e.currentTarget, async () => {
          try {
            await api(q ? '/api/admin/cms/faqs/' + q.id : '/api/admin/cms/faqs', {
              method: q ? 'PUT' : 'POST',
              body: { question: f.elements.question.value, answer: f.elements.answer.value, category: f.elements.category.value, sortOrder: Number(f.elements.sortOrder.value) || 0, published: f.elements.published.checked }
            });
            A.modal.hide(); toast('FAQ saved.'); A.reload();
          } catch (err) { showErrors(f, err); }
        });
      };
    };

    const openAnn = a => {
      A.modal.show(a ? 'Edit Announcement' : 'Add Announcement', `<form id="af" novalidate><div class="row g-3">
        <div class="col-12"><label class="form-label">Title *</label><input class="form-control" name="title" value="${esc(a ? a.title : '')}" required></div>
        <div class="col-12"><label class="form-label">Message *</label><textarea class="form-control" name="message" rows="3" required>${esc(a ? a.message : '')}</textarea></div>
        <div class="col-md-6"><label class="form-label">Link Label</label><input class="form-control" name="linkText" value="${esc(a ? a.linkText || '' : '')}"></div>
        <div class="col-md-6"><label class="form-label">Link URL</label><input class="form-control" name="linkUrl" value="${esc(a ? a.linkUrl || '' : '')}"></div>
        <div class="col-md-6"><label class="form-label">Start Date</label><input class="form-control" type="date" name="startDate" value="${esc(a && a.startDate ? a.startDate : '')}"></div>
        <div class="col-md-6"><label class="form-label">End Date</label><input class="form-control" type="date" name="endDate" value="${esc(a && a.endDate ? a.endDate : '')}"></div>
        <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" id="anAct" name="active" ${!a || a.active ? 'checked' : ''}><label class="form-check-label" for="anAct">Active</label></div></div>
      </div></form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="aSave">Save</button>');
      $('#aSave').onclick = async e => {
        const f = $('#af');
        await busy(e.currentTarget, async () => {
          try {
            await api(a ? '/api/admin/cms/announcements/' + a.id : '/api/admin/cms/announcements', {
              method: a ? 'PUT' : 'POST',
              body: {
                title: f.elements.title.value, message: f.elements.message.value,
                linkText: f.elements.linkText.value, linkUrl: f.elements.linkUrl.value,
                startDate: f.elements.startDate.value || null, endDate: f.elements.endDate.value || null,
                active: f.elements.active.checked
              }
            });
            A.modal.hide(); toast('Announcement saved.'); A.reload();
          } catch (err) { showErrors(f, err); }
        });
      };
    };

    view().onclick = async e => {
      const b = e.target.closest('button[data-act]'); if (!b) return;
      const act = b.dataset.act, id = b.dataset.id;
      if (act === 'addFaq') openFaq(null);
      if (act === 'editFaq') openFaq(faqs.find(x => String(x.id) === id));
      if (act === 'delFaq' && await A.confirm('Delete FAQ?', 'Remove this FAQ from the website?', 'Delete', true)) { await api('/api/admin/cms/faqs/' + id, { method: 'DELETE' }); toast('Deleted.'); A.reload(); }
      if (act === 'addAnn') openAnn(null);
      if (act === 'editAnn') openAnn(anns.find(x => String(x.id) === id));
      if (act === 'delAnn' && await A.confirm('Delete announcement?', 'Remove this announcement?', 'Delete', true)) { await api('/api/admin/cms/announcements/' + id, { method: 'DELETE' }); toast('Deleted.'); A.reload(); }
    };
  });

  // ---------------------------------------------------------------- Reusable Media Library
  A.route('/cms/media', 'Media Library', async () => {
    const list = await api('/api/admin/cms/media');
    view().innerHTML = `
      <div class="panel">
        <div class="panel-h"><h2>Upload Image to Media Library</h2><span class="text-grey small">JPG, PNG, WebP up to 5 MB</span></div>
        <div class="panel-b">
          <form id="mlUp" class="row g-2 align-items-end">
            <div class="col-md-3"><label class="form-label small">Image File *</label><input class="form-control form-control-sm" type="file" name="file" accept=".jpg,.jpeg,.png,.webp" required></div>
            <div class="col-md-3"><label class="form-label small">Alt Text</label><input class="form-control form-control-sm" name="altText" placeholder="e.g. Heavy steel truss fabrication"></div>
            <div class="col-md-2"><label class="form-label small">Section Tag</label><select class="form-select form-select-sm" name="sectionTag"><option value="general">General</option><option value="hero">Hero Banner</option><option value="about">About Us</option><option value="service">Services</option><option value="gallery">Project Gallery</option></select></div>
            <div class="col-md-2"><label class="form-label small">Description</label><input class="form-control form-control-sm" name="description" placeholder="Optional note"></div>
            <div class="col-md-2"><button class="btn btn-bronze btn-sm w-100" type="submit"><i class="bi bi-upload"></i> Upload</button></div>
          </form>
        </div>
      </div>
      ${list.length ? `<div class="media-grid">${list.map(m => `
        <div class="media-tile">
          <img class="media-thumb" src="${esc(m.url)}" alt="${esc(m.altText || m.originalName)}" loading="lazy">
          <div class="media-body">
            <div class="media-title">${esc(m.altText || m.originalName)}</div>
            <small class="text-grey">${esc(m.sectionTag || 'general')} &middot; ${bytes(m.sizeBytes)}</small>
            <div class="d-flex flex-wrap gap-1 mt-auto pt-2">
              <button class="btn btn-soft btn-sm" data-act="copy" data-url="${esc(m.url)}" title="Copy URL"><i class="bi bi-link-45deg"></i></button>
              <button class="btn btn-soft btn-sm" data-act="edit" data-id="${m.id}">Edit</button>
              <button class="btn btn-danger-soft btn-sm" data-act="del" data-id="${m.id}"><i class="bi bi-trash"></i></button>
            </div>
          </div>
        </div>`).join('')}</div>` : empty('bi-collection', 'Your Media Library is empty. Upload images above to reuse across the website.')}`;

    $('#mlUp').onsubmit = async e => {
      e.preventDefault();
      const f = e.target, file = f.elements.file.files[0];
      if (!file) return toast('Choose an image.', 'error');
      const fd = new FormData();
      fd.append('file', file); fd.append('altText', f.elements.altText.value);
      fd.append('description', f.elements.description.value); fd.append('sectionTag', f.elements.sectionTag.value);
      await busy($('button[type=submit]', f), async () => {
        try { await api('/api/admin/cms/media', { method: 'POST', body: fd }); toast('Uploaded to Media Library.'); A.reload(); }
        catch (err) { toast(err.message, 'error'); }
      });
    };

    view().onclick = async e => {
      const b = e.target.closest('button[data-act]'); if (!b) return;
      const act = b.dataset.act;
      if (act === 'copy') { navigator.clipboard?.writeText(b.dataset.url); toast('Image URL copied: ' + b.dataset.url); return; }
      const m = list.find(x => String(x.id) === b.dataset.id);
      if (act === 'edit') {
        A.modal.show('Edit Media Asset', `
          <div class="text-center mb-3"><img src="${esc(m.url)}" alt="" class="rounded" style="max-height:180px;max-width:100%"></div>
          <form id="mf" class="row g-3">
            <div class="col-12"><label class="form-label">Image URL</label><input class="form-control" value="${esc(m.url)}" readonly></div>
            <div class="col-md-6"><label class="form-label">Alt Text</label><input class="form-control" name="altText" value="${esc(m.altText || '')}"></div>
            <div class="col-md-6"><label class="form-label">Section Tag</label><input class="form-control" name="sectionTag" value="${esc(m.sectionTag || '')}"></div>
            <div class="col-12"><label class="form-label">Description</label><textarea class="form-control" name="description" rows="2">${esc(m.description || '')}</textarea></div>
            <div class="col-12"><label class="form-label">Replace Image File (optional)</label><input class="form-control" type="file" id="mRepFile" accept=".jpg,.jpeg,.png,.webp"></div>
          </form>`, '<button class="btn btn-soft" data-bs-dismiss="modal">Cancel</button><button class="btn btn-bronze" id="mSave">Save Changes</button>');
        $('#mSave').onclick = async ev => {
          const f = $('#mf');
          await busy(ev.currentTarget, async () => {
            await api('/api/admin/cms/media/' + m.id, { method: 'PUT', body: { altText: f.elements.altText.value, sectionTag: f.elements.sectionTag.value, description: f.elements.description.value } });
            const rep = $('#mRepFile').files[0];
            if (rep) { const fd = new FormData(); fd.append('file', rep); await api('/api/admin/cms/media/' + m.id + '/file', { method: 'POST', body: fd }); }
            A.modal.hide(); toast('Media updated.'); A.reload();
          });
        };
      }
      if (act === 'del' && await A.confirm('Delete image?', `Permanently delete "${m.originalName}" from Media Library?`, 'Delete', true)) {
        await api('/api/admin/cms/media/' + m.id, { method: 'DELETE' });
        toast('Deleted.'); A.reload();
      }
    };
  });

  // ---------------------------------------------------------------- Contact & Social Links
  A.route('/cms/contact', 'Contact & Social Links', async () => {
    const s = await api('/api/admin/settings');
    const f = (k, l, extra = '') => `<div class="col-md-6"><label class="form-label" for="${k}">${l}</label><input class="form-control" id="${k}" name="${k}" value="${esc(s[k] || '')}" ${extra}></div>`;
    view().innerHTML = `<form id="csForm" novalidate>
      <div class="panel"><div class="panel-h"><h2>Contact Details &amp; Location</h2></div><div class="panel-b"><div class="row g-3">
        ${f('company.phone', 'Primary Phone', 'maxlength="30"')}
        ${f('company.phoneAlt', 'Alternate Phone', 'maxlength="30"')}
        ${f('company.email', 'Email Address', 'type="email" maxlength="150"')}
        ${f('company.whatsapp', 'WhatsApp Number (digits with country code)', 'maxlength="20" placeholder="91XXXXXXXXXX"')}
        ${f('company.hours', 'Business Hours', 'maxlength="150"')}
        ${f('company.locations', 'Service Locations', 'maxlength="300"')}
        <div class="col-12"><label class="form-label">Office &amp; Workshop Address</label><textarea class="form-control" name="company.address" rows="2">${esc(s['company.address'] || '')}</textarea></div>
        <div class="col-12"><label class="form-label">Google Maps Embed URL</label><input class="form-control" name="company.mapEmbedUrl" value="${esc(s['company.mapEmbedUrl'] || '')}" placeholder="https://www.google.com/maps/embed?pb=..."></div>
      </div></div></div>
      <div class="panel"><div class="panel-h"><h2>Social Media Links</h2></div><div class="panel-b"><div class="row g-3">
        ${f('social.facebook', 'Facebook URL', 'type="url" placeholder="https://facebook.com/..."')}
        ${f('social.instagram', 'Instagram URL', 'type="url" placeholder="https://instagram.com/..."')}
        ${f('social.linkedin', 'LinkedIn URL', 'type="url" placeholder="https://linkedin.com/company/..."')}
        ${f('social.youtube', 'YouTube URL', 'type="url" placeholder="https://youtube.com/@..."')}
      </div></div></div>
      <button type="submit" class="btn btn-bronze"><i class="bi bi-check2-circle"></i> Save Contact &amp; Social Links</button>
    </form>`;
    $('#csForm').onsubmit = async ev => {
      ev.preventDefault();
      const body = {}; $$('input[name],textarea[name]', ev.target).forEach(el => { body[el.name] = el.value; });
      await busy($('button[type=submit]', ev.target), async () => {
        try { await api('/api/admin/settings', { method: 'PUT', body }); toast('Contact & social links saved.'); }
        catch (err) { toast(err.message, 'error'); }
      });
    };
  });
})();
