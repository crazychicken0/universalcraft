package dev.universalcraft.forge;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;

/**
 * Forge's Slot.setBackground / getNoItemIcon: the atlas and sprite shown in an empty slot. The game has no such pair, so
 * a mixin (T19SlotMixin) keeps it on the slot. Mods' overrides of both become these hooks (rules/tinkers19.rules).
 */
public interface T19SlotIcon {
    Slot universalcraft$setBackground(ResourceLocation atlas, ResourceLocation sprite);

    Pair<ResourceLocation, ResourceLocation> universalcraft$getNoItemIcon();
}
