package com.gmail.nossr50.mc.commands;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.compat.Inspection;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.CombatUtils;
import com.gmail.nossr50.platform.McKeys;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.platform.text.TextUtils;
import com.gmail.nossr50.skills.CombatXp;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
/*import net.minecraft.commands.suggestions.SuggestionContext;
*///?} else {
import net.minecraft.commands.SharedSuggestionProvider;
//?}
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * {@code /mcmmo inspect} (TODO.md §88.C C.5, C-D8): per table, the value mcMMO uses for a block, item or entity and
 * where it came from. The Minecraft half: find what to inspect, then hand plain ids to {@link Inspection}.
 *
 * <ul>
 *   <li>{@code /mcmmo inspect}: the held item, the block looked at and the mob looked at, each within {@link #REACH}
 *       blocks. A player only.</li>
 *   <li>{@code /mcmmo inspect block|item|entity <id>} (owner, session 119): any id in the game, from any source, the
 *       console included, so a mod author can check an id without having it in hand.</li>
 * </ul>
 *
 * <p>Read-only and ungated, as {@code /mcmmo} itself.
 */
final class InspectCommand {

    /** How far the look-at form reaches, for both the block and the mob. */
    static final double REACH = 5.0;

    @VisibleForTesting
    static final String ID_ARG = "id";

    private InspectCommand() {
    }

    /** The {@code inspect} subtree, hung under {@code /mcmmo}. */
    static @NotNull LiteralArgumentBuilder<CommandSourceStack> node() {
        return literal("inspect")
                .executes(ctx -> lookedAt(ctx.getSource()))
                .then(literal("block").then(argument(ID_ARG, IdentifierArgument.id())
                        .suggests(ids(BuiltInRegistries.BLOCK))
                        .executes(ctx -> byId(ctx.getSource(), Inspection.Subject.BLOCK,
                                IdentifierArgument.getId(ctx, ID_ARG)))))
                .then(literal("item").then(argument(ID_ARG, IdentifierArgument.id())
                        .suggests(ids(BuiltInRegistries.ITEM))
                        .executes(ctx -> byId(ctx.getSource(), Inspection.Subject.ITEM,
                                IdentifierArgument.getId(ctx, ID_ARG)))))
                .then(literal("entity").then(argument(ID_ARG, IdentifierArgument.id())
                        .suggests(ids(BuiltInRegistries.ENTITY_TYPE))
                        .executes(ctx -> byId(ctx.getSource(), Inspection.Subject.ENTITY,
                                IdentifierArgument.getId(ctx, ID_ARG)))));
    }

    private static SuggestionProvider<CommandSourceStack> ids(Registry<?> registry) {
        // 26.4 moved suggestResource from SharedSuggestionProvider (removed) onto SuggestionContext, same signature (javap).
        //? if >=26.4 {
        /*return SuggestionProviders.of((ctx, builder) -> SuggestionContext.suggestResource(registry.keySet(), builder));
        *///?} else {
        return SuggestionProviders.of((ctx, builder) -> SharedSuggestionProvider.suggestResource(registry.keySet(), builder));
        //?}
    }

    // --- the two forms ------------------------------------------------------------

    private static int lookedAt(CommandSourceStack source) throws CommandSyntaxException {
        final ServerPlayer player = source.getPlayerOrException();
        if (!sessionLoaded(source)) {
            return 0;
        }
        final List<Inspection.Report> reports = new ArrayList<>();
        final ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) {
            reports.add(item(BuiltInRegistries.ITEM.getKey(held.getItem())));
        }
        final HitResult blockHit = player.pick(REACH, 1.0F, false);
        double entityReach = REACH;
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            final Block block = player.level().getBlockState(((BlockHitResult) blockHit).getBlockPos()).getBlock();
            reports.add(block(BuiltInRegistries.BLOCK.getKey(block)));
            // A mob behind the block is not "looked at".
            entityReach = blockHit.getLocation().distanceTo(player.getEyePosition());
        }
        final LivingEntity mob = mobLookedAt(player, entityReach);
        if (mob != null) {
            reports.add(Inspection.entity(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString(),
                    CombatUtils.categoryOf(mob), false));
        }
        if (reports.isEmpty()) {
            source.sendFailure(TextUtils.toText(
                    LocaleLoader.getString(PlatformPlayer.localeOf(source), "Commands.Inspect.Nothing")));
            return 0;
        }
        reports.forEach(r -> send(source, r));
        return reports.size();
    }

    private static int byId(CommandSourceStack source, Inspection.Subject subject, Identifier id) {
        if (!sessionLoaded(source)) {
            return 0;
        }
        final Registry<?> registry = switch (subject) {
            case BLOCK -> BuiltInRegistries.BLOCK;
            case ITEM -> BuiltInRegistries.ITEM;
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE;
        };
        // containsKey, never getValue: the block and item registries answer an unknown id with air.
        if (!registry.containsKey(id)) {
            final McLocale locale = PlatformPlayer.localeOf(source);
            source.sendFailure(TextUtils.toText(LocaleLoader.getString(locale, "Commands.Inspect.Unknown",
                    LocaleLoader.getString(locale, "Commands.Inspect.Subject." + capital(subject)), id.toString())));
            return 0;
        }
        final Inspection.Report report = switch (subject) {
            case BLOCK -> block(id);
            case ITEM -> item(id);
            case ENTITY -> entity(source, BuiltInRegistries.ENTITY_TYPE.getValue(id), id);
        };
        send(source, report);
        return 1;
    }

    // --- one subject each -----------------------------------------------------------

    private static Inspection.Report block(Identifier id) {
        final String key = McKeys.of(id);
        return Inspection.block(id.toString(), key, ConfigStringUtils.getMaterialConfigString(key),
                experience(), general(), McMMOMod.getMaterialMapStore());
    }

    private static Inspection.Report item(Identifier id) {
        return Inspection.item(id.toString(), McKeys.of(id), McMMOMod.getMaterialMapStore(),
                McMMOMod.getRepairableManager(), McMMOMod.getSalvageableManager());
    }

    /**
     * By id there is no mob to ask, so a transient one is built (never added to the level) and put through the same
     * {@link CombatUtils#categoryOf} the combat path uses. A type that will not construct, or is not a living mob, is
     * estimated from its spawn category, and says so.
     */
    private static Inspection.Report entity(CommandSourceStack source, EntityType<?> type, Identifier id) {
        Entity probe = null;
        try {
            probe = type.create(source.getLevel(), EntitySpawnReason.COMMAND);
        } catch (RuntimeException e) {
            McMMOMod.LOGGER.warn("mcMMO: /mcmmo inspect could not build a {} to read its category; estimating it "
                    + "from the spawn category instead", id, e);
        }
        if (probe instanceof LivingEntity living) {
            return Inspection.entity(id.toString(), CombatUtils.categoryOf(living), false);
        }
        return Inspection.entity(id.toString(), estimate(type.getCategory()), true);
    }

    /** A type's spawn category, in the combat path's terms. */
    @VisibleForTesting
    static CombatXp.MobCategory estimate(MobCategory category) {
        return switch (category) {
            case MONSTER -> CombatXp.MobCategory.MONSTER;
            case CREATURE -> CombatXp.MobCategory.ANIMAL;
            default -> CombatXp.MobCategory.OTHER;
        };
    }

    private static @Nullable LivingEntity mobLookedAt(ServerPlayer player, double reach) {
        final Vec3 eye = player.getEyePosition();
        final Vec3 look = player.getViewVector(1.0F).scale(reach);
        final AABB sweep = player.getBoundingBox().expandTowards(look).inflate(1.0);
        final EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(look), sweep,
                e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), reach * reach);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    // --- output -------------------------------------------------------------------

    private static void send(CommandSourceStack source, Inspection.Report report) {
        for (String line : report.lines(PlatformPlayer.localeOf(source))) {
            source.sendSuccess(() -> TextUtils.toText(line), false);
        }
    }

    private static boolean sessionLoaded(CommandSourceStack source) {
        if (experience() == null || general() == null) {
            source.sendFailure(TextUtils.toText(
                    LocaleLoader.getString(PlatformPlayer.localeOf(source), "Commands.Inspect.NoSession")));
            return false;
        }
        return true;
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    private static GeneralConfig general() {
        return McMMOMod.getGeneralConfig();
    }

    private static String capital(Inspection.Subject subject) {
        final String lower = subject.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
