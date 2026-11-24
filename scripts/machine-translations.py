#!/usr/bin/env python3
"""Fill a locale file's machine-translated section, checked (TODO.md §93 L4 - L7).

Every locale file holds upstream mcMMO's human translations above the marker
'# Machine-translated for 2.0.0 - corrections welcome' and AI-made strings below it. This script is the only way a
string gets below the marker: it says what is missing, and it checks a fragment of translations before merging it.

  --gaps --lang de [--out FILE]   the work list: every English key the file lacks (server keys from locale_en_US,
                                  settings-screen keys from assets/mcmmo/lang/en_us.json), as key=English lines, then
                                  a glossary of the file's own skill and sub-skill names as comments
  --apply FRAGMENT --lang de      check FRAGMENT (key=translation lines) and merge it into the marked section, in
                                  English key order. Dry run by default; --write applies (temp file + replace)
  --sample --lang de [--n 12]     the seeded back-translation spot check: N machine strings with their English
  --self-test

A fragment key is refused (nothing is written) when it is not an English key, is a derived name key (mcmmo.skill.* /
mcmmo.subskill.*: their values come from the server name keys), is ALREADY in the file (above or below the marker:
the script never replaces or removes a line), is blank, changes English's {n} placeholders, has a brace MessageFormat
would read as an argument, writes a colour code mcMMO does not render, or has a doubled apostrophe. A client key
(mcmmo.*: the settings screens and the advancement plaques, read by Minecraft, not MessageFormat) is also refused when
it carries a colour code or a {n}, or substitutes other %s arguments than English.

Exit 0 ok, 1 a check failed (nothing written), 2 could not run. A real run refuses until the self-test passes.
"""
import argparse
import importlib.util
import json
import os
import random
import re
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
_spec = importlib.util.spec_from_file_location('import_upstream_locales', os.path.join(HERE, 'import-upstream-locales.py'))
up = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(up)

REPO = up.REPO
LOCALE_DIR = up.LOCALE_DIR
LANG_JSON = os.path.join(REPO, 'common', 'src', 'main', 'resources', 'assets', 'mcmmo', 'lang', 'en_us.json')
MARKER = up.MACHINE_MARKER
CLIENT_PREFIX = 'mcmmo.'
DERIVED_PREFIXES = ('mcmmo.skill.', 'mcmmo.subskill.')
GLOSSARY = re.compile(r'^Overhaul\.Name\.|\.SkillName$|\.Name$')

# The client-side rules, as ClientLangFiles (common test sources) states them for Minecraft's own formatter.
MC_FORMAT = re.compile(r'%(?:(\d+)\$)?([A-Za-z%]|$)')
CLIENT_COLOUR = re.compile(r'&[0-9a-fk-orA-FK-OR#]|§|\[\[[A-Z_]+\]\]')
BRACE_ARGUMENT = re.compile(r'\{\d')


# --- English ----------------------------------------------------------------------------------------------------------

def english():
    """Every key a translation may hold, in order: server keys (locale_en_US), then the settings-screen keys."""
    server = dict(up.parse(up.read(os.path.join(LOCALE_DIR, 'locale_en_US.properties'))))
    with open(LANG_JSON, encoding='utf-8') as f:
        client = json.load(f)
    merged = dict(server)
    for key, value in client.items():
        if key not in merged and not key.startswith(DERIVED_PREFIXES):
            merged[key] = value
    if len(server) < 1000 or len(merged) - len(server) < 100:
        raise SystemExit('English has {} server and {} screen keys: wrong files?'.format(
            len(server), len(merged) - len(server)))
    return merged


def target_path(lang):
    if lang not in up.LANGUAGES:
        raise SystemExit('no locale file for {!r}; one of: {}'.format(lang, ', '.join(sorted(up.LANGUAGES))))
    return os.path.join(LOCALE_DIR, 'locale_' + lang + '.properties')


def split_sections(text):
    """(human lines, machine lines) around the marker; the marker line itself in neither. No marker: an error."""
    lines = re.split(r'\r\n|\r|\n', text)
    for idx, line in enumerate(lines):
        if line.strip() == MARKER:
            return lines[:idx], lines[idx + 1:]
    raise ValueError('no machine-translated marker')


# --- checks -----------------------------------------------------------------------------------------------------------

def mc_arguments(text, errors):
    used = set()
    sequential = 0
    for m in MC_FORMAT.finditer(text):
        conversion = m.group(2)
        if conversion == '%' and m.group(1) is None:
            continue
        if conversion != 's':
            errors.append("'{}' is not a Minecraft format".format(m.group(0)))
            continue
        if m.group(1) is not None:
            used.add(int(m.group(1)))
        else:
            sequential += 1
            used.add(sequential)
    return used


def problems(key, value, english_value):
    """Why value cannot stand in for english_value under key; [] when it can."""
    found = []
    if not value.strip():
        return ['blank']
    if up.placeholders(value) != up.placeholders(english_value):
        found.append('{n} placeholders differ from English')
    if up.stray_brace(value):
        found.append('a brace outside a {n} placeholder')
    if up.bad_colours(value):
        found.append('colour code mcMMO does not render: ' + ', '.join(up.bad_colours(value)))
    if "''" in value:
        found.append("doubled apostrophe (renders as '')")
    if key.startswith(CLIENT_PREFIX):
        if CLIENT_COLOUR.search(value):
            found.append('a colour code in a client string')
        if BRACE_ARGUMENT.search(value):
            found.append('a {n} argument in a client string')
        errors = []
        args = mc_arguments(value, errors)
        found += errors
        if not errors and args != mc_arguments(english_value, []):
            found.append('uses %s arguments {}, English uses {}'.format(
                sorted(args), sorted(mc_arguments(english_value, []))))
    return found


def check_fragment(fragment_pairs, english_map, existing_keys):
    """(accepted [(key, value)], refused [(key, reason)])."""
    accepted, refused, seen = [], [], set()
    for key, value in fragment_pairs:
        if key in seen:
            refused.append((key, 'twice in the fragment'))
            continue
        seen.add(key)
        if key.startswith(DERIVED_PREFIXES):
            refused.append((key, 'a derived name key (its value comes from the server name key)'))
        elif key not in english_map:
            refused.append((key, 'not an English key'))
        elif key in existing_keys:
            refused.append((key, 'already in the file (this script never replaces a line)'))
        else:
            reasons = problems(key, value, english_map[key])
            if reasons:
                refused.append((key, '; '.join(reasons)))
            else:
                accepted.append((key, value))
    return accepted, refused


def merged_text(text, accepted, english_order):
    """The file with accepted strings added below the marker; the machine section re-sorted into English order."""
    human, machine = split_sections(text)
    machine_pairs = up.parse('\n'.join(machine))
    combined = dict(machine_pairs)
    combined.update(dict(accepted))
    rank = {k: i for i, k in enumerate(english_order)}
    ordered = sorted(combined, key=lambda k: rank.get(k, len(rank)))
    while human and human[-1] == '':
        human.pop()
    body = [up.escape(k, key=True) + '=' + up.escape(combined[k]) for k in ordered]
    return '\n'.join(human + ['', MARKER] + body) + '\n'


# --- commands ---------------------------------------------------------------------------------------------------------

def gaps(lang, out):
    eng = english()
    have = dict(up.parse(up.read(target_path(lang))))
    missing = [(k, v) for k, v in eng.items() if k not in have and v.strip()]
    lines = ['# gaps for {} ({}): {} of {} English keys'.format(lang, up.LANGUAGES[lang], len(missing), len(eng))]
    lines += [up.escape(k, key=True) + '=' + up.escape(v) for k, v in missing]
    lines.append('# glossary: this file\'s own names (use them)')
    lines += ['# ' + k + ' = ' + v for k, v in have.items() if GLOSSARY.search(k)]
    text = '\n'.join(lines) + '\n'
    if out:
        with open(out, 'w', encoding='utf-8', newline='') as f:
            f.write(text)
        print('{}: {} gaps written to {}'.format(lang, len(missing), out))
    else:
        sys.stdout.write(text)
    return 0


def apply(lang, fragment_path, do_write):
    eng = english()
    path = target_path(lang)
    text = up.read(path)
    existing = up.parse(text)
    existing_keys = {k for k, _ in existing}
    if len(existing_keys) != len(existing):
        print('{}: the file already defines a key twice; fix that first'.format(lang))
        return 1
    fragment = up.parse(up.read(fragment_path))
    if not fragment:
        print('{}: the fragment {} holds no strings'.format(lang, fragment_path))
        return 1
    accepted, refused = check_fragment(fragment, eng, existing_keys)
    for key, reason in refused:
        print('  REFUSED {}: {}'.format(key, reason))
    if refused:
        print('{}: {} of {} refused; nothing written'.format(lang, len(refused), len(fragment)))
        return 1
    new_text = merged_text(text, accepted, list(eng))
    reread = up.parse(new_text)
    reread_map = dict(reread)
    if len(reread) != len(reread_map) or len(reread) != len(existing) + len(accepted) or any(
            reread_map.get(k) != v for k, v in existing + accepted):
        print('{}: ROUND-TRIP FAILED; nothing written'.format(lang))
        return 1
    left = sum(1 for k, v in eng.items() if k not in reread_map and v.strip())
    if do_write:
        up.write_atomic(path, new_text)
        print('{}: WROTE {} machine strings; {} keys, {} English keys still missing'.format(
            lang, len(accepted), len(reread), left))
    else:
        print('{}: dry run: {} strings would be added; {} English keys would still be missing. --write to apply.'
              .format(lang, len(accepted), left))
    return 0


def sample(lang, n, seed):
    eng = english()
    _, machine = split_sections(up.read(target_path(lang)))
    pairs = [(k, v) for k, v in up.parse('\n'.join(machine)) if k in eng]
    if not pairs:
        print('{}: the machine-translated section is empty'.format(lang))
        return 1
    rng = random.Random('{}:{}'.format(seed, lang))
    for key, value in sorted(rng.sample(pairs, min(n, len(pairs))), key=lambda kv: kv[0]):
        print('{}\n  EN: {}\n  {}: {}'.format(key, eng[key], lang, value))
    return 0


# --- self-test --------------------------------------------------------------------------------------------------------

def self_test():
    failures = []

    def check(cond, what):
        if not cond:
            failures.append(what)

    eng = {'A': '&a{0} hit {1}', 'B': 'plain', 'mcmmo.x': 'Range %s to %s', 'mcmmo.y': 'Tip', 'H': 'human'}
    fragment = [('A', '&a{1} traf {0}'), ('B', 'schlicht'), ('mcmmo.x', 'Von %2$s bis %1$s'), ('mcmmo.y', 'Tipp'),
                ('H', 'Mensch'), ('Z', 'tot'), ('mcmmo.skill.mining', 'Bergbau'), ('B', 'doppelt')]
    accepted, refused = check_fragment(fragment, eng, {'H'})
    check([k for k, _ in accepted] == ['A', 'B', 'mcmmo.x', 'mcmmo.y'], 'accepted {!r}'.format(accepted))
    reasons = dict(refused)
    check('already in the file' in reasons.get('H', ''), 'a key already in the file was not refused')
    check('not an English key' in reasons.get('Z', ''), 'a key English lacks was not refused')
    check('derived name' in reasons.get('mcmmo.skill.mining', ''), 'a derived key was not refused')
    check('twice' in reasons.get('B', ''), 'a key twice in the fragment was not refused')

    bad = {'A': '&a{0} traf', 'B': '{name}', 'mcmmo.x': '&aVon %s bis %s', 'mcmmo.y': '{0} Tipp'}
    for key, value in bad.items():
        check(problems(key, value, eng[key]), 'not refused: {}={!r}'.format(key, value))
    check(problems('mcmmo.x', 'Von %s', eng['mcmmo.x']), 'a dropped %s was not refused')
    check(problems('mcmmo.x', 'Von %d bis %s', eng['mcmmo.x']), '%d was not refused')
    check(problems('B', "it''s", 'it is'), 'a doubled apostrophe was not refused')
    check(problems('B', '[[GOLDD]]x', 'x'), 'an unknown colour token was not refused')
    check(problems('B', ' ', 'x'), 'a blank was not refused')
    check(not problems('mcmmo.x', '100%% von %s bis %s', eng['mcmmo.x']), '%% was refused')

    text = '# head\nH=human\n\n' + MARKER + '\nB=alt\n'
    out = merged_text(text, [('A', 'neu: {0} {1}')], ['A', 'B', 'H'])
    check(out.endswith(MARKER + '\nA=neu: {0} {1}\nB=alt\n'), 'merge order: ' + repr(out))
    check(out.count(MARKER) == 1 and out.startswith('# head\nH=human\n\n'), 'merge kept the head: ' + repr(out))
    try:
        split_sections('H=human\n')
        check(False, 'a file with no marker was accepted')
    except ValueError:
        pass

    if failures:
        print('SELF-TEST FAILED ({}):'.format(len(failures)))
        for failure in failures:
            print('  - ' + failure)
        return 1
    print('SELF-TEST PASS (fragment refusals x4, value problems x10, merge order, marker required)')
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--lang', help='a locale file suffix: de, pt_BR, zh_CN, ...')
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--gaps', action='store_true')
    mode.add_argument('--apply', metavar='FRAGMENT')
    mode.add_argument('--sample', action='store_true')
    mode.add_argument('--self-test', action='store_true')
    parser.add_argument('--out', help='--gaps: write the work list here instead of stdout')
    parser.add_argument('--write', action='store_true', help='--apply: write the file (default: dry run)')
    parser.add_argument('--n', type=int, default=12, help='--sample: how many strings')
    parser.add_argument('--seed', default='l4', help='--sample: the seed')
    args = parser.parse_args()
    # Windows consoles default to a legacy code page that cannot encode Cyrillic, CJK or a warning sign: --sample and
    # --gaps print translations, so they died there with "charmap can't encode" (session 134).
    sys.stdout.reconfigure(encoding='utf-8')

    if self_test() != 0:
        return 1
    if args.self_test:
        return 0
    if not args.lang:
        parser.error('name a language with --lang')
    try:
        if args.gaps:
            return gaps(args.lang, args.out)
        if args.apply:
            return apply(args.lang, args.apply, args.write)
        return sample(args.lang, args.n, args.seed)
    except (OSError, UnicodeDecodeError, ValueError) as e:
        print('{}: could not run: {}'.format(args.lang, e))
        return 2


if __name__ == '__main__':
    sys.exit(main())
