package com.gmail.nossr50.neoforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.gmail.nossr50.loader.EntityData;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Every loader stores its markers under common's ids, so a world's markers mean the same on every build: Fabric's and
 * NeoForge's attachments, and Forge's {@code getPersistentData()} keys (TODO.md 85.H). Fabric's
 * {@code McMMOAttachmentsTest} pins the literals common ships (TODO.md 85.G).
 *
 * <p>It reads the three SOURCES. Loading NeoForge's holders needs a bootstrapped game: {@code DeferredRegister}
 * touches the vanilla registries ({@code Not bootstrapped (called from registry minecraft:game_event)}, measured
 * 2026-10-28). So the check is on the source text: each registration names common's constant, and no file
 * spells an id of its own.
 */
class EntityDataIdsTest {

    private static final String NEOFORGE =
            "neoforge/src/main/java/com/gmail/nossr50/neoforge/McMMONeoForgeAttachments.java";
    private static final String FABRIC = "fabric/src/main/java/com/gmail/nossr50/fabric/McMMOAttachments.java";
    private static final String FORGE = "forge/src/main/java/com/gmail/nossr50/forge/ForgeEntityData.java";

    /** NeoForge: {@code ATTACHMENT_TYPES.register(<id>, ...)}. */
    private static final Pattern NEOFORGE_REGISTER = Pattern.compile("ATTACHMENT_TYPES\\.register\\(\\s*([^,\\s]+)\\s*,");
    /** Fabric: {@code Identifier.fromNamespaceAndPath(McMMOMod.MOD_ID, <id>)}. */
    private static final Pattern FABRIC_REGISTER =
            Pattern.compile("Identifier\\.fromNamespaceAndPath\\(\\s*McMMOMod\\.MOD_ID\\s*,\\s*([^)\\s]+)\\s*\\)");
    /** Forge: {@code McMMOMod.MOD_ID + ":" + <id>;}, a getPersistentData() key. */
    private static final Pattern FORGE_KEY =
            Pattern.compile("McMMOMod\\.MOD_ID\\s*\\+\\s*\":\"\\s*\\+\\s*([^;\\s]+)\\s*;");

    @Test
    void neoForgeRegistersCommonsConstantsAndNoLiteral() throws IOException {
        assertRegisters(NEOFORGE, NEOFORGE_REGISTER);
    }

    @Test
    void fabricRegistersCommonsConstantsAndNoLiteral() throws IOException {
        assertRegisters(FABRIC, FABRIC_REGISTER);
    }

    @Test
    void forgeKeysOnCommonsConstantsAndNoLiteral() throws IOException {
        assertRegisters(FORGE, FORGE_KEY);
    }

    /** The detector itself: a planted literal id is read as the id it names, so the assertion above can fail. */
    @Test
    void theScanReadsALiteralIdAsALiteral() {
        final Matcher m = NEOFORGE_REGISTER.matcher("ATTACHMENT_TYPES.register(\"bred_by\", () -> x)");
        assertEquals(true, m.find(), "the NeoForge pattern no longer matches a registration");
        assertEquals("\"bred_by\"", m.group(1));
        final Matcher f = FABRIC_REGISTER.matcher("Identifier.fromNamespaceAndPath(McMMOMod.MOD_ID, \"mob_origin\")");
        assertEquals(true, f.find(), "the Fabric pattern no longer matches a registration");
        assertEquals("\"mob_origin\"", f.group(1));
        final Matcher g = FORGE_KEY.matcher("String BRED_BY = McMMOMod.MOD_ID + \":\" + \"bred_by\";");
        assertEquals(true, g.find(), "the Forge pattern no longer matches a key");
        assertEquals("\"bred_by\"", g.group(1));
    }

    private static void assertRegisters(String relative, Pattern registration) throws IOException {
        final String repoRoot = System.getProperty("mcmmo.repoRoot");
        assertNotNull(repoRoot, "neoforge/build.gradle passes mcmmo.repoRoot to every Test task");
        final String source = Files.readString(Path.of(repoRoot, relative), StandardCharsets.UTF_8);

        final Matcher m = registration.matcher(source);
        final StringBuilder found = new StringBuilder();
        while (m.find()) {
            found.append(found.isEmpty() ? "" : ",").append(m.group(1));
        }
        // Order is each file's declaration order: bred-by, then mob-origin, in both.
        assertEquals("BRED_BY_ID,MOB_ORIGIN_ID", found.toString(),
                relative + " must register exactly common's two ids, by constant: an id spelled here can drift from "
                        + "the other loader's, and every marker the other build wrote is then dropped");
        for (String literal : new String[] {EntityData.BRED_BY_ID, EntityData.MOB_ORIGIN_ID}) {
            assertFalse(source.contains('"' + literal + '"'),
                    relative + " spells the id \"" + literal + "\" itself; use common's EntityData constant");
        }
    }
}
