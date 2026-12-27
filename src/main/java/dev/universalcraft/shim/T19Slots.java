package dev.universalcraft.shim;

import com.mojang.datafixers.util.Pair;
import dev.universalcraft.forge.T19SlotIcon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;

/** Forge's Slot.setBackground / getNoItemIcon as calls (rules/tinkers19.rules; see T19SlotIcon). */
public final class T19Slots {
    private T19Slots() { }

    public static Slot setBackground(Slot slot, ResourceLocation atlas, ResourceLocation sprite) {
        return ((T19SlotIcon) slot).universalcraft$setBackground(atlas, sprite);
    }

    public static Pair<ResourceLocation, ResourceLocation> getNoItemIcon(Slot slot) {
        return ((T19SlotIcon) slot).universalcraft$getNoItemIcon();
    }
}
