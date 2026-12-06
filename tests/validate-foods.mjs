import fs from 'node:fs';
import assert from 'node:assert/strict';
const read=p=>JSON.parse(fs.readFileSync(new URL('../'+p,import.meta.url),'utf8'));
const data=read('app/src/main/assets/foods.json');
const source=read('data/foods/usda-sr-legacy-selected.json');
const knowledge=read('app/src/main/assets/knowledge.json');
assert.equal(data.foods.length,131);assert.equal(new Set(data.foods.map(f=>f.id)).size,131);
assert.equal(data.basisGrams,100);assert.equal(data.source.release,'2018-04');assert.match(data.source.zipSha256,/^[a-f0-9]{64}$/);
assert.deepEqual(data.nutrients.map(n=>n.id),Object.keys(knowledge.details));
let count=0;
for(const food of data.foods){
 const original=source.foods.find(f=>f.fdcId===food.fdcId);
 assert.ok(original,food.name);assert.equal(food.description,original.description);assert.equal(food.ndb,String(original.ndbNumber));
 assert.match(food.name,/[а-яё]/i);
 for(const spec of data.nutrients){
  const item=original.foodNutrients.find(n=>n.nutrient.number===spec.number);
  if(item){assert.equal(item.nutrient.unitName,spec.sourceUnit);assert.ok(Math.abs(food.amounts[spec.id]-item.amount*spec.factor)<1e-9);count++;}
  else assert.ok(!(spec.id in food.amounts),`${food.id}/${spec.id}: missing is not zero`);
 }
}
const raspberry=data.foods.find(f=>f.ndb==='9302');
assert.equal(raspberry.fdcId,167755);
assert.equal(raspberry.amounts['vitamin-c'],26.2);assert.equal(raspberry.amounts['vitamin-b9'],21);
assert.equal(raspberry.amounts.copper,90);assert.equal(raspberry.amounts['vitamin-d'],0);
assert.ok(!('iodine' in raspberry.amounts));
const milk=data.foods.find(f=>f.ndb==='1211');assert.match(milk.description,/without added vitamin A and vitamin D/);
const lookup=id=>data.nutrients.find(n=>n.id===id);
assert.equal(lookup('vitamin-a').number,'320');assert.equal(lookup('vitamin-d').number,'328');assert.equal(lookup('vitamin-b9').number,'435');
assert.equal(lookup('vitamin-c').references[2].male,15);assert.equal(lookup('vitamin-c').references[6].female,75);
assert.equal(lookup('iron').references[6].pregnancy,27);assert.equal(lookup('magnesium').references[6].female,310);
assert.equal(lookup('magnesium').references[7].female,320);assert.equal(lookup('vitamin-b3').references[6].male,undefined);
for(const n of data.nutrients){
 assert.equal(n.references.length,10);for(const id of n.sources)assert.ok(knowledge.sources[id]);
 for(const reference of n.references)for(const [key,value] of Object.entries(reference))
  if(key!=='type')assert.ok(Number.isFinite(value)&&value>0,`${n.id}: valid denominator`);
}
console.log(`PASS: ${data.foods.length} food records, ${count} amounts matched to retained USDA source; units, missing values, references and release metadata checked`);
