package com.gmail.nossr50.mc.commands;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.gmail.nossr50.commands.skills.SkillListRenderer;
import com.gmail.nossr50.commands.skills.SkillStatsRenderer;
import com.gmail.nossr50.commands.skills.SubSkillPageRenderer;
import com.gmail.nossr50.commands.skills.SubSkillTokens;
import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.platform.text.TextUtils;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillAvailability;
import com.gmail.nossr50.util.skills.SkillGating;
import com.gmail.nossr50.util.skills.SkillTools;
import com.gmail.nossr50.loader.LoaderEvents;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.commands.Commands;
//? if >=26.4 {
/*import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
*///?}
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * mcMMO's in-game commands, converted from the legacy Bukkit {@code CommandExecutor}/{@code
 * TabExecutor} tree to Brigadier (CONVERSION_TODO Phase 4). Registered via Fabric's
 * {@link CommandRegistrationCallback}.
 *
 * <p>Scope: the singleplayer-relevant self commands plus the two admin XP commands that make
 * progression observable/testable. The party/chat/scoreboard/admin-broadcast command tree was cut
 * with the multiplayer layer (Phase 1.5), so it is not ported.
 *
 * <ul>
 *   <li>{@code /mcmmo} — mod + version banner.</li>
 *   <li>{@code /mcstats} — the caller's level and XP for every skill (a child skill shows its
 *       level and parents, it has no XP), plus power level; rendered by {@link SkillListRenderer}.</li>
 *   <li>{@code /mcstats <skill>} — the full-detail per-skill screen (legacy {@code /<skillname>}):
 *       XP-gain method, level/XP, sub-skill ranks, and each sub-skill's current effect values,
 *       rendered by {@link SkillStatsRenderer}.</li>
 *   <li>{@code /<skill>} ({@code /mining}, {@code /salvage}, …) — the same screen, one command per skill
 *       (TODO.md 88.A); {@code /acrobatics} and {@code /agility} say where the retired skill went.</li>
 *   <li>{@code /mcstats <skill> <sub-skill>} and {@code /<skill> <sub-skill>} ({@code /mining blast-mining}) — one
 *       sub-skill's page: description, rank ladder, what unlocks next, current values, and why it is off when it is
 *       (TODO.md 88.D), rendered by {@link SubSkillPageRenderer}.</li>
 *   <li>{@code /mcability} — toggle whether super abilities may be readied/activated.</li>
 *   <li>{@code /mcrefresh} — clear the caller's super-ability cooldowns and active modes
 *       (op level 2; it removes the entire cost model of the super abilities).</li>
 *   <li>{@code /addlevels <skill|all> <amount>} — admin: grant skill levels (op level 2).</li>
 *   <li>{@code /addxp <skill|all> <amount>} — admin: grant raw XP through the real gain pipeline.</li>
 * </ul>
 */
public final class McMMOCommands {

    /**
     * Skills that mcMMO used to have, mapped to the locale key explaining where they went (A-5).
     *
     * <p><b>Why this exists.</b> A player who levelled a skill for weeks and then gets
     * <em>"Unknown skill: agility"</em> concludes the mod broke, files an issue, and is right to.
     * The token is not unknown — it is retired, and the answer to "where did my perks go" is a
     * fact the mod holds and they do not.
     *
     * <p>⚠️ <b>Checked BEFORE {@code matchSkill}</b>, which logs a warning for a name it cannot
     * resolve. A retired name is not operator error and must not be logged as such.
     *
     * <p>The locale keys are written out as literals rather than derived from the token, so
     * {@code grep} finds them. A key built by concatenation is invisible to every catalogue guard
     * in this repo — the {@code XPBar.<Skill>} family is the standing example.
     */
    private static final Map<String, String> RETIRED_SKILLS = Map.of(
            // Retired 2026-08-17. Fleet Footed and Second Wind became six single-rank sub-skills,
            // two under each of Parkour, Swimming and Flying.
            "agility", "Commands.Skills.Retired.Agility",
            // The server plugin's name for the skill this port renamed Agility and then retired (TODO.md 88.A):
            // a player who knows the plugin types /acrobatics, and "Unknown command" would read as a broken mod.
            "acrobatics", "Commands.Skills.Retired.Acrobatics");

    /** The six commands that are not one skill's own; each skill command and retired alias is derived. */
    private static final Map<String, Boolean> FIXED_COMMAND_GATING = Map.of(
            "mcmmo", false,
            "mcstats", false,
            "mcability", false,
            "mcrefresh", true,
            "addlevels", true,
            "addxp", true);

    /** "all" targets every non-child skill in the level/xp admin commands. */
    private static final String ALL_TOKEN = "all";

    private McMMOCommands() {
    }

    /** Register every mcMMO command. Called once at mod load from {@code McMMOMod#init}. */
    public static void register(LoaderEvents events) {
        events.onRegisterCommands((dispatcher, context, selection) -> registerAll(dispatcher));
    }

    /**
     * The gate on every command that hands out progress or removes a cost — level 2, the same level
     * vanilla puts {@code /gamemode} and {@code /give} behind (GitHub #8).
     *
     * <p>Package-private so {@code McMMOCommandsTest} can assert <em>which</em> commands carry it.
     * Brigadier stores the predicate instance it is handed, so that test compares the same object.
     *
     * <p>⚠️ <b>Declared as a plain {@link java.util.function.Predicate}, deliberately.</b> Minecraft
     * reworked the command permission API at the <code>1.21.10 → 1.21.11</code> boundary and the
     * concrete return type is version-specific:
     *
     * <ul>
     *   <li>{@code 1.21.11+}: {@code requirePermissionLevel(PermissionCheck)} returns a
     *       {@code PermissionSourcePredicate} <i>record</i>;</li>
     *   <li>{@code ≤1.21.10}: {@code requirePermissionLevel(int)} returns a
     *       {@code PermissionLevelPredicate} <i>interface</i>.</li>
     * </ul>
     *
     * Both implement {@code Predicate<T>}, so widening the declaration confines the entire band
     * difference to the <em>argument</em> on the next line — one token instead of an import, a type
     * and a call. Naming the concrete type here bought nothing and made this file diverge per band.
     */
    // 26.4 removed Commands.LEVEL_*; 26.3's LEVEL_GAMEMASTERS was exactly this Require (javap of its <clinit>).
    static final Predicate<CommandSourceStack> CHEAT_COMMAND =
            //? if >=26.4 {
            /*Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));
            *///?} else {
            Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
            //?}

    @VisibleForTesting
    static void registerAll(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Read-only, and deliberately ungated: they show the caller their own data and nothing else.
        // TODO.md §88.C C.5: /mcmmo inspect is read-only too: it shows what a block, item or mob is worth and why.
        dispatcher.register(literal("mcmmo").executes(ctx -> info(ctx.getSource())).then(InspectCommand.node()));
        dispatcher.register(literal("mcstats")
                .executes(ctx -> stats(ctx.getSource()))
                .then(skillScreen(argument("skill", CommandArgs.word()).suggests(skillOnlySuggestions()),
                        ctx -> CommandArgs.getString(ctx, "skill"))));
        registerSkillCommands(dispatcher);
        // Also ungated on purpose: /mcability only ever RESTRICTS the caller (it is the build-mode
        // switch that stops Super Breaker firing while you place blocks). Gating a self-imposed
        // restriction behind op would be a worse game with no cheat closed.
        dispatcher.register(literal("mcability").executes(ctx -> ability(ctx.getSource())));

        // Cheat-adjacent: clears every super-ability cooldown on demand, which is the whole cost
        // model of the super abilities. It shipped ungated -- GitHub #8.
        dispatcher.register(literal("mcrefresh")
                .requires(CHEAT_COMMAND)
                .executes(ctx -> refresh(ctx.getSource())));

        dispatcher.register(literal("addlevels")
                .requires(CHEAT_COMMAND)
                .then(argument("skill", CommandArgs.word())
                        .suggests(skillSuggestions())
                        .then(argument("amount", CommandArgs.integer(1))
                                .executes(McMMOCommands::addLevels))));

        dispatcher.register(literal("addxp")
                .requires(CHEAT_COMMAND)
                .then(argument("skill", CommandArgs.word())
                        .suggests(skillSuggestions())
                        .then(argument("amount", CommandArgs.integer(1))
                                .executes(McMMOCommands::addXp))));
    }

    /**
     * What {@code /mcstats <skill>} and {@code /<skill>} both do once the skill token is known: the per-skill screen,
     * and {@code keep} (GitHub #17.1: a chat echo of that skill's XP gains, a sub-literal so it is discoverable from
     * the command the player is already typing). One builder, so the two spellings cannot drift apart.
     */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T skillScreen(
            T node, Function<CommandContext<?>, String> token) {
        return node.executes(ctx -> statsForSkill(ctx.getSource(), token.apply(ctx)))
                .then(literal("keep").executes(ctx -> keepXpUpdates(ctx.getSource(), token.apply(ctx))))
                // TODO.md 88.D: one sub-skill's page. Brigadier tries the "keep" literal first, and no sub-skill's
                // token is "keep" (SubSkillTokensTest).
                .then(argument(SUB_SKILL_ARG, CommandArgs.word())
                        .suggests(subSkillSuggestions(token))
                        .executes(ctx -> subSkillPage(ctx.getSource(), token.apply(ctx),
                                CommandArgs.getString(ctx, SUB_SKILL_ARG))));
    }

    /** The argument after the skill in {@code /mcstats mining blast-mining} and {@code /mining blast-mining}. */
    @VisibleForTesting
    static final String SUB_SKILL_ARG = "sub-skill";

    /**
     * TODO.md 88.A: {@code /mining}, {@code /salvage}, … — one command per skill, children included, so a player who
     * knows the server plugin need not relearn anything — plus the retired names, which answer where the skill went.
     *
     * <p>⚠️ <b>Never overrides.</b> Brigadier merges a second registration of a name into the first node, replacing its
     * command, so registering over a name vanilla or another mod already holds would break that command. Such a name is
     * skipped with a warning; {@code /mcstats <skill>} still works. A mod that registers the same name <em>after</em>
     * mcMMO merges into mcMMO's node instead, which nothing on this side can see.
     */
    private static void registerSkillCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        int registered = 0;
        final List<String> skipped = new ArrayList<>();
        for (Map.Entry<String, String> command : skillCommandTokens().entrySet()) {
            final String name = command.getKey();
            if (dispatcher.getRoot().getChild(name) != null) {
                McMMOMod.LOGGER.warn("mcMMO: /{} is already registered by Minecraft or another mod, so mcMMO leaves it "
                        + "alone; use /mcstats {} instead", name, command.getValue());
                skipped.add(name);
                continue;
            }
            final String token = command.getValue();
            // A retired name answers where the skill went and nothing else: it has no XP to keep an echo of.
            dispatcher.register(RETIRED_SKILLS.containsKey(token)
                    ? literal(name).executes(ctx -> statsForSkill(ctx.getSource(), token))
                    : skillScreen(literal(name), ctx -> token));
            registered++;
        }
        McMMOMod.LOGGER.info("mcMMO: registered {} per-skill command(s); skipped {} already taken: {}", registered,
                skipped.size(), skipped);
    }

    /**
     * Every per-skill command name and the {@code /mcstats} token it stands for: one per {@link PrimarySkillType}
     * (walked from {@code values()}, so a new skill cannot be missed) and one per {@link #RETIRED_SKILLS} name.
     */
    @VisibleForTesting
    static @NotNull Map<String, String> skillCommandTokens() {
        final Map<String, String> tokens = new LinkedHashMap<>();
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            final String name = skill.name().toLowerCase(Locale.ROOT);
            tokens.put(name, name);
        }
        for (String retired : new TreeSet<>(RETIRED_SKILLS.keySet())) {
            tokens.put(retired, retired);
        }
        return tokens;
    }

    static @NotNull Map<String, String> retiredSkills() {
        return RETIRED_SKILLS;
    }

    /**
     * Every command this class registers, and whether it needs the {@link #CHEAT_COMMAND} gate.
     *
     * <p>Exists so the audit is a data structure a test can walk rather than registration calls somebody has to
     * re-read. Adding a command without adding it here fails {@code McMMOCommandsTest#everyRegisteredCommandIsAccountedFor}
     * — which is the point: GitHub #8 happened because a cheat command was registered and nobody re-checked the list.
     * The per-skill commands only ever show the caller their own data, so each is ungated.
     */
    static @NotNull Map<String, Boolean> commandGating() {
        final Map<String, Boolean> gating = new LinkedHashMap<>(FIXED_COMMAND_GATING);
        for (String name : skillCommandTokens().keySet()) {
            gating.put(name, false);
        }
        return gating;
    }

    // --- /mcmmo -------------------------------------------------------------

    private static int info(CommandSourceStack source) {
        reply(source, "Commands.mcMMO.Info.Title");
        reply(source, "Commands.mcMMO.Info.Usage");
        return 1;
    }

    // --- /mcstats -----------------------------------------------------------

    private static int stats(CommandSourceStack source) throws CommandSyntaxException {
        final ServerPlayer vanilla = source.getPlayerOrException();
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(vanilla.getUUID());
        if (mmoPlayer == null) {
            fail(source, "Commands.mcMMO.NotLoaded");
            return 0;
        }

        // Every skill, child skills included (TODO.md 88.B), rendered Minecraft-free so a test can walk
        // it; this is the boundary where its §-coded lines become vanilla text.
        SkillListRenderer.render(mmoPlayer, line -> source.sendSuccess(() -> TextUtils.toText(line), false));
        return 1;
    }

    // --- /mcstats <skill> ---------------------------------------------------

    /**
     * {@code /mcstats <skill> keep} — toggle a chat echo of that skill's XP gains (GitHub #17.1).
     *
     * <p>Resolves the skill through the same {@code matchSkill} the stats screen uses, so a typo
     * answers the same way in both, and refuses a disabled skill rather than quietly arming an echo
     * that could never fire.
     */
    private static int keepXpUpdates(CommandSourceStack source, String token)
            throws CommandSyntaxException {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(source.getPlayerOrException().getUUID());
        if (mmoPlayer == null) {
            fail(source, "Commands.mcMMO.NotLoaded");
            return 0;
        }

        final PrimarySkillType skill = McMMOMod.getSkillTools().matchSkill(token);
        if (skill == null) {
            fail(source, "Commands.mcMMO.UnknownSkill", token);
            return 0;
        }

        final String name = McMMOMod.getSkillTools().getLocalizedSkillName(mmoPlayer.locale(), skill);
        if (!SkillGating.isSkillEnabled(skill)) {
            // An echo on a skill that cannot gain XP would look broken rather than off.
            fail(source, "Commands.mcMMO.Keep.SwitchedOff", name);
            return 0;
        }

        final boolean on = mmoPlayer.toggleXpChat(skill);
        reply(source, on ? "Commands.XPGain.Keep.On" : "Commands.XPGain.Keep.Off", name);
        return 1;
    }

    /**
     * Where a player switches a disabled skill back on. The skill master switches live in {@code settings.toml}
     * (TODO.md 85.R-am), which overrides their {@code coreskills.yml} keys, so naming the YAML key would send the
     * player to a key that is ignored (ruling 22). The key comes from the settings catalogue, never spelled here.
     */
    @VisibleForTesting
    static String reEnableHint(McLocale locale, PrimarySkillType skill, int level) {
        final String where =
                settingLocation(locale, McMMOSettings.CORESKILLS_YML, CoreSkillsConfig.enabledPath(skill));
        return LocaleLoader.getString(locale, "Commands.mcMMO.Disabled.ReEnable", String.valueOf(level), where);
    }

    /** Where Limit Break is switched on, for its sub-skill pages (TODO.md 88.D). */
    @VisibleForTesting
    static String limitBreakSwitch(McLocale locale) {
        return settingLocation(locale, McMMOSettings.ADVANCED_YML, "Skills.General.LimitBreak.AllowPVE");
    }

    /**
     * Where a player changes one YAML setting: its {@code settings.toml} key when the settings catalogue overrides it
     * (ruling 22: naming the overridden YAML key would send the player to a key that is ignored), else the YAML key.
     */
    private static String settingLocation(McLocale locale, String yamlFile, String yamlPath) {
        return McMMOSettings.tomlKey(yamlFile, yamlPath)
                .map(key -> LocaleLoader.getString(locale, "Commands.mcMMO.Setting", key,
                        "config/" + McMMOSettingsSpec.FILE_NAME))
                .orElse(LocaleLoader.getString(locale, "Commands.mcMMO.Setting", yamlPath, yamlFile));
    }

    /**
     * Full-detail per-skill screen (legacy {@code /<skillname>}), rendered by {@link SkillStatsRenderer}: the handler of
     * both {@code /mcstats <skill>} and {@code /<skill>}.
     */
    private static int statsForSkill(CommandSourceStack source, String token)
            throws CommandSyntaxException {
        return answerForSkill(source, token, (mmoPlayer, skill) -> {
            // The renderer emits §-coded strings (it is Minecraft-free); this is the boundary where they
            // become vanilla Text.
            SkillStatsRenderer.forSkill(skill)
                    .render(mmoPlayer, line -> source.sendSuccess(() -> TextUtils.toText(line), false));
            return 1;
        });
    }

    /**
     * {@code /mcstats <skill> <sub-skill>} and {@code /<skill> <sub-skill>} (TODO.md 88.D): one sub-skill's page,
     * rendered by {@link SubSkillPageRenderer}. The skill is answered first exactly as {@code /mcstats <skill>} answers
     * it (retired, unknown, disabled), so a page never shows under a skill that is off.
     */
    private static int subSkillPage(CommandSourceStack source, String token, String subToken)
            throws CommandSyntaxException {
        return answerForSkill(source, token, (mmoPlayer, skill) -> {
            final SubSkillType subSkill = SubSkillTokens.match(skill, subToken).orElse(null);
            if (subSkill == null) {
                final String known = SubSkillTokens.subSkillsOf(skill).stream()
                        .map(SubSkillTokens::token).collect(Collectors.joining(", "));
                fail(source, "Commands.SubSkill.Unknown", subToken,
                        McMMOMod.getSkillTools().getLocalizedSkillName(mmoPlayer.locale(), skill), known);
                return 0;
            }
            SubSkillPageRenderer.render(mmoPlayer, subSkill, limitBreakSwitch(mmoPlayer.locale()),
                    line -> source.sendSuccess(() -> TextUtils.toText(line), false));
            return 1;
        });
    }

    /** A screen about one skill, drawn once {@link #answerForSkill} has let the skill through. */
    @FunctionalInterface
    private interface SkillAnswer {
        int render(McMMOPlayer mmoPlayer, PrimarySkillType skill);
    }

    /**
     * Resolve {@code token} the way every per-skill screen does, answering in place of the screen when the data has not
     * loaded, the skill is retired, unknown, or disabled; otherwise {@code screen} renders.
     */
    private static int answerForSkill(CommandSourceStack source, String token, SkillAnswer screen)
            throws CommandSyntaxException {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(source.getPlayerOrException().getUUID());
        if (mmoPlayer == null) {
            fail(source, "Commands.mcMMO.NotLoaded");
            return 0;
        }

        // A-5. Ahead of matchSkill, which would both answer null and log the name as invalid.
        final String retired = RETIRED_SKILLS.get(token.toLowerCase(Locale.ROOT));
        if (retired != null) {
            reply(source, retired);
            return 1;
        }

        final PrimarySkillType skill = McMMOMod.getSkillTools().matchSkill(token);
        if (skill == null) {
            fail(source, "Commands.mcMMO.UnknownSkill", token);
            return 0;
        }

        // GitHub #10. Named explicitly rather than treated as an unknown skill: the player asked about
        // a real skill and deserves the actual reason, plus the level they still have and where to
        // switch it back on. Rendering the normal screen would list ranks and proc chances that are
        // all, right now, zero in practice.
        if (!SkillGating.isSkillEnabled(skill)) {
            final McLocale locale = mmoPlayer.locale();
            final String name = McMMOMod.getSkillTools().getLocalizedSkillName(locale, skill);
            final int level = mmoPlayer.getSkillLevel(skill);
            // Two different reasons, and pointing at coreskills.yml for the wrong one sends the
            // player to edit a key that will not help: a skill this Minecraft version cannot furnish
            // (no spear items, or no mace, exists here) stays off however that file is set. The set
            // of gated skills lives in SkillAvailability.GATED -- do not re-list it here.
            final String why = SkillAvailability.isSkillSupported(skill)
                    ? reEnableHint(locale, skill, level)
                    : LocaleLoader.getString(locale, "Commands.mcMMO.Disabled.Unsupported", String.valueOf(level));
            reply(source, "Commands.mcMMO.Disabled", name, why);
            return 1;
        }

        return screen.render(mmoPlayer, skill);
    }

    // --- /mcability ---------------------------------------------------------

    /** Toggles whether the caller may ready/activate super abilities ({@code abilityUse}). */
    private static int ability(CommandSourceStack source) throws CommandSyntaxException {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(source.getPlayerOrException().getUUID());
        if (mmoPlayer == null) {
            fail(source, "Commands.mcMMO.NotLoaded");
            return 0;
        }

        mmoPlayer.toggleAbilityUse();
        final boolean on = mmoPlayer.getAbilityUse();
        reply(source, "Commands.mcMMO.Ability", LocaleLoader.getString(mmoPlayer.locale(),
                on ? "Commands.mcMMO.Ability.On" : "Commands.mcMMO.Ability.Off"));
        return 1;
    }

    // --- /mcrefresh ---------------------------------------------------------

    /** Clears the caller's super-ability cooldowns and any active ability modes. */
    private static int refresh(CommandSourceStack source) throws CommandSyntaxException {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(source.getPlayerOrException().getUUID());
        if (mmoPlayer == null) {
            fail(source, "Commands.mcMMO.NotLoaded");
            return 0;
        }

        mmoPlayer.resetCooldowns();
        mmoPlayer.resetAbilityMode();
        reply(source, "Commands.mcMMO.Refresh");
        return 1;
    }

    // --- /addlevels & /addxp ------------------------------------------------

    private static int addLevels(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        final CommandSourceStack source = ctx.getSource();
        final McMMOPlayer mmoPlayer = requireLoadedPlayer(source);
        if (mmoPlayer == null) {
            return 0;
        }

        final List<PrimarySkillType> skills = resolveSkills(source,
                CommandArgs.getString(ctx, "skill"));
        if (skills == null) {
            return 0;
        }
        final int amount = CommandArgs.getInteger(ctx, "amount");

        for (PrimarySkillType skill : skills) {
            mmoPlayer.addLevels(skill, amount);
        }
        reply(source, "Commands.mcMMO.AddLevels", String.valueOf(amount), skillLabel(mmoPlayer.locale(), skills));
        return 1;
    }

    private static int addXp(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        final CommandSourceStack source = ctx.getSource();
        final McMMOPlayer mmoPlayer = requireLoadedPlayer(source);
        if (mmoPlayer == null) {
            return 0;
        }

        final List<PrimarySkillType> skills = resolveSkills(source,
                CommandArgs.getString(ctx, "skill"));
        if (skills == null) {
            return 0;
        }
        final int amount = CommandArgs.getInteger(ctx, "amount");

        for (PrimarySkillType skill : skills) {
            mmoPlayer.beginXpGain(skill, amount, XPGainReason.COMMAND, XPGainSource.COMMAND);
        }
        reply(source, "Commands.mcMMO.AddXp", String.valueOf(amount), skillLabel(mmoPlayer.locale(), skills));
        return 1;
    }

    // --- helpers ------------------------------------------------------------

    private static McMMOPlayer requireLoadedPlayer(CommandSourceStack source)
            throws CommandSyntaxException {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(source.getPlayerOrException().getUUID());
        if (mmoPlayer == null) {
            fail(source, "Commands.mcMMO.TargetNotLoaded");
        }
        return mmoPlayer;
    }

    /**
     * Resolve a skill token to one skill, or every non-child skill for {@value #ALL_TOKEN}. Returns
     * {@code null} (after sending an error to {@code source}) if the token matches no skill.
     */
    private static List<PrimarySkillType> resolveSkills(CommandSourceStack source, String token) {
        if (ALL_TOKEN.equalsIgnoreCase(token)) {
            return SkillTools.NON_CHILD_SKILLS;
        }
        final PrimarySkillType skill = McMMOMod.getSkillTools().matchSkill(token);
        if (skill == null) {
            fail(source, "Commands.mcMMO.UnknownSkill", token);
            return null;
        }
        return List.of(skill);
    }

    private static String skillLabel(McLocale locale, List<PrimarySkillType> skills) {
        if (skills.size() == 1) {
            return McMMOMod.getSkillTools().getLocalizedSkillName(locale, skills.get(0));
        }
        return LocaleLoader.getString(locale, "Commands.mcMMO.AllSkills");
    }

    /** A reply in the source's language (TODO.md §93): its player's, or English for the console. */
    private static void reply(CommandSourceStack source, String key, Object... args) {
        final String line = LocaleLoader.getString(PlatformPlayer.localeOf(source), key, args);
        source.sendSuccess(() -> TextUtils.toText(line), false);
    }

    /** A refusal in the source's language; vanilla paints a failure red. */
    private static void fail(CommandSourceStack source, String key, Object... args) {
        source.sendFailure(TextUtils.toText(LocaleLoader.getString(PlatformPlayer.localeOf(source), key, args)));
    }

    /** Suggests every non-child skill name (lowercased enum) plus {@value #ALL_TOKEN}. */
    private static SuggestionProvider<CommandSourceStack> skillSuggestions() {
        return SuggestionProviders.of((ctx, builder) -> {
            builder.suggest(ALL_TOKEN);
            for (PrimarySkillType skill : SkillTools.NON_CHILD_SKILLS) {
                builder.suggest(skill.name().toLowerCase(Locale.ROOT));
            }
            return builder.buildFuture();
        });
    }

    /**
     * Suggests every sub-skill token of the skill already typed (TODO.md 88.D), the ones that are off included: their
     * pages say why. The skill is found by enum name, never through {@code matchSkill}, which logs a WARN for an
     * unknown name and would do so for every half-typed word.
     */
    private static SuggestionProvider<CommandSourceStack> subSkillSuggestions(
            Function<CommandContext<?>, String> token) {
        return SuggestionProviders.of((ctx, builder) -> {
            final String typed = token.apply(ctx).toUpperCase(Locale.ROOT);
            final String remaining = builder.getRemainingLowerCase();
            for (PrimarySkillType skill : PrimarySkillType.values()) {
                if (!skill.name().equals(typed)) {
                    continue;
                }
                for (SubSkillType subSkill : SubSkillTokens.subSkillsOf(skill)) {
                    final String subToken = SubSkillTokens.token(subSkill);
                    if (subToken.startsWith(remaining)) {
                        builder.suggest(subToken);
                    }
                }
            }
            return builder.buildFuture();
        });
    }

    /** Suggests every skill name (including child skills) for {@code /mcstats <skill>}; no "all". */
    private static SuggestionProvider<CommandSourceStack> skillOnlySuggestions() {
        return SuggestionProviders.of((ctx, builder) -> {
            for (PrimarySkillType skill : PrimarySkillType.values()) {
                builder.suggest(skill.name().toLowerCase(Locale.ROOT));
            }
            return builder.buildFuture();
        });
    }
}
