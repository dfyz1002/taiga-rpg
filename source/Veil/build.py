import zipfile,pathlib,os,struct,zlib,json,random
B=pathlib.Path(os.environ['LOCALAPPDATA'])/'TaigaBuild'
p=pathlib.Path(os.environ['LOCALAPPDATA'])/'TaigaBuild/output'
def png(lit):
 def chunk(k,data):
  return struct.pack('>I',len(data))+k+data+struct.pack('>I',zlib.crc32(k+data))
 buf=bytearray()
 rng=random.Random(44)
 colors=[(12,9,16),(85,70,72),(230,220,192),(155,134,115),(43,38,44),(114,28,34),(74,38,39),(28,5,11),(255,57,25),(255,230,179),(213,185,158)]
 for y in range(256):
  buf.append(0)
  for x in range(256):
   i=y//64*4+x//64
   if i>=len(colors) or (lit and i not in (8,9)):buf.extend([0]*4);continue
   v=rng.randint(-12,10)+(-18 if (x+y//5)%9==0 else 0)+(-9 if y%5==1 else 0)
   if i==2 and (x*7+y*13)%41==0:v-=71
   if i in (1,3,10):
    v+=(-34 if (x+y//6)%6==0 else 8)+rng.randint(-15,15)
    if (x*5+y*3)%29<3:v-=50
   if i in (8,9):v=0
   buf.extend([max(0,min(255,c+v)) for c in colors[i]]+[255])
 return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',256,256,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(buf))+chunk(b'IEND',b'')
with zipfile.ZipFile(B/'veil-remap.jar') as src,zipfile.ZipFile('taiga-veil-1.0.jar','w',zipfile.ZIP_DEFLATED) as z:
 for x in src.namelist():
  if x.endswith('.class'):z.writestr(x,src.read(x))
 z.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='taiga_veil',name='Taiga • Ночная охота',environment='client',version='1.1.0',entrypoints={'main':['veil.Hunt'],'client':['veil.Apparition']},depends={'fabric-api':'*','minecraft':'1.21.1','taiga_guide':'>=1.2.0'})))
 for lang,labels in [('ru_ru',['Костяной Венец','Ткач из мглы']),('en_us',['Crown of Bone','Mist Weaver'])]:
  z.writestr('assets/taiga_veil/lang/'+lang+'.json',json.dumps(dict(zip(['entity.taiga_veil.the_hart','entity.taiga_veil.the_weaver']+['subtitles.taiga_veil.'+n for n in ['hart','weaver','stomp','clack']],labels+(['Костяной Венец ревёт','Ткач визжит','Тяжёлый топот','Цокот когтей'] if lang=='ru_ru' else ['Crown bellows','Weaver shrieks','Heavy footfall','Claws skitter'])))))
 for k in ['veil','glow']:z.writestr('assets/taiga_veil/textures/'+k+'.png',png(k=='glow'))
 effects=['hart','weaver','stomp','clack']
 z.writestr('assets/taiga_veil/sounds.json',json.dumps({n:{'sounds':[{'name':'taiga_veil:'+n,'attenuation_distance':38}],'subtitle':'subtitles.taiga_veil.'+n} for n in effects}))
 for n in effects:z.write('sounds/'+n+'.ogg','assets/taiga_veil/sounds/'+n+'.ogg')
shader='Taiga-Mist-r5.3.zip'
with zipfile.ZipFile(p/'shaderpacks'/shader) as src,zipfile.ZipFile('Taiga-Veil-r5.3.zip','w',zipfile.ZIP_DEFLATED) as z:
 for x in src.namelist():
  d=src.read(x)
  if x.endswith('fog/mainFog.glsl'):
   # Preserve the vanilla darkness falloff. Add a cold moving mist in its transition.
   a=b'float fog = lViewPos * 0.075 * darknessFactor;'
   assert d.count(a)==1
   d=d.replace(a,b'''
    #ifdef OVERWORLD
        float veilDensity = darknessFactor * smoothstep(2.0,17.0,lViewPos);
        vec3 veilTint = vec3(0.094,0.118,0.156) * (0.9+0.1*sin(frameTimeCounter*1.6));
        color = mix(color,veilTint,veilDensity*0.88);
    #endif
    '''+a)
  z.writestr(x,d)
