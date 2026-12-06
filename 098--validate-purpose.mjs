import assert from 'node:assert/strict';

export function validatePurpose(data) {
  const statuses = new Set(['established', 'compound-functions', 'beneficial', 'uncertain']);
  let roleCount = 0;
  for (const [id, {purpose: p}] of Object.entries(data.details)) {
    assert.match(p.reviewedAt, /^\d{4}-\d{2}-\d{2}$/);
    assert.ok(statuses.has(p.roleStatus), `${id}: distinguish established roles from uncertainty`);
    assert.ok(Array.isArray(p.roles), `${id}: missing roles`);
    const points = [...p.roles, p.interpretation, ...(p.evidenceNote ? [p.evidenceNote] : [])];
    assert.ok(p.interpretation, `${id}: explain how to interpret the biological role`);
    assert.equal(new Set(points.map(v => v.id)).size, points.length, `${id}: duplicate anchors`);
    for (const point of points) {
      assert.match(point.id, /^[a-z][a-z0-9-]*$/);
      assert.ok(point.title?.length > 5 && point.text?.length > 50, `${id}/${point.id}: empty explanation`);
      assert.ok(point.sources?.length, `${id}/${point.id}: uncited claim`);
      for (const ref of point.sources) {
        assert.ok(p.sources.includes(ref), `${id}: source must appear in the card's source list`);
        assert.match(data.sources[ref]?.url ?? '', /^https:\/\//);
        assert.ok(data.sources[ref].checkedAt >= p.reviewedAt, `${id}: source review date mismatch`);
      }
      assert.ok(!('dose' in point) && !('score' in point), `${id}: purpose is not a prescribing rule`);
      assert.doesNotMatch(point.text, /\d+\s*(?:мг|мкг|МЕ)(?:\s|[.,;:]|$)/u, `${id}: avoid treatment doses in biological roles`);
    }
    if (p.roleStatus === 'uncertain') {
      assert.equal(p.roles.length, 0, `${id}: uncertain essentiality must not produce established roles`);
      assert.ok(p.evidenceNote, `${id}: uncertainty needs an explanation`);
    } else {
      assert.ok(p.roles.length >= 2, `${id}: needs distinct functions`);
    }
    roleCount += p.roles.length;
  }
  const purpose = id => data.details[id].purpose;
  assert.equal(purpose('chromium').roleStatus, 'uncertain');
  assert.match(purpose('chromium').evidenceNote.text, /незаменимость.*не подтверждена/);
  assert.equal(purpose('fluoride').roleStatus, 'beneficial');
  assert.match(purpose('fluoride').roles.map(r => r.text).join(' '), /контакт.*зуб/);
  assert.equal(purpose('sulfur').roleStatus, 'compound-functions');
  assert.match(purpose('sulfur').interpretation.text, /аминокислот.*отдельная норма.*не установлена/);
  assert.match(purpose('vitamin-b7').interpretation.text, /без дефицита мало/);
  assert.match(purpose('vitamin-b6').interpretation.text, /избыток.*повреждать нервы/);
  assert.match(purpose('vitamin-b12').interpretation.text, /достаточной обеспеченностью/);
  assert.match(purpose('vitamin-d').interpretation.text, /ещё не доказывают/);
  assert.match(purpose('molybdenum').interpretation.text, /не доказывают.*детокса/);
  console.log(`Purpose: ${Object.keys(data.details).length} cards, ${roleCount} roles, cited interpretation and explicit chromium uncertainty pass.`);
}
