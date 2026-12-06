import assert from 'node:assert/strict';

export function validateRegionalProducts(data) {
  const products=data.products.filter(p=>p.evidenceType==='regional-listing');
  assert.equal(products.length,12);
  const product=id=>products.find(p=>p.id===id);
  const evidence=new Set(['pharmacy-card','supplier-card','pharmacy-offers','unavailable']);
  for(const p of products) {
    assert.ok(evidence.has(p.marketEvidence),p.id);
    for(const key of ['composition','ageNote','note','company','status'])assert.ok(p[key]?.length>15,`${p.id}/${key}`);
    assert.equal(p.route,'oral');
    assert.equal(p.checkedAt,'2026-11-23');
    for(const ref of [p.source,p.compositionSource])assert.ok(data.sources[ref]?.url.startsWith('https://'),`${p.id}: source`);
    assert.equal(p.checkedAt,data.sources[p.source].checkedAt);
    assert.ok(!Object.hasOwn(p,'price')&&!Object.hasOwn(p,'stock'),'No timeless prices or stock in an offline snapshot');
    assert.ok(!Object.hasOwn(p,'ageIds'),'Product age filtering is deferred');
    assert.ok(!p.observedCities,'Country records do not imply city-level stock');
  }
  for(const region of ['ua','by'])assert.equal(products.filter(p=>p.regions.includes(region)).length,6,region);
  assert.match(product('maltofer-drops-by').status,/Минска.*нет в продаже.*не вывод.*всей Беларуси/);
  assert.equal(product('maltofer-drops-by').marketEvidence,'unavailable');
  assert.notEqual(product('maltofer-drops-by').source,product('maltofer-drops-by').compositionSource);
  for(const id of ['iodomarin-ua'])assert.deepEqual(product(id).nutrients,['iodine']);
  assert.deepEqual(product('calcium-d3-ua').nutrients,['calcium','vitamin-d']);
  assert.deepEqual(product('totema-ua').nutrients,['iron','manganese','copper']);
  assert.match(product('totema-ua').note,/питьевой раствор.*не инъекционная/);
  assert.deepEqual(product('gold-b-by').nutrients,['vitamin-b1','vitamin-b2','vitamin-b3','vitamin-b5','vitamin-b6','vitamin-b7','vitamin-b9','vitamin-b12']);
  assert.ok(!product('chela-ferr-by').nutrients.includes('magnesium'));
  assert.match(product('magne-b6-ua').composition,/48 мг.*470 мг/);
  assert.match(product('magne-b6-ua').ageNote,/от 6 лет.*20 кг/);
  assert.match(product('aquadetrim-ua').composition,/15 000 МЕ\/мл.*приблизительно 500 МЕ/);
  assert.match(product('aquadetrim-ua').company,/POLPHARMA.*Medana/);
  assert.match(product('calcium-d3-ua').composition,/500 мг.*1250 мг.*200 МЕ/);
  for(const id of ['maltofer-drops-ua','maltofer-drops-by'])assert.match(product(id).composition,/50 мг/);
  assert.match(product('chela-zinc-by').ageNote,/мальчиков старше 11 лет.*не распространяется/);
  console.log('Regional products: 12 records, 2 country filters, source types and formulation regressions pass.');
}
