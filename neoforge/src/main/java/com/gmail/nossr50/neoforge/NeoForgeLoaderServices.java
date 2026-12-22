package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.LoaderServices;
import java.nio.file.Path;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link LoaderServices} on NeoForge's FML. */
final class NeoForgeLoaderServices implements LoaderServices {

    /** mcMMO's own container: NeoForge registers a config against the mod that owns it. */
    private final ModContainer container;

    NeoForgeLoaderServices(ModContainer container) {
        this.container = container;
    }

    @Override
    public String name() {
        return "NeoForge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    /**
     * settings.toml (TODO.md 85.R-am): NeoForge's own config system, the API common compiles against.
     *
     * <p>FML 12 renamed the config types (measured from each pin's FML, M25 C4): FML 11 (NeoForge 26.1.x, 26.2) calls
     * a both-sides, unsynced, global-directory config {@code COMMON}; FML 12 (NeoForge 26.3) calls the same thing
     * {@code LOCAL}, and its javadoc defines it so. Forge's port keeps {@code COMMON}; FCAP's Fabric port uses
     * {@code LOCAL} from its 26.4 line (TODO.md §103).
     */
    @Override
    public void registerCommonConfig(ModConfigSpec spec, String fileName) {
        //? if >=26.3 {
        container.registerConfig(ModConfig.Type.LOCAL, spec, fileName);
        //?} else {
        /*container.registerConfig(ModConfig.Type.COMMON, spec, fileName);
        *///?}
    }

    /**
     * NeoForge patches {@code PoisonMobEffect} to deal {@link NeoForgeMod#POISON_DAMAGE} ({@code neoforge:poison})
     * rather than vanilla's {@code minecraft:magic}, so Holy Hound has to be told (gate 15, TODO.md §87.E6a). Present in
     * every NeoForge build this band declares, betas included (measured 2026-11-13 from each universal jar).
     */
    @Override
    public boolean isPoisonDamage(DamageSource source) {
        return source.is(NeoForgeMod.POISON_DAMAGE);
    }
}
