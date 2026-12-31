from pathlib import Path
src=Path(__file__).with_name('castles.py')
s=src.read_text(encoding="utf8")
check="""
 from collections import deque
 def free(x,y,z):
  return pal[blocks[x,y,z]]['Name'].split(':')[1] if (x,y,z) in blocks else 'air'
 def space(x,y,z):
  return all(free(x,h,z) in ('air','red_carpet','cyan_carpet','yellow_carpet','moss_carpet','rail','cobweb') for h in (y,y+1)) and free(x,y-1,z) not in ('air','red_carpet','yellow_carpet','cyan_carpet','moss_carpet','water','cobweb')
 q=deque([(0,1,29)])
 seen=set(q)
 while q:
  x,h,z=q.popleft()
  for a,c in [(x+1,z),(x-1,z),(x,z-1),(x,z+1)]:
   if abs(a)>27 or abs(c)>30:continue
   for y in [h,h+1,h-1]:
    if (a,y,c) not in seen and space(a,y,c) and (y<=h or free(x,h+2,z)=='air') and (h<=y or free(a,h+1,c)=='air'):
     q.append((a,y,c));seen.add((a,y,c))
 for target in [(0,4,-18),(1,-8,-17),(-7,-8,-9)]:
  print(name,target,target in seen)
 for x,y,z in be:
  if not any((x+a,y,z+b) in seen for a,b in [(1,0),(-1,0),(0,1),(0,-1)]):print(name,'Check barrel',x,y,z)
"""
exec(s.replace(' # Compact NBT',check+'\n # Compact NBT').replace("Path(__file__).with_name('taiga-castles-1.0.jar')","io.BytesIO()"))
