import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
const data = JSON.parse(readFileSync(new URL('../app/src/main/assets/nutrients.json', import.meta.url), 'utf8'));
assert.equal(data.schemaVersion, 1);
assert.match(data.reviewedAt, /^\d{4}-\d{2}-\d{2}$/);
assert.equal(data.items.length, 29);
assert.equal(new Set(data.items.map(item => item.id)).size, data.items.length);
const groups = { vitamin: 0, macro: 0, micro: 0 };
for (const item of data.items) {
  for (const key of ['id', 'name', 'code', 'subtitle', 'summary', 'group']) assert.ok(item[key]?.trim(), `${item.id}: missing ${key}`);
  assert.ok(item.group in groups, `Unknown group ${item.group}`);
  groups[item.group]++;
  assert.ok(Array.isArray(item.aliases) && item.aliases.length);
  assert.ok(item.source.title);
  const source = new URL(item.source.url);
  assert.equal(source.protocol, 'https:');
  assert.ok(['ods.od.nih.gov', 'medlineplus.gov'].includes(source.hostname));
}
assert.deepEqual(groups, { vitamin: 13, macro: 7, micro: 9 });
const manifest = readFileSync(new URL('../app/src/main/AndroidManifest.xml', import.meta.url), 'utf8');
assert.ok(!manifest.includes('uses-permission'), 'Offline app must not require permissions');
console.log('Catalog: 29 complete records, unique IDs, 13/7/9 groups, source URLs; no permissions.');
