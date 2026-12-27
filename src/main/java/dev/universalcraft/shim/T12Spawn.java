package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * tinkers12: EntityType's spawn helpers as 1.20.1 had them (call rules in tinkers12.rules), and the old getItemRaw of
 * throwables and fireballs. 26.4 has its own copy (PostSpawnProcessor in place of Consumer there).
 */
public final class T12Spawn {
    private T12Spawn() { }

    /**
     * EntityType.appendDefaultStackConfig(Consumer, ServerLevel, ItemStack, Player): what the game now does with a
     * spawning stack (its custom name and entity data, now components) after the mod's own step, as before.
     */
    public static <T extends Entity> Consumer<T> appendDefaultStackConfig(Consumer<T> config, ServerLevel level, ItemStack stack, Player player) {
        return EntityType.appendDefaultStackConfig(config, level, stack, player);
    }

    /** EntityType.createDefaultStackConfig(ServerLevel, ItemStack, Player). */
    public static <T extends Entity> Consumer<T> createDefaultStackConfig(ServerLevel level, ItemStack stack, Player player) {
        return EntityType.createDefaultStackConfig(level, stack, player);
    }

    /**
     * EntityType.spawn(ServerLevel, CompoundTag, Consumer, BlockPos, MobSpawnType, boolean, boolean). The tag only ever
     * reached Mob.finalizeSpawn as its dataTag, a parameter the game no longer has (what vanilla read from it, a
     * bucket's mob data, now comes from the stack's components through the config), so it is not passed on.
     */
    public static <T extends Entity> T spawnWithTag(EntityType<T> type, ServerLevel level, CompoundTag tag, Consumer<T> config, BlockPos pos,
                                                    EntitySpawnReason reason, boolean offsetY, boolean offsetYMore) {
        return type.spawn(level, config, pos, reason, offsetY, offsetYMore);
    }

    /** EntityType.create with the same arguments: the entity made and placed as spawn does, but not added. */
    public static <T extends Entity> T createWithTag(EntityType<T> type, ServerLevel level, CompoundTag tag, Consumer<T> config, BlockPos pos,
                                                     EntitySpawnReason reason, boolean offsetY, boolean offsetYMore) {
        return type.create(level, config, pos, reason, offsetY, offsetYMore);
    }

    /**
     * ThrowableItemProjectile.getItemRaw(): the synced stack. The old one was empty until set, and every reader took
     * empty to mean getDefaultItem(); the game now starts the stack at getDefaultItem() itself, so this is getItem().
     */
    public static ItemStack thrownItemRaw(ThrowableItemProjectile projectile) {
        return projectile.getItem();
    }

    /** Fireball.getItemRaw(): the same for fireballs (default: a fire charge). */
    public static ItemStack fireballItemRaw(Fireball fireball) {
        return fireball.getItem();
    }
}
