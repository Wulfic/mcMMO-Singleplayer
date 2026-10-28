package com.gmail.nossr50.fabric.mixin;

import com.gmail.nossr50.fabric.listeners.AlchemyListener;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.item.ItemStack;
//? if >=26.3 {
import net.minecraft.server.level.ServerLevel;
//?} else {
/*import net.minecraft.world.item.alchemy.PotionBrewing;
*///?}
import net.minecraft.core.NonNullList;
import net.minecraft.core.BlockPos;
//? if <26.3 {
/*import net.minecraft.world.level.Level;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The K7 Alchemy hook: makes mcMMO take over brewing on the vanilla brewing stand (CONVERSION_TODO
 * §B). mcMMO's brewing tree includes recipes vanilla does not know, and every brew must award
 * Alchemy XP, so recipe recognition and the craft are both replaced — while vanilla still owns the
 * fuel, the brew timer, the progress bar, and the particles.
 *
 * <p>Three injections, all into {@code static} vanilla methods (hence the {@code static} handlers):
 * <ul>
 *   <li>{@code canCraft} (HEAD, cancellable) — forces the return value to {@code true} when the stand
 *       holds a recognised mcMMO brew ({@link AlchemyListener#isValidBrew}). This is what lets a
 *       custom (non-vanilla) recipe start and keep brewing; vanilla-valid recipes are unaffected
 *       (they still return true on their own).</li>
 *   <li>{@code craft} (HEAD, cancellable) — for a recognised mcMMO brew, runs
 *       {@link AlchemyListener#onBrewCraft} (transform bottles → child potions, consume the
 *       ingredient, award XP) and cancels vanilla's craft. A recipe mcMMO does not recognise falls
 *       through to vanilla unchanged.</li>
 *   <li>{@code tick} (HEAD) — the Catalysis brew-speed hook: {@link AlchemyListener#applyCatalysis}
 *       burns extra ticks off the stand's brew timer <i>before</i> vanilla's own decrement, which is
 *       what replaces the legacy {@code AlchemyBrewTask}'s hand-rolled brew loop.</li>
 * </ul>
 *
 * <p>{@code craft} is only invoked by {@code tick} once the brew timer reaches zero (with
 * {@code canCraft} still true), so it is the faithful analogue of the legacy Bukkit {@code BrewEvent}
 * completion — and it stays that way under Catalysis, because the speed-up never drives the timer to
 * zero itself (see {@code CatalysisTimer.MIN_BREW_TIME}).
 *
 * <p>The {@code tick} hook needs no client-side guard: {@code BrewingStandBlock#getTicker} returns
 * {@code null} on a client world (bytecode-verified), so this only ever runs server-side.
 */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandBlockEntityMixin {

    //? if >=26.3 {
    /**
     * ⚠️ <b>Minecraft 26.3 changed all three signatures.</b> {@code isBrewable} and {@code doBrew}
     * used to be handed the slots as a {@code NonNullList<ItemStack>}; they now take the block entity
     * and read the slots off it, and every one of the three now takes a {@code ServerLevel} rather
     * than a {@code Level}. {@code PotionBrewing} — the first parameter of the old
     * {@code isBrewable} — was deleted outright, brewing having moved to a recipe
     * ({@code BrewingRecipe} / {@code BrewingInput}) lookup. mcMMO does not consult it either way:
     * recognition is {@link AlchemyListener#isValidBrew}, which reads the slots.
     */
    private static NonNullList<ItemStack> mcmmo$slotsOf(BrewingStandBlockEntity stand) {
        return ((BrewingStandBrewTimeAccessor) stand).mcmmo$getItems();
    }

    //?}
    @Inject(method = "isBrewable", allow = 1, at = @At("HEAD"), cancellable = true)
    //? if >=26.3 {
    private static void mcmmo$forceMcMMOBrewRecognition(ServerLevel level,
            BrewingStandBlockEntity stand, CallbackInfoReturnable<Boolean> cir) {
        if (AlchemyListener.isValidBrew(mcmmo$slotsOf(stand))) {
    //?} else {
    /*private static void mcmmo$forceMcMMOBrewRecognition(PotionBrewing registry,
            NonNullList<ItemStack> slots, CallbackInfoReturnable<Boolean> cir) {
        if (AlchemyListener.isValidBrew(slots)) {
    *///?}
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "doBrew", allow = 1, at = @At("HEAD"), cancellable = true)
    //? if >=26.3 {
    private static void mcmmo$onBrewCraft(ServerLevel level, BlockPos pos,
            BrewingStandBlockEntity stand, CallbackInfo ci) {
        final NonNullList<ItemStack> slots = mcmmo$slotsOf(stand);
    //?} else {
    /*private static void mcmmo$onBrewCraft(Level world, BlockPos pos,
            NonNullList<ItemStack> slots, CallbackInfo ci) {
    *///?}
        if (AlchemyListener.isValidBrew(slots)) {
            //? if >=26.3 {
            AlchemyListener.onBrewCraft(level, pos, slots);
            //?} else {
            /*AlchemyListener.onBrewCraft(world, pos, slots);
            *///?}
            ci.cancel();
        }
    }

    @Inject(method = "serverTick", allow = 1, at = @At("HEAD"))
    //? if >=26.3 {
    private static void mcmmo$applyCatalysisBrewSpeed(ServerLevel level, BlockPos pos,
            BlockState state, BrewingStandBlockEntity blockEntity, CallbackInfo ci) {
    //?} else {
    /*private static void mcmmo$applyCatalysisBrewSpeed(Level world, BlockPos pos, BlockState state,
            BrewingStandBlockEntity blockEntity, CallbackInfo ci) {
    *///?}
        AlchemyListener.applyCatalysis(pos, blockEntity);
    }
}
