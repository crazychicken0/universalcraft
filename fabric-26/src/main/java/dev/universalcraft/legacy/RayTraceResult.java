package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public class RayTraceResult {
    public enum Type {
        MISS, BLOCK, ENTITY
    }

    public Vec3 field_72307_f;
    public Type field_72313_a = Type.BLOCK;
    public Direction field_178784_b;
    private final BlockPos pos;

    public RayTraceResult(Vec3 hit, Direction side, BlockPos pos) {
        this.field_72307_f = hit;
        this.field_178784_b = side;
        this.pos = pos;
    }

    public BlockPos func_178782_a() {
        return pos;
    }
}
