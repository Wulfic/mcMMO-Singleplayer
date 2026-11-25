#!/usr/bin/env python3
"""Fill a locale file's machine-translated section, checked (TODO.md §93 L4 - L8).

Every locale file holds three sections: upstream mcMMO's human translations, then AI-made strings after the marker
'# Machine-translated for 2.0.0 - corrections welcome', then a person's corrections after
'# Corrected by hand - no script rewrites these lines'. This script is the only way a string gets into the machine
section: it says what is missing, and it checks a fragment of translations before merging it.

  --gaps --lang de [--out FILE]   the work list: every English key the file lacks (server keys from locale_en_US,
                                  settings-screen keys from assets/mcmmo/lang/en_us.json), as key=English lines, then
                                  a glossary of the file's own skill and sub-skill names as comments
  --apply FRAGMENT --lang de      check FRAGMENT (key=translation lines) and merge it into the marked section, in
                                  English key order. Dry run by default; --write applies (temp file + replace)
  --sample --lang de [--n 12]     the seeded back-translation spot check: N machine strings with their English
  --names --lang de [--fragment F]  the name report: each machine (and fragment) string whose English names a skill,
                                  sub-skill or item but whose translation lacks the file's own name for it (stem
                                  match, so a declined form passes). A report for a reader: always exit 0
  --correct FRAGMENT --lang de    a person's fixes: each key's old line (any section) is removed and the fix appended
                                  to the corrected section; the same checks as --apply. Dry run by default; --write
  --stale                         which English keys were reworded since their translations were written (and which
                                  have no fingerprint, or a fingerprint but no English). Exit 1 when any
  --fingerprint                   record new English keys, drop orphaned ones; never touches a changed key. --write
  --retire KEY[,KEY]              a changed key whose translations no longer say what English says: its line is
                                  removed from EVERY language (any section) and its fingerprint renewed, so
                                  TRANSLATED_IN_FULL fails until each language translates the new English. --write
  --same-meaning KEY[,KEY]        a changed key whose meaning held (a typo, punctuation): renew the fingerprint and
                                  keep every translation. --write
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
import contextlib
import hashlib
import importlib.util
import io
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
# Test resources, so Gradle sees a change to it as an input of LocaleFilesTest (never a cached pass).
FINGERPRINT_FILE = 'locale-english-fingerprints.txt'
FINGERPRINTS = os.path.join(REPO, 'common', 'src', 'test', 'resources', FINGERPRINT_FILE)
MARKER = up.MACHINE_MARKER
CORRECTED = up.CORRECTED_MARKER
CLIENT_PREFIX = 'mcmmo.'
DERIVED_PREFIXES = ('mcmmo.skill.', 'mcmmo.subskill.')
GLOSSARY = re.compile(r'^Overhaul\.Name\.|\.SkillName$|\.Name$')
NAME_KEY = re.compile(r'^Overhaul\.Name\.|\.SubSkill\.[A-Za-z]+\.Name$|^Item\.[A-Za-z]+\.Name$')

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
    """(human lines, machine lines, corrected lines) around the two markers, the marker lines in none. Either marker
    missing or twice, or the corrected one first: an error."""
    lines = re.split(r'\r\n|\r|\n', text)
    machine = [i for i, line in enumerate(lines) if line.strip() == MARKER]
    corrected = [i for i, line in enumerate(lines) if line.strip() == CORRECTED]
    if len(machine) != 1:
        raise ValueError('{} machine-translated markers, not one'.format(len(machine)))
    if len(corrected) != 1:
        raise ValueError('{} corrected-by-hand markers, not one'.format(len(corrected)))
    m, c = machine[0], corrected[0]
    if c < m:
        raise ValueError('the corrected-by-hand marker comes before the machine-translated one')
    return lines[:m], lines[m + 1:c], lines[c + 1:]


def trimmed(lines):
    lines = list(lines)
    while lines and lines[-1] == '':
        lines.pop()
    return lines


def assemble(human, machine, corrected):
    return '\n'.join(trimmed(human) + ['', MARKER] + trimmed(machine) + ['', CORRECTED] + trimmed(corrected)) + '\n'


def line_key(line):
    """The key a file line defines, or None for a comment or a blank."""
    pairs = up.parse(line)
    return pairs[0][0] if pairs else None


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


def mixed_script_words(value):
    """Words holding both Latin and Cyrillic letters, once colour codes and placeholders are gone: a Cyrillic e typed
    into a Czech word (session 136) passes every other check and renders as a near-miss spelling."""
    words = re.findall(r'[^\W\d_]+', re.sub(r'[&§][0-9a-fk-orA-FK-OR]|\[\[[A-Z_]+\]\]|\{\d+\}', ' ', value))
    return [w for w in words if re.search(r'[A-Za-zÀ-ɏ]', w) and re.search(r'[Ѐ-ӿ]', w)]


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
    mixed = mixed_script_words(value)
    if mixed:
        found.append('a word mixing Latin and Cyrillic letters (a homoglyph?): ' + ', '.join(mixed))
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
    """The file with accepted strings added below the marker; the machine section re-sorted into English order and the
    corrected section kept verbatim."""
    human, machine, corrected = split_sections(text)
    machine_pairs = up.parse('\n'.join(machine))
    combined = dict(machine_pairs)
    combined.update(dict(accepted))
    rank = {k: i for i, k in enumerate(english_order)}
    ordered = sorted(combined, key=lambda k: rank.get(k, len(rank)))
    body = [up.escape(k, key=True) + '=' + up.escape(combined[k]) for k in ordered]
    return assemble(human, body, corrected)


def corrected_text(text, fixes):
    """The file with each fix's key taken out of whichever section held it and the fix appended to the corrected
    section. Every other line stays verbatim, the corrected section's included."""
    human, machine, corrected = split_sections(text)
    keys = {k for k, _ in fixes}

    def without(lines):
        return [line for line in lines if line_key(line) not in keys]

    added = [up.escape(k, key=True) + '=' + up.escape(v) for k, v in fixes]
    return assemble(without(human), without(machine), trimmed(without(corrected)) + added)


def section_of(text, key):
    """'upstream', 'machine' or 'corrected': the section whose line defines key; None when no line does."""
    for name, lines in zip(('upstream', 'machine', 'corrected'), split_sections(text)):
        if any(line_key(line) == key for line in lines):
            return name
    return None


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


def check_fixes(fix_pairs, english_map, existing):
    """(accepted [(key, value)], refused [(key, reason)]) for --correct: an English key, not derived, not twice, not
    the value the file already has, and every check --apply makes."""
    accepted, refused, seen = [], [], set()
    for key, value in fix_pairs:
        if key in seen:
            refused.append((key, 'twice in the fragment'))
            continue
        seen.add(key)
        if key.startswith(DERIVED_PREFIXES):
            refused.append((key, 'a derived name key (correct the server name key it comes from)'))
        elif key not in english_map:
            refused.append((key, 'not an English key'))
        elif existing.get(key) == value:
            refused.append((key, 'the file already says exactly this'))
        else:
            reasons = problems(key, value, english_map[key])
            if reasons:
                refused.append((key, '; '.join(reasons)))
            else:
                accepted.append((key, value))
    return accepted, refused


def correct(lang, fragment_path, do_write):
    eng = english()
    path = target_path(lang)
    text = up.read(path)
    existing_pairs = up.parse(text)
    existing = dict(existing_pairs)
    if len(existing) != len(existing_pairs):
        print('{}: the file already defines a key twice; fix that first'.format(lang))
        return 1
    fixes = up.parse(up.read(fragment_path))
    if not fixes:
        print('{}: the fragment {} holds no strings; nothing to correct'.format(lang, fragment_path))
        return 1
    accepted, refused = check_fixes(fixes, eng, existing)
    for key, reason in refused:
        print('  REFUSED {}: {}'.format(key, reason))
    if refused:
        print('{}: {} of {} refused; nothing written'.format(lang, len(refused), len(fixes)))
        return 1
    for key, value in accepted:
        print('{}\n  EN: {}\n  was ({}): {}\n  now: {}'.format(key, eng[key], section_of(text, key) or 'absent',
                                                            existing.get(key, '(English)'), value))
    new_text = corrected_text(text, accepted)
    reread = up.parse(new_text)
    want = dict(existing)
    want.update(dict(accepted))
    _, _, fixed = split_sections(new_text)
    fixed_keys = {k for k, _ in up.parse('\n'.join(fixed))}
    if len(reread) != len(dict(reread)) or dict(reread) != want or not all(k in fixed_keys for k, _ in accepted):
        print('{}: ROUND-TRIP FAILED; nothing written'.format(lang))
        return 1
    replaced = sum(1 for k, _ in accepted if k in existing)
    if do_write:
        up.write_atomic(path, new_text)
        print('{}: WROTE {} corrections ({} replaced a line, {} new); {} keys'.format(
            lang, len(accepted), replaced, len(accepted) - replaced, len(reread)))
    else:
        print('{}: dry run: {} corrections ({} would replace a line, {} new). --write to apply.'.format(
            lang, len(accepted), replaced, len(accepted) - replaced))
    return 0


# --- English fingerprints (L8): which English every translation of a key translates --------------------------------

FINGERPRINT_HEADER = [
    '# English fingerprints (TODO.md §93 L8). Written by scripts/machine-translations.py; never edit by hand.',
    '# One line per English key: the key, then the first 16 hex digits of SHA-256 over the UTF-8 English that every',
    '# translation of it translates. LocaleFilesTest fails when English differs: run --stale.',
]


def fingerprint(value):
    return hashlib.sha256(value.encode('utf-8')).hexdigest()[:16]


def parse_fingerprints(text):
    """{key: hash}; a malformed line or a key twice is an error, never skipped."""
    found = {}
    for number, line in enumerate(re.split(r'\r\n|\r|\n', text), 1):
        if not line.strip() or line.startswith('#'):
            continue
        parts = line.split(' ')
        if len(parts) != 2 or not re.fullmatch(r'[0-9a-f]{16}', parts[1]) or not parts[0]:
            raise ValueError('fingerprint line {} is malformed: {!r}'.format(number, line))
        if parts[0] in found:
            raise ValueError('fingerprint line {}: {} twice'.format(number, parts[0]))
        found[parts[0]] = parts[1]
    return found


def render_fingerprints(recorded):
    return '\n'.join(FINGERPRINT_HEADER + ['{} {}'.format(k, recorded[k]) for k in sorted(recorded)]) + '\n'


def read_fingerprints():
    if not os.path.exists(FINGERPRINTS):
        return None
    return parse_fingerprints(up.read(FINGERPRINTS))


def write_fingerprints(recorded):
    real = os.path.realpath(FINGERPRINTS)
    if real != os.path.realpath(os.path.join(REPO, 'common', 'src', 'test', 'resources', FINGERPRINT_FILE)):
        raise SystemExit('refusing to write fingerprints anywhere else: ' + real)
    text = render_fingerprints(recorded)
    if parse_fingerprints(text) != recorded:
        raise SystemExit('fingerprint round trip failed; nothing written')
    fd, tmp = tempfile.mkstemp(dir=os.path.dirname(real), prefix='.fingerprints-', suffix='.tmp')
    with os.fdopen(fd, 'w', encoding='utf-8', newline='') as f:
        f.write(text)
    os.replace(tmp, real)


def stale(english_map, recorded):
    """(changed, new, orphaned) keys, each sorted: English reworded since its translations, English with no
    fingerprint, a fingerprint with no English."""
    changed = sorted(k for k in english_map if k in recorded and recorded[k] != fingerprint(english_map[k]))
    new = sorted(k for k in english_map if k not in recorded)
    orphaned = sorted(k for k in recorded if k not in english_map)
    return changed, new, orphaned


def without_keys(text, keys):
    """The locale file with every line defining one of keys removed, the markers and all other lines verbatim."""
    human, machine, corrected = split_sections(text)

    def keep(lines):
        return [line for line in lines if line_key(line) not in keys]

    return assemble(keep(human), keep(machine), keep(corrected))


def stale_command():
    eng = english()
    recorded = read_fingerprints()
    if recorded is None:
        print('no fingerprint file at {}: run --fingerprint --write'.format(os.path.relpath(FINGERPRINTS, REPO)))
        return 1
    changed, new, orphaned = stale(eng, recorded)
    for key in changed:
        print('CHANGED {}\n  EN now: {}'.format(key, eng[key]))
    for key in new:
        print('NEW {}'.format(key))
    for key in orphaned:
        print('ORPHANED {}'.format(key))
    print('{} English keys: {} changed, {} new, {} orphaned'.format(len(eng), len(changed), len(new), len(orphaned)))
    if changed:
        print('A changed key: --retire KEY (drops every translation of it; re-translate through --gaps / --apply) or '
              '--same-meaning KEY (the meaning held, e.g. a typo fix). New / orphaned: --fingerprint.')
    return 1 if changed or new or orphaned else 0


def fingerprint_command(do_write):
    eng = english()
    recorded = read_fingerprints()
    if recorded is None:
        recorded = {}
        print('no fingerprint file yet: every English key is new')
    changed, new, orphaned = stale(eng, recorded)
    updated = {k: v for k, v in recorded.items() if k not in orphaned}
    updated.update({k: fingerprint(eng[k]) for k in new})
    print('{} new, {} orphaned; {} changed left alone (--retire or --same-meaning: {})'.format(
        len(new), len(orphaned), len(changed), ', '.join(changed) if changed else 'none'))
    if not new and not orphaned:
        print('nothing to do')
        return 0
    if do_write:
        write_fingerprints(updated)
        print('WROTE {} ({} keys)'.format(os.path.relpath(FINGERPRINTS, REPO), len(updated)))
    else:
        print('dry run: would write {} keys. --write to apply.'.format(len(updated)))
    return 0


def changed_keys_named(names_arg, eng, recorded):
    """The named keys, each one whose English changed; None (and why, printed) when any is not."""
    keys = [k.strip() for k in (names_arg or '').split(',') if k.strip()]
    if not keys:
        print('name the changed keys: KEY[,KEY...] (an empty list is refused, never "every key")')
        return None
    changed, _, _ = stale(eng, recorded)
    wrong = [k for k in keys if k not in changed]
    if wrong:
        print('refused, not a changed key: {} (see --stale)'.format(', '.join(wrong)))
        return None
    return keys


def retire_command(names_arg, do_write):
    eng = english()
    recorded = read_fingerprints()
    if recorded is None:
        print('no fingerprint file: nothing is known to be stale')
        return 1
    keys = changed_keys_named(names_arg, eng, recorded)
    if keys is None:
        return 1
    plans = []
    for lang in sorted(up.LANGUAGES):
        path = target_path(lang)
        text = up.read(path)
        before = dict(up.parse(text))
        new_text = without_keys(text, set(keys))
        after = up.parse(new_text)
        want = {k: v for k, v in before.items() if k not in keys}
        if len(after) != len(dict(after)) or dict(after) != want:
            print('{}: ROUND-TRIP FAILED; nothing written in any file'.format(lang))
            return 1
        dropped = [k for k in keys if k in before]
        plans.append((lang, path, new_text, dropped))
        print('{}: {} line(s) dropped{}'.format(lang, len(dropped), (': ' + ', '.join(dropped)) if dropped else ''))
    total = sum(len(d) for _, _, _, d in plans)
    updated = dict(recorded)
    updated.update({k: fingerprint(eng[k]) for k in keys})
    if not do_write:
        print('dry run: {} translation lines in {} files, then {} fingerprints. --write to apply; the files are in git '
              '(git checkout -- the locale directory undoes it).'.format(total, len(plans), len(keys)))
        return 0
    for lang, path, new_text, dropped in plans:
        if dropped:
            up.write_atomic(path, new_text)
    write_fingerprints(updated)
    print('WROTE: {} translation lines dropped, {} fingerprints renewed. Every language now lacks {}: '
          '--gaps / --apply per language, then ./gradlew :common:26.3:clientLang --args=--write'.format(
              total, len(keys), ', '.join(keys)))
    return 0


def same_meaning_command(names_arg, do_write):
    eng = english()
    recorded = read_fingerprints()
    if recorded is None:
        print('no fingerprint file: nothing is known to be stale')
        return 1
    keys = changed_keys_named(names_arg, eng, recorded)
    if keys is None:
        return 1
    for key in keys:
        print('{}: translations kept as they are\n  EN now: {}'.format(key, eng[key]))
    updated = dict(recorded)
    updated.update({k: fingerprint(eng[k]) for k in keys})
    if do_write:
        write_fingerprints(updated)
        print('WROTE {} fingerprints'.format(len(keys)))
    else:
        print('dry run: {} fingerprints would be renewed. --write to apply.'.format(len(keys)))
    return 0


def name_keys(english_map):
    """{key: English name} for every name a sentence may mention: skills, sub-skills, items."""
    return {k: v for k, v in english_map.items() if NAME_KEY.search(k) and v.strip()}


def bare_name(value):
    """A name as a sentence would carry it: colour codes and a trailing (annotation) / （annotation） stripped."""
    value = re.sub(r'[&§][0-9a-fk-orA-FK-OR]|\[\[[A-Z_]+\]\]', '', value)
    return re.sub(r'\s*[(（][^()（）]*[)）]\s*$', '', value).strip()


def stems(name):
    """The pieces of a translated name that must appear in a sentence naming it, case-folded. A Latin / Cyrillic /
    Greek word of 6+ letters is cut to its first max(4, len-3) letters and one of 4 - 5 letters loses its last, so a
    declined form still matches (Polish Gornictwo -> Gornictwa, Hungarian Banyaszat -> Banyaszatot, Russian Burya ->
    Buri); a CJK run or a word of 3 letters or fewer must appear whole."""
    out = []
    for word in re.findall(r'[^\W_]+', name):
        if re.fullmatch(r'[A-Za-zÀ-ɏͰ-ϿЀ-ӿ]+', word):
            if len(word) >= 6:
                word = word[:max(4, len(word) - 3)]
            elif len(word) >= 4:
                word = word[:-1]
        out.append(word.casefold())
    return out


def named_in(english_value, english_names):
    """Name keys whose English name appears as whole words in english_value; a match inside a longer match (Hunter
    inside Trophy Hunter) is dropped."""
    # A colour code glued to a name ('&aTrophy Hunter') would otherwise defeat the word boundary before it.
    english_value = re.sub(r'[&§][0-9a-fk-orA-FK-OR]|\[\[[A-Z_]+\]\]', lambda m: ' ' * len(m.group(0)), english_value)
    spans = []
    for key, name in english_names.items():
        for m in re.finditer(r'(?<![\w])' + re.escape(name) + r'(?![\w])', english_value):
            spans.append((m.start(), m.end(), key))
    return sorted({key for s, e, key in spans
                   if not any(s2 <= s and e <= e2 and (e2 - s2) > (e - s) for s2, e2, _ in spans)})


def name_hits(pairs, english_map, own_names):
    """[(key, name key, own name)] for each string that names something in English but not by the file's own name.
    One hit per (string, own name): three sub-skills sharing the English name Fleet Footed are one finding."""
    english_names = name_keys(english_map)
    hits, seen = [], set()
    for key, value in pairs:
        if key in english_names or key not in english_map:
            continue
        folded = value.casefold()
        for nk in named_in(english_map[key], english_names):
            own = bare_name(own_names.get(nk, ''))
            if own and (key, own) not in seen and not all(stem in folded for stem in stems(own)):
                seen.add((key, own))
                hits.append((key, nk, own))
    return hits


def names(lang, fragment_path):
    eng = english()
    text = up.read(target_path(lang))
    own = dict(up.parse(text))
    _, machine, _ = split_sections(text)
    pairs = up.parse('\n'.join(machine))
    if fragment_path:
        fragment = up.parse(up.read(fragment_path))
        own.update({k: v for k, v in fragment if k not in own})
        pairs += fragment
    hits = name_hits(pairs, eng, own)
    for key, nk, name in hits:
        print('{}\n  names {} ({}) but not as "{}"\n  EN: {}\n  {}: {}'.format(
            key, nk, eng[nk], name, eng[key], lang, dict(pairs).get(key, '')))
    print('{}: {} name hits in {} strings (a report: read each one; a declined form, a verb or a second upstream name '
          'is not a defect)'.format(lang, len(hits), len(pairs)))
    return 0


def sample(lang, n, seed):
    eng = english()
    _, machine, _ = split_sections(up.read(target_path(lang)))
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
    check(problems('B', 'zaháknеš', 'x'), 'a Cyrillic letter inside a Latin word was not refused')
    check(problems('B', 'OПЫTA', 'x'), 'a Latin letter inside a Cyrillic word was not refused')
    check(not problems('B', '&aВаше mcMMO {0}x', '{0}x'), 'a colour code before a Cyrillic word was refused')

    text = '# head\nH=human\n\n' + MARKER + '\nB=alt\n\n' + CORRECTED + '\nK=zweite\nC=von Hand\n'
    out = merged_text(text, [('A', 'neu: {0} {1}')], ['A', 'B', 'C', 'H', 'K'])
    check(out.endswith(MARKER + '\nA=neu: {0} {1}\nB=alt\n\n' + CORRECTED + '\nK=zweite\nC=von Hand\n'),
          'merge order, or the corrected section not verbatim: ' + repr(out))
    check(out.count(MARKER) == 1 and out.startswith('# head\nH=human\n\n'), 'merge kept the head: ' + repr(out))
    for broken, why in (('H=human\n', 'no marker'), ('H=h\n' + MARKER + '\nB=b\n', 'no corrected marker'),
                        ('H=h\n' + CORRECTED + '\n' + MARKER + '\n', 'the markers swapped'),
                        ('H=h\n' + MARKER + '\n' + CORRECTED + '\n' + CORRECTED + '\n', 'two corrected markers')):
        try:
            split_sections(broken)
            check(False, 'a file with {} was accepted'.format(why))
        except ValueError:
            pass

    fixed = corrected_text(text, [('H', 'Mensch'), ('B', 'neu'), ('C', 'wieder')])
    human, machine, corrected = split_sections(fixed)
    check(trimmed(human) == ['# head'] and trimmed(machine) == [] and corrected == ['K=zweite', 'H=Mensch', 'B=neu', 'C=wieder', ''],
          '--correct did not move each key into the corrected section, the rest verbatim: ' + repr(fixed))
    check(dict(up.parse(fixed)) == {'H': 'Mensch', 'B': 'neu', 'C': 'wieder', 'K': 'zweite'},
          '--correct changed another value: ' + repr(fixed))
    check([section_of(text, k) for k in ('H', 'B', 'C', 'Q')] == ['upstream', 'machine', 'corrected', None],
          'section_of')
    fix_eng = {'H': 'human', 'B': 'plain', 'A': '{0} and {1}', 'mcmmo.y': 'Tip'}
    ok, no = check_fixes([('H', 'Mensch'), ('B', 'alt'), ('A', 'nur {0}'), ('Z', 'x'), ('mcmmo.skill.mining', 'B'),
                          ('H', 'twice')], fix_eng, {'H': 'human', 'B': 'alt'})
    reasons = dict(no)
    check(ok == [('H', 'Mensch')], '--correct accepted {!r}'.format(ok))
    check('already says' in reasons.get('B', '') and 'placeholders' in reasons.get('A', '')
          and 'not an English key' in reasons.get('Z', '') and 'derived' in reasons.get('mcmmo.skill.mining', '')
          and 'twice' in reasons.get('H', ''), '--correct refusals: {!r}'.format(reasons))

    # Fingerprints. The two pinned hashes are LocaleFilesTest's too: Python and Java must agree byte for byte.
    check(fingerprint('plain') == 'a116c9ed46d62077' and fingerprint('Straße &a{0}') == 'bbf6ccbb870d9aae',
          'fingerprint: {} {}'.format(fingerprint('plain'), fingerprint('Straße &a{0}')))
    recorded = {'A': fingerprint('old'), 'B': fingerprint('plain'), 'O': fingerprint('gone')}
    check(stale({'A': 'new', 'B': 'plain', 'N': 'fresh'}, recorded) == (['A'], ['N'], ['O']),
          'stale: {!r}'.format(stale({'A': 'new', 'B': 'plain', 'N': 'fresh'}, recorded)))
    check(parse_fingerprints(render_fingerprints(recorded)) == recorded, 'fingerprint round trip')
    for bad_line in ('A a116c9ed46d6207', 'A a116c9ed46d62077 x', 'A A116C9ED46D62077', 'A=a116c9ed46d62077',
                     'A a116c9ed46d62077\nA a116c9ed46d62077'):
        try:
            parse_fingerprints(bad_line + '\n')
            check(False, 'a malformed fingerprint line was read: {!r}'.format(bad_line))
        except ValueError:
            pass
    retired = without_keys(text, {'H', 'B', 'K'})
    check(dict(up.parse(retired)) == {'C': 'von Hand'} and split_sections(retired)[2] == ['C=von Hand', ''],
          '--retire did not drop the key from every section, the rest verbatim: ' + repr(retired))
    with contextlib.redirect_stdout(io.StringIO()):
        named = [changed_keys_named(arg, {'A': 'new', 'B': 'plain'}, recorded) for arg in ('', ' , ', 'B', 'A,Q', 'A')]
    check(named == [None, None, None, None, ['A']], '--retire / --same-meaning key list: {!r}'.format(named))
    global FINGERPRINTS
    real_target = FINGERPRINTS
    probe_dir = tempfile.mkdtemp(prefix='mcmmo-fingerprint-selftest-')
    FINGERPRINTS = os.path.join(probe_dir, FINGERPRINT_FILE)
    try:
        write_fingerprints(recorded)
        check(False, 'write_fingerprints wrote outside common/src/test/resources')
    except SystemExit:
        pass
    finally:
        FINGERPRINTS = real_target
    check(os.listdir(probe_dir) == [], 'the refused fingerprint write left a file')
    if not os.listdir(probe_dir):
        os.rmdir(probe_dir)

    names_en = {'Overhaul.Name.Mining': 'Mining', 'Overhaul.Name.Hunter': 'Hunter',
                'Fishing.SubSkill.TrophyHunter.Name': 'Trophy Hunter', 'M': 'Mining gives {0} XP',
                'T': '&aTrophy Hunter is ready', 'N': 'no name here', 'Parkour.SubSkill.Fleet.Name': 'Fleet',
                'Swimming.SubSkill.Fleet.Name': 'Fleet', 'F': 'Fleet Bonus'}
    own = {'Overhaul.Name.Mining': 'Górnictwo', 'Overhaul.Name.Hunter': 'Łowiectwo',
           'Fishing.SubSkill.TrophyHunter.Name': '&eŁowca Trofeów (pasywna)',
           'Parkour.SubSkill.Fleet.Name': 'Chyże', 'Swimming.SubSkill.Fleet.Name': 'Chyże'}
    check(len(name_hits([('F', 'Premia')], names_en, own)) == 1, 'one string, one own name: not one hit')
    check(name_hits([('M', 'Górnictwa daje {0} XP')], names_en, own) == [], 'a declined name was a hit')
    check([nk for _, nk, _ in name_hits([('M', 'Kopanie daje {0} XP')], names_en, own)] == ['Overhaul.Name.Mining'],
          'a name rendered afresh was not a hit')
    check(name_hits([('T', 'Łowca Trofeów gotowy'), ('N', 'nic')], names_en, own) == [],
          'a nested name or a name-free string was a hit')
    check([nk for _, nk, _ in name_hits([('T', 'Myśliwy gotowy')], names_en, own)]
          == ['Fishing.SubSkill.TrophyHunter.Name'], 'a renamed sub-skill was not a hit (or Hunter was asked for)')
    check(stems('採掘') == ['採掘'] and stems('Bányászat') == ['bányás'] and stems('Буря') == ['бур']
          and stems('Axe') == ['axe'], 'stems: {!r} {!r}'.format(stems('Bányászat'), stems('Буря')))

    if failures:
        print('SELF-TEST FAILED ({}):'.format(len(failures)))
        for failure in failures:
            print('  - ' + failure)
        return 1
    print('SELF-TEST PASS (fragment refusals x4, value problems x13, merge order, markers x4, --correct x4, '
          'fingerprints x7, name check x6)')
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--lang', help='a locale file suffix: de, pt_BR, zh_CN, ...')
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--gaps', action='store_true')
    mode.add_argument('--apply', metavar='FRAGMENT')
    mode.add_argument('--correct', metavar='FRAGMENT')
    mode.add_argument('--sample', action='store_true')
    mode.add_argument('--names', action='store_true')
    mode.add_argument('--stale', action='store_true')
    mode.add_argument('--fingerprint', action='store_true')
    mode.add_argument('--retire', metavar='KEY[,KEY]')
    mode.add_argument('--same-meaning', metavar='KEY[,KEY]')
    mode.add_argument('--self-test', action='store_true')
    parser.add_argument('--fragment', help='--names: also check this fragment (before --apply)')
    parser.add_argument('--out', help='--gaps: write the work list here instead of stdout')
    parser.add_argument('--write', action='store_true', help='--apply / --correct / --fingerprint / --retire / '
                                                             '--same-meaning: write (default: dry run)')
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
    try:
        # Every language at once: English and the fingerprint file, never one --lang.
        if args.stale:
            return stale_command()
        if args.fingerprint:
            return fingerprint_command(args.write)
        if args.retire is not None:
            return retire_command(args.retire, args.write)
        if args.same_meaning is not None:
            return same_meaning_command(args.same_meaning, args.write)
    except (OSError, UnicodeDecodeError, ValueError) as e:
        print('could not run: {}'.format(e))
        return 2
    if not args.lang:
        parser.error('name a language with --lang')
    try:
        if args.gaps:
            return gaps(args.lang, args.out)
        if args.apply:
            return apply(args.lang, args.apply, args.write)
        if args.correct:
            return correct(args.lang, args.correct, args.write)
        if args.names:
            return names(args.lang, args.fragment)
        return sample(args.lang, args.n, args.seed)
    except (OSError, UnicodeDecodeError, ValueError) as e:
        print('{}: could not run: {}'.format(args.lang, e))
        return 2


if __name__ == '__main__':
    sys.exit(main())
