package com.gmail.nossr50.mc.compat;

import com.gmail.nossr50.config.compat.CompatFile;
import com.gmail.nossr50.config.compat.CompatTable;
import com.gmail.nossr50.config.compat.GearDefaults;
import com.gmail.nossr50.datatypes.skills.ItemType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.Materials;
import com.gmail.nossr50.platform.McKeys;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableManager;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableManager;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.text.RegistryKeys;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Minecraft half of Repair and Salvage for other mods' gear (TODO.md §88.C C.4): at server start, read each
 * damageable item's {@code minecraft:repairable} component and the crafting / smithing recipes that make it, hand them
 * to {@link GearDefaults} as plain keys, and register what it resolves into the session's Repair and Salvage managers
 * beside {@code repair.vanilla.yml} / {@code salvage.vanilla.yml}'s entries, for the keys those did not register.
 *
 * <p>Vanilla API only, the same calls on every node (measured 26.1.2 / 26.2 / 26.3), so no per-loader code. A recipe's
 * result is read from its public {@code display()} (its own field is private on every node), and an ingredient is
 * only asked {@code acceptsItem} about the candidate materials ({@code Ingredient#items()} is deprecated).
 *
 * <p><b>Fail closed.</b> Any throw registers nothing more and logs an ERROR: the YAML entries stand, modded gear is
 * left to the vanilla anvil.
 */
public final class GearScan {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/ModGear");

    private GearScan() {
    }

    /**
     * Resolve and register this session's modded Repair / Salvage entries.
     *
     * @param autoRepair  {@code config.yml} {@code Mod_Defaults.Repair} (already off when {@code Enabled} is off)
     * @param autoSalvage {@code config.yml} {@code Mod_Defaults.Salvage}
     */
    public static void run(@NotNull MinecraftServer server, boolean autoRepair, boolean autoSalvage) {
        GearDefaults.Resolution.reset();
        final RepairableManager repairManager = McMMOMod.getRepairableManager();
        final SalvageableManager salvageManager = McMMOMod.getSalvageableManager();
        if (repairManager == null || salvageManager == null) {
            LOGGER.error("The Repair / Salvage tables were not loaded, so other mods' gear gets no Repair or Salvage "
                    + "entries this session.");
            return;
        }
        try {
            final CompatTable files = CompatTable.current();
            final Map<String, List<String>> repairSets = new HashMap<>();
            final Map<String, Set<Item>> candidates = new HashMap<>();
            final List<GearDefaults.ModItem> modded = new ArrayList<>();
            for (Holder.Reference<Item> holder : (Iterable<Holder.Reference<Item>>)
                    BuiltInRegistries.ITEM.listElements()::iterator) {
                final Item item = holder.value();
                final int maxDamage = item.getDefaultInstance().getMaxDamage();
                if (maxDamage <= 0) {
                    continue;
                }
                final String key = McKeys.of(item);
                final List<Item> set = repairSet(item);
                repairSets.put(key, set.stream().map(McKeys::of).toList());
                final Set<Item> mine = new LinkedHashSet<>(set);
                if (RegistryKeys.isVanilla(key)) {
                    // Only for the self-check: the shipped material of a vanilla row is counted too.
                    shippedMaterial(repairManager, key).ifPresent(mine::add);
                } else {
                    modded.add(new GearDefaults.ModItem(key, maxDamage, repairSets.get(key)));
                    fileMaterial(files.repair(key)).ifPresent(mine::add);
                    fileMaterial(files.salvage(key)).ifPresent(mine::add);
                }
                candidates.put(key, mine);
            }

            final List<GearDefaults.Recipe> recipes = recipes(server, candidates);
            final GearDefaults.Counts counts = new GearDefaults.Counts(recipes);
            final List<Repairable> shippedRepairables = loaded(repairManager, repairSets.keySet());
            final List<Salvageable> shippedSalvageables = loaded(salvageManager, repairSets.keySet());
            final GearDefaults.Vanilla vanilla = new GearDefaults.Vanilla(shippedRepairables, shippedSalvageables);
            final MaterialMapStore store = McMMOMod.getMaterialMapStore();
            final GearDefaults.Resolution resolution = GearDefaults.resolve(modded, counts, vanilla, files,
                    repairManager::isRepairable, salvageManager::isSalvageable,
                    new GearDefaults.Switches(autoRepair, autoSalvage),
                    key -> store.isTool(key) ? ItemType.TOOL : store.isArmor(key) ? ItemType.ARMOR : ItemType.OTHER);

            resolution.diagnostics().forEach(d -> LOGGER.warn(d.message()));
            repairManager.registerRepairables(resolution.repairables());
            salvageManager.registerSalvageables(resolution.salvageables());
            GearDefaults.Resolution.install(resolution);
            LOGGER.info("Other mods' gear: {} damageable modded items, {} crafting / smithing recipes read; {}{}.",
                    modded.size(), recipes.size(), resolution.summary(),
                    autoRepair && autoSalvage ? "" : " (automatic repair " + onOff(autoRepair) + ", salvage "
                            + onOff(autoSalvage) + ": config.yml Mod_Defaults)");
            LOGGER.info(GearDefaults.SelfCheck.of(shippedRepairables, repairSets, counts).line());
        } catch (RuntimeException e) {
            GearDefaults.Resolution.reset();
            LOGGER.error("Could not resolve Repair / Salvage for other mods' gear at server start; it gets none this "
                    + "session (repair.vanilla.yml / salvage.vanilla.yml rows still apply).", e);
        }
    }

    private static String onOff(boolean on) {
        return on ? "on" : "off";
    }

    /** The component's items, in its order; empty when it has none. */
    private static List<Item> repairSet(Item item) {
        final net.minecraft.world.item.enchantment.Repairable component =
                item.getDefaultInstance().get(DataComponents.REPAIRABLE);
        return component == null ? List.of() : component.items().stream().map(Holder::value).toList();
    }

    private static Optional<Item> shippedMaterial(RepairableManager manager, String key) {
        final Repairable row = manager.getRepairable(key);
        return row == null ? Optional.empty() : Materials.item(row.getRepairMaterial());
    }

    private static Optional<Item> fileMaterial(CompatFile.@Nullable Gear gear) {
        return gear == null ? Optional.empty() : Materials.item(gear.material());
    }

    /** The YAML's own rows for these keys (the managers can only be asked by key). */
    private static List<Repairable> loaded(RepairableManager manager, Set<String> keys) {
        return keys.stream().map(manager::getRepairable).filter(Objects::nonNull).toList();
    }

    private static List<Salvageable> loaded(SalvageableManager manager, Set<String> keys) {
        return keys.stream().map(manager::getSalvageable).filter(Objects::nonNull).toList();
    }

    /**
     * Every crafting recipe and smithing transform making a damageable item, as plain keys. A crafting recipe counts
     * every ingredient slot; a smithing transform its addition slot only (the template and the base item are not what
     * the upgrade cost). Each slot holds the candidate materials it accepts.
     */
    private static List<GearDefaults.Recipe> recipes(MinecraftServer server, Map<String, Set<Item>> candidates) {
        final List<GearDefaults.Recipe> out = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            final Recipe<?> recipe = holder.value();
            final ItemStackTemplate result = result(recipe);
            if (result == null) {
                continue;
            }
            final String key = McKeys.of(result.item().value());
            final Set<Item> mine = candidates.get(key);
            if (mine == null) {
                continue; // not a damageable item
            }
            final List<Ingredient> slots;
            if (recipe.getType() == RecipeType.CRAFTING) {
                final PlacementInfo placement = recipe.placementInfo();
                if (placement.isImpossibleToPlace()) {
                    continue;
                }
                slots = placement.ingredients();
            } else if (recipe instanceof SmithingTransformRecipe smithing) {
                slots = smithing.additionIngredient().map(List::of).orElse(List.of());
            } else {
                continue;
            }
            out.add(new GearDefaults.Recipe(holder.id().identifier().toString(), key, result.count(),
                    slots.stream().map(slot -> accepted(slot, mine)).toList()));
        }
        return out;
    }

    private static Set<String> accepted(Ingredient slot, Set<Item> candidates) {
        return candidates.stream()
                .filter(item -> slot.acceptsItem(BuiltInRegistries.ITEM.wrapAsHolder(item)))
                .map(McKeys::of)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** What a recipe makes, from its first display that names one item; {@code null} when none does. */
    private static @Nullable ItemStackTemplate result(Recipe<?> recipe) {
        for (RecipeDisplay display : recipe.display()) {
            final SlotDisplay slot = display.result();
            if (slot instanceof SlotDisplay.ItemStackSlotDisplay stack) {
                return stack.stack();
            }
            if (slot instanceof SlotDisplay.ItemSlotDisplay item) {
                return new ItemStackTemplate(item.item().value());
            }
        }
        return null;
    }
}
