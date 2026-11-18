package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.player.UniqueDataType;
import com.gmail.nossr50.datatypes.skills.subskills.taming.PetCombatMode;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Taming's pet combat mode in game (TODO.md §92 M2, the play-test that had only ever been unit tests): the reach fix
 * (a passive wolf closes on what its owner shot past vanilla's 16-block follow range), the stance gesture (sneak +
 * right-click your pet with a bone, through the client's own keys) and aggressive acquisition, with its passive twin.
 *
 * <p>Under the unhooked control every attribute write is 0 ({@code ControlAttributeProbeMixin}, so the wolf keeps
 * vanilla's reach), the useEntity forward is cut (the click reaches vanilla, which sits the wolf) and
 * {@code ControlPetCombatProbeMixin} cancels the aggressive pick: every scenario here FAILS there.
 */
final class TamingPetScenarios {

    private static final String SHOT = "taming.pet.shot";
    private static final int TIMEOUT_TICKS = 20 * 120;
    /** Past a wolf's base follow range (16), inside mcMMO's default engage range (32). */
    private static final double REACH = 25.0D;
    /** Inside the default aggressive radius (32) and vanilla's follow range alike. */
    private static final double NEAR = 8.0D;
    /** From the strike, or the arena, to the first bite. A wolf covers 25 blocks in about 5 s. */
    private static final int BITE_TICKS = 20 * 20;
    /** How long the passive twin watches a zombie the wolf must leave alone: ten sweeps. */
    private static final int LEFT_ALONE_TICKS = 20 * 10;
    /** A click's effect reaches the server inside this, or the click never arrived (INCONCLUSIVE). */
    private static final int CLICK_TICKS = 60;
    private static final int FULL_DRAW = 25;
    /** How far inside the engage range the wolf must be at the strike: its first steps can take it a little back. */
    private static final double ENGAGE_MARGIN = 2.0D;

    private TamingPetScenarios() {
    }

    static List<Scenario> all() {
        return List.of(reach(), stance(), aggressive());
    }

    // --- the world --------------------------------------------------------------------------------------------------

    /** Server thread: zombies exist (the runner's reset leaves PEACEFUL), the lane is clear, the player fireproof. */
    private static void hostileArena(ScenarioContext ctx) {
        ctx.server().setDifficulty(Difficulty.NORMAL, true);
        ctx.player().addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        Mobs.clearLane(ctx);
    }

    /** Server thread: the player's stance, written where the gesture writes it. */
    static void setStance(ScenarioContext ctx, PetCombatMode mode) {
        ctx.profile().setUniqueData(UniqueDataType.PET_COMBAT_MODE, mode.storedValue());
    }

    private static PetCombatMode stance(ScenarioContext ctx) {
        return ctx.mmo().getTamingManager().getPetCombatMode();
    }

    /**
     * Server thread: the player's tamed, standing wolf at full health, {@code dx} / {@code dz} from the arena origin.
     * {@code ai}: a wolf that must walk and fight keeps its AI; one that must stay in the crosshair has none (a click
     * still reaches {@code mobInteract} without it).
     */
    private static Wolf pet(ScenarioContext ctx, double dx, double dz, boolean ai) {
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type("wolf"), EntitySpawnReason.NATURAL, 2.0D);
        require(living instanceof Wolf, "a wolf is not a Wolf here");
        final Wolf wolf = (Wolf) living;
        wolf.setTame(true, true);
        wolf.setOwner(ctx.player());
        require(wolf.isOwnedBy(ctx.player()), "the wolf is not the player's");
        wolf.setNoAi(!ai);
        wolf.setOrderedToSit(false);
        wolf.setInSittingPose(false);
        wolf.setHealth(wolf.getMaxHealth());
        final BlockPos origin = ctx.origin();
        wolf.snapTo(origin.getX() + 0.5D + dx, origin.getY(), origin.getZ() + 0.5D + dz, -90.0F, 0.0F);
        return wolf;
    }

    /** Server thread: a NoAI zombie {@code range} blocks down the lane, immune to daylight's fire. */
    private static LivingEntity zombie(ScenarioContext ctx, double range) {
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL, range);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        return living;
    }

    /** The wolf's last blow landed on the zombie: the bite this file waits for. */
    private static boolean bitten(LivingEntity zombie, Wolf wolf) {
        return zombie.getLastHurtByMob() == wolf
                || (zombie.getLastDamageSource() != null && zombie.getLastDamageSource().getEntity() == wolf);
    }

    /** What the wolf is doing, for a verdict: where it is, what it holds, and the reach it has. */
    private static String wolfState(Wolf wolf, LivingEntity zombie) {
        final AttributeInstance follow = wolf.getAttribute(Attributes.FOLLOW_RANGE);
        return String.format("wolf %.1f blocks from the zombie, target %s, follow range %s (base %s), zombie %.1f / %.1f",
                wolf.distanceTo(zombie), wolf.getTarget() == null ? "none" : Mobs.name(wolf.getTarget().getType()),
                follow == null ? "-" : follow.getValue(), follow == null ? "-" : follow.getBaseValue(),
                zombie.getHealth(), zombie.getMaxHealth());
    }

    // --- the reach fix ----------------------------------------------------------------------------------------------

    /**
     * Passive stance, a wolf at the player's heels and a zombie 25 blocks down the lane: the player shoots it, and the
     * wolf must close and bite it. A wolf's base follow range is 16, and vanilla's {@code TargetGoal} drops a target
     * past it the tick after taking it, so this is mcMMO's engage range or nothing.
     */
    static Scenario reach() {
        final Wolf[] wolf = new Wolf[1];
        final LivingEntity[] zombie = new LivingEntity[1];
        final long[] struckAt = new long[1];
        final Chase chase = new Chase();
        return new Scenario("taming.pet.reach", "under the control the wolf keeps vanilla's 16-block reach and stays",
                TIMEOUT_TICKS, List.of(
                Step.server("the arena: a passive stance, a wolf at the heels, a zombie 25 blocks down the lane", ctx -> {
                    hostileArena(ctx);
                    setStance(ctx, PetCombatMode.PASSIVE);
                    zombie[0] = zombie(ctx, REACH);
                    wolf[0] = pet(ctx, -2.0D, 2.0D, true);
                }),
                Step.waitTicks(20),
                Step.server("the wolf holds no target before the shot, and is back at the heels", ctx -> {
                    require(wolf[0].getTarget() == null, "the wolf already targets " + wolf[0].getTarget());
                    heel(ctx, wolf[0]);
                }),
                Ranged.shot("shoot the zombie", SHOT, ctx -> zombie[0],
                        Ranged.Launcher.bow("a bow, full draw", FULL_DRAW, arrows())),
                Step.server("the strike", ctx -> {
                    struckAt[0] = ctx.level().getGameTime();
                    require(zombie[0].isAlive(), "the arrow killed the zombie; nothing is left to close on");
                    // A wolf with AI wanders while the bow is drawn. One that strayed past the engage range is out of
                    // reach by the configured design, so the strike would test where it wandered, not the fix.
                    final double engage = McMMOMod.getGeneralConfig().getPetEngageRange();
                    require(wolf[0].distanceTo(zombie[0]) <= engage - ENGAGE_MARGIN, String.format(
                            "the wolf strayed to %.1f blocks from the zombie before the strike (engage range %.0f)",
                            wolf[0].distanceTo(zombie[0]), engage));
                    chase.start(ctx, wolf[0], zombie[0]);
                    ctx.note(String.format("struck at %.1f blocks; %s", ctx.player().distanceTo(zombie[0]),
                            wolfState(wolf[0], zombie[0])));
                }),
                Step.untilServer("the wolf closes on the zombie and bites it", ctx -> {
                    chase.sample(ctx, wolf[0], zombie[0]);
                    return bitten(zombie[0], wolf[0]);
                }, BITE_TICKS, Verdict.Kind.FAIL, () -> wolfState(wolf[0], zombie[0]) + "; " + chase),
                Step.server("scored", ctx -> {
                    ctx.note("bitten " + (ctx.level().getGameTime() - struckAt[0]) + " ticks after the strike; " + chase);
                    zombie[0].discard();
                    wolf[0].discard();
                })));
    }

    /**
     * What the wolf did between the strike and the verdict, per server tick: when it first took a target and for how
     * many ticks it held one, the highest follow range it had, its closest approach, and its distance every second.
     * A reach failure prints all of it (TODO.md §92 M2: one fixed run passed and the next failed with no clue).
     */
    private static final class Chase {
        private long start;
        private String owner = "";
        private long firstTarget = -1;
        private int targetTicks;
        private double maxFollow;
        private double closest = Double.MAX_VALUE;
        private final StringBuilder trace = new StringBuilder();

        void start(ScenarioContext ctx, Wolf wolf, LivingEntity zombie) {
            start = ctx.level().getGameTime();
            final LivingEntity hurt = ctx.player().getLastHurtMob();
            owner = "owner last hurt " + (hurt == zombie ? "the zombie" : hurt == null ? "nothing" : Mobs.name(hurt.getType()))
                    + " at " + ctx.player().getLastHurtMobTimestamp() + " (player tick " + ctx.player().tickCount + ")"
                    + String.format(", wolf %.1f from the player, sit %s", wolf.distanceTo(ctx.player()),
                    wolf.isOrderedToSit());
        }

        void sample(ScenarioContext ctx, Wolf wolf, LivingEntity zombie) {
            final long t = ctx.level().getGameTime() - start;
            if (wolf.getTarget() != null) {
                targetTicks++;
                if (firstTarget < 0) {
                    firstTarget = t;
                }
            }
            final AttributeInstance follow = wolf.getAttribute(Attributes.FOLLOW_RANGE);
            maxFollow = Math.max(maxFollow, follow == null ? 0.0D : follow.getValue());
            closest = Math.min(closest, wolf.distanceTo(zombie));
            if (t % 20 == 0) {
                trace.append(String.format(" %d:%.1f%s", t, wolf.distanceTo(zombie), wolf.getTarget() == null ? "" : "T"));
            }
        }

        @Override
        public String toString() {
            return owner + "; first target at +" + firstTarget + " ticks, held " + targetTicks + " ticks, max follow "
                    + maxFollow + String.format(", closest %.1f; trace [tick:dist(T=targeted)]", closest) + trace;
        }
    }

    /** Server thread: the wolf stood at the player's heels again, still, its path dropped. */
    private static void heel(ScenarioContext ctx, Wolf wolf) {
        final BlockPos origin = ctx.origin();
        wolf.getNavigation().stop();
        wolf.setDeltaMovement(Vec3.ZERO);
        wolf.snapTo(origin.getX() + 0.5D - 1.5D, origin.getY(), origin.getZ() + 0.5D + 1.5D, -90.0F, 0.0F);
    }

    private static Supplier<ItemStack> arrows() {
        return () -> new ItemStack(Items.ARROW, 64);
    }

    // --- the gesture ------------------------------------------------------------------------------------------------

    /**
     * Sneak + right-click your own wolf with a bone, through the client's keys and crosshair: the stance flips
     * PASSIVE → AGGRESSIVE → PASSIVE and the wolf never sits; the same click unsneaked sits it (vanilla's, kept).
     */
    static Scenario stance() {
        final Wolf[] wolf = new Wolf[1];
        return new Scenario("taming.pet.stance", "under the control the click reaches vanilla: the wolf sits",
                TIMEOUT_TICKS, List.of(
                Step.server("a passive stance, the player's wolf in front, a bone in hand", ctx -> {
                    Mobs.clear(ctx);
                    setStance(ctx, PetCombatMode.PASSIVE);
                    wolf[0] = pet(ctx, 2.0D, 0.0D, false);
                    ctx.holdInMainHand(new ItemStack(Items.BONE));
                }),
                Step.untilClient("the client sees its own tame wolf and holds the bone", ctx -> {
                    final var player = ctx.minecraft().player;
                    final Entity seen = ctx.minecraft().level.getEntity(wolf[0].getId());
                    return player != null && player.getMainHandItem().is(Items.BONE) && seen instanceof Wolf pet
                            && pet.isTame() && pet.isOwnedBy(player);
                }, 100, Verdict.Kind.INCONCLUSIVE),
                Abilities.withShift("(1) sneaking", click("(1) sneak + right-click the wolf", wolf)),
                Step.server("(1) scored", ctx -> {
                    check(stance(ctx) == PetCombatMode.AGGRESSIVE, "the stance is " + stance(ctx)
                            + " after a sneak + right-click with a bone (sitting: " + wolf[0].isOrderedToSit() + ")");
                    check(!wolf[0].isOrderedToSit(), "the wolf sat on the gesture: vanilla had the click too");
                }),
                Abilities.withShift("(2) sneaking", click("(2) sneak + right-click the wolf again", wolf)),
                Step.server("(2) scored", ctx -> {
                    check(stance(ctx) == PetCombatMode.PASSIVE, "the second gesture left the stance " + stance(ctx));
                    check(!wolf[0].isOrderedToSit(), "the wolf sat on the second gesture");
                }),
                Abilities.letGoOfShift(),
                click("(3) a plain right-click with the bone", wolf),
                Step.server("(3) scored: vanilla's sit", ctx -> {
                    check(wolf[0].isOrderedToSit(), "a plain right-click did not sit the wolf: the gesture took it");
                    check(stance(ctx) == PetCombatMode.PASSIVE, "a plain right-click moved the stance to "
                            + stance(ctx));
                    wolf[0].discard();
                })));
    }

    /**
     * Client: the crosshair put on the wolf (INCONCLUSIVE when the client never picks it), the use key pressed, and the
     * click's effect seen on the server: the stance or the sit moved (INCONCLUSIVE when neither did, so the click never
     * arrived). Which one moved is the next step's verdict.
     */
    private static Step click(String what, Wolf[] wolf) {
        final float[] pitch = new float[1];
        final Object[] before = new Object[2];
        final int[] forwards = new int[2];
        return Step.sequence(what, List.of(
                Step.server("remember the stance and the sit", ctx -> {
                    before[0] = stance(ctx);
                    before[1] = wolf[0].isOrderedToSit();
                    forwards[0] = ctx.forwards("useEntity");
                }),
                Step.untilClient("the crosshair is on the wolf", ctx -> {
                    final var player = ctx.minecraft().player;
                    final Entity seen = ctx.minecraft().level.getEntity(wolf[0].getId());
                    if (player == null || seen == null) {
                        return false;
                    }
                    final double horizontal = seen.getX() - player.getX();
                    final double drop = player.getEyeY() - (seen.getY() + seen.getBbHeight() / 2.0D);
                    pitch[0] = (float) Math.toDegrees(Math.atan2(drop, horizontal));
                    Ranged.aim(ctx, pitch[0]);
                    return ctx.minecraft().hitResult instanceof EntityHitResult hit
                            && hit.getEntity().getId() == wolf[0].getId();
                }, 40, Verdict.Kind.INCONCLUSIVE),
                Ranged.holdUse("press the use key", ctx -> 1, ctx -> Ranged.aim(ctx, pitch[0])),
                Ranged.letGo(),
                Step.untilServer("the click reached the server", ctx -> {
                    forwards[1] = ctx.forwards("useEntity");
                    return stance(ctx) != before[0] || wolf[0].isOrderedToSit() != (Boolean) before[1];
                }, CLICK_TICKS, Verdict.Kind.INCONCLUSIVE, () -> "neither the stance (" + before[0]
                        + ") nor the sit (" + before[1] + ") moved; useEntity forwards " + forwards[0] + " -> "
                        + forwards[1])));
    }

    // --- aggressive acquisition -------------------------------------------------------------------------------------

    /**
     * AGGRESSIVE: a zombie 8 blocks off that the player never touched is picked and bitten. Then PASSIVE: a fresh one
     * in the same place is left alone for ten sweeps.
     */
    static Scenario aggressive() {
        final Wolf[] wolf = new Wolf[1];
        final LivingEntity[] zombie = new LivingEntity[1];
        return new Scenario("taming.pet.aggressive", "the passive half: the same zombie, never hit, is left alone",
                TIMEOUT_TICKS, List.of(
                Step.server("an aggressive stance, a wolf at the heels, a zombie 8 blocks off", ctx -> {
                    hostileArena(ctx);
                    setStance(ctx, PetCombatMode.AGGRESSIVE);
                    zombie[0] = zombie(ctx, NEAR);
                    wolf[0] = pet(ctx, -2.0D, 2.0D, true);
                }),
                Step.untilServer("the wolf picks the zombie and bites it", ctx -> bitten(zombie[0], wolf[0]),
                        BITE_TICKS, Verdict.Kind.FAIL, () -> wolfState(wolf[0], zombie[0])),
                Step.server("passive now: the wolf back at the heels, a fresh zombie", ctx -> {
                    zombie[0].discard();
                    setStance(ctx, PetCombatMode.PASSIVE);
                    wolf[0].setTarget(null);
                    wolf[0].discard();
                    zombie[0] = zombie(ctx, NEAR);
                    wolf[0] = pet(ctx, -2.0D, 2.0D, true);
                }),
                Step.waitTicks(LEFT_ALONE_TICKS),
                Step.server("the passive wolf left it alone", ctx -> {
                    check(!bitten(zombie[0], wolf[0]) && wolf[0].getTarget() != zombie[0],
                            "a passive wolf went for a zombie the player never hit: " + wolfState(wolf[0], zombie[0]));
                    zombie[0].discard();
                    wolf[0].discard();
                })));
    }
}
