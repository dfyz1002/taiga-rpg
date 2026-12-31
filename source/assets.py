from common import *
z=zipfile.ZipFile(pack/'input/Knights-original.zip')

with zipfile.ZipFile(pack/'resourcepacks'/'Taiga Knights 1.21.1.zip','w',zipfile.ZIP_DEFLATED) as out:
 out.writestr('pack.mcmeta',json.dumps({'pack':{'pack_format':34,'description':"Spryzeen's Knight Armor | Taiga 1.21.1"}}))
 for x in z.namelist():
  if not x.endswith('.png'):continue
  if '/equipment/humanoid' in x:
   layer='2' if 'leggings/' in x else '1'
   n=x.split('/')[-1][:-4].replace('_overlay','')
   dest='assets/minecraft/textures/models/armor/'+n+'_layer_'+layer+('_overlay' if '_overlay' in x else '')+'.png'
   out.writestr(dest,z.read(x))
  elif '/textures/item/' in x:out.writestr(x,z.read(x))
z.close()

v=zipfile.ZipFile(root/'versions/1.21.1/1.21.1.jar')
key='data/minecraft/worldgen/density_function/overworld/depth.json'
depth=json.loads(v.read(key))
offset=depth['argument2']
bonus={'type':'minecraft:clamp','min':0.0,'max':0.125,'input':{'type':'minecraft:mul','argument1':0.24,'argument2':{'type':'minecraft:add','argument1':offset,'argument2':0.32}}}
depth['argument2']={'type':'minecraft:add','argument1':offset,'argument2':bonus}
with zipfile.ZipFile(mods/'taiga-highlands-1.0.jar','w') as out:
 out.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='taiga_highlands',version='1.0.0',name='Taiga Highlands',environment='*',depends={'minecraft':'1.21.1'})))
 out.writestr(key,json.dumps(depth))

fix=pack/'resourcepacks'/'Taiga Fixes'
fix.mkdir(exist_ok=True)
(fix/'pack.mcmeta').write_text(json.dumps({'pack':{'pack_format':34,'description':'Taiga | GeckoLib & Fowl Play 1.21.1'}}))
for pattern,needle,repl in [('MOTS*','bodyrot1','0'),('useless*.jar','NaN-','0-')]:
 z=zipfile.ZipFile(next(mods.glob(pattern)))
 for x in z.namelist():
  if x.startswith('assets/') and 'animation' in x and x.endswith('.json') and needle.encode() in z.read(x):
   f=fix/x;f.parent.mkdir(exist_ok=True,parents=True)
   f.write_bytes(z.read(x).replace(needle.encode(),repl.encode()))
   parsed=json.loads(f.read_bytes())
   if needle=='bodyrot1':
    parsed['animations'].pop('testing',None)
    f.write_text(json.dumps(parsed))
folder=fix/'assets/fowlplay'
for k,d in [('blockstates/bird_feeder',{'variants':{'':{'model':'minecraft:block/composter'}}}),('models/item/bird_feeder',{'parent':'minecraft:block/composter'})]:
 f=folder/(k+'.json');f.parent.mkdir(exist_ok=True,parents=True);f.write_text(json.dumps(d))
