# Translations

mcMMO-SP speaks **21 languages**. Each player reads mcMMO in the language **their own Minecraft client is set to**. There is nothing to install and nothing to configure. Change the language in Minecraft's **Options → Language** and mcMMO follows at once, with no restart.

What is translated: chat messages, `/mcstats` and the other command output, ability and level-up messages, the in-game settings screens, and the milestone advancement plaques.

What stays English: this wiki, the comments in the config files, and the server log.

---

## The languages

| Language | Minecraft language codes | Strings from upstream mcMMO's translators | Machine-translated |
|---|---|---|---|
| Chinese (Simplified) | `zh_cn` | 1028 | 806 |
| Chinese (Traditional) | `zh_tw`, `zh_hk` | 988 | 846 |
| Czech | `cs_cz` | 507 | 1327 |
| Danish | `da_dk` | 351 | 1483 |
| Dutch | `nl_nl`, `nl_be` | 351 | 1483 |
| English | `en_us` and every language not listed here | (the source) | |
| Finnish | `fi_fi` | 153 | 1681 |
| French | `fr_fr`, `fr_ca`, `fr_ch` | 878 | 956 |
| German | `de_de`, `de_at`, `de_ch` | 915 | 919 |
| Hungarian | `hu_hu` | 910 | 924 |
| Italian | `it_it` | 978 | 856 |
| Japanese | `ja_jp` | 987 | 847 |
| Korean | `ko_kr` | 928 | 906 |
| Lithuanian | `lt_lt` | 890 | 944 |
| Polish | `pl_pl` | 888 | 946 |
| Portuguese (Brazil) | `pt_br`, `pt_pt` | 992 | 842 |
| Russian | `ru_ru` | 941 | 893 |
| Spanish | `es_es`, `es_mx`, `es_ar`, `es_cl`, `es_ec`, `es_uy`, `es_ve` | 998 | 836 |
| Swedish | `sv_se` | 125 | 1709 |
| Thai | `th_th` | 424 | 1410 |
| Welsh | `cy_gb` | 131 | 1703 |

Every language has every string. A string is **from upstream** when [mcMMO](https://github.com/mcMMO-Dev/mcMMO)'s own community translated it and this port still uses exactly the English it was translated from. The rest were **machine-translated** for this port, so they can read stiffly or get a term wrong. If you find one, please report it (see [below](#fix-a-string)).

Portugal Portuguese (`pt_pt`) reads the Brazilian translation, and Hong Kong Chinese (`zh_hk`) reads Traditional Chinese, because upstream ships no separate file for either. Any language mcMMO does not ship reads English.

### Force one language for everyone

`General.Locale` in `config.yml` is `auto` by default, which gives each player their own client's language. Set it to a language code (`de`, `de_de`, `pt_br`) to send that language to every player, or to `en` to force English. See [Configuration](Configuration#choose-the-language). This setting covers the messages the server sends. The settings screens and advancement plaques are drawn by each player's own client, so they always follow that client's language.

### On a server

Chat messages are translated on the server, so a player gets their language even when their client does not have mcMMO installed. The settings screens and the advancement plaques need mcMMO on the client. A client without it shows the plaques in English.

---

## Fix a string

The easiest way is to [open an issue](https://github.com/Wulfic/mcMMO-Singleplayer/issues). Give the language, the text as you saw it, where you saw it, and what it should say. That is all a maintainer needs.

To make the fix yourself in a pull request:

1. **Find the file.** The strings live in `common/src/main/resources/com/gmail/nossr50/locale/locale_<code>.properties` (`locale_de.properties`, `locale_pt_BR.properties`, ...). Search it for the wrong text to find the line.
2. **Remove the old line, wherever it is**, and **add your fixed line at the very end of the file**, under `# Corrected by hand - no script rewrites these lines`.
3. **Run the locale tests:** `./gradlew :common:26.3:test --tests "com.gmail.nossr50.locale.*"`. They name any line that breaks a rule.
4. If the key starts with `mcmmo.` (a settings screen or an advancement plaque), also run `./gradlew :common:26.3:clientLang --args=--write`. It regenerates the files under `assets/mcmmo/lang/`. Never edit those by hand.

Instead of steps 1 and 2, you can write your fixes as `key=text` lines in a file of their own and let the script place them: `python3 scripts/machine-translations.py --correct my-fixes.properties --lang de`. That is a dry run: it shows each old line and its replacement and writes nothing. Add `--write` to apply it.

### The rules a line must keep

- **UTF-8**, one `key=text` per line. Write your language's own letters; no `\u` escapes needed.
- **Keep every `{0}`, `{1}`, ... from the English.** You may move them, but you can't drop or add one, and the text can't hold any other `{`. Keys starting `mcmmo.` use Minecraft's `%s` instead, and the same applies.
- **Keep the English's colour codes**: `&` plus one of `0-9`, `a-f`, `k-o` or `r` (`&a` green, `&l` bold), `&#RRGGBB`, or a name such as `[[GOLD]]`. Keys starting `mcmmo.` take no colour codes.
- **Write an apostrophe once** (`don't`). mcMMO doubles it itself, so a doubled one shows up as two.

### Why there are three sections

Each locale file is in three parts, and each part has one owner:

| Section | Starts at | Who writes it |
|---|---|---|
| Upstream's human translations | the top of the file | `scripts/import-upstream-locales.py`. A re-import from a newer upstream replaces this section. |
| Machine-translated | `# Machine-translated for 2.0.0 - corrections welcome` | `scripts/machine-translations.py --apply`. It merges new strings in, sorted. |
| Corrected by hand | `# Corrected by hand - no script rewrites these lines` | People. No script changes this section. |

A fix written into either of the first two sections would be lost or buried the next time a script runs. That is why step 2 moves it to the end.

---

## When the English changes (for maintainers)

Each English string has a fingerprint in `common/src/test/resources/locale-english-fingerprints.txt`. When the English is reworded, the fingerprint no longer matches and the test suite fails, naming the key. That stops a change to the English from leaving 20 translations of the old text behind.

`python3 scripts/machine-translations.py --stale` lists every key whose English changed, is new, or is gone. Then:

| The change | Run | Effect |
|---|---|---|
| A new key | `--fingerprint --write` | Records it. The suite then fails until every language has the string: `--gaps --lang <code>` lists what is missing, `--apply <fragment> --lang <code> --write` adds it. |
| The meaning changed | `--retire <key> --write` | Removes that key's line from all 20 languages and renews the fingerprint. The suite fails until each language translates the new English (`--gaps` / `--apply` again). |
| Same meaning (a typo, punctuation) | `--same-meaning <key> --write` | Renews the fingerprint and keeps every translation. |

Every command is a dry run without `--write`. Run `--help` for the full list.

---

## Known limits

- **Numbers use US formatting** in every language (`1,234.5`).
- **The wiki and the config file comments are English only.**
- Machine-translated strings were spot-checked by translating a random sample back into English. That catches meaning errors, not awkward style.
