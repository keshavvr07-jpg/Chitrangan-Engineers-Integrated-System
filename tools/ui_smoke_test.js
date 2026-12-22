/* Loads every real HTML page and its real JavaScript in jsdom against a MOCK API whose sample data is generated from the
 * Java records in dto/Views.java. It proves the scripts run without errors and that every field the UI reads exists in the DTOs
 * (a wrong property name would render as "undefined"). It does NOT test the Java server, real browsers or visual layout. */
const fs = require('fs'), path = require('path');
const { JSDOM, VirtualConsole } = require('jsdom');
const ROOT = path.resolve(__dirname, '..'), STATIC = path.join(ROOT, 'src/main/resources/static');
const read = f => fs.readFileSync(path.join(STATIC, f), 'utf8');

// ---------- sample data generated from the Java view records ----------
const viewsSrc = fs.readFileSync(path.join(ROOT, 'src/main/java/com/fabrication/dto/Views.java'), 'utf8');
const records = {};
const splitTop = s => { const out = []; let d = 0, cur = ''; for (const c of s) { if (c === '<') d++; if (c === '>') d--; if (c === ',' && d === 0) { out.push(cur.trim()); cur = ''; } else cur += c; } if (cur.trim()) out.push(cur.trim()); return out; };
for (const m of viewsSrc.matchAll(/public record (\w+)(?:<\w+>)?\(([\s\S]*?)\)\s*\{/g))
  records[m[1]] = splitTop(m[2]).map(c => { const p = c.split(/\s+/); return { name: p.pop(), type: p.join(' ') }; });
const OV = {
  'QuotationView.status': 'SENT', 'QuotationView.gstPercent': 18, 'QuotationItemView.costType': 'MATERIAL', 'EnquirySummary.status': 'QUOTATION_SENT', 'EnquiryDetail.status': 'QUOTATION_SENT',
  'EnquirySummary.priority': 'NORMAL', 'EnquiryDetail.priority': 'NORMAL', 'ProjectSummary.status': 'IN_PROGRESS', 'ProjectDetail.status': 'IN_PROGRESS', 'UserView.role': 'CUSTOMER',
  'UserView.enabled': true, 'GalleryView.published': true, 'GalleryView.featured': true, 'ServiceView.slug': 'waterproofing', 'ServiceView.name': 'Waterproofing', 'ServiceView.categorySlug': 'civil-construction',
  'ServiceView.active': true, 'CategoryView.active': true, 'CategoryView.icon': 'bi-bricks', 'CategoryView.slug': 'civil-construction', 'ProjectDetail.progressPercent': 40, 'MilestoneView.completed': false,
  'UpdateView.visibleToCustomer': true, 'GalleryView.imageUrl': '/media/gallery/x.png', 'UserView.email': 'customer@example.com', 'QuotationView.validUntil': '2099-12-31'
};
function gen(type, name, rec) {
  type = type.trim(); const key = rec + '.' + name; let m;
  if (key in OV) return OV[key];
  if ((m = type.match(/^List<(.+)>$/))) return [gen(m[1], name, rec)];
  if (records[type]) return build(type);
  switch (type) {
    case 'String': return /email/i.test(name) ? 'sample@example.com' : 'Sample ' + name;
    case 'Long': case 'long': return 1;
    case 'int': case 'Integer': return /progress/i.test(name) ? 40 : 1;
    case 'boolean': return false;
    case 'BigDecimal': return 1500.5;
    case 'LocalDate': return '2026-12-31';
    case 'LocalDateTime': return '2026-12-19T10:20:30.123456';
  } throw new Error('Unknown type ' + type + ' in ' + key);
}
function build(rec, over = {}) { const o = {}; for (const f of records[rec]) o[f.name] = gen(f.type, f.name, rec); return Object.assign(o, over); }
const page = (rec, over) => ({ content: [build(rec, over)], page: 0, size: 15, totalElements: 1, totalPages: 1 });

// ---------- mock API ----------
const SETTINGS = { 'company.name': 'Chitrangan Enterprises', 'company.tagline': 'Building better spaces, together', 'company.established': '2012', 'company.address': '1229/B, Sagar Arcade, Pune 411005', 'company.locations': 'Deccan, Tilak Road, Katraj, Kothrud',
  'company.phone': '', 'company.email': '', 'company.whatsapp': '', 'company.hours': '', 'company.mapEmbedUrl': '', 'team.entries': 'Asha Patil | Project manager | Runs site delivery', 'testimonials.entries': 'Delivered on time | Rohit S. | Kothrud flat' };
const catalog = () => Array.from({ length: 10 }, (_, i) => build('CategoryView', { id: i + 1, name: 'Category ' + (i + 1), slug: 'cat-' + (i + 1), services: [1, 2, 3].map(j => build('ServiceView', { id: i * 3 + j, name: `Service ${i + 1}.${j}`, slug: `svc-${i + 1}-${j}` })) }));
function makeRoutes(ctx) {
  const R = []; const on = (m, re, fn) => R.push({ m, re, fn });
  on('GET', /^\/api\/csrf$/, () => ({ headerName: 'X-XSRF-TOKEN', parameterName: '_csrf', token: 'tok123' }));
  on('GET', /^\/api\/public\/settings$/, () => ctx.settings || SETTINGS);
  on('GET', /^\/api\/public\/catalog$/, catalog);
  on('GET', /^\/api\/public\/gallery$/, () => ctx.noGallery ? [] : [build('GalleryView', { id: 1, category: 'Fabrication' }), build('GalleryView', { id: 2, featured: false, category: 'Interiors' })]);
  on('GET', /^\/api\/public\/services\/.+/, () => build('ServiceView'));
  on('POST', /^\/api\/public\/contact$/, () => ({ message: 'Thanks' }));
  on('GET', /^\/api\/auth\/me$/, () => ctx.me);
  on('POST', /^\/api\/auth\/login$/, () => ({ name: 'Sample', role: 'CUSTOMER', redirect: '/portal/index.html' }));
  on('POST', /^\/api\/auth\/register$/, () => ({ message: 'ok' }));
  on('POST', /^\/api\/customer\/enquiries$/, () => build('EnquiryDetail'));
  on('GET', /^\/api\/customer\/dashboard$/, () => build('CustomerDashboard'));
  on('GET', /^\/api\/customer\/enquiries$/, () => [build('EnquirySummary')]);
  on('GET', /^\/api\/customer\/enquiries\/\d+$/, () => build('EnquiryDetail', { projectId: null }));
  on('POST', /^\/api\/customer\/quotations\/\d+\/decision$/, () => build('QuotationView'));
  on('GET', /^\/api\/customer\/projects$/, () => [build('ProjectSummary')]);
  on('GET', /^\/api\/customer\/projects\/\d+$/, () => build('ProjectDetail'));
  on('GET', /^\/api\/account\/profile$/, () => build('UserView'));
  on('PUT', /^\/api\/account\/profile$/, () => build('UserView'));
  on('POST', /^\/api\/account\/password$/, () => null);
  on('GET', /^\/api\/admin\/dashboard$/, () => build('AdminDashboard', { unreadMessages: 2, recent: [build('ActivityView')] }));
  on('GET', /^\/api\/admin\/enquiries$/, () => page('EnquirySummary'));
  on('GET', /^\/api\/admin\/enquiries\/1$/, () => build('EnquiryDetail', { attachments: [build('AttachmentView')] }));
  on('GET', /^\/api\/admin\/enquiries\/2$/, () => build('EnquiryDetail', { id: 2, status: 'NEW', quotations: [], projectId: null }));
  on('PUT', /^\/api\/admin\/enquiries\/\d+$/, () => build('EnquiryDetail'));
  on('POST', /^\/api\/admin\/enquiries\/\d+\/quotations$/, () => build('QuotationView', { status: 'DRAFT' }));
  on('POST', /^\/api\/admin\/quotations\/\d+\/(send|revise|override)$/, () => build('QuotationView'));
  on('POST', /^\/api\/admin\/quotations\/\d+\/project$/, () => build('ProjectDetail'));
  on('GET', /^\/api\/admin\/projects$/, () => page('ProjectSummary'));
  on('GET', /^\/api\/admin\/projects\/\d+$/, () => build('ProjectDetail', { milestones: [build('MilestoneView')] }));
  on('PUT', /^\/api\/admin\/projects\/\d+$/, () => build('ProjectDetail'));
  on('POST', /^\/api\/admin\/projects\/\d+\/(updates|milestones)$/, () => build('ProjectDetail'));
  on('POST', /^\/api\/admin\/projects\/\d+\/milestones\/\d+\/toggle$/, () => build('ProjectDetail'));
  on('GET', /^\/api\/admin\/customers$/, () => page('UserView'));
  on('PUT', /^\/api\/admin\/customers\/\d+$/, () => build('UserView'));
  on('GET', /^\/api\/admin\/catalog$/, catalog);
  on('POST', /^\/api\/admin\/(categories|services)$/, () => ({}));
  on('GET', /^\/api\/admin\/gallery$/, () => [build('GalleryView')]);
  on('POST', /^\/api\/admin\/gallery$/, () => build('GalleryView'));
  on('GET', /^\/api\/admin\/messages$/, () => [build('MessageView')]);
  on('GET', /^\/api\/admin\/settings$/, () => SETTINGS);
  on('PUT', /^\/api\/admin\/settings$/, () => SETTINGS);
  on('GET', /^\/api\/admin\/activity$/, () => page('ActivityView'));
  return R;
}

// ---------- harness ----------
const failures = []; let checks = 0;
const ok = (c, msg) => { checks++; if (!c) { failures.push(msg); console.log('  FAIL: ' + msg); } };
const sleep = ms => new Promise(r => setTimeout(r, ms));
const ME = { anon: { authenticated: false }, customer: { authenticated: true, name: 'Asha Patil', email: 'customer@example.com', role: 'CUSTOMER' }, admin: { authenticated: true, name: 'Administrator', email: 'admin@test.local', role: 'ADMIN' } };

async function open(file, { me = 'anon', query = '', hash = '', scripts, settings, noGallery } = {}) {
  const ctx = { me: ME[me], settings, noGallery }, routes = makeRoutes(ctx), calls = [], errors = []; let inflight = 0;
  const vc = new VirtualConsole();
  vc.on('jsdomError', e => { if (!/Not implemented: (navigation|window\.scrollTo)/.test(e.message)) errors.push(e.message.split('\n')[0]); });
  vc.on('error', (...a) => errors.push('console.error: ' + a.join(' ').slice(0, 200)));
  const dom = new JSDOM(read(file), { url: `http://localhost:8080/${file}${query}${hash}`, runScripts: 'outside-only', pretendToBeVisual: true, virtualConsole: vc });
  const w = dom.window;
  w.scrollTo = () => {}; w.Element.prototype.scrollIntoView = () => {};   // not implemented by jsdom (real browsers have both)
  w.bootstrap = { Modal: { getOrCreateInstance: el => ({ show() { el.classList.add('show'); }, hide() { el.classList.remove('show'); el.dispatchEvent(new w.Event('hidden.bs.modal')); } }) } };
  w.fetch = async (url, opts = {}) => {
    inflight++; await sleep(2);
    try {
      const method = (opts.method || 'GET').toUpperCase(), p = String(url).split('?')[0];
      let body = opts.body; if (typeof body === 'string') { try { body = JSON.parse(body); } catch (e) { /* keep */ } } else if (body instanceof w.URLSearchParams) body = Object.fromEntries(body); else if (body instanceof w.FormData) body = { __formData: Array.from(body.keys()) };
      calls.push({ method, url: String(url), body, headers: opts.headers || {} });
      const r = routes.find(x => x.m === method && x.re.test(p));
      const res = (status, data) => ({ ok: status < 400, status, json: async () => data, text: async () => data === undefined || data === null ? '' : JSON.stringify(data) });
      if (!r) return res(404, { message: `No mock for ${method} ${url}` });
      return res(200, await r.fn());
    } finally { inflight--; }
  };
  for (const s of scripts) {
    w.eval(read(s));
    if (s === 'js/core.js') {   // a JSON field the UI reads but the DTO does not have arrives here as undefined (the helpers would hide it as '')
      for (const k of ['esc', 'money', 'fdate', 'fdt', 'label', 'pill']) { const orig = w.U[k]; w.U[k] = (...a) => { if (a[0] === undefined) errors.push(`U.${k}(undefined): the UI reads a field the DTO does not provide (${new Error().stack.split('\n')[2].trim().slice(0, 90)})`); return orig(...a); }; }
    }
  }
  w.document.dispatchEvent(new w.Event('DOMContentLoaded'));
  const settle = async () => { for (let i = 0; i < 60; i++) { await sleep(25); if (inflight === 0 && i > 2) { await sleep(25); if (inflight === 0) return; } } };
  await settle();
  return { w, d: w.document, calls, errors, settle, $: s => w.document.querySelector(s), $$: s => Array.from(w.document.querySelectorAll(s)), click: async el => { el.dispatchEvent(new w.MouseEvent('click', { bubbles: true, cancelable: true })); await settle(); }, type: async (el, v, ev = 'input') => { el.value = v; el.dispatchEvent(new w.Event(ev, { bubbles: true })); await sleep(220); await settle(); }, submit: async f => { f.dispatchEvent(new w.Event('submit', { bubbles: true, cancelable: true })); await settle(); } };
}
const JUNK = /\bundefined\b|\bNaN\b|\[object |\bnull\b/;
function clean(t, text, scope) { const m = text.match(JUNK); ok(!m, `${t}: ${scope || 'page'} shows "${m && m[0]}"`); }
function noErrors(t, p) { ok(p.errors.length === 0, `${t}: script errors -> ${p.errors.join(' | ')}`); }
const PUB = ['js/core.js', 'js/site.js'], PORTAL = ['js/core.js', 'js/app.js', 'portal/portal.js'], ADMIN = ['js/core.js', 'js/app.js', 'admin/admin.js'];

(async () => {
  // ----- public pages
  let p = await open('index.html', { scripts: PUB });
  ok(p.$$('#schedule .sched-row').length === 10, 'home: 10 service rows'); ok(p.$('#factCats').textContent === '10' && p.$('#factSvcs').textContent === '30', 'home: facts counted from catalog');
  ok(!p.$('#featuredSection').hidden && p.$$('#featuredGrid .g-item').length >= 1, 'home: featured projects shown when gallery has items');
  ok(!p.$('#teamSection').hidden && !p.$('#testiSection').hidden, 'home: team and testimonials appear when filled in');
  ok(p.$$('#site-header .nav-link').length >= 6 && /Sagar Arcade/.test(p.$('#site-footer').textContent), 'home: header links and footer address');
  ok(p.$$('#site-header .dropdown-menu .dropdown-item').length >= 11, 'home: services dropdown lists categories'); clean('home', p.d.body.textContent); noErrors('home', p);
  p = await open('index.html', { scripts: PUB, noGallery: true, settings: { ...SETTINGS, 'team.entries': '', 'testimonials.entries': '' } });
  ok(p.$('#featuredSection').hidden && p.$('#teamSection').hidden && p.$('#testiSection').hidden, 'home: empty sections stay hidden (no fake content)'); noErrors('home-empty', p);

  p = await open('about.html', { scripts: PUB }); ok(p.$$('#aboutCats li').length === 10, 'about: lists categories'); clean('about', p.d.body.textContent); noErrors('about', p);
  p = await open('services.html', { scripts: PUB, hash: '#cat-2' }); ok(p.$$('#svcList section').length === 10 && p.$$('#svcList .svc-chip').length === 30, 'services: 10 blocks, 30 chips');
  await p.type(p.$('#svcSearch'), 'service 3.2'); ok(p.$$('#svcList .svc-chip').length === 1, 'services: search filters'); await p.type(p.$('#svcSearch'), 'zzzz'); ok(!!p.$('#svcList .empty'), 'services: empty search state'); clean('services', p.d.body.textContent); noErrors('services', p);
  p = await open('service.html', { scripts: PUB, query: '?slug=waterproofing' }); ok(p.$('#svcTitle').textContent === 'Waterproofing' && /quote\.html\?service=/.test(p.$('#svcCta').href), 'service: detail + CTA'); clean('service', p.d.body.textContent); noErrors('service', p);
  p = await open('projects.html', { scripts: PUB }); ok(p.$$('#gGrid .g-item').length === 2 && p.$$('#gFilters button').length === 3, 'projects: grid + filters');
  await p.click(p.$('#gGrid .g-item')); ok(p.$('#lbTitle').textContent.length > 0 && p.$('#lightbox').classList.contains('show'), 'projects: lightbox opens'); clean('projects', p.d.body.textContent); noErrors('projects', p);
  p = await open('projects.html', { scripts: PUB, noGallery: true }); ok(!!p.$('#gGrid .empty'), 'projects: friendly empty state'); noErrors('projects-empty', p);
  p = await open('team.html', { scripts: PUB }); ok(p.$$('#teamList .t-card').length === 1, 'team: entries from settings'); noErrors('team', p);
  p = await open('team.html', { scripts: PUB, settings: { ...SETTINGS, 'team.entries': '' } }); ok(!p.$('#disciplines').hidden, 'team: falls back to disciplines'); noErrors('team-empty', p);
  p = await open('contact.html', { scripts: PUB }); ok(/Sagar Arcade/.test(p.$('#contactInfo').textContent) && !/Phone/.test(p.$('#contactInfo').textContent), 'contact: address shown, blank phone hidden');
  p.$('#cName').value = 'A'; p.$('#cEmail').value = 'a@b.co'; p.$('#cMsg').value = 'Hello there'; await p.submit(p.$('#contactForm'));
  const cc = p.calls.find(c => c.url === '/api/public/contact'); ok(cc && cc.body.name === 'A' && cc.headers['X-XSRF-TOKEN'] === 'tok123', 'contact: POST with CSRF header and fields'); noErrors('contact', p);
  p = await open('contact.html', { scripts: PUB, settings: { ...SETTINGS, 'company.phone': '+91 11111 22222', 'company.whatsapp': '911111122222', 'company.mapEmbedUrl': 'https://www.google.com/maps/embed?pb=x' } });
  ok(/\+91 11111/.test(p.$('#contactInfo').textContent) && !!p.$('#mapBox iframe') && !!p.d.querySelector('.wa-float'), 'contact: phone, map and WhatsApp appear once configured'); noErrors('contact-full', p);
  p = await open('quote.html', { scripts: PUB }); ok(/Sign in/.test(p.$('#quoteGate').textContent) && p.$('#quoteForm').hidden, 'quote: anonymous sees sign-in prompt'); noErrors('quote-anon', p);
  p = await open('quote.html', { scripts: PUB, me: 'customer', query: '?service=svc-1-2' }); ok(!p.$('#quoteForm').hidden && p.$$('#svcPicker details').length === 10, 'quote: customer sees form with 10 groups');
  ok(p.$$('.svc-cb:checked').length === 1 && p.$('.svc-cb:checked').dataset.slug === 'svc-1-2', 'quote: ?service= preselects');
  p.$('#qTitle').value = 'My job'; p.$('#qDesc').value = 'Details'; p.$('#qSite').value = 'Pune'; await p.submit(p.$('#quoteForm'));
  ok(p.calls.some(c => c.method === 'POST' && c.url === '/api/customer/enquiries' && c.body.__formData.includes('data')), 'quote: submits multipart with "data" part'); clean('quote', p.d.body.textContent); noErrors('quote', p);
  p = await open('login.html', { scripts: PUB }); p.$('#lEmail').value = 'x@y.co'; p.$('#lPass').value = 'Passw0rd1'; await p.submit(p.$('#loginForm'));
  const lc = p.calls.find(c => c.url === '/api/auth/login'); ok(lc && lc.body.email === 'x@y.co' && lc.body.password === 'Passw0rd1', 'login: posts form fields'); noErrors('login', p);
  p = await open('register.html', { scripts: PUB }); for (const [i, v] of [['#rName', 'Asha'], ['#rEmail', 'a@b.co'], ['#rPhone', '9999999999'], ['#rPass', 'Passw0rd1'], ['#rConf', 'different1']]) p.$(i).value = v;
  await p.submit(p.$('#registerForm')); ok(!p.calls.some(c => c.url === '/api/auth/register'), 'register: mismatched passwords are blocked client-side');
  p.$('#rConf').value = 'Passw0rd1'; await p.submit(p.$('#registerForm')); ok(p.calls.some(c => c.url === '/api/auth/register' && c.body.fullName === 'Asha'), 'register: posts when valid'); noErrors('register', p);
  for (const f of ['privacy.html', 'terms.html']) { p = await open(f, { scripts: PUB }); ok(p.$$('#site-header .nav-link').length >= 6 && /Chitrangan/.test(p.d.body.textContent), f + ': renders'); noErrors(f, p); }

  // ----- customer portal
  const portal = async h => open('portal/index.html', { scripts: PORTAL, me: 'customer', hash: h });
  p = await portal('#/'); ok(p.$$('#view .stat').length === 3 && !!p.$('#view .panel[style]'), 'portal overview: 3 stats + awaiting panel'); clean('portal/', p.$('#view').textContent, '#view'); noErrors('portal/', p);
  p = await portal('#/enquiries'); ok(p.$$('#view tbody tr').length === 1, 'portal enquiries: row'); noErrors('portal enquiries', p);
  p = await portal('#/enquiries/1'); ok(p.$$('.quote-box').length === 1 && p.$$('button[data-act]').length === 3, 'portal enquiry: quotation with 3 decision buttons'); clean('portal enquiry', p.$('#view').textContent, '#view');
  await p.click(p.$('button[data-act="ACCEPT"]')); await p.click(p.$('#cfmYes'));
  const dc = p.calls.find(c => c.url.endsWith('/decision')); ok(dc && dc.body.decision === 'ACCEPT' && dc.headers['X-XSRF-TOKEN'] === 'tok123', 'portal: ACCEPT posts decision with CSRF token');
  p = await portal('#/enquiries/1'); await p.click(p.$('button[data-act="REQUEST_REVISION"]')); await p.click(p.$('#cmtGo'));
  ok(!p.calls.some(c => c.url.endsWith('/decision')), 'portal: revision request without text is blocked');
  p.$('#cmt').value = 'Lower the rate'; await p.click(p.$('#cmtGo')); const rc = p.calls.find(c => c.url.endsWith('/decision')); ok(rc && rc.body.decision === 'REQUEST_REVISION' && rc.body.comment === 'Lower the rate', 'portal: revision request posts comment'); noErrors('portal enquiry', p);
  p = await portal('#/projects'); ok(p.$$('#view tbody tr').length === 1, 'portal projects: row'); noErrors('portal projects', p);
  p = await portal('#/projects/1'); ok(p.$$('.timeline li').length >= 1 && p.$$('.ms').length === 1, 'portal project: timeline + milestone'); clean('portal project', p.$('#view').textContent, '#view'); noErrors('portal project', p);
  p = await portal('#/profile'); await p.submit(p.$('#pf')); await p.submit(p.$('#pw')); ok(p.calls.some(c => c.method === 'PUT' && c.url === '/api/account/profile'), 'portal profile: saves'); noErrors('portal profile', p);

  // ----- admin console
  const admin = async h => open('admin/index.html', { scripts: ADMIN, me: 'admin', hash: h });
  p = await admin('#/'); ok(p.$$('#view .stat').length === 8 && !p.$('#msgBadge').hidden, 'admin dashboard: 8 stats + unread badge'); clean('admin/', p.$('#view').textContent, '#view'); noErrors('admin/', p);
  p = await admin('#/enquiries'); ok(p.$$('#list tbody tr').length === 1, 'admin enquiries: row'); await p.type(p.$('#fq'), 'abc'); ok(p.calls.some(c => /q=abc/.test(c.url)), 'admin enquiries: search is sent to server'); noErrors('admin enquiries', p);
  p = await admin('#/enquiries/1'); ok(p.$$('.quote-box').length === 1 && p.$$('button[data-act]').length === 2, 'admin enquiry: SENT quotation offers revise + override'); clean('admin enquiry', p.$('#view').textContent, '#view');
  await p.click(p.$('button[data-act="override"]')); ok(p.$('#appModal').classList.contains('show'), 'admin: override dialog opens');
  p.$('#ovr').value = 'Customer confirmed by phone'; await p.click(p.$('#ovGo')); const oc = p.calls.find(c => c.url.endsWith('/override')); ok(oc && oc.body.decision === 'ACCEPTED' && oc.body.reason === 'Customer confirmed by phone', 'admin: override posts decision and reason'); noErrors('admin enquiry', p);
  p = await admin('#/enquiries/2'); await p.click(p.$('button[data-act="create"]')); ok(!!p.$('#itemBody tr') && /Total \(preview\)/.test(p.$('#liveSum').textContent), 'admin: quotation builder opens with live total');
  p.$('.it-desc').value = 'Steel'; p.$('.it-qty').value = '10'; p.$('.it-rate').value = '100'; p.$('#qDisc').value = '100'; p.$('#qValid').value = '2099-01-01'; p.$('#appModalBody').dispatchEvent(new p.w.Event('input', { bubbles: true }));
  ok(/1,000\.00/.test(p.$('#liveSum').textContent), 'admin: live preview recalculates');
  await p.click(p.$('#addRow')); ok(p.$$('#itemBody tr').length === 2, 'admin: add line works'); await p.click(p.$('.it-del')); ok(p.$$('#itemBody tr').length === 1, 'admin: remove line works');
  await p.click(p.$('#qSave')); const qc = p.calls.find(c => c.method === 'POST' && /\/enquiries\/2\/quotations$/.test(c.url));
  ok(qc && qc.body.items.length === 1 && qc.body.items[0].costType === 'MATERIAL' && qc.body.discount === 100 && qc.body.validUntil === '2099-01-01', 'admin: builder posts items, charges and validity'); noErrors('admin builder', p);
  p = await admin('#/projects'); ok(p.$$('#list tbody tr').length === 1, 'admin projects: row'); noErrors('admin projects', p);
  p = await admin('#/projects/1'); clean('admin project', p.$('#view').textContent, '#view');
  p.$('#um').value = 'Slab cast'; p.$('#up').value = '55'; await p.submit(p.$('#uf')); const uc = p.calls.find(c => /\/updates$/.test(c.url)); ok(uc && uc.body.progressPercent === 55 && uc.body.visibleToCustomer === true, 'admin project: posts progress update');
  await p.click(p.$('input[data-ms]')); await p.settle(); ok(p.calls.some(c => /\/toggle$/.test(c.url)), 'admin project: milestone toggle'); noErrors('admin project', p);
  p = await admin('#/customers'); ok(p.$$('#list tbody tr').length === 1, 'admin customers: row'); await p.click(p.$('button[data-act="edit"]')); ok(p.$('#appModal').classList.contains('show') && !!p.$('#cf'), 'admin customers: edit dialog'); noErrors('admin customers', p);
  p = await admin('#/catalog'); ok(p.$$('#view .panel').length === 10, 'admin catalog: 10 categories'); await p.click(p.$('button[data-act="addSvc"]')); ok(!!p.$('#svcf'), 'admin catalog: add-service dialog'); clean('admin catalog', p.$('#view').textContent, '#view'); noErrors('admin catalog', p);
  p = await admin('#/gallery'); ok(p.$$('.g-card').length === 1, 'admin gallery: card'); await p.click(p.$('button[data-act="add"]')); ok(!!p.$('#gf'), 'admin gallery: add dialog'); noErrors('admin gallery', p);
  p = await admin('#/messages'); ok(p.$$('.msg-card').length === 1, 'admin messages: card'); noErrors('admin messages', p);
  p = await admin('#/settings'); await p.submit(p.$('#sf')); const sc = p.calls.find(c => c.method === 'PUT' && c.url === '/api/admin/settings'); ok(sc && 'company.address' in sc.body && 'team.entries' in sc.body, 'admin settings: saves all keys'); noErrors('admin settings', p);
  p = await admin('#/activity'); ok(p.$$('#list tbody tr').length === 1, 'admin activity: row'); noErrors('admin activity', p);

  console.log(`\n${checks} checks, ${failures.length} failed`); process.exit(failures.length ? 1 : 0);
})().catch(e => { console.error('HARNESS CRASH', e); process.exit(2); });
