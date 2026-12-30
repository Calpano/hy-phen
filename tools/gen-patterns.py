#!/usr/bin/env python3
"""Makes the Java classes of the languages from TeX's hyphenation patterns.

    tools/gen-patterns.py              from the files in hy-phen/src/test/resources/patterns
    tools/gen-patterns.py --download   the same, after fetching the newest files of the tex-hyphen project

The patterns of a language become the smallest automaton that has them all: a trie in which equal subtrees are there
only once, as in TeX. It is written as digits to the base 92, each one an ASCII character from '#' on, and read as it
is, without unpacking. Patterns.java reads it and describes the format; the two have to agree.
"""
import re
import sys
import urllib.request
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / 'hy-phen/src/test/resources/patterns'
TARGET = ROOT / 'hy-phen/src/main/java/com/calpano/hyphen'
URL = 'https://raw.githubusercontent.com/hyphenation/tex-hyphen/master/hyph-utf8/tex/generic/hyph-utf8/patterns/tex/'

# file, class, name, letters that stay together at the start and the end of a word, copyright
LANGUAGES = [
    ('de-1996', 'German', 'German, in the spelling since 1996', 2, 2,
     '2013-2024 Stephan Hennig, Werner Lemberg, G\u00fcnter Milde, Sander van Geloven, Georg Pfeiffer, Gisbert W. Selke, '
     'Tobias Wendorf, Keno Wehr. MIT License'),
    ('en-us', 'AmericanEnglish', 'American English', 2, 3,
     '1990, 2004, 2005 Gerard D.C. Kuiken. Copying and distribution of this file, with or without modification, are '
     'permitted in any medium without royalty provided the copyright notice and this notice are preserved'),
    ('en-gb', 'BritishEnglish', 'British English', 2, 3,
     '1992, 1996, 2005, 2016 Dominik Wujastyk, Graham Toal. MIT License'),
    ('fr', 'French', 'French', 2, 2,
     '1994-2002 Daniel Flipo, Bernard Gaulle, 2016 Arthur Reutenauer. MIT License'),
    ('es', 'Spanish', 'Spanish', 2, 2,
     '1993, 1997 Javier Bezos, 2001-2019 Javier Bezos, CervanTeX. MIT License'),
    ('it', 'Italian', 'Italian', 2, 2, '2008-2011 Claudio Beccari. MIT License'),
    ('nl', 'Dutch', 'Dutch', 2, 2, '1996 Piet Tutelaers. MIT License'),
    ('pt', 'Portuguese', 'Portuguese', 2, 3,
     '1987, 1994, 1996, 2015 Pedro J. de Rezende, 1996, 2015 J. Joao Dias Almeida, 2024 Leonardo Araujo, '
     'Aline Benevides. BSD 3-Clause License'),
]

# The format. The same numbers are in Patterns.java.
BASE = 92
FIRST = 35           # '#', the digit 0
SHORT_OUT = 86       # header of a node: outputs in one digit
LEAF = 34            # target of an edge: outputs in one digit
NEAR = LEAF + 1 + 5  # target of an edge: from here on, addresses in two digits
FAR = BASE - 20      # and from here on, in three
LIMIT = (BASE - FAR) * BASE * BASE
PART = 1 << 15       # how long the string constants are; the class file allows 65535 bytes


def read(tag):
    """Letters of each pattern and its numbers, one more than there are letters."""
    text = re.sub(r'%.*', '', (SOURCES / f'hyph-{tag}.tex').read_text('utf8'))

    def words(command):
        return [w for body in re.findall(r'\\' + command + r'\s*\{([^}]*)\}', text) for w in body.split()]

    patterns = {}
    for word in words('patterns'):
        letters, numbers = '', [0]
        for c in word:
            if c.isdigit():
                numbers[-1] = int(c)
            else:
                letters += c
                numbers.append(0)
        assert max(numbers) < 8, word
        # One without numbers does nothing. A hyphen is never in a word here, it is between two.
        if any(numbers) and '-' not in letters:
            assert patterns.setdefault(letters, tuple(numbers)) == tuple(numbers), word
    # An exception is a pattern for the whole word that wins over all others.
    for word in words('hyphenation'):
        letters, numbers = '.', [0, 0]
        for c in word:
            if c == '-':
                numbers[-1] = 9
            else:
                letters += c
                numbers.append(8)
        numbers[1] = numbers[-1] = 0
        letters, numbers = letters + '.', tuple(numbers + [0])
        if any(numbers):
            patterns[letters] = numbers
    return patterns


def output(numbers):
    """The numbers without zeros around them, after how far before the end of the match they start."""
    used = [i for i, n in enumerate(numbers) if n]
    return (len(numbers) - 1 - used[0],) + numbers[used[0]:used[-1] + 1]


def digits(value, count):
    out = []
    for _ in range(count):
        out.append(value % BASE)
        value //= BASE
    assert value == 0
    return out[::-1]


def encode(patterns):
    root = {}
    for letters, numbers in patterns.items():
        node = root
        for c in letters:
            node = node.setdefault(c, {})
        node[''] = output(numbers)

    # Equal subtrees once: a node is (output or None, ((letter, node), ...)).
    ids, nodes = {}, []

    def share(node):
        key = (node.get(''), tuple(sorted((c, share(n)) for c, n in node.items() if c)))
        if key not in ids:
            ids[key] = len(nodes)
            nodes.append(key)
        return ids[key]

    top = share(root)
    assert nodes[top][0] is None

    # Frequent letters and outputs get small numbers.
    letters = Counter(c for _, edges in nodes for c, _ in edges)
    alphabet = ''.join(sorted(letters, key=lambda c: (-letters[c], c)))
    assert 2 * len(alphabet) <= BASE, 'too many letters'
    leaf = [not edges for _, edges in nodes]
    counts = Counter(nodes[n][0] for _, edges in nodes for _, n in edges if leaf[n])
    counts.update(out for i, (out, _) in enumerate(nodes) if out and not leaf[i])
    outputs = sorted(counts, key=lambda o: (-counts[o], o))
    number = {o: i for i, o in enumerate(outputs)}

    # A node can directly follow one of those that lead to it, which then needs no address: such nodes make a chain.
    # The chains to which most edges lead come first, where addresses are short.
    degree = Counter(n for _, edges in nodes for _, n in edges)
    following, taken = {}, set()
    for i in range(len(nodes) - 1, -1, -1):
        free = [n for _, n in nodes[i][1] if not leaf[n] and n not in taken]
        if free:
            following[i] = min(free, key=lambda n: (degree[n], n))
            taken.add(following[i])
    heads = [i for i in range(len(nodes)) if not leaf[i] and i not in taken and i != top]

    def chain(i):
        while i is not None:
            yield i
            i = following.get(i)

    heads.sort(key=lambda i: (-max(degree[n] for n in chain(i)), i))
    order = [n for h in [top] + heads for n in chain(h)]

    def node(i, address):
        out, edges = nodes[i]
        if out is None:
            code = [0]
        elif number[out] < SHORT_OUT:
            code = [number[out] + 1]
        else:
            code = digits((SHORT_OUT + 1) * BASE + number[out] - SHORT_OUT, 2)
        edges = sorted(edges, key=lambda e: (e[1] == following.get(i), alphabet.index(e[0])))
        # two letters may lead to the node that follows; only the last needs no address
        for k, (c, n) in enumerate(edges):
            last = k == len(edges) - 1
            code.append(2 * alphabet.index(c) + last)
            if leaf[n]:
                o = number[nodes[n][0]]
                code += [o + 1] if o < LEAF else digits((LEAF + 1) * BASE + o - LEAF, 2)
            elif last and n == following.get(i):
                code.append(0)
            elif address[n] < (FAR - NEAR) * BASE:
                code += digits(NEAR * BASE + address[n], 2)
            else:
                code += digits(FAR * BASE * BASE + min(address[n], LIMIT - 1), 3)
        return code

    # Shorter addresses move nodes to the front, which makes more addresses short.
    address = {i: LIMIT - 1 for i in order}
    while True:
        at, moved = 0, {}
        for i in order:
            moved[i] = at
            at += len(node(i, address))
        if moved == address:
            break
        address = moved
    assert max(address.values()) < LIMIT, 'too many patterns'
    assert len(outputs) <= min(SHORT_OUT, LEAF) + 5 * BASE

    code = [d for i in order for d in node(i, address)]
    # The outputs, after a table of where each one is.
    table, bodies = [], []
    for o in outputs:
        table += digits(2 * len(outputs) + len(bodies), 2)
        bodies += [o[0], len(o) - 1, *o[1:]]
    return alphabet, ''.join(chr(FIRST + d) for d in code), ''.join(chr(FIRST + d) for d in table + bodies)


def literal(text):
    return '"' + ''.join('\\\\' if c == '\\' else c if ' ' <= c <= '~' else '\\u%04x' % ord(c) for c in text) + '"'


def constant(text, indent):
    lines = [literal(text[i:i + 100]) for i in range(0, len(text), 100)]
    return ('\n' + ' ' * indent + '+ ').join(lines)


def wrap(text, prefix, width=118):
    lines, line = [], prefix
    for word in text.split():
        if len(line) + 1 + len(word) > width:
            lines.append(line)
            line = prefix
        line += ' ' + word
    return '\n'.join(lines + [line])


def main():
    if '--download' in sys.argv:
        for tag, *_ in LANGUAGES:
            with urllib.request.urlopen(f'{URL}hyph-{tag}.tex') as response:
                (SOURCES / f'hyph-{tag}.tex').write_bytes(response.read())
    for tag, name, title, start, end, notice in LANGUAGES:
        patterns = read(tag)
        alphabet, code, outputs = encode(patterns)
        parts = [code[i:i + PART] for i in range(0, len(code), PART)]
        body = ',\n            '.join(constant(p, 20) for p in parts)
        (TARGET / f'{name}.java').write_text(f'''package com.calpano.hyphen;

/**
 * {title}. GENERATED by tools/gen-patterns.py, do not edit.
 *
{wrap(f'<p>Converted from hyph-{tag}.tex of the project tex-hyphen, https://github.com/hyphenation/tex-hyphen. Copyright (c) {notice}.', ' *')}
 */
public final class {name} {{

    private static final Hyphenator HYPHENATOR = new Hyphenator(new Patterns(
            {literal(alphabet)},
            {constant(outputs, 20)},
            {body}), {start}, {end});

    private {name}() {{}}

    public static Hyphenator hyphenator() {{
        return HYPHENATOR;
    }}
}}
''', 'utf8')
        print(f'{name}: {len(patterns)} patterns, {len(code) + len(outputs)} characters')


if __name__ == '__main__':
    main()
