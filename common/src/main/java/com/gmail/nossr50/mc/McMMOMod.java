package com.gmail.nossr50.mc;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.compat.CompatTable;
import com.gmail.nossr50.config.compat.GearDefaults;
import com.gmail.nossr50.config.compat.TagDefaults;
import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.config.treasure.FishingTreasureConfig;
import com.gmail.nossr50.config.treasure.TreasureConfig;
import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.config.SoundConfig;
import com.gmail.nossr50.mc.commands.McMMOCommands;
import com.gmail.nossr50.mc.compat.CompatLoader;
import com.gmail.nossr50.mc.compat.GearScan;
import com.gmail.nossr50.mc.compat.PickaxeMineableTagScan;
import com.gmail.nossr50.mc.compat.TagDefaultsScan;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.database.FlatFileProfileStore;
import com.gmail.nossr50.config.DataFormatFence;
import com.gmail.nossr50.database.PlacedBlockStore;
import com.gmail.nossr50.database.ProfileStore;
import com.gmail.nossr50.event.EventBus;
import com.gmail.nossr50.event.SimpleEventBus;
import com.gmail.nossr50.mc.listeners.AlchemyListener;
import com.gmail.nossr50.mc.listeners.BlockBreakListener;
import com.gmail.nossr50.mc.listeners.EntityDamageListener;
import com.gmail.nossr50.mc.listeners.HunterListener;
import com.gmail.nossr50.mc.listeners.PetCombatModeListener;
import com.gmail.nossr50.mc.listeners.PlayerMovementTracker;
import com.gmail.nossr50.mc.listeners.ProjectileListener;
import com.gmail.nossr50.mc.listeners.RepairSalvageListener;
import com.gmail.nossr50.mc.listeners.SecondWindListener;
import com.gmail.nossr50.mc.listeners.HerdsmansCallListener;
import com.gmail.nossr50.mc.listeners.SmokeBombListener;
import com.gmail.nossr50.mc.listeners.CookingListener;
import com.gmail.nossr50.mc.listeners.SmeltingListener;
import com.gmail.nossr50.mc.listeners.SuperAbilityListener;
import com.gmail.nossr50.platform.MetadataStore;
import com.gmail.nossr50.platform.scheduler.TickScheduler;
import com.gmail.nossr50.skills.repair.repairables.RepairableManager;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableManager;
import com.gmail.nossr50.skills.taming.CallOfTheWild;
import com.gmail.nossr50.runnables.SaveTimerTask;
import com.gmail.nossr50.runnables.player.ClearRegisteredXPGainTask;
import com.gmail.nossr50.runnables.player.XpChatFlushTask;
import com.gmail.nossr50.util.experience.FormulaManager;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.PickaxeMineableTag;
import com.gmail.nossr50.util.PlacedBlockTracker;
import com.gmail.nossr50.util.TransientEntityTracker;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillAvailability;
import com.gmail.nossr50.util.skills.SkillTools;
import com.gmail.nossr50.loader.Loader;
import com.gmail.nossr50.loader.LoaderEvents;
import java.nio.file.Path;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common (client + server) core of mcMMO, started by each loader's entrypoint through
 * {@link #init}.
 *
 * <p>Replaces the legacy {@code com.gmail.nossr50.mcMMO} {@code JavaPlugin} and doubles
 * as the central service locator that the legacy code reached through the {@code mcMMO.p}
 * singleton. Keeping a single holder here lets the ~279 Bukkit-coupled files port
 * mechanically ({@code mcMMO.getX()} -> {@code McMMOMod.getX()}) instead of being rewired.
 *
 * <p>Lifecycle mapping (see CONVERSION_TODO.md Phase 1):
 * <ul>
 *   <li>{@code JavaPlugin#onEnable}  -> {@link LoaderEvents#onServerStarting}
 *       ({@link #onServerStarting}) plus one-time {@link #init} registration.</li>
 *   <li>{@code JavaPlugin#onDisable} -> {@link LoaderEvents#onServerStopping}
 *       ({@link #onServerStopping}).</li>
 * </ul>
 *
 * <p>In singleplayer the integrated server starts/stops each time a world is opened/closed,
 * so per-world manager init and data save/teardown belong in the lifecycle handlers, not in
 * {@link #init} (which runs once at mod load). Manager wiring is filled in as each
 * subsystem is ported in later phases; the call sites are marked with {@code // PORT:}.
 */
public class McMMOMod {

    public static final String MOD_ID = "mcmmo";
    public static final Logger LOGGER = LoggerFactory.getLogger("mcMMO");

    private static volatile MinecraftServer server;

    /**
     * mcMMO's internal event bus (Phase 3). Replaces Bukkit's event system for mcMMO's own
     * {@code events/*} events. Created once at mod load and lives for the whole JVM: it holds
     * no per-world state, so subscriptions registered by ported subsystems survive across
     * singleplayer world open/close cycles. Emitted events are fired on the server thread.
     */
    private static final EventBus eventBus = new SimpleEventBus();

    /**
     * mcMMO's server-tick scheduler (Phase 11). Replaces the legacy FoliaLib scheduler; every
     * ported {@code runnables/} task is submitted here. Created once at mod load and pumped by
     * {@code ServerTickEvents.END_SERVER_TICK}; its task queue is cleared at each server stop, so
     * one instance safely spans singleplayer world open/close cycles. Holds no per-world state.
     */
    private static final TickScheduler scheduler = new TickScheduler();

    /**
     * Per-player registry of Call-of-the-Wild summons (Taming §C). Created once at mod load and lives
     * for the JVM; it holds only transient in-memory summon handles (cleared per player on logout and
     * per summon on despawn), so one instance safely spans world open/close cycles. Replaces legacy
     * {@code mcMMO.getTransientEntityTracker()}.
     */
    private static final TransientEntityTracker transientEntityTracker = new TransientEntityTracker();

    /**
     * Registry of hand-placed blocks that must not give gathering rewards (the port's replacement for
     * legacy {@code mcMMO.getUserBlockTracker()} — see §A). Created once at mod load; its flags are
     * per-world, so they are loaded from the world save at server start and written back and dropped
     * at world close ({@link #onServerStarting} / {@link #onServerStopping}) via
     * {@link #placedBlockStore}.
     */
    private static final PlacedBlockTracker placedBlockTracker = new PlacedBlockTracker();

    /**
     * Cross-restart persistence for {@link #placedBlockTracker} (legacy's {@code McMMOSimpleRegionFile}
     * shard set, collapsed to one flat file). Bound at server start once the world save path is known
     * and cleared at server stop; {@code null} outside a world session, in which case the flags are
     * session-only — the pre-persistence behaviour.
     */
    private static volatile PlacedBlockStore placedBlockStore;

    /** Ticks in one real-time minute (20 tps × 60 s). Autosave interval is configured in minutes. */
    private static final long TICKS_PER_MINUTE = 20L * 60L;

    /**
     * §81. How often the {@code /mcstats <skill> keep} chat echo is flushed — 100 ticks, five
     * seconds at the server's fixed 20 tps.
     *
     * <p>Deliberately NOT a config knob: it is one number with one sensible value, and a tuning knob
     * nobody asked for is a knob nobody maintains.
     */
    private static final long XP_CHAT_FLUSH_TICKS = 100L;

    /**
     * Skill metadata/relationship registry (subskill↔parent, super-ability↔skill, tool maps,
     * localized name lists). Legacy code reached it via {@code mcMMO.p.getSkillTools()}. It holds
     * no per-world state and only reads the (English) locale bundle, so it is built lazily on
     * first access and lives for the whole JVM.
     */
    private static volatile SkillTools skillTools;

    /**
     * MC-free item/block classification tables (registry-path String membership). Legacy code
     * reached it via {@code mcMMO.getMaterialMapStore()}; it needs no world session (pure hardcoded
     * sets), so it is built lazily on first access and lives for the whole JVM.
     */
    private static volatile MaterialMapStore materialMapStore;

    /**
     * XP-curve engine (level ↔ experience conversions). Legacy code reached it via
     * {@code mcMMO.getFormulaManager()}. Like {@link #skillTools} it holds no per-world state and
     * only reads {@link ExperienceConfig}/{@link GeneralConfig} on demand, so it is built lazily on
     * first access and lives for the whole JVM.
     */
    private static volatile FormulaManager formulaManager;

    /**
     * The loaded config instances. Wired in when the concrete configs are loaded at server start
     * (PORT Phase 8 — {@code onServerStarting}); {@code null} before then. The ported enums/
     * {@link SkillTools} only touch these on in-game code paths, so lazy wiring is safe.
     */
    /**
     * The per-world player-data store (Phase 5). Bound at server start once the world save path is
     * known and cleared at server stop; {@code null} outside a world session (and in unit tests
     * that don't exercise persistence, where {@link com.gmail.nossr50.datatypes.player.PlayerProfile#save}
     * degrades to a no-op). Replaces the legacy {@code DatabaseManager} singleton.
     */
    private static volatile ProfileStore profileStore;
    /** See {@link #getWorldRefusal()}. */
    private static volatile String worldRefusal;

    private static volatile GeneralConfig generalConfig;
    private static volatile ExperienceConfig experienceConfig;
    private static volatile CoreSkillsConfig coreSkillsConfig;
    private static volatile RankConfig rankConfig;
    private static volatile SoundConfig soundConfig;
    private static volatile AdvancedConfig advancedConfig;
    private static volatile TreasureConfig treasureConfig;
    private static volatile FishingTreasureConfig fishingTreasureConfig;
    private static volatile PotionConfig potionConfig;
    private static volatile RepairableManager repairableManager;
    private static volatile SalvageableManager salvageableManager;
    private static volatile CallOfTheWild callOfTheWild;

    /**
     * Register every mcMMO handler, once at mod load. The loader's entrypoint calls this after
     * installing its {@link Loader} implementations.
     *
     * <p>⚠️ <b>The order below is behaviour</b>: handlers of one event run in registration order on
     * every loader, and for the interaction callbacks the first non-{@code PASS} result wins.
     * {@code RegistrationOrderTest} pins it.
     */
    public static void init(LoaderEvents events) {
        LOGGER.info("mcMMO ({}) initializing.", Loader.services().name());

        // TODO.md §90.A (ruling 40): set 1.x data aside BEFORE settings.toml registers, so no loader opens a 1.x file
        // in that folder first. A refusal stops the game here: nothing may read or write that folder.
        fenceConfigRoot(Loader.services().configDir().resolve(MOD_ID));

        // settings.toml (TODO.md 85.R-am) before any listener: the loader must know the config while mods are still
        // being constructed, which is when it loads COMMON configs.
        McMMOSettingsSpec.get().register(Loader.services());

        // Register lifecycle hooks once at mod load. The handlers run every time the
        // (integrated) server starts/stops, which in singleplayer is per world session.
        events.onServerStarting(McMMOMod::onServerStarting);
        events.onServerStopping(McMMOMod::onServerStopping);

        // Phase 11: pump the task scheduler once per server tick. Registered once at mod load; the
        // event only fires while a server is running, and the task queue is scheduled at server
        // start / cleared at server stop, so no tasks run outside a world session.
        events.onEndServerTick(s -> scheduler.tick());

        // Phase 5 / Phase 3: per-player session lifecycle (load-on-join, save-on-quit). Registered
        // once here; the handlers fire per player and read the store bound at server start.
        PlayerSessionListener.register(events);

        // Phase 4: register the Brigadier command tree (/mcmmo, /mcstats, /addlevels, /addxp).
        McMMOCommands.register(events);

        // Phase 3: gameplay XP hook — block-break gathering XP. (Combat XP is paid per hit from the
        // K1 damage seam, so EntityDamageListener + its mixin carry it; there is no kill hook.)
        BlockBreakListener.register(events);
        // K6 (Phase 11): super-ability activation trigger — right-click readies a tool, left-click
        // (block damage) with the prepared tool fires the ability.
        SuperAbilityListener.register(events);
        // K7: Smelting XP — track furnace owners on right-click; the furnace-smelt mixin awards XP.
        SmeltingListener.register(events);
        // Pass 2 (Cooking): track campfire owners on right-click; the campfire mixin awards XP and
        // rolls Master Chef. A campfire is not an AbstractFurnaceBlockEntity, so Smelting's hook
        // above does not see it. The crafting-grid half of Cooking needs no registration — it is
        // driven entirely by CraftingResultSlotMixin.
        CookingListener.register(events);
        // K7: Repair (and later Salvage) — right-click the anvil block with a repairable item held.
        RepairSalvageListener.register(events);
        // K7: Alchemy XP — track brewing-stand owners on right-click; the brewing-stand mixin drives
        // the mcMMO brew (custom potions + stage XP) via the block entity's canCraft/craft statics.
        AlchemyListener.register(events);
        // K1: the cancel-only half of the damage hook — Unarmed's Arrow Deflect vetoes an incoming
        // arrow outright. The rest of that listener rides the modifyAppliedDamage mixin, which can
        // reduce damage but not cancel it.
        EntityDamageListener.register(events);
        // §C: Archery Arrow Retrieval — the death half (hand the arrows back). Its launch half is
        // driven by ProjectileSpawnMixin, vanilla having no projectile-launch event.
        ProjectileListener.register(events);
        // Pass 2 / Hunter stage 3: the per-mob kill counters, on the same AFTER_DEATH event
        // ProjectileListener uses (Fabric events fan out, so the two handlers are independent).
        // This is mcMMO's only other death hook — combat XP is paid per hit from the K1 damage seam,
        // but mastery counts corpses, so it genuinely needs the kill and not the swing.
        HunterListener.register(events);
        // Pass 2 / F1: the per-tick movement sampler behind Agility's Land/Water/Air domains. The
        // first continuous-state hook in the mod — every Pass-1 skill rides a discrete event, so
        // there was nothing sampling player movement before this.
        PlayerMovementTracker.register(events);
        // Pass 2: Agility's Second Wind super ability — right-click the trigger item to fire the
        // body matching how the player is currently moving.
        SecondWindListener.register(events);
        // Pass 2: Stealth's Smoke Bomb super ability, on the same use-item seam. Its trigger item
        // MUST differ from Second Wind's (gunpowder vs feather, both configurable) — sharing one
        // would activate whichever registered first and print the other's refusal message.
        SmokeBombListener.register(events);
        // Pass 2: Husbandry's Herdsman's Call super ability, the third listener on that same seam.
        // Its trigger item must differ from BOTH of the above (goat horn vs gunpowder vs feather) —
        // HerdsmansCallListenerTest pins the three apart so a config edit cannot collide them.
        HerdsmansCallListener.register(events);
        // Taming: the passive/aggressive pet combat-mode toggle. The mod's only UseEntityCallback,
        // and the second listener (after RepairSalvageListener) that has to CLAIM its click on both
        // logical sides rather than observe it — here it is vanilla's wolf sit-toggle being
        // suppressed, so a client-side PASS would visibly sit the pet and then snap it back.
        PetCombatModeListener.register(events);

        // PORT Phase 3 (with Phase 10 skills): register the Fabric-native gameplay hooks that
        // drive the legacy listeners, routing each to the ported skill managers. Preferred
        // mapping (Fabric API event where one exists, Mixin otherwise):
        //   BlockListener   -> PlayerBlockBreakEvents.AFTER (+ Mixin for block-place/damage XP)
        //   EntityListener  -> ServerLivingEntityEvents.ALLOW_DAMAGE / AFTER_DEATH,
        //                      AttackEntityCallback; Mixin for projectile-launch bookkeeping
        //   PlayerListener  -> UseItemCallback / UseBlockCallback, ServerPlayConnectionEvents
        //   InventoryListener -> Mixin on the screen-handler slot-click path (no Fabric event)
        //   WorldListener/ChunkListener -> ServerChunkEvents; entity metadata cleanup on unload
        //   SelfListener    -> subscribes to this EventBus (mcMMO's own events), not a MC hook
        // The Mixin classes live under mc/mixin and are listed in mcmmo.mixins.json.
    }

    /** Equivalent of {@code onEnable}: per-session init when a world's server starts. */
    private static void onServerStarting(MinecraftServer startingServer) {
        server = startingServer;
        // Unbind the previous session's placed-block store before anything below can throw. A world
        // whose stop handler never ran (a crash) leaves the old store bound, and if this start then
        // failed part-way the autosave would write THIS world's flags into THAT world's file.
        placedBlockStore = null;
        // The same for the profile store: a refused world (below) must not inherit the last world's store.
        setProfileStore(null);
        worldRefusal = null;
        try {
            LOGGER.info("mcMMO enabling for server session.");
            // TODO.md §90.A (ruling 40): this world's 1.x data is set aside before anything reads it. Refused, mcMMO
            // stays inactive in this world: no config load, no store, no timers, so nothing writes to it.
            final Path modDataDir = startingServer.getWorldPath(LevelResource.ROOT).resolve(MOD_ID);
            try {
                DataFormatFence.ensure(modDataDir);
            } catch (DataFormatFence.Refused refused) {
                worldRefusal = refused.getMessage();
                LOGGER.error("mcMMO is inactive in this world: {}", refused.getMessage());
                return;
            }
            // Phase 8: load config files from <configDir>/mcmmo. Resolved via the loader so the
            // configs live alongside every other mod's config, not inside the world save.
            ConfigBootstrap.loadAll(Loader.services().configDir().resolve(MOD_ID));
            // Ask this Minecraft version which skills it can actually furnish, now that the item
            // registry is certainly populated. Deliberately probed once here rather than lazily on
            // the first XP award -- see SkillAvailability, which explains why an absence read at the
            // wrong moment is indistinguishable from a version that genuinely lacks the items.
            SkillAvailability.probe();
            // TODO.md §88.C C.2: classify other mods' items and blocks from their tags, for the ids no config row
            // names. After the configs (it reads Mod_Defaults.Enabled) and before any block can be broken. It fails
            // closed on its own: a throw installs no defaults and logs, and never takes the session down.
            TagDefaultsScan.run(generalConfig == null || generalConfig.getModDefaultsEnabled(),
                    getMaterialMapStore());
            // TODO.md §104 M3 (R-ar): vanilla's #mineable/pickaxe widens upstream's hand list of pickaxe blocks (Super
            // Breaker activation; never XP). Same moment and fail-closed contract as the scan above.
            PickaxeMineableTagScan.run();
            // TODO.md §88.C C.3: other mods' own mcMMO files (data/<ns>/mcmmo/compat/*.json), the middle link of
            // YAML -> mod files -> tag defaults. Same moment, same fail-closed contract as the scan above.
            CompatLoader.run(startingServer);
            // TODO.md §88.C C.4: Repair / Salvage for other mods' gear (YAML row -> mod file -> automatic from the item's
            // repair component and its recipes), registered beside the YAML's entries. After the mod files it reads.
            // Fails closed on its own: a throw registers nothing more, and the YAML entries stand.
            GearScan.run(startingServer, generalConfig == null || generalConfig.getModDefaultRepair(),
                    generalConfig == null || generalConfig.getModDefaultSalvage());
            // TODO 5.5 / risk R5: same moment, same argument. The shipped configs name ~690 items
            // and blocks and the mod supports a band of Minecraft versions, so a row naming
            // something this version does not have is normal -- dropping it SILENTLY is not.
            // Deliberately here rather than inside each loader: these three configs are MC-free by
            // design (their tests run in forks with no bootstrap) and a registry probe in a load
            // path initializes Registries, which throws there and stays broken for the rest of the
            // fork. The other three loaders already resolve against the registry at load and report
            // from inside it.
            pruneConfigEntriesUnavailableOnThisVersion();
            // Phase 5: bind the per-world profile store under <worldRoot>/mcmmo/players/. Player
            // profiles load lazily on join (PlayerSessionListener), not eagerly here.
            McMMOMod.setProfileStore(new FlatFileProfileStore(modDataDir.resolve("players")));
            // §A/K9: load this world's hand-placed-block flags before any block can be broken, so a
            // block placed in a previous session is still ineligible for gathering rewards. Bound
            // per world (the flags are world state, like the profiles above), and re-saved on the
            // autosave tick and at server stop.
            final PlacedBlockStore blockStore =
                    new PlacedBlockStore(modDataDir.resolve("placed_blocks.dat"));
            blockStore.load(placedBlockTracker);
            placedBlockStore = blockStore;
            // PORT Phase 10: register core skills / interaction maps.
            // Phase 11: schedule the periodic autosave (interval = General.Save_Interval minutes,
            // floored at 1 minute). Cancelled in onServerStopping.
            final int saveIntervalMinutes = generalConfig != null ? generalConfig.getSaveInterval()
                    : 10;
            final long saveIntervalTicks = Math.max(TICKS_PER_MINUTE,
                    saveIntervalMinutes * TICKS_PER_MINUTE);
            scheduler.runTimer(new SaveTimerTask(), saveIntervalTicks, saveIntervalTicks);
            // Phase 11: expire stale diminished-returns XP records every 60 ticks (matches legacy),
            // so the rolling per-skill XP totals don't grow unbounded. Cancelled in onServerStopping.
            scheduler.runTimer(new ClearRegisteredXPGainTask(), 60, 60);
            // §81: flush the `/mcstats <skill> keep` chat echo every 5s, turning a window of gains
            // into ONE line instead of one line per block broken or per hit landed. Cancelled in
            // onServerStopping with everything else.
            scheduler.runTimer(new XpChatFlushTask(), XP_CHAT_FLUSH_TICKS, XP_CHAT_FLUSH_TICKS);
        } catch (Throwable t) {
            LOGGER.error("Error while enabling mcMMO for the server session", t);
        }
    }

    /**
     * Drop (or, for the XP tables, name) every config row whose item/block this Minecraft version
     * does not have — TODO 5.5 / risk R5.
     *
     * <p>Each config reports its own one-line summary, so a boot log states plainly which shipped
     * rows are unavailable here. On this band that is normally nothing at all; on an older one it is
     * the seven spears (below 1.21.11) and the whole copper equipment tier (below 1.21.9).
     *
     * <p>Failure here must not take the session down with it: a config that cannot be pruned is
     * strictly better than no mcMMO. The un-pruned config still works — it just degrades the way it
     * did before this existed, resolving at use time instead.
     */
    private static void pruneConfigEntriesUnavailableOnThisVersion() {
        try {
            if (treasureConfig != null) {
                treasureConfig.pruneUnavailableEntries();
            }
            if (fishingTreasureConfig != null) {
                fishingTreasureConfig.pruneUnavailableEntries();
            }
            if (experienceConfig != null) {
                experienceConfig.reportUnresolvableRows();
            }
        } catch (Exception e) {
            LOGGER.error("Could not audit shipped config ids against this Minecraft version;"
                    + " configs are left as loaded.", e);
        }
    }

    /** Equivalent of {@code onDisable}: per-session save + teardown when the server stops. */
    private static void onServerStopping(MinecraftServer stoppingServer) {
        try {
            LOGGER.info("mcMMO server session stopping, saving and cleaning up data.");
            // Phase 11: stop the tick pump's queue before the final save so no autosave races the
            // shutdown flush below.
            scheduler.cancelAll();
            // Phase 5: flush every online player's profile to disk, then drop the registry so the
            // next world session starts clean.
            UserManager.saveAll();
            UserManager.clearAll();
            McMMOMod.setProfileStore(null);
            // §87.E6b: every Call of the Wild summon leaves with the session, before the worlds are saved. A logout
            // cleans up its own player's, but none may run at a stop (vanilla skips the singleplayer one about 1 quit
            // in 13; one inside stopServer comes after this), and a summon left here is saved as a permanent pet.
            // After clearAll, so no owner is found and no chat goes into a closing session.
            final int summons = transientEntityTracker.cleanupAll();
            if (summons > 0) {
                LOGGER.info("mcMMO despawned {} Call of the Wild summon(s) at the end of the world session.",
                        summons);
            }
            // K7: drop the furnace- and brewing-stand-owner trackers so the next session starts
            // clean. The furnace one also drops the recipe-derived smelted-ore index, which belongs
            // to the recipe set the stopping server loaded.
            SmeltingListener.clearOwners();
            AlchemyListener.clearOwners();
            // §88.C C.2: the tag defaults belong to the stopping server's registries and data packs.
            TagDefaults.reset();
            PickaxeMineableTag.reset();
            CompatTable.reset();
            GearDefaults.Resolution.reset();
            // Pass 2 (Cooking): the campfire-owner tracker is a third map of the same kind and has
            // to be dropped for the same reason — a stale entry would pay the next world's cooks to
            // a UUID that owns nothing there.
            CookingListener.clearOwners();
            // F1: drop the per-player movement baselines. Keeping them would make the first tick of
            // the next world session measure the distance between two different worlds' positions —
            // which the teleport guard would reject, but only by accident.
            PlayerMovementTracker.clear();
            // Pass 2: drop the Assassin damage-recency windows. Server ticks restart at zero with
            // the next world session, so a surviving stamp would read as "damaged 0 ticks ago" and
            // silently withhold the sub-skill until the player took a hit.
            EntityDamageListener.clear();
            // Drop transient per-entity markers (Rupture bleeds, dodge-XP counters, tracked TNT).
            // Bukkit dropped plugin metadata on disable; our side-table has no such lifecycle, and
            // entity UUIDs persist to disk — so without this a marker outlives the session that
            // owned it. The tasks those markers point at were just killed by cancelAll() above, and
            // a leaked rupture marker would make its target permanently immune to Rupture.
            MetadataStore.clearAll();
            // §A/K9: write this world's hand-placed-block flags back to its save, THEN drop them —
            // the order matters, since clearing first would persist an empty set and hand the
            // place → mine → repeat farm back to the player on the next load. The store swallows and
            // logs its own IO failures, so a bad disk costs the flags, not the rest of this teardown.
            savePlacedBlocks();
            placedBlockStore = null;
            placedBlockTracker.clear();
            // In-progress brews need no explicit flush: mcMMO reuses vanilla's brew timer (persisted
            // in the block entity's NBT), so a half-done brew simply resumes on the next world load.
            ConfigBootstrap.unload();
        } catch (Exception e) {
            LOGGER.error("Error while disabling mcMMO for the server session", e);
        } finally {
            server = null;
        }
    }

    /**
     * The active {@link MinecraftServer} for this world session, or {@code null} outside one
     * (e.g. at the title screen before a world is opened).
     */
    public static @Nullable MinecraftServer getServer() {
        return server;
    }

    /**
     * mcMMO's internal event bus. Never {@code null} — it exists from mod load onward,
     * independent of whether a world session is active.
     */
    public static @NotNull EventBus getEventBus() {
        return eventBus;
    }

    /**
     * mcMMO's server-tick scheduler (Phase 11). Never {@code null} — it exists from mod load
     * onward. Ported {@code runnables/} tasks and skill managers submit delayed/repeating work here
     * instead of the legacy FoliaLib scheduler. Its queue is cleared at each server stop.
     */
    public static @NotNull TickScheduler getScheduler() {
        return scheduler;
    }

    /**
     * The Call-of-the-Wild summon registry (Taming §C). Never {@code null} — created at mod load and
     * lives for the JVM. Replaces legacy {@code mcMMO.getTransientEntityTracker()}.
     */
    public static @NotNull TransientEntityTracker getTransientEntityTracker() {
        return transientEntityTracker;
    }

    /**
     * The hand-placed-block registry (§A anti-exploit). Never {@code null} — created at mod load and
     * lives for the JVM; its per-world flags are cleared at world close. Replaces legacy
     * {@code mcMMO.getUserBlockTracker()}. The MC-typed bridge is {@link com.gmail.nossr50.platform.BlockUtils}.
     */
    public static @NotNull PlacedBlockTracker getPlacedBlockTracker() {
        return placedBlockTracker;
    }

    /**
     * Flush the hand-placed-block flags to the world save (§A/K9). Called on the autosave tick for
     * crash safety and once more at server stop; a no-op outside a world session, where there is no
     * save to write to. Never throws — {@link PlacedBlockStore#save} logs and swallows its own IO
     * failures so this can sit alongside the profile flush without being able to abort it.
     */
    public static void savePlacedBlocks() {
        final PlacedBlockStore store = placedBlockStore;
        if (store != null) {
            store.save(placedBlockTracker);
        }
    }

    /**
     * The skill metadata registry. Never {@code null} — built lazily on first access (it needs
     * no world session, only the locale bundle). Replaces legacy {@code mcMMO.p.getSkillTools()}.
     */
    public static @NotNull SkillTools getSkillTools() {
        SkillTools local = skillTools;
        if (local == null) {
            synchronized (McMMOMod.class) {
                local = skillTools;
                if (local == null) {
                    local = new SkillTools();
                    skillTools = local;
                }
            }
        }
        return local;
    }

    /**
     * The item/block classification tables. Never {@code null} — built lazily on first access (pure
     * hardcoded registry-path sets, no world session). Replaces legacy
     * {@code mcMMO.getMaterialMapStore()}; {@code ItemUtils}/{@code BlockUtils} delegate their
     * type checks here once they extract the id path from a live item/block.
     */
    public static @NotNull MaterialMapStore getMaterialMapStore() {
        MaterialMapStore local = materialMapStore;
        if (local == null) {
            synchronized (McMMOMod.class) {
                local = materialMapStore;
                if (local == null) {
                    local = new MaterialMapStore();
                    materialMapStore = local;
                }
            }
        }
        return local;
    }

    /**
     * The XP-curve engine. Never {@code null} — built lazily on first access (it needs no world
     * session; it reads the configs on demand). Replaces legacy {@code mcMMO.getFormulaManager()}.
     */
    public static @NotNull FormulaManager getFormulaManager() {
        FormulaManager local = formulaManager;
        if (local == null) {
            synchronized (McMMOMod.class) {
                local = formulaManager;
                if (local == null) {
                    local = new FormulaManager();
                    formulaManager = local;
                }
            }
        }
        return local;
    }

    /**
     * Why mcMMO refused this world's data root (TODO.md §90.A), or {@code null} when it did not. Read on join, so the
     * player is told in chat rather than only in a log they never open.
     */
    public static @Nullable String getWorldRefusal() {
        return worldRefusal;
    }

    /** The config-root half of TODO.md §90.A: a refusal stops mod init, so nothing reads or writes that folder. */
    static void fenceConfigRoot(@NotNull Path configRoot) {
        try {
            DataFormatFence.ensure(configRoot);
        } catch (DataFormatFence.Refused refused) {
            throw new IllegalStateException("mcMMO cannot start: " + refused.getMessage(), refused);
        }
    }

    /**
     * The active per-world {@link ProfileStore}, or {@code null} outside a world session. Replaces
     * the legacy {@code mcMMO.getDatabaseManager()}.
     */
    public static @Nullable ProfileStore getProfileStore() {
        return profileStore;
    }

    /** Binds the per-world {@link ProfileStore} at server start (Phase 5). */
    public static void setProfileStore(@Nullable ProfileStore store) {
        profileStore = store;
    }

    /**
     * The loaded {@link GeneralConfig}, or {@code null} outside a world session (before the
     * configs are wired in at server start — PORT Phase 8). Replaces {@code mcMMO.p.getGeneralConfig()}.
     */
    public static @Nullable GeneralConfig getGeneralConfig() {
        return generalConfig;
    }

    /** Wires the loaded {@link GeneralConfig} at server start (PORT Phase 8). */
    public static void setGeneralConfig(@Nullable GeneralConfig config) {
        generalConfig = config;
    }

    /**
     * Whether RetroMode (1–1000) scaling is enabled, or {@code false} when the config is not yet
     * loaded (outside a world session / in unit tests → Standard scaling). Replaces the legacy
     * {@code mcMMO.isRetroModeEnabled()} static, which cached {@code generalConfig.getIsRetroMode()}
     * at enable time; a live null-safe read avoids a stale snapshot.
     */
    public static boolean isRetroModeEnabled() {
        final GeneralConfig config = generalConfig;
        return config != null && config.getIsRetroMode();
    }

    /**
     * The loaded {@link ExperienceConfig}, or {@code null} outside a world session (before the
     * configs are wired in at server start — PORT Phase 8). Replaces {@code ExperienceConfig.getInstance()}.
     */
    public static @Nullable ExperienceConfig getExperienceConfig() {
        return experienceConfig;
    }

    /** Wires the loaded {@link ExperienceConfig} at server start (PORT Phase 8). */
    public static void setExperienceConfig(@Nullable ExperienceConfig config) {
        experienceConfig = config;
    }

    /**
     * The loaded {@link CoreSkillsConfig}, or {@code null} outside a world session (before the
     * configs are wired in at server start — PORT Phase 8). Replaces {@code CoreSkillsConfig.getInstance()}.
     */
    public static @Nullable CoreSkillsConfig getCoreSkillsConfig() {
        return coreSkillsConfig;
    }

    /** Wires the loaded {@link CoreSkillsConfig} at server start (PORT Phase 8). */
    public static void setCoreSkillsConfig(@Nullable CoreSkillsConfig config) {
        coreSkillsConfig = config;
    }

    /**
     * The loaded {@link RankConfig}, or {@code null} outside a world session (before the configs
     * are wired in at server start — PORT Phase 8). Replaces {@code RankConfig.getInstance()}.
     */
    public static @Nullable RankConfig getRankConfig() {
        return rankConfig;
    }

    /** Wires the loaded {@link RankConfig} at server start (PORT Phase 8). */
    public static void setRankConfig(@Nullable RankConfig config) {
        rankConfig = config;
    }

    /**
     * The loaded {@link SoundConfig}, or {@code null} outside a world session (before the configs
     * are wired in at server start — PORT Phase 8). Replaces {@code SoundConfig.getInstance()}.
     */
    public static @Nullable SoundConfig getSoundConfig() {
        return soundConfig;
    }

    /** Wires the loaded {@link SoundConfig} at server start (PORT Phase 8). */
    public static void setSoundConfig(@Nullable SoundConfig config) {
        soundConfig = config;
    }

    /**
     * The loaded {@link AdvancedConfig}, or {@code null} outside a world session (before the configs
     * are wired in at server start — PORT Phase 8). Replaces {@code AdvancedConfig.getInstance()}.
     */
    public static @Nullable AdvancedConfig getAdvancedConfig() {
        return advancedConfig;
    }

    /** Wires the loaded {@link AdvancedConfig} at server start (PORT Phase 8). */
    public static void setAdvancedConfig(@Nullable AdvancedConfig config) {
        advancedConfig = config;
    }

    /**
     * The loaded {@link TreasureConfig}, or {@code null} outside a world session (before the configs
     * are wired in at server start — PORT Phase 8). Replaces {@code TreasureConfig.getInstance()}.
     */
    public static @Nullable TreasureConfig getTreasureConfig() {
        return treasureConfig;
    }

    /** Wires the loaded {@link TreasureConfig} at server start (PORT Phase 8). */
    public static void setTreasureConfig(@Nullable TreasureConfig config) {
        treasureConfig = config;
    }

    /**
     * The loaded {@link FishingTreasureConfig} (Fishing Treasure-Hunter loot + drop-rate curve), or
     * {@code null} outside a world session. Replaces legacy {@code FishingTreasureConfig.getInstance()}
     * (K8).
     */
    public static @Nullable FishingTreasureConfig getFishingTreasureConfig() {
        return fishingTreasureConfig;
    }

    /** Wires the loaded {@link FishingTreasureConfig} at server start (K8). */
    public static void setFishingTreasureConfig(@Nullable FishingTreasureConfig config) {
        fishingTreasureConfig = config;
    }

    /**
     * The Call-of-the-Wild lookup tables (item → summon), built from {@link GeneralConfig} at server
     * start. Never {@code null} on an in-game code path (a summon can only be attempted inside a world
     * session, after {@link com.gmail.nossr50.mc.ConfigBootstrap#loadAll} has wired it).
     */
    public static @NotNull CallOfTheWild getCallOfTheWild() {
        return callOfTheWild;
    }

    /** Wires the Call-of-the-Wild tables at server start (Taming §C). */
    public static void setCallOfTheWild(@Nullable CallOfTheWild config) {
        callOfTheWild = config;
    }

    /**
     * The loaded {@link PotionConfig} (Alchemy brewing tree + Concoctions ingredient tiers), or
     * {@code null} outside a world session. Replaces legacy {@code mcMMO.p.getPotionConfig()} (K8).
     */
    public static @Nullable PotionConfig getPotionConfig() {
        return potionConfig;
    }

    /** Wires the loaded {@link PotionConfig} at server start (K8). */
    public static void setPotionConfig(@Nullable PotionConfig config) {
        potionConfig = config;
    }

    /**
     * The registry of Repair-able items built from {@code repair.vanilla.yml}, or {@code null}
     * outside a world session. Replaces legacy {@code mcMMO.getRepairableManager()}.
     */
    public static @Nullable RepairableManager getRepairableManager() {
        return repairableManager;
    }

    /** Wires the {@link RepairableManager} at server start (K8). */
    public static void setRepairableManager(@Nullable RepairableManager manager) {
        repairableManager = manager;
    }

    /**
     * The registry of Salvage-able items built from {@code salvage.vanilla.yml}, or {@code null}
     * outside a world session. Replaces legacy {@code mcMMO.getSalvageableManager()}.
     */
    public static @Nullable SalvageableManager getSalvageableManager() {
        return salvageableManager;
    }

    /** Wires the {@link SalvageableManager} at server start (K8). */
    public static void setSalvageableManager(@Nullable SalvageableManager manager) {
        salvageableManager = manager;
    }
}
