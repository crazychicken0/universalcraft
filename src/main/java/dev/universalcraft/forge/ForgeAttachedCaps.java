package dev.universalcraft.forge;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * The capabilities mods attached to one object through AttachCapabilitiesEvent, as Forge's CapabilityDispatcher held
 * them: asked in the order they were attached, saved under their keys (only the serializable ones), and invalidated
 * together, which runs the listeners mods added.
 */
public final class ForgeAttachedCaps implements ICapabilityProvider {
    private final ResourceLocation[] keys;
    private final ICapabilityProvider[] caps;
    private final List<Runnable> listeners;

    private ForgeAttachedCaps(Map<ResourceLocation, ICapabilityProvider> attached, List<Runnable> listeners) {
        this.keys = attached.keySet().toArray(ResourceLocation[]::new);
        this.caps = attached.values().toArray(ICapabilityProvider[]::new);
        this.listeners = List.copyOf(listeners);
    }

    /** Posts the event for {@code obj}; null if nothing was attached, as Forge kept no dispatcher then. */
    public static <T> @Nullable ForgeAttachedCaps gather(Class<T> type, T obj) {
        AttachCapabilitiesEvent<T> event = new AttachCapabilitiesEvent<>(type, obj);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.getCapabilities().isEmpty() && event.getListeners().isEmpty()) return null;
        return new ForgeAttachedCaps(event.getCapabilities(), event.getListeners());
    }

    /** What has attached capabilities: block entities, through ForgeBlockEntityAttachMixin. */
    public interface Holder {
        @Nullable ForgeAttachedCaps universalcraft$attached();
    }

    /** The capabilities attached to a block entity, or nothing. */
    public static <T> LazyOptional<T> attached(Object holder, Capability<T> cap, @Nullable Direction side) {
        ForgeAttachedCaps caps = ((Holder) holder).universalcraft$attached();
        return caps == null ? LazyOptional.empty() : caps.getCapability(cap, side);
    }

    private static final java.util.Set<Class<?>> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * A stack's capabilities: the item's own first, then those mods attached, as Forge's dispatcher had them. Forge
     * also saved attached serializable capabilities with the stack; stacks now keep only data components, so their
     * state is not saved, which is logged once for each kind.
     */
    public static @Nullable ICapabilityProvider forStack(net.minecraft.world.item.ItemStack stack, @Nullable ICapabilityProvider own) {
        ForgeAttachedCaps attached = gather(net.minecraft.world.item.ItemStack.class, stack);
        if (attached == null) return own;
        for (ICapabilityProvider c : attached.caps) {
            if (c instanceof ICapabilitySerializable<?> && WARNED.add(c.getClass())) {
                org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("{} is attached to item stacks and has state; it is not saved with the stack", c.getClass().getName());
            }
        }
        if (own == null) return attached;
        return new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
                LazyOptional<T> mine = own.getCapability(cap, side);
                return mine.isPresent() ? mine : attached.getCapability(cap, side);
            }
        };
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        for (ICapabilityProvider c : caps) {
            LazyOptional<T> ret = c.getCapability(cap, side);
            if (ret == null) throw new IllegalStateException(c.getClass() + " returned null in getCapability; return LazyOptional.empty() instead");
            if (ret.isPresent()) return ret;
        }
        return LazyOptional.empty();
    }

    /** Whether any attached capability has state to save. */
    public boolean saves() {
        for (ICapabilityProvider c : caps) if (c instanceof ICapabilitySerializable<?>) return true;
        return false;
    }

    @SuppressWarnings("unchecked")
    public CompoundTag serialize() {
        CompoundTag nbt = new CompoundTag();
        for (int i = 0; i < caps.length; i++) {
            if (caps[i] instanceof ICapabilitySerializable<?> s) nbt.put(keys[i].toString(), ((ICapabilitySerializable<Tag>) s).serializeNBT());
        }
        return nbt;
    }

    @SuppressWarnings("unchecked")
    public void deserialize(CompoundTag nbt) {
        for (int i = 0; i < caps.length; i++) {
            String key = keys[i].toString();
            if (caps[i] instanceof ICapabilitySerializable<?> s && nbt.contains(key)) ((ICapabilitySerializable<Tag>) s).deserializeNBT(nbt.get(key));
        }
    }

    public void invalidate() {
        listeners.forEach(Runnable::run);
    }
}