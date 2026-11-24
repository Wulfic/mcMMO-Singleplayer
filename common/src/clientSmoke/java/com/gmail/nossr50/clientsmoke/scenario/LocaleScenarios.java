package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.subskills.taming.CallOfTheWildType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.text.TextUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * mcMMO speaks each player's own language (TODO.md §93 L1). The real client's language option is changed and sent the
 * way its Language screen sends it, the server is seen to receive it, and a Call of the Wild summon (a real sneaking
 * left-click, {@link TamingSummonScenarios}) must put its success line in the chat, read on the client, in the language
 * the server should have chosen: German for {@code de_de}, German for {@code de_at} (no Austrian file: the language's
 * own), English for a language mcMMO does not ship, German for an English client while {@code General.Locale}
 * forces {@code de} (L1), Traditional Chinese for {@code zh_hk} (the alias: two Chinese files, so the region alone
 * cannot choose) and Brazilian Portuguese for {@code pt_pt} (the only Portuguese file) (L2). And a milestone plaque,
 * which the CLIENT renders from mcMMO's lang files, reads upstream's German sub-skill name for {@code de_de} (L3).
 *
 * <p>Every expected line is built from an EXPLICIT locale, never from the player's resolved one: built from the
 * player's, a server that ignored the client would expect English and see English, and pass. Each German line is also
 * checked to differ from the English one, so a translation that is missing (and so reads English) cannot pass as
 * German. Under the unhooked control mcMMO never hears the strike: no wolf, no line, FAIL.
 */
final class LocaleScenarios {

    private static final String WOLF = CallOfTheWildType.WOLF.getConfigEntityTypeEntry();
    /** A language Minecraft has and upstream mcMMO does not translate (so no locale file will ever cover it). */
    static final String UNSHIPPED = "is_is";

    private LocaleScenarios() {
    }

    static List<Scenario> all() {
        return List.of(
                speaks("locale.client_language", "de_de", null, McLocale.of("de_de"), true),
                speaks("locale.region_fallback", "de_at", null, McLocale.of("de"), true),
                speaks("locale.unknown", UNSHIPPED, null, McLocale.ENGLISH, false),
                speaks("locale.forced", "en_us", "de", McLocale.of("de"), true),
                // L2: the two tiers no German code reaches, each against a real shipped file.
                speaks("locale.alias", "zh_hk", null, McLocale.of("zh_TW"), true),
                speaks("locale.only_file", "pt_pt", null, McLocale.of("pt_BR"), true),
                // L3: a plaque the client renders from mcMMO's lang files.
                plaque());
    }

    // --- L3: a milestone plaque in the client's language -------------------------------------------------------------

    private static final SubSkillType PLAQUE_SUB_SKILL = SubSkillType.MINING_SUPER_BREAKER;
    private static final Identifier PLAQUE = Identifier.fromNamespaceAndPath(McMMOMod.MOD_ID,
            "milestone/rank/" + PLAQUE_SUB_SKILL.name().toLowerCase(Locale.ROOT) + "/unlocked");
    private static final int PLAQUE_TICKS = 100;

    /**
     * Mining one XP short of Super Breaker's unlock level, a real stone block broken by the real client: mcMMO grants
     * the rank plaque and the client receives it. Its title, rendered against a language the client builds from its
     * OWN resource manager (so from this loader's packing of mcMMO's jar) for {@code en_us} + {@code de_de}, reads
     * upstream's German sub-skill name and differs from English; for {@code en_us} alone it reads exactly
     * "Super Breaker Unlocked". The plaque is revoked first, so one an earlier scenario earned cannot pass this.
     * The language is injected for the render and restored, not chosen on the Language screen (vanilla's menu; a
     * resource reload per scenario costs seconds and proves nothing of mcMMO's).
     */
    private static Scenario plaque() {
        return new Scenario("locale.advancement", "the unhooked control: the break pays no XP, no plaque arrives",
                List.of(
                Step.server("the plaque not yet earned", ctx -> {
                    final AdvancementHolder holder = ctx.server().getAdvancements().get(PLAQUE);
                    require(holder != null, "mcMMO's data pack has no " + PLAQUE);
                    final AdvancementProgress progress = ctx.player().getAdvancements().getOrStartProgress(holder);
                    for (String criterion : progress.getCompletedCriteria()) {
                        ctx.player().getAdvancements().revoke(holder, criterion);
                    }
                }),
                Step.untilClient("the client no longer has the plaque",
                        ctx -> clientAdvancements(ctx).get(PLAQUE) == null, PLAQUE_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.server("Mining one XP short of Super Breaker, a stone block, a pickaxe", ctx -> {
                    final int unlock = TamingSummonScenarios.unlock(PLAQUE_SUB_SKILL);
                    require(unlock > 1, "Super Breaker unlocks at level " + unlock + ": nothing to cross");
                    require(McMMOMod.getGeneralConfig().getMilestoneAdvancementsEnabled(),
                            "milestone advancements are switched off in this run's config");
                    ctx.setLevel(PrimarySkillType.MINING, unlock - 1);
                    ctx.profile().setSkillXpLevel(PrimarySkillType.MINING,
                            ctx.profile().getXpToLevel(PrimarySkillType.MINING) - 0.01F);
                    BlockSweeps.placeAlone(ctx, BlockSweeps.first(ctx), Blocks.STONE);
                    ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                }),
                Actions.breakBlock("break the stone", BlockSweeps::first, BlockSweeps.FACE),
                Step.untilClient("the Super Breaker plaque reaches the client",
                        ctx -> clientAdvancements(ctx).get(PLAQUE) != null, PLAQUE_TICKS, Verdict.Kind.FAIL),
                Step.client("its title in German and in English", ctx -> {
                    final Component title = title(clientAdvancements(ctx).get(PLAQUE));
                    final ResourceManager resources = ctx.minecraft().getResourceManager();
                    final String german = render(title, net.minecraft.client.resources.language.ClientLanguage
                            .loadFrom(resources, List.of("en_us", "de_de"), false));
                    final String english = render(title, net.minecraft.client.resources.language.ClientLanguage
                            .loadFrom(resources, List.of("en_us"), false));
                    final String germanName = PLAQUE_SUB_SKILL.getLocaleName(McLocale.of("de"));
                    final String englishName = PLAQUE_SUB_SKILL.getLocaleName(McLocale.ENGLISH);
                    require(!germanName.equals(englishName), "mcMMO has no German name for " + PLAQUE_SUB_SKILL
                            + ": this scenario would prove nothing");
                    check(english.equals(englishName + " Unlocked"), "in English the plaque reads \"" + english
                            + "\", not \"" + englishName + " Unlocked\"");
                    check(german.contains(germanName) && !german.equals(english), "in German the plaque reads \""
                            + german + "\": it should name \"" + germanName + "\" (de_de.json missing from the jar, "
                            + "or the title is not a translation)");
                })));
    }

    private static ClientAdvancements clientAdvancements(ScenarioContext ctx) {
        final ClientPacketListener connection = ctx.minecraft().getConnection();
        require(connection != null, "the client has no connection");
        return connection.getAdvancements();
    }

    private static Component title(AdvancementHolder holder) {
        final DisplayInfo display = holder.value().display().orElseThrow(
                () -> new IllegalStateException(PLAQUE + " has no display"));
        //? if >=26.3 {
        return display.title();
        //?} else {
        /*return display.getTitle();
        *///?}
    }

    /** {@code text} as the client reads it in {@code language}; the client's own language is put back after. */
    private static String render(Component text, Language language) {
        final Language previous = Language.getInstance();
        try {
            Language.inject(language);
            return text.getString();
        } finally {
            Language.inject(previous);
        }
    }

    /** The success line for one summoned wolf, as the client shows it, in {@code locale}. */
    private static String successLine(McLocale locale) {
        final String wolf = CallOfTheWildType.WOLF.getDisplayName(locale);
        final int lifespan = McMMOMod.getGeneralConfig().getTamingCOTWLength(WOLF);
        final String text = lifespan > 0
                ? LocaleLoader.getString(locale, "Taming.Summon.COTW.Success.WithLifespan", wolf,
                        String.valueOf(lifespan))
                : LocaleLoader.getString(locale, "Taming.Summon.COTW.Success.WithoutLifespan", wolf);
        return TextUtils.toText(text).getString();
    }

    /**
     * The client reports {@code clientCode}; with {@code forced} (else {@code auto}) as {@code General.Locale}, the
     * summon's line must read in {@code expected}; {@code translated} says it must differ from English.
     */
    private static Scenario speaks(String id, String clientCode, String forced, McLocale expected,
            boolean translated) {
        final String key = id + ".summon";
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingSummonScenarios::arena));
        steps.add(TamingSummonScenarios.hold("the summon bones", Items.BONE, ctx -> TamingSummonScenarios.cost(WOLF)));
        steps.add(Step.server("Call of the Wild unlocked", ctx -> ctx.setLevel(PrimarySkillType.TAMING,
                TamingSummonScenarios.unlock(SubSkillType.TAMING_CALL_OF_THE_WILD))));
        steps.add(ClientLanguage.set(clientCode));
        if (forced != null) {
            steps.add(Step.server("General.Locale forces " + forced, ctx -> ConfigOverrides.setGeneral(
                    "General.Locale", forced, () -> forced.equals(McMMOMod.getGeneralConfig().getLocaleSetting()))));
        }
        steps.add(Step.server("the line the player must read", ctx -> {
            final String line = successLine(expected);
            final String english = successLine(McLocale.ENGLISH);
            if (translated) {
                check(!line.equals(english), id + ": the expected line is the English one (\"" + english
                        + "\"): its translation is missing, so this scenario would prove nothing");
            } else {
                check(line.equals(english), id + ": the expected line is not English: \"" + line + "\"");
            }
            ctx.remember(key + ".success", line);
        }));
        steps.add(TamingSummonScenarios.summon("summon a wolf", key, Wolf.class));
        steps.add(TamingSummonScenarios.oneAppears("one wolf comes", key, Wolf.class));
        steps.add(TamingSummonScenarios.chatArrives("the success line, in the expected language", key + ".chat",
                key + ".success"));
        return new Scenario(id, "the unhooked control: no wolf comes, so no line in any language", steps);
    }
}
