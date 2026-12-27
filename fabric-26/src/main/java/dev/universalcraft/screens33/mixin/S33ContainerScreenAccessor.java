package dev.universalcraft.screens33.mixin;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface S33ContainerScreenAccessor {
    @Invoker("getHoveredSlot")
    SlotWidget universalcraft$hoveredSlot();
}