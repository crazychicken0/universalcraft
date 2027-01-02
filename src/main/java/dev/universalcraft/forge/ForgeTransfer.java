package dev.universalcraft.forge;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Joins Forge capabilities and Fabric's Transfer API, both ways. Converted Forge block entities that offer item or
 * fluid handlers are found by hoppers, pipes and other Fabric mods through ItemStorage and FluidStorage; converted mods
 * asking any other block entity for those capabilities get its Fabric storage. Loaded only when Fabric API is.
 *
 * <p>Forge handlers act at once, Fabric storages inside transactions. A Forge handler therefore only simulates while
 * the transaction is open and does the real move when the outermost transaction commits; so that this stays exact,
 * each handler takes part in at most one move per transaction, and further attempts in it move nothing.
 * Fabric counts fluid in droplets, 81 to a millibucket; amounts that are not whole millibuckets are not moved.
 */
public final class ForgeTransfer {
    static final long DROPLETS = 81;
    private static final ThreadLocal<Boolean> ASKING = ThreadLocal.withInitial(() -> false);
    private static volatile boolean enabled;

    private ForgeTransfer() { }

    public static void init() {
        enabled = true;
        FluidStorage.SIDED.registerFallback((level, pos, state, be, side) -> {
            IFluidHandler h = forgeHandler(be, ForgeCapabilities.FLUID_HANDLER, side);
            return h == null ? null : new FluidHandlerStorage(h);
        });
        ItemStorage.SIDED.registerFallback((level, pos, state, be, side) -> {
            IItemHandler h = forgeHandler(be, ForgeCapabilities.ITEM_HANDLER, side);
            return h == null ? null : new ItemHandlerStorage(h);
        });
    }

    public static boolean enabled() {
        return enabled;
    }

    /** The handler a converted Forge block entity offers itself, never one that came from Fabric's side. */
    private static <T> T forgeHandler(BlockEntity be, Capability<T> cap, Direction side) {
        if (be == null || ASKING.get() || !ForgeCaps.ownsCapabilities(be.getClass())) return null;
        ASKING.set(true);
        try {
            return ((ICapabilityProvider) be).getCapability(cap, side).resolve().orElse(null);
        } finally {
            ASKING.set(false);
        }
    }

    /** For a block entity that is not a converted Forge one: its Fabric storage as a Forge handler, or empty. */
    @SuppressWarnings("unchecked")
    static <T> LazyOptional<T> fromFabric(BlockEntity be, Capability<T> cap, Direction side) {
        Level level = be.getLevel();
        if (level == null || ASKING.get()) return LazyOptional.empty();
        ASKING.set(true);
        try {
            if (cap == ForgeCapabilities.FLUID_HANDLER) {
                Storage<FluidVariant> s = FluidStorage.SIDED.find(level, be.getBlockPos(), be.getBlockState(), be, side);
                return s == null ? LazyOptional.empty() : LazyOptional.of(() -> (T) new StorageFluidHandler(s));
            }
            if (cap == ForgeCapabilities.ITEM_HANDLER) {
                Storage<ItemVariant> s = ItemStorage.SIDED.find(level, be.getBlockPos(), be.getBlockState(), be, side);
                return s == null ? LazyOptional.empty() : LazyOptional.of(() -> (T) new StorageItemHandler(s));
            }
            return LazyOptional.empty();
        } finally {
            ASKING.set(false);
        }
    }

    // ---- fluid amounts and kinds ----

    static FluidVariant variant(FluidStack stack) {
        if (stack.isEmpty()) return FluidVariant.blank();
        if (!stack.hasTag()) return FluidVariant.of(stack.getFluid());
        return FluidVariant.of(stack.getFluid(), DataComponentPatch.builder().set(DataComponents.CUSTOM_DATA, CustomData.of(stack.getTag())).build());
    }

    static FluidStack stack(FluidVariant variant, int amount) {
        if (variant.isBlank() || amount <= 0) return FluidStack.EMPTY;
        CustomData data = ForgeGame.customData(variant);
        CompoundTag tag = data == null ? null : data.copyTag();
        return new FluidStack(variant.getFluid(), amount, tag);
    }

    private static int millibuckets(long droplets) {
        return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS);
    }

    /** Lets a Forge handler move once per outermost transaction, when that transaction commits. */
    private static final class Once {
        private final Set<TransactionContext> used = Collections.newSetFromMap(new WeakHashMap<>());

        /**
         * Claims this handler's one move in the outermost transaction. A nested transaction that is aborted does not
         * undo the claim, so the handler then sits out the rest of the transaction: it can move less, never wrongly.
         */
        boolean claim(TransactionContext tx, Runnable onCommit) {
            TransactionContext outer = tx.getOpenTransaction(0);
            if (!used.add(outer)) return false;
            boolean[] committedHere = {true};
            // Follows the move up through each enclosing transaction, as Fabric's own participants do.
            tx.addCloseCallback(new TransactionContext.CloseCallback() {
                @Override
                public void onClose(TransactionContext context, TransactionContext.Result result) {
                    if (result.wasAborted()) committedHere[0] = false;
                    else if (context.nestingDepth() > 0) context.getOpenTransaction(context.nestingDepth() - 1).addCloseCallback(this);
                }
            });
            tx.addOuterCloseCallback(result -> {
                used.remove(outer);
                if (result.wasCommitted() && committedHere[0]) onCommit.run();
            });
            return true;
        }
    }

    // ---- for NeoForge's side (dev.universalcraft.neo.NeoTransfer) ----

    public static Storage<FluidVariant> fluids(IFluidHandler handler) {
        return new FluidHandlerStorage(handler);
    }

    public static Storage<ItemVariant> items(IItemHandler handler) {
        return new ItemHandlerStorage(handler);
    }

    public static IFluidHandler handler(Storage<FluidVariant> storage) {
        return new StorageFluidHandler(storage);
    }

    public static IItemHandler handler(Storage<ItemVariant> storage, boolean items) {
        return new StorageItemHandler(storage);
    }

    // ---- Forge handlers seen from Fabric ----

    static final class FluidHandlerStorage implements Storage<FluidVariant> {
        private final IFluidHandler handler;
        private final Once once = new Once();

        FluidHandlerStorage(IFluidHandler handler) {
            this.handler = handler;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext tx) {
            int mb = millibuckets(maxAmount);
            if (resource.isBlank() || mb <= 0) return 0;
            FluidStack offer = stack(resource, mb);
            int fits = handler.fill(offer, IFluidHandler.FluidAction.SIMULATE);
            if (fits <= 0 || !once.claim(tx, () -> handler.fill(stack(resource, fits), IFluidHandler.FluidAction.EXECUTE))) return 0;
            return fits * DROPLETS;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {
            int mb = millibuckets(maxAmount);
            if (resource.isBlank() || mb <= 0) return 0;
            FluidStack wanted = stack(resource, mb);
            FluidStack out = handler.drain(wanted, IFluidHandler.FluidAction.SIMULATE);
            int got = out.isEmpty() || !out.isFluidEqual(wanted) ? 0 : out.getAmount();
            if (got <= 0 || !once.claim(tx, () -> handler.drain(stack(resource, got), IFluidHandler.FluidAction.EXECUTE))) return 0;
            return got * DROPLETS;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (int i = 0; i < handler.getTanks(); i++) {
                int tank = i;
                views.add(new StorageView<>() {
                    @Override
                    public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {
                        FluidStack in = handler.getFluidInTank(tank);
                        return in.isEmpty() || !variant(in).equals(resource) ? 0 : FluidHandlerStorage.this.extract(resource, maxAmount, tx);
                    }

                    @Override
                    public boolean isResourceBlank() {
                        return handler.getFluidInTank(tank).isEmpty();
                    }

                    @Override
                    public FluidVariant getResource() {
                        return variant(handler.getFluidInTank(tank));
                    }

                    @Override
                    public long getAmount() {
                        return handler.getFluidInTank(tank).getAmount() * DROPLETS;
                    }

                    @Override
                    public long getCapacity() {
                        return handler.getTankCapacity(tank) * DROPLETS;
                    }
                });
            }
            return views.iterator();
        }
    }

    static final class ItemHandlerStorage implements Storage<ItemVariant> {
        private final IItemHandler handler;
        private final Once once = new Once();

        ItemHandlerStorage(IItemHandler handler) {
            this.handler = handler;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {
            if (resource.isBlank() || maxAmount <= 0) return 0;
            int left = (int) Math.min(maxAmount, Integer.MAX_VALUE);
            List<int[]> plan = new ArrayList<>();
            for (int slot = 0; slot < handler.getSlots() && left > 0; slot++) {
                int offer = Math.min(left, resource.toStack().getMaxStackSize());
                ItemStack rest = handler.insertItem(slot, resource.toStack(offer), true);
                int took = offer - rest.getCount();
                if (took > 0) {
                    plan.add(new int[]{slot, took});
                    left -= took;
                }
            }
            long moved = (long) Math.min(maxAmount, Integer.MAX_VALUE) - left;
            if (moved <= 0 || !once.claim(tx, () -> plan.forEach(p -> handler.insertItem(p[0], resource.toStack(p[1]), false)))) return 0;
            return moved;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
            if (resource.isBlank() || maxAmount <= 0) return 0;
            int left = (int) Math.min(maxAmount, Integer.MAX_VALUE);
            List<int[]> plan = new ArrayList<>();
            for (int slot = 0; slot < handler.getSlots() && left > 0; slot++) {
                if (!resource.matches(handler.getStackInSlot(slot))) continue;
                ItemStack got = handler.extractItem(slot, left, true);
                if (got.isEmpty() || !resource.matches(got)) continue;
                plan.add(new int[]{slot, got.getCount()});
                left -= got.getCount();
            }
            long moved = (long) Math.min(maxAmount, Integer.MAX_VALUE) - left;
            if (moved <= 0 || !once.claim(tx, () -> plan.forEach(p -> handler.extractItem(p[0], p[1], false)))) return 0;
            return moved;
        }

        @Override
        public Iterator<StorageView<ItemVariant>> iterator() {
            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (int i = 0; i < handler.getSlots(); i++) {
                int slot = i;
                views.add(new StorageView<>() {
                    @Override
                    public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
                        if (!resource.matches(handler.getStackInSlot(slot))) return 0;
                        ItemStack got = handler.extractItem(slot, (int) Math.min(maxAmount, Integer.MAX_VALUE), true);
                        int n = got.isEmpty() ? 0 : got.getCount();
                        if (n <= 0 || !ItemHandlerStorage.this.once.claim(tx, () -> handler.extractItem(slot, n, false))) return 0;
                        return n;
                    }

                    @Override
                    public boolean isResourceBlank() {
                        return handler.getStackInSlot(slot).isEmpty();
                    }

                    @Override
                    public ItemVariant getResource() {
                        return ItemVariant.of(handler.getStackInSlot(slot));
                    }

                    @Override
                    public long getAmount() {
                        return handler.getStackInSlot(slot).getCount();
                    }

                    @Override
                    public long getCapacity() {
                        ItemStack s = handler.getStackInSlot(slot);
                        return Math.min(handler.getSlotLimit(slot), s.isEmpty() ? 64 : s.getMaxStackSize());
                    }
                });
            }
            return views.iterator();
        }
    }

    // ---- Fabric storages seen from Forge ----

    private static Transaction open() {
        return Transaction.isOpen() ? Transaction.getCurrentUnsafe().openNested() : Transaction.openOuter();
    }

    static final class StorageFluidHandler implements IFluidHandler {
        private final Storage<FluidVariant> storage;

        StorageFluidHandler(Storage<FluidVariant> storage) {
            this.storage = storage;
        }

        private List<StorageView<FluidVariant>> views() {
            List<StorageView<FluidVariant>> out = new ArrayList<>();
            storage.iterator().forEachRemaining(out::add);
            return out;
        }

        @Override
        public int getTanks() {
            return Math.max(1, views().size());
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            List<StorageView<FluidVariant>> v = views();
            if (tank >= v.size() || v.get(tank).isResourceBlank()) return FluidStack.EMPTY;
            return stack(v.get(tank).getResource(), millibuckets(v.get(tank).getAmount()));
        }

        @Override
        public int getTankCapacity(int tank) {
            List<StorageView<FluidVariant>> v = views();
            return tank >= v.size() ? 0 : millibuckets(v.get(tank).getCapacity());
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return storage.supportsInsertion();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            FluidVariant v = variant(resource);
            try (Transaction tx = open()) {
                long in = storage.insert(v, resource.getAmount() * DROPLETS, tx);
                long whole = in - in % DROPLETS;
                if (whole != in) {
                    tx.abort();
                    return whole == 0 ? 0 : retryFill(v, whole, action);
                }
                if (action.execute()) tx.commit();
                return millibuckets(in);
            }
        }

        private int retryFill(FluidVariant v, long droplets, FluidAction action) {
            try (Transaction tx = open()) {
                long in = storage.insert(v, droplets, tx);
                if (in % DROPLETS != 0) return 0;
                if (action.execute()) tx.commit();
                return millibuckets(in);
            }
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            return drainOf(variant(resource), resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            for (StorageView<FluidVariant> view : views()) {
                if (!view.isResourceBlank()) return drainOf(view.getResource(), maxDrain, action);
            }
            return FluidStack.EMPTY;
        }

        private FluidStack drainOf(FluidVariant v, int mb, FluidAction action) {
            try (Transaction tx = open()) {
                long out = storage.extract(v, mb * DROPLETS, tx);
                if (out % DROPLETS != 0 || out == 0) return FluidStack.EMPTY;
                if (action.execute()) tx.commit();
                return stack(v, millibuckets(out));
            }
        }
    }

    static final class StorageItemHandler implements IItemHandler {
        private final Storage<ItemVariant> storage;

        StorageItemHandler(Storage<ItemVariant> storage) {
            this.storage = storage;
        }

        private List<StorageView<ItemVariant>> views() {
            List<StorageView<ItemVariant>> out = new ArrayList<>();
            storage.iterator().forEachRemaining(out::add);
            return out;
        }

        @Override
        public int getSlots() {
            return views().size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            List<StorageView<ItemVariant>> v = views();
            if (slot >= v.size() || v.get(slot).isResourceBlank()) return ItemStack.EMPTY;
            return v.get(slot).getResource().toStack((int) Math.min(Integer.MAX_VALUE, v.get(slot).getAmount()));
        }

        /** Fabric storages do not insert into a chosen slot; the storage as a whole decides where items go. */
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (Transaction tx = open()) {
                long in = storage.insert(ItemVariant.of(stack), stack.getCount(), tx);
                if (!simulate) tx.commit();
                return stack.copyWithCount(stack.getCount() - (int) in);
            }
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            List<StorageView<ItemVariant>> v = views();
            if (amount <= 0 || slot >= v.size() || v.get(slot).isResourceBlank()) return ItemStack.EMPTY;
            ItemVariant what = v.get(slot).getResource();
            try (Transaction tx = open()) {
                long out = v.get(slot).extract(what, amount, tx);
                if (!simulate) tx.commit();
                return out <= 0 ? ItemStack.EMPTY : what.toStack((int) out);
            }
        }

        @Override
        public int getSlotLimit(int slot) {
            List<StorageView<ItemVariant>> v = views();
            return slot >= v.size() ? 0 : (int) Math.min(Integer.MAX_VALUE, v.get(slot).getCapacity());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return storage.supportsInsertion();
        }
    }
}
