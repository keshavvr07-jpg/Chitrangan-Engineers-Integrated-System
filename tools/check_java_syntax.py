"""Parses every .java file with tree-sitter and reports syntax errors. Needs: pip install tree-sitter tree-sitter-java. Run: python tools/check_java_syntax.py src"""
import sys, pathlib
from tree_sitter import Language, Parser
import tree_sitter_java as tsj
parser = Parser(Language(tsj.language()))
def errors(node, out):
    if node.type == "ERROR" or node.is_missing:
        out.append(node)
    for c in node.children: errors(c, out)
root = pathlib.Path(sys.argv[1]); bad = 0; n = 0
for f in sorted(root.rglob("*.java")):
    src = f.read_bytes(); tree = parser.parse(src); errs = []; errors(tree.root_node, errs); n += 1
    if errs:
        bad += 1
        for e in errs[:3]:
            line = src.split(b"\n")[e.start_point[0]].decode(errors="replace").strip()[:150]
            print(f"  SYNTAX ERROR {f.relative_to(root)}:{e.start_point[0]+1}:{e.start_point[1]+1}  -> {line}")
print(f"{n} Java files parsed, {bad} with syntax errors")
