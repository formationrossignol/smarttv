"""Fetch the catalog's documented Wikimedia raster previews for an offline APK."""
import csv, pathlib, urllib.request, urllib.parse, concurrent.futures
ROOT=pathlib.Path(__file__).resolve().parents[1]
ASSETS=ROOT/'app/src/main/assets'
OUT=ASSETS/'logos'
OUT.mkdir(exist_ok=True)
HOSTS={'thumb.wikimedia.org','upload.wikimedia.org'}
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs):
        return None
def get(row):
    idx,name,url,*_=row
    try:
        if urllib.parse.urlparse(url).hostname not in HOSTS or not url.startswith('https://'):
            raise ValueError('Unapproved CDN')
        req=urllib.request.Request(url,headers={'User-Agent':'AntenneTV-POC/0.5 (https://github.com/formationrossignol/smarttv)'})
        with urllib.request.build_opener(NoRedirect()).open(req,timeout=12) as res:
            data=res.read(1024*1024+1)
        if len(data)>1024*1024 or not (data.startswith(b'\x89PNG\r\n\x1a\n') or data.startswith(b'\xff\xd8\xff') or (data.startswith(b'RIFF') and data[8:12]==b'WEBP')):
            raise ValueError('Invalid or overlarge image')
        (OUT/f'{idx}.img').write_bytes(data)
        return True
    except Exception as e:
        print(f'::warning::Logo {name} unavailable: {e}')
        return False
with (ASSETS/'logo_catalog.tsv').open(encoding='utf-8') as f:
    rows=list(csv.reader(f,delimiter='\t'))
assert len(rows)==26 and len({r[0] for r in rows})==26
with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
    count=sum(pool.map(get,rows))
print(f'Bundled logos: {count}/{len(rows)}; missing assets use runtime or text fallback.')
