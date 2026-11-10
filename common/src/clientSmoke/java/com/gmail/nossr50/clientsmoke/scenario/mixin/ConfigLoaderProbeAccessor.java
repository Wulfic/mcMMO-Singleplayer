package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.config.ConfigLoader;
import com.gmail.nossr50.config.YamlConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A loaded config file's rows (TODO.md §87.C6b). A sweep over a price table needs its keys, the rows priced 0 among
 * them (Chorus_Fruit, Dried_Kelp, Honey_Bottle: the anti-exploit rows), and no getter lists them. Probe jars only.
 */
@Mixin(value = ConfigLoader.class, remap = false)
public interface ConfigLoaderProbeAccessor {

    @Accessor("config")
    YamlConfiguration mcmmoScenario$config();
}
