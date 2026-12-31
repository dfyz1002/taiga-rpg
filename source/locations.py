from common import *
import sys,math,random,io,gzip,struct,zlib
build=pathlib.Path(os.environ['LOCALAPPDATA'])/'TaigaBuild'
sys.path.insert(0,str(build/'nbt'))
from nbtlib import File,Compound as C,Int as I,Byte as B,Double as D,String as S,List as L,Float as F
def vec(*a):return L[I](a)
def point(*a):return L[D](a)
def enc(x):return json.dumps(x,ensure_ascii=False,separators=(',',':'))
rand=random.Random(826)
out=zipfile.ZipFile(build/'locations.jar','w',zipfile.ZIP_DEFLATED)
def write(path,d):out.writestr(path+'.json',enc(d))
write('fabric.mod',dict(schemaVersion=1,id='taiga_frontier',version='1.2.0',name='Taiga Frontier',depends={'minecraft':'1.21.1'}))
def make(name,biomes,spacing,salt):
 sites=['witch_spire','rune_altar','ice_chapel','hidden_archive','deep_vault']
 site=sites.index(name) if name in sites else -1
 mine=name=='iron_hollow'
 troll=name=='troll_den'
 R=32 if mine else 10
 blocks={};entities=[];palette=[];states={}
 def setb(x,y,z,block,**props):
  key=(block,tuple(props.items()))
  if key not in states:
   states[key]=len(palette);state=C(Name=S('minecraft:'+block))
   if props:state['Properties']=C({k:S(v) for k,v in props.items()})
   palette.append(state)
  blocks[x,y,z]=C(pos=vec(x+R,y,z+R),state=I(states[key]))
 def box(x,y,z,X,Y,Z,b,**kw):
  for i in range(x,X+1):
   for j in range(y,Y+1):
    for k in range(z,Z+1):setb(i,j,k,b,**kw)
 def loot(x,y,z,table):
  setb(x,y,z,'barrel',facing='up')
  blocks[x,y,z]['nbt']=C(id=S('minecraft:barrel'),LootTable=S('minecraft:chests/'+table))
 def mob(x,y,z,kind,scout=False):
  scale,hp,dmg,label,weapon={'orc':(1.09,22,4,'Орк','stone_axe'),'goblin':(.78,14,2,'Гоблин','wooden_sword'),'troll':(1.86,48,8,'Тролль','stone_axe')}[kind]
  attr=L[C]([C(id=S('minecraft:generic.'+k),base=D(n)) for k,n in [('scale',scale),('max_health',hp),('attack_damage',dmg),('follow_range',18)]])
  tags=[kind]+(['taiga_scout'] if scout else [])
  pos=point(x+R+.5,y,z+R+.5)
  def gear(b):return C(id=S('minecraft:'+b),count=I(1))
  data=C(id=S('minecraft:husk'),Pos=pos,Rotation=L[F]([0,0]),Tags=L[S](tags),CustomName=S(enc({'text':label+(' • дозорный' if scout else ' • хранитель')})),PersistenceRequired=B(1),Health=F(hp),attributes=attr,HandItems=L[C]([gear(weapon),C()]),ArmorItems=L[C]([C(),C(),gear('leather_chestplate'),C()]))
  entities.append(C(pos=pos,blockPos=vec(x+R,y,z+R),nbt=data))
 rock=['stone']*6+['andesite','cobblestone','tuff']
 if site>=0:
  stone=['stone_bricks','mossy_stone_bricks','packed_ice','dark_oak_planks','deepslate_bricks'][site]
  trim=['polished_andesite','mossy_cobblestone','blue_ice','bookshelf','chiseled_deepslate'][site]
  box(-5,0,-5,5,0,5,stone)
  box(-4,1,-4,4,6,4,'air')
  for x in (-4,4):
   for z in (-4,4):
    box(x,1,z,x,[13,4,6,6,6][site],z,trim)
    setb(x,[14,5,7,7,7][site],z,'soul_lantern')
  if site in (0,3,4):
   h=12 if site==0 else 5
   for y in range(1,h+1):
    for i in range(-4,5):
     for x,z in [(i,-4),(i,4),(-4,i),(4,i)]:
      if z==4 and abs(x)<2 and y<=3:continue
      if site==0 and (y%4==2 and i==0 or y>=10 and rand.random()<.25):continue
      setb(x,y,z,trim if site==3 and y<5 else stone)
   box(-4,h+1,-4,4,h+1,4,stone)
   if site==0:
    for y in [4,8]:
     box(-3,y,-3,3,y,3,'spruce_planks')
     setb(3,y,-2,'air')
     loot(0,y+1,-2,'stronghold_library')
    for y in range(1,10):setb(3,y,-2,'ladder',facing='west')
   if site==4:
    # Vertical shaft joins the buried chamber to a surface cairn.
    box(-1,1,3,1,20,6,'air')
    box(-1,1,7,1,20,7,trim)
    for y in range(1,21):setb(0,y,6,'ladder',facing='north')
    setb(0,21,7,'soul_lantern')
  if site==2:
   for x in [-3,-2,2,3]:
    for z in [-3,0,3]:box(x,1,z,x,7-abs(x),z,stone)
   for z in range(-3,4):box(-1,5,z,1,5,z,'snow_block')
  if site==1:
   for x,z in [(0,3),(3,0),(-3,0),(0,-3)]:setb(x,1,z,'chiseled_stone_bricks')
  setb(0,1,0,'lodestone')
  setb(0,0,1,'chiseled_stone_bricks')
  setb(0,1,-3,'sea_lantern')
  scroll=['blaze_rod','amethyst_shard','blue_ice','heart_of_the_sea','enchanted_golden_apple'][site]
  setb(-2,1,-2,'barrel',facing='up')
  parchment=C(id=S('minecraft:paper'),count=I(1),Slot=B(0),components=C({
   'minecraft:custom_name':S(enc({'text':'Свиток Севера • '+['Метеор','Шаровая молния','Метель','Зов глубин','Жизненный ток'][site],'color':'aqua'})),
   'minecraft:custom_data':C(north_spell=I([8,14,11,4,5][site]))}))
  blocks[-2,1,-2]['nbt']=C(id=S('minecraft:barrel'),Items=L[C]([parchment,C(id=S('minecraft:'+scroll),count=I(1),Slot=B(1))]))
  if site in (0,2,4):
   mob(2,1,-1,'orc')
   guardian=entities[-1]['nbt']
   guardian['Tags']=L[S](['north_boss_'+str(site)])
   guardian['CustomName']=S(enc({'text':{0:'Пепельный маг',2:'Страж льда',4:'Слепой жрец'}[site]}))
   guardian['Health']=F(44)
   guardian['attributes'][1]['base']=D(44)
   guardian['HandItems'][0]=C(id=S('minecraft:amethyst_shard'),count=I(1))
   guardian['HandDropChances']=L[F]([2,0])
 elif mine:
  for x in range(-R,R+1):
   for z in range(-R,R+1):
    r=math.hypot(x,z*.97)
    h=int(38-1.28*r+3*math.sin(x*.31+z*.2)+2*math.cos(z*.45)+1.4*math.cos(x*.8-z*.37)+rand.random()*1.5)
    if h<0:continue
    for y in range(h+1):
     b=rand.choice(rock) if y<h-1 or h>=16 else 'grass_block'
     if 1<y<27 and rand.random()<.008:b=rand.choice(['iron_ore','coal_ore','coal_ore','copper_ore'])
     setb(x,y,z,b)
    if h>=28:setb(x,h+1,z,'snow_block')
  for y in [1,8,15]:
   box(-10,y,-10,10,y+5,10,'air')
   box(-10,y-1,-10,10,y-1,10,'dark_oak_planks')
   for x in [-9,-5,5,9]:
    for z in [-9,-5,5,9]:
     box(x,y,z,x,y+5,z,'stripped_spruce_log')
     setb(x,y+4,z+1,'lantern',hanging='true')
     setb(x,y+5,z+1,'dark_oak_planks')
   for x in [-1,0,1]:
    box(x,y,-14,x,y+2,-11,'air')
   for side in (-1,1):
    box(side*10,y,-1,side*10,y+3,1,'air')
    for x in range(11,15):
     box(side*x,y,-1,side*x,y+2,1,'air')
     setb(side*x,y,0,'rail',shape='east_west')
     setb(side*x,y-1,0,'oak_planks')
     setb(side*x,y,1,'iron_ore')
   loot(-7,y,-8,'abandoned_mineshaft')
   mob(7,y,-6,'goblin');mob(-7,y,5,'goblin')
  box(-4,1,-4,4,22,4,'air')
  box(-4,0,-4,4,0,4,'deepslate_tiles')
  for y in (8,15):
   box(-1,y-1,-5,1,y-1,5,'spruce_planks')
   for x in [-1,1]:box(x,y,-4,x,y,4,'spruce_fence')
   for x in [-3,3]:
    for z in [-3,3]:box(x,1,z,x,20,z,'chain')
  for y in (1,8):
   side=1 if y==1 else -1
   for j in range(7):
    for x in [6*side,7*side]:
     box(x,y+j,3-j,x,y+j+4,3-j,'air')
     setb(x,y+j,3-j,'spruce_stairs',facing='north')
  loot(0,15,-13,'pillager_outpost')
  box(-2,1,10,2,5,32,'air');box(-2,0,10,2,0,32,'cobblestone')
  for z in range(10,31,4):
   for x in [-2,2]:box(x,1,z,x,4,z,'spruce_log')
   box(-2,5,z,2,5,z,'dark_oak_planks');setb(0,4,z,'lantern',hanging='true')
  for z in range(6,31):setb(0,1,z,'rail',shape='north_south')
  mob(-1,1,8,'goblin',True);mob(1,1,8,'goblin',True)
 elif troll:
  for x in range(-9,10):
   for z in range(-9,10):
    dist=math.hypot(x,z)
    for y in range(int(10-dist)):
     setb(x,y,z,rand.choice(rock))
  box(-4,1,-4,4,5,4,'air');box(-2,1,4,2,5,10,'air')
  for x in (-3,3):setb(x,1,-3,'soul_lantern');setb(x,1,2,'bone_block')
  loot(0,1,-4,'simple_dungeon');mob(0,1,0,'troll')
 else:
  box(-9,0,-9,9,0,9,'coarse_dirt');box(-9,1,-9,9,6,9,'air')
  for j in range(-9,10):
   for x,z in [(j,-9),(-9,j),(9,j),(j,9)]:
    if z==9 and abs(x)<3:continue
    box(x,1,z,x,rand.choice([2,3,3,4]),z,'spruce_log')
  for x in [-5,5]:
   box(x-2,1,-7,x+2,1,-3,'oak_planks')
   for k in range(-2,3):box(x+k,5-abs(k),-7,x+k,5-abs(k),-3,'red_wool' if x<0 else 'brown_wool')
   for z in [-7,-3]:box(x,2,z,x,4,z,'dark_oak_fence')
   loot(x-1,2,-6,'pillager_outpost' if x>0 else 'village/village_weaponsmith')
  setb(0,1,0,'campfire');setb(-4,1,1,'smithing_table');setb(4,1,1,'blast_furnace')
  mob(3,1,-2,'orc');mob(-4,1,3,'orc');mob(-1,1,6,'orc',True);mob(1,1,6,'orc',True)
 height=max(y for x,y,z in blocks)+1
 f=File(dict(DataVersion=I(3955),size=vec(R*2+1,height,R*2+1),palette=L[C](palette),blocks=L[C](list(blocks.values())),entities=L[C](entities)))
 buf=io.BytesIO();f.write(buf);buf.seek(0);assert len(File.parse(buf)['blocks'])==len(blocks)
 out.writestr('data/taiga/structure/'+name+'.nbt',gzip.compress(buf.getvalue()))
 w='data/taiga/worldgen/';key='taiga:'+name
 write(w+'template_pool/'+name,dict(name=key,fallback='minecraft:empty',elements=[dict(weight=1,element=dict(element_type='minecraft:single_pool_element',location=key,projection='rigid',processors='minecraft:empty'))]))
 write(w+'structure/'+name,dict(type='minecraft:jigsaw',biomes=['minecraft:'+b for b in biomes.split()],step='surface_structures',spawn_overrides={},terrain_adaptation='beard_thin',start_pool=key,size=0,start_height=dict(absolute=-20 if site==4 else -1),project_start_to_heightmap='WORLD_SURFACE_WG',max_distance_from_center=80,use_expansion_hack=False))
 write(w+'structure_set/'+name,dict(structures=[dict(structure=key,weight=1)],placement=dict(type='minecraft:random_spread',spacing=spacing,separation=spacing//2,salt=salt)))
 print(name,len(blocks),len(entities),height)
make('iron_hollow','meadow grove stony_peaks windswept_hills windswept_forest snowy_slopes taiga old_growth_pine_taiga',32,378113)
make('red_stockade','plains savanna sparse_jungle birch_forest forest sunflower_plains',38,378119)
make('troll_den','dark_forest taiga snowy_taiga old_growth_spruce_taiga windswept_gravelly_hills',34,378121)
make('witch_spire','taiga forest meadow birch_forest',39,812763)
make('rune_altar','plains meadow sunflower_plains taiga',30,812764)
make('ice_chapel','snowy_plains snowy_taiga grove snowy_slopes',36,812765)
make('hidden_archive','dark_forest old_growth_pine_taiga birch_forest',38,812766)
make('deep_vault','plains forest taiga windswept_hills',40,812767)
out.close()
