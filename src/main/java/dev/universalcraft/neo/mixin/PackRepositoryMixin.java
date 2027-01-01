package dev.universalcraft.neo.mixin;

import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Set;

/** NeoForge exposes this method on PackRepository; 26.4 keeps the same source set but removed the method. */
@Mixin(PackRepository.class)
abstract class PackRepositoryMixin {
    @Shadow @Final private Set<RepositorySource> sources;

    @Unique
    public void addPackFinder(RepositorySource source) {
        sources.add(source);
    }
}
