import json,os,shutil,pathlib,hashlib,concurrent.futures,subprocess,zipfile,sys
from pathlib import Path
root=Path(os.environ['APPDATA'])/'.minecraft'
build=Path(os.environ['LOCALAPPDATA'])/'TaigaBuild'
lib=build/'lib'
pack=build/'output'
mods=pack/'mods'
def get(url):
 return subprocess.check_output(['curl.exe','-fsSL','--retry','3','--proto','=https',url])
def acquire(row):
 dest=(pack/row['path']).resolve()
 assert dest.is_relative_to(pack.resolve()) and row['url'].startswith('https://cdn.modrinth.com/')
 dest.parent.mkdir(parents=True,exist_ok=True)
 data=dest.read_bytes() if dest.exists() else get(row['url'])
 if hashlib.sha512(data).hexdigest()!=row['sha512']:raise ValueError(dest)
 if not dest.exists():dest.write_bytes(data)
if __name__=='__main__':
 with concurrent.futures.ThreadPoolExecutor(5) as pool:list(pool.map(acquire,json.loads(Path('modrinth.lock.json').read_text())))
 for k in ['config','resourcepacks','shaderpacks','mods']:(pack/k).mkdir(exist_ok=True)
 shutil.copytree('defaults',pack,dirs_exist_ok=True)
