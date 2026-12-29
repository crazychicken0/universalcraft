package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * NeoForge's capability getters, which it adds to levels, entities and stacks, asked of its own capability classes
 * (taken from the NeoForge jar). Every call asks the providers anew: nothing is cached, so nothing needs invalidating.
 */
public final class NeoCaps {
    private NeoCaps() { }

    public static Object block(Level level, Object capability, BlockPos pos, Object context) {
        return call(capability, new Class<?>[] {Level.class, BlockPos.class, BlockState.class, BlockEntity.class, Object.class},
                level, pos, null, null, context);
    }

    public static Object blockAt(Level level, Object capability, BlockPos pos, BlockState state, BlockEntity entity, Object context) {
        return call(capability, new Class<?>[] {Level.class, BlockPos.class, BlockState.class, BlockEntity.class, Object.class},
                level, pos, state, entity, context);
    }

    public static Object blockVoid(Level level, Object capability, BlockPos pos) {
        return block(level, capability, pos, null);
    }

    public static Object blockAtVoid(Level level, Object capability, BlockPos pos, BlockState state, BlockEntity entity) {
        return blockAt(level, capability, pos, state, entity, null);
    }

    public static Object entity(Entity entity, Object capability, Object context) {
        return call(capability, new Class<?>[] {Entity.class, Object.class}, entity, context);
    }

    public static Object entityVoid(Entity entity, Object capability) {
        return entity(entity, capability, null);
    }

    public static Object stack(ItemStack stack, Object capability, Object context) {
        return call(capability, new Class<?>[] {ItemStack.class, Object.class}, stack, context);
    }

    public static Object stackVoid(ItemStack stack, Object capability) {
        return stack(stack, capability, null);
    }

    public static void invalidateAt(Level level, BlockPos pos) { }

    public static void invalidate(BlockEntity entity) { }

    private static Object call(Object capability, Class<?>[] types, Object... args) {
        try {
            Method get = capability.getClass().getMethod("getCapability", types);
            return get.invoke(capability, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error err) throw err;
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot ask " + capability, e);
        }
    }
}
