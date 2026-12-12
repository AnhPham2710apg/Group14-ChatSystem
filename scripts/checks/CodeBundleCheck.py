import hashlib
import re
import sys
import zipfile
from io import BytesIO
from pathlib import Path, PurePosixPath


root = Path(sys.argv[1])
with zipfile.ZipFile(sys.argv[2]) as archive:
    entries = archive.namelist()
    assert len(entries) == len(set(entries)) and all("\\" not in name for name in entries)
    print(f"ZIP: {len(entries)} unique entries with / paths")
manifest = (root / "SHA256SUMS.txt").read_bytes()
assert b"\r" not in manifest, "SHA256SUMS.txt must use LF line endings"
assertions = manifest.decode("utf-8").splitlines()
expected = {}
for line in assertions:
    digest, name = line.split("  ", 1)
    assert re.fullmatch("[a-f0-9]{64}", digest) and "\\" not in name and name not in expected, name
    expected[name] = digest
files = {file.relative_to(root).as_posix(): file for file in root.rglob("*") if file.is_file()}
del files["SHA256SUMS.txt"]
missing = expected.keys() - files.keys()
extra = files.keys() - expected.keys()
wrong = {name for name in expected.keys() & files.keys()
         if hashlib.sha256(files[name].read_bytes()).hexdigest() != expected[name]}
print(f"SHA256SUMS.txt: {len(expected)} entries, {len(wrong)} wrong, {len(missing)} missing, {len(extra)} extra")
assert not (wrong or missing or extra), (wrong, missing, extra)

required = {"README-RUN.md", "src/pom.xml", "src/README.md", "release/config.properties",
            "script/01_create_database_postgres.sql", "script/02_dummy_data_postgres.sql",
            "script/psql-native.ps1", "script/v2-db.ps1", "script/checks/v2-schema-check.sql",
            "script/checks/release-migration-check.sql"}
required.update(f"release/Chat{role}.jar" for role in ("Server", "User", "Admin"))
required.update(f"release/run-{role}.bat" for role in ("server", "user", "admin"))
assert required <= files.keys(), required - files.keys()
migrations = sorted(name for name in files if name.startswith("script/v2-migrations/"))
assert [Path(name).name[:3] for name in migrations] == [f"{n:03d}" for n in range(1, 8)], migrations
print("Release: 3 role JARs, config.properties, 3 launchers present")
print("Database: 01, 02, migrations 001-007, PowerShell helpers and both SQL checks present")

dev = {
    f"{location}/certs/{name}"
    for location in ("src", "release")
    for name in ("client-truststore.p12", "server-keystore.p12")
}
dev_digests = {"client-truststore.p12": "8bf94386da5d1d57e2ed9b2f4c1a77c75717d322a6e173c1d4d0ae5515511bcb",
               "server-keystore.p12": "8b739a5bd766abf626ca4be7182f72b4288c76e90a16c78892fd02a2e607939c"}
credential_name = re.compile(r"^\.env|\.([pj](12|ks|fx)|pem|key|dpapi)$|^server-secrets(?:\..*)?\.json$", re.I)
token = re.compile(rb"(?:AIza[A-Za-z0-9_-]{35}|sk-(?:ant-|proj-)?[A-Za-z0-9_-]{20,}|"
                   rb"ghp_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{20,}|AKIA[0-9A-Z]{16}|"
                   rb"xox[baprs]-[A-Za-z0-9-]{10,}|[0-9]{8,10}:AA[A-Za-z0-9_-]{33}|"
                   rb"-----BEGIN [A-Z ]*PRIVATE KEY-----)")
password = re.compile(rb"^[ \t]*([\w.-]*(?:password|secret|api[._-]?key))[ \t]*[=:][ \t]*(.*)$", re.I | re.M)
generator = files["src/scripts/gen-dev-certs.ps1"].read_bytes()
config_examples = {"src/config.properties", "src/release/config.properties", "release/config.properties"}
sample_values = {b"db.password": b"postgres"}
for config_key, parameter in (("server.tls.keystore.password", "KeystorePassword"),
                              ("client.tls.truststore.password", "TruststorePassword")):
    default = re.search(rb"\$" + parameter.encode() + rb"\s*=\s*'([^']+)'", generator)
    assert default, parameter
    sample_values[config_key.encode()] = default[1]
findings = []
jar_entries = 0


def scan(name, data):
    leaf = PurePosixPath(name).name
    if credential_name.search(leaf):
        if name not in dev or hashlib.sha256(data).hexdigest() != dev_digests[leaf]:
            findings.append((name, "unexpected credential file"))
    if token.search(data):
        findings.append((name, "potential token/private key"))
    if leaf.endswith(".properties"):
        for key, value in password.findall(data):
            value = value.strip()
            sample = name in config_examples and value == sample_values.get(key)
            if value and not sample and not value.startswith(b"YOUR_"):
                findings.append((name, f"literal property {key.decode()}"))


for name, file in files.items():
    data = file.read_bytes()
    scan(name, data)
    if file.suffix == ".jar":
        with zipfile.ZipFile(BytesIO(data)) as jar:
            for entry in jar.infolist():
                if not entry.is_dir():
                    scan(f"{name}!/{entry.filename}", jar.read(entry))
                    jar_entries += 1
print(f"Secret scan: {len(files)} files, {jar_entries} JAR entries, {len(findings)} findings")
for name in sorted(dev):
    print(f"Allowed dev PKCS#12: {name}")
assert not findings, findings
