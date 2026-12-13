#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD
mkdir -p build/smoke/assets/indexes .deps/natives
exec 9>.deps/smoke.lock
flock -n 9 || { echo "Another smoke test is running" >&2; exit 1; }
python3 - <<'PY'
import json, hashlib, pathlib, subprocess, zipfile
deps = pathlib.Path('.deps')
for lib in json.loads((deps / 'vanilla.json').read_text())['libraries']:
    info = lib['downloads'].get('classifiers',{}).get('natives-linux')
    if not info: continue
    jar = deps / 'lib' / pathlib.Path(info['path']).name
    if not jar.is_file() or hashlib.sha1(jar.read_bytes()).hexdigest()!=info['sha1']:
        subprocess.run(['curl','-fsSL','--retry','3',info['url'],'-o',str(jar)],check=True)
        if hashlib.sha1(jar.read_bytes()).hexdigest()!=info['sha1']: raise ValueError(jar)
    with zipfile.ZipFile(jar) as z:
        for name in z.namelist():
            if name.endswith('.so'):
                target = deps/'natives'/pathlib.Path(name).name
                data = z.read(name)
                if not target.is_file() or target.read_bytes() != data:
                    tmp = target.with_suffix('.tmp')
                    tmp.write_bytes(data)
                    tmp.replace(target)
PY
if [[ ${1:-} == --natives-only ]]; then exit 0; fi
if [[ -n ${OPTIFINE_JAR:-} ]]; then
    export OPTIFINE_JAR="$(realpath "$OPTIFINE_JAR")"
    unzip -oq build/distributions/Reitsil-PCL2-OptiFine.zip -d build/smoke
else
    unzip -oq build/distributions/Reitsil-PCL2.zip -d build/smoke
fi
cd build/smoke
echo '{"objects":{}}' > assets/indexes/1.7.10.json
cp=$(python3 - <<'PY'
import json, pathlib, os
root=pathlib.Path('../../.deps')
profile=json.loads(pathlib.Path('versions/Reitsil/Reitsil.json').read_text())
base=json.loads((root/'vanilla.json').read_text())
assert profile['inheritsFrom']==profile['jar']==base['id']=='1.7.10'
assert profile['mainClass']=='net.minecraft.launchwrapper.Launch'
assert profile['minecraftArguments'].endswith('--tweakClass dev.qiyu.launch.Tweaker')
paths=[root/'client.jar']
child=set()
for lib in profile['libraries']:
    g,a,v=lib['name'].split(':')
    child.add((g,a))
    if g=='optifine':
        paths.append(pathlib.Path(os.environ['OPTIFINE_JAR']))
        continue
    paths.append(pathlib.Path('libraries')/g.replace('.','/')/a/v/(a+'-'+v+'.jar'))
for lib in base['libraries']:
    if tuple(lib['name'].split(':')[:2]) in child or 'artifact' not in lib['downloads']: continue
    if any(r.get('os',{}).get('name')=='osx' and r['action']=='allow' for r in lib.get('rules',[])): continue
    paths.append(root/'lib'/pathlib.Path(lib['downloads']['artifact']['path']).name)
for p in paths:
    if not p.is_file(): raise FileNotFoundError(p)
print(os.pathsep.join(str(p.resolve()) for p in paths))
PY
)
export ALSOFT_DRIVERS=null LP_NUM_THREADS=2 LIBGL_ALWAYS_SOFTWARE=true MESA_GL_VERSION_OVERRIDE=2.1
exec java -Xverify:all -Xmx768m -Djava.library.path="$root/.deps/natives" -cp "$cp" \
  net.minecraft.launchwrapper.Launch --username Tester --version Reitsil --gameDir "$PWD" \
  --assetsDir "$PWD/assets" --assetIndex 1.7.10 --uuid 00000000000000000000000000000001 \
  --accessToken QIYU_SENTINEL --userProperties '{}' --userType legacy --tweakClass dev.qiyu.launch.Tweaker
