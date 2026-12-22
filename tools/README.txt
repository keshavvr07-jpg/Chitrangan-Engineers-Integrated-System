Optional offline check scripts used while Phase 1 was written without a Java compiler. They are NOT part of the application.
None of them replaces `mvnw.cmd clean test`; they catch typing mistakes before you spend time on a build.

  python tools/check_java_syntax.py src        syntax of every .java file          (pip install tree-sitter tree-sitter-java)
  python tools/check_java_imports.py src/main  every type is imported or resolvable (also run on src/test)
  python tools/check_java_refs.py src          every .method( call exists somewhere in the project or is a reviewed library name
  python tools/check_java_extra.py src         unqualified calls, record constructor argument counts, duplicate URL mappings
  python tools/check_frontend_refs.py          JS API calls vs controller URLs, element ids vs HTML, dashboard links vs routes
  cd tools && npm install && node ui_smoke_test.js
                                               loads all 14 pages + their scripts in jsdom against a mock API generated from dto/Views.java
  python tools/build_pages.py                  regenerates the 12 public pages from one template
  python tools/build_app_shells.py src/main/resources/static   regenerates portal/index.html and admin/index.html
