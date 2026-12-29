package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEntityJoinEvent;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts the universal entity join event as a server adds an entity to a world. */
@Mixin(PersistentEntitySectionManager.class)
public abstract class U1EntityJoinMixin {
    @Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"), cancellable = true)
    private void universalcraft$join(EntityAccess access, boolean loaded, CallbackInfoReturnable<Boolean> info) {
        if (!(access instanceof Entity entity) || !UEvents.heard(UEntityJoinEvent.class)) return;
        if (UEvents.post(new UEntityJoinEvent((ULevel) (Object) entity.level(), (UEntity) (Object) entity, loaded)).cancelled()) {
            info.setReturnValue(false);
        }
    }
}
