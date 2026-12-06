import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
const root=new URL('../app/src/main/assets/',import.meta.url);
let strings=0,numbers=0;
const numericTokens=(s,en)=>s.replace(/(?<=\d)[ \u00a0](?=\d{3}\b)/gu,'').replace(en?/(?<=\d),(?=\d{3}\b)/gu:/$^/gu,'').replaceAll(',','.').match(/\d+(?:\.\d+)?/gu)||[];
function compare(a,b,path,key='') {
  assert.equal(typeof b,typeof a,path);
  if(Array.isArray(a)){assert.ok(Array.isArray(b),path);assert.equal(b.length,a.length,path);a.forEach((v,i)=>compare(v,b[i],`${path}[${i}]`,key));}
  else if(a&&typeof a==='object'){assert.deepEqual(Object.keys(b),Object.keys(a),path);for(const k of Object.keys(a))compare(a[k],b[k],`${path}.${k}`,k);}
  else if(typeof a==='string'){
    strings++;
    if(/^https?:\/\//u.test(a)||!/[А-Яа-яЁё]/u.test(a))assert.equal(b,a,path);
    else assert.ok(!/[А-Яа-яЁё]/u.test(b),`Untranslated ${path}: ${b}`);
    assert.deepEqual(numericTokens(b,true),numericTokens(a,false),`Changed quantities: ${path}`);
  } else {assert.equal(b,a,path);if(typeof a==='number')numbers++;}
}
for(const name of ['nutrients','knowledge','foods'])compare(JSON.parse(readFileSync(new URL(`${name}.json`,root))),JSON.parse(readFileSync(new URL(`${name}.en.json`,root))),name);
const k=JSON.parse(readFileSync(new URL('knowledge.en.json',root)));
assert.deepEqual(k.regions.map(r=>r.id),['all','de','pl','ua','by','ru']);
assert.equal(k.products.length,45);
for(const p of k.products)for(const r of p.regions)assert.ok(['de','pl','ua','by','ru'].includes(r),p.id);
const ui=JSON.parse(readFileSync(new URL('ui-en.json',root)));
assert.ok(Object.keys(ui).length>=190);
for(const [ru,en] of Object.entries(ui)){assert.ok(en.trim(),ru);assert.ok(!/[А-Яа-яЁё]/u.test(en),ru);}
console.log(`Localization parity PASS: ${strings} strings, ${numbers} numeric fields; identical structure, identifiers, links and dates; 45 products in 5 countries.`);
