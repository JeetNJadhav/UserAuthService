"""Install both filters in sibling checkouts without replacing local changes."""
from pathlib import Path
import sys

here = Path(__file__).resolve().parent
root = Path(sys.argv[1]) if len(sys.argv) > 1 else here.parent.parent
todo = []
for src in (here / "downstream").glob("*/src/**/GatewayFilter.java"):
    rel = src.relative_to(here / "downstream")
    target = root / rel
    if not (root / rel.parts[0] / "pom.xml").is_file():
        sys.exit(f"Missing checkout at {root / rel.parts[0]}")
    if target.exists() and target.read_text() != src.read_text():
        sys.exit(f"Review existing filter before installing: {target}")
    todo.append((src, target))
if len(todo) != 2:
    sys.exit("Expected both downstream filters")
for src, target in todo:
    target.parent.mkdir(parents=True, exist_ok=True)
    if not target.exists():
        with target.open("x") as out:
            out.write(src.read_text())
    print(target)
