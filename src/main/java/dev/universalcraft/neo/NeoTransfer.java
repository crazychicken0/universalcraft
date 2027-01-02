package dev.universalcraft.neo;

import dev.universalcraft.forge.ForgeTransfer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Supplier;

/**
 * Joins NeoForge's block capabilities for items and fluids with Fabric's Transfer API, both ways, and so with Forge mods
 * too: a Forge smeltery pours into a NeoForge tank, and a NeoForge pipe drains a Forge one. NeoForge's classes come with
 * the mods, so they are reached by reflection. Fluids carrying extra data stay where they are: the two kinds of stack
 * hold it differently, and dropping it would lose it.
 */
final class NeoTransfer {
    /** Set while one side asks the other, so that a block never gets its own handler back through the other side. */
    private static final ThreadLocal<Boolean> ASKING = ThreadLocal.withInitial(() -> false);

    private static Method find;
    private static Object fluidCap;
    private static Object itemCap;
    private static Class<?> neoFluids;
    private static Class<?> neoItems;
    private static Constructor<?> neoStack;
    private static Method stackEmpty;
    private static Method stackFluid;
    private static Method stackAmount;
    private static Method stackPlain;
    private static Object neoEmpty;
    private static Object execute;
    private static Object simulate;

    private NeoTransfer() { }

    /** Call once NeoForge's classes are there; does nothing without them. */
    static void join() {
        ClassLoader loader = NeoTransfer.class.getClassLoader();
        try {
            Class<?> blockCap = Class.forName("net.neoforged.neoforge.capabilities.BlockCapability", true, loader);
            find = blockCap.getMethod("getCapability", Level.class, BlockPos.class, BlockState.class, BlockEntity.class, Object.class);
            fluidCap = Class.forName("net.neoforged.neoforge.capabilities.Capabilities$FluidHandler", true, loader).getField("BLOCK").get(null);
            itemCap = Class.forName("net.neoforged.neoforge.capabilities.Capabilities$ItemHandler", true, loader).getField("BLOCK").get(null);
            neoFluids = Class.forName("net.neoforged.neoforge.fluids.capability.IFluidHandler", true, loader);
            neoItems = Class.forName("net.neoforged.neoforge.items.IItemHandler", true, loader);
            Class<?> stack = Class.forName("net.neoforged.neoforge.fluids.FluidStack", true, loader);
            neoStack = stack.getConstructor(Fluid.class, int.class);
            stackEmpty = stack.getMethod("isEmpty");
            stackFluid = stack.getMethod("getFluid");
            stackAmount = stack.getMethod("getAmount");
            stackPlain = stack.getMethod("isComponentsPatchEmpty");
            neoEmpty = stack.getField("EMPTY").get(null);
            for (Object action : Class.forName("net.neoforged.neoforge.fluids.capability.IFluidHandler$FluidAction", true, loader).getEnumConstants()) {
                if (((Enum<?>) action).name().equals("EXECUTE")) execute = action;
                else simulate = action;
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            LoggerFactory.getLogger("UniversalCraft").info("UniversalCraft: NeoForge transfer not joined: {}", e.toString());
            return;
        }
        FluidStorage.SIDED.registerFallback((level, pos, state, be, side) -> {
            Object neo = ask(() -> capability(fluidCap, level, pos, state, be, side));
            return neo == null ? null : ForgeTransfer.fluids(new FromNeoFluids(neo));
        });
        ItemStorage.SIDED.registerFallback((level, pos, state, be, side) -> {
            Object neo = ask(() -> capability(itemCap, level, pos, state, be, side));
            return neo == null ? null : ForgeTransfer.items(new FromNeoItems(neo));
        });
        // Every block is registered by now; a provider added here comes after the mods' own.
        ServerLifecycleEvents.SERVER_STARTING.register(new ServerLifecycleEvents.ServerStarting() {
            private boolean done;

            @Override
            public void onServerStarting(net.minecraft.server.MinecraftServer server) {
                if (done) return;
                done = true;
                offerToNeo(loader);
            }
        });
    }

    /** NeoForge mods find Forge and Fabric tanks and inventories on blocks that give NeoForge nothing themselves. */
    private static void offerToNeo(ClassLoader loader) {
        try {
            Class<?> event = Class.forName("net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent", true, loader);
            Constructor<?> made = event.getDeclaredConstructor();
            made.setAccessible(true);
            Object registering = made.newInstance();
            Class<?> blockCap = Class.forName("net.neoforged.neoforge.capabilities.BlockCapability", true, loader);
            Class<?> provider = Class.forName("net.neoforged.neoforge.capabilities.IBlockCapabilityProvider", true, loader);
            Method register = event.getMethod("registerBlock", blockCap, provider, Block[].class);
            Block[] blocks = BuiltInRegistries.BLOCK.stream().filter(b -> b instanceof EntityBlock).toArray(Block[]::new);
            register.invoke(registering, fluidCap, proxy(provider, (p, m, a) -> toNeoFluids(a)), blocks);
            register.invoke(registering, itemCap, proxy(provider, (p, m, a) -> toNeoItems(a)), blocks);
        } catch (ReflectiveOperationException | LinkageError e) {
            LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: NeoForge mods cannot see other mods' tanks", e);
        }
    }

    /** An IBlockCapabilityProvider's arguments are level, position, state, block entity and side. */
    private static Object toNeoFluids(Object[] a) {
        return ask(() -> {
            var storage = FluidStorage.SIDED.find((Level) a[0], (BlockPos) a[1], (BlockState) a[2], (BlockEntity) a[3], (Direction) a[4]);
            if (storage == null) return null;
            IFluidHandler handler = ForgeTransfer.handler(storage);
            return proxy(neoFluids, (p, m, args) -> switch (m.getName()) {
                case "getTanks" -> handler.getTanks();
                case "getFluidInTank" -> toNeo(handler.getFluidInTank((int) args[0]));
                case "getTankCapacity" -> handler.getTankCapacity((int) args[0]);
                case "isFluidValid" -> handler.isFluidValid((int) args[0], toForge(args[1]));
                case "fill" -> handler.fill(toForge(args[0]), action(args[1]));
                case "drain" -> toNeo(args[0] instanceof Integer max ? handler.drain(max.intValue(), action(args[1]))
                        : handler.drain(toForge(args[0]), action(args[1])));
                default -> throw new UnsupportedOperationException(m.getName());
            });
        });
    }

    private static Object toNeoItems(Object[] a) {
        return ask(() -> {
            var storage = ItemStorage.SIDED.find((Level) a[0], (BlockPos) a[1], (BlockState) a[2], (BlockEntity) a[3], (Direction) a[4]);
            if (storage == null) return null;
            IItemHandler handler = ForgeTransfer.handler(storage, true);
            return proxy(neoItems, (p, m, args) -> switch (m.getName()) {
                case "getSlots" -> handler.getSlots();
                case "getStackInSlot" -> handler.getStackInSlot((int) args[0]);
                case "insertItem" -> handler.insertItem((int) args[0], (ItemStack) args[1], (boolean) args[2]);
                case "extractItem" -> handler.extractItem((int) args[0], (int) args[1], (boolean) args[2]);
                case "getSlotLimit" -> handler.getSlotLimit((int) args[0]);
                case "isItemValid" -> handler.isItemValid((int) args[0], (ItemStack) args[1]);
                default -> throw new UnsupportedOperationException(m.getName());
            });
        });
    }

    private static <T> T ask(Supplier<T> other) {
        if (ASKING.get()) return null;
        ASKING.set(true);
        try {
            return other.get();
        } finally {
            ASKING.set(false);
        }
    }

    private static Object capability(Object cap, Level level, BlockPos pos, BlockState state, BlockEntity be, Direction side) {
        return call(find, cap, level, pos, state, be, side);
    }

    private static Object call(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error error) throw error;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object proxy(Class<?> type, InvocationHandler calls) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> self == args[0];
                    case "hashCode" -> System.identityHashCode(self);
                    default -> type.getSimpleName() + " of another loader";
                };
            }
            return calls.invoke(self, method, args);
        });
    }

    private static IFluidHandler.FluidAction action(Object neo) {
        return neo == execute ? IFluidHandler.FluidAction.EXECUTE : IFluidHandler.FluidAction.SIMULATE;
    }

    private static Object toNeo(FluidStack stack) {
        if (stack.isEmpty() || stack.hasTag()) return neoEmpty;
        try {
            return neoStack.newInstance(stack.getFluid(), stack.getAmount());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static FluidStack toForge(Object neo) {
        if ((boolean) call(stackEmpty, neo) || !(boolean) call(stackPlain, neo)) return FluidStack.EMPTY;
        Fluid fluid = (Fluid) call(stackFluid, neo);
        return fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, (int) call(stackAmount, neo));
    }

    /** A NeoForge fluid handler as a Forge one. */
    private static final class FromNeoFluids implements IFluidHandler {
        private final Object neo;

        FromNeoFluids(Object neo) {
            this.neo = neo;
        }

        private Object on(String name, Class<?>[] types, Object... args) {
            try {
                return call(neoFluids.getMethod(name, types), neo, args);
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public int getTanks() {
            return (int) on("getTanks", new Class<?>[0]);
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return toForge(on("getFluidInTank", new Class<?>[]{int.class}, tank));
        }

        @Override
        public int getTankCapacity(int tank) {
            return (int) on("getTankCapacity", new Class<?>[]{int.class}, tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return !stack.hasTag() && (boolean) on("isFluidValid", new Class<?>[]{int.class, neoStack.getDeclaringClass()}, tank, toNeo(stack));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.hasTag()) return 0;
            return (int) on("fill", new Class<?>[]{neoStack.getDeclaringClass(), execute.getClass()},
                    toNeo(resource), action.execute() ? execute : simulate);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.hasTag()) return FluidStack.EMPTY;
            return toForge(on("drain", new Class<?>[]{neoStack.getDeclaringClass(), execute.getClass()},
                    toNeo(resource), action.execute() ? execute : simulate));
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            // Asked first, so that a fluid with data is left in place rather than drained and then dropped.
            Object there = on("drain", new Class<?>[]{int.class, execute.getClass()}, maxDrain, simulate);
            FluidStack found = toForge(there);
            if (found.isEmpty() || !action.execute()) return found;
            return toForge(on("drain", new Class<?>[]{int.class, execute.getClass()}, maxDrain, execute));
        }
    }

    /** A NeoForge item handler as a Forge one: the two have the same methods. */
    private static final class FromNeoItems implements IItemHandler {
        private final Object neo;

        FromNeoItems(Object neo) {
            this.neo = neo;
        }

        private Object on(String name, Class<?>[] types, Object... args) {
            try {
                return call(neoItems.getMethod(name, types), neo, args);
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public int getSlots() {
            return (int) on("getSlots", new Class<?>[0]);
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return (ItemStack) on("getStackInSlot", new Class<?>[]{int.class}, slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulated) {
            return (ItemStack) on("insertItem", new Class<?>[]{int.class, ItemStack.class, boolean.class}, slot, stack, simulated);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulated) {
            return (ItemStack) on("extractItem", new Class<?>[]{int.class, int.class, boolean.class}, slot, amount, simulated);
        }

        @Override
        public int getSlotLimit(int slot) {
            return (int) on("getSlotLimit", new Class<?>[]{int.class}, slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return (boolean) on("isItemValid", new Class<?>[]{int.class, ItemStack.class}, slot, stack);
        }
    }
}
