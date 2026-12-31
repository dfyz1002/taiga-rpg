from common import *
build=pathlib.Path(os.environ['LOCALAPPDATA'])/'TaigaBuild'
lib=build/'lib'
lib.mkdir(exist_ok=True)
def fetch(pair):
 path,url=pair
 if not path.exists():path.write_bytes(get(url))

maven='https://maven.fabricmc.net/net/fabricmc/'
jobs=[(build/(name+'.jar'),maven+url) for name,url in [('tr','tiny-remapper/0.10.4/tiny-remapper-0.10.4-fat.jar'),('inter','intermediary/1.21.1/intermediary-1.21.1-v2.jar'),('yarn','yarn/1.21.1+build.3/yarn-1.21.1+build.3-v2.jar')]]
for m in json.loads((root/'versions/1.21.1/1.21.1.json').read_bytes())['libraries']:
 a=m['downloads']['artifact']
 if 'natives-' in a['path']: continue
 jobs.append((lib/a['path'].split('/')[-1],a['url']))
with concurrent.futures.ThreadPoolExecutor(8) as pool:list(pool.map(fetch,jobs))
for x in ['inter','yarn']:(build/(x+'.tiny')).write_bytes(zipfile.ZipFile(build/(x+'.jar')).read('mappings/mappings.tiny'))
import shutil
shutil.copy(root/'versions/1.21.1/1.21.1.jar',build/'mc.jar')
shutil.copy(next((root/'libraries/net/fabricmc/fabric-loader/0.20.1').glob('*.jar')),lib)
shutil.copy(next((root/'libraries/net/fabricmc/sponge-mixin').glob('*/*.jar')),lib)
z=zipfile.ZipFile(next(mods.glob('fabric-api-*.jar')))
for x in z.namelist():
 if x.startswith('META-INF/jars/fabric-') and any(w in x for w in ['api-base','lifecycle-events','key-binding-api','events-interaction','entity-events-v1','rendering-v1']): (build/x.split('/')[-1]).write_bytes(z.read(x))
