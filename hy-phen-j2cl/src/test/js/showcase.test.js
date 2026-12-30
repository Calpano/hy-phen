const { test } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');

const target = path.join(__dirname, '../../../target');
const read = (name) => fs.readFileSync(path.join(target, name), 'utf8');
require(path.join(target, 'js/showcase.js'));

for (const tag of ['de-1996', 'en-us', 'en-gb', 'fr', 'es', 'it', 'nl', 'pt']) {
  test(`JavaScript hyphenates ${tag} as the JVM does`, () => {
    assert.equal(globalThis.showcase.text(tag, read(`${tag}-text.txt`)), read(`${tag}-jvm.txt`));
  });
}

test('JavaScript hyphenates Portable Text as the JVM does', () => {
  const json = fs.readFileSync(path.join(__dirname, 'portable-text.json'), 'utf8');
  assert.equal(globalThis.showcase.portableText('de', json), read('portable-text-jvm.txt'));
});
