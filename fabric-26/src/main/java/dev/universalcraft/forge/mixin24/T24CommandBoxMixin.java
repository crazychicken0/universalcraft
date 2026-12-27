package dev.universalcraft.forge.mixin24;

import net.minecraft.commands.CommandBox;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSetSupplier;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * tinkers24 (26.4): the game accepts only its own permission checks as a command's requirement and throws for any other
 * predicate. Mods give their own (source -> source.hasPermission(2)), so those are run as ordinary predicates.
 */
@Mixin(CommandBox.class)
abstract class T24CommandBoxMixin {
    @Inject(method = "canNodeRun", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void universalcraft$modRequirement(CommandNode<?> node, PermissionSetSupplier source, CallbackInfoReturnable<Boolean> cir) {
        if (node instanceof RootCommandNode) return;
        Predicate requirement = node.getRequirement();
        if (requirement instanceof PermissionProviderCheck) return;
        try {
            cir.setReturnValue(requirement.test(source));
        } catch (ClassCastException e) {
            // A requirement about a command source, asked while a function is compiled with permissions only.
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "convertNodePermissionCheck", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void universalcraft$keepModRequirement(Predicate<?> requirement, CallbackInfoReturnable<Predicate> cir) {
        if (!(requirement instanceof PermissionProviderCheck)) cir.setReturnValue(requirement);
    }
}