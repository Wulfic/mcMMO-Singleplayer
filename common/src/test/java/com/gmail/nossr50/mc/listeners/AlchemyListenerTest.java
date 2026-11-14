package com.gmail.nossr50.mc.listeners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.skills.alchemy.AlchemyManager;
import com.gmail.nossr50.util.McTestRegistries;
import com.gmail.nossr50.util.player.UserManager;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Concoctions tier half of {@link AlchemyListener} (TODO.md §87.C6c): whose tier a brew, a
 * hand placement and a hopper placement are judged at. {@code AlchemyPotionBrewerTest} pins what a
 * tier allows; this pins which tier is asked.
 *
 * <p>The ingredients are chosen from the shipped {@code potions.yml}: CARROT is tier 2 and not a
 * vanilla ingredient, SUGAR is tier 1. A rank-2 owner therefore separates "the owner's tier was
 * used" from "tier 1 was used" in every test, in both directions.
 */
class AlchemyListenerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    private static final BlockPos STAND_POS = new BlockPos(3, 64, 9);

    private UUID uuid;
    private ServerLevel world;
    private McMMOPlayer mmoPlayer;
    private AlchemyManager alchemy;

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setPotionConfig(new PotionConfig(dataFolder));

        uuid = UUID.randomUUID();
        world = mock(ServerLevel.class);
        alchemy = mock(AlchemyManager.class);
        when(alchemy.getTier()).thenReturn(2);

        final PlatformPlayer platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.getUniqueId()).thenReturn(uuid);
        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        lenient().when(mmoPlayer.getAlchemyManager()).thenReturn(alchemy);
        UserManager.track(mmoPlayer);
    }

    @AfterEach
    void tearDown() {
        UserManager.cleanupPlayer(mmoPlayer);
        // Process-wide statics: the owner map and the ticking-stand record.
        AlchemyListener.clearOwners();
        McMMOMod.setCoreSkillsConfig(null);
        McMMOMod.setPotionConfig(null);
        McMMOMod.setGeneralConfig(null);
    }

    // --- tierOf -------------------------------------------------------------------------------

    @Test
    void noPlayerIsTierOne() {
        assertEquals(1, AlchemyListener.tierOf(null));
    }

    @Test
    void aPlayerBrewsAtTheirConcoctionsRank() {
        assertEquals(2, AlchemyListener.tierOf(mmoPlayer));
    }

    @Test
    void aRankBelowOneReadsAsTierOne() {
        when(alchemy.getTier()).thenReturn(0);
        assertEquals(1, AlchemyListener.tierOf(mmoPlayer));
    }

    @Test
    void alchemySwitchedOffIsTierOne() {
        final CoreSkillsConfig coreSkills = mock(CoreSkillsConfig.class);
        when(coreSkills.isPrimarySkillEnabled(PrimarySkillType.ALCHEMY)).thenReturn(false);
        McMMOMod.setCoreSkillsConfig(coreSkills);
        assertEquals(1, AlchemyListener.tierOf(mmoPlayer),
                "legacy: Concoctions not enabled for the player -> the tier-1 ingredients only");
    }

    // --- by hand ------------------------------------------------------------------------------

    @Test
    void byHandTheClickingPlayersTierDecides() {
        assertTrue(AlchemyListener.mayPlaceByHand(serverPlayer(), new ItemStack(Items.CARROT)),
                "a rank-2 player may put the tier-2 carrot in");
        when(alchemy.getTier()).thenReturn(1);
        assertFalse(AlchemyListener.mayPlaceByHand(serverPlayer(), new ItemStack(Items.CARROT)),
                "a rank-1 player may not");
    }

    @Test
    void byHandTheClientNeverWidensTheSlot() {
        // The client-side copy of the menu: not a ServerPlayer, so vanilla's own answer stands.
        assertFalse(AlchemyListener.mayPlaceByHand(mock(Player.class), new ItemStack(Items.CARROT)));
        assertFalse(AlchemyListener.mayPlaceByHand(null, new ItemStack(Items.CARROT)),
                "a slot whose menu never handed it a player");
    }

    // --- by hopper ----------------------------------------------------------------------------

    @Test
    void byHopperTheStandOwnersTierDecides() {
        assertFalse(AlchemyListener.mayPlaceByHopper(STAND_POS, new ItemStack(Items.CARROT)),
                "nobody has used the stand: tier 1, no carrot");
        assertTrue(AlchemyListener.mayPlaceByHopper(STAND_POS, new ItemStack(Items.SUGAR)),
                "...but the tier-1 ingredients go in");
        claimStand();
        assertTrue(AlchemyListener.mayPlaceByHopper(STAND_POS, new ItemStack(Items.CARROT)),
                "the rank-2 owner's stand takes the carrot");
    }

    @Test
    void enabledForHoppersFalseKeepsHoppersVanillaOnly() {
        claimStand();
        final GeneralConfig config = mock(GeneralConfig.class);
        when(config.getEnabledForHoppers()).thenReturn(false);
        McMMOMod.setGeneralConfig(config);
        assertFalse(AlchemyListener.mayPlaceByHopper(STAND_POS, new ItemStack(Items.CARROT)));
    }

    // --- Prevent_Hopper_Transfer_* (TODO.md §87.E9, E9-M6) -------------------------------------

    @Test
    void preventIngredientsShutsTheStandsIngredientSlotToAutomation(@TempDir Path dataFolder)
            throws Exception {
        // End to end through the applied mixin: the stand's own canPlaceItem, which only automation
        // asks (javap: no brewing-menu slot calls it). Sugar is a tier-1 mcMMO ingredient that the
        // existing widen would otherwise accept, so a "true" here is mcMMO's widen winning over the
        // switch; with the switch honoured it must be "false" before vanilla is consulted at all.
        withGeneralConfig(dataFolder, "Prevent_Hopper_Transfer_Ingredients");
        assertFalse(standAt(STAND_POS).canPlaceItem(3, new ItemStack(Items.SUGAR)),
                "Prevent_Hopper_Transfer_Ingredients: true must keep a hopper out of the ingredient slot");
    }

    @Test
    void preventBottlesShutsTheThreeBottleSlotsToAutomation(@TempDir Path dataFolder) throws Exception {
        withGeneralConfig(dataFolder, "Prevent_Hopper_Transfer_Bottles");
        final BrewingStandBlockEntity stand = standAt(STAND_POS);
        for (int slot = 0; slot < 3; slot++) {
            assertFalse(stand.canPlaceItem(slot, new ItemStack(Items.POTION)),
                    "Prevent_Hopper_Transfer_Bottles: true must keep a hopper out of bottle slot " + slot);
        }
    }

    /** A config.yml with {@code key} switched on, loaded the way the mod loads it. */
    private static void withGeneralConfig(Path dataFolder, String key) throws Exception {
        new GeneralConfig(dataFolder);
        final Path file = dataFolder.resolve("config.yml");
        final String shipped = java.nio.file.Files.readString(file);
        assertTrue(shipped.contains(key + ": false"), "config.yml no longer ships " + key + ": false");
        java.nio.file.Files.writeString(file, shipped.replace(key + ": false", key + ": true"));
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
    }

    /** A real brewing stand in a (mocked) server level, so the mixin's server-side branch runs. */
    private BrewingStandBlockEntity standAt(BlockPos pos) {
        final BrewingStandBlockEntity stand = new BrewingStandBlockEntity(pos,
                net.minecraft.world.level.block.Blocks.BREWING_STAND.defaultBlockState());
        stand.setLevel(world);
        return stand;
    }

    // --- the brew gate before 26.3 (only the slots are passed) ---------------------------------

    @Test
    void aBrewCheckFromTheTickingStandUsesItsOwnersTier() {
        claimStand();
        final NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
        AlchemyListener.recordTickingStand(STAND_POS, items);
        assertEquals(2, AlchemyListener.tierForSlots(items));
    }

    @Test
    void aBrewCheckOnAnyOtherListIsTierOne() {
        claimStand();
        AlchemyListener.recordTickingStand(STAND_POS, NonNullList.withSize(5, ItemStack.EMPTY));
        // Equal contents, a different list: identity is the link, so this must not borrow the owner.
        assertEquals(1, AlchemyListener.tierForSlots(NonNullList.withSize(5, ItemStack.EMPTY)));
    }

    @Test
    void theBrewIsJudgedAtTheOwnersTierAtItsPosition() {
        final NonNullList<ItemStack> carrotOnAwkward = awkwardWith(new ItemStack(Items.CARROT));
        assertFalse(AlchemyListener.isValidBrewAt(STAND_POS, carrotOnAwkward), "unowned: tier 1");
        claimStand();
        assertTrue(AlchemyListener.isValidBrewAt(STAND_POS, carrotOnAwkward), "owned at rank 2");
    }

    private NonNullList<ItemStack> awkwardWith(ItemStack ingredient) {
        final NonNullList<ItemStack> slots = NonNullList.withSize(5, ItemStack.EMPTY);
        slots.set(0, McMMOMod.getPotionConfig().getPotion("POTION_OF_AWKWARD").toItem(1).unwrap());
        slots.set(3, ingredient);
        return slots;
    }

    /** Right-click the stand, the only way it gets an owner. */
    private void claimStand() {
        lenient().when(world.getBlockEntity(STAND_POS)).thenReturn(mock(BrewingStandBlockEntity.class));
        final BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(STAND_POS), Direction.UP, STAND_POS, false);
        assertEquals(InteractionResult.PASS,
                AlchemyListener.onUseBlock(serverPlayer(), world, InteractionHand.MAIN_HAND, hit),
                "claiming a stand must never swallow the click that opens it");
    }

    private ServerPlayer serverPlayer() {
        final ServerPlayer player = mock(ServerPlayer.class);
        lenient().when(player.getUUID()).thenReturn(uuid);
        lenient().when(player.level()).thenReturn(world);
        return player;
    }
}
