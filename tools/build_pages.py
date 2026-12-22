"""Regenerates the 12 public pages from one template. Run: python tools/build_pages.py"""
import pathlib
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/static"
HEAD = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>@TITLE@</title>
<meta name="description" content="@DESC@">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<link rel="preconnect" href="https://fonts.googleapis.com"><link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700&family=Fraunces:opsz,wght@9..144,600;9..144,700&display=swap" rel="stylesheet">
<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
<link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
<link href="/css/base.css" rel="stylesheet"><link href="/css/site.css" rel="stylesheet">
</head>
<body data-page="@PAGE@">
<div id="site-header"></div>
<main>
@BODY@
</main>
<div id="site-footer"></div>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="/js/core.js"></script><script src="/js/site.js"></script>
</body>
</html>
"""
def head(title, sub, crumbs=""):
    return f'<section class="page-head"><div class="container">{crumbs}<h1>{title}</h1><p>{sub}</p></div></section>'
CTA = """<section class="cta"><div class="container"><div class="row align-items-center g-4"><div class="col-lg-8"><h2>Planning a project? Tell us what you need.</h2><p class="mb-1">Send an enquiry and we will come back with an itemised quotation you can approve online.</p><p class="mb-0 small" id="ctaAddress"></p></div><div class="col-lg-4 text-lg-end"><a class="btn btn-bronze btn-lg" href="/quote.html">Request a quotation</a></div></div></div></section>"""
PROCESS = """<div class="process"><div class="p-step"><h3>Enquire</h3><p>Choose the services you need and describe the site.</p></div><div class="p-step"><h3>Site review</h3><p>We review your requirement and visit the site if needed.</p></div><div class="p-step"><h3>Quotation</h3><p>You receive an itemised quotation with materials, labour and GST.</p></div><div class="p-step"><h3>Approve online</h3><p>Accept, reject or ask for a revision from your dashboard.</p></div><div class="p-step"><h3>Build and track</h3><p>Follow progress updates and milestones until handover.</p></div></div>"""
pages = {}

pages["index"] = ("Chitrangan Enterprises | Fabrication, construction and interiors in Pune", "Fabrication, civil construction, interior design, furniture and renovation in Pune since 2012. Request an itemised quotation online.", "home", """
<section class="hero"><div class="hero-bg"></div><div class="container"><div class="hero-grid">
 <div class="hero-copy"><span class="hero-since" id="heroSince">Serving Pune since 2012</span>
  <h1>Building better spaces, <em>together.</em></h1>
  <p class="lead">Fabrication, civil construction, interiors, furniture and renovation, planned, quoted and delivered by one team.</p>
  <div class="hero-actions"><a class="btn btn-bronze btn-lg" href="/quote.html">Request a quotation</a><a class="btn btn-line-light btn-lg" href="/services.html">Explore our services</a></div></div>
 <div class="hero-visual" aria-hidden="true"><div class="hero-arch"></div><div class="hero-dim"></div></div>
</div></div></section>
<section class="facts"><div class="container"><div class="facts-row">
 <div class="fact"><b id="factYear">&ndash;</b><span>Established</span></div>
 <div class="fact"><b id="factCats">&ndash;</b><span>Service categories</span></div>
 <div class="fact"><b id="factSvcs">&ndash;</b><span>Services we offer</span></div>
 <div class="fact"><b id="factPlace" style="font-size:1.4rem;padding-top:.5rem">Pune</b><span>Where to find us</span></div>
</div></div></section>
<section class="section"><div class="container split">
 <div class="arch-frame"><div class="arch" role="img" aria-label="Project photograph"></div></div>
 <div><span class="rule"></span><h2>One team from first drawing to final finish</h2>
  <p class="lead-p mt-3">Chitrangan Enterprises has been working across Pune since 2012. We bring fabrication, civil construction, interior design, furniture and woodwork, renovation and technical services together, so your project does not get passed between contractors.</p>
  <ul class="checks"><li>Itemised quotations you can review and approve online</li><li>A clear scope, materials and labour before any work begins</li><li>Progress updates you can follow from your own dashboard</li></ul>
  <a class="btn btn-line mt-4" href="/about.html">More about us</a></div>
</div></section>
<section class="section tint"><div class="container">
 <div class="section-head"><span class="rule"></span><h2>What we do</h2><p>Ten service areas, each priced by quotation after we understand your requirement.</p></div>
 <div id="schedule" class="schedule"></div>
 <div class="mt-4"><a class="btn btn-charcoal" href="/services.html">Browse every service</a></div>
</div></section>
<section class="section" id="featuredSection" hidden><div class="container">
 <div class="section-head"><span class="rule"></span><h2>Featured projects</h2><p>A selection of recent work.</p></div>
 <div class="g-grid" id="featuredGrid"></div><div class="mt-4"><a class="btn btn-line" href="/projects.html">View the full gallery</a></div>
</div></section>
<section class="section"><div class="container">
 <div class="section-head"><span class="rule"></span><h2>Why clients choose us</h2></div>
 <div class="why">
  <div><i class="bi bi-calendar-check"></i><h3>Working since 2012</h3><p>More than a decade of residential, commercial and industrial work in Pune.</p></div>
  <div><i class="bi bi-diagram-3"></i><h3>Everything under one roof</h3><p>Design, fabrication, civil work, carpentry and technical services handled by one team.</p></div>
  <div><i class="bi bi-receipt"></i><h3>Transparent quotations</h3><p>Materials, labour, transport, installation and GST shown line by line.</p></div>
  <div><i class="bi bi-graph-up-arrow"></i><h3>Track your project online</h3><p>Milestones and progress updates are posted to your dashboard as work moves forward.</p></div>
 </div></div></section>
<section class="section tint"><div class="container"><div class="section-head"><span class="rule"></span><h2>How a project works</h2></div>""" + PROCESS + """</div></section>
<section class="section" id="teamSection" hidden><div class="container"><div class="section-head"><span class="rule"></span><h2>Meet the team</h2></div><div class="t-grid" id="teamGrid"></div><div class="mt-4"><a class="btn btn-line" href="/team.html">Our team</a></div></div></section>
<section class="section tint" id="testiSection" hidden><div class="container"><div class="section-head"><span class="rule"></span><h2>What clients say</h2></div><div class="row g-4" id="testiGrid"></div></div></section>
""" + CTA)

pages["about"] = ("About us | Chitrangan Enterprises", "About Chitrangan Enterprises: fabrication, civil construction, interiors and renovation in Pune since 2012.", "about",
 head("About Chitrangan Enterprises", "Fabrication, construction and interiors in Pune, together under one roof.") + """
<section class="section"><div class="container split">
 <div class="arch-frame"><div class="arch" role="img" aria-label="Project photograph"></div></div>
 <div><span class="rule"></span><h2>Our story</h2>
 <p class="lead-p mt-3">Chitrangan Enterprises was established in <b id="aboutEst">2012</b> in Pune. What started with fabrication and construction work has grown to cover interiors, furniture and woodwork, renovation, property-related services and technical and utility work.</p>
 <p>Our office is on Fergusson College Road, Deccan Gymkhana, and we serve <span id="aboutLocations">Pune</span>. Every job starts the same way: we listen, we look at the site, and we put the scope and the price on paper before work begins.</p></div>
</div></section>
<section class="section tint"><div class="container"><div class="section-head"><span class="rule"></span><h2>Where we work</h2><p>Our service areas, each handled through the same quotation process.</p></div><ul class="checks" id="aboutCats"></ul></div></section>
<section class="section"><div class="container"><div class="section-head"><span class="rule"></span><h2>How we work</h2></div>""" + PROCESS + """</div></section>""" + CTA)

pages["services"] = ("Services | Chitrangan Enterprises", "Fabrication, civil construction, interior design, painting, furniture, technical services, architecture and property services.", "services",
 head("Our services", "Ten service areas. Select a service to see more, or request a quotation for what you need.") + """
<section class="section"><div class="container">
 <div class="row g-3 align-items-end mb-3"><div class="col-md-5"><label class="form-label" for="svcSearch">Search services</label><input id="svcSearch" class="form-control" type="search" placeholder="For example: waterproofing, kitchen, CCTV"></div></div>
 <nav class="cat-nav" id="catNav" aria-label="Service categories"></nav><div id="svcList"></div></div></section>""" + CTA)

pages["service"] = ("Service details | Chitrangan Enterprises", "Service details and quotation request.", "service",
 head('<span id="svcTitle">Service</span>', 'Priced by quotation after we understand your requirement.', '<div class="crumbs"><a href="/services.html">Services</a> / <span id="svcCat"></span> / <span id="svcCrumb"></span></div>') + """
<section class="section"><div class="container" id="svcBody"><div class="row g-5"><div class="col-lg-7"><span class="rule"></span><h2 class="h3">About this service</h2><p class="lead-p mt-3" id="svcDesc"></p>
 <ul class="checks"><li>Tell us what you need and where. Attach drawings or photos if you have them.</li><li>We review the requirement and visit the site if it helps.</li><li>You receive an itemised quotation with materials, labour and GST, and approve it online.</li></ul>
 <a class="btn btn-bronze btn-lg mt-4" id="svcCta" href="/quote.html">Request a quotation for this service</a></div>
 <div class="col-lg-5"><div class="panel-card"><h3 class="h5">More in this category</h3><div class="mt-3" id="svcRelated"></div></div></div></div></div></section>""")

pages["projects"] = ("Projects | Chitrangan Enterprises", "A gallery of projects by Chitrangan Enterprises.", "projects",
 head("Project gallery", "Selected work across fabrication, construction, interiors and more.") + """
<section class="section"><div class="container"><div class="g-filters" id="gFilters"></div><div class="g-grid" id="gGrid"><div class="loading-block" style="grid-column:1/-1"><span class="spinner-lite"></span>Loading projects&hellip;</div></div></div></section>
<div class="modal fade" id="lightbox" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-lg modal-dialog-centered"><div class="modal-content"><div class="modal-body p-0 lightbox"><img id="lbImg" alt=""></div><div class="modal-footer justify-content-between align-items-start"><div><b id="lbTitle"></b><div class="text-grey small" id="lbMeta"></div><p class="mb-0 mt-2" id="lbDesc"></p></div><button type="button" class="btn btn-soft btn-sm" data-bs-dismiss="modal">Close</button></div></div></div></div>""" + CTA)

pages["team"] = ("Our team | Chitrangan Enterprises", "The team and disciplines behind Chitrangan Enterprises projects.", "team",
 head("Our team", "The people and disciplines behind your project.") + """
<section class="section"><div class="container"><div class="t-grid" id="teamList"></div>
<div id="disciplines" hidden><div class="section-head"><span class="rule"></span><h2>How our team is organised</h2><p>Every project draws on the disciplines it needs.</p></div>
<div class="t-grid">
 <div class="t-card"><div class="avatar"><i class="bi bi-rulers"></i></div><h3>Design and planning</h3><p>Drawings, estimates and bills of quantities before work starts.</p></div>
 <div class="t-card"><div class="avatar"><i class="bi bi-bricks"></i></div><h3>Civil and structural</h3><p>Construction, RCC, waterproofing, flooring and repairs.</p></div>
 <div class="t-card"><div class="avatar"><i class="bi bi-hammer"></i></div><h3>Fabrication</h3><p>Sheds, partitions, windows and custom metal work.</p></div>
 <div class="t-card"><div class="avatar"><i class="bi bi-lamp"></i></div><h3>Interiors and carpentry</h3><p>Kitchens, ceilings, furniture, polishing and finishes.</p></div>
 <div class="t-card"><div class="avatar"><i class="bi bi-lightning-charge"></i></div><h3>Technical services</h3><p>Electrical, plumbing, CCTV, fire safety, solar and HVAC.</p></div>
</div></div></div></section>""" + CTA)

pages["contact"] = ("Contact us | Chitrangan Enterprises", "Contact Chitrangan Enterprises, Deccan Gymkhana, Pune.", "contact",
 head("Contact us", "Tell us about your project and we will get back to you.") + """
<section class="section"><div class="container"><div class="row g-5">
 <div class="col-lg-5"><span class="rule"></span><h2 class="h3 mb-3">Visit or write to us</h2><ul class="info-list" id="contactInfo"></ul><div class="mt-4" id="mapBox"></div></div>
 <div class="col-lg-7"><div class="panel-card"><h2 class="h4 mb-3">Send a message</h2>
 <form id="contactForm" novalidate><div class="row g-3">
  <div class="col-md-6"><label class="form-label" for="cName">Your name</label><input class="form-control" id="cName" name="name" required maxlength="100"></div>
  <div class="col-md-6"><label class="form-label" for="cEmail">Email</label><input class="form-control" id="cEmail" name="email" type="email" required maxlength="150"></div>
  <div class="col-12"><label class="form-label" for="cPhone">Phone (optional)</label><input class="form-control" id="cPhone" name="phone" maxlength="20"></div>
  <div class="col-12"><label class="form-label" for="cMsg">Message</label><textarea class="form-control" id="cMsg" name="message" rows="5" required maxlength="3000"></textarea></div>
  <div class="col-12"><button class="btn btn-bronze" type="submit">Send message</button> <span class="text-grey small ms-2">For a price, please use <a href="/quote.html">Request a quotation</a>.</span></div>
 </div></form></div></div></div></div></section>""")

pages["quote"] = ("Request a quotation | Chitrangan Enterprises", "Request an itemised quotation from Chitrangan Enterprises.", "quote",
 head("Request a quotation", "Choose the services you need and describe the site. We will reply with an itemised quotation.") + """
<section class="section"><div class="container" style="max-width:860px"><div id="quoteGate"><div class="loading-block"><span class="spinner-lite"></span>Loading&hellip;</div></div>
<form id="quoteForm" class="panel-card" hidden novalidate><div class="row g-4">
 <div class="col-12"><label class="form-label">1. Which services do you need?</label><div id="svcPicker"></div><div class="form-text">Only services we currently offer can be selected.</div></div>
 <div class="col-12"><label class="form-label" for="qTitle">2. Short title</label><input class="form-control" id="qTitle" name="title" required maxlength="150" placeholder="For example: 3 BHK renovation, Kothrud"></div>
 <div class="col-12"><label class="form-label" for="qDesc">What do you need done?</label><textarea class="form-control" id="qDesc" name="description" rows="5" required maxlength="3000" placeholder="Size, materials, timeline, anything that helps us quote accurately"></textarea></div>
 <div class="col-12"><label class="form-label" for="qSite">Site address</label><textarea class="form-control" id="qSite" name="siteAddress" rows="2" required maxlength="500"></textarea></div>
 <div class="col-md-5"><label class="form-label" for="qPrio">Priority</label><select class="form-select" id="qPrio" name="priority"><option value="NORMAL">Normal</option><option value="HIGH">High</option><option value="URGENT">Urgent</option><option value="LOW">Low</option></select></div>
 <div class="col-12"><label class="form-label" for="files">3. Reference files (optional)</label><input class="form-control" id="files" type="file" multiple accept=".jpg,.jpeg,.png,.webp,.pdf"><div class="form-text">Up to 3 files, 5 MB each. JPG, PNG, WEBP or PDF.</div></div>
 <div class="col-12"><button class="btn btn-bronze btn-lg" type="submit">Submit enquiry</button></div>
</div></form></div></section>""")

pages["login"] = ("Sign in | Chitrangan Enterprises", "Sign in to your Chitrangan Enterprises account.", "login",
 head("Sign in", "Customers and administrators sign in here.") + """
<section class="section"><div class="container"><div class="auth-wrap panel-card"><div id="loginNotice"></div>
<form id="loginForm" novalidate><div class="mb-3"><label class="form-label" for="lEmail">Email</label><input class="form-control" id="lEmail" name="email" type="email" required autocomplete="username"></div>
<div class="mb-3"><label class="form-label" for="lPass">Password</label><input class="form-control" id="lPass" name="password" type="password" required autocomplete="current-password"></div>
<button class="btn btn-bronze w-100" type="submit">Sign in</button></form>
<p class="text-center mt-3 mb-0 text-grey">New customer? <a href="/register.html">Create an account</a></p></div></div></section>""")

pages["register"] = ("Create an account | Chitrangan Enterprises", "Create a customer account to request quotations and track projects.", "register",
 head("Create your account", "Request quotations, approve them online and follow your project.") + """
<section class="section"><div class="container"><div class="auth-wrap panel-card">
<form id="registerForm" novalidate><div class="row g-3">
 <div class="col-12"><label class="form-label" for="rName">Full name</label><input class="form-control" id="rName" name="fullName" required maxlength="100" autocomplete="name"></div>
 <div class="col-12"><label class="form-label" for="rEmail">Email</label><input class="form-control" id="rEmail" name="email" type="email" required maxlength="150" autocomplete="email"></div>
 <div class="col-md-6"><label class="form-label" for="rPhone">Phone</label><input class="form-control" id="rPhone" name="phone" required maxlength="20" autocomplete="tel"></div>
 <div class="col-md-6"><label class="form-label" for="rCo">Company (optional)</label><input class="form-control" id="rCo" name="companyName" maxlength="150"></div>
 <div class="col-12"><label class="form-label" for="rPass">Password</label><input class="form-control" id="rPass" name="password" type="password" required minlength="8" autocomplete="new-password"><div class="form-text">At least 8 characters, with letters and numbers.</div></div>
 <div class="col-12"><label class="form-label" for="rConf">Confirm password</label><input class="form-control" id="rConf" name="confirm" type="password" required autocomplete="new-password"></div>
 <div class="col-12"><button class="btn btn-bronze w-100" type="submit">Create account</button></div>
</div></form><p class="text-center mt-3 mb-0 text-grey">Already registered? <a href="/login.html">Sign in</a></p></div></div></section>""")

pages["privacy"] = ("Privacy policy | Chitrangan Enterprises", "How Chitrangan Enterprises handles your personal information.", "privacy",
 head("Privacy policy", "Last updated: December 2026") + """
<section class="section"><div class="container prose">
<p>This policy explains what information Chitrangan Enterprises (&ldquo;we&rdquo;, &ldquo;us&rdquo;) collects through this website and how we use it.</p>
<h2>Information we collect</h2><p>When you register or send an enquiry we collect your name, email address, phone number, optional company name, site address, the details of your requirement, and any files you attach. When you use the contact form we collect the details you type into it.</p>
<h2>How we use it</h2><p>We use your information to reply to you, prepare quotations, carry out approved work, keep project records, and send you updates about your enquiry or project. We do not sell your information.</p>
<h2>Who can see it</h2><p>Your enquiries, quotations, files and projects are visible only to you and to our authorised staff. We may share limited details with suppliers or contractors only where needed to carry out your project.</p>
<h2>Files you upload</h2><p>Attachments are stored on our server and are not publicly accessible. Only you and our administrators can download them.</p>
<h2>Cookies and third-party content</h2><p>We use a session cookie to keep you signed in and a security cookie to protect forms. We do not use advertising cookies. Pages load fonts and styling from third-party content networks, which receive your IP address when they serve those files.</p>
<h2>Security</h2><p>Passwords are stored in hashed form and never in plain text. Access to administration areas is restricted by role.</p>
<h2>Keeping your information</h2><p>We keep quotation, project and payment records for as long as needed for business, tax and legal reasons.</p>
<h2>Your choices</h2><p>You can update your profile from your dashboard. To ask for a copy of your information, a correction, or deletion where the law allows, contact us using the details on our <a href="/contact.html">contact page</a>.</p>
</div></section>""")

pages["terms"] = ("Terms and conditions | Chitrangan Enterprises", "Terms and conditions for using the Chitrangan Enterprises website and services.", "terms",
 head("Terms and conditions", "Last updated: December 2026") + """
<section class="section"><div class="container prose">
<p>By using this website or requesting our services you agree to these terms.</p>
<h2>Quotations</h2><p>Our services are priced by quotation. A quotation lists materials, labour, transport, installation, other charges, discount and GST, and is valid until the date stated on it. An expired quotation cannot be accepted; we can issue a renewed revision.</p>
<h2>Approval and changes</h2><p>You can accept, reject or ask for changes to a quotation from your dashboard. If we revise a quotation, the revised version needs your approval again. Once you accept a quotation its amounts do not change; further changes in scope are agreed as a new quotation.</p>
<h2>Your account</h2><p>You are responsible for the accuracy of the information you give us and for keeping your password confidential.</p>
<h2>Payment</h2><p>Payment terms are stated in your quotation. Work and delivery timelines depend on site access, approvals and material availability.</p>
<h2>Site access</h2><p>You agree to provide safe access to the site and the information we reasonably need to carry out the work.</p>
<h2>Warranty and liability</h2><p>Any warranty applies as stated in the quotation. To the extent permitted by law, our liability is limited to the value of the work under the relevant quotation.</p>
<h2>Website content</h2><p>The content of this site is provided for general information. Images and descriptions are indicative and may not represent your exact project.</p>
<h2>Governing law</h2><p>These terms are governed by the laws of India. Disputes are subject to the jurisdiction of the courts at Pune.</p>
<h2>Contact</h2><p>Questions about these terms? Use our <a href="/contact.html">contact page</a>.</p>
</div></section>""")

for name, (title, desc, page, body) in pages.items():
    html = HEAD.replace("@TITLE@", title).replace("@DESC@", desc).replace("@PAGE@", page).replace("@BODY@", body.strip())
    (OUT / f"{name}.html").write_text(html, encoding="utf-8")
print(len(pages), "pages written")
