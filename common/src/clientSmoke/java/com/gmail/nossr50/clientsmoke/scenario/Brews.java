package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.ConfigLoaderProbeAccessor;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.mixin.BrewingStandBrewTimeAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Alchemy's half of the harness (TODO.md §87.C6c-2): the brewing tree as written in potions.yml, the stage price
 * restated from vanilla's potion contents, and the stands a scenario brews in. Every expectation is read from the raw
 * config files or from vanilla, never asked of mcMMO's brewer: the input bottle and the child are built by
 * {@code PotionConfig} (its builder is {@code PotionConfigTest}'s), and each child is checked against its own row's
 * {@code Material}, so a brew that turns out the wrong potion cannot pass by agreeing with itself.
 *
 * <p>A brew pays the stand's <b>owner</b>, the last player whose use-on reached the {@code useBlock} forward, and is
 * judged at the owner's Concoctions tier (C6c-1). A stand a scenario wants owned is claimed by a real use-on first.
 */
final class Brews {

    /** Vanilla's brewing-stand slots: three bottles, the ingredient, the blaze powder. */
    static final int INGREDIENT = 3;
    static final int FUEL = 4;
    /** In the stand's menu, the player's first main-inventory slot (inventory index 9) and the hotbar's first. */
    static final int MENU_INVENTORY = 5;
    static final int INVENTORY_INDEX = 9;
    /** Server ticks between two brews' loads, so no two finishes share a poll (C6b's rule, call 3). */
    static final int STAGGER_TICKS = 5;
    /** A brew vanilla or mcMMO accepts starts on the stand's next tick; this long without a start is no brew. */
    static final int NO_START_TICKS = 20;
    static final String HOPPER_OPTION = "Skills.Alchemy.Enabled_for_Hoppers";
    private static final String STAGE_PRICE = "Experience_Values.Alchemy.Potion_Brewing.Stage_";
    /** potions.yml's tier lists, in tier order (legacy's names). */
    private static final List<String> TIERS = List.of("Tier_One_Ingredients", "Tier_Two_Ingredients",
            "Tier_Three_Ingredients", "Tier_Four_Ingredients", "Tier_Five_Ingredients", "Tier_Six_Ingredients",
            "Tier_Seven_Ingredients", "Tier_Eight_Ingredients");

    /** Every stand and hopper placed since the last scenario reset (server thread only). */
    private static final Set<BlockPos> PLACED = new LinkedHashSet<>();

    private Brews() {
    }

    // --- the brewing tree as written --------------------------------------------------------------------------------

    /** potions.yml as loaded, raw. */
    static YamlConfiguration potionsFile() {
        require(McMMOMod.getPotionConfig() != null, "potions.yml is not loaded");
        return ((ConfigLoaderProbeAccessor) McMMOMod.getPotionConfig()).mcmmoScenario$config();
    }

    /** Every potion key, in file order: the order mcMMO's lookup of a bottle scans (C6c-M5). */
    static List<String> potionKeys() {
        final YamlConfiguration potions = potionsFile().getConfigurationSection("Potions");
        require(potions != null, "potions.yml has no Potions section");
        return List.copyOf(potions.getKeys(false));
    }

    /** One transition as written: {@code potion} + {@code ingredient} brews {@code child}. */
    record Row(String potion, String ingredient, String child) {
        String name() {
            return potion + " + " + ingredient + " -> " + child;
        }
    }

    /** Every transition in potions.yml, in file order. */
    static List<Row> rows() {
        final YamlConfiguration potions = potionsFile().getConfigurationSection("Potions");
        require(potions != null, "potions.yml has no Potions section");
        final List<Row> rows = new ArrayList<>();
        for (String potion : potions.getKeys(false)) {
            final YamlConfiguration children = potions.getConfigurationSection(potion + ".Children");
            if (children != null) {
                for (String ingredient : children.getKeys(false)) {
                    rows.add(new Row(potion, ingredient, children.getString(ingredient)));
                }
            }
        }
        require(!rows.isEmpty(), "potions.yml has no transitions");
        return rows;
    }

    /** The Concoctions tier potions.yml lists {@code ingredient} at (its lowest), or 0 for none. */
    static int tierOf(String ingredient) {
        final YamlConfiguration concoctions = potionsFile().getConfigurationSection("Concoctions");
        require(concoctions != null, "potions.yml has no Concoctions section");
        for (int tier = 1; tier <= TIERS.size(); tier++) {
            if (concoctions.getStringList(TIERS.get(tier - 1)).contains(ingredient)) {
                return tier;
            }
        }
        return 0;
    }

    /** The item a row's ingredient names, by registry id (the one legacy spelling, WATER_LILY, names no brew). */
    static Item ingredient(String key) {
        return Anvils.item(key.toLowerCase(Locale.ROOT), "the ingredient");
    }

    /** {@code potion}'s bottle as {@code PotionConfig} built it, or null when it did not load on this version. */
    static @Nullable ItemStack bottle(String potion) {
        final AlchemyPotion loaded = McMMOMod.getPotionConfig().getPotion(potion);
        return loaded == null ? null : loaded.toItem(1).unwrap();
    }

    /** The item a potion's row names as its {@code Material} (POTION when absent, legacy's default). */
    static Item material(String potion) {
        final String material = potionsFile().getString("Potions." + potion + ".Material", "POTION");
        return Anvils.item(material.toLowerCase(Locale.ROOT), potion + "'s Material");
    }

    /**
     * The potion that decides a brew of {@code input}: the first in file order whose bottle is the same item with the
     * same components (restated from mcMMO's lookup, which scans the file in order; C6c-M5).
     */
    static @Nullable String resolver(List<String> potionKeys, ItemStack input) {
        for (String potion : potionKeys) {
            final ItemStack bottle = bottle(potion);
            if (bottle != null && ItemStack.isSameItemSameComponents(bottle, input)) {
                return potion;
            }
        }
        return null;
    }

    // --- the stage, restated ----------------------------------------------------------------------------------------

    /**
     * The brew stage of one potion, restated from vanilla's own contents (legacy {@code PotionStage}): 1, plus 1 for
     * any effect, 1 for an amplified one ({@code strong_} or a custom effect above level I), 1 for {@code long_}, 1
     * for splash or lingering; at most 5.
     */
    static int stage(ItemStack stack) {
        final PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return 1;
        }
        final String base = contents.potion().map(Brews::path).orElse("");
        final boolean baseEffects = contents.potion().map(p -> !p.value().getEffects().isEmpty()).orElse(false);
        int stage = 1;
        if (baseEffects || !contents.customEffects().isEmpty()) {
            stage++;
        }
        if (base.startsWith("strong_")
                || contents.customEffects().stream().mapToInt(MobEffectInstance::getAmplifier).anyMatch(a -> a > 0)) {
            stage++;
        }
        if (base.startsWith("long_")) {
            stage++;
        }
        if (!stack.is(Items.POTION)) {
            stage++;
        }
        return Math.min(stage, 5);
    }

    /** A transition's stage: the child's, except that a non-water input at the child's own stage is a swap (5). */
    static int stage(ItemStack input, ItemStack output) {
        final int out = stage(output);
        final PotionContents in = input.get(DataComponents.POTION_CONTENTS);
        final boolean water = in != null && in.potion().map(Brews::path).orElse("").equals("water");
        return !water && stage(input) == out ? 5 : out;
    }

    private static String path(Holder<Potion> potion) {
        return Optional.ofNullable(BuiltInRegistries.POTION.getKey(potion.value())).map(id -> id.getPath()).orElse("");
    }

    /** What a brew of {@code stage} pays, from experience.yml with Alchemy's and the global multipliers. */
    static float price(int stage) {
        final YamlConfiguration experience =
                ((ConfigLoaderProbeAccessor) McMMOMod.getExperienceConfig()).mcmmoScenario$config();
        require(experience.contains(STAGE_PRICE + stage), "experience.yml has no " + STAGE_PRICE + stage);
        return BlockSweeps.scaledXp(PrimarySkillType.ALCHEMY, experience.getDouble(STAGE_PRICE + stage));
    }

    // --- the player -------------------------------------------------------------------------------------------------

    /** Server thread: the common start: unthrottled XP, rolls OFF, nothing on the player. */
    static void ready(ScenarioContext ctx) {
        BlockSweeps.requireUnthrottledXp();
        Rolls.set(Rolls.Mode.OFF);
        ctx.player().getInventory().clearContent();
    }

    /**
     * Server thread: Alchemy at the lowest level, from 1 up (level 0 gets the early-game boost), whose Concoctions
     * rank is {@code tier} and where {@code gain} cannot complete a level, so the raw XP after a brew is its pay.
     */
    static int levelForTier(ScenarioContext ctx, int tier, float gain) {
        final SubSkillType concoctions = SubSkillType.ALCHEMY_CONCOCTIONS;
        final int from = Math.max(1, Anvils.unlockLevel(concoctions, tier));
        final int to = tier >= concoctions.getNumRanks() ? 10_000 : Anvils.unlockLevel(concoctions, tier + 1) - 1;
        for (int level = from; level <= to; level++) {
            ctx.setLevel(PrimarySkillType.ALCHEMY, level);
            if (ctx.profile().getXpToLevel(PrimarySkillType.ALCHEMY) > gain) {
                require(Anvils.rankAt(concoctions, level) == tier, "Alchemy " + level + " is Concoctions rank "
                        + Anvils.rankAt(concoctions, level) + ", not " + tier);
                return level;
            }
        }
        throw new Verdict.Inconclusive("no Alchemy level of Concoctions rank " + tier + " (" + from + " - " + to
                + ") holds a gain of " + gain + " XP");
    }

    // --- the stands -------------------------------------------------------------------------------------------------

    /** Server thread: the stand at {@code pos}. */
    static BrewingStandBlockEntity stand(ScenarioContext ctx, BlockPos pos) {
        final BrewingStandBlockEntity stand =
                ctx.level().getBlockEntity(pos) instanceof BrewingStandBlockEntity s ? s : null;
        require(stand != null, "no brewing stand at " + pos);
        return stand;
    }

    /** Server thread: a brewing stand at {@code pos}, with a stack of blaze powder. */
    static void placeStand(ScenarioContext ctx, BlockPos pos) {
        ctx.place(pos, Blocks.BREWING_STAND.defaultBlockState());
        track(pos);
        stand(ctx, pos).setItem(FUEL, new ItemStack(Items.BLAZE_POWDER, 64));
    }

    /** Server thread: a container (a stand, a hopper) at {@code pos} that the next scenario's reset empties. */
    static void track(BlockPos pos) {
        PLACED.add(pos.immutable());
    }

    /**
     * Server thread, from the scenario reset: every stand and hopper an Alchemy scenario placed, emptied. A brew a
     * stand refused at its owner's tier is left loaded, and it starts the moment the same player reaches that tier in a
     * later scenario, paying that scenario 1111 XP no brew of its own explains (measured, all 21 cells: brew_gate's
     * AWKWARD + QUARTZ inside three_bottles).
     */
    static void emptyPlaced(ScenarioContext ctx) {
        for (BlockPos pos : PLACED) {
            if (ctx.level().getBlockEntity(pos) instanceof Container container) {
                container.clearContent();
            } else {
                ScenarioRunner.LOGGER.warn("mcMMO scenarios: no container left at {} to empty", pos);
            }
        }
        PLACED.clear();
    }

    static int brewTime(BrewingStandBlockEntity stand) {
        return ((BrewingStandBrewTimeAccessor) stand).getBrewTime();
    }

    /** A real use-on, with an empty hand, on the stand at {@code pos}: it becomes its clicker's (and opens). */
    static Step claim(String what, Function<ScenarioContext, BlockPos> pos) {
        return Actions.useItemOn(what, pos, Direction.UP);
    }

    /** The stand at {@code pos} opened by a real use-on, its menu shown by the server and the client. */
    static Step open(Function<ScenarioContext, BlockPos> pos) {
        return Step.sequence("open the brewing stand", List.of(
                Step.server("nothing on the cursor", ctx -> ctx.player().containerMenu.setCarried(ItemStack.EMPTY)),
                claim("use the brewing stand", pos),
                Step.untilServer("the server opened the brewing menu",
                        ctx -> ctx.player().containerMenu instanceof BrewingStandMenu, 100, Verdict.Kind.INCONCLUSIVE),
                Step.untilClient("the client shows the brewing menu", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.containerMenu instanceof BrewingStandMenu, 100,
                        Verdict.Kind.INCONCLUSIVE)));
    }

    /**
     * One brew: what goes in a stand, what must come out and what it must pay. An {@code expectStart} of null and
     * {@code outputs} of null mean "whatever vanilla does": only the pay is judged (a shadowed row with no mcMMO
     * child, C6c-M5).
     */
    static final class Brew {
        final String name;
        final BlockPos pos;
        final ItemStack[] bottles;
        final ItemStack ingredient;
        final @Nullable Boolean expectStart;
        /** Null: whatever vanilla does (only the pay is judged). */
        final ItemStack[] outputs;
        final float expectedXp;
        long loadedAt = -1;
        boolean started;
        boolean done;
        ItemStack[] seen = new ItemStack[0];
        int ingredientLeft;
        /** Ticks after its load that a brew judged "never started" did start after all; -1 if it never did. */
        long lateStart = -1;

        Brew(String name, BlockPos pos, List<ItemStack> bottles, ItemStack ingredient, @Nullable Boolean expectStart,
                @Nullable List<ItemStack> outputs, float expectedXp) {
            this.name = name;
            this.pos = pos;
            this.bottles = bottles.toArray(ItemStack[]::new);
            this.ingredient = ingredient;
            this.expectStart = expectStart;
            this.outputs = outputs == null ? null : outputs.toArray(ItemStack[]::new);
            this.expectedXp = expectedXp;
        }

        /** Server thread: the bottles and the ingredient in the stand, its other slots emptied. */
        void load(ScenarioContext ctx, long now) {
            final BrewingStandBlockEntity stand = stand(ctx, pos);
            require(brewTime(stand) == 0, name + ": the stand at " + pos + " is still brewing");
            for (int slot = 0; slot < 3; slot++) {
                stand.setItem(slot, slot < bottles.length ? bottles[slot].copy() : ItemStack.EMPTY);
            }
            stand.setItem(INGREDIENT, ingredient.copy());
            if (stand.getItem(FUEL).getCount() < 8) {
                stand.setItem(FUEL, new ItemStack(Items.BLAZE_POWDER, 64));
            }
            loadedAt = now;
        }

        /** Server thread, once per poll: true the poll this brew is over (finished, or never started). */
        boolean over(ScenarioContext ctx, long now) {
            final BrewingStandBlockEntity stand = stand(ctx, pos);
            if (brewTime(stand) > 0) {
                started = true;
                return false;
            }
            if (!started && now - loadedAt < NO_START_TICKS) {
                return false;
            }
            seen = new ItemStack[] {stand.getItem(0).copy(), stand.getItem(1).copy(), stand.getItem(2).copy()};
            ingredientLeft = stand.getItem(INGREDIENT).is(ingredient.getItem()) ? stand.getItem(INGREDIENT).getCount()
                    : 0;
            done = true;
            return true;
        }

        /** Server thread: the world effect, a FAIL message or null. */
        @Nullable String madeWrong() {
            if (lateStart >= 0) {
                return name + ": no brew within " + NO_START_TICKS + " ticks of its load, then its stand started "
                        + "brewing " + lateStart + " ticks after it";
            }
            if (expectStart != null && expectStart != started) {
                return name + ": " + (started ? "brewed, and must not" : "never started brewing") + " (bottles now "
                        + Arrays.toString(seen) + ")";
            }
            if (outputs == null) {
                return null;
            }
            for (int slot = 0; slot < bottles.length; slot++) {
                if (!ItemStack.isSameItemSameComponents(seen[slot], outputs[slot])
                        || seen[slot].getCount() != outputs[slot].getCount()) {
                    return name + ": bottle " + slot + " is " + seen[slot] + " " + seen[slot].getComponents()
                            .get(DataComponents.POTION_CONTENTS) + ", must be " + outputs[slot] + " "
                            + outputs[slot].getComponents().get(DataComponents.POTION_CONTENTS);
                }
            }
            final int left = ingredient.getCount() - (started ? 1 : 0);
            return ingredientLeft == left ? null : name + ": " + ingredientLeft + " " + ingredient.getItem()
                    + " left in the stand, must be " + left;
        }
    }

    /**
     * XP that moved between two polls, and the brews that ended in between (C6b's call 1), with the game tick and
     * every brew still in flight then, so a payment no brew explains names its suspects.
     */
    record Payment(List<Brew> brews, float gained, long tick, String inFlight) {
    }

    /**
     * Server loop: loads the next brew every {@link #STAGGER_TICKS} once its stand is free, and on every poll books the
     * Alchemy XP gained since the last against the brews that ended in between. {@code zero} sets the in-level XP back
     * to 0 after each booking (call 5: the sweep pays more than any level holds). Ends when every brew is over; one
     * that never ends is INCONCLUSIVE, the stragglers named, unless a brew that did end is already wrong: then the
     * last poll FAILs with what was measured (the sweep under the control runs at vanilla's 400 ticks a brew and
     * cannot finish, measured, but hundreds of its brews have already failed by then).
     */
    static Step run(String what, Supplier<List<Brew>> brews, List<Payment> payments, boolean zero, int timeoutTicks) {
        final long[] lastLoad = {Long.MIN_VALUE / 2};
        final float[] lastXp = {Float.NaN};
        final int[] next = {0};
        final int[] polls = {0};
        return Step.untilServer(what, ctx -> {
            final List<Brew> all = brews.get();
            final long now = ctx.level().getGameTime();
            final float xp = ctx.xp(PrimarySkillType.ALCHEMY);
            if (Float.isNaN(lastXp[0])) {
                lastXp[0] = xp;
            }
            final List<Brew> ended = new ArrayList<>();
            for (Brew brew : all) {
                if (brew.loadedAt >= 0 && !brew.done && brew.over(ctx, now)) {
                    ended.add(brew);
                } else if (brew.done && !brew.started && brew.lateStart < 0 && newest(all, brew.pos) == brew
                        && brewTime(stand(ctx, brew.pos)) > 0) {
                    // Judged "no brew", its stand free and untouched since, and brewing now: it started late.
                    brew.lateStart = now - brew.loadedAt;
                }
            }
            if (!ended.isEmpty() || xp != lastXp[0]) {
                final String inFlight = all.stream().filter(b -> b.loadedAt >= 0 && (!b.done || b.lateStart >= 0))
                        .map(b -> b.name + " [" + brewTime(stand(ctx, b.pos)) + "]").toList().toString();
                payments.add(new Payment(List.copyOf(ended), xp - lastXp[0], now, inFlight));
                if (zero) {
                    ctx.profile().setSkillXpLevel(PrimarySkillType.ALCHEMY, 0.0F);
                    lastXp[0] = 0.0F;
                } else {
                    lastXp[0] = xp;
                }
            }
            if (next[0] < all.size() && now - lastLoad[0] >= STAGGER_TICKS) {
                final Brew brew = all.get(next[0]);
                final boolean standFree = all.stream().noneMatch(b -> b != brew && b.pos.equals(brew.pos)
                        && b.loadedAt >= 0 && !b.done);
                if (standFree) {
                    brew.load(ctx, now);
                    lastLoad[0] = now;
                    next[0]++;
                }
            }
            final boolean over = next[0] == all.size() && all.stream().allMatch(b -> b.done);
            // ServerStep counts one tick per poll that returned false and times out at timeoutTicks: this is the last.
            if (!over && ++polls[0] >= timeoutTicks) {
                final List<Brew> finished = all.stream().filter(b -> b.done).toList();
                final List<String> failures = score(ctx, finished, payments);
                check(failures.isEmpty(), failures.size() + " wrong of the " + finished.size() + " brews that ended "
                        + "within " + timeoutTicks + " polls (" + (all.size() - finished.size()) + " never did): "
                        + String.join(" | ", failures.subList(0, Math.min(10, failures.size())))
                        + (failures.size() > 10 ? " | and " + (failures.size() - 10) + " more" : ""));
            }
            return over;
        }, timeoutTicks, Verdict.Kind.INCONCLUSIVE, () -> "not over: " + brews.get().stream()
                .filter(b -> !b.done).limit(10).map(b -> b.name + (b.loadedAt < 0 ? " (not loaded)" : "")).toList());
    }

    /** The brew most recently loaded into the stand at {@code pos}, or null. */
    private static @Nullable Brew newest(List<Brew> all, BlockPos pos) {
        Brew newest = null;
        for (Brew brew : all) {
            if (brew.loadedAt >= 0 && brew.pos.equals(pos) && (newest == null || brew.loadedAt > newest.loadedAt)) {
                newest = brew;
            }
        }
        return newest;
    }

    /**
     * Server thread: every payment matched to the brews it paid for, and every brew's world effect. Each failure is
     * collected, so the verdict names every wrong brew, not the first.
     */
    static List<String> score(ScenarioContext ctx, List<Brew> brews, List<Payment> payments) {
        final List<String> failures = new ArrayList<>();
        for (Payment payment : payments) {
            final List<String> names = payment.brews().stream().map(b -> b.name).toList();
            final float expected = (float) payment.brews().stream().mapToDouble(b -> b.expectedXp).sum();
            if (payment.brews().isEmpty()) {
                failures.add("Alchemy XP moved by " + payment.gained() + " with no brew ending (tick "
                        + payment.tick() + ", in flight " + payment.inFlight() + ")");
            } else if (!Kitchens.paidExactly(payment.gained(), expected)) {
                failures.add(names + " paid " + payment.gained() + ", must pay " + expected);
            }
            if (payment.brews().size() > 1) {
                ctx.note("ended inside one poll, paid as a group: " + names);
            }
        }
        for (Brew brew : brews) {
            final String wrong = brew.madeWrong();
            if (wrong != null) {
                failures.add(wrong);
            }
        }
        return failures;
    }

    /** Server thread: score, only Alchemy moved since {@code before}, every failure in one FAIL. */
    static void scored(ScenarioContext ctx, List<Brew> brews, List<Payment> payments, Anvils.Snapshot before) {
        final List<String> failures = score(ctx, brews, payments);
        final List<String> moved = ctx.movedSince(before.skills()).stream()
                .filter(line -> !line.startsWith(PrimarySkillType.ALCHEMY + " ")).toList();
        if (!moved.isEmpty()) {
            failures.add("a brew moved " + moved);
        }
        check(failures.isEmpty(), failures.size() + " wrong of " + brews.size() + " brews: "
                + String.join(" | ", failures));
    }

    /** A brew of {@code bottles} with one {@code ingredient} that mcMMO must turn into {@code outputs} and pay for. */
    static Brew mcmmo(String name, BlockPos pos, List<ItemStack> bottles, Item ingredient, List<ItemStack> outputs) {
        float xp = 0.0F;
        for (int i = 0; i < bottles.size(); i++) {
            xp += price(stage(bottles.get(i), outputs.get(i)));
        }
        return new Brew(name, pos, bottles, new ItemStack(ingredient), true, outputs, xp);
    }

    /** The tier ingredients no transition in {@code named} uses, in tier order (owner ruling 7: WATER_LILY). */
    static List<String> unbrewed(java.util.Set<String> named) {
        final YamlConfiguration concoctions = potionsFile().getConfigurationSection("Concoctions");
        require(concoctions != null, "potions.yml has no Concoctions section");
        final List<String> unbrewed = new ArrayList<>();
        for (String tier : TIERS) {
            for (String ingredient : concoctions.getStringList(tier)) {
                if (!named.contains(ingredient)) {
                    unbrewed.add(ingredient);
                }
            }
        }
        return unbrewed;
    }

    /** The loaded {@code Enabled_for_Hoppers} before a scenario changed it, or null when none has. */
    private static @Nullable Boolean hopperOptionBefore;

    private static YamlConfiguration generalFile() {
        require(McMMOMod.getGeneralConfig() != null, "config.yml is not loaded");
        return ((ConfigLoaderProbeAccessor) McMMOMod.getGeneralConfig()).mcmmoScenario$config();
    }

    /** Server thread: {@code Enabled_for_Hoppers} in the loaded config.yml (memory only, never saved). */
    static void setHopperOption(boolean on) {
        final YamlConfiguration general = generalFile();
        if (hopperOptionBefore == null) {
            hopperOptionBefore = general.getBoolean(HOPPER_OPTION, true);
        }
        general.set(HOPPER_OPTION, on);
        require(McMMOMod.getGeneralConfig().getEnabledForHoppers() == on, "mcMMO does not read " + HOPPER_OPTION
                + " from the loaded config");
    }

    /** Server thread: {@code Enabled_for_Hoppers} back to what it was; a no-op when no scenario changed it. */
    static void restoreHopperOption() {
        if (hopperOptionBefore != null) {
            generalFile().set(HOPPER_OPTION, hopperOptionBefore);
            hopperOptionBefore = null;
        }
    }

    /** {@code potion}'s bottle, or INCONCLUSIVE when it did not load on this version. */
    static ItemStack requireBottle(String potion) {
        final ItemStack bottle = bottle(potion);
        require(bottle != null, potion + " did not load on this version");
        return bottle;
    }
}
