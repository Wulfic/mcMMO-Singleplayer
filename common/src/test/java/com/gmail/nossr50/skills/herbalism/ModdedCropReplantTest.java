package com.gmail.nossr50.skills.herbalism;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.gmail.nossr50.config.compat.TagDefaults;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** TODO.md §88.C C.2 (owner, session 116): Green Thumb replants another mod's crop from its own seed. */
class ModdedCropReplantTest {

    private static TagDefaults defaults(boolean enabled) {
        final TagDefaults.Builder b = new TagDefaults.Builder(enabled, new int[0]);
        b.block("othermod:rice", List.of("minecraft:crops"), "othermod:rice_seeds", 7);
        b.block("othermod:pod", List.of("minecraft:crops"), null, 3);
        return b.build();
    }

    @BeforeEach
    void install() {
        TagDefaults.install(defaults(true));
    }

    @AfterEach
    void reset() {
        TagDefaults.reset();
    }

    @Test
    void aModdedCropReplantsFromItsOwnSeed() {
        assertEquals(Optional.of("othermod:rice_seeds"), HerbalismManager.getGreenThumbReplantMaterial("othermod:rice"));
        assertEquals(Optional.empty(), HerbalismManager.getGreenThumbReplantMaterial("othermod:pod"),
                "a crop with no seed item is never replanted");
        assertEquals(Optional.of("wheat_seeds"), HerbalismManager.getGreenThumbReplantMaterial("minecraft:wheat"),
                "control: vanilla's switch is unchanged");
        TagDefaults.install(defaults(false));
        assertEquals(Optional.empty(), HerbalismManager.getGreenThumbReplantMaterial("othermod:rice"), "defaults off");
    }

    @Test
    void replantAgeIsWheatsRuleHeldBelowTheCropsMax() {
        assertEquals(4, HerbalismManager.moddedCropReplantAge(4, 7));
        assertEquals(0, HerbalismManager.moddedCropReplantAge(0, 7));
        assertEquals(2, HerbalismManager.moddedCropReplantAge(4, 3), "never replanted ripe: max 3 -> at most 2");
        assertEquals(0, HerbalismManager.moddedCropReplantAge(5, 1));
        assertEquals(0, HerbalismManager.moddedCropReplantAge(5, 0), "never negative");
    }

    @Test
    void onlyAModdedCropWithASeedIsReplantable() {
        assertEquals("othermod:rice_seeds", HerbalismManager.moddedReplantableCrop("othermod:rice").seedKey());
        assertNull(HerbalismManager.moddedReplantableCrop("othermod:pod"));
        assertNull(HerbalismManager.moddedReplantableCrop("wheat"), "vanilla is the switch's, never the defaults'");
    }
}
