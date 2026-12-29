package dev.universalcraft.shim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.LockCode;

/** A container's lock was written to its tag by the lock itself; the game now has a codec for it. */
public final class NeoLocks {
    private NeoLocks() { }

    public static void addToTag(LockCode lock, CompoundTag tag) {
        if (lock != LockCode.NO_LOCK) tag.put("lock", LockCode.CODEC.encodeStart(NbtOps.INSTANCE, lock).getOrThrow());
    }

    public static LockCode fromTag(CompoundTag tag) {
        net.minecraft.nbt.Tag lock = tag.get("lock");
        return lock == null ? LockCode.NO_LOCK : LockCode.CODEC.parse(NbtOps.INSTANCE, lock).result().orElse(LockCode.NO_LOCK);
    }
}
