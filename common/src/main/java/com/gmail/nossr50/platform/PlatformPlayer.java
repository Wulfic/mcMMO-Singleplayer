package com.gmail.nossr50.platform;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.text.TextUtils;
import com.gmail.nossr50.platform.ItemUtils;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * Adapter over a vanilla {@link ServerPlayerEntity}, replacing {@code org.bukkit.entity.Player}
 * (217 references — the single heaviest Bukkit surface in mcMMO).
 *
 * <p>Only the mined top-usage subset of the Bukkit {@code Player} API is wrapped (see
 * CONVERSION_TODO.md Phase 2 / memory {@code phase-2-adapter-layer}): identity, world/position,
 * vitals, movement/mode state, and message sending. Ported code holds a {@link PlatformPlayer}
 * and calls the mimicked methods; where a call needs the full vanilla surface, use
 * {@link #unwrap()}.
 *
 * <p>Deliberately NOT yet wrapped (each needs its own grounded adapter first):
 * <ul>
 *   <li>{@code getInventory()} / equipment (57 refs) — needs the ItemStack adapter. Raw
 *       {@link #getInventory()} is exposed as a stopgap returning the vanilla inventory.</li>
 *   <li>Bukkit metadata ({@code get/set/has/removeMetadata}, ~24 refs) — Bukkit's entity
 *       metadata has no vanilla equivalent; it maps to a transient side-table (WeakHashMap
 *       keyed by entity) or Fabric's data-attachment API, designed in its own step.</li>
 * </ul>
 *
 * <p>Singleplayer note: {@code sendMessage} already targets {@link Text}, the locked text type
 * (no Adventure), so messaging maps 1:1. Server-side only ({@link ServerPlayerEntity}).
 *
 * <p><b>The wrapped entity is NOT stable for a session</b> — see {@link #rebind}. One
 * {@code PlatformPlayer} is built per login and handed to the player's {@code McMMOPlayer} (and,
 * transitively, to every skill manager and every scheduled task that captured it), so the wrapper
 * identity must outlive the entity it wraps.
 */
public final class PlatformPlayer {

    /**
     * Volatile because the integrated server writes it from the server thread (respawn) while the
     * client thread can read player state during world open/close — the same thread split that made
     * {@link com.gmail.nossr50.util.player.UserManager}'s registry a {@code ConcurrentHashMap}.
     */
    private volatile ServerPlayer handle;

    public PlatformPlayer(@NotNull ServerPlayer handle) {
        this.handle = handle;
    }

    /** The wrapped vanilla player. Use when the mimicked surface is insufficient. */
    public @NotNull ServerPlayer unwrap() {
        return handle;
    }

    /**
     * Point this wrapper at the player's replacement entity after a respawn.
     *
     * <p>Vanilla does not reuse the {@link ServerPlayerEntity} across a respawn:
     * {@code PlayerManager#respawnPlayer} calls {@code ServerWorld.removePlayer(old, reason)} and
     * then constructs a brand-new one (bytecode-verified against 1.21.11). Both the death path and
     * the "returned from the End" path route through it, so a wrapper bound once at login goes
     * stale on the first death <i>or</i> the first End exit, and every MC-typed call through it
     * (sounds, action-bar/chat notifications, main-hand reads, the Super/Giga Breaker dig-boost
     * sweep) would silently target a removed entity.
     *
     * <p>Rebinding in place — rather than rebuilding the {@code McMMOPlayer} around a fresh wrapper
     * — is deliberate: scheduled tasks such as
     * {@link com.gmail.nossr50.runnables.skills.AbilityCooldownTask} and
     * {@code AbilityDisableTask} capture this object directly, and they must keep working across a
     * death that happens mid-ability.
     *
     * <p>Driven by {@code PlayerSessionListener} on Fabric's {@code ServerPlayerEvents.AFTER_RESPAWN}.
     *
     * @param replacement the freshly constructed entity for the same player
     */
    public void rebind(@NotNull ServerPlayer replacement) {
        if (!replacement.getUUID().equals(handle.getUUID())) {
            // Never swap one player's handle for another's; a mis-wired caller would silently
            // redirect every skill side effect onto the wrong player.
            McMMOMod.LOGGER.error(
                    "Refusing to rebind mcMMO player handle for {} ({}) to a different player {} ({}).",
                    getName(), handle.getUUID(), replacement.getName().getString(),
                    replacement.getUUID());
            return;
        }
        this.handle = replacement;
    }

    // --- Identity -----------------------------------------------------------

    /** Player name (Bukkit {@code getName()}). {@link ServerPlayerEntity#getName()} returns
     *  {@link Text}, so this flattens it to a plain string. */
    public @NotNull String getName() {
        return handle.getName().getString();
    }

    public @NotNull UUID getUniqueId() {
        return handle.getUUID();
    }

    // --- World / position ---------------------------------------------------

    public @NotNull ServerLevel getWorld() {
        // getEntityWorld() replaced Bukkit getWorld(); for a ServerPlayerEntity it is a ServerWorld.
        return (ServerLevel) handle.level();
    }

    public @NotNull BlockPos getBlockPos() {
        return handle.blockPosition();
    }

    public @NotNull Vec3 getPos() {
        return handle.position();
    }

    // --- Vitals -------------------------------------------------------------

    public float getHealth() {
        return handle.getHealth();
    }

    public float getMaxHealth() {
        return handle.getMaxHealth();
    }

    /** Bukkit {@code isValid()}/{@code isOnline()} collapse to alive-and-in-world here. */
    public boolean isAlive() {
        return handle.isAlive();
    }

    // --- Mode / movement state ---------------------------------------------

    public @NotNull GameType getGameMode() {
        return handle.gameMode.getGameModeForPlayer();
    }

    public boolean isCreative() {
        return handle.isCreative();
    }

    public boolean isSpectator() {
        return handle.isSpectator();
    }

    public boolean isSneaking() {
        return handle.isShiftKeyDown();
    }

    /**
     * Bukkit {@code Player#isBlocking()}: whether the player is actively raising a shield. Maps to
     * vanilla {@link net.minecraft.world.entity.LivingEntity#isBlocking()}. Consumed by the Agility
     * Dodge gate, which suppresses a dodge while the player is blocking.
     */
    public boolean isBlocking() {
        return handle.isBlocking();
    }

    // --- Messaging (Text = locked target type) ------------------------------

    /**
     * The language this player reads mcMMO in (TODO.md §93): the language their client reports, live (the client
     * re-sends it whenever the player changes it), unless {@code config.yml}'s {@code General.Locale} forces one.
     */
    public @NotNull McLocale locale() {
        return localeOf(handle);
    }

    /** The language a command's replies are in: its player's, or the console's ({@link #localeOf(ServerPlayer)}). */
    public static @NotNull McLocale localeOf(@NotNull CommandSourceStack source) {
        return localeOf(source.getPlayer());
    }

    /** {@link #locale()} for a command source's player; English for the console ({@code null}). */
    public static @NotNull McLocale localeOf(@Nullable ServerPlayer player) {
        final GeneralConfig config = McMMOMod.getGeneralConfig();
        final String setting = config == null ? McLocale.AUTO : config.getLocaleSetting();
        if (player == null) {
            return McLocale.AUTO.equals(setting) ? McLocale.ENGLISH : McLocale.of(setting);
        }
        final ClientInformation information = player.clientInformation();
        return McLocale.resolve(information == null ? null : information.language(), setting);
    }

    /**
     * Chat message (Bukkit {@code sendMessage}).
     *
     * <p>Takes mcMMO's own message representation — a legacy section-code ({@code §}) string — and
     * renders it to vanilla {@link Text} here. That direction is deliberate (Phase 2): the
     * section-code string is what every locale file, renderer and skill manager actually produces,
     * so {@link Text} is a <em>presentation</em> detail belonging on the Minecraft side of the
     * boundary. Keeping the conversion here is what lets {@code NotificationManager} and the 29
     * stats renderers stay Minecraft-free and band-independent.
     */
    public void sendMessage(@NotNull String message) {
        handle.sendSystemMessage(TextUtils.toText(message));
    }

    /** Action-bar / overlay message (Bukkit {@code sendActionBar}). See {@link #sendMessage}. */
    public void sendActionBar(@NotNull String message) {
        handle.sendSystemMessage(TextUtils.toText(message), true);
    }

    // --- Sound (Bukkit Player#playSound / World#playSound) -------------------

    /**
     * Plays a sound at this player's position. Replaces Bukkit's
     * {@code Player#playSound(Location, Sound, SoundCategory, volume, pitch)} and
     * {@code World#playSound(...)}; in singleplayer the "only this player hears it" vs. "everyone
     * nearby hears it" distinction collapses (one listener), so both route here — spatialized at the
     * player via {@link ServerWorld#playSound}. The {@code soundRegistryId} is a namespaced sound id
     * (e.g. {@code minecraft:block.anvil.place}, from {@link com.gmail.nossr50.util.sounds.SoundType});
     * an unknown id is logged and skipped rather than thrown, so a bad custom id never breaks gameplay.
     *
     * @param soundRegistryId namespaced vanilla sound id
     * @param category volume-slider category the sound obeys
     * @param volume final volume (already master-scaled by the caller)
     * @param pitch final pitch
     */
    public void playSound(@NotNull String soundRegistryId, @NotNull PlatformSoundCategory category,
            float volume, float pitch) {
        Identifier id = Identifier.tryParse(soundRegistryId);
        if (id == null || !BuiltInRegistries.SOUND_EVENT.containsKey(id)) {
            McMMOMod.LOGGER.warn("No vanilla sound for id '{}'", soundRegistryId);
            return;
        }
        SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.getValue(id);
        Vec3 pos = getPos();
        // except = null → all players in range hear it (the one player, in singleplayer).
        getWorld().playSound(null, pos.x, pos.y, pos.z, soundEvent, toVanilla(category), volume,
                pitch);
    }

    /**
     * Maps mcMMO's platform-neutral {@link PlatformSoundCategory} onto the vanilla enum. This is the
     * <em>only</em> place the two schemes meet, which is what keeps {@code SoundManager} and its
     * callers free of {@code net.minecraft}.
     *
     * <p>Deliberately a <b>total switch with no {@code default} arm</b>: if a future Minecraft band
     * renames or drops a category, this fails to compile here in {@code platform/} — the tree that is
     * allowed to diverge per band — instead of silently falling back to {@code MASTER} and shipping
     * every mcMMO sound on the wrong volume slider.
     */
    @VisibleForTesting
    static @NotNull SoundSource toVanilla(@NotNull PlatformSoundCategory category) {
        return switch (category) {
            case MASTER -> SoundSource.MASTER;
            case MUSIC -> SoundSource.MUSIC;
            case RECORDS -> SoundSource.RECORDS;
            case WEATHER -> SoundSource.WEATHER;
            case BLOCKS -> SoundSource.BLOCKS;
            case HOSTILE -> SoundSource.HOSTILE;
            case NEUTRAL -> SoundSource.NEUTRAL;
            case PLAYERS -> SoundSource.PLAYERS;
            case AMBIENT -> SoundSource.AMBIENT;
            case VOICE -> SoundSource.VOICE;
            case UI -> SoundSource.UI;
        };
    }

    // --- Milestone advancements (Advancement Plaques support) ----------------

    /** Criterion name shared by every {@code mcmmo:milestone/…} advancement (see the bundled JSON). */
    private static final String MILESTONE_CRITERION = "milestone";

    /**
     * Grants the milestone advancement at {@code mcmmo:milestone/<path>} to this player, which makes
     * the vanilla advancement toast fire — and, if the client has the optional <em>Advancement
     * Plaques</em> mod, renders it as a plaque instead. mcMMO carries no dependency on that mod; this
     * is the whole of the "support" (Advancement Plaques exposes no API — it re-skins vanilla toasts).
     *
     * <p>When {@code repeatable}, the advancement's criterion is revoked first so the re-grant re-pops
     * the toast/plaque (round-level and rank milestones recur); otherwise it is granted once and stays
     * earned. Safe to call outside a world session (no server ⇒ no-op) and for an unknown id (logged
     * and skipped) — a milestone can never break gameplay.
     *
     * @param path advancement id path under {@code mcmmo:milestone/} (e.g. {@code level/mining})
     * @param repeatable re-pop the toast on recurrence via revoke+grant, rather than granting once
     */
    public void grantMilestoneAdvancement(@NotNull String path, boolean repeatable) {
        final MinecraftServer server = McMMOMod.getServer();
        if (server == null) {
            return; // No integrated server (unit tests / between world sessions).
        }
        final Identifier id = Identifier.fromNamespaceAndPath("mcmmo", "milestone/" + path);
        final AdvancementHolder entry = server.getAdvancements().get(id);
        if (entry == null) {
            McMMOMod.LOGGER.warn("Milestone advancement '{}' is not loaded; skipping plaque.", id);
            return;
        }
        final PlayerAdvancements tracker = handle.getAdvancements();
        if (repeatable) {
            // Clear the completion so the re-grant re-shows the toast/plaque.
            tracker.revoke(entry, MILESTONE_CRITERION);
        }
        tracker.award(entry, MILESTONE_CRITERION);
    }

    // --- Held items ---------------------------------------------------------

    /**
     * The stack in the main hand (Bukkit {@code getInventory().getItemInMainHand()}). Consumed by
     * the super-ability activation trigger and tool-type detection ({@link
     * com.gmail.nossr50.datatypes.skills.ToolType#inHand}). Returns an empty {@link ItemStack} (never
     * null) when the hand is empty, matching vanilla {@link net.minecraft.world.entity.LivingEntity#getMainHandStack()}.
     */
    public @NotNull ItemStack getMainHandStack() {
        return handle.getMainHandItem();
    }

    /** The stack in the off hand (Bukkit {@code getInventory().getItemInOffHand()}); empty when none. */
    public @NotNull ItemStack getOffHandStack() {
        return handle.getOffhandItem();
    }

    // --- Agility fall/roll support (K2) ----------------------------------

    /**
     * Whether either hand holds an Ender Pearl. Consumed by the Agility exploit check (throwing
     * pearls to trigger fall damage is a known XP-farm). Bukkit
     * {@code ItemUtils.hasItemInEitherHand(player, Material.ENDER_PEARL)}.
     */
    public boolean hasEnderPearlInEitherHand() {
        return handle.getMainHandItem().is(Items.ENDER_PEARL)
                || handle.getOffhandItem().is(Items.ENDER_PEARL);
    }

    /**
     * Whether the player is riding an entity (Bukkit {@code Player#isInsideVehicle()} →
     * {@link net.minecraft.world.entity.Entity#hasVehicle()}). Consumed by the Agility exploit check
     * (fall damage while mounted is disallowed for XP).
     */
    public boolean isInsideVehicle() {
        return handle.isPassenger();
    }

    /**
     * Whether the player's boots (any equipped armor, since Feather Falling only rolls on boots) carry
     * the Feather Falling enchantment. Consumed by the Roll XP calculation, which boosts fall XP for
     * players who invested in fall-damage gear. Resolves the enchantment from the world's dynamic
     * registry; if the enchantment registry is somehow absent the check degrades to {@code false}.
     */
    public boolean hasFeatherFallingBoots() {
        Holder<Enchantment> featherFalling = getWorld().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FEATHER_FALLING);
        return EnchantmentHelper.getEnchantmentLevel(featherFalling, handle) > 0;
    }

    /**
     * The packed key ({@link BlockPos#asLong()}) of the block the player is standing in, used by the
     * Agility fall-location history to throttle repeat XP farming on the same block.
     */
    public long getFeetBlockKey() {
        return handle.blockPosition().asLong();
    }

    // --- Super-ability activation support (K6) ------------------------------

    /**
     * Whether the stack currently in the main hand matches {@code toolType} (Bukkit
     * {@code ToolType#inHand(getInventory().getItemInMainHand())}). Keeps the MC-typed
     * {@link ItemStack} inspection in the platform layer so the MC-free super-ability activation
     * trigger on {@link com.gmail.nossr50.datatypes.player.McMMOPlayer} can gate on a pure
     * {@link ToolType}.
     */
    public boolean isHoldingTool(@NotNull ToolType toolType) {
        return ItemUtils.isToolInHand(toolType, handle.getMainHandItem());
    }

    /**
     * Whether the main-hand stack is the given vanilla item, named Bukkit-style or as a namespaced
     * id (Bukkit {@code getInventory().getItemInMainHand().getType() == <material>}). Resolves the
     * name through {@link Materials}, so an unknown name is simply "not held" rather than a crash —
     * used for config-named items such as the Blast Mining detonator.
     */
    public boolean isHoldingItem(@NotNull String itemName) {
        final ItemStack held = handle.getMainHandItem();
        return Materials.item(itemName).map(item -> held.getItem() == item).orElse(false);
    }

    /**
     * Whether the main-hand stack counts as "unarmed" for the Unarmed skill (Bukkit
     * {@code ItemUtils.isUnarmed(player.getInventory().getItemInMainHand())}) — an empty hand, or
     * any non-tool item when the {@code Unarmed_Items_As_Unarmed} config is on.
     *
     * <p>Lives here rather than being split onto the caller because the caller
     * ({@code UnarmedManager#canDeflect}) holds no {@link ItemStack} of its own — the same reason
     * {@code MiningManager#canDetonate} kept its held-item half via {@link #isHoldingItem}. That
     * keeps the whole gate MC-free and mockable. (A platform adapter calling an mcMMO util is the
     * established shape — see {@link #isHoldingTool} and {@link #isLookingAtTree}.)
     */
    public boolean isUnarmed() {
        return ItemUtils.isUnarmed(handle.getMainHandItem());
    }

    /**
     * Whether the player is currently looking at a tree block within reach (Bukkit
     * {@code BlockUtils.isPartOfTree(player.getTargetBlock(null, 100))}). Used by the shared-axe
     * "tool ready" messaging ({@code McMMOPlayer#processAxeToolMessages}) to decide whether a raised
     * axe is readying Tree Feller vs Skull Splitter. Ray-casts 100 blocks along the player's look
     * vector; a miss (air / fluid / entity) or a non-tree block yields {@code false}.
     */
    public boolean isLookingAtTree() {
        HitResult hit = handle.pick(100.0D, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        return BlockUtils.isPartOfTree(getWorld().getBlockState(pos));
    }

    // --- Super/Giga Breaker dig-speed boost (K3 enchant-write / K4) ----------

    // --- Status effects (Bukkit addPotionEffect) ----------------------------

    /**
     * Give the player the Speed effect for {@code durationTicks} at the given {@code amplifier}.
     * Ports Bukkit {@code addPotionEffect(SPEED.createEffect(duration, amplifier))} — Spears
     * Momentum. The sibling call on the <em>target</em> side is
     * {@link PlatformLivingEntity#applySlowness} (Maces Cripple).
     *
     * <p>Legacy wrapped this in its own {@code canMomentumBeApplied} comparison against any Speed the
     * player already had. That check is vanilla's: {@code addStatusEffect} defers to
     * {@code StatusEffectInstance#upgrade}, which accepts the new effect only when it is stronger, or
     * equally strong and longer (bytecode-verified). Delegating means a spear hit can never downgrade
     * a Speed II potion to a shorter Momentum, and the boolean says whether anything actually
     * happened — so the caller can keep the "MOMENTUM ACTIVATED!" message honest.
     *
     * @param durationTicks effect duration in ticks
     * @param amplifier     effect level, zero-based (Bukkit's amplifier, so {@code 1} is Speed II)
     * @return {@code true} if the effect was applied or upgraded an existing one
     */
    public boolean applySpeed(int durationTicks, int amplifier) {
        return handle.addEffect(new MobEffectInstance(MobEffects.SPEED, durationTicks,
                amplifier));
    }

    /**
     * Config-string key under {@code minecraft:custom_data} that stashes the tool's pre-boost
     * Efficiency level, mirroring the legacy {@code NSK_SUPER_ABILITY_BOOSTED_ITEM} persistent-data key.
     * Its presence marks a stack as super-ability boosted; its value restores the original level when
     * the boost is removed.
     */
    private static final String SUPER_ABILITY_BOOST_KEY = "mcmmo:super_ability_boosted";

    /**
     * Apply the Super/Giga Breaker dig-speed boost to the main-hand tool (legacy
     * {@code SkillUtils.handleAbilitySpeedIncrease} enchant-buff path, the default with the bundled
     * {@code hidden.yml}). No-op unless the main hand is a pickaxe or shovel. Bumps the tool's
     * Efficiency by {@code enchantBuff} levels and stashes the pre-boost level in a
     * {@code custom_data} marker so {@link #removeSuperAbilityBoostFromMainHand()} /
     * {@link #removeSuperAbilityBoostsFromInventory()} can restore it exactly when the ability ends.
     *
     * @param enchantBuff the number of Efficiency levels to add (advanced.yml {@code EnchantBuff})
     */
    public void applySuperAbilityDigBoost(int enchantBuff) {
        final ItemStack stack = handle.getMainHandItem();
        if (!canBeDigBoosted(stack)) {
            return;
        }
        final Holder<Enchantment> efficiency = efficiencyEntry();
        final int originalDigSpeed = EnchantmentHelper.getItemEnchantmentLevel(efficiency, stack);
        EnchantmentHelper.updateEnchantments(stack, builder -> builder.set(efficiency,
                originalDigSpeed + enchantBuff));
        CustomData.update(DataComponents.CUSTOM_DATA, stack,
                nbt -> nbt.putInt(SUPER_ABILITY_BOOST_KEY, originalDigSpeed));
    }

    /**
     * Remove the dig-speed boost from the main-hand tool (legacy {@code SkillUtils.removeAbilityBuff}
     * on the held item). Called before (re)activating so a stale boost can't stack its Efficiency.
     */
    public void removeSuperAbilityBoostFromMainHand() {
        removeSuperAbilityBoostFromStack(handle.getMainHandItem());
    }

    /**
     * Remove the dig-speed boost from every stack in the player's inventory (legacy
     * {@code SkillUtils.removeAbilityBoostsFromInventory}). Run when Super/Giga Breaker ends so a
     * boosted tool that was moved out of the main hand is still cleaned up.
     */
    public void removeSuperAbilityBoostsFromInventory() {
        final Inventory inventory = handle.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            removeSuperAbilityBoostFromStack(inventory.getItem(slot));
        }
    }

    /**
     * Remove the dig-speed boost from a stack the caller already holds, rather than re-reading it
     * from the main hand (legacy {@code SkillUtils.removeAbilityBuff(ItemStack)}). Used by the repair
     * anvil, which must strip a live Super/Giga Breaker Efficiency buff before repairing the tool —
     * otherwise the temporary buff is what the repair preserves and it becomes permanent.
     *
     * @param stack the stack to clean up; a no-op unless it is a boosted pickaxe/shovel
     */
    public void removeSuperAbilityBoost(@NotNull ItemStack stack) {
        removeSuperAbilityBoostFromStack(stack);
    }

    /**
     * Undo the boost on one stack: only touches boosted pickaxes/shovels. Restores the stashed
     * original Efficiency level (or strips Efficiency entirely if the tool had none pre-boost) and
     * clears the marker. Mirrors legacy {@code ItemMetadataUtils.removeBonusDigSpeedOnSuperAbilityTool}.
     */
    private void removeSuperAbilityBoostFromStack(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !canBeDigBoosted(stack)) {
            return;
        }
        final CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return;
        }
        final CompoundTag nbt = customData.copyTag();
        if (!nbt.contains(SUPER_ABILITY_BOOST_KEY)) {
            return; // not a boosted stack.
        }
        final int originalDigSpeed = nbt.getIntOr(SUPER_ABILITY_BOOST_KEY, 0);
        final Holder<Enchantment> efficiency = efficiencyEntry();
        if (originalDigSpeed > 0) {
            EnchantmentHelper.updateEnchantments(stack, builder -> builder.set(efficiency, originalDigSpeed));
        } else {
            EnchantmentHelper.updateEnchantments(stack,
                    builder -> builder.removeIf(entry -> entry.is(Enchantments.EFFICIENCY)));
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack,
                marker -> marker.remove(SUPER_ABILITY_BOOST_KEY));
    }

    /** Legacy {@code ItemUtils.canBeSuperAbilityDigBoosted}: only pickaxes and shovels dig-boost. */
    private static boolean canBeDigBoosted(@NotNull ItemStack stack) {
        return ItemUtils.isPickaxe(stack) || ItemUtils.isShovel(stack);
    }

    /** Resolve the {@code Efficiency} enchantment entry from the world's dynamic registry. */
    private @NotNull Holder<Enchantment> efficiencyEntry() {
        return getWorld().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY);
    }

    // --- Stopgap raw accessors (pending dedicated adapters) ------------------

    /** Stopgap: raw vanilla inventory until the ItemStack adapter lands. */
    public @NotNull Inventory getInventory() {
        return handle.getInventory();
    }
}
