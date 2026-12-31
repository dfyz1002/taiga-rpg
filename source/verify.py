from common import *
import io,zipfile
ids=set(['minecraft','java','fabricloader'])
deps={}
def check(z):
 if 'fabric.mod.json' not in z.namelist():return
 m=json.loads(z.read('fabric.mod.json'))
 ids.add(m['id']);ids.update(m.get('provides',[]))
 deps[m['id']]=set(m.get('depends',{}))
 for j in m.get('jars',[]):check(zipfile.ZipFile(io.BytesIO(z.read(j['file']))))
for p in mods.glob('*.jar'):
 z=zipfile.ZipFile(p);check(z)
 if 'reptile' in p.name:
  for x in z.namelist():
   if x.endswith('.geo.json') and x.split('/')[-2]==x.split('/')[-1].split('.')[0]:
    b=json.loads(z.read(x))['minecraft:geometry'][0]['bones']
    print(x.split('/')[-2],len(b),sum(len(y.get('cubes',[])) for y in b))
   if 'dragon_spawns/wyvern/' in x and x.endswith('black.json'):print(z.read(x)[:350])
 if 'cosy' in p.name or 'fish_of' in p.name:
  en=json.loads(z.read(next(x for x in z.namelist() if x.endswith('lang/en_us.json'))))
  print([v for k,v in en.items() if k.startswith('entity.')][:18])
print('missing',[(k,v-ids) for k,v in deps.items() if v-ids])
assert not [(k,v-ids) for k,v in deps.items() if v-ids]
print(len(list(mods.glob('*.jar'))))
with zipfile.ZipFile(mods/'taiga-guide.jar') as guide:
 version=json.loads(guide.read('fabric.mod.json'))['version']
 pages=json.loads(guide.read('pages.json'))
 assert len(pages[0])==len(json.loads(guide.read('spells.json')))==28
 assert len([n for n in guide.namelist() if n.startswith('data/taiga/recipe/staff_')])==27
 assert len(pages)==7 and len(pages[6])==5
 assert {'taiga/Guide.class','taiga/Progress.class','taiga/Patrol.class','taiga/Looks.class'} <= set(guide.namelist())
 assert not {'taiga/Probe.class','taiga/BodyPose.class','taiga/HandPose.class','taiga/Guide$State.class'} & set(guide.namelist())
 for cl in ['North','Combat','Staffs','NorthernUI','Sanctuary','Sigil','Elements','mixin/CameraPose','mixin/HandPose','mixin/BodyPose']:
  assert 'taiga/'+cl+'.class' in guide.namelist(),cl
 for n in range(9):
  for t in range(3):
   name=f'staff_{n}_{t}'
   assert json.loads(guide.read(f'data/taiga/recipe/{name}.json'))['result']['id']=='taiga:'+name
   assert json.loads(guide.read(f'assets/taiga/models/item/{name}.json'))['elements']
with zipfile.ZipFile(mods/'taiga-frontier.jar') as structures:
 assert len([x for x in structures.namelist() if x.endswith('.nbt')])==8
assert {'taiga_castles','taiga_veil','coolrain','particlerain'} <= ids, ids
with zipfile.ZipFile(mods/'taiga-veil-1.0.jar') as veil:
 assert sum(x.endswith('.ogg') for x in veil.namelist())==4
assert (pack/'shaderpacks/Taiga-Veil-r5.3.zip').is_file()
archive=f'Taiga-1.2.1-mc1.21.1.zip'
with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED) as out:
 for d in ['mods','resourcepacks','shaderpacks','config']:
  for f in (pack/d).rglob('*'):
   if f.is_file():out.write(f,f.relative_to(pack))
 out.write(pack/'options.txt','options.txt')
with zipfile.ZipFile(archive) as release:
 assert release.testzip() is None
print(archive)
