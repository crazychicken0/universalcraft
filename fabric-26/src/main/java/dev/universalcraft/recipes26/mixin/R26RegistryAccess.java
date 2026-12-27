package dev.universalcraft.recipes26.mixin;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** recipes26: the registry's value-keyed maps, moved from a placeholder to the recipe read for it (R26Recipes). */
@Mixin(MappedRegistry.class)
public interface R26RegistryAccess {
    @Accessor("byValue")
    Map<Object, Object> universalcraft$byValue();

    @Accessor("toId")
    Reference2IntMap<Object> universalcraft$toId();
}
