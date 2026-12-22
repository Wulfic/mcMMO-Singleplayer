package com.gmail.nossr50.mc.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
/*import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
*///?}

/**
 * mcMMO's command suggestions: one body, every node (TODO.md §103).
 *
 * <p>26.4 suggests through {@code CustomSuggestion}. Fabric API's command mixin refuses a bare lambda in
 * {@code RequiredArgumentBuilder#suggests} ({@code UnsupportedOperationException: Invalid suggestion type}, measured on
 * 26.4.1 by {@code McMMOCommandsTest}), and vanilla's command packet serialises only a {@code CustomSuggestion}
 * ({@code CustomSuggestion#unwrapOrThrow}, javap). A {@code ServerOnlyCustomSuggestion} is vanilla's ask-the-server
 * kind, which a plain lambda already was before 26.4. On 26.1 – 26.3 the body is the provider itself.
 *
 * <p>The body takes a {@code CommandContext<?>}: on 26.4 the suggestion side's context is a
 * {@code CommandContext<? extends SuggestionContext>}, not a {@code CommandSourceStack} one, so a body reads arguments
 * ({@code StringArgumentType.getString}) and never the source.
 */
final class SuggestionProviders {

    private SuggestionProviders() {
    }

    /** What a suggestion computes. Reads only the context's arguments, never its source. */
    @FunctionalInterface
    interface Body {
        CompletableFuture<Suggestions> suggest(CommandContext<?> ctx, SuggestionsBuilder builder)
                throws CommandSyntaxException;
    }

    /** {@code body} as the provider this Minecraft accepts in {@code RequiredArgumentBuilder#suggests}. */
    static SuggestionProvider<CommandSourceStack> of(Body body) {
        //? if >=26.4 {
        /*final ServerOnlyCustomSuggestion custom = (server, ctx, builder) -> body.suggest(ctx, builder);
        return custom.toBrigadier();
        *///?} else {
        return body::suggest;
        //?}
    }
}
