package dev.universalcraft.render.mixin;

import dev.universalcraft.shim.ChunkUnloadHook;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge's and NeoForge's BlockEntity.onChunkUnloaded, before an unloading chunk removes its block entities. A mod tells
 * by it that a removed block entity was not broken: without it Create's steam engine looks for its tank while its chunk
 * unloads, which loads the chunk again, and closing the world never ends.
 */
@Mixin(LevelChunk.class)
abstract class ChunkUnloadedMixin {
    @Unique
    private static final Set<Class<?>> universalcraft$failed = ConcurrentHashMap.newKeySet();

    @Inject(method = "clearAllBlockEntities", at = @At("HEAD"))
    private void universalcraft$chunkUnloaded(CallbackInfo ci) {
        for (BlockEntity entity : List.copyOf(((LevelChunk) (Object) this).getBlockEntities().values())) {
            try {
                ((ChunkUnloadHook) entity).onChunkUnloaded();
            } catch (RuntimeException | LinkageError e) {
                if (universalcraft$failed.add(entity.getClass())) {
                    LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: onChunkUnloaded of {} failed (logged once)",
                            entity.getClass().getName(), e);
                }
            }
        }
    }
}