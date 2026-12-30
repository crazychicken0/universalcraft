package dev.universalcraft.world.mixin26;

import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** 26.4 base blocks can already add a property that an older subclass adds again. */
@Mixin(StateDefinition.Builder.class)
abstract class StateDefinitionBuilderMixin {
    @Shadow @Final private Map<String, Property<?>> properties;

    @ModifyVariable(method = "add", at = @At("HEAD"), argsOnly = true)
    private Property<?>[] universalcraft$skipRepeatedInheritedProperties(Property<?>[] incoming) {
        Map<String, Property<?>> seen = new HashMap<>(properties);
        ArrayList<Property<?>> filtered = new ArrayList<>(incoming.length);
        for (Property<?> property : incoming) {
            Property<?> previous = seen.putIfAbsent(property.getName(), property);
            if (previous == null || previous != property) filtered.add(property);
        }
        return filtered.toArray(Property<?>[]::new);
    }
}
