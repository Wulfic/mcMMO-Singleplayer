package com.gmail.nossr50.mc.listeners;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.interactions.NotificationType;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
//? if <26.3 {
/*import com.gmail.nossr50.mc.mixin.HoeTillingActionsAccessor;
*///?}
import com.gmail.nossr50.platform.Materials;
import com.gmail.nossr50.skills.herbalism.Herbalism;
import com.gmail.nossr50.skills.herbalism.HerbalismManager;
import com.gmail.nossr50.skills.unarmed.Unarmed;
import com.gmail.nossr50.platform.BlockUtils;
import com.gmail.nossr50.platform.ItemUtils;
import com.gmail.nossr50.util.LogUtils;
import com.gmail.nossr50.util.player.NotificationManager;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.sounds.SoundManager;
import com.gmail.nossr50.util.sounds.SoundType;
import com.gmail.nossr50.loader.LoaderEvents;
//? if <26.3 {
/*import com.mojang.datafixers.util.Pair;
*///?}
import java.util.Optional;
//? if <26.3 {
/*import java.util.function.Consumer;
import java.util.function.Predicate;
*///?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Inventory;
//? if <26.3 {
/*import net.minecraft.world.item.HoeItem;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if <26.3 {
/*import net.minecraft.world.item.context.UseOnContext;
*///?}
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
//? if >=26.3 {
import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
//?}
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The K6 super-ability activation trigger: the interaction listener that readies a super-ability tool
 * and then fires the ability. Ports the activation slice of legacy {@code PlayerListener} (right-click
 * → {@code processAbilityActivation}) and {@code BlockListener#onBlockDamage} (left-click → {@code
 * checkAbilityActivation}); the pure decision bodies live MC-free on
 * {@link McMMOPlayer#processAbilityActivation}/{@link McMMOPlayer#checkAbilityActivation}, so this
 * listener only owns the MC-typed gating (block classification, held-item type, the off-hand rule).
 *
 * <p>Two-step flow, exactly as upstream:
 * <ol>
 *   <li><b>Ready</b> — a right-click (on a tool-activatable block, or in the air) flips the matching
 *       {@link ToolType} into preparation mode and schedules the {@code ToolLowerTask} window.</li>
 *   <li><b>Activate</b> — a left-click (block damage) with the prepared tool on a block the ability
 *       affects flips the super-ability mode on and schedules the {@code AbilityDisableTask}.</li>
 * </ol>
 *
 * <p>Callbacks return {@link ActionResult#PASS} — mcMMO observes the interaction rather than
 * replacing it — with one exception: Berserk's insta-break has already destroyed the block, so that
 * strike returns {@link ActionResult#SUCCESS} to stop vanilla starting a mining cycle on it.
 * Handlers run only for a {@link ServerPlayerEntity} (client-side callback fires resolve to
 * {@code null} → pass), and only for {@link Hand#MAIN_HAND} so the dual main/off-hand dispatch can't
 * ready or fire an ability twice.
 *
 * <p>Blast Mining hangs off the same two right-click paths (its detonation glue lives in
 * {@link BlastMiningListener}): right-clicking thin air detonates the TNT you're aiming at, and
 * right-clicking a TNT block with the detonator in hand is refused so you can't light one at your
 * feet. ⚠️ Legacy's right-click-block arm was <b>unreachable</b> — its {@code else if} hangs off
 * {@code if (!onlyActivateWhenSneaking || isSneaking())}, so it needs the player to <i>not</i> be
 * sneaking while {@code canDetonate()} requires that they are (and with the default config the
 * {@code if} is simply always true). Ported to the reachable form upstream clearly intended; the
 * "else → remoteDetonation" half of that arm is intentionally dropped, as a ray-cast from a
 * right-click-<i>block</i> can only ever re-find the block just clicked, which the TNT arm has
 * already excluded — it could never detonate anything.
 *
 * <p>Taming's <b>Call of the Wild</b> also rides the left-click (attack-block) path: a sneaking strike
 * with a summoning item spawns a pet (see {@code onAttackBlock}). Only the left-click-<i>block</i> form
 * is wired; Fabric has no left-click-<i>air</i> callback, so summoning while looking at open sky is the
 * one deferred gesture (a mixin on the swing/action packet would be needed for it).
 *
 * <p>The Herbalism right-click-block interactions ride {@code onUseBlock} too, porting the trailing
 * arm of legacy {@code PlayerListener}'s {@code RIGHT_CLICK_BLOCK} case (see
 * {@link #processHerbalismInteraction}): <b>Green Thumb</b> (wheat seeds mossify a block), <b>Shroom
 * Thumb</b> (a mushroom turns dirt/grass to mycelium), and <b>berry-bush harvest</b> (a delayed XP
 * award). Unlike the tool-skill activation above, these are <i>not</i> gated on
 * {@code getAbilitiesEnabled()} — legacy runs them in a separate block — but they do sit behind the
 * shared off-hand rule (legacy's {@code break} at the top of the case skips the whole arm).
 * ⚠️ In-game verification pending (they can't be exercised headless — the standing §G debt).
 */
public final class SuperAbilityListener {

    //? if >=26.3 {
    /**
     * Random source for the read-only {@code isTillAction} query, deliberately NOT the level's.
     *
     * <p>{@code BlockStateProvider#getOptionalState} takes a {@link RandomSource} because a
     * weighted provider picks among states with it. We only read whether the result is
     * {@code null}, so drawing from {@code level.getRandom()} would perturb world RNG to answer a
     * question whose answer does not depend on the draw.
     */
    private static final RandomSource TILL_QUERY_RANDOM = RandomSource.create();

    //?}
    private SuperAbilityListener() {
    }

    /** Register the interaction hooks. Called once at mod load from {@code McMMOMod#init}. */
    public static void register(LoaderEvents events) {
        events.onUseBlock(SuperAbilityListener::onUseBlock);
        events.onUseItem(SuperAbilityListener::onUseItem);
        events.onAttackBlock(SuperAbilityListener::onAttackBlock);
    }

    /** Right-click a block → ready the tool for whichever skill the block can activate. */
    private static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand,
            BlockHitResult hitResult) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        final McMMOPlayer mmoPlayer = resolve(player);
        if (mmoPlayer == null) {
            return InteractionResult.PASS;
        }

        final BlockPos pos = hitResult.getBlockPos();
        final BlockState state = world.getBlockState(pos);
        final ServerPlayer serverPlayer = (ServerPlayer) player;

        // Blast Mining's "don't blow yourself up" guard: with the detonator (flint & steel, by
        // default) in hand, right-clicking a TNT block you're standing next to would light it the
        // vanilla way. Refusing the interaction is legacy's event.setCancelled(true). This runs
        // before the activation chain because legacy checks it in an earlier (LOWEST-priority)
        // handler whose cancel suppresses the activation handler entirely.
        if (state.is(Blocks.TNT) && mmoPlayer.getMiningManager().canDetonate()) {
            return InteractionResult.FAIL;
        }

        // The off-hand rule gates the whole RIGHT_CLICK_BLOCK arm — both the tool-skill activation
        // below and the Herbalism interactions after it (legacy's break at the top of the case).
        if (offhandBlocksActivation(serverPlayer)) {
            hintOffhandBlockedTheReady(mmoPlayer, serverPlayer);
            return InteractionResult.PASS;
        }

        // Tool-skill activation: legacy nests this inside the abilities-enabled gate, so — unlike the
        // Herbalism interactions below — it doesn't run when abilities are disabled.
        //
        // GitHub #1: ...but not when this click is a TILL. Tilling is a right-click with a hoe and so
        // is readying the hoe, and legacy could not tell them apart, so farming a row re-readied the
        // tool on every till — a message and a sound every few seconds, and a permanently armed hoe
        // whose next left-click on a crop spent Green Terra's 240-second cooldown by accident.
        if (McMMOMod.getGeneralConfig().getAbilitiesEnabled() && BlockUtils.canActivateTools(state)
                //? if >=26.3 {
                && !isTillAction(player, hand, hitResult)) {
                //?} else {
                /*&& !isTillAction(player, hand, hitResult, state)) {
                *///?}
            if (BlockUtils.canActivateHerbalism(state)) {
                mmoPlayer.processAbilityActivation(PrimarySkillType.HERBALISM);
            }
            readyToolSkills(mmoPlayer);
        }

        // Herbalism right-click interactions (Green Thumb / Shroom Thumb / berry bush) — legacy runs
        // these in a separate block, outside the abilities-enabled gate.
        return processHerbalismInteraction(mmoPlayer, serverPlayer, world, pos, state);
    }

    /**
     * The trailing Herbalism arm of legacy {@code PlayerListener}'s {@code RIGHT_CLICK_BLOCK} case —
     * a single if / else-if / else selecting at most one of Green Thumb, Shroom Thumb, or a berry-bush
     * harvest for this right-click, in legacy's order.
     *
     * <p>PORT: legacy's leading {@code BONE_MEAL} branch (which reset the {@code UserBlockTracker}
     * "eligible" flag on a bone-mealed crop) is dropped — the K9 {@code PlacedBlockTracker} only ever
     * marks a block placed through {@code BlockItem#place}, never through bone meal, so there is no
     * over-marking to walk back (the conservative-tracking collapse). A player-planted crop is instead
     * maturity-gated on harvest, not placed-flag-gated (see {@code BlockBreakListener}).
     *
     * @return {@link ActionResult#FAIL} for a Shroom Thumb conversion (legacy's
     *     {@code event.setCancelled(true)}, so the held mushroom isn't also placed); otherwise
     *     {@link ActionResult#PASS} — Green Thumb consumes a seed but doesn't cancel the click (wheat
     *     seeds don't place on a mossify-able block anyway) and a berry-bush click must reach vanilla
     *     to actually reap the bush.
     */
    private static InteractionResult processHerbalismInteraction(McMMOPlayer mmoPlayer,
            ServerPlayer serverPlayer, Level world, BlockPos pos, BlockState state) {
        final HerbalismManager herbalism = mmoPlayer.getHerbalismManager();
        final ItemStack mainHand = serverPlayer.getMainHandItem();

        if (canGreenThumbBlock(herbalism, mainHand, state)) {
            processGreenThumbBlock(mmoPlayer, serverPlayer, world, pos, state);
            return InteractionResult.PASS;
        }
        if (canUseShroomThumb(herbalism, serverPlayer, mainHand, state)) {
            processShroomThumb(mmoPlayer, serverPlayer, world, pos, state);
            return InteractionResult.FAIL;
        }
        maybeHarvestBerryBush(mmoPlayer, world, pos, state);
        return InteractionResult.PASS;
    }

    /**
     * Green Thumb block-conversion gate: the rank/enable half on the manager
     * ({@link HerbalismManager#canGreenThumbBlock()}) plus the MC-typed half here — a non-empty
     * {@code wheat_seeds} main hand on a mossify-able block (legacy {@code canGreenThumbBlock}).
     */
    private static boolean canGreenThumbBlock(HerbalismManager herbalism, ItemStack mainHand,
            BlockState state) {
        return herbalism.canGreenThumbBlock()
                && !mainHand.isEmpty()
                && mainHand.is(Items.WHEAT_SEEDS)
                && BlockUtils.canMakeMossy(state);
    }

    /**
     * Shroom Thumb gate: the rank/enable half on the manager
     * ({@link HerbalismManager#canUseShroomThumb()}) plus the MC-typed half here — a mushroom in the
     * main hand, a shroomy-able block, and one brown + one red mushroom somewhere in the pack (legacy
     * {@code canUseShroomThumb}, whose {@code inventory.contains(..)} checks the whole inventory).
     */
    private static boolean canUseShroomThumb(HerbalismManager herbalism, ServerPlayer player,
            ItemStack mainHand, BlockState state) {
        if (!BlockUtils.canMakeShroomy(state) || !herbalism.canUseShroomThumb()) {
            return false;
        }
        if (!mainHand.is(Items.BROWN_MUSHROOM) && !mainHand.is(Items.RED_MUSHROOM)) {
            return false;
        }
        final Inventory inventory = player.getInventory();
        return findItemSlot(inventory, Items.BROWN_MUSHROOM) >= 0
                && findItemSlot(inventory, Items.RED_MUSHROOM) >= 0;
    }

    /**
     * Green Thumb: spend one wheat seed and, on a successful roll, mossify the block. Legacy consumes
     * the seed <i>before</i> the roll ({@code setAmount(amount - 1)} then {@code processGreenThumbBlocks}),
     * so a failed Green Thumb still costs the seed. The conversion target reuses the shared Green
     * Terra / Green Thumb table ({@link Herbalism#greenTerraConversionTarget}).
     */
    private static void processGreenThumbBlock(McMMOPlayer mmoPlayer, ServerPlayer serverPlayer,
            Level world, BlockPos pos, BlockState state) {
        serverPlayer.getMainHandItem().shrink(1);
        if (!mmoPlayer.getHerbalismManager().rollGreenThumbBlockSuccess()) {
            NotificationManager.sendPlayerInformation(mmoPlayer,
                    NotificationType.SUBSKILL_MESSAGE_FAILED, "Herbalism.Ability.GTh.Fail");
            return;
        }
        convertBlock(mmoPlayer, world, pos, state,
                Herbalism.greenTerraConversionTarget(blockPath(state)));
    }

    /**
     * Shroom Thumb: spend one brown + one red mushroom and, on a successful roll, turn the block to
     * mycelium. {@link #canUseShroomThumb} has already proven both mushrooms are present; legacy removes
     * them <i>before</i> the roll, so a failed Shroom Thumb still costs the pair.
     */
    private static void processShroomThumb(McMMOPlayer mmoPlayer, ServerPlayer serverPlayer,
            Level world, BlockPos pos, BlockState state) {
        final Inventory inventory = serverPlayer.getInventory();
        final int brownSlot = findItemSlot(inventory, Items.BROWN_MUSHROOM);
        final int redSlot = findItemSlot(inventory, Items.RED_MUSHROOM);
        if (brownSlot < 0 || redSlot < 0) {
            return; // defensive: the gate already proved both present (brown/red are distinct slots).
        }
        inventory.removeItem(brownSlot, 1);
        inventory.removeItem(redSlot, 1);
        if (!mmoPlayer.getHerbalismManager().rollShroomThumbSuccess()) {
            NotificationManager.sendPlayerInformation(mmoPlayer,
                    NotificationType.SUBSKILL_MESSAGE_FAILED, "Herbalism.Ability.ShroomThumb.Fail");
            return;
        }
        convertBlock(mmoPlayer, world, pos, state,
                Herbalism.shroomThumbConversionTarget(blockPath(state)));
    }

    /**
     * The shared Green Thumb / Shroom Thumb block swap: resolve the conversion-target path to a live
     * block and set it. Mirrors {@link #processGreenTerraConversion}'s resolve-then-set shape, so a
     * block that is whitelisted but has no specific target (or a target absent from this registry) is
     * a safe no-op.
     */
    private static void convertBlock(McMMOPlayer mmoPlayer, Level world, BlockPos pos,
            BlockState state, Optional<String> targetPath) {
        if (targetPath.isEmpty()) {
            return; // whitelisted but with no conversion target for this specific block.
        }
        final Optional<Block> targetBlock = Materials.block(targetPath.get());
        if (targetBlock.isEmpty()) {
            LogUtils.debug(McMMOMod.LOGGER, "Herbalism conversion target '" + targetPath.get()
                    + "' is not a block in this registry; skipping conversion of " + blockPath(state));
            return;
        }
        world.setBlockAndUpdate(pos, targetBlock.get().defaultBlockState());
    }

    /**
     * Berry-bush harvest XP, porting legacy {@code processBerryBushHarvesting} + its {@code CheckBushAge}
     * runnable. A ripe sweet berry bush (age 2 or 3) is worth XP, but only if the right-click actually
     * reaps it — a successful harvest resets the bush to age 1, so the reward is scheduled a tick later
     * and paid only when the bush has dropped to age &le; 1. This runs on the {@code UseBlockCallback}
     * (before vanilla reaps the bush), which is why the re-read a tick later sees the reset age.
     */
    private static void maybeHarvestBerryBush(McMMOPlayer mmoPlayer, Level world, BlockPos pos,
            BlockState state) {
        if (!state.is(Blocks.SWEET_BERRY_BUSH)) {
            return;
        }
        final BlockUtils.AgeableState age = BlockUtils.getAgeableState(state);
        if (age == null) {
            return; // no age property (unreachable for a sweet berry bush, but stay defensive).
        }
        final int reward = mmoPlayer.getHerbalismManager()
                .getBerryBushXpReward(blockPath(state), age.age());
        if (reward <= 0) {
            return; // not ripe enough to pay (age < 2).
        }
        McMMOMod.getScheduler().runLater(() -> {
            final BlockState now = world.getBlockState(pos);
            if (!now.is(Blocks.SWEET_BERRY_BUSH)) {
                return;
            }
            final BlockUtils.AgeableState nowAge = BlockUtils.getAgeableState(now);
            if (nowAge != null && nowAge.age() <= 1) {
                mmoPlayer.beginXpGain(PrimarySkillType.HERBALISM, reward, XPGainReason.PVE,
                        XPGainSource.SELF);
            }
        }, 1);
    }

    /** Right-click the air → ready every tool skill, and fire Blast Mining's remote detonation. */
    private static InteractionResult onUseItem(Player player, Level world, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        final McMMOPlayer mmoPlayer = resolve(player);
        if (mmoPlayer == null) {
            return InteractionResult.PASS;
        }
        if (offhandBlocksActivation((ServerPlayer) player)) {
            hintOffhandBlockedTheReady(mmoPlayer, (ServerPlayer) player);
            return InteractionResult.PASS;
        }

        if (McMMOMod.getGeneralConfig().getAbilitiesEnabled()) {
            mmoPlayer.processAbilityActivation(PrimarySkillType.HERBALISM);
            readyToolSkills(mmoPlayer);
            readyRangedWhenSneaking(mmoPlayer, player);
        }

        // Blast Mining: aiming at distant TNT and right-clicking thin air detonates it. Legacy runs
        // this after the activation chain and outside the abilities-enabled gate, as here.
        if (mmoPlayer.getMiningManager().canDetonate()) {
            BlastMiningListener.remoteDetonation(mmoPlayer, (ServerPlayer) player);
        }
        return InteractionResult.PASS;
    }

    /** Left-click (break) a block with a prepared tool on an eligible block → fire the super ability. */
    private static InteractionResult onAttackBlock(Player player, Level world, InteractionHand hand,
            BlockPos pos, Direction direction) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        final McMMOPlayer mmoPlayer = resolve(player);
        if (mmoPlayer == null) {
            return InteractionResult.PASS;
        }

        final BlockState state = world.getBlockState(pos);
        final ServerPlayer serverPlayer = (ServerPlayer) player;
        final ItemStack held = serverPlayer.getMainHandItem();

        // Taming Call of the Wild: a sneaking left-click while holding a summoning item (bones for a
        // wolf, cod for a cat, an apple for a horse) summons the pet. Legacy fired this from the
        // LEFT_CLICK arm of PlayerInteractEvent gated on isSneaking(). Only the left-click-BLOCK form is
        // wired — Fabric exposes no left-click-air callback — which still covers summoning while looking
        // at the ground or a wall (the common case; left-click-air is deferred, see the class note).
        // Returning FAIL consumes the click so it doesn't also begin breaking the block.
        if (serverPlayer.isShiftKeyDown()
                && McMMOMod.getCallOfTheWild().isCOTWItem(itemPath(held))) {
            CallOfTheWildHandler.processCallOfTheWild(mmoPlayer, serverPlayer);
            return InteractionResult.FAIL;
        }

        boolean instaBroke = false;

        // Legacy splits this strike across two BlockDamageEvent handlers: activation at NORMAL
        // priority (onBlockDamage), then the ability *effects* at HIGHEST (onBlockDamageHigher).
        // That order is load-bearing — the strike that activates Green Terra also converts the block
        // it was activated on — so activation must stay ahead of the effects below.
        if (BlockUtils.canActivateAbilities(state)) {
            // Order matters: the prepared tool + matching item + block-affects-ability triple selects
            // one super ability. Singleplayer drops the legacy Permissions.* gates (Phase 6).
            if (mmoPlayer.getToolPreparationMode(ToolType.HOE) && ItemUtils.isHoe(held)
                    && (BlockUtils.affectedByGreenTerra(state) || BlockUtils.canMakeMossy(state))) {
                mmoPlayer.checkAbilityActivation(PrimarySkillType.HERBALISM);
            } else if (mmoPlayer.getToolPreparationMode(ToolType.AXE) && ItemUtils.isAxe(held)
                    && BlockUtils.hasWoodcuttingXP(state)) {
                mmoPlayer.checkAbilityActivation(PrimarySkillType.WOODCUTTING);
            } else if (mmoPlayer.getToolPreparationMode(ToolType.PICKAXE) && ItemUtils.isPickaxe(held)
                    && BlockUtils.affectedBySuperBreaker(state)) {
                mmoPlayer.checkAbilityActivation(PrimarySkillType.MINING);
            } else if (mmoPlayer.getToolPreparationMode(ToolType.SHOVEL) && ItemUtils.isShovel(held)
                    && BlockUtils.affectedByGigaDrillBreaker(state)) {
                mmoPlayer.checkAbilityActivation(PrimarySkillType.EXCAVATION);
            } else if (mmoPlayer.getToolPreparationMode(ToolType.FISTS) && held.isEmpty()
                    && (BlockUtils.affectedByGigaDrillBreaker(state)
                            || McMMOMod.getMaterialMapStore().isGlass(blockPath(state))
                            || state.is(Blocks.SNOW)
                            || BlockUtils.affectedByBlockCracker(state))) {
                mmoPlayer.checkAbilityActivation(PrimarySkillType.UNARMED);

                // The strike that activates Berserk also insta-breaks, exactly as legacy.
                if (mmoPlayer.getAbilityMode(SuperAbilityType.BERSERK)
                        && BlockUtils.affectedByBerserk(state)) {
                    instaBroke = berserkInstaBreak(mmoPlayer, serverPlayer, pos, state);
                }
            }
        }

        // Super-ability effects (legacy onBlockDamageHigher). That handler has no
        // canActivateAbilities gate and doesn't else-if against the activation branches above, so
        // these run on every strike an already-active ability makes on an eligible block.
        instaBroke = processAbilityEffects(mmoPlayer, serverPlayer, world, pos, state, held,
                instaBroke);

        // Cancelling the attack is how the port spells legacy's event.setInstaBreak(true): the block
        // is already gone, so vanilla must not also start a mining-progress cycle on it.
        return instaBroke ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /**
     * The already-active super-ability effects, porting legacy {@code BlockListener#onBlockDamageHigher}
     * — including its if/else-if shape, so at most one ability effect fires per strike.
     *
     * @param instaBroke whether the activation phase above already broke this block (legacy's
     *                   {@code event.getInstaBreak()} read)
     * @return {@code instaBroke}, updated if this phase broke the block
     */
    private static boolean processAbilityEffects(McMMOPlayer mmoPlayer,
            ServerPlayer serverPlayer, Level world, BlockPos pos, BlockState state,
            ItemStack held, boolean instaBroke) {
        if (mmoPlayer.getHerbalismManager().isGreenTerraActive() && BlockUtils.canMakeMossy(state)) {
            processGreenTerraConversion(mmoPlayer, serverPlayer, world, pos, state);
        } else if (mmoPlayer.getAbilityMode(SuperAbilityType.BERSERK)
                && (held.isEmpty() || McMMOMod.getGeneralConfig().getUnarmedItemsAsUnarmed())) {
            // These two branches can't contend for the same block: Block Cracker's whitelist holds
            // brick/tile blocks, while affectedByBerserk covers Excavation-XP blocks, snow and glass.
            if (mmoPlayer.getUnarmedManager().canUseBlockCracker()
                    && BlockUtils.affectedByBlockCracker(state)) {
                processBlockCracker(mmoPlayer, world, pos, state);
            } else if (!instaBroke && BlockUtils.affectedByBerserk(state)) {
                instaBroke = berserkInstaBreak(mmoPlayer, serverPlayer, pos, state);
            }
        } else if (mmoPlayer.getWoodcuttingManager().canUseLeafBlower() && ItemUtils.isAxe(held)
                && BlockUtils.isNonWoodPartOfTree(state)) {
            // Leaf Blower: an axe pops the non-wood parts of a tree (leaves, mushroom caps, warts)
            // outright rather than chewing through them. Unlike the two branches above this is a
            // plain sub-skill, not a super ability — no ability mode is consulted, only the rank.
            instaBroke = instaBreak(serverPlayer, pos);
            if (instaBroke) {
                SoundManager.sendSound(mmoPlayer.getPlayer(), SoundType.POP);
            }
        }
        return instaBroke;
    }

    /**
     * Destroy a block on the player's behalf — the port of legacy's {@code event.setInstaBreak(true)},
     * which handed the break back to vanilla as a normal player break. Hence {@code tryBreakBlock}
     * rather than {@code World#breakBlock}: it keeps the drops, the block-break event, and therefore
     * mcMMO's own XP/treasure processing ({@code BlockBreakListener}) intact, exactly as the real
     * {@code BlockBreakEvent} did upstream.
     *
     * @return whether the block was actually broken
     */
    private static boolean instaBreak(ServerPlayer serverPlayer, BlockPos pos) {
        // PORT (K5): legacy gated this on EventUtils.simulateBlockBreak(block, player) — a fake
        // BlockBreakEvent asking other plugins whether the break was allowed. No plugins exist in
        // singleplayer, so the check collapses to "always allowed"; tryBreakBlock still enforces
        // vanilla's own rules (adventure mode, protected spawn) and reports the outcome.
        return serverPlayer.gameMode.destroyBlock(pos);
    }

    /**
     * Berserk's insta-break: while Berserk is active, a bare-fisted strike on a block it affects
     * (dirt/gravel/sand, snow, glass) destroys it outright instead of mining it down. Berserk is the
     * one insta-break that picks its sound from the block — glass shatters, everything else pops.
     *
     * @return whether the block was actually broken
     */
    private static boolean berserkInstaBreak(McMMOPlayer mmoPlayer, ServerPlayer serverPlayer,
            BlockPos pos, BlockState state) {
        if (!instaBreak(serverPlayer, pos)) {
            return false;
        }

        if (blockPath(state).contains("glass")) {
            SoundManager.worldSendSound(mmoPlayer.getPlayer(), SoundType.GLASS);
        } else {
            SoundManager.sendSound(mmoPlayer.getPlayer(), SoundType.POP);
        }
        return true;
    }

    /**
     * The Block Cracker sub-skill: while Berserk is active, striking an intact brick/tile block has a
     * chance to crack it in place. Ports legacy {@code UnarmedManager#blockCrackerCheck}, split as
     * usual — config + RNG gate on {@link com.gmail.nossr50.skills.unarmed.UnarmedManager#rollBlockCracker},
     * conversion table in {@link Unarmed#blockCrackerConversionTarget}, live swap here.
     */
    private static void processBlockCracker(McMMOPlayer mmoPlayer, Level world, BlockPos pos,
            BlockState state) {
        if (!mmoPlayer.getUnarmedManager().rollBlockCracker()) {
            return;
        }

        final Optional<String> targetPath = Unarmed.blockCrackerConversionTarget(blockPath(state));
        if (targetPath.isEmpty()) {
            return; // block-cracker-whitelisted but with no cracked variant: nothing to become.
        }
        final Optional<Block> targetBlock = Materials.block(targetPath.get());
        if (targetBlock.isEmpty()) {
            LogUtils.debug(McMMOMod.LOGGER, "Block Cracker target '" + targetPath.get()
                    + "' is not a block in this registry; skipping crack of " + blockPath(state));
            return;
        }

        world.setBlockAndUpdate(pos, targetBlock.get().defaultBlockState());
    }

    /**
     * The Green Terra super-ability effect: while Green Terra is active, striking a mossify-able
     * block converts it (cobblestone → mossy cobblestone, dirt → grass, …) at the cost of one wheat
     * seed. Ports legacy {@code HerbalismManager#processGreenTerraBlockConversion}: the MC-free
     * "what does this block become" decision lives on {@link Herbalism#greenTerraConversionTarget},
     * so this glue only owns the inventory read/consume and the live block swap.
     *
     * <p>Singleplayer drops the legacy {@code Permissions.greenThumbBlock} gate (always granted,
     * Phase 6). Legacy's {@code blockState.update(true)} force-flag is implicit here:
     * {@link World#setBlockState(BlockPos, BlockState)} already notifies neighbours, which is what
     * re-connects a converted {@code cobblestone_wall}.
     *
     * <p>The Green Terra active + {@code canMakeMossy} gate lives on the caller, matching legacy's
     * own branch condition in {@code onBlockDamageHigher}.
     */
    private static void processGreenTerraConversion(McMMOPlayer mmoPlayer,
            ServerPlayer serverPlayer, Level world, BlockPos pos, BlockState state) {
        final Optional<String> targetPath = Herbalism.greenTerraConversionTarget(blockPath(state));
        if (targetPath.isEmpty()) {
            return; // mossify-whitelisted but with no conversion target: nothing to become.
        }
        final Optional<Block> targetBlock = Materials.block(targetPath.get());
        if (targetBlock.isEmpty()) {
            LogUtils.debug(McMMOMod.LOGGER, "Green Terra conversion target '" + targetPath.get()
                    + "' is not a block in this registry; skipping conversion of " + blockPath(state));
            return;
        }

        final Optional<Item> seed = Materials.item(Herbalism.GREEN_TERRA_SEED);
        if (seed.isEmpty()) {
            LogUtils.debug(McMMOMod.LOGGER, "Green Terra seed item '" + Herbalism.GREEN_TERRA_SEED
                    + "' is not an item in this registry; skipping conversion.");
            return;
        }
        final int seedSlot = findItemSlot(serverPlayer.getInventory(), seed.get());
        if (seedSlot < 0) {
            NotificationManager.sendPlayerInformation(mmoPlayer,
                    NotificationType.REQUIREMENTS_NOT_MET, "Herbalism.Ability.GTe.NeedMore");
            return;
        }

        serverPlayer.getInventory().removeItem(seedSlot, 1);
        world.setBlockAndUpdate(pos, targetBlock.get().defaultBlockState());
    }

    /**
     * First inventory slot holding {@code item}, or {@code -1} if none — matching legacy
     * {@code PlayerInventory#containsAtLeast(stack, 1)}, whose paired {@code removeItem} then
     * consumes one. Mirrors {@code RepairSalvageListener#findMaterialSlot}.
     */
    private static int findItemSlot(Inventory inventory, Item item) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Ready the seven shared tool skills (Herbalism is gated separately by its caller). Maces joined
     * with Shockwave (88.E E.1): a mace has no right-click use of its own, so the plain ready gesture
     * is free for it, exactly as for a sword.
     */
    private static void readyToolSkills(McMMOPlayer mmoPlayer) {
        mmoPlayer.processAbilityActivation(PrimarySkillType.AXES);
        mmoPlayer.processAbilityActivation(PrimarySkillType.EXCAVATION);
        mmoPlayer.processAbilityActivation(PrimarySkillType.MACES);
        mmoPlayer.processAbilityActivation(PrimarySkillType.MINING);
        mmoPlayer.processAbilityActivation(PrimarySkillType.SWORDS);
        mmoPlayer.processAbilityActivation(PrimarySkillType.UNARMED);
        mmoPlayer.processAbilityActivation(PrimarySkillType.WOODCUTTING);
    }

    /**
     * The ready for the weapons whose right-click is their own use: Explosive Shot (88.E E.2, a bow), Super Shotgun
     * (E.3, a crossbow), Tempest (E.4, a trident) and Skewer (E.5, a spear). A bow's right-click is its draw, a
     * crossbow's is its load or its shot, a trident's is its throw's charge and a spear's is its charge, so only a
     * <b>sneaking</b> one readies, or every use would announce a ready. {@code processAbilityActivation} readies only the skill whose weapon is held. Every
     * loader's use-item hook runs before the item's own {@code use()}, so a sneaking right-click on a loaded crossbow
     * readies it and then fires the shot that turns Super Shotgun on, in one click.
     *
     * <p>Only from the air arm: vanilla's client sends the use-item packet after a use-on-block that does nothing, so a
     * draw aimed at a block reaches it too. Not in {@link #READYABLE_TOOLS}: the off-hand rule exempts a sneaking
     * player, so this ready can never be blocked and a "blocked" hint would lie.
     *
     * <p>Package-private for {@code RangedReadyTest}.
     */
    static void readyRangedWhenSneaking(McMMOPlayer mmoPlayer, Player player) {
        if (player.isShiftKeyDown()) {
            mmoPlayer.processAbilityActivation(PrimarySkillType.ARCHERY);
            mmoPlayer.processAbilityActivation(PrimarySkillType.CROSSBOWS);
            mmoPlayer.processAbilityActivation(PrimarySkillType.TRIDENTS);
            mmoPlayer.processAbilityActivation(PrimarySkillType.SPEARS);
        }
    }

    /**
     * Whether this right-click is about to <b>till</b> — vanilla is going to turn the block into
     * farmland (or a dirt path, whatever else the hoe's own transform list holds), so the click is a
     * tool <i>use</i> and not a request to ready the hoe (GitHub #1).
     *
     * <p>Asked of vanilla's own data rather than a block list of ours, so the answer stays right when
     * Mojang adds a tillable block or changes a condition. The mechanism moved in Minecraft 26.3:
     * where there used to be a {@code HoeItem#TILLABLES} map behind an accessor mixin, a transforming
     * tool now carries a {@link DataComponents#BLOCK_TRANSFORMER} component listing its transforms.
     * This reproduces vanilla's own loop from {@code BlockTransformer#transformBlock} (bytecode
     * verified): skip a transform whose {@code disallowedFaces} contains the clicked face, then ask
     * its {@code BlockStateProvider} for a state at this position — <b>a {@code null} return is
     * vanilla's "this transform does not apply here"</b>, and a non-null one means the click
     * transforms the block.
     *
     * <p>✅ <b>The component replaced a mixin, so there is one fewer injection to audit per band.</b>
     * {@code BLOCK_TRANSFORMER} is public API; the old {@code HoeTillingActionsAccessor} read a
     * {@code protected static} field and existed only because there was no other way in.
     *
     * <p><b>⚠️ The hoe check is the load-bearing half, not the transform lookup — and it got MORE
     * load-bearing in 26.3, not less.</b> The old table belonged to {@code HoeItem}, so only a hoe
     * could ever reach it. A {@code BLOCK_TRANSFORMER} component is carried by <b>axes and shovels
     * too</b> (stripping a log, pathing a grass block), so a component-only test would call an axe
     * right-click on a log a "till" and suppress readying for <em>Woodcutting</em>, and a shovel on
     * grass would do the same to <em>Excavation</em>. That is the regression this check exists to
     * prevent, arriving by a new route. {@link ItemTags#HOES} is vanilla's own answer to "is this a
     * hoe" now that the class is gone, which keeps the original intent: the question is "will
     * <i>vanilla</i> till", not "does mcMMO call this a hoe".
     *
     * <p>Deliberately narrow. It suppresses <em>only</em> the click that actually tills:
     * <ul>
     *   <li>anything but a hoe readies exactly as before — the ground keeps working as a readying
     *       surface for the other five tool skills;</li>
     *   <li>right-clicking a crop, farmland, or anything else non-tillable still readies the hoe, so
     *       the legitimate "ready hoe → strike → Green Terra" flow is untouched — and that flow is
     *       order-sensitive (the strike that activates Green Terra also converts the block it hit);</li>
     *   <li>a hoe click on a tillable block where the provider declines (something is on top of it) is
     *       not a till, so it still readies.</li>
     * </ul>
     *
     * <p>⚠️ <b>Queried with a throwaway {@link RandomSource}, never {@code level.getRandom()}.</b>
     * This is a question, not the transform: a weighted provider would draw from the level's random
     * and perturb world RNG for an answer we only read the nullness of. Which state comes back does
     * not matter here; only whether one does.
     *
     * <p>Package-private for {@code SuperAbilityListenerTillingTest}.
     *
     * @return whether vanilla will till this block with this click
     */
    //? if >=26.3 {
    static boolean isTillAction(Player player, InteractionHand hand, BlockHitResult hitResult) {
        final ItemStack held = player.getItemInHand(hand);
        if (!held.typeHolder().is(ItemTags.HOES)) {
    //?} else {
    /*static boolean isTillAction(Player player, InteractionHand hand, BlockHitResult hitResult,
            BlockState state) {
        if (!(player.getItemInHand(hand).getItem() instanceof HoeItem)) {
    *///?}
            return false;
        }
        //? if >=26.3 {
        final Holder<BlockTransformer> transformer = held.get(DataComponents.BLOCK_TRANSFORMER);
        if (transformer == null) {
        //?} else {
        /*final Pair<Predicate<UseOnContext>, Consumer<UseOnContext>> tilling =
                HoeTillingActionsAccessor.getTillingActions().get(state.getBlock());
        if (tilling == null) {
        *///?}
            return false;
        }
        //? if >=26.3 {
        final Level level = player.level();
        final BlockPos pos = hitResult.getBlockPos();
        for (BlockTransformer.BlockTransformData transform : transformer.value().transforms()) {
            if (transform.disallowedFaces().contains(hitResult.getDirection())) {
                continue;
            }
            if (transform.blockStateProvider().value()
                    .getOptionalState(level, TILL_QUERY_RANDOM, pos) != null) {
                return true;
            }
        }
        return false;
        //?} else {
        /*return tilling.getFirst().test(new UseOnContext(player, hand, hitResult));
        *///?}
    }

    /**
     * Legacy off-hand rule: holding an item in the off hand suppresses activation unless the player is
     * mounted or sneaking (so shield-raising / off-hand food use doesn't fire abilities). Ports
     * legacy {@code PlayerListener} L872-875 / L952-955 verbatim — <b>behind a config switch that
     * ships off</b> ({@code Abilities.Activation.Offhand_Blocks_Readying}).
     *
     * <p>⚠️ <b>Why this one is switchable when the rest of the activation chain is not.</b> Readying
     * is step 1 of 2 and {@link McMMOPlayer#checkAbilityActivation} is only ever reached through
     * {@link McMMOPlayer#getToolPreparationMode}, so a {@code true} here does not suppress "a" super
     * ability — it suppresses <em>all</em> of them, in both the block and the air arm, with no
     * message and no sound. Found live on 2026-08-06: a player with 33 torches in the off hand had
     * had every super ability in the mod switched off for four days and there was nothing in any log
     * to say so. Upstream's rule exists to stop an off-hand shield-raise or food-eat from arming a
     * tool; the cost of enforcing it is losing the feature for anyone who mines with a torch in the
     * off hand, which is how mining is normally done.
     *
     * <p>Note this is a gate on the <em>right-click</em>, never a widening of what may be readied:
     * readying still reads the main hand only ({@code PlatformPlayer#isHoldingTool}), so an mcMMO
     * tool sitting in the off-hand slot readies nothing whether this switch is on or off.
     *
     * <p>Package-private for {@code SuperAbilityListenerOffhandTest}.
     */
    static boolean offhandBlocksActivation(ServerPlayer player) {
        final GeneralConfig config = McMMOMod.getGeneralConfig();
        if (config == null || !config.getOffhandBlocksReadying()) {
            return false;
        }
        return !player.getOffhandItem().isEmpty() && !player.isPassenger() && !player.isShiftKeyDown();
    }

    /**
     * The tool types {@link #readyToolSkills} plus the Herbalism arm can arm — i.e. every main-hand
     * stack for which a blocked right-click actually costs the player something.
     */
    private static final ToolType[] READYABLE_TOOLS = {ToolType.AXE, ToolType.FISTS, ToolType.HOE,
            ToolType.PICKAXE, ToolType.SHOVEL, ToolType.SWORD};

    /**
     * Tell the player their off hand just ate a tool-ready, so the rule above can never be silent for
     * whoever switches it on. The mechanic is opt-in; being unable to work out why every super
     * ability stopped existing must not be.
     *
     * <p>Two filters, both load-bearing. It fires only when the main hand actually holds something
     * {@link #readyToolSkills} would have armed — a right-click with a block or food in hand was
     * never going to ready anything, so calling it blocked would be a lie — and it is throttled on
     * {@link McMMOPlayer#claimOffhandBlockedHint}, because this path runs on <em>every</em>
     * right-click and an un-throttled hint would be one message per torch placed.
     */
    private static void hintOffhandBlockedTheReady(McMMOPlayer mmoPlayer,
            ServerPlayer player) {
        if (!McMMOMod.getGeneralConfig().getAbilityMessagesEnabled()
                || !wouldHaveReadiedATool(player)
                || !mmoPlayer.claimOffhandBlockedHint(System.currentTimeMillis())) {
            return;
        }
        NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.REQUIREMENTS_NOT_MET,
                "Skills.OffhandBlocksReady");
    }

    /**
     * Whether the main-hand stack is one the ready would have armed. Reads the <b>main</b> hand, as
     * every readying decision in this class does.
     *
     * <p>Package-private for {@code SuperAbilityListenerOffhandTest}.
     */
    static boolean wouldHaveReadiedATool(ServerPlayer player) {
        final ItemStack mainHand = player.getMainHandItem();
        for (ToolType tool : READYABLE_TOOLS) {
            if (ItemUtils.isToolInHand(tool, mainHand)) {
                return true;
            }
        }
        return false;
    }

    private static McMMOPlayer resolve(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return null; // client-side callback: ignore.
        }
        return UserManager.getPlayer(serverPlayer.getUUID());
    }

    private static String blockPath(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    private static String itemPath(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }
}
