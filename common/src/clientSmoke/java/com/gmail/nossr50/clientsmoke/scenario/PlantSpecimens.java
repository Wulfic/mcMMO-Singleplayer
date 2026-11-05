package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.DROP_RADIUS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.name;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.testableOnlyIf;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

/**
 * Herbalism's plants for gate 15 (TODO.md §87.C2): standing one the way it grows, on whatever it needs under, over or
 * beside it, and the plant rule a break is paid by, restated from {@code legacy/} so a scenario never grades mcMMO with
 * mcMMO's own code (as {@link BlockSweeps#legacyPayer} does for the gathering rule).
 *
 * <p>The restated rule, with its sources: the multi-block and hanging sets ({@code MaterialMapStore
 * #fillMultiBlockPlantSet} / {@code #fillMultiBlockHangingPlantSet}), the three search shapes ({@code HerbalismManager
 * #getBrokenHerbalismBlocks}), what is paid at once and what a chorus tree pays later ({@code
 * #processHerbalismOnBlocksBroken}, {@code #awardXPForBlockSnapshots}), maturity ({@code #isAgeableMature}, {@code
 * #isBizarreAgeable}) and the tall-plant limits ({@code #plantBreakLimits}). Two port changes on top, each recorded:
 * twisting vines grow up (legacy's hanging entry was misspelled and never matched), and a cactus walks up only (owner
 * ruling, §87.C2: pay what falls).
 */
final class PlantSpecimens {

    static final Set<String> MULTI_BLOCK = Set.of("cactus", "cactus_flower", "chorus_plant", "chorus_flower",
            "sugar_cane", "kelp_plant", "kelp", "tall_seagrass", "large_fern", "tall_grass", "bamboo",
            "twisting_vines_plant");
    static final Set<String> HANGING = Set.of("weeping_vines_plant", "cave_vines_plant", "pale_hanging_moss");
    private static final Set<String> BIZARRE = Set.of("cactus", "kelp", "sugar_cane", "bamboo");
    private static final Map<String, Integer> TALL_PLANT_LIMITS = Map.of("cactus", 3, "bamboo", 20, "sugar_cane", 3,
            "kelp", 26, "kelp_plant", 26, "chorus_plant", 22);
    /** Legacy's chorus flood-fill and cactus caps ({@code traversed.size() > n}). */
    private static final int CHORUS_LIMIT = 256;
    private static final int CACTUS_LIMIT = 4;
    /** {@link #stand} ages an ageable plant to its maximum when given this. */
    static final int MATURE = -1;

    private PlantSpecimens() {
    }

    // --- the rule --------------------------------------------------------------------------------------------------

    /** One block a break pays for, as it stood before the break. */
    record Paid(BlockPos pos, BlockState state) {
        boolean fell(ServerLevel level) {
            return !level.getBlockState(pos).is(state.getBlock());
        }
    }

    /**
     * What breaking the block at the origin pays Herbalism under the restated rule: {@code nowRaw} (configured XP,
     * before multipliers) for the blocks in {@code now}, at once; and, 40 ticks later, each chorus block in
     * {@code later} that fell by then.
     */
    record Plan(int nowRaw, List<Paid> now, List<Paid> later) {
        int laterRaw(ServerLevel level) {
            int raw = 0;
            for (Paid paid : later) {
                if (paid.fell(level)) {
                    raw += xp(path(paid.state()));
                }
            }
            return raw;
        }
    }

    static String path(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    static int xp(String path) {
        return McMMOMod.getExperienceConfig().getXp(PrimarySkillType.HERBALISM,
                ConfigStringUtils.getMaterialConfigString(path));
    }

    static @Nullable IntegerProperty age(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty integer && "age".equals(integer.getName())) {
                return integer;
            }
        }
        return null;
    }

    private static int maxAge(IntegerProperty age) {
        return age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    /** Legacy {@code isAgeableMature}: a sweet berry bush from age 2, anything else at its maximum, never at 0. */
    static boolean mature(BlockState state) {
        final IntegerProperty age = age(state);
        if (age == null) {
            return true;
        }
        final int value = state.getValue(age);
        return "sweet_berry_bush".equals(path(state)) ? value >= 2 : value == maxAge(age) && value != 0;
    }

    /** A plant whose break goes through legacy's multi-block search rather than paying for itself alone. */
    static boolean multiBlock(String path) {
        return MULTI_BLOCK.contains(path) || HANGING.contains(path);
    }

    /** Server thread, before the break: what breaking {@code origin} pays. */
    static Plan plan(ServerLevel level, BlockPos origin) {
        final BlockState state = level.getBlockState(origin);
        final String path = path(state);
        if (!multiBlock(path)) {
            // A crop pays at maturity only; every other Herbalism block pays its figure with any tool.
            final int raw = mature(state) ? xp(path) : 0;
            return new Plan(raw, raw > 0 ? List.of(new Paid(origin, state)) : List.of(), List.of());
        }
        final List<Paid> now = new ArrayList<>();
        final List<Paid> later = new ArrayList<>();
        int raw = 0;
        int first = 0;
        for (BlockPos pos : collect(level, origin, path)) {
            final BlockState block = level.getBlockState(pos);
            final String blockPath = path(block);
            if (!pos.equals(origin) && blockPath.startsWith("chorus_")) {
                later.add(new Paid(pos, block));
                continue;
            }
            if (!BIZARRE.contains(blockPath) && !mature(block)) {
                continue;
            }
            final int blockXp = xp(blockPath);
            if (blockXp > 0) {
                first = first == 0 ? blockXp : first;
                raw += blockXp;
                now.add(new Paid(pos, block));
            }
        }
        final Integer limit = TALL_PLANT_LIMITS.get(path);
        if (limit != null && McMMOMod.getExperienceConfig().limitXPOnTallPlants()) {
            raw = Math.min(raw, limit * first);
        }
        return new Plan(raw, now, later);
    }

    /** Legacy's three shapes, origin first. */
    private static List<BlockPos> collect(ServerLevel level, BlockPos origin, String originPath) {
        final Set<BlockPos> found = new LinkedHashSet<>();
        if ("chorus_plant".equals(originPath)) {
            chorus(level, origin, found);
        } else if (originPath.startsWith("cactus")) {
            BlockPos pos = origin;
            while (found.size() <= CACTUS_LIMIT && path(level.getBlockState(pos)).startsWith("cactus")) {
                found.add(pos);
                pos = pos.above();
            }
        } else {
            found.add(origin);
            final Direction step = HANGING.contains(originPath) ? Direction.DOWN : Direction.UP;
            for (BlockPos pos = origin.relative(step); multiBlock(path(level.getBlockState(pos)));
                    pos = pos.relative(step)) {
                found.add(pos);
            }
        }
        return List.copyOf(found);
    }

    private static void chorus(ServerLevel level, BlockPos pos, Set<BlockPos> found) {
        if (!path(level.getBlockState(pos)).startsWith("chorus_") || found.size() > CHORUS_LIMIT || !found.add(pos)) {
            return;
        }
        for (Direction direction : List.of(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST,
                Direction.WEST)) {
            chorus(level, pos.relative(direction), found);
        }
    }

    // --- standing plants -------------------------------------------------------------------------------------------

    /** Something the arena gives a plant at {@code pos}: the ground it needs, water, a ceiling or a wall. */
    private record Support(String name, BiConsumer<ScenarioContext, BlockPos> build) {
    }

    /** Built when a scenario runs: {@code Blocks} needs a bootstrapped Minecraft. */
    private static List<Support> supports() {
        return List.of(
                new Support("the floor", (ctx, pos) -> { }),
                new Support("farmland", (ctx, pos) -> set(ctx, pos.below(), Blocks.FARMLAND.defaultBlockState())),
                new Support("sand with water beside it", (ctx, pos) -> {
                    set(ctx, pos.below(), Blocks.SAND.defaultBlockState());
                    set(ctx, pos.below().south(), Blocks.WATER.defaultBlockState());
                }),
                new Support("soul sand", (ctx, pos) -> set(ctx, pos.below(), Blocks.SOUL_SAND.defaultBlockState())),
                new Support("mycelium", (ctx, pos) -> set(ctx, pos.below(), Blocks.MYCELIUM.defaultBlockState())),
                new Support("end stone", (ctx, pos) -> set(ctx, pos.below(), Blocks.END_STONE.defaultBlockState())),
                new Support("moss", (ctx, pos) -> set(ctx, pos.below(), Blocks.MOSS_BLOCK.defaultBlockState())),
                new Support("water below", (ctx, pos) -> set(ctx, pos.below(), Blocks.WATER.defaultBlockState())),
                new Support("a ceiling", (ctx, pos) -> set(ctx, pos.above(), Blocks.STONE.defaultBlockState())),
                new Support("a jungle log behind", (ctx, pos) -> set(ctx, pos.east(),
                        Blocks.JUNGLE_LOG.defaultBlockState())),
                // Tall seagrass: its lower half stands only where a water source already is (TallSeagrassBlock). Last,
                // and water at the plant's own block only: tried earlier, a vine took the glass ring as its wall and
                // water poured onto it from above (measured, §87.C2).
                new Support("a water source, ringed with glass", (ctx, pos) -> {
                    enclose(ctx, pos, 2);
                    set(ctx, pos, Blocks.WATER.defaultBlockState());
                }));
    }

    private static void set(ScenarioContext ctx, BlockPos pos, BlockState state) {
        ctx.level().setBlockAndUpdate(pos, state);
    }

    /**
     * Server thread: the arena around {@code pos} back to an empty floor. Drops, monsters and the inventory as
     * {@link ScenarioContext#clearAround}; every block above the ground, up to a 6-tall plant, a ceiling or a wall
     * behind (without shape updates, so nothing pops); and the floor under the plant back to the player's own floor
     * (farmland, sand, water, end stone an earlier plant needed). Water a plant left behind is gone with it.
     */
    static void clearArena(ScenarioContext ctx, BlockPos pos) {
        ctx.clearAround(pos, DROP_RADIUS + 2.0D);
        final ServerLevel level = ctx.level();
        for (BlockPos at : BlockPos.betweenClosed(ctx.origin().offset(-1, 0, -3), pos.offset(3, 6, 3))) {
            if (!level.getBlockState(at).isAir()) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        final BlockState floor = level.getBlockState(ctx.origin().below());
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, -1, 1))) {
            if (!level.getBlockState(at).equals(floor)) {
                level.setBlockAndUpdate(at, floor);
            }
        }
        ctx.clearAround(pos, DROP_RADIUS + 2.0D);
    }

    /**
     * Server thread: {@code block} standing at {@code pos} in its smallest natural form, on the first support that
     * holds it, aged {@code age} ({@link #MATURE}: its maximum) if it ages; both halves of a two-block plant. A dry
     * state before a waterlogged one. A block no support holds is a sweep skip, named in the PASS line.
     */
    static BlockState stand(ScenarioContext ctx, BlockPos pos, Block block, int age) {
        final List<BlockState> candidates = new ArrayList<>();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            final IntegerProperty ageProperty = age(state);
            if (ageProperty != null && state.getValue(ageProperty) != (age == MATURE ? maxAge(ageProperty) : age)) {
                continue;
            }
            if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                    && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.LOWER) {
                continue;
            }
            candidates.add(state);
        }
        final BlockState preferred = block.defaultBlockState();
        candidates.sort(Comparator.comparing((BlockState state) -> !state.getFluidState().isEmpty())
                .thenComparing(state -> !sameExceptAge(state, preferred)));
        require(!candidates.isEmpty(), name(block) + " has no state of age " + age);
        final List<String> tried = new ArrayList<>();
        for (Support support : supports()) {
            clearArena(ctx, pos);
            support.build().accept(ctx, pos);
            final List<BlockState> standing = candidates.stream()
                    .filter(state -> state.canSurvive(ctx.level(), pos)).toList();
            // A settled state first; a growing plant's body alone is not settled (vanilla would make it a tip), and
            // still a fair one-block specimen, so any standing state is the fallback.
            final Optional<BlockState> pick = standing.stream().filter(state -> settled(ctx, pos, state)).findFirst()
                    .or(() -> standing.stream().findFirst());
            if (pick.isPresent()) {
                final BlockState state = pick.get();
                place(ctx, pos, state);
                if (!state.getFluidState().isEmpty()) {
                    enclose(ctx, pos, state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) ? 2 : 1);
                }
                testableOnlyIf(ctx.level().getBlockState(pos).equals(state), "stood on " + support.name()
                        + " but did not stay (became " + ctx.level().getBlockState(pos) + ")");
                return state;
            }
            tried.add(support.name());
        }
        clearArena(ctx, pos);
        throw new Verdict.Skip("no state of it stands on any support (" + String.join(", ", tried) + ")");
    }

    /**
     * A state vanilla itself would leave as it is here: its own shape update from every neighbour changes nothing. A
     * vine with a face on nothing survives (one real face is enough) but is reshaped by the next neighbour update, so
     * {@link #stand} prefers a settled state. Both halves of a two-block plant are vanilla's own placement
     * ({@link #place}), and the lower half alone always reshapes (no upper yet), so they are not asked.
     */
    private static boolean settled(ScenarioContext ctx, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof DoublePlantBlock
                || Block.updateFromNeighbourShapes(state, ctx.level(), pos).equals(state);
    }

    private static boolean sameExceptAge(BlockState state, BlockState other) {
        final IntegerProperty age = age(state);
        return age == null ? state.equals(other) : state.equals(other.setValue(age, state.getValue(age)));
    }

    /** A two-block plant as vanilla places one (both halves, the lower one first); anything else on its own. */
    static void place(ScenarioContext ctx, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof DoublePlantBlock && state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            DoublePlantBlock.placeAt(ctx.level(), state, pos, Block.UPDATE_ALL);
            require(ctx.level().getBlockState(pos.above()).is(state.getBlock()), "the upper half of " + name(
                    state.getBlock()) + " was not placed");
        } else {
            ctx.level().setBlockAndUpdate(pos, state);
        }
    }

    /**
     * Server thread: glass on the four sides of the {@code height} blocks from {@code pos} up, where there is air. A
     * plant that holds water (seagrass, kelp) leaves a water source where it broke, and water that reaches the player
     * pays Swimming (measured, §87.C2: a broken kelp column moved Swimming), so it is kept to the plant's own shaft.
     */
    static void enclose(ScenarioContext ctx, BlockPos pos, int height) {
        for (int dy = 0; dy < height; dy++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                final BlockPos at = pos.above(dy).relative(side);
                if (ctx.level().getBlockState(at).isAir()) {
                    ctx.level().setBlockAndUpdate(at, Blocks.GLASS.defaultBlockState());
                }
            }
        }
    }

    /**
     * Server thread: a column of plant blocks, bottom to top, from {@code pos} up, each placed without shape updates
     * (a body block placed before its head would otherwise turn into a head), then held to standing: every block
     * must survive where it is, or the case is not the plant it says it is.
     */
    static void column(ScenarioContext ctx, BlockPos pos, List<BlockState> bottomUp) {
        BlockPos at = pos;
        for (BlockState state : bottomUp) {
            ctx.level().setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            at = at.above();
        }
        if (bottomUp.stream().anyMatch(state -> !state.getFluidState().isEmpty())) {
            enclose(ctx, pos, bottomUp.size());
        }
        at = pos;
        for (BlockState state : bottomUp) {
            require(ctx.level().getBlockState(at).equals(state) && state.canSurvive(ctx.level(), at), "the column "
                    + "does not stand: " + state + " at " + at + " is " + ctx.level().getBlockState(at)
                    + (state.canSurvive(ctx.level(), at) ? "" : ", and cannot survive there"));
            at = at.above();
        }
    }
}
