"""Local authoring helper. The reviewed dictionary is translations/en.json."""
import json, pathlib, re, sys
root = pathlib.Path(__file__).resolve().parent.parent
work = root / 'build/translation-work.json'
if work.exists():
    entries = json.loads(work.read_text(encoding='utf-8'))
else:
    texts = {}
    def collect(value):
        if isinstance(value, str) and re.search('[А-Яа-яЁё]', value) and not value.startswith(('http://', 'https://')):
            texts.setdefault(value, len(texts))
        elif isinstance(value, dict):
            for child in value.values(): collect(child)
        elif isinstance(value, list):
            for child in value: collect(child)
    for name in ['nutrients', 'foods', 'knowledge', 'ui-en']:
        data = json.loads((root / f'app/src/main/assets/{name}.json').read_text(encoding='utf-8'))
        if name == 'ui-en':
            for key in data: collect(key)
        else: collect(data)
    entries = [{'id': i, 'text': text} for text, i in texts.items()]
path = root / 'translations/en.json'
dictionary = json.loads(path.read_text(encoding='utf-8'))
if sys.argv[1] == 'apply':
    additions = json.loads(pathlib.Path(sys.argv[2]).read_text(encoding='utf-8'))
    for key, value in additions.items():
        original = entries[int(key)]['text']
        assert isinstance(value, str) and value, key
        assert not re.search('[А-Яа-яЁё]', value) or (original.startswith(('https://', 'http://')) and value == original), (key, value)
        assert original not in dictionary or dictionary[original] == value, key
        dictionary[original] = value
    path.write_text(json.dumps(dictionary, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
elif sys.argv[1] == 'pending':
    count = int(sys.argv[2]) if len(sys.argv) > 2 else 100
    for entry in [e for e in entries if e['text'] not in dictionary][:count]:
        print(str(entry['id'])+'\t'+entry['text'].replace('\n','\\n'))
print(f'Translated {len(dictionary)} / {len(entries)} unique strings.')
