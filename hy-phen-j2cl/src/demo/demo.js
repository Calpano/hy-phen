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
  'bg': 'Сричкопренасянето прави тесните колони значително по-удобни за четене. Без него двустранно подравненият '
      + 'текст изглежда неравномерен, особено когато съдържа необикновено дълги думи.',
  'hr': 'Rastavljanje riječi znatno poboljšava čitljivost uskih stupaca. Bez njega obostrano poravnati tekst '
      + 'izgleda neujednačeno, osobito kada sadrži neuobičajeno dugačke riječi poput najneobičnijih stručnih '
      + 'naziva.',
  'cs': 'Dělení slov výrazně zlepšuje čitelnost úzkých sloupců. Bez něj vypadá text zarovnaný do bloku '
      + 'nerovnoměrně, zejména když obsahuje neobyčejně dlouhá slova, například nejneobhospodařovávatelnější.',
  'da': 'Orddeling gør smalle spalter betydeligt mere behagelige at læse. Uden den bliver mellemrummene '
      + 'uregelmæssige, især når teksten indeholder sammensatte ord som arbejdsløshedsunderstøttelse.',
  'et': 'Poolitamine muudab kitsad veerud märgatavalt loetavamaks. Ilma selleta jäävad sõnavahed ebaühtlaseks, '
      + 'eriti kui tekstis on pikki liitsõnu nagu keskkonnakaitseministeerium.',
  'el': 'Ο συλλαβισμός βελτιώνει σημαντικά την αναγνωσιμότητα των στενών στηλών. Χωρίς αυτόν, το στοιχισμένο '
      + 'κείμενο παρουσιάζει ακανόνιστα διαστήματα, ιδιαίτερα όταν περιέχει ασυνήθιστα μεγάλες λέξεις.',
  'ga': 'Is féidir focail fhada a roinnt ag deireadh na líne. Is gnách go mbíonn an téacs níos inléite dá bharr, '
      + 'go háirithe i gcolúin chaola ina bhfuil téarmaí idirnáisiúnta agus eolaíochta.',
  'lt': 'Žodžių kėlimas gerokai pagerina siaurų skilčių skaitomumą. Be jo abipusiai lygiuotas tekstas atrodo '
      + 'netolygus, ypač kai jame yra neįprastai ilgų žodžių, pavyzdžiui, nebeprisikiškiakopūsteliaujantiesiems.',
  'pl': 'Dzielenie wyrazów znacznie poprawia czytelność wąskich kolumn. Bez niego wyjustowany tekst wygląda '
      + 'nierównomiernie, zwłaszcza gdy zawiera wyjątkowo długie słowa, na przykład najniebezpieczniejszych.',
  'sk': 'Delenie slov výrazne zlepšuje čitateľnosť úzkych stĺpcov. Bez neho vyzerá text zarovnaný do bloku '
      + 'nerovnomerne, najmä keď obsahuje neobyčajne dlhé slová, napríklad najneobhospodarovateľnejší.',
  'sl': 'Deljenje besed občutno izboljša berljivost ozkih stolpcev. Brez njega je obojestransko poravnano besedilo '
      + 'videti neenakomerno, zlasti kadar vsebuje nenavadno dolge besede in strokovne izraze.',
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
