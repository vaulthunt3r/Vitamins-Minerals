"""Read-only public-source retrieval. HTTP success is NOT content verification.

Caches responses under ignored build/ for a human/agent content review. Does not
change app data, checkedAt dates, or execute anything from retrieved pages.
"""
import concurrent.futures
import hashlib
import json
from html.parser import HTMLParser
from pathlib import Path
import requests

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'build' / 'source-audit-2026-12-05'
OUT.mkdir(parents=True, exist_ok=True)
knowledge = json.loads((ROOT / 'app/src/main/assets/knowledge.json').read_text(encoding='utf-8'))
urls = {}
for key, source in knowledge['sources'].items():
    urls.setdefault(source['url'], []).append(key)
for url in ['https://fdc.nal.usda.gov/data-documentation/',
            'https://fdc.nal.usda.gov/download-datasets/',
            'https://ods.od.nih.gov/factsheets/VitaminE-HealthProfessional/',
            'https://ods.od.nih.gov/factsheets/Calcium-HealthProfessional/',
            'https://ods.od.nih.gov/factsheets/Iodine-HealthProfessional/',
            'https://ods.od.nih.gov/factsheets/Phosphorus-HealthProfessional/']:
    urls.setdefault(url, [])

class Page(HTMLParser):
    def __init__(self):
        super().__init__()
        self.skip = 0
        self.text = []
        self.tables = []
        self.table = None
        self.row = None
        self.cell = None
    def handle_starttag(self, tag, attrs):
        if tag in ('script', 'style', 'noscript'): self.skip += 1
        if self.skip: return
        if tag == 'table': self.table = []
        if tag == 'tr': self.row = []
        if tag in ('td', 'th'): self.cell = []
        if tag in ('p', 'div', 'br', 'li', 'h1', 'h2', 'h3', 'tr'): self.text.append('\n')
    def handle_endtag(self, tag):
        if tag in ('script', 'style', 'noscript'):
            self.skip = max(0, self.skip - 1)
        if self.skip: return
        if tag in ('td', 'th') and self.cell is not None:
            if self.row is not None: self.row.append(' '.join(' '.join(self.cell).split()))
            self.cell = None
        if tag == 'tr' and self.row is not None:
            if self.table is not None: self.table.append(self.row)
            self.row = None
        if tag == 'table' and self.table is not None:
            self.tables.append(self.table)
            self.table = None
    def handle_data(self, value):
        if not self.skip:
            self.text.append(value)
            if self.cell is not None: self.cell.append(value)

def fetch(item):
    url, ids = item
    key = hashlib.sha256(url.encode()).hexdigest()[:16]
    meta_path = OUT / (key + '.json')
    if meta_path.exists(): return json.loads(meta_path.read_text(encoding='utf-8'))
    result = dict(url=url, sourceIds=ids, cacheKey=key, auditDate='2026-12-05')
    try:
        r = requests.get(url, timeout=(12, 30), headers={'User-Agent': 'Mozilla/5.0 (compatible; source-verification/1.0)'})
        result.update(status=r.status_code, finalUrl=r.url, contentType=r.headers.get('Content-Type', ''), bytes=len(r.content), sha256=hashlib.sha256(r.content).hexdigest())
        if r.content.startswith(b'%PDF'):
            (OUT / (key + '.pdf')).write_bytes(r.content)
        else:
            r.encoding = r.apparent_encoding or 'utf-8'
            parser = Page()
            parser.feed(r.text)
            content = '\n'.join(line.strip() for line in ''.join(parser.text).splitlines() if line.strip())
            (OUT / (key + '.txt')).write_text(content, encoding='utf-8')
            (OUT / (key + '.tables.json')).write_text(json.dumps(parser.tables, ensure_ascii=False), encoding='utf-8')
            result['textLength'] = len(content)
    except Exception as exc:
        result['error'] = str(exc)[:300]
    meta_path.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    return result

with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
    results = list(pool.map(fetch, urls.items()))
(OUT / 'index.json').write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding='utf-8')
counts = {}
for result in results:
    key = str(result.get('status', 'error'))
    counts[key] = counts.get(key, 0) + 1
print(json.dumps(dict(urls=len(results), statuses=counts, output=str(OUT)), ensure_ascii=False))
