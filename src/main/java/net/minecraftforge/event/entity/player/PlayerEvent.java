package net.minecraftforge.event.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Cancelable;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Base of Forge's player events; the nested ones here are posted by UniversalCraft's Forge event mixins. */
public class PlayerEvent extends LivingEvent {
    private final Player player;

    public PlayerEvent(Player player) {
        super(player);
        this.player = player;
    }

    @Override
    public Player getEntity() {
        return player;
    }

    /** The player's digging speed for a block; cancelling stops the digging. */
    @Cancelable
    public static class BreakSpeed extends PlayerEvent {
        private final BlockState state;
        private final float originalSpeed;
        private float newSpeed;
        private final Optional<BlockPos> pos;

        public BreakSpeed(Player player, BlockState state, float original, @Nullable BlockPos pos) {
            super(player);
            this.state = state;
            this.originalSpeed = original;
            this.newSpeed = original;
            this.pos = Optional.ofNullable(pos);
        }

        public BlockState getState() {
            return state;
        }

        public float getOriginalSpeed() {
            return originalSpeed;
        }

        public float getNewSpeed() {
            return newSpeed;
        }

        public void setNewSpeed(float newSpeed) {
            this.newSpeed = newSpeed;
        }

        public Optional<BlockPos> getPosition() {
            return pos;
        }
    }

    /** When a player is copied into a new one on respawn or on leaving the End. */
    public static class Clone extends PlayerEvent {
        private final Player original;
        private final boolean wasDeath;

        public Clone(Player newPlayer, Player oldPlayer, boolean wasDeath) {
            super(newPlayer);
            this.original = oldPlayer;
            this.wasDeath = wasDeath;
        }

        public Player getOriginal() {
            return original;
        }

        public boolean isWasDeath() {
            return wasDeath;
        }
    }

    /** A player taking an item out of a crafting result slot (ForgeEventFactory.firePlayerCraftingEvent). */
    public static class ItemCraftedEvent extends PlayerEvent {
        private final net.minecraft.world.item.ItemStack crafting;
        private final net.minecraft.world.Container craftMatrix;

        public ItemCraftedEvent(Player player, net.minecraft.world.item.ItemStack crafted, net.minecraft.world.Container craftMatrix) {
            super(player);
            this.crafting = crafted;
            this.craftMatrix = craftMatrix;
        }

        public net.minecraft.world.item.ItemStack getCrafting() {
            return crafting;
        }

        public net.minecraft.world.Container getInventory() {
            return craftMatrix;
        }
    }

    public static class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player player) {
            super(player);
        }
    }

    public static class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player player) {
            super(player);
        }
    }

    public static class PlayerRespawnEvent extends PlayerEvent {
        private final boolean endConquered;

        public PlayerRespawnEvent(Player player, boolean endConquered) {
            super(player);
            this.endConquered = endConquered;
        }

        public boolean isEndConquered() {
            return endConquered;
        }
    }

    /** tinkers10: a player starts tracking an entity, right after its spawn packets were sent (T10TrackingMixin). */
    public static class StartTracking extends PlayerEvent {
        private final net.minecraft.world.entity.Entity target;

        public StartTracking(Player player, net.minecraft.world.entity.Entity target) {
            super(player);
            this.target = target;
        }

        public net.minecraft.world.entity.Entity getTarget() {
            return target;
        }
    }

    /** tinkers10: a player moved to another dimension (T10ServerPlayerMixin). */
    public static class PlayerChangedDimensionEvent extends PlayerEvent {
        private final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> fromDim;
        private final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> toDim;

        public PlayerChangedDimensionEvent(Player player, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> fromDim,
                                           net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> toDim) {
            super(player);
            this.fromDim = fromDim;
            this.toDim = toDim;
        }

        public net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> getFrom() {
            return fromDim;
        }

        public net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> getTo() {
            return toDim;
        }
    }
}