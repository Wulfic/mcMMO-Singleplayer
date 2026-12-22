package com.gmail.nossr50.forge;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.loader.LoaderServices;
import com.gmail.nossr50.mc.McMMOMod;
// FCAP 26.4 moved its API to api.v6; the register signature is unchanged (javap of FCAP 26.4.4, TODO.md §103).
//? if >=26.4 {
/*import fuzs.forgeconfigapiport.forge.api.v6.NeoForgeConfigRegistry;
*///?} else {
import fuzs.forgeconfigapiport.forge.api.v5.NeoForgeConfigRegistry;
//?}
import java.nio.file.Path;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link LoaderServices} on Forge's FML. */
final class ForgeLoaderServices implements LoaderServices {

    static final ForgeLoaderServices INSTANCE = new ForgeLoaderServices();

    private ForgeLoaderServices() {
    }

    @Override
    public String name() {
        return "Forge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    /**
     * settings.toml (TODO.md 85.R-am): through Forge Config API Port, a required separate install on this loader.
     *
     * <p>🔴 The file is written CORRECT first. Measured 2026-11-02 (M25 C4), FCAP 26.3.1 on Forge 66.1.0, Windows: when
     * Forge opens a missing or incomplete file it corrects it and two writers replace it at once; the atomic rename
     * fails with AccessDeniedException and the server never starts (2 of 2 fresh boots, any file name). A file that is
     * already correct is never re-saved at load, and booted 3 of 3. Drop this once FCAP fixes the race (TODO.md row).
     */
    @Override
    public void registerCommonConfig(ModConfigSpec spec, String fileName) {
        McMMOSettingsSpec.writeCorrected(spec, configDir().resolve(fileName));
        NeoForgeConfigRegistry.INSTANCE.register(McMMOMod.MOD_ID, ModConfig.Type.COMMON, spec, fileName);
    }

    /**
     * Forge leaves the Poison effect vanilla's (Forge 66.1.0's userdev patches touch {@code MobEffect}, never
     * {@code PoisonMobEffect}, measured 2026-11-13): its damage is {@code minecraft:magic}, already a Holy Hound cause.
     */
    @Override
    public boolean isPoisonDamage(DamageSource source) {
        return false;
    }
}
