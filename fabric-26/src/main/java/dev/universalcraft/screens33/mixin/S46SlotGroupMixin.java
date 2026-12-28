package dev.universalcraft.screens33.mixin;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

/**
 * A group of slots is under the mouse only where one of its slots is, not in all of the rectangle around them. Screens
 * ask only the first widget under the mouse about a click, and the groups are added first: the slots of a mod's menu from
 * before 26.x are all in one group, so its rectangle took the clicks of every button the screen has between them (the
 * recipe book button of a machine).
 */
@Mixin(SlotGroup.class)
public abstract class S46SlotGroupMixin {
    @Shadow
    public abstract List<SlotWidget> children();

    public boolean isMouseOver(double x, double y) {
        for (SlotWidget slot : children()) if (slot.isMouseOver(x, y)) return true;
        return false;
    }
}
