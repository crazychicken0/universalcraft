package dev.universalcraft.world.mixinr26;

import dev.universalcraft.world.R26ItemLoads;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** recipes26: 1.20.1's Item.verifyTagAfterLoad, which did nothing; old items override it (R26ItemLoads). */
@Mixin(Item.class)
abstract class R26ItemMixin implements R26ItemLoads.TagChecks, R26ItemLoads.CraftingRemainder {
    @Shadow @Final private ItemStackTemplate craftingRemainingItem;

    @Override
    public void universalcraft$verifyTagAfterLoad(CompoundTag tag) {
    }

    @Override
    public Item universalcraft$craftingRemainingItem() {
        return craftingRemainingItem == null ? null : craftingRemainingItem.item().value();
    }
}
