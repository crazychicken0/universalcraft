package dev.universalcraft.forge;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import java.util.EnumMap;
import java.util.Map;

/** Forge's capability lookups on game objects, which UniversalCraft's mixins add to them. */
public final class ForgeCaps {
    /** What the mixin adds to {@link net.minecraft.world.item.Item}; mods' items override it. */
    public interface ItemAccess {
        ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt);
    }

    /** What the mixin adds to {@link ItemStack}. */
    public interface StackAccess {
        ICapabilityProvider universalcraft$capabilities();
    }

    /** Set once Fabric's Transfer API is joined up; see {@link ForgeTransfer}. */
    static volatile boolean transfer;

    private static final ClassValue<Boolean> OWNS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                Class<?> declaring = type.getMethod("getCapability", Capability.class, Direction.class).getDeclaringClass();
                return declaring != BlockEntity.class && !declaring.getName().startsWith("net.minecraft.");
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    private ForgeCaps() { }

    /** Whether a block entity class answers capability queries itself, as converted Forge mods' do. */
    static boolean ownsCapabilities(Class<?> type) {
        return OWNS.get(type);
    }

    static void joinTransfer() {
        ForgeTransfer.init();
        transfer = true;
    }

    public static <T> LazyOptional<T> item(ItemStack stack, Capability<T> cap, Direction side) {
        if (stack.isEmpty()) return LazyOptional.empty();
        ICapabilityProvider provider = ((StackAccess) (Object) stack).universalcraft$capabilities();
        return provider == null ? LazyOptional.empty() : provider.getCapability(cap, side);
    }

    /** Forge's default for items: buckets are fluid containers, everything else offers nothing unless its item says so. */
    public static ICapabilityProvider defaultItemCapabilities(ItemStack stack) {
        return stack.getItem() instanceof BucketItem ? new FluidBucketWrapper(stack) : null;
    }

    /**
     * What a block entity offers when its class does not say otherwise: as in Forge, the game's containers offer their
     * slots, through the face's slots for sided ones. Lookups are kept, so that holders hear when the block goes away.
     */
    public static final class BlockEntityDefaults {
        private final Map<Direction, LazyOptional<IItemHandler>> sided = new EnumMap<>(Direction.class);
        private LazyOptional<IItemHandler> unsided;
        private final Map<String, LazyOptional<?>> fabric = new java.util.HashMap<>();
        /** Both halves of a double chest, and the other half they were made with. */
        private LazyOptional<IItemHandler> pair;
        private BlockEntity pairedWith;

        @SuppressWarnings("unchecked")
        public <T> LazyOptional<T> get(BlockEntity be, Capability<T> cap, Direction side) {
            if (be.isRemoved()) return LazyOptional.empty();
            // The game's own containers, as Forge wrapped them: mods ask for a handler they can set slots in.
            if (cap == ForgeCapabilities.ITEM_HANDLER && be instanceof Container own && be.getClass().getName().startsWith("net.minecraft.")) {
                if (be.getBlockState().getBlock() instanceof ChestBlock chest && be.getLevel() != null) {
                    Container both = ChestBlock.getContainer(chest, be.getBlockState(), be.getLevel(), be.getBlockPos(), true);
                    BlockEntity other = both == null || both == own ? null
                            : be.getLevel().getBlockEntity(be.getBlockPos().relative(ChestBlock.getConnectedDirection(be.getBlockState())));
                    // a holder of the old pair must not go on filling a half that is gone
                    if (pair != null && pairedWith != other) dropPair();
                    if (other != null) {
                        if (pair == null) pair = LazyOptional.of(() -> new InvWrapper(both));
                        pairedWith = other;
                        return pair.cast();
                    }
                }
                if (own instanceof WorldlyContainer worldly && side != null) {
                    return (LazyOptional<T>) sided.computeIfAbsent(side, s -> LazyOptional.of(() -> new SidedInvWrapper(worldly, s)));
                }
                if (unsided == null) unsided = LazyOptional.of(() -> new InvWrapper(own));
                return unsided.cast();
            }
            // With Fabric API, whatever Fabric storage the block has, the game's containers included (a double chest is whole there).
            if (transfer && (cap == ForgeCapabilities.ITEM_HANDLER || cap == ForgeCapabilities.FLUID_HANDLER)) {
                String key = cap.getName() + "/" + side;
                LazyOptional<?> known = fabric.get(key);
                if (known == null || !known.isPresent()) {
                    known = ForgeTransfer.fromFabric(be, cap, side);
                    if (known.isPresent()) fabric.put(key, known);
                }
                return known.cast();
            }
            if (cap != ForgeCapabilities.ITEM_HANDLER || !(be instanceof Container container)) return LazyOptional.empty();
            if (container instanceof WorldlyContainer worldly && side != null) {
                return (LazyOptional<T>) sided.computeIfAbsent(side, s -> LazyOptional.of(() -> new SidedInvWrapper(worldly, s)));
            }
            if (unsided == null) unsided = LazyOptional.of(() -> new InvWrapper(container));
            return unsided.cast();
        }

        private void dropPair() {
            if (pair != null) pair.invalidate();
            pair = null;
            pairedWith = null;
        }

        public void invalidate() {
            dropPair();
            fabric.values().forEach(LazyOptional::invalidate);
            fabric.clear();
            sided.values().forEach(LazyOptional::invalidate);
            sided.clear();
            if (unsided != null) unsided.invalidate();
            unsided = null;
        }
    }
}
