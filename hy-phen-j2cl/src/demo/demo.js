/* The demo page: shows a text without and with the hyphens of hy-phen (globalThis.hyphen, from showcase.js). */
(() => {
'use strict';

const SAMPLES = {
  'de': 'Die Donaudampfschifffahrtsgesellschaft veröffentlichte überraschend umfangreiche Sicherheitsbestimmungen. '
      + 'Zusammengesetzte Hauptwörter sind im Deutschen beliebig lang, und kein Wörterbuch kennt alle. Trotzdem findet '
      + 'die Silbentrennung fast immer die richtigen Stellen.',
  'en-US': 'Hyphenation makes narrow columns considerably more comfortable to read. Without it, justified paragraphs '
      + 'develop unattractive rivers of whitespace, particularly when unusually complicated terminology appears.',
  'en-GB': 'Hyphenation makes narrow columns considerably more comfortable to read. British typographers traditionally '
      + 'divide words according to their etymology, whereas American dictionaries generally follow the pronunciation.',
  'nl': 'Afbreken maakt smalle kolommen aanzienlijk prettiger leesbaar. Samengestelde woorden zoals '
      + 'arbeidsongeschiktheidsverzekering en verantwoordelijkheidsgevoel passen anders nauwelijks op een regel.',
  'fr': 'La division des mots améliore considérablement la lisibilité des colonnes étroites. Sans elle, les paragraphes '
      + 'justifiés présentent des espacements irréguliers, particulièrement lorsque l’administration communique.',
  'it': 'La sillabazione migliora notevolmente la leggibilità delle colonne strette. Senza di essa, i paragrafi '
      + 'giustificati presentano spaziature irregolari, soprattutto quando l’amministrazione comunica precipitosamente.',
  'pt': 'A hifenização melhora consideravelmente a legibilidade das colunas estreitas. Sem ela, os parágrafos '
      + 'justificados apresentam espaçamentos irregulares, principalmente com palavras extraordinariamente compridas.',
  'es': 'La división de palabras mejora considerablemente la legibilidad de las columnas estrechas. Sin ella, los párrafos '
      + 'justificados presentan espacios irregulares, especialmente con palabras extraordinariamente largas.',
};

const SOFT_HYPHEN = '\u00ad';
const $ = (id) => document.getElementById(id);
const text = $('text');
const language = $('language');

/** How many lines there are in a column. */
function lines(column) {
  const range = document.createRange();
  range.selectNodeContents(column);
  const count = Math.round(range.getBoundingClientRect().height / parseFloat(getComputedStyle(column).lineHeight));
  return count === 1 ? '1 line' : `${count} lines`;
}

function show() {
  const plain = text.value.replaceAll(SOFT_HYPHEN, '');
  const hyphenated = globalThis.hyphen.hyphenate(language.value, plain, $('exceptions').value, SOFT_HYPHEN);
  $('without').textContent = plain;
  if ($('all').checked) {
    // A visible dot, with the place to break after it.
    $('with').replaceChildren(...hyphenated.split(SOFT_HYPHEN).flatMap((part, i) => {
      if (i === 0) {
        return [part];
      }
      const dot = document.createElement('span');
      dot.className = 'break';
      dot.textContent = '·';
      return [dot, SOFT_HYPHEN + part];
    }));
  } else {
    $('with').textContent = hyphenated;
  }
  measure();
}

function measure() {
  document.documentElement.style.setProperty('--column', `${$('width').value}px`);
  document.body.classList.toggle('justify', $('justify').checked);
  $('width-value').value = `${$('width').value} px`;
  for (const id of ['without', 'with']) {
    $(`${id}-lines`).textContent = lines($(id));
  }
}

/** Another language brings its sample, unless the text is one's own. */
function choose() {
  if (text.value === '' || Object.values(SAMPLES).includes(text.value)) {
    text.value = SAMPLES[language.value];
  }
  for (const element of [text, $('without'), $('with')]) {
    element.lang = language.value;
  }
  show();
}

language.addEventListener('change', choose);
for (const id of ['text', 'exceptions', 'all']) {
  $(id).addEventListener('input', show);
}
for (const id of ['width', 'justify']) {
  $(id).addEventListener('input', measure);
}
window.addEventListener('resize', measure);
choose();
})();
