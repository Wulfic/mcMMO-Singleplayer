package com.gmail.nossr50.util.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.McTestRegistries;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * <b>Every milestone plaque reads in the client's language, and a client without mcMMO's assets reads English</b>
 * (TODO.md §93 L3). Each title and description, decoded by Minecraft's own {@link Advancement#CODEC}, must be a
 * {@code translate} with a {@code fallback}, its parts the same or a plain number; every key must be in
 * {@code en_us.json}; and rendered through Minecraft's own {@link Language} machinery the text must read the same with
 * {@code en_us.json} as with no lang file at all. A fallback that drifted from the lang file would show one English
 * to a vanilla client and another to a modded one; a literal would never translate.
 *
 * <p>Reads the processed resources off the test classpath (declared inputs), like {@link MilestoneAdvancementCodecTest}.
 */
class MilestoneAdvancementTranslationTest {

    private static final String ROOT_RESOURCE = "/data/mcmmo/advancement/milestone/root.json";
    private static final String LANG = "/assets/mcmmo/lang/";
    private static final String SUPER_BREAKER = "rank/mining_super_breaker/unlocked.json";

    private static RegistryOps<JsonElement> ops;

    @BeforeAll
    static void bootstrapMinecraft() {
        McTestRegistries.bootstrap();
        //? if >=26.3 {
        ops = RegistryOps.create(JsonOps.INSTANCE, VanillaRegistries.createWorldLookup());
        //?} else {
        /*ops = RegistryOps.create(JsonOps.INSTANCE, VanillaRegistries.createLookup());
        *///?}
    }

    @Test
    void everyPlaqueTranslatesAndItsFallbackIsTheLangFilesEnglish() {
        final Map<String, String> english = langFile("en_us");
        final Language withLangFile = language(english);
        final Language withoutLangFile = language(Map.of());
        final List<String> failures = new ArrayList<>();
        final Map<String, DisplayInfo> plaques = plaques();
        assertTrue(plaques.size() > 300, "expected the whole milestone datapack, decoded " + plaques.size());
        plaques.forEach((id, display) -> {
            for (Component text : List.of(title(display), description(display))) {
                untranslatable(text, english.keySet()).forEach(problem -> failures.add(id + ": " + problem));
                final String withFile = render(text, withLangFile);
                final String without = render(text, withoutLangFile);
                if (!withFile.equals(without)) {
                    failures.add(id + ": reads \"" + withFile + "\" with en_us.json but \"" + without
                            + "\" from its fallbacks");
                }
            }
        });
        assertEquals(List.of(), failures, "re-run scripts/gen-milestone-advancements.sh and "
                + "./gradlew :common:26.3:clientLang --args=--write");
    }

    @Test
    void aGermanClientReadsTheUpstreamSubSkillName() {
        // A positive: the composed title really takes a translated part from the generated de_de.json.
        final Map<String, String> german = new HashMap<>(langFile("en_us"));
        german.putAll(langFile("de_de"));
        final Component title = title(plaques().get(SUPER_BREAKER));
        final String name = german.get("mcmmo.subskill.mining_super_breaker");
        final String rendered = render(title, language(german));
        assertNotEquals("Super Breaker", name, "de_de.json has no German Super Breaker: nothing to prove");
        assertEquals(String.format(german.get("mcmmo.advancement.rank.unlocked.title"), name), rendered);
        assertEquals("Super Breaker Unlocked", render(title, language(langFile("en_us"))));
    }

    @Test
    void theCheckSeesALiteralAndAMissingFallback() {
        final Map<String, String> english = Map.of("k.title", "%s Unlocked", "k.part", "Part");
        assertEquals(List.of(), untranslatable(Component.translatableWithFallback("k.title", "%s Unlocked",
                Component.translatableWithFallback("k.part", "Part"), Component.literal("5")), english.keySet()));
        assertEquals(1, untranslatable(Component.literal("Super Breaker Unlocked"), english.keySet()).size());
        assertEquals(1, untranslatable(Component.translatable("k.title", Component.translatableWithFallback(
                "k.part", "Part")), english.keySet()).size(), "no fallback on the title");
        assertEquals(1, untranslatable(Component.translatableWithFallback("k.title", "%s Unlocked",
                Component.literal("Part")), english.keySet()).size(), "a literal word as a part");
        assertEquals(1, untranslatable(Component.translatableWithFallback("k.gone", "x"), english.keySet()).size(),
                "a key en_us.json lacks");
        // And the render comparison is real: a fallback that drifted from the lang file reads differently.
        final Component drifted = Component.translatableWithFallback("k.part", "Old part");
        assertNotEquals(render(drifted, language(english)), render(drifted, language(Map.of())));
    }

    /** Why {@code text} is not a translation the client can render in its language; empty when it is. */
    private static List<String> untranslatable(Component text, java.util.Set<String> keys) {
        final List<String> problems = new ArrayList<>();
        check(text, keys, problems, "the text");
        return problems;
    }

    private static void check(Component text, java.util.Set<String> keys, List<String> problems, String where) {
        if (!text.getSiblings().isEmpty()) {
            problems.add(where + " has siblings (text outside the translation)");
        }
        if (!(text.getContents() instanceof TranslatableContents translatable)) {
            problems.add(where + " is not a translate: \"" + text.getString() + "\"");
            return;
        }
        if (translatable.getFallback() == null) {
            problems.add(where + " (" + translatable.getKey() + ") has no fallback");
        }
        if (!keys.contains(translatable.getKey())) {
            problems.add(where + ": en_us.json has no " + translatable.getKey());
        }
        final Object[] args = translatable.getArgs();
        for (int i = 0; i < args.length; i++) {
            final String part = where + " part " + (i + 1);
            if (args[i] instanceof Component component && component.getContents() instanceof PlainTextContents plain) {
                if (!plain.text().matches("\\d+") || !component.getSiblings().isEmpty()) {
                    problems.add(part + " is literal text \"" + component.getString() + "\", not a number");
                }
            } else if (args[i] instanceof Component component) {
                check(component, keys, problems, part);
            } else if (!String.valueOf(args[i]).matches("\\d+")) {
                problems.add(part + " is literal \"" + args[i] + "\", not a number");
            }
        }
    }

    /** {@code text} as a client using {@code language} reads it (Minecraft's own substitution). */
    private static String render(Component text, Language language) {
        final Language previous = Language.getInstance();
        try {
            Language.inject(language);
            return text.getString();
        } finally {
            Language.inject(previous);
        }
    }

    private static Language language(Map<String, String> keys) {
        return new Language() {
            @Override
            public String getOrDefault(String key, String fallback) {
                return keys.getOrDefault(key, fallback);
            }

            @Override
            public boolean has(String key) {
                return keys.containsKey(key);
            }

            @Override
            public boolean isDefaultRightToLeft() {
                return false;
            }

            @Override
            public FormattedCharSequence getVisualOrder(FormattedText text) {
                return FormattedCharSequence.EMPTY;
            }
        };
    }

    /** A lang file off the classpath, read by Minecraft's own loader. */
    private static Map<String, String> langFile(String code) {
        final Map<String, String> keys = new LinkedHashMap<>();
        try (InputStream in = MilestoneAdvancementTranslationTest.class.getResourceAsStream(LANG + code + ".json")) {
            assertTrue(in != null, LANG + code + ".json is not on the test classpath");
            Language.loadFromJson(in, keys::put);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        assertTrue(!keys.isEmpty(), code + ".json is empty");
        return keys;
    }

    private static Component title(DisplayInfo display) {
        //? if >=26.3 {
        return display.title();
        //?} else {
        /*return display.getTitle();
        *///?}
    }

    private static Component description(DisplayInfo display) {
        //? if >=26.3 {
        return display.description();
        //?} else {
        /*return display.getDescription();
        *///?}
    }

    /** Every milestone advancement's display, by path under {@code milestone/}, decoded by Minecraft's codec. */
    private static Map<String, DisplayInfo> plaques() {
        final URL root = MilestoneAdvancementTranslationTest.class.getResource(ROOT_RESOURCE);
        assertTrue(root != null && "file".equals(root.getProtocol()), ROOT_RESOURCE + " is not a classpath file");
        final Path base;
        try {
            base = Path.of(root.toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new IllegalStateException("unusable resource URL " + root, e);
        }
        final Map<String, DisplayInfo> out = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(base)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                final String id = base.relativize(file).toString().replace('\\', '/');
                final Advancement advancement = Advancement.CODEC.parse(ops,
                        JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))).getOrThrow();
                final Supplier<AssertionError> none = () -> new AssertionError(id + " has no display");
                out.put(id, advancement.display().orElseThrow(none));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("failed to read milestone advancements under " + base, e);
        }
        return out;
    }
}
