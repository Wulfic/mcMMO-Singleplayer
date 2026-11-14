package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * advanced.yml's Steel Arm Style block says what the code does (TODO.md §87.E9, E9-M8). Its comment was upstream's:
 * {@code BonusMin}, {@code BonusMax}, {@code IncreaseLevel}, three keys nothing reads, above a block whose real keys
 * are {@code Damage_Override} and {@code Override.Rank_N} ({@code AdvancedConfig#isSteelArmDamageCustom},
 * {@code #getSteelArmOverride}) and whose default is {@code UnarmedManager#getSteelArmStyleDamage}'s formula. Scoped to
 * that block, as {@code AxesWikiTest#armorImpactsCommentNamesOnlyKeysThatExist} is to Armor Impact's.
 */
class SteelArmStyleCommentTest {

    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");

    private static String block() throws IOException {
        final String yml = Files.readString(ADVANCED).replace("\r\n", "\n");
        final int start = yml.indexOf("        SteelArmStyle:\n");
        final int end = yml.indexOf("            Override:\n", start);
        assertTrue(start >= 0 && end > start, ADVANCED + " has no Unarmed SteelArmStyle block with an Override table");
        return yml.substring(start, end);
    }

    @Test
    void theCommentNamesOnlyKeysThatExist() throws IOException {
        final String block = block();
        for (String ghost : List.of("BonusMin", "BonusMax", "IncreaseLevel")) {
            assertFalse(block.contains(ghost), ADVANCED + "'s SteelArmStyle block still documents " + ghost
                    + ", a key nothing reads");
        }
        assertTrue(block.contains("0.5 + rank / 2") && block.contains("Damage_Override: true"),
                ADVANCED + "'s SteelArmStyle comment must state the formula and what Damage_Override does");
    }

    @Test
    void theShippedOverrideTableEqualsTheFormulaAsTheCommentSays() throws IOException {
        // The comment claims switching Damage_Override on changes nothing until the table is edited. The formula is
        // UnarmedManager#getSteelArmStyleDamage's: 0.5 + rank / 2, plus (1 + rank - 18) from rank 18.
        final YamlConfiguration yml = YamlConfiguration.loadConfiguration(ADVANCED);
        int rows = 0;
        for (int rank = 1; yml.contains("Skills.Unarmed.SteelArmStyle.Override.Rank_" + rank); rank++) {
            final double formula = 0.5 + rank / 2.0 + (rank >= 18 ? 1 + rank - 18 : 0);
            assertEquals(formula, yml.getDouble("Skills.Unarmed.SteelArmStyle.Override.Rank_" + rank), 1e-9,
                    "Override.Rank_" + rank + " differs from the formula");
            rows++;
        }
        assertEquals(20, rows, "Steel Arm Style has 20 ranks; the Override table lists " + rows);
        final String block = block();
        assertTrue(block.contains("+1 at rank 1") && block.contains("+13.5 at rank 20"),
                "the comment's endpoints must be the formula's: +1 at rank 1, +13.5 at rank 20");
    }
}
