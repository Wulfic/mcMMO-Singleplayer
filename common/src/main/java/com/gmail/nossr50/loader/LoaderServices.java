package com.gmail.nossr50.loader;

import java.nio.file.Path;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.ModConfigSpec;

/** What mcMMO asks of the mod loader it runs on, other than events and entity data. */
public interface LoaderServices {

    /** The loader's name as the boot line prints it: Fabric, Quilt, NeoForge or Forge. */
    String name();

    /**
     * The game's shared config directory. mcMMO's own files live in its {@code mcmmo} subdirectory,
     * beside every other mod's config and outside any world save.
     */
    Path configDir();

    /**
     * Register {@code spec} as mcMMO's COMMON config, {@code fileName} relative to {@link #configDir()} (TODO.md
     * 85.R-am). The loader then owns the file: it creates it with the spec's defaults, loads it, and saves it. NeoForge
     * does this natively; Fabric, Quilt and Forge through Forge Config API Port, which mcMMO declares as required.
     */
    void registerCommonConfig(ModConfigSpec spec, String fileName);

    /**
     * Whether {@code source} is this loader's own poison damage. Vanilla deals the Poison effect's damage as
     * {@code minecraft:magic}, which Holy Hound already matches; NeoForge patches {@code PoisonMobEffect} to deal
     * {@code neoforge:poison} instead ("to allow differentiating poison damage"), a type that is none of vanilla's, so
     * Holy Hound never healed poison there until it asked this (gate 15 on NeoForge 26.3, TODO.md §87.E6a). Abstract
     * on purpose: every loader states its answer, and a loader added later cannot inherit a silent "no".
     *
     * @param source the damage a tamed wolf is taking
     * @return whether it is the loader's poison damage type
     */
    boolean isPoisonDamage(DamageSource source);
}
