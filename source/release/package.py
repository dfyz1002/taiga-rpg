from pathlib import Path
import hashlib,json,os,subprocess,zipfile,tempfile,shutil
os.chdir(Path(__file__).resolve().parents[1])
b=Path(os.environ['LOCALAPPDATA'])/'TaigaBuild'
p=b/'output'
out=Path('Taiga-1.2.2.mrpack')
plan=[]
def job(src,dst):
 files={}
 plan.append(dict(src=src,out=dst,files=files))
 return files
knight='resourcepacks/Taiga Knights 1.21.1.zip'
src='input/Knights-original.zip'
files=job(src,knight)
files['pack.mcmeta']=[None,zipfile.ZipFile(p/knight).read('pack.mcmeta').decode()]
for x in zipfile.ZipFile(p/src).namelist():
 if not x.endswith('.png'):continue
 if '/equipment/humanoid' in x:
  layer='2' if 'leggings/' in x else '1'
  n=x.split('/')[-1][:-4].replace('_overlay','')
  files['assets/minecraft/textures/models/armor/'+n+'_layer_'+layer+('_overlay' if '_overlay' in x else '')+'.png']=[x]
 elif '/textures/item/' in x:files[x]=[x]
src='shaderpacks/ComplementaryReimagined_r5.3.zip'
shader='shaderpacks/Taiga-Veil-r5.3.zip'
files=job(src,shader)
for x in zipfile.ZipFile(p/src).namelist():
 files[x]=[x]
 if x.endswith('fog/mainFog.glsl'):
  a='fog *= altitudeFactor;'
  c='float fog = lViewPos * 0.075 * darknessFactor;'
  parts=[Path(n).read_text(encoding='utf8').split("b'''")[1].split("'''")[0] for n in ('Castles/mist.py','Veil/build.py')]
  files[x]+=[a,a+parts[0],c,parts[1]+c]
for pattern,needle,repl in [('MOTS*','bodyrot1','0'),('useless*.jar','NaN-','0-')]:
 f=next((p/'mods').glob(pattern))
 z=zipfile.ZipFile(f)
 for x in z.namelist():
  if x.startswith('assets/') and 'animation' in x and x.endswith('.json') and needle.encode() in z.read(x):
   job('mods/'+f.name,'resourcepacks/Taiga Fixes/'+x)[x]=[x,needle,repl]
tmp=Path(tempfile.mkdtemp(dir=b))
cp=str(b/'lib/*')
subprocess.run(['javac','-proc:none','-cp',cp,'-d',str(tmp),'release/Prepare.java'],check=True)
helper=tmp/'taiga-setup.jar'
with zipfile.ZipFile(helper,'w',8) as z:
 z.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='taiga_setup',version='1.0.0',name='Taiga Resources',environment='client',entrypoints=dict(preLaunch=['taiga.setup.Prepare']))))
 z.writestr('taiga-plan.json',json.dumps(plan))
 for f in tmp.rglob('*.class'):z.write(f,f.relative_to(tmp))
index=dict(formatVersion=1,game='minecraft',versionId='1.2.2',name='Taiga RPG',dependencies={'minecraft':'1.21.1','fabric-loader':'0.20.1'},files=[])
test=tmp/'instance'
for row in json.loads(Path('modrinth.lock.json').read_text()):
 path=row['path']
 data=(p/path).read_bytes()
 assert hashlib.sha512(data).hexdigest()==row['sha512'],path
 index['files'].append(dict(path=path,hashes=dict(sha1=hashlib.sha1(data).hexdigest(),sha512=row['sha512']),downloads=[row['url']],fileSize=len(data),env=dict(client='required',server='unsupported')))
 (test/path).parent.mkdir(parents=True,exist_ok=True)
 shutil.copy2(p/path,test/path)
with zipfile.ZipFile(out,'w',8) as z:
 z.writestr('modrinth.index.json',json.dumps(index,indent=2))
 z.write(helper,'overrides/mods/taiga-setup.jar')
 own=list((p/'mods').glob('taiga-*.jar'))
 assert len(own)==6
 for f in own+list(Path('defaults').rglob('*'))+list((p/'resourcepacks/Taiga Fixes/assets/fowlplay').rglob('*'))+[p/'resourcepacks/Taiga Fixes/pack.mcmeta']:
  if not f.is_file():continue
  name=f.relative_to('defaults' if f.is_relative_to('defaults') else p).as_posix()
  z.write(f,'overrides/'+name)
with zipfile.ZipFile(out) as z:
 assert z.testzip() is None
 for x in z.namelist():
  if x.startswith('overrides/'):
   f=test/x[10:];f.parent.mkdir(exist_ok=True,parents=True);f.write_bytes(z.read(x))
subprocess.run(['java','-cp',str(helper)+os.pathsep+cp,'taiga.setup.Prepare',str(test)],check=True)
for j in plan:
 name=j['out']
 if name.endswith('.zip'):
  a,d=[zipfile.ZipFile(v/name) for v in (test,p)]
  assert set(a.namelist())==set(d.namelist()) and all(a.read(x)==d.read(x) for x in a.namelist()),name
 else:assert json.loads((test/name).read_bytes())==json.loads((p/name).read_bytes())
print(test)
(b/'mrtest.txt').write_text(str(test))

