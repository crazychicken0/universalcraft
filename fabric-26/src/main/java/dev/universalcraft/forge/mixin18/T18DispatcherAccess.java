package dev.universalcraft.forge.mixin18;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(CauldronInteraction.Dispatcher.class)
public interface T18DispatcherAccess {
    @Accessor("items")
    Map<Item, CauldronInteraction> universalcraft$items();
}
