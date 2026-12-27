package dev.universalcraft.forge.mixin23;

import dev.universalcraft.shim.T23EarlyComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** tinkers23 (26.4): keeps what is set, for items asked about their components before the game has bound them. */
@Mixin(Item.Properties.class)
public abstract class T23PropertiesMixin implements T23EarlyComponents {
    @Unique
    private final DataComponentMap.Builder universalcraft$own = DataComponentMap.builder();

    @Override
    public DataComponentMap.Builder universalcraft$own() {
        return universalcraft$own;
    }

    @Inject(method = "component", at = @At("HEAD"))
    private <T> void universalcraft$record(DataComponentType<T> type, T value, CallbackInfoReturnable<Item.Properties> cir) {
        universalcraft$own.set(type, value);
    }
}