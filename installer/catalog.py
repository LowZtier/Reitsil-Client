"""Build a fixed, verifiable Windows download list from Mojang metadata."""
import json, hashlib, pathlib
def load(name, sha):
    data=pathlib.Path(name).read_bytes()
    assert hashlib.sha1(data).hexdigest()==sha
    return json.loads(data)
def add(path,meta):
    url=meta['url'].replace('://launcher.mojang.com/', '://piston-data.mojang.com/').replace('://launchermeta.mojang.com/', '://piston-meta.mojang.com/')
    assert url.startswith('https://') and '..' not in path and len(meta['sha1'])==40
    print(path,meta['sha1'],url,sep='\t')
sha='ed5d8789ed29872ea2ef1c348302b0c55e3f3468'
d=load('.deps/vanilla.json',sha)
prefix='versions/1.7.10/1.7.10'
add(prefix+'.jar',d['downloads']['client'])
index=d['assetIndex']
add('assets/indexes/1.7.10.json',index)
log=d['logging']['client']['file']
add('assets/log_configs/'+log['id'],log)
for l in d['libraries']:
    dl=l['downloads']
    if 'artifact' in dl:
        art=dl['artifact']
        add('libraries/'+art['path'],art)
    for name,art in dl.get('classifiers',{}).items():
        if 'windows' in name: add('libraries/'+art['path'],art)
seen=set()
for obj in load('installer/assets.json',index['sha1'])['objects'].values():
    h=obj['hash']
    if h in seen: continue
    seen.add(h)
    sub=h[:2]+'/'+h
    add('assets/objects/'+sub,dict(sha1=h,url='https://resources.download.minecraft.net/'+sub))
add(prefix+'.json',dict(sha1=sha,url='https://piston-meta.mojang.com/v1/packages/'+sha+'/1.7.10.json'))
