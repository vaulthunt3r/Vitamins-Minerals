// One-time extraction. The resulting selected source is kept for offline rebuilds.
import fs from 'node:fs';
import crypto from 'node:crypto';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const full = path.join(root, 'build/food-source/sr-legacy/FoodData_Central_sr_legacy_food_json_2018-04.json');
const selection = fs.readFileSync(path.join(root, 'data/foods/selection.tsv'), 'utf8').trim().split(/\r?\n/).slice(1).map(line => line.split('\t'));
const ids = new Set(selection.map(row => row[0]));
if (ids.size !== selection.length) throw Error('Duplicate selection');
const foods = JSON.parse(fs.readFileSync(full, 'utf8')).SRLegacyFoods.filter(food => ids.has(String(food.ndbNumber)));
if (foods.length !== ids.size) throw Error('Missing source records');
foods.sort((a,b) => Number(a.ndbNumber)-Number(b.ndbNumber));
const source = {
  title: 'USDA FoodData Central · SR Legacy', release: '2018-04', checkedAt: '2026-11-23',
  url: 'https://fdc.nal.usda.gov/download-datasets/',
  download: 'https://fdc.nal.usda.gov/fdc-datasets/FoodData_Central_sr_legacy_food_json_2018-04.zip',
  zipSha256: crypto.createHash('sha256').update(fs.readFileSync(path.join(root, 'build/food-source/sr-legacy.zip'))).digest('hex'),
  license: 'Public domain / CC0', foods
};
fs.writeFileSync(path.join(root, 'data/foods/usda-sr-legacy-selected.json'), JSON.stringify(source, null, 2)+'\n');
console.log(`Selected ${foods.length} exact USDA records`);
