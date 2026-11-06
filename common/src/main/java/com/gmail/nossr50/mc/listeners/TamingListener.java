package com.gmail.nossr50.mc.listeners;

import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.platform.MobOrigins;
import com.gmail.nossr50.skills.taming.TamingManager;
import com.gmail.nossr50.util.LogUtils;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

/**
 * The K7 Taming XP hook: awards Taming XP when a player tames an animal (CONVERSION_TODO §B). Replaces
 * the XP slice of legacy {@code EntityListener#onEntityTame}.
 *
 * <p>Vanilla has no Fabric event for taming, so this is driven by two mixins on the tame-by-player
 * entry points — {@code TameableEntity#setTamedBy} (wolves/cats/parrots) and
 * {@code AbstractHorseEntity#bondWithPlayer} (horses/donkeys/mules/llamas/camels). Both funnel into
 * {@link #onEntityTamed(PlayerEntity, Entity)}. The tamed entity's registry path is turned into the
 * config-entity string ({@code minecraft:wolf} → {@code "Wolf"}) that
 * {@code ExperienceConfig.getTamingXP} is keyed on; the MC-free award itself lives on
 * {@link TamingManager#awardTamingXP(String)}.
 *
 * <p>Legacy's egg-mob / spawner-mob exclusion is kept, on the port's spawn-origin marker
 * ({@link MobOrigins}): a creature placed by a spawn egg, {@code /summon} or a dispenser, or made by a
 * spawner, pays nothing when tamed ({@link TamingManager#paysForOrigin}, owner ruling, TODO.md §87.C5a).
 * The rest of that legacy surface (the NPC check, WorldGuard) has no singleplayer analogue. The
 * {@code PLAYER_TAMED_MOB} flag legacy set here is the creature's owner now, which vanilla stores.
 */
public final class TamingListener {

    private TamingListener() {
    }

    /**
     * Award Taming XP to the owner for a freshly tamed animal. Gated to server players with loaded
     * mcMMO data; a no-op otherwise. Called from the tame mixins.
     *
     * @param owner the player who tamed the animal (mixin passes the vanilla {@code PlayerEntity})
     * @param tamed the entity that was tamed
     */
    public static void onEntityTamed(Player owner, Entity tamed) {
        if (!(owner instanceof ServerPlayer serverPlayer)) {
            return; // client-side / null owner — the authoritative award happens on the server.
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(serverPlayer.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (e.g. mid-join).
        }
        final TamingManager taming = mmoPlayer.getTamingManager();
        if (taming == null) {
            return;
        }

        final String entityConfigString = ConfigStringUtils.getConfigEntityTypeString(
                BuiltInRegistries.ENTITY_TYPE.getKey(tamed.getType()).getPath());
        final MobOrigin origin = MobOrigins.of(tamed);
        if (!TamingManager.paysForOrigin(origin)) {
            LogUtils.debug("Refusing Taming XP for " + serverPlayer.getUUID() + ": the tamed "
                    + entityConfigString + " has spawn origin " + origin + ".");
            return;
        }
        taming.awardTamingXP(entityConfigString);
    }
}
