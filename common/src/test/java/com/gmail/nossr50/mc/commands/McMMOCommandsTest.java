package com.gmail.nossr50.mc.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.skills.CombatXp;
import com.gmail.nossr50.util.McTestRegistries;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.entity.MobCategory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Pins <em>which</em> mcMMO commands sit behind an op-level check (GitHub #8).
 *
 * <p>{@code /mcrefresh} shipped ungated: any player could clear every super-ability cooldown on
 * demand, which is the entire cost model of the super abilities. It was not gated because nobody
 * re-read the registration list when it was added — so this test walks the registered tree rather
 * than trusting a reviewer to, and {@link McMMOCommands#commandGating()} is the list it walks.
 */
class McMMOCommandsTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private static CommandDispatcher<CommandSourceStack> registered() {
        final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        McMMOCommands.registerAll(dispatcher);
        return dispatcher;
    }

    @Test
    void everyCheatCommandCarriesTheOpGateAndNoOtherCommandDoes() {
        final CommandDispatcher<CommandSourceStack> dispatcher = registered();

        for (Map.Entry<String, Boolean> entry : McMMOCommands.commandGating().entrySet()) {
            final CommandNode<CommandSourceStack> node =
                    dispatcher.getRoot().getChild(entry.getKey());
            assertNotNull(node, "/" + entry.getKey() + " is not registered at all");

            if (entry.getValue()) {
                // PermissionSourcePredicate is a record, so this compares by value: the node must
                // carry the same op-level requirement, not merely some requirement.
                assertEquals(McMMOCommands.CHEAT_COMMAND, node.getRequirement(),
                        "/" + entry.getKey() + " hands out progress or removes a cost and must be "
                                + "behind the op gate");
            } else {
                // Asserted OFF the reference point too. Without this half, gating EVERY command
                // would pass the loop above and quietly make /mcstats an admin command.
                assertNotEquals(McMMOCommands.CHEAT_COMMAND, node.getRequirement(),
                        "/" + entry.getKey() + " is read-only or self-restricting; gating it costs "
                                + "the player a feature and closes no cheat");
            }
        }
    }

    @Test
    void everyRegisteredCommandIsAccountedFor() {
        // The actual defect behind #8 was not a wrong decision about /mcrefresh — it was that a
        // command got registered and the gating question was never asked. A new command that is not
        // in commandGating() fails here, which forces the question to be asked exactly once.
        final Set<String> registeredNames = new TreeSet<>();
        for (CommandNode<CommandSourceStack> node : registered().getRoot().getChildren()) {
            registeredNames.add(node.getName());
        }

        assertEquals(new TreeSet<>(McMMOCommands.commandGating().keySet()), registeredNames,
                "every registered command must have a recorded gating decision");
    }

    /**
     * TODO.md §88.C C.5: {@code /mcmmo inspect} hangs under {@code /mcmmo}, runs bare (the look-at form) and with
     * {@code block|item|entity <id>}, carries no gate (read-only, owner C-D8), and every locale key the command
     * itself prints resolves ({@code LocaleLoader} answers {@code !key!} for a miss rather than throwing).
     */
    @Test
    void inspectIsAnUngatedSubtreeOfMcmmoWithThreeByIdForms() {
        final CommandNode<CommandSourceStack> mcmmo = registered().getRoot().getChild("mcmmo");
        assertNotNull(mcmmo);
        final CommandNode<CommandSourceStack> inspect = mcmmo.getChild("inspect");
        assertNotNull(inspect, "/mcmmo inspect is not registered");
        assertNotNull(inspect.getCommand(), "bare /mcmmo inspect (the look-at form) must execute");
        assertNotEquals(McMMOCommands.CHEAT_COMMAND, inspect.getRequirement(), "inspect is read-only: no op gate");
        for (String subject : List.of("block", "item", "entity")) {
            final CommandNode<CommandSourceStack> branch = inspect.getChild(subject);
            assertNotNull(branch, "/mcmmo inspect " + subject + " is not registered");
            final CommandNode<CommandSourceStack> id = branch.getChild(InspectCommand.ID_ARG);
            assertNotNull(id, "/mcmmo inspect " + subject + " takes an id");
            assertNotNull(id.getCommand(), "/mcmmo inspect " + subject + " <id> must execute");
        }
        for (String key : List.of("Commands.Inspect.Nothing", "Commands.Inspect.NoSession",
                "Commands.Inspect.Subject.Block", "Commands.Inspect.Subject.Item", "Commands.Inspect.Subject.Entity")) {
            assertFalse(LocaleLoader.getString(McLocale.ENGLISH, key).startsWith("!"), key + " has no locale string");
        }
        assertFalse(LocaleLoader.getString(McLocale.ENGLISH, "Commands.Inspect.Unknown", "block", "x:y").contains("!"));
    }

    @Test
    void aSpawnCategoryEstimatesTheCombatCategory() {
        assertEquals(CombatXp.MobCategory.MONSTER, InspectCommand.estimate(MobCategory.MONSTER));
        assertEquals(CombatXp.MobCategory.ANIMAL, InspectCommand.estimate(MobCategory.CREATURE));
        assertEquals(CombatXp.MobCategory.OTHER, InspectCommand.estimate(MobCategory.MISC));
    }

    /**
     * A-5. {@code /mcstats agility} must answer <em>"the skill was retired, here is where its perks
     * went"</em> rather than <em>"Unknown skill"</em>.
     *
     * <p>Three properties, and the middle one is the one worth having:
     *
     * <ol>
     *   <li><b>The row exists.</b> Deleting it goes red rather than silently regressing a player
     *       who levelled Agility for weeks back to an error message.</li>
     *   <li><b>⚠️ No token in the table names a LIVE skill.</b> The branch is checked ahead of
     *       {@code matchSkill}, so a row added for a skill that still exists would shadow it: the
     *       real screen stops rendering and the player is told their working skill was retired.
     *       Nothing else in the codebase would notice.</li>
     *   <li><b>The locale key resolves.</b> {@code LocaleLoader} answers {@code !key!} for a miss
     *       rather than throwing, so a typo'd or deleted key ships as literal punctuation in chat.
     *       These keys are literals in a table — no enum-derived completeness check covers them.</li>
     * </ol>
     */
    @Test
    void everyRetiredSkillNamesALiveLocaleStringAndNoLiveSkill() {
        final Map<String, String> retired = McMMOCommands.retiredSkills();

        assertTrue(retired.containsKey("agility"),
                "Agility was retired 2026-08-17; typing its name must still explain where Fleet "
                        + "Footed and Second Wind went, not answer \"Unknown skill\"");

        for (Map.Entry<String, String> entry : retired.entrySet()) {
            final String token = entry.getKey();
            assertEquals(token.toLowerCase(Locale.ROOT), token,
                    "the table is looked up with a lower-cased token, so its keys must be lower case");

            for (PrimarySkillType live : PrimarySkillType.values()) {
                assertNotEquals(live.name().toLowerCase(Locale.ROOT), token,
                        "/mcstats " + token + " would report a LIVE skill as retired and never "
                                + "render its screen -- the retired branch runs before matchSkill");
            }

            final String message = LocaleLoader.getString(McLocale.ENGLISH, entry.getValue());
            assertFalse(message.startsWith("!") && message.endsWith("!"),
                    entry.getValue() + " does not resolve; LocaleLoader returned " + message);
            for (String parent : List.of("Parkour", "Swimming", "Flying")) {
                assertTrue(message.contains(parent),
                        "the retirement message must say where the perks went; " + parent
                                + " is missing from: " + message);
            }
        }
    }

    /**
     * TODO.md 88.A: {@code /<skill>} for every skill, children included, walked from {@code values()} so a new skill
     * cannot go without its command. Each carries {@code keep} like {@code /mcstats <skill>}, and none is op-gated.
     */
    @Test
    void everySkillHasItsOwnUngatedCommandWithKeep() {
        final CommandDispatcher<CommandSourceStack> dispatcher = registered();
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            final String name = skill.name().toLowerCase(Locale.ROOT);
            final CommandNode<CommandSourceStack> node = dispatcher.getRoot().getChild(name);
            assertNotNull(node, "/" + name + " is not registered (TODO.md 88.A)");
            assertNotNull(node.getCommand(), "/" + name + " does nothing on its own; it must render the skill screen");
            assertNotNull(node.getChild("keep"), "/" + name + " keep is missing; /mcstats " + name + " keep has it");
            assertNotEquals(McMMOCommands.CHEAT_COMMAND, node.getRequirement(), "/" + name + " is read-only");
        }
    }

    /**
     * TODO.md 88.A: the plugin's {@code /acrobatics} and 1.x's {@code /agility} answer where the skill went instead of
     * "Unknown command". A retired name has no XP to echo, so it carries no {@code keep}.
     */
    @Test
    void retiredSkillNamesAreCommandsTooWithoutKeep() {
        final CommandDispatcher<CommandSourceStack> dispatcher = registered();
        assertTrue(McMMOCommands.retiredSkills().containsKey("acrobatics"),
                "the server plugin's /acrobatics must answer where Roll and Dodge went (TODO.md 88.A)");
        for (String retired : McMMOCommands.retiredSkills().keySet()) {
            final CommandNode<CommandSourceStack> node = dispatcher.getRoot().getChild(retired);
            assertNotNull(node, "/" + retired + " is not registered");
            assertNotNull(node.getCommand(), "/" + retired + " must print its retirement line");
            assertTrue(node.getChildren().isEmpty(), "/" + retired + " has sub-commands it cannot honour");
        }
    }

    /**
     * TODO.md 88.A, the collision rule: a name Minecraft or another mod registered first is left exactly as it was.
     * Brigadier merges a second registration into the first node and replaces its command, so registering over it would
     * silently break the other mod's command. The other skills must still register.
     */
    @Test
    void aSkillNameAlreadyTakenIsLeftAloneAndTheRestStillRegister() {
        final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        final Command<CommandSourceStack> foreign = ctx -> 42;
        dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal("fishing")
                .executes(foreign));
        final CommandNode<CommandSourceStack> before = dispatcher.getRoot().getChild("fishing");

        McMMOCommands.registerAll(dispatcher);

        final CommandNode<CommandSourceStack> after = dispatcher.getRoot().getChild("fishing");
        assertSame(before, after, "the foreign /fishing node was replaced");
        assertSame(foreign, after.getCommand(), "mcMMO overrode the other mod's /fishing command");
        assertTrue(after.getChildren().isEmpty(), "mcMMO grafted sub-commands onto the other mod's /fishing: "
                + after.getChildren());
        assertNotNull(dispatcher.getRoot().getChild("mining"), "one taken name stopped the other skills registering");
        assertNotNull(dispatcher.getRoot().getChild("mcstats"), "one taken name stopped /mcstats registering");
    }

    /**
     * TODO.md 85.R-am ruling 22: a disabled skill's hint named its {@code coreskills.yml} key, which settings.toml
     * overrides, so the player was sent to a key that does nothing. The key is spelled out here, not looked up, and
     * must be one that has shipped ({@code settings-ids.txt}).
     */
    @Test
    void aDisabledSkillsHintNamesItsSettingsTomlKeyNotTheIgnoredYamlKey() throws IOException {
        final Set<String> shipped = new TreeSet<>();
        try (InputStream in = McMMOCommandsTest.class.getResourceAsStream("/settings-ids.txt")) {
            assertNotNull(in, "settings-ids.txt is missing from the test resources");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    shipped.add(line.strip());
                }
            }
        }
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            final String key = "skills." + skill.name().toLowerCase(Locale.ROOT) + "_enabled";
            assertTrue(shipped.contains(key), key + " is not a settings.toml key that has shipped");
            final String hint = McMMOCommands.reEnableHint(McLocale.ENGLISH, skill, 12);
            assertTrue(hint.contains("'" + key + "' in config/mcmmo/settings.toml"),
                    skill + "'s hint does not name " + key + " in settings.toml: " + hint);
            assertFalse(hint.contains(".yml"), skill + "'s hint names a YAML file the TOML overrides: " + hint);
            assertTrue(hint.contains("(12)"), skill + "'s hint lost the player's level: " + hint);
        }
    }

    /**
     * TODO.md 88.D: {@code /mining blast-mining} and {@code /mcstats mining blast-mining}. Both spellings come from one
     * builder, and this walks both trees for every skill, so neither can lose the argument without failing here.
     */
    @Test
    void everySkillScreenTakesASubSkillInBothSpellings() {
        final CommandDispatcher<CommandSourceStack> dispatcher = registered();
        final CommandNode<CommandSourceStack> mcstatsSkill =
                dispatcher.getRoot().getChild("mcstats").getChild("skill");
        assertNotNull(mcstatsSkill, "/mcstats <skill> is missing");
        final List<CommandNode<CommandSourceStack>> screens = new ArrayList<>(List.of(mcstatsSkill));
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            screens.add(dispatcher.getRoot().getChild(skill.name().toLowerCase(Locale.ROOT)));
        }
        assertEquals(PrimarySkillType.values().length + 1, screens.size());
        for (CommandNode<CommandSourceStack> screen : screens) {
            final CommandNode<CommandSourceStack> subSkill = screen.getChild(McMMOCommands.SUB_SKILL_ARG);
            assertNotNull(subSkill, screen.getUsageText() + " has no <" + McMMOCommands.SUB_SKILL_ARG + "> argument");
            assertNotNull(subSkill.getCommand(), screen.getUsageText() + " <sub-skill> does nothing");
            assertNotNull(screen.getChild("keep"), screen.getUsageText() + " lost keep beside the sub-skill argument");
        }
    }

    /** TODO.md 88.D, ruling 22's rule for Limit Break's page: name the settings.toml key, never the overridden YAML. */
    @Test
    void limitBreaksSwitchNamesItsSettingsTomlKey() {
        final String where = McMMOCommands.limitBreakSwitch(McLocale.ENGLISH);
        assertEquals("'abilities.skills_general_limit_break_allow_pve' in config/mcmmo/settings.toml", where);
    }
}
