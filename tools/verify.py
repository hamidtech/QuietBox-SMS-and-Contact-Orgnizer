from pathlib import Path
import hashlib, json, re, csv
root=Path(__file__).resolve().parents[1]
site=root/'site'
data=json.loads((site/'data/catalog.json').read_text())
manifest=json.loads((site/'data/manifest.json').read_text())
digest=lambda p: hashlib.sha256(p.read_bytes()).hexdigest()
assert len({d['id'] for d in data['docs']})==len(data['docs'])
assert {x['group'] for x in data['docs']}=={g['id'] for g in data['groups']}
for f in manifest['files']:
 p=site/f['path'].lstrip('/')
 assert p.is_file(), p
 assert p.stat().st_size==f['bytes'] and digest(p)==f['sha256'],p
assert {f['path'].lstrip('/') for f in manifest['files']}=={str(p.relative_to(site)) for p in site.rglob('*') if p.is_file() and p.name!='manifest.json'}
search={}
for p in data['search']:
 for x in json.loads((site/p).read_text()):
  assert x['id'] not in search
  search[x['id']]=x['text']
assert set(search)=={d['id'] for d in data['docs']}
for d in data['docs']:
 source=root/d['path']
 assert digest(source)==d['sha256'],source
 assert source.read_bytes().decode("utf-8")==search[d['id']],source
 obj=json.loads((site/d['file']).read_text())
 assert not re.search(r'<(?:script|iframe|object|embed|form)\b|\bon\w+\s*=\s*"[^"]*"(?=[^<]*>)|href\s*=\s*"\s*(?:javascript|data):',obj['html'],re.I),d['id']
 for target in re.findall(r'href="#doc/([^?"#]+)',obj['html']):
  from urllib.parse import unquote
  assert unquote(target) in search,target
for p in (root/'docs/project-intelligence').rglob('*.md'):
 for m in re.finditer(r'\]\(([^)]+)\)',p.read_text()):
  ref=m.group(1).split('#')[0]
  if ref and not re.match(r'^[a-z]+:',ref,re.I):
   assert (p.parent/ref).is_file(),(p,ref)
facts=data['facts']
assert facts['open']+facts['closed']==96
assert facts['references']==facts['messaging']+facts['finance']==20
assert facts['requirements']==31 and facts['historical']==59
print(json.dumps({'docs':len(data['docs']),'groups':len(data['groups']),'manifest_assets':len(manifest['files']),'search_entries':len(search),'facts':facts,'result':'PASS'}))
