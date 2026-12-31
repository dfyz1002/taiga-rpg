from common import *
test=build/os.environ.get('TAIGA_PROBE_DIR','test-release');test.mkdir(exist_ok=True)
lib=build/'lib'
import subprocess,ctypes
bin=Path(shutil.which('javac')).parent
def run(name,*args):subprocess.run([shutil.which(name+'.exe'),*args],check=True,cwd=build)
run('javac','-proc:none','-encoding','UTF-8','-cp','named.jar;lib/*;dev.jar','-d','probecls',str(pathlib.Path.cwd()/'Probe.java'))
run('jar','cf','probe-dev.jar','-C','probecls','.')
run('java','-jar','tr.jar','probe-dev.jar','probe.jar','yarn.tiny','named','intermediary','named.jar','--ignoreConflicts')
for name in ['config','resourcepacks','mods','shaderpacks']:shutil.copytree(pack/name,test/name,dirs_exist_ok=True)
with zipfile.ZipFile(build/'probe.jar') as src,zipfile.ZipFile(test/'mods/probe.jar','w') as dst:
 for x in src.namelist():
  if x.endswith('.class'):dst.writestr(x,src.read(x))
 dst.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='taiga_probe',version='1.0',environment='client',entrypoints={'client':['taiga.Probe']})))
(test/'options.txt').write_text((pack/'options.txt').read_text().replace('renderDistance:20','renderDistance:6').replace('maxFps:144','maxFps:30')+'\nsoundCategory_master:0.0\nshowAutosaveIndicator:false\npauseOnLostFocus:false\ntutorialStep:none\nonboardAccessibility:false\nskipMultiplayerWarning:true\nguiScale:2\n')
cp=[build/'mc.jar']
for x in json.loads((root/'versions/fabric-loader-0.20.1-1.21.1/fabric-loader-0.20.1-1.21.1.json').read_bytes())['libraries']:
 g,n,v=x['name'].split(':');cp.append(root/'libraries'/g.replace('.','/')/n/v/(n+'-'+v+'.jar'))
cp.extend(p for p in lib.glob('*.jar') if not p.name.startswith(('fabric','render.jar','sponge-mixin')))
assert all(p.exists() for p in cp)
# Separate, non-interactive Win32 desktop for the development smoke test. Never switch desktops.
user=ctypes.WinDLL('user32',use_last_error=True)
user.CreateDesktopW.restype=ctypes.c_void_p
desk='TaigaQA'+str(os.getpid())
handle=user.CreateDesktopW(desk,None,None,0,0x01ff,None)
assert handle
from ctypes import wintypes as W
class Start(ctypes.Structure):
 _fields_=[('cb',W.DWORD),('reserved',W.LPWSTR),('desktop',W.LPWSTR),('title',W.LPWSTR),('params',W.DWORD*8),('show',W.WORD),('count',W.WORD),('zero',ctypes.c_void_p),('stdio',W.HANDLE*3)]
class Info(ctypes.Structure):
 _fields_=[('process',W.HANDLE),('thread',W.HANDLE),('pid',W.DWORD),('tid',W.DWORD)]
si=Start();si.cb=ctypes.sizeof(si);si.desktop=desk
pi=Info()
k=ctypes.WinDLL('kernel32',use_last_error=True)
command=ctypes.create_unicode_buffer(subprocess.list2cmdline([str(bin/'javaw.exe'),'-Xmx5G','-XX:ActiveProcessorCount=5','-cp',os.pathsep.join(map(str,cp)),'net.fabricmc.loader.impl.launch.knot.KnotClient','--version','1.21.1','--username','TaigaQA','--accessToken','development','--gameDir',str(test),'--assetsDir',str(root/'assets'),'--assetIndex','17','--width','1100','--height','700']))
if not k.CreateProcessW(None,command,None,None,False,0,None,str(test),ctypes.byref(si),ctypes.byref(pi)):raise ctypes.WinError(ctypes.get_last_error())
print(pi.pid,flush=True)
k.WaitForSingleObject(W.HANDLE(pi.process),260000)
