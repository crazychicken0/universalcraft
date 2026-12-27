package dev.universalcraft.world.mixin;

import dev.universalcraft.world.LiveData;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(CustomData.class)
abstract class CustomDataMixin implements LiveData {
    @Unique private boolean universalcraft$live;

    @Override public boolean universalcraft$isLive() { return universalcraft$live; }
    @Override public void universalcraft$setLive() { universalcraft$live = true; }
}
