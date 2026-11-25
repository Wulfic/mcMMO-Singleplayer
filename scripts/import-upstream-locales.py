#!/usr/bin/env python3
"""Import upstream mcMMO's human translations into this port's locale files (TODO.md §93).

Upstream mcMMO (GPL-3.0, like this repo) ships community translations of ITS English. This port kept most of that
English and reworded or added the rest, so a translation is taken only where it still translates OUR text:

  taken     upstream's English for the key == ours, the translation is non-empty, differs from upstream's English,
            keeps the {n} placeholders (as a multiset: reordering is fine), has no other brace MessageFormat would
            read as an argument, writes only colour codes mcMMO renders, and has no doubled apostrophe (both
            loaders double ' before MessageFormat, so '' renders as two); a skill or sub-skill name holds no colour
            code English's lacks (upstream once put an ability's activation message in a name key).
  rejected  everything else, by reason, printed. A rejected key reads English in game until a human or the
            machine-translated section (L4) fills it.

Usage:
  scripts/import-upstream-locales.py --lang de            # dry run: what would be taken / rejected, and why
  scripts/import-upstream-locales.py --lang de --write    # write common/.../locale/locale_de.properties
  scripts/import-upstream-locales.py --all [--write]      # every language upstream ships
  scripts/import-upstream-locales.py --from DIR ...       # read upstream files from DIR instead of fetching
  scripts/import-upstream-locales.py --self-test

Upstream files are fetched from the PINNED commit below (raw.githubusercontent.com, nothing else is sent), so the
provenance line each file carries is a fact about what was read. --from takes the caller's word for it.

--write replaces everything ABOVE the machine-translated marker and keeps everything below it (the AI-made strings,
L4), except a machine string whose key now has a human translation: that one is dropped and listed. The section after
the corrected-by-hand marker (L8: a person's fix to any string) is kept verbatim, and a key it holds is never imported.
Dry run is the default; a real run refuses until the self-test passes. Exit 0 ok, 1 a check failed, 2 could not run.
"""
import argparse
import os
import re
import sys
import tempfile
import urllib.request

UPSTREAM = 'mcMMO-Dev/mcMMO'
COMMIT = '058279c148a65bd708dc85067d3858f6adde1173'
UPSTREAM_PATH = 'src/main/resources/locale'
RAW = 'https://raw.githubusercontent.com/{repo}/{commit}/{path}/locale_{suffix}.properties'

# Every language upstream ships at COMMIT besides English, with its English name for the header.
LANGUAGES = {
    'cs_CZ': 'Czech', 'cy': 'Welsh', 'da': 'Danish', 'de': 'German', 'es': 'Spanish', 'fi': 'Finnish',
    'fr': 'French', 'hu_HU': 'Hungarian', 'it': 'Italian', 'ja_JP': 'Japanese', 'ko': 'Korean',
    'lt_LT': 'Lithuanian', 'nl': 'Dutch', 'pl': 'Polish', 'pt_BR': 'Portuguese (Brazil)', 'ru': 'Russian',
    'sv': 'Swedish', 'th_TH': 'Thai', 'zh_CN': 'Chinese (Simplified)', 'zh_TW': 'Chinese (Traditional)',
}

MACHINE_MARKER = '# Machine-translated for 2.0.0 - corrections welcome'
# The last section of every translation (TODO.md §93 L8): a person's corrections. No script rewrites or re-sorts it.
CORRECTED_MARKER = '# Corrected by hand - no script rewrites these lines'
REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOCALE_DIR = os.path.join(REPO, 'common', 'src', 'main', 'resources', 'com', 'gmail', 'nossr50', 'locale')

PLACEHOLDER = re.compile(r'\{\d+[^}]*\}')
TOKEN = re.compile(r'\[\[([A-Za-z_]+)\]\]')
HEX = re.compile(r'&#(\S{0,6})')
NAME_KEY = re.compile(r'^Overhaul\.Name\.|\.SkillName$|\.Name$')
ANY_COLOUR = re.compile(r'&[0-9a-fk-orA-FK-OR#]|§|\[\[[A-Z_]+\]\]')
TOKENS = {'BLACK', 'DARK_BLUE', 'DARK_GREEN', 'DARK_AQUA', 'DARK_RED', 'DARK_PURPLE', 'GOLD', 'GRAY', 'DARK_GRAY',
          'BLUE', 'GREEN', 'AQUA', 'RED', 'LIGHT_PURPLE', 'YELLOW', 'WHITE', 'BOLD', 'UNDERLINE', 'ITALIC', 'STRIKE',
          'MAGIC', 'RESET'}

BS = chr(92)  # a backslash, spelled so no shell or tool layer can eat it


# --- Java .properties, both directions ------------------------------------------------------------------------------

def parse(text):
    """Java Properties.load semantics: continuations, comments, separators, escapes. Returns [(key, value)] in order."""
    pairs = []
    lines = re.split(r'\r\n|\r|\n', text)
    i = 0
    while i < len(lines):
        line = lines[i].lstrip(' \t\f')
        i += 1
        if not line or line[0] in '#!':
            continue
        while _continues(line) and i < len(lines):
            line = line[:-1] + lines[i].lstrip(' \t\f')
            i += 1
        if _continues(line):
            line = line[:-1]
        key, j = _token(line, 0, key=True)
        while j < len(line) and line[j] in ' \t\f':
            j += 1
        if j < len(line) and line[j] in '=:':
            j += 1
        while j < len(line) and line[j] in ' \t\f':
            j += 1
        value, _ = _token(line, j, key=False)
        pairs.append((key, value))
    return pairs


def _continues(line):
    trailing = len(line) - len(line.rstrip(BS))
    return trailing % 2 == 1


def _token(line, j, key):
    out = []
    while j < len(line):
        c = line[j]
        if key and c in '=: \t\f':
            break
        if c == BS and j + 1 < len(line):
            n = line[j + 1]
            if n == 'u':
                hexdigits = line[j + 2:j + 6]
                if not re.fullmatch(r'[0-9a-fA-F]{4}', hexdigits):
                    raise ValueError('malformed \\uxxxx escape: ' + line[j:j + 6])
                out.append(chr(int(hexdigits, 16)))
                j += 6
                continue
            out.append({'t': '\t', 'n': '\n', 'r': '\r', 'f': '\f'}.get(n, n))
            j += 2
            continue
        out.append(c)
        j += 1
    return ''.join(out), j


def escape(text, key=False):
    """The inverse of parse for one token: UTF-8 kept literal, only what Properties.load would misread escaped."""
    out = []
    for idx, c in enumerate(text):
        if c == BS:
            out.append(BS + BS)
        elif c == '\n':
            out.append(BS + 'n')
        elif c == '\r':
            out.append(BS + 'r')
        elif c == '\t':
            out.append(BS + 't')
        elif c == '\f':
            out.append(BS + 'f')
        elif key and c in '=: #!':
            out.append(BS + c)
        elif not key and c == ' ' and idx == 0:
            out.append(BS + ' ')
        else:
            out.append(c)
    return ''.join(out)


# --- the selection ----------------------------------------------------------------------------------------------------

def placeholders(text):
    return sorted(PLACEHOLDER.findall(text))


def stray_brace(text):
    """A '{' outside a {n} placeholder. The loader doubles every ' before MessageFormat, so nothing is quoted and
    MessageFormat reads such a brace as an argument: '{name}' and an unclosed '{' both throw in the player's chat path.
    A stray '}' is literal text to MessageFormat, so it is not one."""
    return '{' in PLACEHOLDER.sub('', text)


def bad_colours(text):
    bad = [m.group(0) for m in TOKEN.finditer(text) if m.group(1) == m.group(1).upper() and m.group(1) not in TOKENS]
    bad += [m.group(0) for m in HEX.finditer(text) if not re.fullmatch(r'[0-9A-Fa-f]{6}', m.group(1))]
    return bad


def select(port_en, up_en, up_lang):
    """(taken {key: text}, rejected {reason: [keys]}), both in port English order."""
    taken = {}
    rejected = {}

    def reject(reason, key):
        rejected.setdefault(reason, []).append(key)

    for key, ours in port_en.items():
        if key not in up_en:
            reject('port-only key (upstream has no such key)', key)
        elif up_en[key] != ours:
            reject('reworded here (upstream translates its old English)', key)
        elif key not in up_lang:
            reject('upstream has no translation', key)
        elif not up_lang[key].strip():
            reject('upstream translation is empty', key)
        elif up_lang[key] == up_en[key]:
            reject('upstream "translation" is the English text', key)
        elif placeholders(up_lang[key]) != placeholders(ours):
            reject('{n} placeholders differ from English', key)
        elif stray_brace(up_lang[key]):
            reject('a brace outside a {n} placeholder (MessageFormat would throw)', key)
        elif bad_colours(up_lang[key]):
            reject('colour code mcMMO does not render', key)
        elif "''" in up_lang[key]:
            reject("doubled apostrophe (renders as '')", key)
        elif NAME_KEY.search(key) and ANY_COLOUR.search(up_lang[key]) and not ANY_COLOUR.search(ours):
            reject('a name key holding a colour code (not a name)', key)
        else:
            taken[key] = up_lang[key]
    return taken, rejected


# --- files ----------------------------------------------------------------------------------------------------------

def read(path):
    with open(path, encoding='utf-8', errors='strict', newline='') as f:
        return f.read()


def upstream_text(suffix, source_dir):
    if source_dir:
        return read(os.path.join(source_dir, 'locale_' + suffix + '.properties'))
    url = RAW.format(repo=UPSTREAM, commit=COMMIT, path=UPSTREAM_PATH, suffix=suffix)
    with urllib.request.urlopen(url, timeout=30) as response:
        return response.read().decode('utf-8', errors='strict')


def _after(existing_text, marker):
    """The lines after marker, verbatim, or [] when the file or the marker is absent."""
    if existing_text is None:
        return []
    parts = re.split(r'\r\n|\r|\n', existing_text)
    for idx, line in enumerate(parts):
        if line.strip() == marker:
            return parts[idx + 1:]
    return []


def _before(lines, marker):
    for idx, line in enumerate(lines):
        if line.strip() == marker:
            return lines[:idx]
    return lines


def _trimmed(lines):
    lines = list(lines)
    while lines and lines[-1] == '':
        lines.pop()
    return lines


def machine_section(existing_text):
    """The lines between the machine marker and the corrected marker, verbatim (L4's AI strings)."""
    return _before(_after(existing_text, MACHINE_MARKER), CORRECTED_MARKER)


def corrected_section(existing_text):
    """The lines after the corrected-by-hand marker, verbatim (L8), or [] when the file or the marker is absent."""
    return _after(existing_text, CORRECTED_MARKER)


def without_corrected(taken, corrected_lines):
    """(taken minus every key a person corrected, the sorted keys left out): a correction always wins."""
    corrected_keys = {k for k, _ in parse('\n'.join(corrected_lines))}
    return ({k: v for k, v in taken.items() if k not in corrected_keys},
            sorted(k for k in taken if k in corrected_keys))


def render(suffix, taken, machine_lines, corrected_lines=()):
    header = [
        '# mcMMO locale: {} ({}). UTF-8; a key missing here reads English.'.format(suffix, LANGUAGES[suffix]),
        '# Human translations: {} {} (GPL-3.0), {}/locale_{}.properties'.format(UPSTREAM, COMMIT, UPSTREAM_PATH,
                                                                               suffix),
        '# Imported by scripts/import-upstream-locales.py: only strings whose English source is still this mod\'s',
        '# English, with the same {n} placeholders. Re-running the import replaces everything above the marker below.',
        '',
    ]
    body = [escape(k, key=True) + '=' + escape(v) for k, v in taken.items()]
    tail = ['', MACHINE_MARKER] + _trimmed(machine_lines) + ['', CORRECTED_MARKER] + _trimmed(corrected_lines)
    return '\n'.join(header + body + _trimmed(tail)) + '\n'


def write_atomic(path, text):
    real = os.path.realpath(path)
    if os.path.dirname(real) != os.path.realpath(LOCALE_DIR) or not os.path.basename(real).startswith('locale_'):
        raise SystemExit('refusing to write outside the locale directory: ' + real)
    fd, tmp = tempfile.mkstemp(dir=os.path.dirname(real), prefix='.import-', suffix='.tmp')
    with os.fdopen(fd, 'w', encoding='utf-8', newline='') as f:
        f.write(text)
    os.replace(tmp, real)


# --- run ------------------------------------------------------------------------------------------------------------

def run_language(suffix, port_en, source_dir, do_write, verbose):
    up_en = dict(parse(upstream_text('en_US', source_dir)))
    up_lang = dict(parse(upstream_text(suffix, source_dir)))
    taken, rejected = select(port_en, up_en, up_lang)
    target = os.path.join(LOCALE_DIR, 'locale_' + suffix + '.properties')
    existing = read(target) if os.path.exists(target) else None
    corrected = corrected_section(existing)
    corrected_keys = {k for k, _ in parse('\n'.join(corrected))}
    taken, kept_correction = without_corrected(taken, corrected)
    machine = machine_section(existing)
    machine_keys = [k for k, _ in parse('\n'.join(machine))]
    superseded = [k for k in machine_keys if k in taken]
    kept_machine = [line for line in machine
                    if not any(parse(line) and parse(line)[0][0] == k for k in superseded)]
    text = render(suffix, taken, kept_machine, corrected)

    # The file must read back exactly as selected: the serializer and the parser agree, or nothing is written.
    reread = dict(parse(text))
    for key, value in taken.items():
        if reread.get(key) != value:
            print('  ROUND-TRIP FAILED for {}: {!r} != {!r}'.format(key, reread.get(key), value))
            return 1

    print('{} ({}): {} of {} keys taken ({}%); upstream file has {} keys'.format(
        suffix, LANGUAGES[suffix], len(taken), len(port_en), 100 * len(taken) // len(port_en), len(up_lang)))
    for reason, keys in sorted(rejected.items(), key=lambda kv: -len(kv[1])):
        shown = keys if verbose else keys[:6]
        print('  rejected {:4d}  {}: {}{}'.format(len(keys), reason, ', '.join(shown),
                                                  '' if verbose or len(keys) <= 6 else ', ...'))
    if machine_keys:
        print('  machine-translated section: {} kept, {} superseded by a human translation{}'.format(
            len(machine_keys) - len(superseded), len(superseded),
            (': ' + ', '.join(superseded)) if superseded else ''))
    if corrected_keys:
        print('  corrected-by-hand section: {} kept verbatim; upstream not taken for {}{}'.format(
            len(corrected_keys), len(kept_correction), (': ' + ', '.join(kept_correction)) if kept_correction else ''))
    before = len(dict(parse(existing))) if existing is not None else 0
    if do_write:
        write_atomic(target, text)
        print('  WROTE {} ({} keys; was {})'.format(os.path.relpath(target, REPO), len(reread),
                                                    before if existing is not None else 'absent'))
    else:
        print('  dry run: would write {} ({} keys; now {}). --write to apply.'.format(
            os.path.relpath(target, REPO), len(reread), before if existing is not None else 'absent'))
    return 0


def self_test():
    failures = []

    def check(cond, what):
        if not cond:
            failures.append(what)

    sample = ('# comment\n! also\n  \n'
              'A = &aHallo {0}\n'
              'B=Stra' + BS + 'u00dfe\n'
              'C:wrapped ' + BS + '\n    line\n'
              'D\tspaced\n'
              'E=back' + BS + BS + 'slash\n'
              'F=' + BS + ' leading\n'
              'G' + BS + '=key=v\n'
              'H=\n'
              'I=odd' + BS + BS + BS + '\n  more\n')
    got = parse(sample)
    want = [('A', '&aHallo {0}'), ('B', 'Straße'), ('C', 'wrapped line'), ('D', 'spaced'),
            ('E', 'back' + BS + 'slash'), ('F', ' leading'), ('G=key', 'v'), ('H', ''), ('I', 'odd' + BS + 'more')]
    check(got == want, 'parse: {!r}'.format(got))
    for k, v in want + [('K', 'tab\there\nnewline'), ('L:M', ' two  spaces '), ('N', '#not a comment')]:
        check(parse(escape(k, key=True) + '=' + escape(v)) == [(k, v)], 'round trip of {!r}={!r}'.format(k, v))
    try:
        parse('X=' + BS + 'u12G4')
        check(False, 'a malformed \\u escape was accepted')
    except ValueError:
        pass

    port = {'P': 'only here', 'R': 'new words', 'M': 'hi', 'E': 'x', 'U': 'same', 'Ph': '{0} of {1}',
            'Co': '&aok', 'Ap': 'it is', 'T': '&a{0} hit {1}', 'Br': '{0} of {1}', 'Bn': 'by {0}', 'Bc': '{0} ok',
            'X.Name': 'Skull Splitter', 'Y.Name': '&aGreen'}
    up_en = {'R': 'old words', 'M': 'hi', 'E': 'x', 'U': 'same', 'Ph': '{0} of {1}', 'Co': '&aok', 'Ap': 'it is',
             'T': '&a{0} hit {1}', 'Br': '{0} of {1}', 'Bn': 'by {0}', 'Bc': '{0} ok', 'X.Name': 'Skull Splitter',
             'Y.Name': '&aGreen'}
    up_de = {'R': 'alte', 'E': ' ', 'U': 'same', 'Ph': '{0} von', 'Co': '[[GOLDD]]ok', 'Ap': "es''s",
             'T': '&a{1} traf {0}', 'Br': '{0} von {1} {', 'Bn': 'von {name} {0}', 'Bc': '{0} gut }',
             'X.Name': '&a**Schaedelspalter AKTIV**', 'Y.Name': '&aGruen'}
    taken, rejected = select(port, up_en, up_de)
    check(taken == {'T': '&a{1} traf {0}', 'Bc': '{0} gut }', 'Y.Name': '&aGruen'}, 'select took {!r}'.format(taken))
    flat = {k: r for r, ks in rejected.items() for k in ks}
    expect = {'P': 'port-only', 'R': 'reworded', 'M': 'no translation', 'E': 'empty', 'U': 'is the English',
              'Ph': 'placeholders', 'Co': 'colour', 'Ap': 'apostrophe', 'Br': 'brace', 'Bn': 'brace', 'X.Name': 'name key'}
    for key, fragment in expect.items():
        check(fragment in flat.get(key, ''), 'select: {} rejected as {!r}, expected {!r}'.format(
            key, flat.get(key), fragment))
    check(len(flat) == len(expect), 'select: unexpected rejections {!r}'.format(flat))

    existing = 'A=a\n\n' + MACHINE_MARKER + '\nZ=maschinell\nT=alt\n'
    machine = machine_section(existing)
    check([k for k, _ in parse('\n'.join(machine))] == ['Z', 'T'], 'machine section: {!r}'.format(machine))
    check(machine_section('A=a\n') == [] and machine_section(None) == [], 'machine section without a marker')
    text = render('de', {'T': 'neu'}, ['Z=maschinell'])
    check(text.count(MACHINE_MARKER) == 1 and text.count(CORRECTED_MARKER) == 1
          and text.endswith('Z=maschinell\n\n' + CORRECTED_MARKER + '\n'), 'render: ' + text)
    corrected_file = 'A=a\n\n' + MACHINE_MARKER + '\nZ=maschinell\n\n' + CORRECTED_MARKER + '\nT=von Hand\n'
    check([k for k, _ in parse('\n'.join(machine_section(corrected_file)))] == ['Z'],
          'machine section read into the corrected one: {!r}'.format(machine_section(corrected_file)))
    check(corrected_section(corrected_file) == ['T=von Hand', ''] and corrected_section(existing) == [],
          'corrected section: {!r}'.format(corrected_section(corrected_file)))
    again = render('de', {'A': 'a'}, machine_section(corrected_file), corrected_section(corrected_file))
    check(again.endswith(MACHINE_MARKER + '\nZ=maschinell\n\n' + CORRECTED_MARKER + '\nT=von Hand\n'),
          'render did not keep the corrected section verbatim: ' + repr(again))
    left, skipped = without_corrected({'T': 'upstream', 'A': 'a'}, corrected_section(corrected_file))
    check(left == {'A': 'a'} and skipped == ['T'], 'a corrected key was imported over: {!r}'.format(left))
    check(re.search(r'(?m)^# Human translations: mcMMO-Dev/mcMMO [0-9a-f]{40} \(GPL-3\.0\)', text) is not None,
          'render lost the provenance line the Java guard reads')
    # A throwaway path that only the directory check can refuse (its name is a locale file's), so a broken guard
    # writes one empty temp file and fails here, never touching the repo.
    probe = os.path.join(tempfile.mkdtemp(prefix='mcmmo-import-selftest-'), 'locale_de.properties')
    try:
        write_atomic(probe, '')
        check(False, 'write_atomic wrote outside the locale directory: ' + probe)
    except SystemExit:
        pass
    check(not os.path.exists(probe), 'the refused write left ' + probe)
    if not os.path.exists(probe):
        os.rmdir(os.path.dirname(probe))

    if failures:
        print('SELF-TEST FAILED ({}):'.format(len(failures)))
        for failure in failures:
            print('  - ' + failure)
        return 1
    print('SELF-TEST PASS (parser, escaping round trip, 10 rejection reasons, machine + corrected sections, '
          'write guard)')
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--lang', action='append', default=[], help='a language file suffix (repeatable)')
    parser.add_argument('--all', action='store_true', help='every language upstream ships')
    parser.add_argument('--from', dest='source_dir', help='read upstream files from this directory')
    parser.add_argument('--write', action='store_true', help='write the files (default: dry run)')
    parser.add_argument('--verbose', action='store_true', help='list every rejected key')
    parser.add_argument('--self-test', action='store_true')
    args = parser.parse_args()

    if self_test() != 0:
        return 1
    if args.self_test:
        return 0
    langs = sorted(LANGUAGES) if args.all else args.lang
    if not langs:
        parser.error('name a language with --lang, or --all')
    unknown = [lang for lang in langs if lang not in LANGUAGES]
    if unknown:
        parser.error('upstream ships no {} at {}'.format(', '.join(unknown), COMMIT[:9]))
    port_en = dict(parse(read(os.path.join(LOCALE_DIR, 'locale_en_US.properties'))))
    if len(port_en) < 1000:
        print('the port English file has only {} keys: wrong file?'.format(len(port_en)))
        return 2
    print('upstream {} {}{}; port English {} keys'.format(
        UPSTREAM, COMMIT[:9], ' (from ' + args.source_dir + ')' if args.source_dir else '', len(port_en)))
    status = 0
    for lang in langs:
        try:
            status = max(status, run_language(lang, port_en, args.source_dir, args.write, args.verbose))
        except (OSError, UnicodeDecodeError, ValueError) as e:
            print('{}: could not import: {}'.format(lang, e))
            return 2
    return status


if __name__ == '__main__':
    sys.exit(main())
