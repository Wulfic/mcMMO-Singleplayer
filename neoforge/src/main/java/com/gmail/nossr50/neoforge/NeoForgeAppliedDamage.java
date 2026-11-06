package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.mc.listeners.EntityDamageListener;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Applies mcMMO's damage changes on NeoForge (TODO.md §87.C3). NeoForge's patched {@code actuallyHurt} (both
 * {@code LivingEntity}'s and {@code Player}'s) calls {@code getDamageAfterMagicAbsorb}, where common's damage mixin runs
 * mcMMO, then DISCARDS the return value and applies its {@code DamageContainer}'s figure instead. So on NeoForge every
 * bonus and reduction mcMMO made there (weapon bonuses, Dodge, Roll, Taming's) was lost, while its XP was paid on the
 * changed figure: gate 15 measured a wolf losing 8 to a sword that paid Swords for 10.5.
 *
 * <p>{@code LivingDamageEvent.Pre} fires from {@code CommonHooks.onLivingDamagePre}, the next call in both methods,
 * with the container. At HIGHEST priority this adds mcMMO's recorded change to it, so the creature takes what it takes
 * on Fabric and Forge, other mods' reductions in the container are kept, and every other Pre listener sees mcMMO's
 * figure, as everything after the seam does in vanilla.
 */
public final class NeoForgeAppliedDamage {

    private NeoForgeAppliedDamage() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LivingDamageEvent.Pre.class, NeoForgeAppliedDamage::apply);
    }

    static void apply(LivingDamageEvent.Pre event) {
        final float change = EntityDamageListener.takeAppliedDamageChange(event.getEntity());
        if (change != 0.0F) {
            event.setNewDamage(Math.max(0.0F, event.getNewDamage() + change));
        }
    }
}
