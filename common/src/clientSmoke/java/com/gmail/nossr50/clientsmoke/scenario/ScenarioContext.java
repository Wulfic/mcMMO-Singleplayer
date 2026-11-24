package com.gmail.nossr50.clientsmoke.scenario;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.datatypes.skills.subskills.taming.PetCombatMode;
import com.gmail.nossr50.clientsmoke.scenario.mixin.ServerGamePacketListenerProbeAccessor;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillTools;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What one scenario's steps share: the client, its integrated server, the joined player, the scenario's arena, and
 * values a step remembers for a later one. Each method says which thread it belongs to; the server-thread ones read
 * and write mcMMO where mcMMO does (TODO.md §87.A M4).
 *
 * <p>The arena is a column of the flat world 16 blocks from every other scenario's: the player stands on
 * {@link #origin()} facing +x, and a scenario places what it breaks at {@code at(2, 0, z)}, inside survival reach.
 */
public final class ScenarioContext {

    /** The recorder key {@code BlockDropsProbeMixin} counts: one per bonus drop round mcMMO asks for. */
    public static final String BONUS_ROUNDS = "blockDrops.bonusRounds";

    private final Minecraft minecraft;
    private final IntegratedServer server;
    private final UUID playerId;
    private final BlockPos origin;
    private final ToIntFunction<String> forwards;
    private final Map<String, Object> memory = new ConcurrentHashMap<>();
    private final List<String> notes = new CopyOnWriteArrayList<>();

    ScenarioContext(Minecraft minecraft, IntegratedServer server, UUID playerId, BlockPos origin,
            ToIntFunction<String> forwards) {
        this.minecraft = minecraft;
        this.server = server;
        this.playerId = playerId;
        this.origin = origin;
        this.forwards = forwards;
    }

    public Minecraft minecraft() {
        return minecraft;
    }

    public IntegratedServer server() {
        return server;
    }

    /** Where the player stands. */
    public BlockPos origin() {
        return origin;
    }

    public BlockPos at(int dx, int dy, int dz) {
        return origin.offset(dx, dy, dz);
    }

    /** Any thread: how many times a LoaderEvents forward has reached mcMMO in this JVM (the probe's recorder). */
    public int forwards(String name) {
        return forwards.applyAsInt(name);
    }

    public void remember(String key, Object value) {
        memory.put(key, value);
    }

    public <T> T recall(String key, Class<T> type) {
        final Object value = memory.get(key);
        if (value == null) {
            throw new IllegalStateException("the scenario never remembered '" + key + "' (a step order bug)");
        }
        return type.cast(value);
    }

    /** Any thread: a line for this scenario's verdict (what a sweep covered, what it skipped and why). */
    public void note(String line) {
        notes.add(line);
    }

    List<String> notes() {
        return List.copyOf(notes);
    }

    public int recallInt(String key) {
        return recall(key, Integer.class);
    }

    public float recallFloat(String key) {
        return recall(key, Float.class);
    }

    // --- server thread ---------------------------------------------------------------------------------------------

    public ServerPlayer player() {
        final ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        Verdict.require(player != null, "the joined player is no longer on the world's server");
        return player;
    }

    public McMMOPlayer mmo() {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(playerId);
        Verdict.require(mmoPlayer != null, "mcMMO no longer tracks the joined player");
        return mmoPlayer;
    }

    public PlayerProfile profile() {
        return mmo().getProfile();
    }

    public ServerLevel level() {
        return player().level();
    }

    public float xp(PrimarySkillType skill) {
        return profile().getSkillXpLevelRaw(skill);
    }

    public int skillLevel(PrimarySkillType skill) {
        return profile().getSkillLevel(skill);
    }

    /** Sets {@code skill} to {@code level} with no XP into the next one. */
    public void setLevel(PrimarySkillType skill, int level) {
        profile().modifySkill(skill, level);
    }

    public void holdInMainHand(ItemStack stack) {
        final Inventory inventory = player().getInventory();
        inventory.setItem(inventory.getSelectedSlot(), stack);
    }

    public ItemStack mainHand() {
        return player().getMainHandItem();
    }

    public void place(BlockPos pos, BlockState state) {
        level().setBlockAndUpdate(pos, state);
        Verdict.require(level().getBlockState(pos).equals(state), "could not place " + state + " at " + pos);
    }

    /** {@code item} on the ground within {@code radius} of {@code center}, plus in the player's inventory. */
    public int countItems(Item item, BlockPos center, double radius) {
        int count = 0;
        for (ItemEntity entity : level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(center), Vec3.atCenterOf(center)).inflate(radius))) {
            if (entity.getItem().is(item)) {
                count += entity.getItem().getCount();
            }
        }
        final Inventory inventory = player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Every non-child skill's raw XP and level, to name what moved when only one skill should have. */
    public Map<PrimarySkillType, String> skillSnapshot() {
        final Map<PrimarySkillType, String> snapshot = new EnumMap<>(PrimarySkillType.class);
        for (PrimarySkillType skill : SkillTools.NON_CHILD_SKILLS) {
            snapshot.put(skill, skillLevel(skill) + ":" + xp(skill));
        }
        return snapshot;
    }

    /** The skills whose level or XP differs from {@code before}, as {@code SKILL a -> b}. */
    public List<String> movedSince(Map<PrimarySkillType, String> before) {
        final List<String> moved = new ArrayList<>();
        skillSnapshot().forEach((skill, now) -> {
            if (!now.equals(before.get(skill))) {
                moved.add(skill + " " + before.get(skill) + " -> " + now);
            }
        });
        return moved;
    }

    /**
     * Between sweep items: no dropped item or hostile mob near {@code center} (a slime is an Enemy, not a Monster), and
     * nothing in the inventory but the main-hand tool, so the next item's drops are counted from zero.
     */
    public void clearAround(BlockPos center, double radius) {
        final AABB box = new AABB(Vec3.atCenterOf(center), Vec3.atCenterOf(center)).inflate(radius);
        for (ItemEntity entity : level().getEntitiesOfClass(ItemEntity.class, box)) {
            entity.discard();
        }
        for (Entity enemy : level().getEntitiesOfClass(Entity.class, box, entity -> entity instanceof Enemy)) {
            enemy.discard();
        }
        final Inventory inventory = player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (slot != inventory.getSelectedSlot()) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    /**
     * Vanilla's own drop for {@code state} at {@code pos} with the main-hand tool, {@code samples} times: per item, the
     * fewest and most it dropped. The baseline a bonus drop is counted against, measured here rather than written
     * down, so a block whose drop is random (redstone, lapis, glowstone) is judged by its real range.
     */
    public Map<Item, int[]> sampleVanillaDrops(BlockState state, BlockPos pos, int samples) {
        final Map<Item, int[]> range = new HashMap<>();
        for (int i = 0; i < samples; i++) {
            final Map<Item, Integer> once = new HashMap<>();
            for (ItemStack stack : Block.getDrops(state, level(), pos, null, player(), mainHand())) {
                once.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
            for (Item item : once.keySet()) {
                range.putIfAbsent(item, new int[] {Integer.MAX_VALUE, 0});
            }
            for (Map.Entry<Item, int[]> entry : range.entrySet()) {
                final int count = once.getOrDefault(entry.getKey(), 0);
                entry.getValue()[0] = Math.min(entry.getValue()[0], count);
                entry.getValue()[1] = Math.max(entry.getValue()[1], count);
            }
        }
        return range;
    }

    /** A netherite pickaxe with Efficiency V: every Mining block breaks with it, the slow ones (obsidian) in seconds. */
    public ItemStack fastNetheritePickaxe() {
        final ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        pickaxe.enchant(level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY), 5);
        return pickaxe;
    }

    /**
     * Before each scenario (TODO.md §87.A decision 6): a survival player with nothing on them, full health and food,
     * every skill at 0, no ability, readied tool or cooldown, the natural roll, standing in this scenario's arena.
     */
    void reset() {
        Rolls.set(Rolls.Mode.NATURAL);
        // A Fishing scenario that ended between pinning the wait and its score (§87.E3a).
        Fishing.pinWait(Fishing.WaitPin.NATURAL);
        // An Alchemy scenario that switched Enabled_for_Hoppers off and ended before switching it back (§87.C6c-2).
        Brews.restoreHopperOption();
        // A stand an Alchemy scenario left loaded brews once its owner reaches its tier in a later one (§87.C6c-2).
        Brews.emptyPlaced(this);
        // An ability scenario's in-memory config.yml change (§87.D1), and its /mcability.
        ConfigOverrides.restoreAll();
        // A locale scenario's client language (§93 L1): every later scenario expects the run's own.
        ClientLanguage.restore(this);
        // A glide or swim scenario froze travel XP to hold its level still (§87.E5a).
        TravelXp.freeze(false);
        // A Call of the Wild scenario's summons, and their despawn tasks, which would fire into a later scenario (§87.E6b).
        McMMOMod.getTransientEntityTracker().cleanupPlayer(player().getUUID());
        // A pet scenario's stance (§92 M2): an aggressive pack left over would pick fights in every later arena.
        TamingPetScenarios.setStance(this, PetCombatMode.PASSIVE);
        final ServerPlayer player = player();
        // 🔴 A superflat world sits at y = -60, where slimes spawn in slime chunks whatever the spawn rules say once one
        // is there, and a slime killed the player mid-sweep on two cells (measured, §87.B). PEACEFUL removes every
        // hostile; a scenario that needs one (combat, 87.C) raises the difficulty for itself.
        server.setDifficulty(Difficulty.PEACEFUL, true);
        // Vanilla's default, back on: a fall scenario turns it off so the health it reads is the damage (§87.C7).
        server.getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, true, server);
        Verdict.require(player.isAlive(), "the player is dead (" + (player.getLastDamageSource() == null ? "no damage "
                + "source" : player.getLastDamageSource().getLocalizedDeathMessage(player).getString()) + ")");
        player.setGameMode(GameType.SURVIVAL);
        // Asserted, not assumed (§87.B revised, point 1): mcMMO refuses every XP gain in creative (§87.A M3).
        Verdict.require(player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "the server did not put the "
                + "player in SURVIVAL (" + player.gameMode.getGameModeForPlayer() + ")");
        // A Solar Wings round flies the player with the survival fly ability (§87.E5a), and setGameMode(SURVIVAL) on a
        // survival player changes nothing, so a round that ended mid-flight is landed here.
        if (player.getAbilities().mayfly || player.getAbilities().flying) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        // A kitchen scenario leaves its furnace or crafting menu open (§87.C6b call 6): the cursor and the 2x2 grid are
        // emptied first, so closing drops nothing into the next arena, and the menu closes on both sides.
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.getInputGridSlots().forEach(slot -> slot.set(ItemStack.EMPTY));
        if (player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        player.getInventory().clearContent();
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0F);
        final McMMOPlayer mmoPlayer = mmo();
        for (PrimarySkillType skill : SkillTools.NON_CHILD_SKILLS) {
            mmoPlayer.getProfile().modifySkill(skill, 0);
        }
        mmoPlayer.resetAbilityMode();
        for (ToolType tool : ToolType.values()) {
            mmoPlayer.setToolPreparationMode(tool, false);
        }
        mmoPlayer.resetCooldowns();
        if (!mmoPlayer.getAbilityUse()) {
            mmoPlayer.toggleAbilityUse();
        }
        // Facing +x, where the arena's blocks go. The client confirms the move before any packet is sent.
        player.connection.teleport(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 0.5D, -90.0F, 0.0F);
    }

    /** Client thread: the client itself plays in SURVIVAL (the server's game-mode change reached it). */
    boolean clientInSurvival() {
        return minecraft.gameMode != null && minecraft.gameMode.getPlayerMode() == GameType.SURVIVAL;
    }

    /**
     * Server thread: the server holds no unconfirmed teleport for the player (TODO.md §92 M1), so the client has
     * applied the last one, rotation included. {@link #clientAtOrigin} alone cannot say that when the teleport was to
     * where the player already stood: it holds at once, the client aims, and the late teleport packet then resets the
     * pitch to 0 (a Brood egg thrown flat landed 14 blocks out, past the count radius, in two whole-registry runs).
     */
    boolean teleportConfirmed() {
        return ((ServerGamePacketListenerProbeAccessor) player().connection).mcmmoScenario$awaitingPosition() == null;
    }

    /** Client thread: the client has applied the arena teleport. */
    boolean clientAtOrigin() {
        return minecraft.player != null
                && minecraft.player.position().distanceToSqr(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 0.5D)
                < 0.01D;
    }
}
