"""Stable spell indices, crafting data and voxel staff models."""
import json, struct, zlib
schools = ['Огонь','Лёд','Молния','Природа','Тьма','Свет','Глубины']
# name | school | mode | mana | cooldown ticks | range | radius | power | unlock | hint | effect
rows = """Искра|0|ray|20|22|22|0|5|blaze_powder|Доступна сразу|Поджигает цель на 3 с.
Ледяной шип|1|ray|25|32|22|0|4|snowball|Снежок|Замедляет на 5 с. По мокрой цели сковывает.
Громовой разряд|2|ray|32|38|24|0|8|amethyst_shard|Осколок аметиста|Мгновенный удар без огня.
Тёплый свет|5|heal|35|55|0|0|6|golden_apple|Золотое яблоко|Возвращает три сердца. Целитель усиливает эффект.
Зов глубин|6|dive|40|80|0|0|0|myths_of_the_sea:kraken_tentacle|Щупальце кракена или сердце моря|Дыхание и ночное зрение на 30 с и дольше.
Жизненный ток|4|ray|55|65|22|0|13|myths_of_the_sea:leviathan_heart|Сердце левиафана или яблоко из руин|Вытягивает жизнь и лечит заклинателя.
Огненный шар|0|bolt|26|30|26|3|7|fire_charge|Огненный заряд|Взрывается без разрушения блоков.
Огненный круг|0|ring|38|54|0|5|7|magma_block|Магмовый блок|Поджигает противников вокруг.
Метеор|0|charge|56|100|26|5|14|blaze_rod|Огненный стержень|Огненное ядро взрывается при столкновении.
Ледяное копьё|1|charge|32|42|32|1|12|packed_ice|Плотный лёд|Быстрое копьё с осколками. Заряд усиливает урон.
Морозная волна|1|ring|33|50|0|6|5|ice|Лёд|Отбрасывает и замедляет врагов.
Метель|1|stream|10|40|0|7|3|blue_ice|Синий лёд|До пяти волн холода, мана за каждую.
Цепная молния|2|ray|36|45|24|0|7|lightning_rod|Громоотвод|Соединяет до трёх врагов. Вода удлиняет цепь.
Грозовой удар|2|charge|44|68|30|4|11|copper_block|Медный блок|Рассыпается электрическими дугами в месте удара.
Шаровая молния|2|trap|30|46|14|4|9|redstone_block|Блок красного камня|Оставляет электрическую ловушку на 8 с.
Опутывание|3|trap|23|44|14|4|3|vine|Лианы|Ловушка из корней останавливает врагов.
Живой щит|3|guard|31|120|0|0|1|oak_sapling|Саженец дуба|Сопротивление урону и регенерация.
Дыхание леса|3|stream|9|60|0|6|2|moss_block|Блок мха|Лечение и волны шипов. Расход за импульс.
Похищение жизни|4|stream|12|44|0|5|4|soul_sand|Песок душ|Лечит при попадании, до пяти волн.
Теневой шаг|4|step|24|55|14|0|5|ender_pearl|Жемчуг Эндера|Удар из-за спины, если место свободно.
Печать смерти|4|trap|35|65|16|4|8|soul_lantern|Фонарь душ|Ослабляет врагов в зоне ловушки.
Световой барьер|5|guard|38|150|0|0|2|glowstone|Светокамень|Даёт четыре временных сердца и сопротивление.
Очищение|5|clean|28|80|0|5|5|honey_bottle|Бутылочка мёда|Снимает яд, иссушение и слабость. Бьёт врагов рядом.
Возрождение|5|revive|72|600|0|0|12|golden_carrot|Золотая морковь|Лечит и даёт регенерацию. Ниже трёх сердец лечение сильнее.
Водяная сфера|6|bolt|18|20|26|2|4|water_bucket|Ведро воды|Смачивает цели для холода и молний.
Водоворот|6|ring|34|54|0|7|6|kelp|Ламинария|Стягивает врагов и отмечает их водой.
Ярость глубин|6|charge|52|90|28|5|12|prismarine_shard|Осколок призмарина|Волна давления. В воде магия глубин сильнее.
Поток огня|0|stream|9|34|0|6|4|campfire|Костёр|Пять волн пламени при удержании. Цена за волну."""
spells=[]
for line in rows.splitlines():
 name,school,mode,mp,cd,r,radius,p,item,hint,effect=line.split('|')
 if ':' not in item:item='minecraft:'+item
 spells.append(dict(name=name,school=int(school),mode=mode,cost=int(mp),cd=int(cd),range=int(r),radius=int(radius),power=int(p),item=item,hint=hint,effect=effect))
staves=[
 ('ученика','flint','99cfee','Расход маны ниже на 10%'),
 ('из аметиста','amethyst_shard','d499ff','+4 маны в секунду'),
 ('вечной мерзлоты','packed_ice','66edff','Усиливает лёд и продлевает замедление'),
 ('пепла','fire_charge','ff6128','Усиливает огонь и радиус взрыва'),
 ('грозы','lightning_rod','ffdf54','Разряды перескакивают на соседей'),
 ('древнего леса','moss_block','80f798','Усиливает лечение и природу'),
 ('затмения','crying_obsidian','ab68fa','Усиливает тьму и высасывает жизнь'),
 ('глубин','prismarine_shard','1daae8','Усиливает глубины и сокращает откат в воде'),
 ('северного сияния','nether_star','50ffdf','Усиливает все школы и возвращает ману при попадании')]
def texture(color):
 def chunk(k,data):
  return struct.pack('>I',len(data))+k+data+struct.pack('>I',zlib.crc32(k+data))
 raw=bytearray()
 for y in range(16):
  raw.append(0)
  for x in range(16):
   rgb=bytes.fromhex(['513534','eeb961',color,'ddffff'][x//4])
   raw.extend(min(255,int(c*(.72+((x*5+y*7+x*y)%11)*.043))) for c in rgb)
 return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',16,16,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')
def staff_assets(out,put):
 lang={}
 for n,(name,ingredient,color,hint) in enumerate(staves):
  tex=f'item/wand_{n}'
  out.writestr('assets/taiga/textures/'+tex+'.png',texture(color))
  for tier in range(3):
   key=f'staff_{n}_{tier}'
   lang['item.taiga.'+key]='Посох '+name+['',' • Ветер',' • Утёс'][tier]
   parts=[]
   def box(x,y,z,w,h,d,t):
    faces={f:dict(texture='#rod',uv=[4*t,0,4*t+4,16]) for f in ('up','down','north','south','east','west')}
    parts.append({'from':[x,y,z],'to':[x+w,y+h,z+d],'faces':faces,'shade':t<2})
   box(7,-7,7,2,19,2,0)
   for y in (-7,3,7,11):box(6.7,y,6.7,2.6,1,2.6,1)
   for s in (-1,1):
    for j in range(3+n%3):
     a=2+(j if n//3==0 else abs(2-j) if n//3==1 else j%2)
     box(7.5+s*a,12+j,7,1,1.5,2,1 if j%2==0 else 0)
    if tier:box(7+s*(3+tier),14,7,2,2+tier,2,2)
   box(6.5,13,6.5,3,3+n%2,3,2)
   box(7.5,14,6,1,1.5,4,3)
   box(7,16+n%2,7,2,1+tier,2,2)
   if tier:box(6.5,-7,6.5,3,2*tier,3,2)
   display={'gui':dict(rotation=[0,25,-35],translation=[0,1,0],scale=[.61]*3),'ground':dict(scale=[.4]*3)}
   for side in ('left','right'):
    display['firstperson_'+side+'hand']=dict(rotation=[0,0,-12],translation=[1,1,-1],scale=[.72]*3)
    display['thirdperson_'+side+'hand']=dict(rotation=[0,0,0],translation=[0,2,1],scale=[.94]*3)
   put('assets/taiga/models/item/'+key,dict(textures=dict(rod='taiga:'+tex,particle='taiga:'+tex),elements=parts,display=display))
   inputs=['minecraft:'+ingredient,'minecraft:stick','minecraft:stick'] if not tier else [f'taiga:staff_{n}_0','minecraft:amethyst_shard','minecraft:feather' if tier==1 else 'minecraft:obsidian']
   put('data/taiga/recipe/'+key,dict(type='minecraft:crafting_shapeless',category='equipment',ingredients=[{'item':i} for i in inputs],result={'id':'taiga:'+key,'count':1}))
 return lang
