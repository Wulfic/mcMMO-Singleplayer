package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.subskills.taming.CallOfTheWildType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.text.TextUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Items;

/**
 * mcMMO speaks each player's own language (TODO.md §93 L1). The real client's language option is changed and sent the
 * way its Language screen sends it, the server is seen to receive it, and a Call of the Wild summon (a real sneaking
 * left-click, {@link TamingSummonScenarios}) must put its success line in the chat, read on the client, in the language
 * the server should have chosen: German for {@code de_de}, German for {@code de_at} (no Austrian file: the language's
 * own), English for a language mcMMO does not ship, German for an English client while {@code General.Locale}
 * forces {@code de} (L1), Traditional Chinese for {@code zh_hk} (the alias: two Chinese files, so the region alone
 * cannot choose) and Brazilian Portuguese for {@code pt_pt} (the only Portuguese file) (L2).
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
                speaks("locale.only_file", "pt_pt", null, McLocale.of("pt_BR"), true));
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
