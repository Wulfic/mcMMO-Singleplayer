package com.gmail.nossr50.mc.listeners;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.mixin.BrewingStandBrewTimeAccessor;
import com.gmail.nossr50.platform.PlatformInventory;
import com.gmail.nossr50.platform.PlatformItem;
import com.gmail.nossr50.skills.alchemy.AlchemyManager;
import com.gmail.nossr50.skills.alchemy.AlchemyPotionBrewer;
import com.gmail.nossr50.skills.alchemy.CatalysisTimer;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.loader.LoaderEvents;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.NonNullList;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The K7 Alchemy XP hook: awards Alchemy XP when a brewing stand the player owns completes an mcMMO
 * brew (CONVERSION_TODO §B). Replaces the XP + brew slice of the legacy Bukkit
 * {@code InventoryListener#onBrew} / {@code AlchemyBrewTask} path.
 *
 * <p>Like the Smelting hook, vanilla exposes no brew-owner concept, so this has two parts:
 * <ul>
 *   <li><b>Owner tracking</b> — {@link UseBlockCallback} records the last player to right-click each
 *       brewing stand (keyed by {@link BlockPos#asLong()}), mirroring the furnace-owner map. Without
 *       an owner a brew still completes (custom potions are not left stuck) but earns no one XP.</li>
 *   <li><b>Brew detection + craft</b> — {@code fabric/mixin/BrewingStandBlockEntityMixin} injects into
 *       the block entity's private {@code canCraft}/{@code craft} statics and calls
 *       {@link #isValidBrewAt} (or {@link #isValidBrewOfTickingStand}) / {@link #onBrewCraft}. The
 *       brew resolution + inventory mutation live in {@link AlchemyPotionBrewer}; this listener
 *       supplies the owner, for the XP award and for the Concoctions tier the brew is judged at.</li>
 *   <li><b>Ingredient placement</b> — vanilla's ingredient slot and the stand's {@code canPlaceItem}
 *       accept only vanilla ingredients, so mcMMO's own (tiers 2 – 8 mostly) could never go in.
 *       {@link #mayPlaceByHand} (the clicking player's tier) and {@link #mayPlaceByHopper} (the stand
 *       owner's tier) widen them (TODO.md §87.C6c).</li>
 *   <li><b>Catalysis brew speed</b> — the same mixin's {@code tick} hook calls
 *       {@link #applyCatalysis}, which shortens the owner's brew by the Catalysis multiplier. This is
 *       what replaces the legacy {@code AlchemyBrewTask}, whose only other job (running the brew
 *       itself) vanilla already does. Fraction carrying lives in the MC-free
 *       {@link CatalysisTimer}.</li>
 * </ul>
 *
 * <p><b>Port caveat</b> (same as {@code SmeltingListener}): owners are keyed by block position only
 * (not dimension). In singleplayer the owner is always the one player, so this is harmless. The map
 * is cleared on server stop via {@link #clearOwners()}.
 */
public final class AlchemyListener {

    /** Brewing-stand {@link BlockPos#asLong()} → owner UUID. See the class doc for the single-key caveat. */
    private static final Map<Long, UUID> BREWING_STAND_OWNERS = new ConcurrentHashMap<>();

    /** Per-stand Catalysis state: the speed captured at brew start, plus its carried fraction. */
    private static final CatalysisTimer CATALYSIS_TIMER = new CatalysisTimer();

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/AlchemyListener");

    /** The lowest Concoctions tier: what a stand with no owner, or a player without Concoctions, gets. */
    static final int MIN_TIER = 1;

    /** Set once the first brew check from outside a stand's tick has been logged. */
    private static final AtomicBoolean WARNED_UNKNOWN_STAND = new AtomicBoolean();

    /**
     * The stand {@code serverTick} is ticking right now (its item list and position key), recorded at
     * the tick's head on the server thread; see {@link #tierForSlots}. Overwritten by the next stand's
     * tick, cleared with the owners.
     */
    private static NonNullList<ItemStack> tickingStandItems;
    private static long tickingStandKey;

    private AlchemyListener() {
    }

    /** Register the owner-tracking interaction hook. Called once at mod load from {@code McMMOMod}. */
    public static void register(LoaderEvents events) {
        events.onUseBlock(AlchemyListener::onUseBlock);
    }

    /** Drop all tracked brewing-stand owners (called on server stop so the next world starts clean). */
    public static void clearOwners() {
        BREWING_STAND_OWNERS.clear();
        CATALYSIS_TIMER.clear();
        tickingStandItems = null;
    }

    /** Right-click a brewing stand → remember this player as its owner for XP-award purposes. */
    static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand,
            BlockHitResult hitResult) {
        if (!(player instanceof ServerPlayer)) {
            return InteractionResult.PASS; // client-side fire — the server copy does the bookkeeping.
        }
        final BlockPos pos = hitResult.getBlockPos();
        if (world.getBlockEntity(pos) instanceof BrewingStandBlockEntity) {
            BREWING_STAND_OWNERS.put(pos.asLong(), player.getUUID());
        }
        return InteractionResult.PASS; // observe only; never cancel opening the brewing stand.
    }

    /**
     * The Concoctions tier a player brews and places at: their Concoctions rank, or tier 1 when
     * there is no player, the player is not loaded, or Concoctions is switched off for them (legacy
     * {@code AlchemyPotionBrewer#getValidIngredients} and {@code AlchemyBrewCheckTask}).
     */
    public static int tierOf(@Nullable McMMOPlayer player) {
        if (player == null
                || !Permissions.isSubSkillEnabled(player.getPlayer(), SubSkillType.ALCHEMY_CONCOCTIONS)) {
            return MIN_TIER;
        }
        final AlchemyManager alchemyManager = player.getAlchemyManager();
        return alchemyManager == null ? MIN_TIER : Math.max(MIN_TIER, alchemyManager.getTier());
    }

    /** The tracked owner of the stand at {@code pos}, or {@code null} (never clicked, or not loaded). */
    private static @Nullable McMMOPlayer ownerAt(long standKey) {
        final UUID ownerId = BREWING_STAND_OWNERS.get(standKey);
        return ownerId == null ? null : UserManager.getPlayer(ownerId);
    }

    /**
     * Whether a player may put {@code stack} in a brewing stand's ingredient slot by hand, beyond what
     * vanilla accepts: an mcMMO ingredient at that player's own tier (owner ruling 4, TODO.md
     * §87.C6c; legacy {@code InventoryListener}). Called from the ingredient slot's {@code mayPlace}.
     * Server only: the client keeps vanilla's prediction and the server's slot sync corrects it,
     * because the client cannot know the tier without reading server state off its own thread.
     */
    public static boolean mayPlaceByHand(@Nullable Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer)) {
            return false;
        }
        final int tier = tierOf(UserManager.getPlayer(player.getUUID()));
        return AlchemyPotionBrewer.isValidIngredient(new PlatformItem(stack), tier);
    }

    /**
     * Whether config.yml shuts {@code slot} of a brewing stand to automation, read live
     * ({@link AlchemyPotionBrewer#hopperRefuses}). Checked before {@link #mayPlaceByHopper}: a shut
     * slot is shut to vanilla's ingredients too. No config loaded yet ⇒ nothing is shut.
     */
    public static boolean hopperRefuses(int slot) {
        final var generalConfig = McMMOMod.getGeneralConfig();
        if (generalConfig == null) {
            return false;
        }
        return AlchemyPotionBrewer.hopperRefuses(slot,
                generalConfig.getPreventHopperTransferIngredients(),
                generalConfig.getPreventHopperTransferBottles());
    }

    /**
     * Whether a hopper (or anything else that asks the stand's {@code canPlaceItem}) may put
     * {@code stack} in the ingredient slot of the stand at {@code pos}, beyond what vanilla accepts:
     * an mcMMO ingredient at the stand owner's tier, tier 1 for a stand nobody clicked (owner ruling
     * 4). {@code Skills.Alchemy.Enabled_for_Hoppers: false} leaves hoppers vanilla-only.
     */
    public static boolean mayPlaceByHopper(BlockPos pos, ItemStack stack) {
        final var generalConfig = McMMOMod.getGeneralConfig();
        if (generalConfig == null || !generalConfig.getEnabledForHoppers()) {
            return false;
        }
        final int tier = tierOf(ownerAt(pos.asLong()));
        return AlchemyPotionBrewer.isValidIngredient(new PlatformItem(stack), tier);
    }

    /**
     * Remember which stand is ticking, so {@link #isValidBrewOfTickingStand} can find its owner.
     * Called at the head of {@code BrewingStandBlockEntity#serverTick}, on the server thread.
     */
    public static void recordTickingStand(BlockPos pos, NonNullList<ItemStack> items) {
        tickingStandItems = items;
        tickingStandKey = pos.asLong();
    }

    /**
     * The tier for a brew check that was handed only the slots (Minecraft before 26.3 passes
     * {@code isBrewable} no position). The stand {@code serverTick} just recorded is used only when
     * its item list IS the list passed; anything else gets tier 1 and one warning. Tier 1 is the
     * strictest answer, so this can never start a brew that {@link #onBrewCraft} (which has the
     * position) would refuse: the craft runs only after this said yes, and a recipe mcMMO refuses
     * falls through to vanilla's own craft.
     */
    static int tierForSlots(NonNullList<ItemStack> slots) {
        if (slots == tickingStandItems) {
            return tierOf(ownerAt(tickingStandKey));
        }
        if (WARNED_UNKNOWN_STAND.compareAndSet(false, true)) {
            LOGGER.warn("A brew check came from outside a brewing stand's tick (an unknown caller of "
                    + "isBrewable); judging it at Concoctions tier 1. Further cases are not logged.");
        }
        return MIN_TIER;
    }

    /**
     * Whether the stand's contents form a valid mcMMO brew at the tier of the stand being ticked.
     * Called from the {@code isBrewable} mixin before 26.3, where only the slots are passed.
     */
    public static boolean isValidBrewOfTickingStand(NonNullList<ItemStack> slots) {
        return AlchemyPotionBrewer.isValidBrew(new PlatformInventory(slots), tierForSlots(slots));
    }

    /**
     * Whether the contents of the stand at {@code pos} form a valid mcMMO brew at its owner's tier
     * (tier 1 with no owner). Called from the {@code isBrewable} mixin on 26.3 (which passes the
     * stand) and from the {@code craft} mixin on every version, so both ask the same question.
     */
    public static boolean isValidBrewAt(BlockPos pos, NonNullList<ItemStack> slots) {
        return AlchemyPotionBrewer.isValidBrew(new PlatformInventory(slots),
                tierOf(ownerAt(pos.asLong())));
    }

    /**
     * Complete an mcMMO brew and award XP to the stand's owner, judged at the owner's tier. Called
     * from the {@code craft} mixin (which then cancels vanilla's craft). The brew still finishes at
     * tier 1 when the stand has no tracked owner or the owner is not loaded — it just earns no XP.
     *
     * @param world the brewing stand's world
     * @param pos   the brewing stand position
     * @param slots the brewing-stand inventory to transform in place
     */
    public static void onBrewCraft(Level world, BlockPos pos, NonNullList<ItemStack> slots) {
        final McMMOPlayer owner = ownerAt(pos.asLong());
        AlchemyPotionBrewer.finishBrewing(new PlatformInventory(slots), owner, tierOf(owner));
    }

    /**
     * Shorten a running brew by the stand owner's Catalysis brew speed. Called at the head of every
     * {@code BrewingStandBlockEntity#tick}, i.e. before vanilla's own one-tick decrement, so the two
     * together burn {@code brewSpeed} timer ticks per game tick — the rate the legacy
     * {@code AlchemyBrewTask} drove its own timer at.
     *
     * <p>No validity re-check is needed here: vanilla zeroes {@code brewTime} itself the moment the
     * recipe stops being craftable, so a non-zero timer already means a brew is genuinely in progress
     * — one this mod either recognises itself or let vanilla keep (both were sped up by legacy too,
     * since its potion tree subsumes the vanilla recipes).
     *
     * <p>This runs every tick for every brewing stand in a loaded chunk, so the owner lookup and the
     * speed calculation sit behind {@link CatalysisTimer}'s supplier and happen once per brew rather
     * than once per tick — which is also exactly when legacy resolved them.
     *
     * @param pos   the brewing stand position (the key the owner map is built on)
     * @param stand the ticking brewing stand
     */
    public static void applyCatalysis(BlockPos pos, BrewingStandBlockEntity stand) {
        final long standKey = pos.asLong();
        final BrewingStandBrewTimeAccessor timer = (BrewingStandBrewTimeAccessor) stand;
        final int brewTime = timer.getBrewTime();

        if (brewTime <= 0) {
            // Idle stand (or a brew that just completed) — forget it, so the next brew re-resolves
            // the owner's speed instead of inheriting this one's.
            CATALYSIS_TIMER.reset(standKey);
            return;
        }

        final int extraTicks = CATALYSIS_TIMER.extraTicks(standKey,
                () -> resolveBrewSpeed(standKey));
        if (extraTicks > 0) {
            timer.setBrewTime(CatalysisTimer.reducedBrewTime(brewTime, extraTicks));
        }
    }

    /**
     * The Catalysis brew speed for whoever owns this stand, or {@link CatalysisTimer#VANILLA_BREW_SPEED}
     * when there is no owner to credit. Legacy fell back to the same 1.0 whenever it could not resolve
     * the container's owner.
     */
    private static double resolveBrewSpeed(long standKey) {
        final UUID ownerId = BREWING_STAND_OWNERS.get(standKey);
        if (ownerId == null) {
            return CatalysisTimer.VANILLA_BREW_SPEED;
        }
        final McMMOPlayer owner = UserManager.getPlayer(ownerId);
        if (owner == null) {
            return CatalysisTimer.VANILLA_BREW_SPEED;
        }
        if (!Permissions.isSubSkillEnabled(owner.getPlayer(), SubSkillType.ALCHEMY_CATALYSIS)) {
            return CatalysisTimer.VANILLA_BREW_SPEED;
        }
        return owner.getAlchemyManager().calculateBrewSpeed(
                Permissions.lucky(owner.getPlayer(), PrimarySkillType.ALCHEMY));
    }
}
