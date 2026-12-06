import assert from 'node:assert/strict';

export function validateDeficiency(data) {
  const ref=id=>assert.ok(data.sources[id]?.url,`Missing clinical source: ${id}`);
  const kinds=new Set(['Редкий или выраженный дефицит','Описано при дефиците','При снижении уровня или выраженном дефиците',
    'Длительное недостаточное поступление','Фактор риска, не диагноз','Неспецифичная связь','Связь требует отдельной оценки']);
  for(const [id,{deficiency:d}] of Object.entries(data.details)) {
    assert.match(d.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
    assert.ok(d.context.length>10);
    assert.deepEqual(d.guide.map(p=>p.id),['manifestations','consequences','evaluation']);
    for(const p of d.guide) {
      assert.ok(p.title&&p.text.length>80&&p.sources.length,`${id}/${p.id}: substantive, cited explanation`);
      p.sources.forEach(ref);
      p.sources.forEach(r=>assert.ok(d.sources.includes(r)));
      assert.ok(!('dose' in p)&&!('score' in p));
    }
  }
  assert.equal(data.symptoms.length,59);
  const urgent=data.symptoms.filter(s=>s.urgency);
  assert.equal(urgent.length,9);
  for(const s of data.symptoms) {
    assert.ok(s.contextSources.length,`${s.id}: context or urgency needs sources`);
    assert.match(s.reviewedAt,/^\d{4}-\d{2}-\d{2}$/);
    s.contextSources.forEach(ref);
    if(s.urgency)assert.deepEqual(s.links,[],'Urgent complaint must not suggest nutrients');
    else assert.ok(s.alternatives.length>70,`${s.id}: needs meaningful interpretation`);
    for(const l of s.links) {
      assert.ok(kinds.has(l.context),`${s.id}/${l.nutrientId}: missing clinical context`);
      assert.ok(!('probability' in l)&&!('score' in l)&&!('dose' in l));
    }
  }
  const s=id=>data.symptoms.find(s=>s.id===id);
  const text=id=>data.details[id].deficiency.guide.map(p=>p.text).join(' ');
  for(const id of ['sulfur','chromium','manganese','molybdenum','selenium'])
    assert.ok(!data.symptoms.some(s=>s.links.some(l=>l.nutrientId===id)),`${id}: do not infer a routine deficiency syndrome`);
  assert.match(text('chromium'),/не доказали/);
  assert.match(text('manganese'),/надёжный набор симптомов не установлен/);
  assert.match(text('molybdenum'),/кофактора.*не просто недостаток/s);
  assert.match(text('selenium'),/Причины многофакторные/);
  assert.match(text('sodium'),/избытке воды/);
  assert.match(text('calcium'),/не оценивает запасы костей/);
  assert.match(text('vitamin-b12'),/без анемии/);
  assert.match(text('iron'),/до падения гемоглобина/);
  assert.match(text('vitamin-b9'),/сохранив поражение нервов/);
  assert.equal(s('dry-eyes').links[0].context,'Фактор риска, не диагноз');
  assert.equal(s('restless-legs').links[0].nutrientId,'iron');
  assert.ok(s('cramps').links.some(l=>l.nutrientId==='calcium'));
  assert.ok(s('numbness').links.some(l=>l.nutrientId==='calcium'));
  assert.ok(s('weakness').links.some(l=>l.nutrientId==='magnesium'));
  assert.deepEqual(s('smell-loss').links.map(l=>l.nutrientId),['zinc']);
  assert.ok(s('child-infections').childOnly&&s('child-development').childOnly);
  assert.ok(!s('first-seizure').childOnly&&!s('sudden-confusion').childOnly);
  assert.deepEqual(s('first-seizure').contextSources,['clinical-seizure']);
  assert.deepEqual(s('sudden-confusion').contextSources,['clinical-confusion']);
  assert.deepEqual(s('severe-breathlessness').contextSources,['clinical-breath']);
  assert.match(s('mouth-corners').hint,/уголках|соединения/);
  assert.match(s('taste').hint,/сладкое.*солёное/);
  assert.match(s('smell-loss').hint,/запахи и ароматы/);
  assert.match(s('child-development').hint,/не о росте/);
  console.log(`Deficiency: 29 cards / 87 cited explanations; 59 canonical complaints, 9 urgent, ${data.symptoms.reduce((n,s)=>n+s.links.length,0)} contextual links pass.`);
}
