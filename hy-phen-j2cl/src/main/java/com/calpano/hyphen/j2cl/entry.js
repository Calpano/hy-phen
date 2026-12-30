/** The JavaScript entry: publishes the showcase as globalThis.showcase, and the demo as globalThis.hyphen. The names are quoted, so that Closure keeps them. */
goog.module('hyphen.entry');

const Demo = goog.require('hyphen.Demo');
const Showcase = goog.require('hyphen.Showcase');

globalThis['showcase'] = {
  'text': (tag, text) => Showcase.text(tag, text),
  'portableText': (tag, json) => Showcase.portableText(tag, json),
};

globalThis['hyphen'] = {
  'hyphenate': (tag, text, exceptions, hyphen) => Demo.hyphenate(tag, text, exceptions, hyphen),
};
