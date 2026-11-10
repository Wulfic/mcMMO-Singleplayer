package com.gmail.nossr50.config.skills.alchemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionSpec;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionStage;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformItem;
import com.gmail.nossr50.util.McTestRegistries;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises {@link PotionConfig} + {@link PotionStage} end-to-end against the real bundled
 * {@code potions.yml} / {@code experience.yml}. Like {@code RepairConfigTest} this is MC-typed at load
 * time — every ingredient resolves against the live item registry and every potion's base type /
 * effects against {@code Registries.POTION}/{@code STATUS_EFFECT} — so it runs under the
 * {@code fabric-loader-junit} ("Knot") registry harness. Assertions pin the shipped brewing tree, not
 * a hand-rolled fixture.
 *
 * <p>{@link McMMOMod#setPotionConfig} is wired in {@code @BeforeEach} because {@link AlchemyPotion#getChild}
 * resolves child names back through {@code McMMOMod.getPotionConfig()}, exactly as the runtime does.
 */
class PotionConfigTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private PotionConfig potionConfig;
    private ExperienceConfig experienceConfig;

    @BeforeEach
    void setUp(@TempDir Path dir) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dir));
        experienceConfig = new ExperienceConfig(dir);
        McMMOMod.setExperienceConfig(experienceConfig);
        potionConfig = new PotionConfig(dir);
        McMMOMod.setPotionConfig(potionConfig);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setPotionConfig(null);
        McMMOMod.setExperienceConfig(null);
        McMMOMod.setGeneralConfig(null);
    }

    @Test
    void loadsTheBundledBrewingTree() {
        assertTrue(potionConfig.getLoadedPotionCount() > 0,
                "bundled potions.yml should yield potions");
    }

    @Test
    void concoctionTiersLoadAndCascade() {
        final List<PlatformItem> tier1 = potionConfig.getIngredients(1);
        final List<PlatformItem> tier2 = potionConfig.getIngredients(2);
        assertFalse(tier1.isEmpty(), "tier 1 ingredients load");
        assertTrue(tier1.stream().anyMatch(s -> s.unwrap().is(Items.BLAZE_POWDER)),
                "tier 1 includes Blaze Powder");
        // Each tier includes every lower tier's ingredients, so tier 2 is strictly larger.
        assertTrue(tier2.size() > tier1.size(), "tier 2 cascades tier 1's ingredients plus its own");
        assertTrue(tier2.stream().anyMatch(s -> s.unwrap().is(Items.BLAZE_POWDER)),
                "the cascade carries tier 1 ingredients into tier 2");
    }

    @Test
    void resolvesAWaterPotionByItemStack() {
        // A vanilla water bottle must be recognised as the config's POTION_OF_WATER.
        final PlatformItem waterBottle = new PlatformItem(
                PotionContents.createItemStack(Items.POTION, Potions.WATER));
        final AlchemyPotion potion = potionConfig.getPotion(waterBottle);
        assertNotNull(potion, "a vanilla water bottle resolves to a config potion");
        assertEquals("POTION_OF_WATER", potion.getPotionConfigName());
        assertTrue(potionConfig.isValidPotion(waterBottle));
    }

    @Test
    void ingredientDrivesTheChildTransition() {
        // AWKWARD + SUGAR brews into POTION_OF_SWIFTNESS (shipped tree).
        final AlchemyPotion awkward = potionConfig.getPotion("POTION_OF_AWKWARD");
        assertNotNull(awkward, "POTION_OF_AWKWARD is in the tree");
        final AlchemyPotion child = awkward.getChild(new PlatformItem(new ItemStack(Items.SUGAR)));
        assertNotNull(child, "SUGAR is a valid ingredient on an Awkward potion");
        assertEquals("POTION_OF_SWIFTNESS", child.getPotionConfigName());
        // A non-ingredient returns no child.
        assertNull(awkward.getChild(new PlatformItem(new ItemStack(Items.DIRT))),
                "dirt is not a valid brewing ingredient");
    }

    @Test
    void potionStageOfATransitionSelectsTheXpTier() {
        final AlchemyPotion awkward = potionConfig.getPotion("POTION_OF_AWKWARD");
        final AlchemyPotion swiftness = potionConfig.getPotion("POTION_OF_SWIFTNESS");
        assertNotNull(swiftness, "POTION_OF_SWIFTNESS is in the tree");

        // Awkward has no effects (stage 1); Swiftness carries its base speed effect (stage 2). The
        // input is not a water bottle and the stages differ, so no top-stage bump -> stage TWO.
        final PotionStage stage = PotionStage.getPotionStage(awkward, swiftness);
        assertEquals(PotionStage.TWO, stage);
        // experience.yml Stage_2 = 1111.
        assertEquals(1111.0, experienceConfig.getPotionXP(stage), 1.0e-9);
    }

    @Test
    void perStageXpMatchesTheBundledTable() {
        assertEquals(666.0, experienceConfig.getPotionXP(PotionStage.ONE), 1.0e-9);
        assertEquals(1111.0, experienceConfig.getPotionXP(PotionStage.TWO), 1.0e-9);
        assertEquals(1750.0, experienceConfig.getPotionXP(PotionStage.THREE), 1.0e-9);
        assertEquals(2250.0, experienceConfig.getPotionXP(PotionStage.FOUR), 1.0e-9);
        assertEquals(0.0, experienceConfig.getPotionXP(PotionStage.FIVE), 1.0e-9);
    }

    @Test
    void everyLoadedPotionCarriesPotionContents() {
        // Invariant: nothing garbage leaks past the load skips — every parsed potion has a resolved
        // base potion (which is what stage/child resolution reads).
        final AlchemyPotion water = potionConfig.getPotion("POTION_OF_WATER");
        final PotionSpec spec = water.getSpec();
        assertNotNull(spec, "a loaded potion always carries potion contents");
        assertNotNull(spec.basePotionId(), "and a resolved base potion");
        // The id is namespaced, not a bare path — bare-path equality would match another mod's
        // "swiftness" against vanilla's during brew matching.
        assertEquals("minecraft:water", spec.basePotionId());
    }

    @Test
    void splashConversionRaisesTheStage() {
        // POTION_OF_ABSORPTION (custom Absorption effect) -> stage TWO; its splash child adds the
        // dispersion step -> stage THREE.
        final AlchemyPotion absorption = potionConfig.getPotion("POTION_OF_ABSORPTION");
        assertNotNull(absorption, "POTION_OF_ABSORPTION is in the tree");
        assertEquals(PotionStage.TWO, PotionStage.getPotionStage(absorption));

        final AlchemyPotion splash =
                absorption.getChild(new PlatformItem(new ItemStack(Items.GUNPOWDER)));
        assertNotNull(splash, "gunpowder converts Absorption to its splash variant");
        assertTrue(splash.isSplash(), "the child is a splash potion");
        assertEquals(PotionStage.THREE, PotionStage.getPotionStage(splash));
    }

    @Test
    void toItemClonesWithRequestedCount() {
        final AlchemyPotion water = potionConfig.getPotion("POTION_OF_WATER");
        final PlatformItem three = water.toItem(3);
        assertEquals(3, three.getAmount());
        // A separate copy each call (not aliasing the template stack).
        assertEquals(1, water.toItem(0).getAmount(), "count is floored at 1");
        // The template itself is untouched by either call.
        assertEquals(1, water.toItem(1).getAmount());
    }

    /** The bundled potions.yml as shipped, read raw (no registry resolution). */
    private static YamlConfiguration shippedFile() throws IOException {
        final InputStream in = PotionConfigTest.class.getResourceAsStream("/" + PotionConfig.FILENAME);
        assertNotNull(in, "potions.yml is not on the test classpath");
        return YamlConfiguration.loadConfiguration(in);
    }

    @Test
    void everyBrewsIngredientIsInAConcoctionsTier() throws IOException {
        // TODO.md §87.C6c-2, owner ruling 6. An ingredient no tier lists can never be put in a stand
        // nor brewed at any rank, so its brews are dead config: TALL_GRASS was one (fixed to FERN).
        final YamlConfiguration shipped = shippedFile();
        final YamlConfiguration tiers = shipped.getConfigurationSection("Concoctions");
        assertNotNull(tiers, "potions.yml has no Concoctions section");
        final Set<String> tiered = new HashSet<>();
        for (String tier : tiers.getKeys(false)) {
            tiered.addAll(tiers.getStringList(tier));
        }
        final YamlConfiguration potions = shipped.getConfigurationSection("Potions");
        assertNotNull(potions, "potions.yml has no Potions section");
        final List<String> untiered = new ArrayList<>();
        int transitions = 0;
        for (String potion : potions.getKeys(false)) {
            final YamlConfiguration children = potions.getConfigurationSection(potion + ".Children");
            if (children == null) {
                continue;
            }
            for (String ingredient : children.getKeys(false)) {
                transitions++;
                if (!tiered.contains(ingredient)) {
                    untiered.add(potion + " + " + ingredient);
                }
            }
        }
        // A floor, so a parse that finds no brews cannot pass: the shipped file has 439 (C6c-M7).
        assertEquals(439, transitions, "the shipped brewing tree's transition count");
        assertTrue(untiered.isEmpty(), "brews whose ingredient is in no Concoctions tier: " + untiered);
    }

    @Test
    void fernTurnsSplashAndLingeringAwkwardIntoSaturation() {
        final PlatformItem fern = new PlatformItem(new ItemStack(Items.FERN));
        for (String form : List.of("SPLASH", "LINGERING")) {
            final AlchemyPotion awkward = potionConfig.getPotion(form + "_POTION_OF_AWKWARD");
            assertNotNull(awkward, form + "_POTION_OF_AWKWARD is in the tree");
            final AlchemyPotion child = awkward.getChild(fern);
            assertNotNull(child, "FERN brews a " + form.toLowerCase() + " Awkward potion");
            assertEquals(form + "_POTION_OF_SATURATION", child.getPotionConfigName());
            assertNull(awkward.getChild(new PlatformItem(new ItemStack(Items.TALL_GRASS))),
                    "TALL_GRASS no longer names a brew");
        }
    }

    @Test
    void aFileWrittenBeforeTheFernFixMovesItsTallGrassBrewsToFern(@TempDir Path root) throws IOException {
        // A player who ran the mod before ruling 6 has potions.yml on disk naming TALL_GRASS. The
        // splash brew is the old default; the lingering one the player re-pointed themselves, and
        // that choice must survive the move rather than being reset to the new default.
        final InputStream in = PotionConfigTest.class.getResourceAsStream("/" + PotionConfig.FILENAME);
        assertNotNull(in, "potions.yml is not on the test classpath");
        final String shipped;
        try (InputStream stream = in) {
            shipped = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        final String splash = "FERN: SPLASH_POTION_OF_SATURATION";
        final String lingering = "FERN: LINGERING_POTION_OF_SATURATION";
        assertEquals(1, shipped.split(splash, -1).length - 1, "the shipped splash Saturation brew");
        assertEquals(1, shipped.split(lingering, -1).length - 1, "the shipped lingering Saturation brew");
        final String before = shipped.replace(splash, "TALL_GRASS: SPLASH_POTION_OF_SATURATION")
                .replace(lingering, "TALL_GRASS: LINGERING_POTION_OF_WATER");
        final Path dir = Files.createDirectories(root.resolve("before-the-fix"));
        Files.writeString(dir.resolve(PotionConfig.FILENAME), before, StandardCharsets.UTF_8);

        final PotionConfig migrated = new PotionConfig(dir);
        McMMOMod.setPotionConfig(migrated);

        final PlatformItem fern = new PlatformItem(new ItemStack(Items.FERN));
        assertEquals("SPLASH_POTION_OF_SATURATION",
                migrated.getPotion("SPLASH_POTION_OF_AWKWARD").getChild(fern).getPotionConfigName(),
                "the old default moved to FERN");
        assertEquals("LINGERING_POTION_OF_WATER",
                migrated.getPotion("LINGERING_POTION_OF_AWKWARD").getChild(fern).getPotionConfigName(),
                "the player's own choice moved to FERN, not reset to the new default");
        final String after = Files.readString(dir.resolve(PotionConfig.FILENAME), StandardCharsets.UTF_8);
        assertFalse(after.contains("TALL_GRASS"), "the dead TALL_GRASS keys are gone from the file");
    }

    @Test
    void everyChildABrewNamesIsADefinedPotion() throws IOException {
        // TODO.md §87.C7, owner ruling 8. A child name with no section resolves to nothing, so the
        // brew stays vanilla's and pays no XP: LINGERING_POTION_OF_WIND_CHARGING was one (its section
        // was spelt LINGERING_POTION_WIND_CHARGING).
        final YamlConfiguration potions = shippedFile().getConfigurationSection("Potions");
        assertNotNull(potions, "potions.yml has no Potions section");
        final Set<String> defined = new HashSet<>(potions.getKeys(false));
        final List<String> undefined = new ArrayList<>();
        int transitions = 0;
        for (String potion : potions.getKeys(false)) {
            final YamlConfiguration children = potions.getConfigurationSection(potion + ".Children");
            if (children == null) {
                continue;
            }
            for (String ingredient : children.getKeys(false)) {
                transitions++;
                final String child = children.getString(ingredient);
                if (!defined.contains(child)) {
                    undefined.add(potion + " + " + ingredient + " -> " + child);
                }
            }
        }
        assertEquals(439, transitions, "the shipped brewing tree's transition count");
        assertTrue(undefined.isEmpty(), "brews whose child potion is not defined: " + undefined);
    }

    @Test
    void dragonsBreathTurnsSplashWindChargingIntoLingering() {
        final AlchemyPotion splash = potionConfig.getPotion("SPLASH_POTION_OF_WIND_CHARGING");
        assertNotNull(splash, "SPLASH_POTION_OF_WIND_CHARGING is in the tree");
        final AlchemyPotion child = splash.getChild(new PlatformItem(new ItemStack(Items.DRAGON_BREATH)));
        assertNotNull(child, "DRAGON_BREATH brews a splash Wind Charging potion");
        assertEquals("LINGERING_POTION_OF_WIND_CHARGING", child.getPotionConfigName());
        assertTrue(child.isLingering(), "the child is a lingering potion");
    }

    @Test
    void aFileWrittenBeforeTheWindChargingFixMovesItsSection(@TempDir Path root) throws IOException {
        // A player who ran the mod before ruling 8 has the misspelt section on disk, and may have
        // edited it. The section moves whole: the edit survives, the old key goes.
        final InputStream in = PotionConfigTest.class.getResourceAsStream("/" + PotionConfig.FILENAME);
        assertNotNull(in, "potions.yml is not on the test classpath");
        final String shipped;
        try (InputStream stream = in) {
            shipped = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        final String section = "    LINGERING_POTION_OF_WIND_CHARGING:\n        Name: Lingering Potion of Wind Charging";
        assertEquals(1, shipped.replace("\r\n", "\n").split(section, -1).length - 1,
                "the shipped lingering Wind Charging section");
        final String before = shipped.replace("\r\n", "\n").replace(section,
                "    LINGERING_POTION_WIND_CHARGING:\n        Name: Gusty Brew");
        final Path dir = Files.createDirectories(root.resolve("before-the-fix"));
        Files.writeString(dir.resolve(PotionConfig.FILENAME), before, StandardCharsets.UTF_8);

        final PotionConfig migrated = new PotionConfig(dir);
        McMMOMod.setPotionConfig(migrated);

        final AlchemyPotion child = migrated.getPotion("SPLASH_POTION_OF_WIND_CHARGING")
                .getChild(new PlatformItem(new ItemStack(Items.DRAGON_BREATH)));
        assertNotNull(child, "the migrated file brews lingering Wind Charging");
        assertEquals("LINGERING_POTION_OF_WIND_CHARGING", child.getPotionConfigName());
        final YamlConfiguration after = YamlConfiguration.loadConfiguration(dir.resolve(PotionConfig.FILENAME));
        assertEquals("Gusty Brew", after.getString("Potions.LINGERING_POTION_OF_WIND_CHARGING.Name"),
                "the player's own edit moved with the section");
        assertFalse(after.contains("Potions.LINGERING_POTION_WIND_CHARGING"), "the misspelt key is gone");
    }
}
