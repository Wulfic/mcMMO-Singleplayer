package com.gmail.nossr50.util.player;

import static org.mockito.Mockito.lenient;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.datatypes.interactions.NotificationType;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.util.skills.RankCacheTestSupport;
import com.gmail.nossr50.util.skills.RankUtils;
import com.gmail.nossr50.util.text.StringUtils;
import java.nio.file.Path;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Proves the singleplayer {@link NotificationManager} routing against the real bundled
 * {@code advanced.yml} {@code Feedback.ActionBarNotifications} section:
 * <ul>
 *   <li>{@code AbilityCoolDown}: Enabled=true, copy-to-chat=false → action bar only.</li>
 *   <li>{@code SubSkillUnlocked}: Enabled=true, copy-to-chat=true → action bar + chat copy.</li>
 *   <li>{@code SubSkillFailed}: Enabled=false → system chat only.</li>
 * </ul>
 * plus the {@code useChatNotifications()} no-op gate.
 */
class NotificationManagerTest {

    private McMMOPlayer mmoPlayer;
    private PlatformPlayer platformPlayer;

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        // sendPlayerUnlockNotification resolves the current rank via RankUtils, which reads RankConfig;
        // RankConfig in turn reads GeneralConfig to pick the RetroMode vs Standard rank column.
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));

        // 🔑 RankUtils caches unlock levels in a STATIC map shared by the whole fork, and whichever
        // test class touches ranks first warms it while ITS configs are still bound. Without this
        // reset the three null-player tests below cannot prove their "reads no config" half:
        // getRank returns straight out of the warm map and never reaches getRankUnlockLevel() ->
        // McMMOMod.getRankConfig(), so hoisting that read above the null guard SURVIVES. Measured
        // in §74, fixed in §77. Which sibling warmed it is decided by Gradle's non-deterministic
        // fork assignment, so the strength of those guards was a coin flip nobody was tossing.
        //
        // ⚠️ Resetting here rather than inside the three tests on purpose: it makes the WHOLE class
        // independent of fork order instead of patching the three cases that happen to care today.
        // Cold is the fresh-JVM default and the configs above are bound, so the tests that DO read
        // ranks simply rebuild the map.
        RankCacheTestSupport.resetRankCache();

        platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.locale()).thenReturn(McLocale.ENGLISH);
        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        when(mmoPlayer.useChatNotifications()).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);
    }

    @Test
    void actionBarTypeWithoutCopyGoesToActionBarOnly() {
        String expected = LocaleLoader.getString(McLocale.ENGLISH, "Skills.TooTired", "5");

        NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.ABILITY_COOLDOWN,
                "Skills.TooTired", "5");

        verify(platformPlayer).sendActionBar(expected);
        verify(platformPlayer, never()).sendMessage(expected);
    }

    @Test
    void actionBarTypeWithCopyAlsoGoesToChat() {
        String expected = LocaleLoader.getString(McLocale.ENGLISH, "Skills.TooTired", "3");

        NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.SUBSKILL_UNLOCKED,
                "Skills.TooTired", "3");

        verify(platformPlayer).sendActionBar(expected);
        verify(platformPlayer).sendMessage(expected);
    }

    @Test
    void systemTypeGoesToChatOnly() {
        String expected = LocaleLoader.getString(McLocale.ENGLISH, "Skills.TooTired", "9");

        NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.SUBSKILL_MESSAGE_FAILED,
                "Skills.TooTired", "9");

        verify(platformPlayer).sendMessage(expected);
        verify(platformPlayer, never()).sendActionBar(expected);
    }

    @Test
    void noNotificationsWhenChatNotificationsDisabled() {
        when(mmoPlayer.useChatNotifications()).thenReturn(false);

        NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.ABILITY_COOLDOWN,
                "Skills.TooTired", "5");

        verifyNoInteractions(platformPlayer);
    }

    @Test
    void nullPlayerIsANoOp() {
        // The configs are UNBOUND on purpose, and that is the whole assertion. Binding
        // them (as setUp does) makes this test vacuous: hoisting the getAdvancedConfig()
        // read above the null guard in sendPlayerInformation was measured to leave the
        // class GREEN at 12/0/0. Unbound, that same defect is an NPE and reddens here.
        // This is the GitHub #14 shape -- a joining client has no configs and never will,
        // so any config read reached before the guard crashes for that player.
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);

        assertDoesNotThrow(() -> NotificationManager.sendPlayerInformation(null,
                NotificationType.ABILITY_COOLDOWN, "Skills.TooTired", "5"));
    }

    @Test
    void chatOnlyBypassesActionBarRouting() {
        String expected = LocaleLoader.getString(McLocale.ENGLISH, "Skills.TooTired", "2");

        NotificationManager.sendPlayerInformationChatOnly(mmoPlayer, "Skills.TooTired", "2");

        verify(platformPlayer).sendMessage(expected);
        verify(platformPlayer, never()).sendActionBar(expected);
    }

    @Test
    void unlockNotificationSendsSkillUnlockMessageToChat() {
        SubSkillType subSkillType = SubSkillType.PARKOUR_DODGE;
        // Build the expectation from the same inputs the manager uses, so the assertion is robust to
        // the concrete rank the (unstubbed) player resolves to.
        String expected = LocaleLoader.getString(McLocale.ENGLISH, "JSON.SkillUnlockMessage",
                subSkillType.getLocaleName(McLocale.ENGLISH), RankUtils.getRank(mmoPlayer, subSkillType));

        NotificationManager.sendPlayerUnlockNotification(mmoPlayer, subSkillType);

        verify(platformPlayer).sendMessage(expected);
        // The action bar is never used for unlock notifications (chat only, plus a sound).
        verify(platformPlayer, never()).sendActionBar(expected);
    }

    @Test
    void unlockNotificationIsNoOpWhenChatNotificationsDisabled() {
        when(mmoPlayer.useChatNotifications()).thenReturn(false);

        NotificationManager.sendPlayerUnlockNotification(mmoPlayer, SubSkillType.PARKOUR_DODGE);

        // Gated before both the message and the unlock sound.
        verifyNoInteractions(platformPlayer);
    }

    @Test
    void unlockNotificationIsNoOpForNullPlayer() {
        // Configs UNBOUND on purpose -- see nullPlayerIsANoOp for why binding them makes
        // this vacuous. sendPlayerUnlockNotification reaches RankUtils, which reads
        // RankConfig, which reads GeneralConfig, so this path has THREE config reads that
        // must all sit behind the null guard.
        //
        // 🔑 Unbinding them is NOT sufficient on its own, and §74 measured that the hard way:
        // RankUtils' static rank cache made the config read unreachable no matter where the null
        // guard sat, so this assertion was one-sided for as long as it existed. setUp's
        // RankCacheTestSupport.resetRankCache() is the other half -- WITHOUT IT, hoisting
        // RankUtils.getRank(...) above the guard in sendPlayerUnlockNotification SURVIVES; with
        // it, that mutation reddens this test. Proven both ways in §77. Do not drop the reset.
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);

        assertDoesNotThrow(() -> NotificationManager.sendPlayerUnlockNotification(
                null, SubSkillType.PARKOUR_DODGE));
    }

    @Test
    void levelUpNotificationRoutesToActionBarAndChatCopy() {
        // advanced.yml LevelUps: Enabled=true (action bar), SendCopyOfMessageToChat=true.
        PrimarySkillType skill = PrimarySkillType.MINING;
        String skillName =
                LocaleLoader.getString(McLocale.ENGLISH, "Overhaul.Name." + StringUtils.getCapitalized(skill.toString()));
        String expected = LocaleLoader.getString(McLocale.ENGLISH, "Overhaul.Levelup", skillName, 1, 2);

        NotificationManager.sendPlayerLevelUpNotification(mmoPlayer, skill, 1, 2);

        verify(platformPlayer).sendActionBar(expected);
        verify(platformPlayer).sendMessage(expected);
    }

    @Test
    void levelUpNotificationIsNoOpWhenChatNotificationsDisabled() {
        when(mmoPlayer.useChatNotifications()).thenReturn(false);

        NotificationManager.sendPlayerLevelUpNotification(mmoPlayer, PrimarySkillType.MINING, 1, 2);

        verifyNoInteractions(platformPlayer);
    }

    @Test
    void levelUpNotificationIsNoOpForNullPlayer() {
        // Configs UNBOUND on purpose -- see nullPlayerIsANoOp.
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);

        assertDoesNotThrow(() -> NotificationManager.sendPlayerLevelUpNotification(
                null, PrimarySkillType.MINING, 1, 2));
    }
}
