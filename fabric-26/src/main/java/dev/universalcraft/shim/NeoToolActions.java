package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeTools;
import dev.universalcraft.neo.NeoEventBus;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** NeoForge ItemAbility comes from the optional carried library. Preserve its identity in native overrides. */
public final class NeoToolActions {
    private NeoToolActions() {}

    private record Hook(Class<?> owner, String name, MethodType type) {}
    private static final Map<Hook, Optional<MethodHandle>> METHODS = new ConcurrentHashMap<>();

    private static MethodHandle lookup(Object receiver, String name, Class<?> result, Class<?>... arguments) {
        var key = new Hook(receiver.getClass(), name, MethodType.methodType(result, arguments));
        return METHODS.computeIfAbsent(key, hook -> {
            try {
                var lookup = MethodHandles.privateLookupIn(hook.owner, MethodHandles.lookup());
                return Optional.of(lookup.findVirtual(hook.owner, hook.name, hook.type));
            } catch (NoSuchMethodException missing) {
                return Optional.empty();
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot access " + hook, e);
            }
        }).orElse(null);
    }

    private static Object invoke(MethodHandle method, Object... args) {
        try {
            return method.invokeWithArguments(args);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("Cannot invoke " + method, e);
        }
    }

    private static ToolAction action(Object ability) {
        return ToolAction.get((String) invoke(lookup(ability, "name", String.class), ability));
    }

    public static boolean stack(ItemStack stack, Object ability) {
        return item(stack.getItem(), stack, ability);
    }

    public static boolean item(Object item, ItemStack stack, Object ability) {
        var nativeHook = lookup(item, "canPerformAction", boolean.class, ItemStack.class, ability.getClass());
        if (nativeHook != null) return (boolean) invoke(nativeHook, item, stack, ability);
        ToolAction action = action(ability);
        if (item instanceof ForgeTools.ItemAccess forge ? forge.canPerformAction(stack, action)
                : ForgeTools.defaultActions(stack).contains(action)) return true;
        // Abilities added after Forge 1.20.1. Do not grant arbitrary mod actions based on a name prefix.
        return switch (action.name()) {
            case "shears_trim", "shears_remove_armor" -> item instanceof ShearsItem;
            case "shovel_douse" -> stack.is(ItemTags.SHOVELS);
            case "trident_throw" -> item instanceof TridentItem;
            case "brush_brush" -> item instanceof BrushItem;
            case "firestarter_light" -> item == Items.FLINT_AND_STEEL || item == Items.FIRE_CHARGE;
            case "spyglass_scope" -> item instanceof SpyglassItem;
            default -> false;
        };
    }

    public static BlockState state(BlockState state, UseOnContext context, Object ability, boolean simulate) {
        BlockState changed = event(state, context, ability, simulate);
        return changed != state ? changed : block(state.getBlock(), state, context, ability, simulate);
    }

    /** NeoForge's state hook posts before asking the block. Cancellation returns null. */
    private static BlockState event(BlockState state, UseOnContext context, Object ability, boolean simulate) {
        try {
            Class<?> type = Class.forName("net.neoforged.neoforge.event.level.BlockEvent$BlockToolModificationEvent",
                    false, ability.getClass().getClassLoader());
            if (!(NeoForge.EVENT_BUS instanceof NeoEventBus bus) || !bus.hears(type)) return state;
            Event event = (Event) type.getConstructor(BlockState.class, UseOnContext.class, ability.getClass(), boolean.class)
                    .newInstance(state, context, ability, simulate);
            bus.post(event);
            return ((ICancellableEvent) event).isCanceled() ? null : (BlockState) type.getMethod("getFinalState").invoke(event);
        } catch (ClassNotFoundException missing) {
            return state;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot post the NeoForge tool modification event", e);
        }
    }

    public static BlockState block(Object block, BlockState state, UseOnContext context, Object ability, boolean simulate) {
        var nativeHook = lookup(block, "getToolModifiedState", BlockState.class,
                BlockState.class, UseOnContext.class, ability.getClass(), boolean.class);
        if (nativeHook != null) return (BlockState) invoke(nativeHook, block, state, context, ability, simulate);
        ToolAction action = action(ability);
        if (block instanceof Block actual && ForgeTools.overrides(actual)) {
            return ((ForgeTools.BlockAccess) actual).getToolModifiedState(state, context, action, simulate);
        }
        return stack(context.getItemInHand(), ability) ? ForgeTools.vanillaModifiedState(state, context, action, simulate) : null;
    }
}
