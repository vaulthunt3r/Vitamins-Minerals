import assert from 'node:assert/strict';

export function validateForms(data) {
  let forms = 0;
  for (const [id, {forms: section}] of Object.entries(data.details)) {
    assert.match(section.reviewedAt, /^\d{4}-\d{2}-\d{2}$/);
    assert.ok(Array.isArray(section.guide) && section.guide.length, `${id}: missing form guide`);
    assert.equal(new Set(section.guide.map(p => p.id)).size, section.guide.length, `${id}: duplicate form anchors`);
    for (const item of section.guide) {
      assert.match(item.id, /^[a-z][a-z0-9-]*$/);
      assert.ok(item.title?.length > 5, `${id}: form needs a name`);
    }
    for (const point of [...section.guide, section.comparison, section.labelCheck]) {
      assert.ok(point?.text?.length > 40, `${id}: forms, evidence limits and label explanation required`);
      assert.ok(point.sources?.length, `${id}: uncited form statement`);
      for (const ref of point.sources) {
        assert.ok(section.sources.includes(ref), `${id}: citation missing from section sources`);
        assert.match(data.sources[ref]?.url ?? '', /^https:\/\//);
        assert.ok(data.sources[ref].checkedAt >= section.reviewedAt, `${id}: source review date mismatch`);
      }
      assert.ok(!('dose' in point) && !('rank' in point) && !('recommendedProduct' in point), `${id}: no automatic treatment or best-product ranking`);
    }
    forms += section.guide.length;
  }
  const section = id => data.details[id].forms;
  assert.match(section('chromium').comparison.text, /не подтверждает незаменимость/);
  assert.match(section('fluoride').labelCheck.text, /ppm.*нельзя.*суточную дозу/);
  assert.match(section('fluoride').guide[0].text, /не пищевые добавки для проглатывания/);
  assert.match(section('sulfur').comparison.text, /мало.*не считает возможным/);
  assert.match(section('magnesium').labelCheck.text, /элементарного магния/);
  assert.match(section('iron').labelCheck.text, /элементарное железо/);
  assert.match(section('potassium').labelCheck.text, /йодид.*источником йода/);
  assert.match(section('vitamin-b6').comparison.text, /избыток B6 способен повреждать нервы/);
  assert.match(section('vitamin-b12').guide.find(p => p.id === 'route').text, /не показывают преимущества подъязычных/);
  assert.match(section('vitamin-b9').labelCheck.text, /не две отдельные дозы/);
  for (const id of ['copper', 'manganese', 'molybdenum']) assert.match(section(id).comparison.text, /не приводит исследований|Данных.*нет|Исследований.*нет/);
  console.log(`Forms: ${Object.keys(data.details).length} cards, ${forms} explanations, cited comparisons, label checks and interpretation regressions pass.`);
}
