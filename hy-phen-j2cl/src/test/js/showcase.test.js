const { test } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');

const target = path.join(__dirname, '../../../target');
const read = (name) => fs.readFileSync(path.join(target, name), 'utf8');
require(path.join(target, 'js/showcase.js'));

for (const tag of ['de-1996', 'en-us', 'en-gb', 'fr', 'es', 'it', 'nl', 'pt',
  'bg', 'cs', 'da', 'et', 'el-monoton', 'ga', 'hr', 'lt', 'pl', 'sk', 'sl']) {
  test(`JavaScript hyphenates ${tag} as the JVM does`, () => {
    assert.equal(globalThis.showcase.text(tag, read(`${tag}-text.txt`)), read(`${tag}-jvm.txt`));
  });
}

test('JavaScript hyphenates Portable Text as the JVM does', () => {
  const json = fs.readFileSync(path.join(__dirname, 'portable-text.json'), 'utf8');
  assert.equal(globalThis.showcase.portableText('de', json), read('portable-text-jvm.txt'));
});

test('the demo hyphenates, with exceptions or without', () => {
  const { hyphenate } = globalThis.hyphen;
  assert.equal(hyphenate('de', 'Silbentrennung', '', '|'), 'Sil|ben|tren|nung');
  assert.equal(hyphenate('de', 'Silbentrennung Calpano', ' Silben-trennung, calpano ', '|'), 'Silben|trennung Calpano');
});

test('the demo page has all languages and all notices', () => {
  const page = fs.readFileSync(path.join(target, 'demo/index.html'), 'utf8');
  const script = fs.readFileSync(path.join(target, 'demo/demo.js'), 'utf8');
  const SAMPLES = new Function(`${script.match(/const SAMPLES = \{[^]*?\n\};/)[0]} return SAMPLES;`)();
  for (const [, tag] of page.matchAll(/<option value="([^"]+)"/g)) {
    assert.ok(globalThis.hyphen.hyphenate(tag, SAMPLES[tag] ?? '', '', '|').includes('|'), tag);
  }
  for (const [, link] of page.matchAll(/(?:href|src)="([^":]+)"/g)) {
    assert.ok(fs.existsSync(path.join(target, 'demo', link)), link);
  }
});
