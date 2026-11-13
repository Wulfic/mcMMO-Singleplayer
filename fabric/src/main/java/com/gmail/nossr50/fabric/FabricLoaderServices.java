package com.gmail.nossr50.fabric;

import com.gmail.nossr50.loader.LoaderServices;
import com.gmail.nossr50.mc.McMMOMod;
import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link LoaderServices} on Fabric Loader. */
final class FabricLoaderServices implements LoaderServices {

    static final FabricLoaderServices INSTANCE = new FabricLoaderServices();

    private FabricLoaderServices() {
    }

    @Override
    public String name() {
        return "Fabric";
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    /** settings.toml (TODO.md 85.R-am): through Forge Config API Port, a required separate install on this loader. */
    @Override
    public void registerCommonConfig(ModConfigSpec spec, String fileName) {
        ConfigRegistry.INSTANCE.register(McMMOMod.MOD_ID, ModConfig.Type.COMMON, spec, fileName);
    }

    /** Fabric and Quilt leave the Poison effect vanilla's: its damage is {@code minecraft:magic}, already a Holy Hound cause. */
    @Override
    public boolean isPoisonDamage(DamageSource source) {
        return false;
    }
}
