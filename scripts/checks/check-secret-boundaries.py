"""Tracked-file prevention gate; prints filenames/line numbers, never matched values.

This supplements provider restrictions and role process boundaries; it is not a
replacement for scanning private local files, history, or provider key settings.
"""
import pathlib
import re
import subprocess
import sys

root = pathlib.Path(__file__).resolve().parents[2]
files = subprocess.check_output(["git", "ls-files", "-z"], cwd=root).decode().split("\0")
key = re.compile(rb"AI" + rb"za[0-9A-Za-z_-]{35}")
private_key = re.compile(rb"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----")
assignment = re.compile(r"^\s*(?:llm\.api\.key|smtp\.password|mail\.sender\.password)\s*[=:]\s*(.*?)\s*$", re.M)
failures = []
checked = 0
for name in filter(None, files):
    path = root / name
    if not path.is_file():
        continue
    data = path.read_bytes()
    checked += 1
    if key.search(data) or private_key.search(data):
        failures.append(name + ": possible provider/private key material")
    if path.suffix == ".properties":
        for match in assignment.finditer(data.decode("utf-8-sig")):
            value = match[1]
            if value and not value.startswith("YOUR_"):
                failures.append(name + ": literal secret property is forbidden")
    if path.name.startswith(".env") and path.name != ".env.example":
        failures.append(name + ": local environment file must not be tracked")
for failure in failures:
    print("FAIL", failure)
if failures:
    sys.exit(1)
print(f"PASS tracked secret boundary: {checked} files; no matched values printed")
