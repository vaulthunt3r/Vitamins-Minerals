import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {validateFoodProducts} from './validate-food-products.mjs';
import {validateDeficiency} from './validate-deficiency.mjs';
import {validateRegionalProducts} from './validate-regional-products.mjs';
import {validatePurpose} from './validate-purpose.mjs';
import {validateForms} from './validate-forms.mjs';
const asset=name=>JSON.parse(readFileSync(new URL('../app/src/main/assets/'+name,import.meta.url),'utf8'));
const data=asset('knowledge.json'), base=asset('nutrients.json');
const ids=new Set(base.items.map(n=>n.id));
const ref=id=>assert.ok(data.sources[id]?.url,`Missing source: ${id}`);
assert.equal(Object.keys(data.details).length,29);
assert.equal(data.ages.length,10);
for(const id of ids) {
  const d=data.details[id];
  for(const key of ['purpose','intake','norms','deficiency','foods','forms','losses','synergy','facts']) {
    assert.ok(d[key],`${id}: missing ${key}`);
    if(key!=='norms') assert.ok(d[key].text.length>20,`${id}/${key}: empty text`);
    assert.ok(d[key].sources.length);d[key].sources.forEach(ref);
  }
  assert.equal(d.norms.byAge.length,data.ages.length);
  d.norms.byAge.forEach((n,i)=>{
    assert.equal(n.ageId,data.ages[i].id);assert.ok(n.type);
    assert.ok(n.rows.length);n.rows.flat().forEach(v=>assert.ok(v&&!v.includes('undefined')&&!v.includes('NaN')));
  });
}
assert.equal(new Set(data.symptoms.map(s=>s.id)).size,data.symptoms.length);
assert.ok(data.symptoms.length>=45);
const normalize=s=>s.toLocaleLowerCase('ru').replaceAll('ё','е').replace(/[^\p{L}\p{N}]+/gu,' ').trim();
const terms=new Map();
for(const s of data.symptoms) {
  assert.ok(s.name&&s.group);assert.ok(s.alternatives||s.urgency);
  assert.equal(new Set(s.links.map(l=>l.nutrientId)).size,s.links.length);
  for(const l of s.links){assert.ok(ids.has(l.nutrientId));assert.ok(l.explanation);ref(l.source);}
  if(s.urgency) assert.equal(s.links.length,0,'Urgent symptoms must not prescribe nutrients');
  assert.ok(Array.isArray(s.aliases)&&s.aliases.length>0,`${s.id}: search aliases`);
  for(const term of [s.name,...s.aliases]) {
    const key=normalize(term);assert.ok(key);
    assert.ok(!terms.has(key)||terms.get(key)===s.id,`Duplicate complaint label: ${term}`);terms.set(key,s.id);
  }
  s.contextSources.forEach(ref);
  assert.equal(new Set(s.questions.map(q=>q.id)).size,s.questions.length);
  for(const q of s.questions) {
    assert.match(q.id,/^[a-z-]+$/);assert.ok(q.prompt&&typeof q.multiple==='boolean');
    assert.ok(q.options.length>=2);assert.equal(new Set(q.options.map(o=>o.id)).size,q.options.length);
    for(const o of q.options){assert.match(o.id,/^[a-z-]+$/);assert.ok(o.label);}
  }
}
assert.equal(terms.get(normalize('бессонница')),'sleep');
assert.equal(terms.get(normalize('плохой сон')),'sleep');
assert.equal(terms.get(normalize('хроническая усталость')),'fatigue');
assert.equal(terms.get(normalize('облысение')),'hair-loss');
assert.notEqual(terms.get(normalize('снижение внимания')),terms.get(normalize('снижение памяти')));
assert.equal(data.symptoms.find(s=>s.id==='sleep').links.length,1);
assert.equal(data.symptoms.find(s=>s.id==='sleep').links[0].source,'b5-prof');
assert.equal(data.symptoms.find(s=>s.id==='sweet-craving').links.length,0);
assert.ok(!data.symptoms.find(s=>s.id==='hair-loss').links.some(l=>l.nutrientId==='selenium'));
assert.ok(data.symptoms.find(s=>s.id==='child-unresponsive').childOnly);
assert.equal(new Set(data.products.map(p=>p.id)).size,data.products.length);
for(const p of data.products){
  for(const key of ['name','kind','market','note','status','checkedAt'])assert.ok(p[key]);
  assert.ok(p.nutrients.length&&p.regions.length);p.nutrients.forEach(id=>assert.ok(ids.has(id)));
  p.regions.forEach(id=>assert.ok(data.regions.some(r=>r.id===id&&id!=='all')));
  ref(p.source);if(p.compositionSource)ref(p.compositionSource);
}
for(const r of data.regions.filter(r=>r.id!=='all'))assert.ok(data.products.some(p=>p.regions.includes(r.id)),r.id);
assert.match(data.products.find(p=>p.id==='tardiferon-by').status,/Наличие.*уточняют/);
assert.ok(data.products.find(p=>p.id==='supradin-ua').nutrients.includes('vitamin-k'));
assert.ok(!data.products.find(p=>p.id==='supradin-ru').nutrients.includes('vitamin-k'));
assert.ok(!data.products.find(p=>p.id==='osteoblock-by').nutrients.includes('magnesium'),'Excipients are not active nutrients');
// Regression cases at age boundaries and differing intake types/units.
const norm=(id,age)=>data.details[id].norms.byAge[age];
assert.deepEqual(norm('iron',0).rows,[['Для обоих полов','0,27 мг']]);
assert.equal(norm('iron',0).type,'AI');assert.equal(norm('iron',1).type,'RDA');
assert.deepEqual(norm('magnesium',5).rows.slice(0,2),[['Мужской пол','410 мг'],['Женский пол','360 мг']]);
assert.deepEqual(norm('magnesium',7).rows.slice(2),[['Беременность','360 мг'],['Кормление грудью','320 мг']]);
assert.deepEqual(norm('calcium',9).rows,[['Для обоих полов','1200 мг']]);
assert.deepEqual(norm('vitamin-b3',0).rows,[['Для обоих полов','2 мг']]);
assert.equal(norm('chromium',2).type,'Исторический AI');
assert.deepEqual(norm('sodium',2).rows,[['Для обоих полов','800 мг']]);
for(const s of Object.values(data.sources)){assert.equal(new URL(s.url).protocol,'https:');assert.match(s.checkedAt,/^\d{4}-\d{2}-\d{2}$/);}
// Every displayed intake rule needs its own source, including age-specific rules.
const expandedIds = ['calcium','iron','magnesium','vitamin-d'];
const newVitaminGuideIds=['vitamin-a','vitamin-e','vitamin-k','vitamin-b1','vitamin-b2','vitamin-b3','vitamin-b5','vitamin-b6','vitamin-b7'];
const guideIds = [...ids].sort();
assert.equal(data.schemaVersion,9);
assert.deepEqual(Object.keys(data.details).filter(id=>data.details[id].intake.guide).sort(),guideIds);
for(const id of guideIds) {
  const intake=data.details[id].intake, rules=intake.guide.flatMap(g=>g.rules);
  assert.match(intake.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
  assert.deepEqual(intake.guide.map(g=>g.id),['food','timing','forms','combinations','spacing','age','course']);
  assert.equal(new Set(rules.map(r=>r.id)).size,rules.length,`${id}: duplicate rule id`);
  assert.deepEqual(new Set(intake.sources),new Set(rules.flatMap(r=>r.sources)),`${id}: source index`);
  for(const g of intake.guide) {
    assert.ok(g.title&&g.rules.length);
    for(const r of g.rules) {
      assert.ok(r.text.length>20&&r.sources.length,`${id}/${r.id}: uncited rule`);
      r.sources.forEach(ref);
      if(r.ageIds) {
        assert.ok(r.ageIds.length);
        r.ageIds.forEach(age=>assert.ok(data.ages.some(a=>a.id===age)));
      }
    }
    for(const age of data.ages) {
      const visible=g.rules.filter(r=>!r.ageIds||r.ageIds.includes(age.id));
      assert.ok(visible.length,`${id}/${g.id}: empty for age ${age.id}`);
      if(g.id==='age') {
        assert.equal(visible.length,1,`${id}: conflicting age explanations`);
        assert.equal(visible[0].id,age.child?'child':'adult');
      }
    }
  }
}
const intakeRule=(id,ruleId)=>data.details[id].intake.guide.flatMap(g=>g.rules).find(r=>r.id===ruleId);
assert.deepEqual(intakeRule('magnesium','adult-meal').ageIds,['6','7','8','9'],'Adult treatment guidance must stay out of child profiles');
assert.match(intakeRule('iron','sulfate').text,/30 минут до еды.*2 часа после/);
assert.match(intakeRule('iron','polymaltose').text,/во время или сразу после еды/);
for(const id of ['iron','calcium'])assert.match(intakeRule(id,'thyroid').text,/не менее 4 часов до или после/);
assert.match(intakeRule('magnesium','antibiotic').text,/3 часов до магния.*2 часа до.*6 часов после/);
assert.match(intakeRule('magnesium','child').text,/старше 6 лет.*более 20 кг/);
assert.match(intakeRule('calcium','portion').text,/не суточная норма и не детская дозировка/);
assert.match(intakeRule('vitamin-b12','tablet-meal').text,/цианокобаламина.*между приёмами пищи/);
assert.match(intakeRule('vitamin-b12','route').text,/причине и тяжести/);
assert.match(intakeRule('vitamin-b9','b12-check').text,/лечением анемии.*а не основание откладывать/);
assert.match(intakeRule('vitamin-b9','methotrexate').text,/у взрослых.*другой день.*онкологические схемы.*не переносят/);
assert.deepEqual(intakeRule('vitamin-b9','methotrexate').ageIds,['6','7','8','9']);
assert.match(intakeRule('vitamin-b9','phenytoin').text,/не заменяет контроль/);
assert.match(intakeRule('vitamin-c','iron-medicine').text,/BSG и AGA различаются/);
assert.match(intakeRule('vitamin-c','oncology').text,/Универсального безопасного интервала.*не задаёт/);
assert.deepEqual(intakeRule('vitamin-c','adult-meal').ageIds,['6','7','8','9']);
assert.match(intakeRule('zinc','antibiotics').text,/антибиотик.*за 2 часа до цинка.*через 4–6 часов после него/);
assert.match(intakeRule('zinc','solvazinc-tetracycline').text,/минимум 3 часа.*нельзя.*сокращения/);
assert.match(intakeRule('zinc','iron').text,/добавках, а не причина исключать продукты/);
assert.match(intakeRule('zinc','penicillamine').text,/не менее 1 часа/);
assert.match(intakeRule('vitamin-a','retinoids').text,/гипервитаминоз.*Разнесение по часам не устраняет/);
assert.match(intakeRule('vitamin-a','units').text,/зависит от формы/);
assert.match(intakeRule('vitamin-e','units').text,/0,67 мг.*0,45 мг/);
assert.match(intakeRule('vitamin-e','bleeding').text,/риск кровотечения/);
assert.match(intakeRule('vitamin-k','warfarin').text,/аценокумароле.*Зелень автоматически не исключают/);
assert.match(intakeRule('vitamin-k','child').text,/взрослый БАД K2 её не заменяет/);
assert.match(intakeRule('vitamin-b1','meal').text,/с едой или без неё/);
assert.match(intakeRule('vitamin-b1','schedule').text,/не компенсируют двойной/);
assert.match(intakeRule('vitamin-b3','adult-meal').text,/обычные.*с едой.*пролонгированную.*после нежирного перекуса перед сном/);
assert.match(intakeRule('vitamin-b3','release').text,/не заменяют.*не дробят и не разжёвывают/);
assert.match(intakeRule('vitamin-b3','resins').text,/4–6 часов до или после/);
assert.match(intakeRule('vitamin-b6','adult').text,/12 мг.*предел общего поступления, не целевая доза/);
assert.match(intakeRule('vitamin-b6','parkinson').text,/допускает B6.*Не вводите общий запрет/);
assert.match(intakeRule('vitamin-b7','units').text,/1 мг = 1000 мкг/);
assert.match(intakeRule('vitamin-b7','lab-tests').text,/единого интервала для всех тестов.*нет/);
for(const id of ['vitamin-a','vitamin-e','vitamin-k'])assert.match(intakeRule(id,'orlistat').text,/за 2 часа до или через 2 часа после/);
for(const id of ['vitamin-b2','vitamin-b5'])assert.match(intakeRule(id,'known-interactions').text,/клинически значимых лекарственных взаимодействий/);
assert.match(intakeRule('potassium','adult-meal').text,/с едой или сразу после/);
assert.match(intakeRule('potassium','units').text,/39,1 мг K/);
assert.match(intakeRule('potassium','medicines').text,/Разнесение по часам не устраняет риск/);
assert.match(intakeRule('sodium','salt-units').text,/1 г.*400 мг/);
assert.match(intakeRule('sodium','dilution').text,/Dioralyte Natural.*200 мл.*не назначенный объём питья/);
assert.match(intakeRule('sodium','adult').text,/избытком воды/);
assert.match(intakeRule('chloride','ors-water').text,/только водой, не молоком или соком/);
assert.match(intakeRule('chloride','child').text,/младше двух лет.*медицинским наблюдением/);
assert.match(intakeRule('phosphorus','dissolve').text,/Phosphate Sandoz.*50–70 мл/);
assert.match(intakeRule('phosphorus','binders').text,/не пытайтесь компенсировать/);
assert.match(intakeRule('iodine','meal').text,/Йодомарин 200.*после еды/);
assert.match(intakeRule('iodine','small-children').text,/до трёх лет.*кипячёной воды/);
assert.match(intakeRule('copper','adult').text,/болезни Вильсона/);
assert.match(intakeRule('manganese','adult').text,/болезнях печени/);
assert.match(intakeRule('selenium','adult-meal').text,/исключает беременность, кормление и аллергию на дрожжи/);
assert.match(intakeRule('selenium','cisplatin').text,/польза добавки.*не установлена/);
assert.match(intakeRule('molybdenum','child').text,/кофактора.*отдельное заболевание/);
assert.match(intakeRule('sulfur','forms').text,/MSM.*нельзя приравнивать/);
assert.match(intakeRule('fluoride','oral-dairy').text,/за 1 час до и 1 час после/);
assert.match(intakeRule('fluoride','child').text,/FDA в США.*с трёх лет.*высоком риске.*не замена местной инструкции/);
assert.match(intakeRule('chromium','thyroid').text,/не установленный шестичасовой интервал/);
assert.match(intakeRule('chromium','diabetes').text,/риск гипогликемии/);
for(const age of data.ages) {
  const visible=(id)=>data.details[id].intake.guide.flatMap(g=>g.rules).filter(r=>!r.ageIds||r.ageIds.includes(age.id));
  assert.equal(visible('vitamin-c').some(r=>r.text.includes('Solgar')),!age.child);
  assert.equal(visible('vitamin-b9').some(r=>r.id==='methotrexate'),!age.child);
  for(const id of newVitaminGuideIds.filter(id=>id!=='vitamin-b1'))assert.equal(visible(id).some(r=>r.id==='adult-meal'),!age.child,`${id}: adult example leaked to child profile`);
  for(const ruleId of ['adult-schedule','release','resins'])assert.equal(visible('vitamin-b3').some(r=>r.id===ruleId),!age.child,`B3/${ruleId}: adult drug regimen leaked`);
  assert.equal(visible('vitamin-b6').some(r=>r.text.includes('12 мг')),!age.child,'Adult B6 limit must not become a child dose');
  assert.equal(visible('vitamin-k').some(r=>r.id==='infant-meal'),['0','1'].includes(age.id),'Infant K guidance must not replace older-child food guidance');
  for(const id of ['potassium','copper','selenium','molybdenum','chromium'])assert.equal(visible(id).some(r=>r.id==='adult-meal'),!age.child,`${id}: adult example leaked to children`);
  assert.equal(visible('iodine').some(r=>r.id==='small-children'),['0','1','2'].includes(age.id),'Iodine dissolution rule outside young-child profiles');
}
console.log(`Intake guides: ${guideIds.length} cards, 7 groups, 10 age profiles, per-rule citations and interval regressions pass.`);
// Factors describe distinct mechanisms; an exposure is not a diagnosis or dose.
const factorCards=Object.keys(data.details).filter(id=>data.details[id].losses.factors).sort();
assert.deepEqual(factorCards,[...ids].sort(),'Every nutrient must have a reviewed factors section');
let factorCount=0;
const kinds=new Set(['absorption','excretion','intake','need','status','synthesis','mixed','inactivation','dilution','utilization','antagonism','local']);
for(const id of factorCards) {
  const block=data.details[id].losses;
  assert.match(block.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
  assert.ok(Array.isArray(block.factors));
  assert.ok(block.factors.length||block.evidenceNote,'No empty section without an evidence explanation');
  if(block.evidenceNote) {
    assert.ok(block.evidenceNote.text?.length>=40,`${id}: missing evidence context`);
    assert.ok(block.evidenceNote.sources?.length,`${id}: missing evidence citations`);
    block.evidenceNote.sources.forEach(ref);
  }
  assert.equal(new Set(block.factors.map(f=>f.id)).size,block.factors.length);
  assert.deepEqual(new Set(block.sources),new Set([...block.factors.flatMap(f=>f.sources),...(block.evidenceNote?.sources||[])]));
  for(const f of block.factors) {
    factorCount++;
    assert.match(f.id,/^[a-z-]+$/);
    assert.ok(kinds.has(f.kind));
    for(const field of ['title','mechanism','effect','importance','action'])assert.ok(f[field]?.trim().length>=8,`${id}/${f.id}: missing ${field}`);
    assert.ok(f.sources.length,`${id}/${f.id}: missing citations`);
    f.sources.forEach(ref);
    assert.ok(!('dose' in f)&&!('score' in f),'Factors must not calculate treatment');
  }
}
const loss=(id,factorId)=>data.details[id].losses.factors.find(f=>f.id===factorId);
assert.equal(loss('magnesium','sweets-displacement').kind,'intake');
assert.equal(loss('magnesium','hyperglycemia').kind,'excretion');
assert.match(loss('magnesium','sweets-displacement').importance,/не доказательство/);
assert.match(loss('magnesium','hyperglycemia').importance,/разные ситуации/);
assert.match(loss('magnesium','caffeine').importance,/не доказывает.*хронический дефицит/);
assert.match(loss('iron','tea-coffee').action,/для кофе.*не установлен/);
assert.match(loss('calcium','caffeine').importance,/небольшой/);
assert.equal(loss('iron','growth-pregnancy').kind,'need');
assert.equal(loss('vitamin-d','low-sun').kind,'synthesis');
assert.match(loss('vitamin-d','low-sun').action,/Сохранять защиту от солнца/);
assert.equal(loss('vitamin-c','limited-produce').kind,'intake');
assert.match(loss('vitamin-c','limited-produce').importance,/не в доказанном.*сахаром/);
assert.equal(loss('vitamin-c','smoking').kind,'need');
assert.equal(loss('vitamin-c','hemodialysis').kind,'excretion');
assert.match(loss('vitamin-c','hemodialysis').action,/Не пытаться самостоятельно.*высокими дозами.*оксалатов/);
assert.match(loss('vitamin-c','large-supplement-doses').importance,/Меньшая доля.*не означает.*абсолютном количестве/);
assert.equal(loss('vitamin-b12','nitrous-oxide').kind,'inactivation');
assert.equal(loss('vitamin-b12','nitrous-oxide').mechanism,'Инактивация витамина');
assert.match(loss('vitamin-b12','nitrous-oxide').importance,/уровень B12.*не исключает/);
assert.match(loss('vitamin-b12','nitrous-oxide').action,/срочно.*медицинской оценкой/);
assert.match(loss('vitamin-b12','acid-suppressants').importance,/свободной форме.*нельзя полностью переносить/);
assert.match(loss('vitamin-b12','metformin').action,/самостоятельно его не отменять/);
assert.equal(loss('vitamin-b9','alcohol').kind,'mixed');
assert.equal(loss('vitamin-b9','sulfasalazine').kind,'absorption');
assert.match(loss('vitamin-b9','methotrexate').importance,/низкодозном.*онкологии различаются/);
assert.match(loss('vitamin-b9','malabsorption').action,/До подтверждения целиакии.*не исключать глютен/);
assert.match(loss('zinc','phytates').importance,/не повод исключать/);
assert.match(loss('zinc','iron-supplements').importance,/не основание убирать.*продукты/);
assert.equal(loss('zinc','thiazide-diuretics').kind,'excretion');
assert.match(loss('zinc','thiazide-diuretics').importance,/нельзя автоматически приписывать любому/);
assert.equal(loss('sodium','excess-water').kind,'dilution');
assert.match(loss('sodium','excess-water').importance,/не всегда.*нехватку соли/);
assert.equal(loss('chloride','water-retention').kind,'dilution');
assert.match(data.details.chloride.losses.evidenceNote.text,/диарее.*может даже повышаться/);
assert.match(loss('potassium','diuretics').importance,/Калийсберегающие.*повышать/);
assert.equal(loss('potassium','low-magnesium').kind,'excretion');
assert.equal(loss('vitamin-k','warfarin').kind,'antagonism');
assert.match(loss('vitamin-k','warfarin').action,/стабильное.*не исключать зелень/);
assert.equal(loss('iodine','goitrogens').kind,'utilization');
assert.match(loss('iodine','goitrogens').importance,/достаточным йодом.*разумные порции/);
assert.match(loss('iodine','limited-sources').action,/не увеличивая общее количество/);
assert.match(loss('vitamin-b7','raw-egg-white').importance,/готовые яйца не требуют исключения/);
assert.match(loss('vitamin-b1','bariatric-vomiting').action,/Оперативно связаться/);
assert.match(loss('phosphorus','antacids').action,/не противодействовать лечению добавками/);
assert.match(loss('copper','excess-zinc').importance,/не требуют исключения/);
assert.match(loss('copper','coeliac').action,/До обследования не исключать глютен/);
assert.equal(loss('fluoride','rinsing-after-brushing').kind,'local');
assert.match(loss('fluoride','rinsing-after-brushing').action,/не глотать.*Детям/);
assert.match(loss('fluoride','calcium-in-food').importance,/не повод исключать кальций/);
assert.match(loss('selenium','dialysis').importance,/не равно доказанному/);
assert.match(loss('manganese','iron-competition').importance,/не доказательство/);
assert.equal(data.details.chromium.losses.factors.length,0,'Do not manufacture chromium-loss guidance');
assert.match(data.details.chromium.losses.evidenceNote.text,/нет валидированного.*незаменимость.*обсуждается/);
for(const id of ['vitamin-b5','sulfur','manganese','molybdenum','chromium'])assert.ok(data.details[id].losses.evidenceNote,`${id}: evidence limits required`);
console.log(`Loss factors: ${factorCards.length} cards, ${factorCount} cited factors, mechanism and evidence-limit regressions pass.`);
// Mirrored combinations must agree; food absorption and supplement outcomes differ.
const synergyCards=Object.keys(data.details).filter(id=>data.details[id].synergy.combinations).sort();
assert.deepEqual(synergyCards,[...ids].sort());
const canonicalCombinations=new Map();
let combinationAppearances=0;
for(const id of synergyCards) {
  const block=data.details[id].synergy;
  assert.match(block.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
  assert.ok(block.combinations.length>=1,`${id}: a documented relationship or evidence limit is required`);
  assert.equal(new Set(block.combinations.map(c=>c.id)).size,block.combinations.length);
  assert.deepEqual(new Set(block.sources),new Set(block.combinations.flatMap(c=>c.points.flatMap(p=>p.sources))));
  for(const c of block.combinations) {
    combinationAppearances++;
    assert.match(c.id,/^[a-z0-9-]+$/);
    assert.ok(c.title&&c.context);
    assert.ok(['physiology','food','deficiency','limited','disputed','interaction'].includes(c.kind));
    assert.ok(c.nutrients.includes(id));
    assert.equal(new Set(c.nutrients).size,c.nutrients.length);
    c.nutrients.forEach(n=>assert.ok(ids.has(n),`Unknown combination nutrient: ${n}`));
    assert.deepEqual(c.points.map(p=>p.id),['role','evidence','together','practice']);
    for(const p of c.points) {
      assert.ok(p.title&&p.text?.length>=20&&p.sources?.length,`${c.id}/${p.id}: incomplete cited explanation`);
      p.sources.forEach(ref);
    }
    if(canonicalCombinations.has(c.id))assert.deepEqual(c,canonicalCombinations.get(c.id),`Contradictory mirrored combination ${c.id}`);
    else canonicalCombinations.set(c.id,c);
    assert.ok(!('dose' in c)&&!('score' in c),'Combinations must not prescribe doses');
  }
}
const combination=id=>canonicalCombinations.get(id);
const explanation=(id,pointId)=>combination(id).points.find(p=>p.id===pointId);
for(const c of canonicalCombinations.values()) for(const id of c.nutrients) {
  assert.deepEqual(data.details[id].synergy.combinations.find(item=>item.id===c.id),c,`${c.id}: missing reciprocal card ${id}`);
}
assert.equal(combination('iron-c-food').kind,'food');
assert.equal(combination('iron-c-medicine').kind,'disputed');
assert.ok(explanation('iron-c-medicine','evidence').sources.includes('synergy-iron-bsg'));
assert.ok(explanation('iron-c-medicine','evidence').sources.includes('synergy-iron-aga'));
assert.match(explanation('d-magnesium','evidence').text,/взрослых.*зависело от исходного/);
assert.match(explanation('d-calcium-k','together').text,/варфарине/);
assert.match(explanation('magnesium-b6','evidence').text,/общем анализе.*не показано.*подгруппе/);
assert.match(explanation('magnesium-b6','evidence').text,/Плацебо не было/);
assert.match(explanation('magnesium-potassium','together').text,/болезнях почек/);
assert.match(explanation('magnesium-calcium','together').text,/Магне B6.*не рекомендует одновременный/);
assert.match(explanation('iron-b9-b12','together').text,/анемии.*проверяют B12/);
assert.equal(combination('zinc-copper').kind,'interaction');
assert.match(explanation('zinc-iron','together').text,/не запрет.*пищевые/);
assert.match(explanation('b-homocysteine','evidence').text,/не гарантирует.*неоднородны/);
assert.match(explanation('iodine-selenium','evidence').text,/антител.*не равнозначно/);
assert.match(explanation('sulfur-molybdenum','together').text,/не доказывает/);
assert.match(explanation('fluoride-calcium','together').text,/лекарства внутрь.*не запрет/);
assert.match(explanation('rehydration-electrolytes','practice').text,/Не добавлять сахар, соль/);
assert.match(explanation('chromium-diabetes','evidence').text,/гипогликемия.*не доказательство/);
console.log(`Synergy: ${synergyCards.length} cards, ${canonicalCombinations.size} combinations / ${combinationAppearances} appearances, per-point citations and mirrored consistency pass.`);
// Facts preserve explicit scope for examples and age-dependent supplement limits.
const factCards=Object.keys(data.details).filter(id=>data.details[id].facts.tips).sort();
assert.deepEqual(factCards,[...ids].sort());
const allTips=new Map();
for(const id of factCards) {
  const block=data.details[id].facts;
  assert.match(block.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
  assert.ok(block.tips.length>=3);
  assert.deepEqual(new Set(block.sources),new Set(block.tips.flatMap(t=>[...t.sources,...(t.ageNotes||[]).flatMap(n=>n.sources)])));
  for(const t of block.tips) {
    assert.ok(!allTips.has(t.id),`Duplicate fact ID: ${t.id}`);
    allTips.set(t.id,t);
    assert.match(t.id,/^[a-z-]+$/);
    for(const key of ['title','text','practice'])assert.ok(t[key]?.length>=15,`${t.id}: missing ${key}`);
    assert.ok(t.sources.length);t.sources.forEach(ref);
    const noteAges=new Set();
    for(const n of t.ageNotes||[]) {
      assert.ok(n.text.length>20&&n.ageIds.length&&n.sources.length);
      n.sources.forEach(ref);
      for(const ageId of n.ageIds) {
        assert.ok(data.ages.some(a=>a.id===ageId),`Unknown fact age: ${ageId}`);
        assert.ok(!noteAges.has(ageId),`Overlapping age notes: ${t.id}/${ageId}`);
        noteAges.add(ageId);
      }
    }
    assert.ok(!('dose' in t)&&!('score' in t),'Facts must not calculate treatment');
  }
}
const factText=(id,age)=>{
  const t=allTips.get(id);
  return [t.text,t.practice,...(t.ageNotes||[]).filter(n=>n.ageIds.includes(age.id)).map(n=>n.text)].join(' ');
};
for(const age of data.ages) {
  const upper=factText('mg-upper-level',age);
  assert.equal(upper.includes('350 мг'),!age.child,`Adult supplement limit for ${age.id}`);
  assert.match(upper,/обычной пищи.*не включают/);
  if(age.child) {
    assert.match(factText('iron-teeth',age),/выплёвывать воду/);
    assert.match(factText('ca-milk-fat',age),/не является советом.*обезжиренное питание/);
  }
  assert.equal(factText('b-six-upper',age).includes('12 мг'),!age.child,`Adult B6 limit hidden for ${age.id}`);
}
assert.match(allTips.get('d-units').text,/перевод единиц, а не рекомендация/);
assert.match(allTips.get('d-units').practice,/нельзя переносить на другие витамины/);
assert.match(allTips.get('d-test').practice,/не требуется каждому без показаний/);
assert.match(allTips.get('mg-label').text,/470 мг.*48 мг/);
assert.match(allTips.get('ca-portion').text,/Условный пример.*не точное количество, которое усвоится/);
assert.match(allTips.get('iron-stool').practice,/дегтеобразный.*кровь.*срочной медицинской/);
assert.match(allTips.get('iron-ferritin').text,/не доказывает избыток/);
assert.match(allTips.get('biotin-lab').practice,/Единого срока отмены.*нет/);
assert.match(allTips.get('b-six-active').text,/всем формам.*пиридоксаль/);
assert.match(allTips.get('folate-anemia').practice,/не откладывать самостоятельно/);
assert.match(allTips.get('sodium-water').text,/воды.*не простой недостаток/);
assert.match(allTips.get('chromium-status').text,/не считает незаменимость.*доказанной.*AI/);
assert.match(allTips.get('fluoride-local').practice,/Не пересчитывать ppm/);
assert.match(allTips.get('molybdenum-cofactor').text,/не равнозначно/);
console.log(`Facts: ${factCards.length} cards, ${allTips.size} cited tips, 10 age profiles and interpretation limits pass.`);
console.log(`Knowledge: 29 complete cards × 10 ages, ${data.symptoms.length} symptoms, ${data.products.length} market records, references and safety regressions pass.`);
validateFoodProducts(data);
validateDeficiency(data);
validateRegionalProducts(data);
validatePurpose(data);
validateForms(data);
