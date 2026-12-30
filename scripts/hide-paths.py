"""Writes neutral text of the same length over this project's folder name in a program: hide-paths.py <file>"""
import sys
from pathlib import Path

here = Path(__file__).resolve().parent.parent
# The compiler may stand in another project's folder, which is linked to, and have been built there.
roots = {str(here), str((here / 'tools/llvm').resolve().parent.parent)}
file = Path(sys.argv[1])
data = file.read_bytes()
count = 0
for name in {n for r in roots for n in (r, r.replace('\\', '/'), r.replace('\\', '\\\\'))}:
    old = name.encode()
    count += data.count(old)
    data = data.replace(old, b'/' + b'b' * (len(old) - 1))
file.write_bytes(data)
print(f'{count} folder names replaced')
