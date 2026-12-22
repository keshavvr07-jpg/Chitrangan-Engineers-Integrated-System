"""Poor man's compile check (no JDK libraries available offline): every `.method(` call in the project must be
either declared in the project (incl. record components / repository interfaces) or on a reviewed library allow-list."""
import re, sys, pathlib
root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "src")
files = list(root.rglob("*.java"))
text = {f: f.read_text() for f in files}
declared = set()
for t in text.values():
    for m in re.finditer(r"(?:public|protected|private|static|default|abstract|final|\s)\s*(?:<[^>]+>\s*)?[\w<>\[\],.? ]+?\s+(\w+)\s*\([^;{)]*\)\s*(?:throws [\w, .]+)?\s*[;{]", t): declared.add(m.group(1))
    for m in re.finditer(r"record\s+\w+\s*(?:<[^>]*>)?\s*\(([^)]*(?:\([^)]*\)[^)]*)*)\)", t, re.S):
        for comp in re.split(r",(?![^<]*>)", m.group(1)):
            parts = comp.strip().split()
            if parts: declared.add(parts[-1])
    for m in re.finditer(r"\b(?:find|exists|count)\w+\(", t): declared.add(m.group(0)[:-1])
inherited = {"save","saveAndFlush","findById","findAll","findAllById","delete","count","existsById","flush","deleteById"}
lib = set("""get put add addAll stream map filter toList forEach collect joining orElse orElseThrow orElseGet findFirst distinct
size isEmpty isBlank trim toLowerCase replace replaceAll matches startsWith endsWith substring length charAt split contains equals
of ofNullable now plusDays isBefore isAfter getYear format valueOf name toString nextInt append toUpperCase hashCode
setScale multiply divide add subtract signum compareTo negate computeIfAbsent putIfAbsent getOrDefault keySet values entrySet getKey getValue containsKey
getMessage getMostSpecificCause getBindingResult getFieldErrors getDefaultMessage getField putIfAbsent iterator next
build http csrf authorizeHttpRequests requestMatchers permitAll hasRole authenticated denyAll anyRequest formLogin logout exceptionHandling addFilterBefore
loginPage loginProcessingUrl usernameParameter passwordParameter successHandler failureHandler logoutUrl invalidateHttpSession deleteCookies logoutSuccessHandler
authenticationEntryPoint accessDeniedHandler csrfTokenRepository csrfTokenRequestHandler withHttpOnlyFalse sendRedirect getRequestURI setStatus setContentType setCharacterEncoding
getWriter write writeValue getName getRemoteAddr getMethod doFilter computeIfAbsent peekFirst pollFirst addLast currentTimeMillis
withUsername password roles disabled isAuthenticated encode matches
addResourceHandler addResourceLocations toUri createDirectories copy getInputStream readNBytes getOriginalFilename getSize isRegularFile deleteIfExists normalize resolve toAbsolutePath get startsWith
randomUUID getFile
status body ok contentType header filename attachment parseMediaType
equal and or like lower join in asc desc by where
run println getBytes
join root getContentAsString readTree asLong asText
""".split())
calls = {}
for f, t in text.items():
    code = re.sub(r"//[^\n]*|/\*.*?\*/|\"(?:\\.|[^\"\\])*\"", "", t, flags=re.S)
    for m in re.finditer(r"\.\s*(\w+)\s*\(", code):
        n = m.group(1)
        if n not in declared and n not in inherited and n not in lib: calls.setdefault(n, set()).add(f.name)
for n in sorted(calls): print(f"UNRESOLVED  .{n}(   in {', '.join(sorted(calls[n]))}")
print(f"{len(calls)} unresolved call names")
