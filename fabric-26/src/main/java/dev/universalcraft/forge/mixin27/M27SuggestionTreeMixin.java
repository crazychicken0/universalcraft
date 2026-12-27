package dev.universalcraft.forge.mixin27;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.universalcraft.shim.M27Arguments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * mantle27 (26.4): the game copies the server's command tree into the tree it sends to clients and suggests from, and
 * there every argument must be a SerializableArgument and every suggestion provider a CustomSuggestion. Old mods build
 * their commands with raw Brigadier argument types and providers, so these are given their serializable form here
 * (M27Arguments); without it the game refuses the whole tree when the server starts.
 */
@Mixin(targets = "net.minecraft.commands.SuggestionBox$SuggestionNodeConverter")
abstract class M27SuggestionTreeMixin {
    @Inject(method = "convert(Lcom/mojang/brigadier/arguments/ArgumentType;)Lcom/mojang/brigadier/arguments/ArgumentType;", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldArgument(ArgumentType<?> type, CallbackInfoReturnable<ArgumentType<?>> cir) {
        ArgumentType<?> wrapped = M27Arguments.wrap(type);
        if (wrapped != null) cir.setReturnValue(wrapped);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "convert(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lcom/mojang/brigadier/suggestion/SuggestionProvider;", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldSuggestions(SuggestionProvider<?> provider, CallbackInfoReturnable cir) {
        SuggestionProvider<?> wrapped = M27Arguments.wrapSuggestions(provider);
        if (wrapped != null) cir.setReturnValue(wrapped);
    }
}
