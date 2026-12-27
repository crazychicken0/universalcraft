package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PostSpawnProcessor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * 26.4 copy of tinkers12's spawn helpers (see the 1.21.10 class): 26.4 hands spawn steps around as PostSpawnProcessor
 * where mods have Consumer, so each side is wrapped into the other. A null step stays null.
 */
public final class T12Spawn {
    private T12Spawn() { }

    public static <T extends Entity> Consumer<T> appendDefaultStackConfig(Consumer<T> config, ServerLevel level, ItemStack stack, Player player) {
        return consumer(EntityType.appendDefaultStackConfig(processor(config), level, stack, player));
    }

    public static <T extends Entity> Consumer<T> createDefaultStackConfig(ServerLevel level, ItemStack stack, Player player) {
        return consumer(EntityType.<T>createDefaultStackConfig(level, stack, player));
    }

    public static <T extends Entity> T spawnWithTag(EntityType<T> type, ServerLevel level, CompoundTag tag, Consumer<T> config, BlockPos pos,
                                                    EntitySpawnReason reason, boolean offsetY, boolean offsetYMore) {
        return type.spawn(level, processor(config), pos, reason, offsetY, offsetYMore);
    }

    public static <T extends Entity> T createWithTag(EntityType<T> type, ServerLevel level, CompoundTag tag, Consumer<T> config, BlockPos pos,
                                                     EntitySpawnReason reason, boolean offsetY, boolean offsetYMore) {
        return type.create(level, processor(config), pos, reason, offsetY, offsetYMore);
    }

    public static ItemStack thrownItemRaw(ThrowableItemProjectile projectile) {
        return projectile.getItem();
    }

    public static ItemStack fireballItemRaw(Fireball fireball) {
        return fireball.getItem();
    }

    private static <T extends Entity> PostSpawnProcessor<T> processor(Consumer<T> config) {
        return config == null ? null : config::accept;
    }

    private static <T extends Entity> Consumer<T> consumer(PostSpawnProcessor<T> processor) {
        return processor == null ? null : processor::apply;
    }
}
