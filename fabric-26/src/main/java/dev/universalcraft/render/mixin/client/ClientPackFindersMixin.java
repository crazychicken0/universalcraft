package dev.universalcraft.render.mixin.client;

import dev.universalcraft.neo.NeoClientPackFinders;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Arrays;

/** Include mod-provided resource packs in the client's first discovery and subsequent rescans. */
@Mixin(Minecraft.class)
abstract class ClientPackFindersMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/repository/PackRepository;<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V"),
            index = 0)
    private RepositorySource[] universalcraft$clientPackFinders(RepositorySource[] original) {
        var sources = Arrays.copyOf(original, original.length + 1);
        sources[original.length] = NeoClientPackFinders.source();
        return sources;
    }
}
