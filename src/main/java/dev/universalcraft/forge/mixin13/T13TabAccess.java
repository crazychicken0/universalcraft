package dev.universalcraft.forge.mixin13;

import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** tinkers13: a tab's place, which T13CreativeTabs moves converted Forge mods' tabs between. */
@Mixin(CreativeModeTab.class)
public interface T13TabAccess {
    @Mutable
    @Accessor("row")
    void universalcraft$setRow(CreativeModeTab.Row row);

    @Mutable
    @Accessor("column")
    void universalcraft$setColumn(int column);
}
