import {readFileSync, writeFileSync} from 'node:fs';
const root = new URL('../', import.meta.url);
const dictionary = JSON.parse(readFileSync(new URL('translations/en.json', root), 'utf8'));
const missing = new Set();
const translate = value => {
  if (typeof value === 'string') {
    if (/^https?:\/\//u.test(value)) return value;
    if (!/[А-Яа-яЁё]/u.test(value)) return value;
    if (!(value in dictionary)) { missing.add(value); return value; }
    return dictionary[value];
  }
  if (Array.isArray(value)) return value.map(translate);
  if (value && typeof value === 'object') return Object.fromEntries(Object.entries(value).map(([key, child]) => [key, translate(child)]));
  return value;
};
const outputs = [];
for (const name of ['nutrients', 'foods', 'knowledge']) {
  const data = JSON.parse(readFileSync(new URL(`app/src/main/assets/${name}.json`, root), 'utf8'));
  outputs.push([`app/src/main/assets/${name}.en.json`, translate(data)]);
}
const ui = {};
for (const name of ['MainActivity', 'Nutrient', 'AnalysisOutline']) {
  const code = readFileSync(new URL(`app/src/main/java/ru/vitamins/guide/${name}.java`, root), 'utf8');
  for (const match of code.matchAll(/(?:tr|UiText\.t)\(("(?:[^"\\]|\\.)*")\)/g)) {
    const value = JSON.parse(match[1]); ui[value] = translate(value);
  }
}
if (missing.size) throw new Error(`${missing.size} untranslated strings: ${[...missing].slice(0, 8).join(' | ')}`);
for (const [path, data] of [...outputs, ['app/src/main/assets/ui-en.json', ui]]) {
  writeFileSync(new URL(path, root), JSON.stringify(data, null, 2)+'\n');
}
console.log(`English content generated; ${Object.keys(ui).length} UI translations; no missing strings.`);
