from common import *
z=zipfile.ZipFile(next(mods.glob('craftsmans*.jar')))
weapons={
'shortbow':('Короткий лук',[' S','/T',' S']),
'longbow':('Длинный лук',['I/T','/ T','I/T']),
'shot_crossbow':('Дробовой арбалет',['I I',' X ',' S ']),
'repeater_crossbow':('Многозарядный арбалет',[' I ','IXI',' R ']),
'burst_arbalest':('Залповая арбалеста',[' I ','GXP',' I '])}
items=dict(S='stick',T='string',I='iron_ingot',X='crossbow',R='redstone',G='gold_ingot',P='repeater')
items['/']='stick'
with zipfile.ZipFile(mods/'taiga-armory-1.0.jar','w') as out:
 out.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='taiga_armory',version='1.0.0',name='Taiga Armory',environment='*',depends={'minecraft':'1.21.1','craftsman_bows':'*'})))
 out.writestr('assets/craftsman_bows/lang/ru_ru.json',json.dumps({'item.craftsman_bows.'+k:v[0] for k,v in weapons.items()}))
 for k,(label,pat) in weapons.items():
  recipe=json.loads(z.read('data/craftsman_bows/recipe/'+k+'.json'))
  recipe['key']={s:{'item':'minecraft:'+items[s]} for s in set(''.join(pat))-{' '}}
  recipe['pattern']=pat
  assert recipe['result']['id']=='craftsman_bows:'+k
  out.writestr('data/taiga_armory/recipe/'+k+'.json',json.dumps(recipe))
print(json.loads(z.read('fabric.mod.json'))['id'])
