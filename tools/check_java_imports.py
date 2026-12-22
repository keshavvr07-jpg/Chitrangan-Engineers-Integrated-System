"""Every capitalised identifier used as a type must be imported, same-package, nested in the same file, java.lang, or covered by a reviewed wildcard."""
import re, sys, pathlib
root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "src")
files = list(root.rglob("*.java"))
pkg_classes, nested = {}, {}
for f in files:
    t = f.read_text(); pkg = re.search(r"^package ([\w.]+);", t, re.M).group(1)
    pkg_classes.setdefault(pkg, set()).add(f.stem)
    nested[f.stem] = set(re.findall(r"(?:record|enum|class|interface)\s+(\w+)", t))
JAVA_LANG = set("Object String Integer Long Boolean Double Math System Override RuntimeException Exception IllegalStateException StringBuilder Deprecated Character Byte Iterable Runnable SuppressWarnings FunctionalInterface Comparable Number Throwable Void Enum Record Class InterruptedException Thread Float Short IllegalArgumentException UnsupportedOperationException Process".split())
EXT = {
 "jakarta.persistence": "Entity Table Column Id GeneratedValue GenerationType ManyToOne OneToMany ManyToMany JoinColumn JoinTable FetchType CascadeType Enumerated EnumType MappedSuperclass Index OrderBy",
 "jakarta.validation.constraints": "NotBlank NotNull NotEmpty Size Email Pattern Min Max Positive PositiveOrZero Digits DecimalMin DecimalMax",
 "java.util": "List ArrayList Map HashMap LinkedHashMap LinkedHashSet Set Locale UUID Deque ArrayDeque Optional Collection",
 "java.lang.annotation": "Documented Target ElementType Retention RetentionPolicy",
 "org.springframework.web.bind.annotation": "RestController RequestMapping GetMapping PostMapping PutMapping DeleteMapping RequestBody RequestParam PathVariable ResponseStatus RequestPart ExceptionHandler RestControllerAdvice",
}
EXT = {k: set(v.split()) for k, v in EXT.items()}
bad = 0
for f in sorted(files):
    t = f.read_text(); pkg = re.search(r"^package ([\w.]+);", t, re.M).group(1)
    known = set(JAVA_LANG) | pkg_classes[pkg] | nested[f.stem]
    for m in re.finditer(r"^import (static )?([\w.]+)(\.\*)?;", t, re.M):
        name, wild = m.group(2), m.group(3)
        if wild:
            if name in EXT: known |= EXT[name]
            elif name in pkg_classes: known |= pkg_classes[name]
            else:
                last = name.split(".")[-1]
                if last in nested: known |= nested[last]
                else: print(f"  ?? unreviewed wildcard in {f.name}: {name}.*"); bad += 1
        else: known.add(name.split(".")[-1])
    code = re.sub(r"//[^\n]*|/\*.*?\*/|\"(?:\\.|[^\"\\])*\"", "", re.sub(r"^(package|import) .*$", "", t, flags=re.M), flags=re.S)
    used = set(re.findall(r"(?<![\w.])([A-Z][A-Za-z0-9]*)\b", code))
    missing = sorted(u for u in used if u not in known and not (len(u) <= 2 and u.isupper()) and not u.isupper())
    if missing: bad += 1; print(f"  {f.name}: not imported/resolved -> {missing}")
print("imports OK" if not bad else f"{bad} file(s) need review")
