package dev.universalcraft.render.mixin;

import dev.universalcraft.neo.NeoClientPackFinders;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Arrays;

/** Include mod-provided data packs among a world's, as NeoForge's AddPackFindersEvent does (TaCZ's gun packs). */
@Mixin(ServerPacksSource.class)
abstract class ServerPackFindersMixin {
    @ModifyArg(method = {"createPackRepository(Ljava/nio/file/Path;Lnet/minecraft/world/level/validation/DirectoryValidator;)Lnet/minecraft/server/packs/repository/PackRepository;",
            "createVanillaTrustedRepository"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/repository/PackRepository;<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V"),
            index = 0)
    private static RepositorySource[] universalcraft$serverPackFinders(RepositorySource[] original) {
        var sources = Arrays.copyOf(original, original.length + 1);
        sources[original.length] = NeoClientPackFinders.source(PackType.SERVER_DATA);
        return sources;
    }
}
