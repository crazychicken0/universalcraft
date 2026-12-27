package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeAttachedCaps;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import net.minecraftforge.items.wrapper.EntityEquipmentInvWrapper;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.PlayerArmorInvWrapper;
import net.minecraftforge.items.wrapper.PlayerInvWrapper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;
import net.minecraftforge.items.wrapper.PlayerOffhandInvWrapper;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's entity capabilities: AttachCapabilitiesEvent&lt;Entity&gt; is posted at the end of the constructor, the
 * attached capabilities answer getCapability (mods' entities override it and call super), are saved and loaded under
 * "ForgeCaps", are invalidated when the entity is removed and revived with it, all where Forge did these. Game entities
 * offer the item handlers Forge gave them.
 */
@Mixin(Entity.class)
abstract class ForgeEntityCapsMixin implements ICapabilityProvider {
    @Unique
    private @Nullable ForgeAttachedCaps universalcraft$caps;
    @Unique
    private boolean universalcraft$capsValid = true;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void universalcraft$gatherCapabilities(EntityType<?> type, Level level, CallbackInfo ci) {
        universalcraft$caps = ForgeAttachedCaps.gather(Entity.class, (Entity) (Object) this);
    }

    /** The item handlers Forge's game entities offered, made when first asked for. */
    @Unique
    private @Nullable LazyOptional<?>[] universalcraft$handlers;

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        Entity self = (Entity) (Object) this;
        if (cap == ForgeCapabilities.ITEM_HANDLER && self.isAlive()) {
            LazyOptional<?> own = universalcraft$handler(self, side);
            if (own != null) return own.cast();
        }
        return universalcraft$capsValid && universalcraft$caps != null ? universalcraft$caps.getCapability(cap, side) : LazyOptional.empty();
    }

    /**
     * As Forge had them: a horse's inventory and a container entity's slots (any side); a player's main slots from
     * above or below, armour and off hand from the sides, everything with no side; any other living entity's hands
     * from above or below, armour from the sides, both with no side.
     */
    @Unique
    private @Nullable LazyOptional<?> universalcraft$handler(Entity self, @Nullable Direction side) {
        if (universalcraft$handlers == null) {
            if (self instanceof AbstractHorse horse) {
                LazyOptional<?> inv = LazyOptional.of(() -> new InvWrapper(((ForgeHorseInventoryAccessor) horse).universalcraft$inventory()));
                universalcraft$handlers = new LazyOptional<?>[] {inv, inv, inv};
            } else if (self instanceof ContainerEntity container) {
                LazyOptional<?> inv = LazyOptional.of(() -> new InvWrapper(container));
                universalcraft$handlers = new LazyOptional<?>[] {inv, inv, inv};
            } else if (self instanceof Player player) {
                universalcraft$handlers = new LazyOptional<?>[] {
                        LazyOptional.of(() -> new PlayerMainInvWrapper(player.getInventory())),
                        LazyOptional.of(() -> new CombinedInvWrapper(new PlayerArmorInvWrapper(player.getInventory()), new PlayerOffhandInvWrapper(player.getInventory()))),
                        LazyOptional.of(() -> new PlayerInvWrapper(player.getInventory()))};
            } else if (self instanceof LivingEntity living) {
                universalcraft$handlers = EntityEquipmentInvWrapper.create(living);
            } else {
                return null;
            }
        }
        if (side == null) return universalcraft$handlers[2];
        return side.getAxis().isVertical() ? universalcraft$handlers[0] : universalcraft$handlers[1];
    }

    public void invalidateCaps() {
        if (universalcraft$handlers != null) for (LazyOptional<?> h : universalcraft$handlers) h.invalidate();
        universalcraft$handlers = null;
        if (universalcraft$capsValid && universalcraft$caps != null) universalcraft$caps.invalidate();
        universalcraft$capsValid = false;
    }

    public void reviveCaps() {
        universalcraft$capsValid = true;
    }

    @Inject(method = "setRemoved", at = @At("TAIL"))
    private void universalcraft$invalidateCaps(Entity.RemovalReason reason, CallbackInfo ci) {
        invalidateCaps();
    }

    @Inject(method = "unsetRemoved", at = @At("TAIL"))
    private void universalcraft$reviveCaps(CallbackInfo ci) {
        reviveCaps();
    }

    @Inject(method = "saveWithoutId", at = @At("HEAD"))
    private void universalcraft$saveCaps(ValueOutput output, CallbackInfo ci) {
        if (universalcraft$caps != null && universalcraft$caps.saves()) output.store("ForgeCaps", CompoundTag.CODEC, universalcraft$caps.serialize());
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void universalcraft$loadCaps(ValueInput input, CallbackInfo ci) {
        if (universalcraft$caps != null) input.read("ForgeCaps", CompoundTag.CODEC).ifPresent(universalcraft$caps::deserialize);
    }
}
