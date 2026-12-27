package dev.universalcraft.forge.mixin19;

import com.mojang.datafixers.util.Pair;
import dev.universalcraft.forge.T19SlotIcon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** tinkers19: an empty-slot icon pair kept on the slot, as Forge's Slot.backgroundPair did. */
@Mixin(Slot.class)
abstract class T19SlotMixin implements T19SlotIcon {
    @Unique private Pair<ResourceLocation, ResourceLocation> universalcraft$icon;

    @Override
    public Slot universalcraft$setBackground(ResourceLocation atlas, ResourceLocation sprite) {
        universalcraft$icon = Pair.of(atlas, sprite);
        return (Slot) (Object) this;
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> universalcraft$getNoItemIcon() {
        return universalcraft$icon;
    }
}
