import assert from 'node:assert/strict';

export function validateFoodProducts(data) {
  const ref=id=>assert.ok(data.sources[id]?.url,`Missing source: ${id}`);
  const range=r=>assert.ok(Number.isFinite(r?.min)&&Number.isFinite(r?.max)&&r.min>=0&&r.max>=r.min,'Invalid food amount/range');
  let rows=0,converted=0,tables=0;
  const missing=[];
  for(const [id,{foods:f}] of Object.entries(data.details)) {
    assert.match(f.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
    assert.ok(Array.isArray(f.entries),`${id}: structured foods`);
    if(!f.entries.length) {
      missing.push(id);
      assert.ok(f.tableNote.length>30&&f.evidenceNote.text.length>30);
      f.evidenceNote.sources.forEach(ref);
      assert.ok(!f.unit,`${id}: no invented quantitative unit`);
      continue;
    }
    tables++;assert.ok(f.unit);
    assert.equal(f.entries.length,6);
    assert.equal(new Set(f.entries.map(r=>r.id)).size,f.entries.length);
    for(const r of f.entries) {
      rows++;range(r.amount);
      assert.ok(r.id&&r.name&&r.portion.label&&r.sources.length);
      r.sources.forEach(ref);
      for(const source of r.sources)assert.ok(f.sources.includes(source));
      const p=r.portion;
      if(Object.hasOwn(p,'massGrams')) {
        converted++;assert.ok(p.massGrams>0&&p.originalMass>0);
        assert.ok(['g','oz'].includes(p.originalMassUnit));
        assert.equal(p.massGrams,p.originalMass*(p.originalMassUnit==='oz'?28.349523125:1));
        range(r.per100g);
        for(const bound of ['min','max'])assert.equal(r.per100g[bound],r.amount[bound]*100/p.massGrams);
      } else {
        assert.ok(!Object.hasOwn(r,'per100g'),`${id}/${r.id}: do not guess portion mass`);
      }
      assert.ok(!Object.hasOwn(r,'percentDailyValue'),'US adult %DV must not become an age-specific norm');
    }
  }
  assert.equal(tables,27);assert.equal(rows,162);
  assert.deepEqual(missing.sort(),['chloride','sulfur']);
  const food=(id,row)=>data.details[id].foods.entries.find(r=>r.id===row);
  assert.equal(data.details['vitamin-a'].foods.unit,'мкг RAE');
  assert.equal(food('vitamin-a','liver').amount.min,6582);
  assert.equal(data.details['vitamin-b3'].foods.unit,'мг ниацина');
  assert.equal(data.details['vitamin-b9'].foods.unit,'мкг DFE');
  assert.equal(data.details['vitamin-e'].foods.unit,'мг α-токоферола');
  assert.equal(data.details.copper.foods.unit,'мкг');
  assert.equal(food('copper','liver').amount.min,12400);
  assert.deepEqual(food('fluoride','tea').amount,{min:.07,max:1.5});
  assert.deepEqual(food('sodium','ham').amount,{min:920,max:950});
  assert.equal(food('iodine','nori').per100g.min,2320);
  assert.ok(data.details['vitamin-c'].foods.entries.every(r=>!r.per100g));
  assert.match(food('vitamin-d','uv-mushrooms').name,/УФ/);
  assert.match(food('vitamin-d','milk').name,/обогащённое/);
  assert.match(food('vitamin-k','natto').note,/MK-7/);

  const products=data.products.filter(p=>p.evidenceType==='official-label');
  assert.equal(products.length,23);assert.equal(data.products.length,45);
  for(const p of products) {
    assert.ok(p.composition.length>15&&p.ageNote.length>15);
    assert.ok(['oral','topical'].includes(p.route));
    assert.match(p.status,/Наличие.*не проверено/);
    assert.equal(p.checkedAt,data.sources[p.source].checkedAt);
    ref(p.compositionSource);
  }
  const product=id=>data.products.find(p=>p.id===id);
  assert.deepEqual(product('iodomarin-ru').nutrients,['iodine']);
  assert.deepEqual(product('solgar-d-ru').nutrients,['vitamin-d']);
  assert.deepEqual(new Set(product('doppel-b-ru').nutrients),new Set(['vitamin-b1','vitamin-b2','vitamin-b3','vitamin-b5','vitamin-b6','vitamin-b7','vitamin-b9','vitamin-b12']));
  assert.deepEqual(product('solgar-selenium-ru').nutrients,['selenium','calcium','phosphorus']);
  assert.deepEqual(product('solgar-k-ru').nutrients,['vitamin-k','calcium']);
  assert.match(product('solgar-msm-ru').note,/не дозированная «элементарная сера»/);
  assert.equal(product('elmex-rinse-ru').route,'topical');
  assert.deepEqual(product('elmex-rinse-ru').nutrients,['fluoride']);
  assert.match(product('elmex-rinse-ru').note,/Не глотать/);
  assert.deepEqual(product('regidron-ru').regions,['ru']);
  assert.deepEqual(product('regidron-ua').regions,['ua']);
  assert.match(product('regidron-ru').ageNote,/12 лет.*40 кг/);
  assert.match(product('regidron-ua').ageNote,/6 месяцев/);
  assert.ok(!product('regidron-ua').ageNote.includes('12 лет'));
  assert.match(product('regidron-ru').company,/Испания.*Россия/);
  assert.match(product('magne-b6-ru').ageNote,/6 лет.*20 кг/);
  assert.match(product('maltofer-drops-ru').composition,/В 1 мл: железо 50 мг/);
  const restored={
    'magnerot-ru':['magnesium'],
    'folic-nine-ru':['vitamin-b9'],
    'solgar-calcium-mag-d3-ru':['calcium','magnesium','vitamin-d'],
    'doppel-mag-b-ru':['magnesium','vitamin-b1','vitamin-b6','vitamin-b9','vitamin-b12'],
    'doppel-q10-ru':['potassium','magnesium','vitamin-b2']
  };
  for(const [id,nutrients] of Object.entries(restored)) {
    const p=product(id);assert.ok(p,id);
    assert.deepEqual(p.nutrients,nutrients,id+' active ingredients');
    assert.deepEqual(p.regions,['ru']);assert.equal(p.checkedAt,'2026-12-05');
    for(const key of ['source','compositionSource'])assert.equal(data.sources[p[key]].checkedAt,p.checkedAt);
  }
  assert.match(product('magnerot-ru').composition,/500 мг.*32,8 мг магния/);
  assert.match(product('magnerot-ru').ageNote,/до 18 лет/);
  assert.match(product('folic-nine-ru').composition,/400 мкг \(0,4 мг\)/);
  assert.match(product('solgar-calcium-mag-d3-ru').composition,/В 1 таблетке.*200 мг.*100 мг.*2 мкг \(80 МЕ/);
  assert.notEqual(product('solgar-calcium-mag-d3-ru').source,product('solgar-calcium-mag-d3-ru').compositionSource);
  assert.match(product('doppel-mag-b-ru').composition,/В 1 таблетке.*400 мг.*B1 4,2 мг.*B6 5 мг.*600 мкг.*B12 5 мкг/);
  assert.match(product('doppel-q10-ru').composition,/В 2 таблетках.*600 мг.*200 мг.*2,2 мг.*20 мг.*1 таблетку: 300 мг, 100 мг, 1,1 мг и 10 мг/);
  console.log(`Foods: ${tables} tables / ${rows} rows, ${converted} explicit-mass conversions, 2 evidence notes; products: ${products.length} new regional label records pass.`);
}
