package com.gmail.nossr50.mc.listeners;

import com.gmail.nossr50.datatypes.interactions.NotificationType;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.treasure.EnchantmentTreasure;
import com.gmail.nossr50.datatypes.treasure.FishingTreasure;
import com.gmail.nossr50.datatypes.treasure.FishingTreasureBook;
import com.gmail.nossr50.datatypes.treasure.Rarity;
import com.gmail.nossr50.datatypes.treasure.ShakeTreasure;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.ItemSpecBuilder;
import com.gmail.nossr50.platform.PlatformItem;
import com.gmail.nossr50.skills.fishing.FishingManager;
import com.gmail.nossr50.skills.fishing.FishingManager.MasterAnglerWaitTimes;
import com.gmail.nossr50.util.player.NotificationManager;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.random.RollDraw;
import com.gmail.nossr50.platform.CombatUtils;
import com.gmail.nossr50.util.skills.RankUtils;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * The K7 Fishing XP hook: awards base Fishing XP when a player reels in a catch (CONVERSION_TODO §B).
 * Replaces the XP slice of the legacy {@code PlayerListener} {@code CAUGHT_FISH} handler (which read
 * the Bukkit {@code PlayerFishEvent}).
 *
 * <p>Vanilla fires no fishing event, so this is driven by {@code fabric/mixin/FishingBobberUseMixin},
 * which injects at the {@code Criteria.FISHING_ROD_HOOKED.trigger} call inside
 * {@code FishingBobberEntity#use} and hands us the caught-loot {@code Collection<ItemStack>} plus the
 * bobber. That criterion also fires for the reel-in-a-hooked-entity branch, but there vanilla passes an
 * empty collection — so an empty catch is a graceful no-op, faithfully matching legacy (which only
 * processed the {@code CAUGHT_FISH} state, not {@code CAUGHT_ENTITY}).
 *
 * <p>The base XP is keyed on the caught item's material config string
 * ({@code minecraft:cod} → {@code "Cod"}) via {@code ExperienceConfig.getXp(FISHING, ...)}; the MC-free
 * award lives on {@link FishingManager#awardFishingXP(String)}. The legacy anti-exploit gating
 * (spam-throttle {@link FishingManager#isFishingTooOften()} and same-spot
 * {@link FishingManager#processExploiting}/{@link FishingManager#isExploitingFishing()}, both keyed on
 * {@code ExploitFix.Fishing}) is replicated here using the bobber's position.
 *
 * <p><b>Treasure Hunter loot is now wired</b> ({@link #maybeCatchTreasure}): after the base XP award,
 * we roll {@link FishingManager#rollFishingTreasure} and, on a hit, build the reward with
 * {@link ItemSpecBuilder} and inject it into the same caught-loot collection the mixin handed us — the
 * exact {@code ObjectArrayList} that {@code FishingBobberEntity#use} iterates to spawn the reeled-in
 * item entities (verified by bytecode), so the treasure flies to the player like a normal catch with no
 * bespoke entity-spawn glue. Faithful to legacy: with {@code Extra_Fish} off (the shipped default) the
 * treasure <i>replaces</i> the fish, with it on both are kept; the base catch XP is awarded either way.
 *
 * <p><b>Master Angler is also wired here</b> ({@link #resolveWaitCountdown}), driven by
 * {@code fabric/mixin/FishingWaitTimeMixin} — see that class for the seam. It replaces legacy's
 * {@code MasterAnglerTask}, which needed a scheduled task only because a Bukkit event handler could
 * not sit where the wait is actually drawn.
 *
 * <p><b>Shake is wired here too</b> ({@link #onEntityHooked}), driven by the second injector in
 * {@code FishingBobberUseMixin}: reeling in a hooked mob is legacy's {@code CAUGHT_ENTITY} state, and
 * a successful roll knocks a configured drop off the mob, damages it and pays flat Shake XP.
 *
 * <p><b>Magic Hunter is wired here too</b> ({@link #maybeApplyMagicHunter}): a caught treasure that is
 * enchantable can arrive enchanted, rolled off the {@code Enchantment_Drop_Rates} tier curve and the
 * {@code Enchantments_Rarity} table. See that method for the three MC-typed pieces it owns (dynamic
 * registry resolution, applicability filtering, and the unsafe enchant write).
 *
 * <p><b>Enchanted-book treasures are wired here too</b> ({@link #applyBookEnchantment}): a caught
 * {@link FishingTreasureBook} always arrives carrying one enchantment drawn from the whole registry
 * under its own whitelist/blacklist. It is a <i>different</i> mechanism from Magic Hunter, and the two
 * are mutually exclusive — see that method.
 *
 * <p><b>The overfishing punishment is wired</b> ({@link #punishOverfishing}): once a player is past the
 * {@code OverFishLimit} on one spot the catch is confiscated outright, on top of the XP and treasure
 * roll the exploit gate already skipped.
 */
public final class FishingListener {

    private FishingListener() {
    }

    /**
     * Award base Fishing XP to the bobber's owner for a fresh catch. A no-op when the catch is empty
     * (reel-in-a-hooked-entity branch), the owner is not a loaded server player, or the anti-exploit
     * gate trips. Called from the fishing bobber mixin.
     *
     * @param bobber the fishing bobber being reeled in (source of the owner and cast position)
     * @param caught the items the vanilla loot roll produced for this catch
     */
    public static void onFishCaught(FishingHook bobber, Collection<ItemStack> caught) {
        if (caught.isEmpty()) {
            return; // reel-in-a-hooked-entity branch: no fishing loot, no XP (legacy CAUGHT_ENTITY).
        }
        if (!(bobber.getPlayerOwner() instanceof ServerPlayer serverPlayer)) {
            return; // client-side / null owner — the authoritative award happens on the server.
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(serverPlayer.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (e.g. mid-join).
        }
        final FishingManager fishingManager = mmoPlayer.getFishingManager();
        if (fishingManager == null) {
            return;
        }

        // Legacy replaced the vanilla catch in a HIGH-priority handler that ran before the MONITOR
        // one holding the exploit gate and the XP award, so this sits ahead of both — and the base
        // XP below is therefore keyed on the *replacement*, exactly as upstream.
        overrideVanillaTreasures(caught);

        // Anti-exploit gating, faithful to the legacy CAUGHT_FISH handler.
        if (McMMOMod.getExperienceConfig().isFishingExploitingPrevented()) {
            if (fishingManager.isFishingTooOften()) {
                return; // recast spam within the 1s window — no XP.
            }
            fishingManager.processExploiting(bobber.getX(), bobber.getY(), bobber.getZ());
            if (fishingManager.isExploitingFishing()) {
                punishOverfishing(mmoPlayer, caught);
                return; // fishing the same spot past the OverFishLimit — catch confiscated, no XP.
            }
        }

        // Base catch XP is awarded on the *original* caught items, before the treasure roll can replace
        // them below — legacy pays base + treasure XP even when the treasure supplants the fish.
        for (ItemStack stack : caught) {
            if (stack.isEmpty()) {
                continue;
            }
            final String materialConfigString = ConfigStringUtils.getMaterialConfigString(
                    BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
            fishingManager.awardFishingXP(materialConfigString);
        }

        maybeCatchTreasure(serverPlayer, mmoPlayer, fishingManager, caught);
    }

    /**
     * {@code Skills.Fishing.Override_Vanilla_Treasures}: turn every non-fish item vanilla's loot table
     * produced into a plain salmon, so mcMMO's Treasure Hunter table is the <i>only</i> source of
     * fished treasure. Ports the arm of legacy's {@code CAUGHT_FISH} handler that did
     * {@code fishingCatch.setItemStack(new ItemStack(Material.SALMON, 1))}.
     *
     * <p><b>The key shipped from the start and nothing read it</b> until the 2026-08-06 wiring audit
     * — a ModMenu switch writing to a value no code consulted. ⚠️ It ships <b>on</b>, so wiring it is
     * a real gameplay change: vanilla's own fishing treasure (enchanted books, name tags, saddles,
     * bows) and its junk (leather boots, sticks, tripwire) stop appearing, and a player below the
     * Treasure Hunter ranks that would replace them catches salmon instead. That is upstream's
     * behaviour and what {@code config.yml} has always claimed; the switch is how a player opts out.
     *
     * <p>The four exempt items are legacy's exact list — the four vanilla fish. Rebuilt rather than
     * mutated in place because an {@link ItemStack}'s item cannot be reassigned; {@code caught} is
     * the live {@code ObjectArrayList} {@code FishingBobberEntity#use} iterates, so clearing and
     * refilling it is what reaches the player. A catch that is already all fish is left untouched.
     */
    @VisibleForTesting
    static void overrideVanillaTreasures(Collection<ItemStack> caught) {
        if (!McMMOMod.getGeneralConfig().getFishingOverrideTreasures()) {
            return;
        }

        final List<ItemStack> replacement = new ArrayList<>(caught.size());
        boolean changed = false;
        for (ItemStack stack : caught) {
            if (stack.isEmpty() || isVanillaFish(stack)) {
                replacement.add(stack);
                continue;
            }
            replacement.add(new ItemStack(Items.SALMON, 1));
            changed = true;
        }

        if (changed) {
            caught.clear();
            caught.addAll(replacement);
        }
    }

    /** The four fish legacy's treasure override leaves alone. */
    private static boolean isVanillaFish(ItemStack stack) {
        return stack.is(Items.SALMON) || stack.is(Items.COD)
                || stack.is(Items.TROPICAL_FISH) || stack.is(Items.PUFFERFISH);
    }

    /**
     * The overfishing punishment (legacy's {@code CAUGHT_FISH} exploit branch): tell the player the
     * area is fished out and confiscate the catch.
     *
     * <p>Legacy needed two separate actions here — {@code caughtItem.remove()} to destroy the
     * already-spawned item entity and {@code event.setExpToDrop(0)} to suppress the vanilla XP orb.
     * Emptying the loot collection does <b>both</b>: vanilla spawns the orb <em>inside</em> its loop
     * over this very collection (bytecode-verified in {@code FishingBobberEntity#use} — the
     * {@code ExperienceOrbEntity} constructor and {@code spawnEntity} sit between the item spawn and
     * the loop's back-edge), so an emptied catch yields neither items nor orbs. The rod still takes its
     * durability hit and the bobber still reels in, exactly as when legacy left the event uncancelled.
     */
    private static void punishOverfishing(McMMOPlayer mmoPlayer, Collection<ItemStack> caught) {
        NotificationManager.sendPlayerInformationChatOnly(mmoPlayer, "Fishing.ScarcityTip",
                String.valueOf(
                        McMMOMod.getExperienceConfig().getFishingExploitingOptionMoveRange()));
        caught.clear();
    }

    /**
     * Treasure Hunter's vanilla-XP boost: multiply the experience orb a catch drops by the player's
     * loot-tier multiplier ({@code advanced.yml} → {@code Skills.Fishing.VanillaXPMultiplier}). Ports
     * the arm of legacy's {@code CAUGHT_FISH} handler that did
     * {@code event.setExpToDrop(fishingManager.handleVanillaXpBoost(event.getExpToDrop()))}.
     *
     * <p>The arithmetic — including legacy's load-bearing "don't modify XP below vanilla values"
     * guard, which is what stops an unranked player's fishing XP being multiplied by zero — lives
     * MC-free on {@link FishingManager#applyVanillaXpBoost(int)}. See that method for why the guard
     * matters.
     *
     * <p>Legacy applied this once per {@code PlayerFishEvent}; vanilla spawns one orb per caught stack,
     * so this runs once per stack. The fishing loot table yields a single stack and the Treasure Hunter
     * path either replaces it or adds one, so the arithmetic matches in practice.
     *
     * <p>Legacy also gated on {@code Permissions.vanillaXpBoost}; singleplayer grants every mcMMO
     * permission (Phase 6, by design), so that gate is dropped as everywhere else.
     *
     * @param bobber     the bobber whose owner made the catch
     * @param experience vanilla's own orb amount for this catch
     * @return the boosted orb amount, or {@code experience} unchanged when the boost does not apply
     */
    public static int boostVanillaXp(FishingHook bobber, int experience) {
        if (!(bobber.getPlayerOwner() instanceof ServerPlayer serverPlayer)) {
            return experience; // client-side / null owner.
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(serverPlayer.getUUID());
        if (mmoPlayer == null) {
            return experience; // data not loaded (e.g. mid-join).
        }
        final FishingManager fishingManager = mmoPlayer.getFishingManager();
        if (fishingManager == null) {
            return experience;
        }
        return fishingManager.applyVanillaXpBoost(experience);
    }

    /**
     * Roll the Treasure Hunter reward and, on a hit, inject it into {@code caught} (the loot collection
     * vanilla spawns) and award its bonus XP. Ports the treasure half of legacy {@code processFishing}:
     * with {@code Extra_Fish} off the treasure replaces the fish, with it on the fish is kept too.
     */
    private static void maybeCatchTreasure(ServerPlayer serverPlayer, McMMOPlayer mmoPlayer,
            FishingManager fishingManager, Collection<ItemStack> caught) {
        // The roll and the bucket pick are decisions, so they draw through RollDraw (gate 15 can force them, TODO.md
        // §87.E3a); the wear and Magic Hunter's shuffle are an amount and an order, and keep the plain random.
        final ThreadLocalRandom rng = ThreadLocalRandom.current();
        final Optional<FishingTreasure> rolled = fishingManager.rollFishingTreasure(
                RollDraw.draw() * 100.0, luckOfTheSeaLevel(serverPlayer), RollDraw::index);
        if (rolled.isEmpty()) {
            return;
        }

        final Optional<ItemStack> built = ItemSpecBuilder.build(rolled.get().getDrop());
        if (built.isEmpty()) {
            return; // unknown material or potion type (logged by the builder) — no drop, no XP.
        }
        final ItemStack treasureStack = built.get();
        applyRandomWear(treasureStack, rng);

        // A book is enchanted by its own mechanism and never by Magic Hunter — legacy's
        // `treasure instanceof FishingTreasureBook` branch in processFishing. Both paths report
        // whether anything landed, and both send the same notification when it did.
        final boolean enchanted = rolled.get() instanceof FishingTreasureBook book
                ? applyBookEnchantment(serverPlayer, fishingManager, book, treasureStack)
                : maybeApplyMagicHunter(serverPlayer, fishingManager, treasureStack, rng);

        if (enchanted) {
            NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.SUBSKILL_MESSAGE,
                    "Fishing.Ability.TH.MagicFound");
        }

        // Extra_Fish off (the shipped default) => the treasure supplants the fish; on => keep both.
        if (!McMMOMod.getGeneralConfig().getFishingExtraFish()) {
            caught.clear();
        }
        caught.add(treasureStack);

        fishingManager.awardFishingTreasureXP(rolled.get().getXp());
    }

    /**
     * Enchant a fished {@link FishingTreasureBook}. The MC-typed half of legacy
     * {@code ItemUtils.createEnchantBook}: a caught book always arrives carrying exactly one
     * enchantment, drawn from the <i>whole</i> enchantment registry under the book's own
     * whitelist/blacklist — not from the curated Magic Hunter table, which this path never touches.
     *
     * <p>Three things need Minecraft here, and the rest is MC-free:
     *
     * <ol>
     *   <li><b>Enumerating the registry.</b> Legacy walked {@code Enchantment.values()} at config
     *       load; 1.21's enchantment registry is dynamic (datapack-driven), so the walk moves here and
     *       reads the player's {@code DynamicRegistryManager}. That is also why the whitelist/blacklist
     *       are matched against live paths — see
     *       {@link FishingTreasureBook#resolveAllowedEnchantmentIds}, which reproduces legacy's
     *       drop-unknown-names-then-check-empty precedence.</li>
     *   <li><b>Expanding each allowed enchantment over its levels</b> ({@code 1..getMaxLevel()}), the
     *       weighting legacy's {@code legalEnchantments} list encodes — only the registry knows an
     *       enchantment's maximum level.</li>
     *   <li><b>Writing it as a <i>stored</i> enchantment.</b> {@code EnchantmentHelper} picks the
     *       component for us: its private {@code getEnchantmentsComponentType} is literally
     *       {@code isOf(ENCHANTED_BOOK) ? STORED_ENCHANTMENTS : ENCHANTMENTS} (bytecode-verified), and
     *       both {@code getEnchantments} and {@code set} route through it — so the same
     *       {@code ItemEnchantmentsComponent.Builder} surface Magic Hunter and Arcane Forging use
     *       writes a book's stored enchantment with no book/tool branch of our own. That is legacy's
     *       {@code EnchantmentStorageMeta#addStoredEnchant}.</li>
     * </ol>
     *
     * <p><b>Legacy's {@code allowUnsafeEnchantments} flag is inert on this path and is not read.</b>
     * Upstream passes it as {@code addStoredEnchant}'s {@code ignoreLevelRestriction} argument, but the
     * level always comes from the {@code 1..getMaxLevel()} expansion above, so the restriction it would
     * waive can never bind. (It is read where it does matter — Arcane Forging and Arcane Salvage, see
     * {@code RepairSalvageListener}.)
     *
     * <p>Unlike Magic Hunter there is no rank or sub-skill gate: the book is a Treasure Hunter reward
     * like any other, and the enchantment is part of what the reward <i>is</i>, so drawing it is not a
     * separate perk. Legacy likewise reaches this with no further check.
     *
     * <p><b>Known simplification:</b> the pool is keyed by registry <i>path</i>, with the namespace
     * dropped, because that is what the config's filters name — legacy matches on Bukkit's
     * {@code getKey().getKey()}, which is likewise the namespace-less key. If a mod ever registered an
     * enchantment whose path collides with a vanilla one ({@code somemod:fortune}), only one of the two
     * would reach the pool. Upstream would carry both and let the filter match either; the difference
     * is unreachable in this singleplayer port's vanilla registry and is not built for.
     *
     * @return whether an enchantment was applied (the caller sends the notification if so)
     */
    private static boolean applyBookEnchantment(ServerPlayer serverPlayer,
            FishingManager fishingManager, FishingTreasureBook book, ItemStack treasureStack) {
        final Map<String, Holder<Enchantment>> byId = new LinkedHashMap<>();
        for (Holder<Enchantment> entry : serverPlayer.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).listElements().toList()) {
            entry.unwrapKey().ifPresent(key -> byId.put(key.identifier().getPath(), entry));
        }
        warnUnknownWhitelistedEnchantments(book, byId.keySet());

        final List<EnchantmentTreasure> pool = new ArrayList<>();
        for (String enchantmentId : book.resolveAllowedEnchantmentIds(byId.keySet())) {
            final int maxLevel = byId.get(enchantmentId).value().getMaxLevel();
            for (int level = 1; level <= maxLevel; level++) {
                pool.add(new EnchantmentTreasure(enchantmentId, level));
            }
        }

        final Optional<EnchantmentTreasure> picked = fishingManager.pickBookEnchantment(pool,
                RollDraw::index);
        if (picked.isEmpty()) {
            McMMOMod.LOGGER.warn("A fished enchanted book had no legal enchantment to roll — its"
                    + " Enchantments_Blacklist in fishing_treasures.yml excludes every enchantment"
                    + " this world has. Dropping the book unenchanted.");
            return false;
        }

        final ItemEnchantments.Mutable builder = new ItemEnchantments.Mutable(
                EnchantmentHelper.getEnchantmentsForCrafting(treasureStack));
        builder.set(byId.get(picked.get().enchantmentId()), picked.get().level());
        EnchantmentHelper.setEnchantments(treasureStack, builder.toImmutable());
        return true;
    }

    /**
     * Report whitelist entries that name no enchantment in this world — legacy's load-time
     * "[Fishing Treasure Init] Could not find any enchantments which matched..." debug, moved to drop
     * time because the registry does not exist at config load. Worth a warning rather than a debug: a
     * whitelist whose every name is a typo silently degrades to "allow everything" (the precedence
     * {@link FishingTreasureBook#resolveAllowedEnchantmentIds} preserves), so the operator sees a
     * working book doing the opposite of what they configured.
     */
    private static void warnUnknownWhitelistedEnchantments(FishingTreasureBook book,
            Set<String> knownEnchantmentIds) {
        for (String enchantmentId : book.getWhitelistedEnchantmentIds()) {
            if (!knownEnchantmentIds.contains(enchantmentId)) {
                McMMOMod.LOGGER.warn("Enchanted-book Enchantments_Whitelist entry '{}' in"
                        + " fishing_treasures.yml names no enchantment in this world's registry —"
                        + " ignoring it.", enchantmentId);
            }
        }
    }

    /**
     * Magic Hunter: enchant a caught treasure. The MC-typed half of legacy
     * {@code FishingManager#processMagicHunter} — the two decisions it makes (which rarity band wins,
     * and which of that band's enchantments land) are MC-free on the manager; this method owns the
     * three things that need Minecraft:
     *
     * <ol>
     *   <li><b>Resolving the registry paths.</b> 1.21 enchantments live in a <i>dynamic</i>
     *       (datapack-driven) registry, so they cannot be resolved when {@code FishingTreasureConfig}
     *       loads — the table holds {@link EnchantmentTreasure} paths and we look them up here off the
     *       player's {@code DynamicRegistryManager}. This was the "dynamic enchant registry adapter"
     *       that deferred Magic Hunter for the whole port; it is one {@code Registry#getEntry} call.</li>
     *   <li><b>Filtering to applicable enchantments</b> — legacy {@code getPossibleEnchantments}, whose
     *       Bukkit {@code canEnchantItem} is vanilla's {@code Enchantment#isAcceptableItem}
     *       (bytecode-verified: {@code definition.supportedItems().contains(item)}). Legacy cached this
     *       per {@code Material}; the vanilla call is a {@code RegistryEntryList#contains} on a list of
     *       at most a few dozen items, so the cache buys nothing and is dropped.</li>
     *   <li><b>Writing the enchantments</b>, via the same {@code ItemEnchantmentsComponent.Builder}
     *       surface Arcane Forging uses. {@code Builder#set} applies no level restriction, so it is
     *       exactly legacy's {@code addUnsafeEnchantments} — which matters, because the shipped table
     *       is within vanilla limits but an operator's need not be.</li>
     * </ol>
     *
     * <p>Gated on {@link FishingManager#isMagicHunterEnabled()} (both Magic Hunter <i>and</i> Treasure
     * Hunter unlocked and enabled) and on the drop being enchantable at all — legacy
     * {@code ItemUtils.isEnchantable}, kept as the mcMMO {@code MaterialMapStore} whitelist rather than
     * re-derived from vanilla, so the set of items Magic Hunter will touch stays exactly upstream's.
     * It is the stricter of the two gates and short-circuits the whole path for an ordinary catch.
     *
     * @return whether any enchantment was applied (the caller sends the notification if so)
     */
    private static boolean maybeApplyMagicHunter(ServerPlayer serverPlayer,
            FishingManager fishingManager, ItemStack treasureStack, ThreadLocalRandom rng) {
        if (!fishingManager.isMagicHunterEnabled()) {
            return false;
        }
        final String itemId = BuiltInRegistries.ITEM.getKey(treasureStack.getItem()).getPath();
        if (!McMMOMod.getMaterialMapStore().isEnchantable(itemId)) {
            return false;
        }

        final Optional<Rarity> rarity = fishingManager.rollMagicHunterRarity(
                RollDraw.draw() * 100.0);
        if (rarity.isEmpty()) {
            return false; // the enchant roll cleared every band — an ordinary unenchanted treasure.
        }

        final Registry<Enchantment> enchantmentRegistry =
                serverPlayer.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        final Map<String, Holder<Enchantment>> resolved = new HashMap<>();
        final List<EnchantmentTreasure> candidates = new ArrayList<>();

        for (EnchantmentTreasure candidate : McMMOMod.getFishingTreasureConfig()
                .getEnchantmentTreasures(rarity.get())) {
            final Identifier id = Identifier.tryParse(candidate.enchantmentId());
            final Optional<Holder.Reference<Enchantment>> entry = id == null
                    ? Optional.empty()
                    : enchantmentRegistry.get(id);

            if (entry.isEmpty()) {
                McMMOMod.LOGGER.warn("Skipping unknown Magic Hunter enchantment '{}' ({} band in"
                        + " fishing_treasures.yml) — no such enchantment in this world's registry.",
                        candidate.enchantmentId(), rarity.get());
                continue;
            }
            if (!entry.get().value().canEnchant(treasureStack)) {
                continue; // legacy getPossibleEnchantments: this enchantment doesn't fit this item.
            }

            resolved.put(candidate.enchantmentId(), entry.get());
            candidates.add(candidate);
        }

        if (candidates.isEmpty()) {
            return false;
        }

        // Legacy shuffles so the halving walk doesn't permanently favour whoever is first in the file.
        Collections.shuffle(candidates, rng);

        final Set<Holder<Enchantment>> alreadyOnItem =
                EnchantmentHelper.getEnchantmentsForCrafting(treasureStack).keySet();
        final List<EnchantmentTreasure> chosen = fishingManager.selectMagicHunterEnchants(candidates,
                (selectedSoFar, candidate) -> conflictsWithAny(alreadyOnItem, selectedSoFar, resolved,
                        candidate),
                RollDraw::index);

        if (chosen.isEmpty()) {
            return false;
        }

        final ItemEnchantments.Mutable builder = new ItemEnchantments.Mutable(
                EnchantmentHelper.getEnchantmentsForCrafting(treasureStack));
        for (EnchantmentTreasure treasure : chosen) {
            builder.set(resolved.get(treasure.enchantmentId()), treasure.level());
        }
        EnchantmentHelper.setEnchantments(treasureStack, builder.toImmutable());
        return true;
    }

    /**
     * Whether {@code candidate} conflicts with anything already on the item or already picked in this
     * roll — legacy's {@code ItemMeta#hasConflictingEnchant}, whose CraftBukkit implementation is
     * vanilla's {@code Enchantment#canBeCombined} (bytecode-verified: not the same enchantment, and in
     * neither party's {@code exclusiveSet}).
     *
     * <p>The {@code selectedSoFar} half is this port's deviation — see
     * {@link FishingManager#selectMagicHunterEnchants} for why upstream's guard never fires.
     */
    private static boolean conflictsWithAny(Set<Holder<Enchantment>> alreadyOnItem,
            List<EnchantmentTreasure> selectedSoFar,
            Map<String, Holder<Enchantment>> resolved, EnchantmentTreasure candidate) {
        final Holder<Enchantment> entry = resolved.get(candidate.enchantmentId());

        for (Holder<Enchantment> existing : alreadyOnItem) {
            if (!Enchantment.areCompatible(existing, entry)) {
                return true;
            }
        }
        for (EnchantmentTreasure selected : selectedSoFar) {
            if (!Enchantment.areCompatible(resolved.get(selected.enchantmentId()), entry)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A fished tool/armor piece arrives worn: legacy set a random durability on any damageable treasure.
     * Bukkit durability maps to vanilla damage, so a random damage in {@code [0, maxDamage)} reproduces
     * it. A no-op for non-damageable items.
     */
    private static void applyRandomWear(ItemStack stack, ThreadLocalRandom rng) {
        final int maxDamage = stack.getMaxDamage();
        if (maxDamage > 0) {
            stack.setDamageValue(rng.nextInt(maxDamage));
        }
    }

    /**
     * Shake: a player reels in a mob they hooked, and it drops something. Ports legacy
     * {@code FishingManager#shakeCheck}, reached from the {@code CAUGHT_ENTITY} arm of the legacy
     * {@code PlayerFishEvent} monitor. Called from {@code FishingBobberUseMixin} at the
     * {@code pullHookedEntity} call inside {@code FishingBobberEntity#use} — i.e. <i>before</i> vanilla
     * yanks the mob, which is exactly where CraftBukkit fired that event.
     *
     * <p>Unlike {@link #onFishCaught}, no anti-exploit gate applies: legacy's spam/same-spot checks
     * guard only the {@code CAUGHT_FISH} state.
     *
     * <p>Legacy's trailing {@code setFishingTarget()} is dropped for the same reason Master Angler drops
     * it — it discards the value it computes. Dropped with it: the {@code PLAYER} arm (the player-head
     * owner stamp and the {@code INVENTORY} steal), unreachable in singleplayer where the only player is
     * the angler — an honest collapse, the same call made for Daze and for Unarmed's Disarm/Iron
     * Grip (which were removed outright rather than left as a dead surface; see {@code SubSkillType}).
     *
     * @param bobber the bobber being reeled in (source of the owner and the hooked entity)
     */
    public static void onEntityHooked(FishingHook bobber) {
        if (!(bobber.getHookedIn() instanceof LivingEntity target)) {
            return; // legacy canShake's `target instanceof LivingEntity` half (a hooked boat/item).
        }
        if (!(bobber.getPlayerOwner() instanceof ServerPlayer serverPlayer)) {
            return; // client-side / null owner.
        }
        if (!(target.level() instanceof ServerLevel world)) {
            return; // the drop spawn and the damage are server-side only.
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(serverPlayer.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (e.g. mid-join).
        }
        final FishingManager fishingManager = mmoPlayer.getFishingManager();
        if (fishingManager == null || !fishingManager.canShake()
                || !fishingManager.rollShakeSuccess()) {
            return;
        }

        final String entityPath = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
        final Optional<ShakeTreasure> rolled = fishingManager.rollShakeTreasure(entityPath,
                RollDraw.index(100));
        if (rolled.isEmpty()) {
            return; // this mob has no configured drops, or the roll cleared them all.
        }
        final Optional<ItemStack> built = ItemSpecBuilder.build(rolled.get().getDrop());
        if (built.isEmpty()) {
            return; // unknown material or potion type (logged by the builder) — no drop, no damage.
        }
        // Built before shearing so an unresolvable material can never shear a sheep for nothing. Legacy
        // could not hit that case (it held a real ItemStack from config load), so this is order-only.
        if (!shearIfWool(target, rolled.get().getDrop().getMaterialId())) {
            return; // an already-sheared sheep: legacy bails entirely — no drop, no damage, no XP.
        }

        final ItemEntity drop = new ItemEntity(world, target.getX(), target.getY(), target.getZ(),
                built.get());
        drop.setDefaultPickUpDelay(); // Bukkit's World#dropItem behaviour.
        world.addFreshEntity(drop);

        // Attributed to the player, so it is mcMMO's own damage: the K1 seam passes it through and it
        // pays no combat XP — the role legacy's CUSTOM_DAMAGE marker played.
        CombatUtils.safeDealDamage(target, FishingManager.shakeDamage(target.getMaxHealth()),
                serverPlayer);
        fishingManager.awardShakeXP();
    }

    /**
     * Legacy's {@code SHEEP} arm of {@code shakeCheck}: shaking wool off a sheep shears it, and a sheep
     * that is already sheared yields nothing. A no-op (returning {@code true}) for any other mob, or for
     * a non-wool drop off a sheep.
     *
     * @param target the shaken mob
     * @param materialId the rolled drop's registry path, e.g. {@code "white_wool"}
     * @return whether the shake may proceed
     */
    private static boolean shearIfWool(LivingEntity target, String materialId) {
        if (!(target instanceof Sheep sheep) || !materialId.endsWith("wool")) {
            return true;
        }
        if (sheep.isSheared()) {
            return false;
        }
        sheep.setSheared(true);
        return true;
    }

    /**
     * Ice Fishing: reeling in a rod whose bobber is stuck on an ice sheet over water melts a 3&times;3
     * hole so the player can fish there. Ports legacy {@code FishingManager#iceFishing}, reached from the
     * {@code IN_GROUND} arm of the legacy {@code PlayerFishEvent} monitor.
     *
     * <p><b>Seam.</b> Modern vanilla has no {@code IN_GROUND} state (the {@code State} enum is only
     * {@code FLYING/HOOKED_IN_ENTITY/BOBBING}); that state was a CraftBukkit synthesis fired when the
     * player reeled a bobber resting on solid ground. So this runs at the {@code HEAD} of
     * {@code FishingBobberEntity#use} (the reel), the same method the catch/shake seams use, and
     * reconstructs the precondition without the private state: the bobber has no hooked entity (that is
     * the Shake path) and is <em>not</em> sitting in water (a bobbing/caught bobber is, a stuck-on-ice
     * one is not). Legacy resolved the ice block from {@code player.getTargetBlock(null, 100)} — the
     * player's crosshair, not the bobber — so this raycasts the player likewise.
     *
     * <p><b>Body-of-water check.</b> Legacy required the block 3 below to be water <em>or</em> an icy
     * biome. There is no stable vanilla "icy biome" tag, and a genuine frozen lake/ocean has water
     * within a few blocks of its surface regardless of biome, so this scans the 1–4 blocks under the ice
     * for water and drops the biome-OR shortcut (documented deviation; guards against melting a
     * decorative ice block with nothing beneath it). Legacy's {@code EventUtils.simulateBlockBreak}
     * protection probe is dropped on {@link FishingManager#canIceFish()} as elsewhere.
     *
     * <p><b>Deviation — no auto-recast.</b> Legacy recast the hook in place
     * ({@code EventUtils.callFakeFishEvent}) so the reel that melted the ice immediately dropped the line
     * into the new water. That needs bespoke bobber-spawn glue (a fresh {@code FishingBobberEntity} wired
     * to {@code player.fishHook}); it is deferred as a UX nicety. The reel still discards its bobber as
     * normal, so the player simply casts again into the fresh hole. <b>§G:</b> the whole path is
     * interaction-driven and unverified headless — confirm the reel-on-ice melt and the recast feel.
     *
     * @param bobber the bobber being reeled in (source of the owner and the world)
     */
    public static void tryIceFishing(FishingHook bobber) {
        if (bobber.getHookedIn() != null) {
            return; // a hooked mob is the Shake path, not a stuck-on-ice reel.
        }
        if (!(bobber.getPlayerOwner() instanceof ServerPlayer serverPlayer)) {
            return; // client-side / null owner.
        }
        if (!(bobber.level() instanceof ServerLevel world)) {
            return; // the block reads and the melt are server-side only.
        }
        // Reconstruct legacy's IN_GROUND precondition: a bobber in water is bobbing/caught, not stuck.
        if (world.getFluidState(bobber.blockPosition()).is(FluidTags.WATER)) {
            return;
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(serverPlayer.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (e.g. mid-join).
        }
        final FishingManager fishingManager = mmoPlayer.getFishingManager();
        if (fishingManager == null || !fishingManager.canIceFish()) {
            return;
        }

        final HitResult hit = serverPlayer.pick(100.0, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        final BlockPos target = ((BlockHitResult) hit).getBlockPos();
        if (!world.getBlockState(target).is(Blocks.ICE) || !sitsOverWater(world, target)) {
            return;
        }

        // Melt the clicked ice and its 8 horizontal neighbours into water — legacy's 3x3 hole.
        meltIce(world, target);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                final BlockPos neighbour = target.offset(dx, 0, dz);
                if (world.getBlockState(neighbour).is(Blocks.ICE)) {
                    meltIce(world, neighbour);
                }
            }
        }
    }

    /**
     * Whether an ice block sits over a body of water: any of the 1–4 blocks directly beneath it is
     * water (see {@link #tryIceFishing} for why the scan replaces legacy's exact "3 below or icy biome").
     */
    private static boolean sitsOverWater(ServerLevel world, BlockPos icePos) {
        for (int dy = 1; dy <= 4; dy++) {
            if (world.getFluidState(icePos.below(dy)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Turns one block into a water source — legacy {@code block.setType(Material.WATER)}. */
    private static void meltIce(ServerLevel world, BlockPos pos) {
        world.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
    }

    /**
     * Draw the bobber's next wait countdown, applying Master Angler when the owner qualifies. Ports
     * legacy {@code processMasterAngler}; called from {@code FishingWaitTimeMixin} in place of
     * vanilla's own {@code MathHelper.nextInt(random, 100, 600)}.
     *
     * <p>Any gate miss falls through to an unmodified vanilla draw, so a non-mcMMO player, an
     * unqualified one, or a bobber whose owner has left all fish exactly as they would without the mod.
     *
     * @param bobber the bobber drawing a new wait (source of the owner)
     * @param random the bobber's own RNG — used for both the vanilla and the reduced draw
     * @param vanillaMinWaitTicks vanilla's minimum wait bound (Bukkit's {@code getMinWaitTime})
     * @param vanillaMaxWaitTicks vanilla's maximum wait bound (Bukkit's {@code getMaxWaitTime})
     * @param lureReductionTicks the bobber's Lure reduction, which vanilla subtracts after this call
     * @return the wait countdown to store, in ticks
     */
    public static int resolveWaitCountdown(FishingHook bobber, RandomSource random,
            int vanillaMinWaitTicks, int vanillaMaxWaitTicks, int lureReductionTicks) {
        final MasterAnglerWaitTimes times = masterAnglerWaitTimes(bobber, vanillaMinWaitTicks,
                vanillaMaxWaitTicks, lureReductionTicks);
        if (times == null) {
            return Mth.nextInt(random, vanillaMinWaitTicks, vanillaMaxWaitTicks);
        }

        final int drawn = Mth.nextInt(random, times.minWaitTicks(), times.maxWaitTicks());
        // Legacy's fishHook.setApplyLure(false): the Lure reduction has already been folded into the
        // max-wait reduction, so cancel the subtraction vanilla performs immediately after this call
        // rather than letting it apply twice.
        return times.disableLure() ? drawn + lureReductionTicks : drawn;
    }

    /**
     * The Master Angler gates from the legacy {@code PlayerFishEvent} {@code FISHING} arm, plus the
     * owner lookup. Returns {@code null} when Master Angler must not apply.
     *
     * <p>Legacy required a fishing rod in the main hand and skipped entirely when one was also in the
     * off hand ("prevent any potential odd behavior"); both are kept. Legacy read them at cast time and
     * we read them at wait-draw time — see {@code FishingWaitTimeMixin} for that deviation. Legacy's
     * trailing {@code setFishingTarget()} call is dropped: it discards the value it computes
     * ({@code getTargetBlock(...)} with no assignment), so it is dead code upstream.
     */
    private static MasterAnglerWaitTimes masterAnglerWaitTimes(FishingHook bobber,
            int minWaitTicks, int maxWaitTicks, int lureReductionTicks) {
        if (!(bobber.getPlayerOwner() instanceof ServerPlayer serverPlayer)) {
            return null; // client-side / null owner.
        }
        if (!serverPlayer.getMainHandItem().is(Items.FISHING_ROD)
                || serverPlayer.getOffhandItem().is(Items.FISHING_ROD)) {
            return null;
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(serverPlayer.getUUID());
        if (mmoPlayer == null) {
            return null; // data not loaded (e.g. mid-join).
        }
        final FishingManager fishingManager = mmoPlayer.getFishingManager();
        if (fishingManager == null || !fishingManager.canMasterAngler()) {
            return null;
        }

        final boolean boatBonus = serverPlayer.getVehicle() instanceof AbstractBoat;
        return fishingManager.resolveMasterAnglerWaitTimesFromLureTicks(minWaitTicks, maxWaitTicks,
                RankUtils.getRank(mmoPlayer, SubSkillType.FISHING_MASTER_ANGLER), boatBonus,
                lureReductionTicks);
    }

    /**
     * The Luck of the Sea level on the rod the player is fishing with. Reads the main hand when it holds
     * a fishing rod, otherwise the off hand (a catch guarantees the rod is in one of them) — legacy's
     * exact lookup. Enchantment level resolves off the stack's component with no world context needed.
     */
    private static int luckOfTheSeaLevel(ServerPlayer player) {
        final ItemStack main = player.getMainHandItem();
        final ItemStack rod = main.is(Items.FISHING_ROD) ? main : player.getOffhandItem();
        return new PlatformItem(rod).getEnchantmentLevel(Enchantments.LUCK_OF_THE_SEA);
    }
}
