"""More compile-style checks that need no libraries: (1) unqualified method calls must be declared or statically imported,
(2) `new SomeRecord(...)` argument counts must match the record, (3) no two controller methods map the same HTTP method + path."""
import re, sys, pathlib
root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "src"); files = list(root.rglob("*.java")); problems = 0
def bad(m):
    global problems; problems += 1; print("  PROBLEM:", m)
def strip(t): return re.sub(r"//[^\n]*|/\*.*?\*/|\"(?:\\.|[^\"\\])*\"", '""', t, flags=re.S)
texts = {f: f.read_text() for f in files}
KWPREV = set("new return throw else case assert instanceof in".split())
def decls(s):
    out = set()
    for m in re.finditer(r"([\w>\]])\s+(\w+)\s*\(", s):   # "Type name(" = declaration; "return name(" / "new Name(" excluded
        prev = re.search(r"(\w+)\s+\w+\s*\($", s[max(0, m.start() - 40):m.end()])
        if not (prev and prev.group(1) in KWPREV): out.add(m.group(2))
    for m in re.finditer(r"record\s+\w+\s*(?:<[^>]*>)?\s*\(([^{;]*)\)\s*(?:implements [\w<>, ]+)?\s*\{", s, re.S):
        for c in re.split(r",(?![^<]*>)", m.group(1)):
            q = re.sub(r"@\w+(\([^)]*\))?", "", c).split()
            if q: out.add(q[-1])
    return out
stripped = {f: strip(t) for f, t in texts.items()}
by_class = {f.stem: f for f in files}
own_decl = {f: decls(s) for f, s in stripped.items()}
def visible(f):
    names = set(own_decl[f]); cur = f; seen = set()
    while cur and cur not in seen:                      # include project superclasses (e.g. IntegrationTestBase)
        seen.add(cur); m = re.search(r"class\s+\w+\s+extends\s+(\w+)", stripped[cur])
        cur = by_class.get(m.group(1)) if m else None
        if cur: names |= own_decl[cur]
    return names
KW = set("if for while switch catch return new throw super this synchronized try else do case assert sizeof".split())
for f, t in texts.items():
    s = stripped[f]; static_names = set(re.findall(r"import static [\w.]+\.(\w+);", t)); vis = visible(f) | static_names
    for w in re.findall(r"import static ([\w.]+)\.\*;", t): print("  note: static wildcard import in", f.name, w)
    for m in re.finditer(r"(?<![\w.])([a-z]\w*)\s*\(", s):
        n = m.group(1)
        if n in KW or n in vis: continue
        bad(f"{f.name}:{s[:m.start()].count(chr(10)) + 1}: unqualified call {n}(...) is not declared in this class/superclass or statically imported")
# record arity
recs = {}
for t in texts.values():
    for m in re.finditer(r"record\s+(\w+)\s*(?:<[^>]*>)?\s*\(([^{;]*?)\)\s*(?:implements [\w<>, ]+)?\s*\{", strip(t), re.S):
        d = 0; n = 1 if m.group(2).strip() else 0
        for ch in m.group(2):
            d += ch in "<(" ; d -= ch in ">)"
            if ch == "," and d == 0: n += 1
        recs[m.group(1)] = n
def args(s, i):   # s[i] == '(' -> list of top-level args
    d = 0; cur = ""; out = []
    for ch in s[i:]:
        if ch in "([{<" and not (ch == "<" and False): d += 1
        if ch in ")]}>" : d -= 1
        if d == 0: break
        if ch == "," and d == 1: out.append(cur); cur = ""; continue
        if d >= 1 and not (d == 1 and ch == "("): cur += ch
    out.append(cur); return [a for a in out if a.strip()]
for f, t in texts.items():
    s = strip(t)
    for m in re.finditer(r"new\s+(\w+)\s*(?:<[^>]*>)?\s*\(", s):
        if m.group(1) in recs:
            a = args(s, m.end() - 1)
            if len(a) != recs[m.group(1)]: bad(f"{f.name}: new {m.group(1)}(...) has {len(a)} args, record declares {recs[m.group(1)]}")
# duplicate mappings
seen = {}
for f in (root / "main").rglob("*Controller.java"):
    t = f.read_text(); base = (re.search(r'@RequestMapping\("([^"]+)"\)', t) or [None, ""])[1]
    for mm in re.finditer(r'@(Get|Post|Put|Delete)Mapping\(\s*(?:path\s*=\s*)?(?:"([^"]*)")?', t):
        k = (mm.group(1), re.sub(r"\{\w+\}", "{}", base + (mm.group(2) or "")))
        if k in seen: bad(f"duplicate mapping {k} in {f.name} and {seen[k]}")
        seen[k] = f.name
print(f"{len(recs)} records, {len(seen)} controller mappings checked")
print("extra checks OK" if not problems else f"{problems} problem(s)")
sys.exit(1 if problems else 0)
