"""Static consistency checks between the JavaScript, the HTML and the Java controllers (no browser available offline)."""
import re, sys, pathlib
root = pathlib.Path(__file__).resolve().parent.parent
static = root / "src/main/resources/static"; java = root / "src/main/java"
problems = 0
def bad(msg):
    global problems; problems += 1; print("  PROBLEM:", msg)

# ---- 1. controller mappings -------------------------------------------------
maps = []   # (METHOD, regex)
for f in java.rglob("*Controller.java"):
    t = f.read_text(); base = ""
    m = re.search(r'@RequestMapping\("([^"]+)"\)', t)
    if m: base = m.group(1)
    for mm in re.finditer(r'@(Get|Post|Put|Delete)Mapping\(\s*(?:path\s*=\s*)?(?:"([^"]*)")?', t):
        path = base + (mm.group(2) or "")
        rx = "^" + re.sub(r"\{\w+\}", "[^/]+", path) + "$"
        maps.append((mm.group(1).upper(), re.compile(rx)))
# login/logout are handled by Spring Security, not a controller
maps += [("POST", re.compile("^/api/auth/login$")), ("POST", re.compile("^/api/auth/logout$"))]
print(f"{len(maps)} API mappings found in controllers")

def norm(u):
    u = re.sub(r"\$\{[^}]*\}", "1", u).split("?")[0]
    return u
for js in [static/"js/site.js", static/"js/core.js", static/"js/app.js", static/"portal/portal.js", static/"admin/admin.js"]:
    t = js.read_text()
    for m in re.finditer(r"api\(\s*(['`])(/api/[^'`]*)\1(?:\s*\+\s*[^,)]*)?\s*(?:,\s*\{([^}]*)\})?", t):
        url = norm(m.group(2)); opts = m.group(3) or ""
        if m.group(0).count("+") and url.endswith("/"): url += "1"          # '/api/x/' + id
        meth = re.search(r"method:\s*'(\w+)'", opts); meth = meth.group(1) if meth else "GET"
        if not any(mt == meth and rx.match(url) for mt, rx in maps):
            others = [mt for mt, rx in maps if rx.match(url)]
            bad(f"{js.name}: {meth} {url} has no matching controller mapping" + (f" (exists as {others})" if others else ""))
    # plain <a href> / fetch downloads
    for m in re.finditer(r'href="(/api/[^"]+)"', t):
        url = norm(m.group(1))
        if not any(mt == "GET" and rx.match(url) for mt, rx in maps): bad(f"{js.name}: link {url} has no GET mapping")

# ---- 2. element ids -----------------------------------------------------------
def html_ids(p): return set(re.findall(r'\bid="([^"$]+)"', p.read_text()))
def used_ids(t): return set(re.findall(r"""\$\(\s*['"]#([\w.-]+)['"]""", t)) | set(re.findall(r"getElementById\(['\"]([\w-]+)['\"]", t))
site = (static/"js/site.js").read_text()
pages_src = site.split("  async function boot")[0]
parts = re.split(r"^    (?:async )?(\w+)\(\) \{$", pages_src, flags=re.M)
file_for = {"home": "index"}
for i in range(1, len(parts), 2):
    name, body = parts[i], parts[i+1]
    ids = used_ids(body); page = static / f"{file_for.get(name, name)}.html"
    if not page.exists(): continue
    have = html_ids(page) | set(re.findall(r'\bid="([\w-]+)"', body))   # ids the function writes itself
    for x in sorted(ids - have): bad(f"site.js page '{name}' uses #{x} but {page.name} has no such id")
shared = used_ids(re.split(r"^  const pages", site, flags=re.M)[0])
allpub = set().union(*[html_ids(p) for p in static.glob("*.html")]) | set(re.findall(r'\bid="([\w-]+)"', site))
for x in sorted(shared - allpub): bad(f"site.js header/footer uses #{x} that exists nowhere")
for js, shell in [("portal/portal.js", "portal/index.html"), ("admin/admin.js", "admin/index.html")]:
    t = (static/js).read_text(); have = html_ids(static/shell) | set(re.findall(r'\bid="([\w-]+)"', t)) | set(re.findall(r'\bid="([\w-]+)"', (static/"js/app.js").read_text()))
    for x in sorted(used_ids(t) - have): bad(f"{js} uses #{x} but it is not in the shell or any template")
appjs = (static/"js/app.js").read_text()
own = set(re.findall(r'\bid="([\w-]+)"', appjs))
for x in sorted(used_ids(appjs) - html_ids(static/"portal/index.html") - own): bad(f"app.js uses #{x} missing from portal shell")
for x in sorted(used_ids(appjs) - html_ids(static/"admin/index.html") - own): bad(f"app.js uses #{x} missing from admin shell")

# ---- 3. dashboard routes vs links ----------------------------------------------
for js, shell in [("portal/portal.js", "portal/index.html"), ("admin/admin.js", "admin/index.html")]:
    t = (static/js).read_text()
    routes = [re.compile("^" + re.sub(r":\w+", "[^/]+", p) + "$") for p in re.findall(r"A\.route\('([^']+)'", t)]
    links = set(re.findall(r'(?:href|data-href)="#(/[^"?]*)"', t)) | set(re.findall(r'(?:href|data-href)="#(/[^"?]*)"', (static/shell).read_text())) | set(re.findall(r"goto\('#(/[^'?]*)'", t)) | set(re.findall(r"goto\(`#(/[^`?]*)`", t))
    for l in sorted(links):
        l2 = re.sub(r"\$\{[^}]*\}", "1", l)
        if l2.endswith("/") and l2 != "/": l2 += "1"
        if not any(r.match(l2) for r in routes): bad(f"{js}: link #{l} matches no A.route")
print("frontend references OK" if not problems else f"{problems} problem(s)")
sys.exit(1 if problems else 0)
