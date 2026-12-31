from common import *
lock=json.loads(Path('modrinth.lock.json').read_text())
d=Path('../docs');d.mkdir(exist_ok=True)
with (d/'MODS.md').open('w',encoding='utf8') as out:
 print('# Зависимости и ресурсы\n\n| Файл | Версия | Проект |\n|---|---|---|',file=out)
 for row in lock:
  typ='mod' if row['path'].endswith('.jar') else ('shader' if row['path'].startswith('shaderpacks') else 'resourcepack')
  print('|',row['path'],'|',row['version'],'| [Modrinth](https://modrinth.com/'+typ+'/'+row['project']+') |',file=out)
with zipfile.ZipFile(mods/'taiga-guide.jar') as z:pages=json.loads(z.read('pages.json'))
with (d/'GUIDE.md').open('w',encoding='utf8') as out:
 print('# Путеводитель\n\nБестиарий содержит спойлеры. В игре записи открываются при встрече.',file=out)
 for title,tab in zip(['Магия','Навыки','Бестиарий','Ремесло','Сборка','Народ','Путь'],pages):
  print('\n## '+title,file=out)
  for entry in tab:print('\n### '+entry['title']+'\n\n'+entry['body'],file=out)
