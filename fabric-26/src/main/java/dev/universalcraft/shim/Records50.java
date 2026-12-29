package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Method;

/** Records made from mod objects that implemented what used to be an interface (core.Records). */
public final class Records50 {
    private Records50() {
    }

    /** The mod's object is asked by what its getters return, whatever they are called. */
    public static BlockSource blockSource(Object source) {
        if (source instanceof BlockSource record) return record;
        ServerLevel level = null;
        BlockPos pos = null;
        BlockState state = null;
        DispenserBlockEntity entity = null;
        try {
            for (Method m : source.getClass().getMethods()) {
                if (m.getParameterCount() != 0 || m.isBridge()) continue;
                Class<?> type = m.getReturnType();
                if (type == ServerLevel.class) level = (ServerLevel) m.invoke(source);
                else if (type == BlockPos.class) pos = (BlockPos) m.invoke(source);
                else if (type == BlockState.class) state = (BlockState) m.invoke(source);
                else if (net.minecraft.world.level.block.entity.BlockEntity.class.isAssignableFrom(type)
                        && m.invoke(source) instanceof DispenserBlockEntity dispenser) entity = dispenser;
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read " + source.getClass().getName(), e);
        }
        return new BlockSource(level, pos, state, entity);
    }
}