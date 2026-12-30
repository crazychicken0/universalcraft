package dev.universalcraft.world.mixinr26;

import dev.universalcraft.world.R26ItemLoads;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;

/** recipes26: 1.20.1's Item.verifyTagAfterLoad, which did nothing; old items override it (R26ItemLoads). */
@Mixin(Item.class)
abstract class R26ItemMixin implements R26ItemLoads.TagChecks {
    @Override
    public void universalcraft$verifyTagAfterLoad(CompoundTag tag) {
    }
}
