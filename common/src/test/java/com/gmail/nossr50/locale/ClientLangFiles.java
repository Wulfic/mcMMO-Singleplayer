package com.gmail.nossr50.locale;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import com.gmail.nossr50.mc.client.settings.SettingsScreenText;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The client's lang files, generated from the locale {@code .properties} files (TODO.md §93 L3).
 *
 * <p>A locale key starting {@value #PREFIX} is a <b>client</b> string: the client renders it from
 * {@code assets/mcmmo/lang/<code>.json} (settings screens, milestone advancements). It is written in Minecraft's
 * format ({@code %s}, {@code %1$s}, {@code %%}), never MessageFormat's {@code {0}}, and carries no colour code. Each
 * language's {@code .properties} stays the one source (its provenance header and machine-translated section cover these
 * keys too); this class turns them into one JSON file per Minecraft client code, because Minecraft reads {@code en_us}
 * and then the EXACT selected code's file: there is no {@code de_at} → {@code de_de} step, so {@code de_at.json} exists.
 *
 * <p>English comes from three places: the settings catalogue (the screens, {@link #screenEnglish}), the
 * {@value #PREFIX} keys of {@code locale_en_US.properties} (the plaques), and the <b>derived name keys</b>:
 * {@code mcmmo.skill.<skill>} is {@code Overhaul.Name.<Skill>} and {@code mcmmo.subskill.<sub_skill>} is
 * {@code <Parent>.SubSkill.<Name>.Name}, read from each language's server strings, so upstream's human names reach the
 * plaques with no copy. A translated value that is not a clean Minecraft string is left out of that language (it reads
 * English) and reported; an English one stops the run.
 *
 * <p>Run by {@code ./gradlew :common:26.3:clientLang} (a dry run: it prints what would change) and
 * {@code --args="--write"} (writes each changed file through a temp file). It never deletes: a committed lang file it
 * would not produce is reported, exits 1, and fails {@code ClientLangFilesTest} until a person removes it.
 */
public final class ClientLangFiles {

    /** Every client-string key starts with this; the server never reads one. */
    public static final String PREFIX = "mcmmo.";
    static final String SKILL_PREFIX = PREFIX + "skill.";
    static final String SUBSKILL_PREFIX = PREFIX + "subskill.";
    /** Minecraft's always-loaded language; every other file only overrides some of its keys. */
    static final String ENGLISH_FILE = "en_us";
    static final String LANG_DIR = "assets/mcmmo/lang";
    static final String LOCALE_DIR = "com/gmail/nossr50/locale";
    static final String CLIENT_CODES = "/minecraft-language-codes.txt";

    /** Minecraft's own {@code TranslatableContents} format pattern: what the client will try to substitute. */
    private static final Pattern MC_FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");
    private static final Pattern BRACE_ARGUMENT = Pattern.compile("\\{\\d");
    /** Legacy {@code &x} / section-sign codes, mcMMO's {@code [[TOKEN]]}s and {@code &#rrggbb}: never client text. */
    private static final Pattern COLOUR = Pattern.compile("&[0-9a-fk-orA-FK-OR#]|§|\\[\\[[A-Z_]+]]");

    private ClientLangFiles() {
    }

    // --- sources ----------------------------------------------------------------------------------------------------

    /** The settings screens' English: the catalogue's labels and tooltips, plus the screen's own lines. */
    public static Map<String, String> screenEnglish() {
        final Map<String, String> keys = new LinkedHashMap<>();
        keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + "title", "mcMMO Settings");
        for (String category : McMMOSettings.categories()) {
            keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + McMMOSettings.sectionId(category), category);
        }
        for (ConfigSetting setting : McMMOSettings.all()) {
            keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + setting.id(), setting.label());
            if (setting.tooltip() != null) {
                keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + setting.id() + ".tooltip", setting.tooltip());
            }
        }
        // Forge's own screen (TODO.md 85.R-am.3): its lines that are not a setting's.
        keys.putAll(SettingsScreenText.english());
        return keys;
    }

    /**
     * Derived client key → the server key its value is read from, in write order: every skill's name, then every
     * ranked sub-skill's (the ones a rank plaque names). The parent is the enum name's prefix, as the plaque generator
     * reads it ({@link SubSkillType#getParentSkill} needs a running mod).
     */
    static Map<String, String> derivedKeys() {
        final Map<String, String> out = new LinkedHashMap<>();
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            out.put(SKILL_PREFIX + skill.name().toLowerCase(Locale.ROOT), "Overhaul.Name." + capitalized(skill.name()));
        }
        for (SubSkillType subSkill : SubSkillType.values()) {
            if (subSkill.getNumRanks() <= 0) {
                continue;
            }
            final String parent = subSkill.name().substring(0, subSkill.name().indexOf('_'));
            out.put(SUBSKILL_PREFIX + subSkill.name().toLowerCase(Locale.ROOT),
                    capitalized(parent) + ".SubSkill." + subSkill.getNiceNameNoSpaces(subSkill) + ".Name");
        }
        return out;
    }

    private static String capitalized(String upper) {
        return upper.charAt(0) + upper.substring(1).toLowerCase(Locale.ROOT);
    }

    /** A {@code .properties} file in file order, read as strict UTF-8 (a mis-encoded file throws). */
    static LinkedHashMap<String, String> readProperties(byte[] bytes) throws IOException {
        final LinkedHashMap<String, String> ordered = new LinkedHashMap<>();
        final Properties properties = new Properties() {
            @Override
            public synchronized Object put(Object key, Object value) {
                ordered.put((String) key, (String) value);
                return super.put(key, value);
            }
        };
        try (Reader reader = LocaleLoader.strictUtf8(new ByteArrayInputStream(bytes))) {
            properties.load(reader);
        }
        return ordered;
    }

    /** Minecraft's client language codes, from the committed list (test resource). */
    static List<String> clientCodes() throws IOException {
        try (InputStream in = ClientLangFiles.class.getResourceAsStream(CLIENT_CODES)) {
            if (in == null) {
                throw new IOException(CLIENT_CODES + " is not on the test classpath");
            }
            final List<String> codes = new ArrayList<>();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                final String code = line.strip();
                if (!code.isEmpty() && !code.startsWith("#")) {
                    codes.add(code);
                }
            }
            return codes;
        }
    }

    // --- derivation ---------------------------------------------------------------------------------------------------

    /** What a derivation produced: the files (name → ordered keys) and every value it left out, with why. */
    record Result(Map<String, Map<String, String>> files, List<String> rejected) {
    }

    /**
     * The lang files. {@code properties} maps a locale file suffix ({@code en_US}, {@code de}, ...) to its keys;
     * {@code shipped} is the suffix table the server resolves against, so a client reads the same file as its chat.
     *
     * @throws IllegalStateException when English itself is broken: a missing derived name, or an English client
     *     string that is not a clean Minecraft string
     */
    static Result derive(Map<String, String> screenEnglish, Function<String, Map<String, String>> properties,
            List<String> clientCodes, List<String> shipped) {
        final Map<String, String> derived = derivedKeys();
        final Map<String, String> englishProperties = properties.apply(LocaleLoader.ENGLISH_SUFFIX);

        final Map<String, String> english = new LinkedHashMap<>(screenEnglish);
        final List<String> broken = new ArrayList<>();
        englishProperties.forEach((key, value) -> {
            if (!key.startsWith(PREFIX)) {
                return;
            }
            if (derived.containsKey(key)) {
                broken.add(key + ": a derived name key; its value comes from " + derived.get(key));
            } else if (english.putIfAbsent(key, value) != null) {
                broken.add(key + ": also a settings-catalogue key");
            }
        });
        derived.forEach((key, source) -> {
            final String value = englishProperties.get(source);
            if (value == null) {
                broken.add(key + ": English has no " + source);
            } else {
                english.put(key, value);
            }
        });
        english.forEach((key, value) -> problems(value, value).forEach(p -> broken.add(key + ": " + p)));
        if (!broken.isEmpty()) {
            throw new IllegalStateException("English client strings are broken:\n  " + String.join("\n  ", broken));
        }

        final Map<String, Map<String, String>> files = new LinkedHashMap<>();
        files.put(ENGLISH_FILE, english);
        final List<String> rejected = new ArrayList<>();
        for (String code : clientCodes) {
            final List<String> chain = McLocale.chainFor(code, shipped);
            if (chain.isEmpty() || code.equals(ENGLISH_FILE)) {
                continue;
            }
            final Map<String, String> file = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : english.entrySet()) {
                final String key = entry.getKey();
                final String sourceKey = derived.getOrDefault(key, key);
                for (String suffix : chain) {
                    final String value = properties.apply(suffix).get(sourceKey);
                    if (value == null) {
                        continue;
                    }
                    final List<String> problems = problems(value, entry.getValue());
                    if (problems.isEmpty()) {
                        file.put(key, value);
                    } else {
                        rejected.add(code + " " + key + " (locale_" + suffix + " " + sourceKey + "): "
                                + String.join("; ", problems));
                    }
                    break;
                }
            }
            if (!file.isEmpty()) {
                files.put(code, file);
            }
        }
        return new Result(files, rejected);
    }

    /**
     * Why {@code value} cannot be a client string standing in for {@code english}; empty when it can. Minecraft
     * substitutes {@code %s} and {@code %n$s}, writes {@code %%} as a percent sign, and falls back to the raw template
     * for anything else its pattern matches (a lone {@code %} at the end, {@code %d}): the player would see the
     * placeholders. The arguments used must be English's, so no argument is dropped or invented.
     */
    static List<String> problems(String value, String english) {
        final List<String> problems = new ArrayList<>();
        if (value.isBlank()) {
            problems.add("blank");
        }
        if (BRACE_ARGUMENT.matcher(value).find()) {
            problems.add("a {n} argument: client strings use %s");
        }
        if (COLOUR.matcher(value).find()) {
            problems.add("a colour code: client strings take their colour from the component");
        }
        final List<String> format = new ArrayList<>();
        final TreeSet<Integer> arguments = arguments(value, format);
        problems.addAll(format);
        if (format.isEmpty()) {
            final TreeSet<Integer> expected = arguments(english, new ArrayList<>());
            if (!arguments.equals(expected)) {
                problems.add("uses arguments " + arguments + ", English uses " + expected);
            }
        }
        return problems;
    }

    /** The 1-based argument indices {@code text} substitutes; format errors go to {@code errors}. */
    private static TreeSet<Integer> arguments(String text, List<String> errors) {
        final TreeSet<Integer> used = new TreeSet<>();
        final Matcher m = MC_FORMAT.matcher(text);
        int sequential = 0;
        while (m.find()) {
            final String conversion = m.group(2);
            if ("%".equals(conversion) && m.group(1) == null) {
                continue;
            }
            if (!"s".equals(conversion)) {
                errors.add("'" + m.group() + "' is not a Minecraft format (%s, %1$s, or %% for a percent sign)");
                continue;
            }
            used.add(m.group(1) != null ? Integer.parseInt(m.group(1)) : ++sequential);
        }
        return used;
    }

    // --- files ------------------------------------------------------------------------------------------------------

    /** The file's text: Gson's pretty printing, no HTML escaping, LF, a final newline. */
    static String render(Map<String, String> keys) {
        final JsonObject json = new JsonObject();
        keys.forEach(json::addProperty);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json) + "\n";
    }

    /** A committed lang file's keys, in file order. */
    static Map<String, String> parse(String text) {
        final Map<String, String> keys = new LinkedHashMap<>();
        JsonParser.parseString(text).getAsJsonObject().entrySet()
                .forEach(e -> keys.put(e.getKey(), e.getValue().getAsString()));
        return keys;
    }

    /** Every locale file under {@code resources}, by suffix. */
    static Map<String, Map<String, String>> readLocales(Path resources) throws IOException {
        final Map<String, Map<String, String>> out = new LinkedHashMap<>();
        final Pattern name = Pattern.compile("locale_(.+)\\.properties");
        try (Stream<Path> files = Files.list(resources.resolve(LOCALE_DIR))) {
            for (Path file : files.sorted().toList()) {
                final Matcher m = name.matcher(file.getFileName().toString());
                if (m.matches()) {
                    out.put(m.group(1), readProperties(Files.readAllBytes(file)));
                }
            }
        }
        return out;
    }

    /** The derivation for the files under {@code resources}: the shipped table, the real client codes. */
    static Result derive(Path resources) throws IOException {
        final Map<String, Map<String, String>> locales = readLocales(resources);
        return derive(screenEnglish(), suffix -> {
            final Map<String, String> file = locales.get(suffix);
            if (file == null) {
                throw new IllegalStateException("no locale_" + suffix + ".properties under " + resources);
            }
            return file;
        }, clientCodes(), McLocale.SHIPPED);
    }

    /** Committed {@code *.json} under the lang directory, by code. */
    static Map<String, Path> committed(Path resources) throws IOException {
        final Map<String, Path> out = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(resources.resolve(LANG_DIR))) {
            for (Path file : files.sorted().toList()) {
                final String name = file.getFileName().toString();
                if (name.endsWith(".json")) {
                    out.put(name.substring(0, name.length() - ".json".length()), file);
                }
            }
        }
        return out;
    }

    /**
     * {@code [--write] <main resources dir>}. Exit 0: done (or, in a dry run, nothing to do or only changes to write);
     * 1: a committed file this would not produce (remove it by hand); 2: bad arguments or the wrong directory.
     */
    public static void main(String[] args) throws IOException {
        boolean write = false;
        Path resources = null;
        for (String arg : args) {
            if (arg.equals("--write")) {
                write = true;
            } else if (resources == null && !arg.startsWith("--")) {
                resources = Path.of(arg).toAbsolutePath().normalize();
            } else {
                System.err.println("usage: ClientLangFiles [--write] <common/src/main/resources>; unknown: " + arg);
                System.exit(2);
            }
        }
        if (resources == null || !Files.isRegularFile(resources.resolve(LOCALE_DIR).resolve("locale_en_US.properties"))
                || !Files.isDirectory(resources.resolve(LANG_DIR))) {
            System.err.println("refusing: " + resources + " is not common's main resources (no "
                    + LOCALE_DIR + "/locale_en_US.properties or no " + LANG_DIR + ")");
            System.exit(2);
        }
        final Path langDir = resources.resolve(LANG_DIR);
        final Result result = derive(resources);
        final Map<String, Path> committed = committed(resources);

        int changed = 0;
        for (Map.Entry<String, Map<String, String>> file : result.files().entrySet()) {
            final Path target = langDir.resolve(file.getKey() + ".json").normalize();
            if (!target.startsWith(langDir)) {
                throw new IllegalStateException("refusing to write outside " + langDir + ": " + target);
            }
            final String text = render(file.getValue());
            final boolean exists = Files.exists(target);
            if (exists && Files.readString(target, StandardCharsets.UTF_8).equals(text)) {
                continue;
            }
            changed++;
            final String what = (exists ? "changed " : "new     ") + target.getFileName() + " ("
                    + file.getValue().size() + " keys)";
            if (write) {
                final Path temp = Files.createTempFile(langDir, file.getKey() + ".", ".tmp");
                Files.writeString(temp, text, StandardCharsets.UTF_8);
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                System.out.println("wrote   " + what);
            } else {
                System.out.println("would write " + what);
            }
        }
        for (String rejection : result.rejected()) {
            System.out.println("left out (reads English): " + rejection);
        }
        final List<String> stale = new ArrayList<>(committed.keySet());
        stale.removeAll(result.files().keySet());
        for (String code : stale) {
            System.out.println("STALE: " + committed.get(code) + " is not generated any more; remove it by hand "
                    + "(git rm). This tool never deletes.");
        }
        System.out.println(result.files().size() + " lang files, " + changed + (write ? " written" : " to write")
                + ", " + result.rejected().size() + " values left out, " + stale.size() + " stale"
                + (write ? "" : " (dry run: --write to apply)"));
        if (!stale.isEmpty()) {
            System.exit(1);
        }
    }
}
