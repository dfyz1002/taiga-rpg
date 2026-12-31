"""Two rare castles for Taiga 1.2 / Fabric 1.21.1. Run with Python + nbtlib."""
from pathlib import Path
import math, io, json, zipfile, gzip, random, struct, os
from nbtlib import File, Compound as C, Int as I, Byte as B, String as S, Float as F, List as L, Double as D
out=zipfile.ZipFile(Path(__file__).with_name('taiga-castles-1.0.jar'),'w',zipfile.ZIP_DEFLATED)
def write(k,v):out.writestr(k+'.json',json.dumps(v,ensure_ascii=False))
write('fabric.mod',dict(schemaVersion=1,id='taiga_castles',name='Taiga • Две короны',version='1.0.0',depends={'minecraft':'1.21.1','guardvillagers':'*','fabric-resource-loader-v0':'*'}))
world='data/crowns/worldgen/'
names=['dawnwatch','thornfall','wolfhold','dusk_abbey']
write(world+'structure_set/crowns',dict(structures=[dict(structure='crowns:'+n,weight=1) for n in names],placement=dict(type='minecraft:random_spread',spacing=74,separation=38,salt=736845,frequency=.88,frequency_reduction_method='default')))
V='minecraft:'
def make(index):
 name=names[index]
 ruin=index%2==1;wolf=index==2;abbey=index==3
 r=random.Random(274+index)
 key='crowns:'+name
 write(world+'template_pool/'+name,dict(name=key,fallback=V+'empty',elements=[dict(weight=1,element=dict(element_type=V+'single_pool_element',location=key,projection='rigid',processors=V+'empty'))]))
 write(world+'structure/'+name,dict(type=V+'jigsaw',biomes=[V+i for i in 'plains sunflower_plains snowy_plains meadow forest birch_forest taiga dark_forest old_growth_pine_taiga savanna'.split()],step='surface_structures',terrain_adaptation='beard_thin',spawn_overrides={},start_pool=key,start_height=dict(absolute=-10),project_start_to_heightmap='WORLD_SURFACE_WG',size=0,max_distance_from_center=80,use_expansion_hack=False))
 pal=[];ids={};blocks={};be={};mobs=[]
 R=34;Y=10;Z=34
 stone='stone_bricks';dark='deepslate_tiles';trim='polished_andesite';post='dark_oak_log';oak='spruce_planks';cloth='purple_wool' if ruin else 'blue_wool';glass='purple_stained_glass' if ruin else 'light_blue_stained_glass'
 roof='deepslate_tiles' if ruin else 'warped_planks';edge='polished_blackstone_bricks' if ruin else 'dark_prismarine'
 mix=[stone]*7+['cracked_stone_bricks','andesite','cobblestone']+(['mossy_stone_bricks']*6 if ruin else [])
 if wolf:
  cloth='red_wool';glass='orange_stained_glass';roof='dark_oak_planks';edge='deepslate_bricks'
  mix=['tuff_bricks']*6+['stone_bricks','polished_tuff','cracked_stone_bricks']
 if abbey:
  mix=['deepslate_bricks']*5+['polished_basalt','cracked_deepslate_bricks','tuff_bricks']
  cloth='cyan_wool';glass='cyan_stained_glass';trim='polished_tuff'
 def put(x,y,z,b,**kw):
  assert -34<=x<=34 and -34<=z<=39 and -10<=y<=55,(x,y,z,b)
  if b=='wall':b=r.choice(mix)
  k=b,tuple(kw.items())
  if k not in ids:
   t=C(Name=S(V+b))
   if kw:t['Properties']=C({i:S(str(j)) for i,j in kw.items()})
   ids[k]=len(pal);pal.append(t)
  blocks[x,y,z]=ids[k];be.pop((x,y,z),None)
 def box(x,y,z,X,H,T,b,**kw):
  for a in range(min(x,X),max(x,X)+1):
   for c in range(min(z,T),max(z,T)+1):
    for h in range(min(y,H),max(y,H)+1):put(a,h,c,b,**kw)
 def loot(x,y,z,table):
  put(x,y,z,'barrel',facing='up');be[x,y,z]=C(id=S('minecraft:barrel'),LootTable=S(V+'chests/'+table))
 def banner(x,y,z):
  box(x,y,z,x,y+5,z,cloth);put(x,y-1,z,'yellow_wool')
  for a in (-1,1):
   box(x+a,y+1,z,x+a,y+5,z,cloth)
  for a,h in [(0,2),(0,4),(1,3),(-1,3)]:put(x+a,y+h,z,'yellow_wool')
  box(x-2,y+6,z,x+2,y+6,z,post,axis='x')
 def lamp(x,y,z,high=2):
  box(x,y+1,z,x,y+high,z,'chain')
  put(x,y,z,'soul_lantern' if ruin else 'lantern',hanging='true')
 def actor(x,y,z,role):
  guard=role in ('knight','bow','captain')
  label={'knight':'Рыцарь Рассвета','bow':'Стрелок дозора','captain':'Капитан Белой башни','dead':'Падший рыцарь','archer':'Стрелок терновника','lord':'Последний барон','prisoner':'Тюремщик'}[role]
  def gear(b):return C(id=S(V+b),count=I(1)) if b else C()
  ranged=role in ['bow','archer'];boss=role in ['captain','lord']
  typ='guardvillagers:guard' if guard else V+('skeleton' if ranged else 'husk')
  hp=32 if role=='lord' else 24 if boss else 20
  v=L[D]([x+R+.5,y+Y,z+Z+.5])
  armor=['iron_boots','chainmail_leggings','iron_chestplate' if not ranged else 'chainmail_chestplate','iron_helmet' if guard or boss else 'chainmail_helmet']
  sword=('crossbow' if guard else 'bow') if ranged else 'iron_sword' if guard or boss else 'stone_sword'
  mob=C(id=S(typ),Pos=v,Rotation=L[F]([0,0]),Tags=L[S](['crowns',role]),CustomName=S(json.dumps({'text':label},ensure_ascii=False)),PersistenceRequired=B(1),Health=F(hp),SpawnWithArmor=B(0),attributes=L[C]([C(id=S('minecraft:generic.max_health'),base=D(hp))]),HandItems=L[C]([gear(sword),gear('shield' if guard and not ranged else None)]),ArmorItems=L[C]([gear(a) for a in armor]),ArmorDropChances=L[F]([.02]*4),HandDropChances=L[F]([.02,.01]))
  mobs.append(C(pos=v,blockPos=L[I]([x+R,y+Y,z+Z]),nbt=mob))
 # Raised platform, stepped foundations, entry road.
 for x in range(-32,33):
  for z in range(-32,33):
   d=max(abs(x),abs(z))
   if d<=26 or (abs(x)-26)**2+(abs(z)-26)**2<43 or d<=28:
    base=-10 if d<27 else -max(2,10-(d-27)*2)
    box(x,base,z,x,-1,z,'cobblestone' if d>=26 else 'stone')
    put(x,0,z,r.choice(['gravel','coarse_dirt','grass_block','grass_block','grass_block']))
    box(x,1,z,x,12,z,'air')
 for z in range(-5,40):
  for x in range(-3,4):
   h=-max(0,z-30)//2
   box(x,-10,z,x,h,z,'cobblestone')
   put(x,h,z,'stone_brick_stairs' if z>=31 and z%2 else 'stone_bricks',**({'facing':'north'} if z>=31 and z%2 else {}))
   box(x,h+1,z,x,h+7,z,'air')
 def tower(cx,cz,rad,height,spire,broken=False):
  for a in range(-rad-1,rad+2):
   for c in range(-rad-1,rad+2):
    dist=math.hypot(a,c);x=cx+a;z=cz+c
    if dist<=rad+.45:
     box(x,-2,z,x,0,z,'wall')
     cap=height if not broken else int(height*.58+2*math.cos(a)+r.randint(-2,1))
     for h in range(1,height+2):
      b='air'
      if h<=cap:
       if dist>=rad-.76:
        b='wall'
        if h in [1,2,7,height-2,height]:b=trim
        if h%6 in (3,4) and (a==0 or c==0):b=glass if not broken else 'air'
       elif h%6==0 or h==height:b=oak
      put(x,h,z,b)
     if not broken and dist>=rad-.76 and (a+c)%2==0:put(x,height+1,z,stone)
    if not broken and rad+.45<dist<=rad+1.4:
     put(x,height-1,z,trim);put(x,height,z,'stone_bricks')
    if not broken:
     for j in range(spire):
      rr=(rad+1.3)*(1-j/spire)**1.37
      if rr-1.4<dist<=rr+.25:put(x,height+2+j,z,edge if j in (0,1,spire//2) or a*c==0 else roof)
  if not broken:
   h=height+spire+2
   box(cx,h-2,cz,cx,h+3,cz,'dark_oak_fence')
   put(cx,h+4,cz,'yellow_terracotta')
   box(cx+1,h+1,cz,cx+3,h+2,cz,cloth);put(cx+4,h+1,cz,cloth)
   for y in range(1,height+2):
    put(cx-2,y,cz-rad+2,post);put(cx-1,y,cz-rad+2,'ladder',facing='east')
   for y in range(1,height,6):put(cx+1,y,cz,'lantern')
  box(cx-1,1,cz+rad-1,cx+1,3,cz+rad,'air')
 # Parapets with accessible wall walks and buttresses.
 for side in (-1,1):
  for t in range(-26,27):
   for swap in [False,True]:
    if not swap and side==1 and abs(t)<4:continue
    def coord(j):return (side*j,t) if swap else (t,side*j)
    h=9
    if ruin and ((swap and side==1 and -3<t<13) or (not swap and side==1 and -21<t<-14)):h=max(0,int(abs(t-(5 if swap else -18))*.9)+r.randint(-1,2))
    for j in [25,26,27]:
     x,z=coord(j)
     if h:box(x,1,z,x,h,z,'wall')
     put(x,h,z,trim)
     if j==27 and h>4:box(x,h+1,z,x,h+1+(t%4<2),z,stone)
     if j==25 and t%8==0 and h==9:put(x,10,z,'lantern')
    if t%6==0 and h>4:
     x,z=coord(28);box(x,0,z,x,h-1,z,'wall');put(x,h,z,'chiseled_stone_bricks')
  for z in (-26,26):
   tower(26*side,z,5,18 if z>0 else 21,12,ruin and (side==1 or z<0))
   box(26*side-1,1,z-(5 if z>0 else -3),26*side+1,3,z-(3 if z>0 else -5),'air')
   if z<0:box(26*side-1,1,z-5,26*side+1,4,z-4,'wall')
   else:box(26*side-1,1,z+4,26*side+1,4,z+5,'wall')
   # Inner access from wall walk
   box(26*side,10,z,21*side,12,z,'air');box(26*side,9,z,21*side,9,z,oak)
   box(26*side,10,z,26*side,12,z-(5 if z>0 else -5),'air');box(26*side,9,z,26*side,9,z-(5 if z>0 else -5),oak)
  tower(8*side,26,4,15,10,ruin and side==1)
  box(8*side-1,1,22,8*side+1,3,24,'air')
  box(8*side-1,1,29,8*side+1,4,30,'wall')
  if not ruin:banner(side*8,6,31)
 # Gate arch, portcullis and heraldry
 for x in range(-4,5):
  bottom=8-max(0,abs(x)-1)
  box(x,bottom,24,x,12,28,'wall')
  put(x,bottom,29,trim)
  put(x,12,29,trim)
  if x%2==0:put(x,13,28,stone)
  if not ruin:put(x,bottom-1,26,'iron_bars')
 for x in [-4,4]:
  box(x,1,24,x,8,28,'wall')
  box(x,1,29,x,6,29,trim)
  lamp(x,4,30,2);put(x,7,30,post)
 if not ruin:
  for x,y in [(0,9),(1,10),(-1,10),(0,11)]:put(x,y,29,'yellow_wool')
 # Great hall
 box(-13,0,-22,13,0,2,'polished_deepslate')
 box(-12,1,-21,12,17,1,'air')
 for s in (-1,1):
  box(13*s,1,-22,13*s,16,2,'wall')
  for z in range(-20,2,5):
   box(s*14,1,z,s*14,14,z,trim);box(s*15,1,z,s*15,5,z,'wall')
   box(s*13,5,z+1,s*13,12,z+3,glass)
   box(s*13,5,z+2,s*13,13,z+2,'yellow_stained_glass')
   box(s*7,1,z,s*7,14,z,'quartz_pillar')
   for y in (1,12):box(s*7-1,y,z-1,s*7+1,y,z+1,'chiseled_stone_bricks')
   box(s*7,13,z,0,14,z,'dark_oak_planks')
   for j in range(3):box(s*(6-j),10+j,z,s*(6-j),13,z,post)
   put(s*6,2,z,'lantern' if not ruin else 'soul_lantern')
  for z in range(-12,-3):
   put(s*5,1,z,'dark_oak_planks')
   if z%3==0:put(s*5,2,z,'candle',lit='true',candles='3')
   if z%2==0:put(s*4,1,z,'spruce_stairs',facing='west' if s>0 else 'east')
 for z in [-22,2]:
  for x in range(-13,14):
   box(x,1,z,x,28-abs(x),z,'wall')
   if abs(x)%4==0:box(x,1,z+1,x,16,z+1,trim)
   if abs(x) in (5,6,9,10):box(x,4,z,x,13-abs(x)//4,z,glass)
  for x in range(-4,5):
   for j in range(-4,5):
    if x*x+j*j<=17:put(x,17+j,z,'yellow_stained_glass' if x*j==0 or abs(x)==abs(j) else glass)
  for y in [4,14]:box(-13,y,z+1,13,y,z+1,'stone_brick_slab',type='top')
 for x in range(-15,16):
  y=30-abs(x)
  for z in range(-23,5):
   if ruin and ((x-6)**2+(z+7)**2<65+r.randint(-10,10) or (x+10)**2+(z+17)**2<31):continue
   put(x,y-1,z,edge if z in [-23,4] or x%6==0 else roof)
   put(x,y,z,edge if not x else ('dark_oak_stairs' if z in (-23,4) else 'dark_oak_stairs' if wolf else 'warped_stairs' if not ruin else 'deepslate_tile_stairs'),**({'facing':'east' if x<0 else 'west'} if x else {}))
 for x in range(-3,4):
  box(x,1,1,x,9-abs(x),4,'air')
  put(x,10-abs(x),4,trim)
  box(x,10-abs(x),5,x,10-abs(x),5,stone)
 for s in (-1,1):
  box(4*s,1,4,4*s,7,5,'wall');banner(s*8,6,4)
  tower(s*13,-18,5,(30 if s<0 else 27) if not wolf else 17,14 if not wolf else 8,ruin and s==1)
  tower(s*13,0,3,18,10,ruin and s<0)
  box(s*13,1,-4,s*13,3,-2,'air')
  box(s*13,1,-15,s*13,3,-12,'air')
 # Dais and crown
 for z in range(-16,3):
  for x in range(-2,3):put(x,1,z,'yellow_carpet' if abs(x)==2 else 'red_carpet')
 for j in range(3):
  box(-5+j,1+j,-21,5-j,1+j,-16-j,'polished_blackstone')
  box(-3,1+j,-16-j,3,1+j,-16-j,'polished_blackstone_stairs',facing='north')
 box(-1,4,-20,1,8,-20,'red_wool')
 for s in (-1,1):
  box(s,4,-19,s,5,-19,'dark_oak_planks');box(s*2,4,-20,s*2,9,-20,'gilded_blackstone')
  put(2*s,10,-20,'lantern')
  banner(5*s,5,-19)
 put(0,9,-20,'gilded_blackstone');put(0,4,-19,'red_wool')
 for z in [-5,-14]:
  box(0,10,z,0,13,z,'chain')
  for k in range(-2,3):
   for x,c in [(k,0),(0,k)]:
    put(x,10,z+c,'dark_oak_fence')
    if abs(k)==2:lamp(x,8,z+c,1)
 # Side courts, kitchens, stables and armoury
 def lodge(x,z,w,d):
  box(x,0,z,x+w,0,z+d,oak)
  for a in range(x,x+w+1):
   for j in range(z,z+d+1):
    if a in (x,x+w) or j in (z,z+d):
     box(a,1,j,a,5,j,post if (a-x)%4==0 or (j-z)%4==0 and a in (x,x+w) else 'white_terracotta')
     if (a-x)%4==2 or (j-z)%4==2 and a in (x,x+w):box(a,2,j,a,3,j,'glass_pane')
  for a in range(-1,w+2):
   for j in range(-1,d+2):
    if ruin and a+j<6:continue
    h=6+min(a,w-a)
    put(x+a,h,z+j,edge if j in [-1,d+1] else roof)
    if a>=0 and a<=w and j in [0,d]:box(x+a,6,z+j,x+a,h,z+j,oak)
  box(x+w//2-1,1,z+d,x+w//2+1,3,z+d,'air')
  box(x+1,1,z+1,x+1,11,z+1,'bricks')
  put(x+1,12,z+1,'campfire',lit='false' if ruin else 'true')
  for j,b in enumerate(['furnace','crafting_table','smithing_table','anvil']):put(x+2+j,1,z+1,b,facing='south') if j==0 else put(x+2+j,1,z+1,b)
  put(x+2,2,z+1,'lantern')
  loot(x+1,1,z+3,'village/village_weaponsmith')
 if not abbey:lodge(-22,5,8,10)
 if not ruin:lodge(14,3,8,8)
 # Access to crypt, iron cells, treasury. Nine steps down with clear headroom.
 box(-12,-9,-20,12,-2,0,'wall')
 box(-11,-8,-19,11,-3,-1,'air')
 box(-11,-9,-19,11,-9,-1,'deepslate_tiles')
 for i in range(9):
  box(9,-i,-3-i,10,3,-3-i,'air')
  box(9,-i,-3-i,10,-i,-3-i,'stone_brick_stairs',facing='south')
 box(9,-8,-13,10,-5,-12,'air')
 for x in [8,11]:
  box(x,1,-11,x,1,-3,'dark_oak_fence')
  put(x,2,-3,'soul_lantern' if ruin else 'lantern')
 box(9,1,-12,10,1,-12,'dark_oak_fence')
 for z in (-6,-12):
  box(-11,-8,z,-6,-3,z,stone)
 for z in range(-18,-1):
  box(-6,-8,z,-6,-4,z,'iron_bars')
 for z in (-15,-9,-4):
  box(-6,-8,z,-6,-6,z,'air');put(-10,-8,z,'cobweb')
  lamp(-5,-5,z)
 for x in [-3,4]:
  for z in (-12,-7,-3):box(x,-8,z,x,-3,z,'polished_basalt')
 box(-5,-8,-14,11,-3,-14,'deepslate_bricks')
 box(0,-8,-14,2,-5,-14,'air')
 box(0,-5,-14,2,-5,-14,'iron_bars')
 for x in (-1,3):
  box(x,-8,-13,x,-4,-13,'chiseled_polished_blackstone')
  put(x,-8,-12,'soul_lantern')
 for x in (-3,6,9):
  loot(x,-8,-18,'simple_dungeon' if x==9 else 'abandoned_mineshaft' if x==6 else 'stronghold_corridor')
  put(x,-7,-18,'lantern')
 loot(1,-8,-18,'stronghold_library' if abbey else 'buried_treasure' if wolf else 'ruined_portal' if ruin else 'village/village_toolsmith')
 for x in (-4,4,10):
  put(x,-8,-16,'raw_iron_block' if x==4 else 'gilded_blackstone')
 for z in (-11,-5,-17):lamp(1,-5,z)
 if ruin:
  actor(3,-8,-10,'prisoner');actor(-2,-8,-16,'archer')
  actor(0,4,-18,'lord');actor(-4,1,-6,'dead');actor(2,1,7,'archer');actor(8,1,15,'dead')
  for _ in range(135):
   x=r.randint(-22,22);z=r.randint(4,22)
   if abs(x)<4 or (x,z)==(8,15):continue
   if blocks.get((x,1,z))==ids[('air',())]:
    put(x,1,z,r.choice(['cobweb','moss_carpet','mossy_cobblestone_slab','gravel','moss_block']))
  for _ in range(84):
   x=r.choice([-12,12]);z=r.randint(-18,-3)
   put(x,r.randint(4,12),z,'cobweb')
  for a in range(-11,12):
   if abs(a)<3:continue
   if r.random()<.6:box(a,1,24,a,r.randint(1,3),24,'mossy_cobblestone')
 else:
  for x in [-3,3]:
   actor(x,1,22,'knight');actor(x,1,-12,'knight')
  for x in [-17,17]:actor(x,10,26,'bow')
  actor(0,2,-16,'captain')
  actor(-2,-8,-10,'knight')
 if index==0:
  # Raised octagonal fountain and blue-roofed gazebo.
  for x in range(-6,7):
   for z in range(7,20):
    d=math.hypot(x,z-13)
    if d<6.4:put(x,0,z,'polished_andesite')
    if 3.4<=d<4.6:put(x,1,z,'stone_bricks')
    if d<3.4:put(x,1,z,'water')
  box(0,1,13,0,4,13,'quartz_pillar');put(0,5,13,'water')
  for x in [-5,5]:
   for z in [8,18]:
    box(x,1,z,x,2,z,'chiseled_stone_bricks');put(x,3,z,'lantern')
  for x in [-10,10]:
   box(x,0,8,x,0,20,'grass_block')
   for z in range(8,21,2):put(x,1,z,'rose_bush',half='lower');put(x,2,z,'rose_bush',half='upper')
 elif index==1:
  # Thorn tree winding through the exposed hall.
  for tx,tz,H in [(10,12,22),(-8,18,14),(6,-8,26)]:
   for j in range(H):
    dx=int(1.7*math.sin(j*.24));box(tx+dx-1,j,tz-1,tx+dx+1,j,tz+1,'dark_oak_log')
   for k in range(7):
    an=k*.9
    for j in range(7):
     x=tx+round(math.cos(an)*j);z=tz+round(math.sin(an)*j);h=H-6+j+k%3
     box(x,h,z,x,h+1,z,'dark_oak_log')
    for dx in range(-4,5):
     for dy in range(-3,4):
      for dz in range(-4,5):
       if dx*dx+dy*dy*1.6+dz*dz<14+r.random()*4:put(x+dx,h+dy,z+dz,'dark_oak_leaves',persistent='true',distance='1')
  for j in range(17):put(-12+j,1,12+j//2,'mossy_stone_bricks')
  loot(10,1,15,'jungle_temple')
 elif wolf:
  # Twin square gate keeps, forge and practice yard.
  for side in (-1,1):
   cx=side*9
   box(cx-5,1,21,cx+5,31,31,'air')
   for i in range(-5,6):
    for j in range(-5,6):
     x,z=cx+i,26+j;d=max(abs(i),abs(j))
     if d==5:
      box(x,1,z,x,25,z,'wall')
      if min(abs(i),abs(j))==5:box(x,1,z,x,26,z,'polished_deepslate')
      if min(abs(i),abs(j)) in [0,3]:
       for h in [4,11,18]:box(x,h,z,x,h+3,z,glass)
      for h in (8,16,24):put(x,h,z,trim)
      if (i+j)%2==0:put(x,26,z,stone)
     if d<5:
      for h in [8,16,24]:put(x,h,z,oak)
     if d<=4:
      put(x,31-d,z,'dark_oak_planks');put(x,30-d,z,'dark_oak_planks')
   box(cx-1,1,21,cx+1,4,21,'air');box(cx-4,1,26,cx-4,25,26,'ladder',facing='east')
   box(cx,31,26,cx,36,26,'dark_oak_fence');box(cx+1,34,26,cx+5,36,26,cloth)
   banner(cx,12,32)
  for x in [-8,0,8]:
   box(x,1,7,x,2,7,'spruce_fence');put(x,3,7,'target')
  for x in [-9,9]:
   for z in (12,17):
    box(x,1,z,x,2,z,'polished_blackstone_bricks');put(x,3,z,'campfire')
  box(-6,1,-9,-6,9,-9,post)
  loot(-20,1,18,'village/village_armorer')
 else:
  # Collapsed roof, pointed arches and a buried choir.
  box(-13,15,-18,13,31,1,'air')
  for z in [-17,-10,-3,6,12,18]:
   for side in [-1,1]:
    x=side*9
    box(x-1,1,z-1,x+1,13,z+1,'deepslate_bricks')
    for i in range(10):
     if z==12 and side==1 and i>1:break
     y=13+i
     box(x-i*side,y,z-1,x-i*side,y+1,z+1,'polished_tuff')
     put(x-i*side,y+2,z,'chiseled_deepslate')
    if z>0:lamp(x-side*2,12,z,3)
   if z!=12:lamp(0,17,z,5)
  for x in [-5,5]:
   for z in [7,10,13,16,19]:
    box(x-2,1,z,x+2,1,z,'dark_oak_stairs',facing='south')
  box(-1,1,6,1,1,21,'cyan_carpet')
  for x in [-19,19]:
   for z in range(3,19,4):
    box(x,1,z,x,2,z,'cobblestone_wall');put(x,3,z,'soul_lantern')
    box(x-1,1,z+1,x+1,1,z+1,'stone_brick_slab')
  loot(-10,-8,-17,'stronghold_library')
 # Guard the dungeon stairs against rubble. Keep a path past the dais.
 for x in (9,10):
  for i in range(9):box(x,1-i,-3-i,x,4-i,-3-i,'air')
 if abbey:
  box(9,1,-4,10,4,-1,'air')
 # Compact NBT stream: block lists use identical headers for each record.
 buf=io.BytesIO()
 base=File(dict(DataVersion=I(3955),size=L[I]([69,66,74]),palette=L[C](pal),entities=L[C](mobs)))
 base.write(buf);buf.seek(-1,2);buf.write(b'\x09\x00\x06blocks\x0a'+struct.pack('>i',len(blocks)))
 header=b'\x09\x00\x03pos\x03\x00\x00\x00\x03'
 for (x,y,z),st in blocks.items():
  buf.write(header+struct.pack('>iii',x+R,y+Y,z+Z)+b'\x03\x00\x05state'+struct.pack('>i',st))
  if (x,y,z) in be:
   buf.write(b'\x0a\x00\x03nbt');be[x,y,z].write(buf)
  buf.write(b'\0')
 buf.write(b'\0')
 out.writestr('data/crowns/structure/'+name+'.nbt',gzip.compress(buf.getvalue(),compresslevel=3,mtime=0))
 print(name,len(blocks),len(mobs),len(be),flush=True)
for i in range(4):make(i)
out.close()
