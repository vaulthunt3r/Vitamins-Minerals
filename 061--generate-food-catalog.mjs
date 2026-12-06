import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const read = p => JSON.parse(fs.readFileSync(path.join(root,p), 'utf8'));
const source = read('data/foods/usda-sr-legacy-selected.json');
const knowledge = read('app/src/main/assets/knowledge.json');
// USDA nutrient numbers, source unit, display/reference unit and conversion.
// RAE, DFE and alpha-tocopherol are deliberately distinct from IU/total folate.
const mapping = {
 'vitamin-a':['320','µg','мкг RAE',1], 'vitamin-b1':['404','mg','мг',1],
 'vitamin-b2':['405','mg','мг',1], 'vitamin-b3':['406','mg','мг',1],
 'vitamin-b5':['410','mg','мг',1], 'vitamin-b6':['415','mg','мг',1],
 'vitamin-b7':[null,null,'мкг',1], 'vitamin-b9':['435','µg','мкг DFE',1],
 'vitamin-b12':['418','µg','мкг',1], 'vitamin-c':['401','mg','мг',1],
 'vitamin-d':['328','µg','мкг',1], 'vitamin-e':['323','mg','мг α-токоферола',1],
 'vitamin-k':['430','µg','мкг',1], calcium:['301','mg','мг',1],
 magnesium:['304','mg','мг',1], potassium:['306','mg','мг',1], sodium:['307','mg','мг',1],
 chloride:[null,null,'мг',1], sulfur:[null,null,'мг',1], phosphorus:['305','mg','мг',1],
 iron:['303','mg','мг',1], iodine:[null,null,'мкг',1], zinc:['309','mg','мг',1],
 copper:['312','mg','мкг',1000], manganese:['315','mg','мг',1], selenium:['317','µg','мкг',1],
 molybdenum:[null,null,'мкг',1], fluoride:['313','µg','мг',.001], chromium:[null,null,'мкг',1]
};
const nutrients = Object.entries(mapping).map(([id,[number,sourceUnit,unit,factor]]) => {
 const norms = knowledge.details[id].norms;
 const references = norms.byAge.map(age => {
  const reference = {type:age.type};
  for (const [label,value] of age.rows) {
   const parsed = value.match(/^(\d+(?:,\d+)?) (.+)$/);
   if (!parsed) continue;
   let n = Number(parsed[1].replace(',','.'));
   if (parsed[2] !== unit) {
    if (id==='chloride' && parsed[2]==='г') n*=1000;
    else if (id==='vitamin-b3' && parsed[2]==='мг NE') continue;
    else throw Error(`${id}: incompatible reference unit ${value}`);
   }
   const key = {'Мужской пол':'male','Женский пол':'female','Беременность':'pregnancy','Кормление грудью':'lactation'}[label];
   if (label==='Для обоих полов') {reference.male=n; reference.female=n;}
   else if (key) reference[key]=n;
   else throw Error(`Unknown reference label ${label}`);
  }
  return reference;
 });
 return {id, number, sourceUnit, unit, factor, references, sources:norms.sources};
});
const selection = fs.readFileSync(path.join(root,'data/foods/selection.tsv'),'utf8').trim().split(/\r?\n/).slice(1);
const foods = selection.map(line => {
 const [ndb,name,aliases=''] = line.split('\t');
 const original = source.foods.find(f => String(f.ndbNumber)===ndb);
 if (!original) throw Error(`Missing NDB ${ndb}`);
 const amounts = {};
 for (const {id,number,sourceUnit,factor} of nutrients) {
  if (!number) continue;
  const matches=original.foodNutrients.filter(n=>n.nutrient.number===number);
  if (matches.length>1) throw Error(`Duplicate ${number} for ${ndb}`);
  if (!matches.length) continue;
  const n=matches[0];
  if (n.nutrient.unitName!==sourceUnit || !Number.isFinite(n.amount) || n.amount<0) throw Error(`Invalid ${ndb}/${number}`);
  amounts[id] = Number((n.amount*factor).toPrecision(12));
 }
 return {id:'usda-'+ndb, ndb, fdcId:original.fdcId, name, aliases, description:original.description, amounts};
});
const {foods:_, ...metadata} = source;
const result = {schemaVersion:1, source:metadata, basisGrams:100, nutrients, foods};
fs.writeFileSync(path.join(root,'app/src/main/assets/foods.json'), JSON.stringify(result,null,2)+'\n');
console.log(`Food catalog: ${foods.length} foods, ${nutrients.length} nutrient definitions, explicit missing values`);
