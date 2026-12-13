"""Run after pcl, installer/build.sh and installer/test.sh."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(__file__).resolve().parents[1]
dist = root / "build/distributions"
spec = (root / 'pcl/Reitsil.json').read_bytes()
profile = json.loads(spec)
version = profile["libraries"][0]["name"].split(":")[-1]
name = 'Reitsil-' + version
program = dist / 'Reitsil-Setup.exe'
payload = dist / 'Reitsil-PCL2.zip'
entry = 'versions/Reitsil/Reitsil.json'
exe = program.read_bytes()

def check(condition, message):
    if not condition:
        raise ValueError(message)

def verify(archive):
    with ZipFile(archive) as z:
        check(not z.testzip() and len(set(z.namelist())) == len(z.namelist()), archive)
        for path in z.namelist():
            check(not path.startswith('/') and '..' not in path.split('/'), path)
    print(hashlib.sha256(archive.read_bytes()).hexdigest(), archive.name)

for archive in (payload, dist / 'Reitsil-PCL2-OptiFine.zip'):
    verify(archive)
    with ZipFile(archive) as z:
        if archive == payload:
            check(z.read(entry) == spec, 'Template changed since pcl')
        else:
            check(z.read(entry) in exe, 'Rebuild installer for new E7 template')
        check(z.read('libraries/dev/qiyu/Reitsil/' + version + '/' + name + '.jar') ==
              (root / 'build/libs' / (name + '.jar')).read_bytes(), 'Client mismatch')
check(exe[:2] == b'MZ' and payload.read_bytes() in exe, 'Stale or missing installer payload')
check(hashlib.sha256(payload.read_bytes()).hexdigest().upper().encode() in exe, 'Incorrect embedded digest')
help_text = (root / 'installer/安装说明.txt').read_text(encoding='utf-8').replace('\n', '\r\n')
setup_zip = dist / (name + '.zip')
with ZipFile(setup_zip, 'w', ZIP_DEFLATED) as z:
    z.write(program, program.name)
    z.writestr('安装说明.txt', help_text.encode('utf-8-sig'))
verify(setup_zip)
with ZipFile(setup_zip) as z:
    check(z.read(program.name) == exe, 'Windows binary changed')
sources = ['.gitignore','README.md','项目结构.md','build.gradle','settings.gradle',
           'gradle.properties','gradlew','gradlew.bat','package.sh','package.bat']
for folder in ['src','gradle','installer','pcl','tools']:
    sources.extend(p.relative_to(root).as_posix() for p in (root / folder).rglob('*')
                   if p.is_file() and not p.is_symlink() and p.suffix in
                   {'.md','.txt','.java','.h','.c','.png','.frag','.dll','.sh','.jar',
                    '.properties','.json','.cs','.lock','.py'})
src_zip = dist / (name + '-source.zip')
with ZipFile(src_zip, 'w', ZIP_DEFLATED) as z:
    for rel in sorted(sources):
        z.write(root / rel, name + '/' + rel)
verify(src_zip)
