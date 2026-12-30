package dev.universalcraft.world.mixin26;

import java.nio.file.Path;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SavedDataStorage.class)
public interface W26SavedDataStorageAccess {
    @Accessor("dataFolder")
    Path universalcraft$dataFolder();
}
