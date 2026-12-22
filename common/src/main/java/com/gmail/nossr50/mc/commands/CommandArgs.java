package com.gmail.nossr50.mc.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
//? if >=26.4 {
/*import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
*///?} else {
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
//?}

/**
 * The two Brigadier argument kinds mcMMO's commands take, as this Minecraft accepts them (TODO.md §103).
 *
 * <p>26.4 serialises every argument through {@code SerializableArgument}: Fabric API's command mixin refuses a raw
 * {@code StringArgumentType.word()} in {@code Commands#argument} ({@code UnsupportedOperationException: Invalid
 * argument type: string()}, measured on 26.4.1 by {@code McMMOCommandsTest}), and vanilla wraps the primitives as
 * {@code StringArgument} / {@code IntegerArgument} with getters of their own (javap). 26.1 – 26.3 take Brigadier's.
 */
final class CommandArgs {

    private CommandArgs() {
    }

    /** One unquoted word: a skill or sub-skill token. */
    static ArgumentType<String> word() {
        //? if >=26.4 {
        /*return StringArgument.word();
        *///?} else {
        return StringArgumentType.word();
        //?}
    }

    /** An integer of at least {@code min}. */
    static ArgumentType<Integer> integer(int min) {
        //? if >=26.4 {
        /*return IntegerArgument.integer(min);
        *///?} else {
        return IntegerArgumentType.integer(min);
        //?}
    }

    static String getString(CommandContext<?> ctx, String name) {
        //? if >=26.4 {
        /*return StringArgument.getString(ctx, name);
        *///?} else {
        return StringArgumentType.getString(ctx, name);
        //?}
    }

    static int getInteger(CommandContext<?> ctx, String name) {
        //? if >=26.4 {
        /*return IntegerArgument.getInteger(ctx, name);
        *///?} else {
        return IntegerArgumentType.getInteger(ctx, name);
        //?}
    }
}
