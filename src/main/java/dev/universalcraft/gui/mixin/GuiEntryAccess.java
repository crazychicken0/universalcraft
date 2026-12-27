package dev.universalcraft.gui.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A list entry's list and content box, to tell old entry renderers what the list used to pass (the class is protected). */
@Mixin(targets = "net.minecraft.client.gui.components.AbstractSelectionList$Entry")
public interface GuiEntryAccess {
    @Accessor("list") net.minecraft.client.gui.components.AbstractSelectionList<?> universalcraft$list();
    @Invoker("getContentX") int universalcraft$contentX();
    @Invoker("getContentY") int universalcraft$contentY();
    @Invoker("getContentWidth") int universalcraft$contentWidth();
    @Invoker("getContentHeight") int universalcraft$contentHeight();
}
