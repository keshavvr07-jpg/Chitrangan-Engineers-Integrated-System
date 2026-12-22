import sys, pathlib
SHELL = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>@TITLE@</title>
<meta name="robots" content="noindex">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700&family=Fraunces:opsz,wght@9..144,600;9..144,700&display=swap" rel="stylesheet">
<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
<link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
<link href="/css/base.css" rel="stylesheet"><link href="/css/site.css" rel="stylesheet"><link href="/css/app.css" rel="stylesheet">
</head>
<body class="app">
<div class="app-shell">
<aside class="sidebar" id="sidebar">
 <a class="brand" href="/index.html"><svg viewBox="0 0 64 64" aria-hidden="true"><rect width="64" height="64" fill="#1E3243"/><path d="M10 34 32 14l22 20" fill="none" stroke="#C88450" stroke-width="5"/><path d="M18 32v20h28V32" fill="none" stroke="#FAF8F5" stroke-width="4"/><rect x="28" y="38" width="8" height="14" fill="#C88450"/></svg><span><b>Chitrangan Enterprises</b><small>@SUB@</small></span></a>
 <nav class="side-nav">
@NAV@
 </nav>
 <div class="side-foot"><b id="userName"></b><span id="userEmail" class="d-block mb-2 text-break"></span><a href="#" id="signOut"><i class="bi bi-box-arrow-right"></i> Sign out</a></div>
</aside>
<div class="app-main">
 <header class="topbar"><button class="btn btn-soft btn-sm d-lg-none" id="menuBtn" type="button" aria-label="Open menu"><i class="bi bi-list"></i></button><h1 id="pageTitle">Loading</h1></header>
 <div class="content" id="view"></div>
</div>
<div class="scrim" id="scrim"></div>
</div>
<div class="modal fade" id="appModal" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-dialog-centered" id="appModalDialog"><div class="modal-content"><div class="modal-header"><h2 class="modal-title h5" id="appModalTitle"></h2><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button></div><div class="modal-body" id="appModalBody"></div><div class="modal-footer" id="appModalFooter"></div></div></div></div>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="/js/core.js"></script><script src="/js/app.js"></script><script src="@SCRIPT@"></script>
</body>
</html>
"""
def nav(items):
    out = []
    for it in items:
        if it == "-": out.append(' <div class="side-label">More</div>')
        else:
            href, icon, text = it
            out.append(f' <a href="{href}"><i class="bi {icon}"></i>{text}</a>')
    return "\n".join(out)
root = pathlib.Path(sys.argv[1])
portal = nav([("#/", "bi-grid-1x2", "Overview"), ("#/enquiries", "bi-inbox", "My enquiries"), ("#/projects", "bi-building", "My projects"), ("#/profile", "bi-person", "Profile and password"), "-", ("/quote.html", "bi-plus-circle", "New enquiry"), ("/index.html", "bi-box-arrow-up-right", "Visit website")])
admin = nav([("#/", "bi-grid-1x2", "Dashboard"), ("#/enquiries", "bi-inbox", "Enquiries"), ("#/projects", "bi-building", "Projects"), ("#/customers", "bi-people", "Customers"), ("#/catalog", "bi-tools", "Services"), ("#/gallery", "bi-images", "Gallery"), ("#/messages", 'bi-chat-left-text', 'Messages <span class="badge-n" id="msgBadge" hidden></span>'), ("#/settings", "bi-gear", "Company settings"), ("#/activity", "bi-clock-history", "Activity log"), "-", ("/index.html", "bi-box-arrow-up-right", "Visit website")])
(root / "portal/index.html").write_text(SHELL.replace("@TITLE@", "My dashboard | Chitrangan Enterprises").replace("@SUB@", "Customer portal").replace("@NAV@", portal).replace("@SCRIPT@", "/portal/portal.js"), encoding="utf-8")
(root / "admin/index.html").write_text(SHELL.replace("@TITLE@", "Admin | Chitrangan Enterprises").replace("@SUB@", "Admin console").replace("@NAV@", admin).replace("@SCRIPT@", "/admin/admin.js"), encoding="utf-8")
print("shells written")
