from common import *
import shutil,hashlib
test=build/'test'
test.mkdir(exist_ok=True)
def checked(f,path):
 if path.exists() and hashlib.sha1(path.read_bytes()).hexdigest()==f['sha1']:return
 path.parent.mkdir(parents=True,exist_ok=True)
 data=get(f['url']);assert hashlib.sha1(data).hexdigest()==f['sha1'];path.write_bytes(data)
meta=json.loads((root/'versions/1.21.1/1.21.1.json').read_bytes())
jobs=[]
for m in meta['libraries']:
 a=m['downloads']['artifact']
 if 'natives-' in a['path'] and not a['path'].endswith('natives-windows.jar'):continue
 jobs.append((a,lib/a['path'].split('/')[-1]))
for k,h in json.loads((root/'assets/indexes/17.json').read_bytes())['objects'].items():
 sha=h['hash'];r=sha[:2]+'/'+sha
 if k.endswith('.ogg'):continue
 jobs.append((dict(url='https://resources.download.minecraft.net/'+r,sha1=sha),root/'assets/objects'/r))
with concurrent.futures.ThreadPoolExecutor(6) as pool:list(pool.map(lambda j:checked(*j),jobs))
print('checked',len(jobs))
