package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.datatypes.player.PlayerProfile;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The player's Hunter kill counters, writable (TODO.md §87.E8). Mob Mastery needs 500 / 2,500 / 10,000 kills of one
 * creature, and the profile offers only "one more"; the scenario sets the count, and puts it back after, because the
 * profile outlives the scenario and a husk counter left at 10,000 would add +3 to every later husk hit. Probe jars
 * only.
 */
@Mixin(value = PlayerProfile.class, remap = false)
public interface PlayerProfileProbeAccessor {

    @Accessor("mobKills")
    Map<String, Integer> mcmmoScenario$mobKills();
}
