/** The JavaScript entry: publishes the showcase as globalThis.showcase. The names are quoted, so that Closure keeps them. */
goog.module('hyphen.entry');

const Showcase = goog.require('hyphen.Showcase');

globalThis['showcase'] = {
  'text': (tag, text) => Showcase.text(tag, text),
  'portableText': (tag, json) => Showcase.portableText(tag, json),
};
