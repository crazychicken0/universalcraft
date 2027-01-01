package dev.universalcraft.render.mixin.client;

import dev.universalcraft.shim.ClientColors;
import dev.universalcraft.shim.LegacyEggColors;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpawnEggItem.class)
abstract class LegacyEggTintMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void universalcraft$eggTints(Item.Properties properties, CallbackInfo ci) {
        var colors = LegacyEggColors.take(properties);
        if (colors != null) {
            ClientColors.registerItem((stack, index) -> index == 0 ? colors.background() : colors.highlight(),
                    (SpawnEggItem) (Object) this);
        }
    }
}
