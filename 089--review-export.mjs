import assert from 'node:assert/strict';
import { readFile, mkdir, writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { createRequire } from 'node:module';
import { exportReview, renderReview, nodeId, sha256 } from '../scripts/export-medical-review.mjs';

const require=createRequire(import.meta.url);
const playwright=require(process.argv[2]||'playwright');
const executablePath=process.argv[3];
const {output,manifest}=await exportReview();
console.log('Export generated; validating source fields and HTML escaping.');
const catalog=JSON.parse(await readFile(resolve(output,'nutrients.json'),'utf8'));
const knowledge=JSON.parse(await readFile(resolve(output,'knowledge.json'),'utf8'));
const expected=[];
function flatten(value,path){
  if(value===null||typeof value!=='object'){expected.push({path,value});return;}
  for(const [key,item] of Object.entries(value))flatten(item,`${path}/${key.replace(/~/g,'~0').replace(/\//g,'~1')}`);
}
flatten(catalog,'nutrients.json#');flatten(knowledge,'knowledge.json#');
assert.equal(expected.length,manifest.counts.scalarFields);
for(const [file,metadata] of Object.entries(manifest.files))assert.equal(sha256(await readFile(resolve(output,file))),metadata.sha256,file+' checksum');
const hostile=structuredClone(knowledge);hostile.scope='<img src=x onerror=alert(1)>';hostile.sources['vitamin-a'].url='javascript:alert(1)';
const hostileHtml=renderReview(catalog,hostile,manifest).html;
assert(hostileHtml.includes('&lt;img src=x onerror=alert(1)&gt;'));
assert(!hostileHtml.includes('<img src=x')&&!hostileHtml.includes('href="javascript:'));
const missing=structuredClone(knowledge);missing.details.iron.purpose.sources.push('missing-source');
assert.throws(()=>renderReview(catalog,missing,manifest),/Unknown source/);

const qa=resolve('artifacts/medical-review-checks-'+manifest.version);await mkdir(qa,{recursive:true});
const browser=await playwright.chromium.launch({executablePath,headless:true,timeout:30000});
try {
  const context=await browser.newContext({viewport:{width:1280,height:1000},offline:true});
  const page=await context.newPage();const errors=[],network=[];
  page.on('pageerror',error=>errors.push(error.message));page.on('request',request=>{if(/^https?:/.test(request.url()))network.push(request.url());});
  await page.goto(pathToFileURL(resolve(output,'review.html')).href);
  console.log('Offline document opened; comparing rendered values.');
  const fields=await page.locator('[data-field]').evaluateAll(nodes=>nodes.map(node=>({path:node.dataset.field,value:JSON.parse(node.dataset.value),text:node.textContent})));
  assert.equal(fields.length,expected.length,'every scalar field is rendered once');
  const actual=new Map(fields.map(f=>[f.path,f]));assert.equal(actual.size,expected.length,'field paths are unique');
  for(const field of expected){
    assert.deepEqual(actual.get(field.path)?.value,field.value,field.path);
    if(field.value!=='')assert.equal(actual.get(field.path).text,String(field.value),field.path+' visible text');
  }
  const anchors=await page.evaluate(()=>{const ids=[...document.querySelectorAll('[id]')].map(n=>n.id);return{count:ids.length,unique:new Set(ids).size,missing:[...document.querySelectorAll('a[href^="#"]')].map(a=>a.hash.slice(1)).filter(id=>!document.getElementById(id))};});
  assert.equal(anchors.count,anchors.unique,'unique anchors');assert.deepEqual(anchors.missing,[],'all internal links resolve');
  console.log('All source values and links verified; checking navigation.');
  assert.equal(await page.locator('.review-item:visible').count(),29);
  await page.screenshot({path:resolve(qa,'overview.png')});
  await page.selectOption('#category','symptoms');assert.equal(await page.locator('.review-item:visible').count(),59);
  await page.fill('#query','бессонница');assert.equal(await page.locator('.review-item:visible').count(),1);
  assert(await page.locator('#symptom-sleep').isVisible());
  await page.fill('#query','неттакогосимптома');assert.equal(await page.locator('.review-item:visible').count(),0);
  await page.selectOption('#category','sources');await page.fill('#query','');assert.equal(await page.locator('.review-item:visible').count(),489);
  await page.selectOption('#category','cards');await page.fill('#query','железо');assert.equal(await page.locator('.review-item:visible').count(),1);
  await page.click('#expand');assert.equal(await page.locator('#card-iron details:not([open])').count(),0);
  await page.click('#collapse');assert.equal(await page.locator('#card-iron details[open]').count(),0);
  const path='knowledge.json#/details/iron/intake/guide/0/rules/0/text';
  const anchor=nodeId(path);
  await page.evaluate(id=>location.hash=id,anchor);
  await page.waitForFunction(id=>{const node=document.getElementById(id);return node?.closest('details').open&&node.closest('article').hidden===false;},anchor);
  assert.equal(await page.inputValue('#query'),'');
  assert((await page.locator('#selected-path').textContent()).includes(path));
  await page.screenshot({path:resolve(qa,'iron.png')});
  await page.evaluate(()=>location.hash='card-iron');
  await page.waitForFunction(()=>location.hash==='#card-iron');
  await page.selectOption('#category','symptoms');
  await page.locator('.toc a[href="#card-iron"]').click();
  assert(await page.locator('#card-iron').isVisible(),'same hash link restores a filtered-out card');
  await page.setViewportSize({width:390,height:844});
  await page.evaluate(id=>location.hash=id,anchor);
  await page.waitForFunction(id=>document.getElementById(id)?.getBoundingClientRect().top<100,anchor);
  assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),'mobile layout has no horizontal overflow');
  await page.screenshot({path:resolve(qa,'mobile.png')});
  assert.deepEqual(errors,[],'no browser script errors');assert.deepEqual(network,[],'reading is fully offline');
  const report={version:manifest.version,snapshotId:manifest.snapshotId,scalarFieldsCompared:fields.length,internalLinksValid:true,filtersAndAnchors:'passed',offline:true,mobileWidth:390,scriptErrors:errors,visualReview:false};
  await writeFile(resolve(qa,'checks.json'),JSON.stringify(report,null,2)+'\n');
  console.log(JSON.stringify({...report,output,qa},null,2));
} finally {await browser.close();}
