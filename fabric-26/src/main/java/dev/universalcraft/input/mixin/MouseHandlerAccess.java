package dev.universalcraft.input.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 26.4 dropped {@code MouseHandler.xpos()} and {@code ypos()}; the fields are still there. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccess {
    @Accessor("xpos")
    double universalcraft$xpos();

    @Accessor("ypos")
    double universalcraft$ypos();
}
