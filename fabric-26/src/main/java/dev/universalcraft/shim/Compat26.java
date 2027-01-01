package dev.universalcraft.shim;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/** Old game methods that 26.4 removed or changed, for rules in minecraft26.rules. Drafted by Antigravity, reviewed. */
public final class Compat26 {
    private Compat26() {}

    // Replaces Mth.clamp(int, int, int)
    public static int clampInt(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    // Replaces Mth.clamp(float, float, float)
    public static float clampFloat(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    // Replaces Mth.clamp(double, double, double)
    public static double clampDouble(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    // Replaces Mth.clamp(long, long, long)
    public static long clampLong(long value, long min, long max) {
        return value < min ? min : Math.min(value, max);
    }

    // Replaces ItemStack.is(Item)
    public static boolean stackIsItem(ItemStack stack, Item item) {
        return stack.getItem() == item;
    }

    // Replaces BlockState.is(Block)
    public static boolean stateIsBlock(BlockBehaviour.BlockStateBase state, Block block) {
        return state.getBlock() == block;
    }

    // Compare exact registered fluids. Forge keeps separate source and flowing types, vanilla 26.4 merges them.
    public static boolean stateIsFluid(FluidState state, Fluid fluid) {
        return state.getType() == fluid;
    }

    // Replaces EntityType.is(TagKey)
    public static boolean entityTypeIsTag(EntityType<?> type, TagKey<EntityType<?>> tag) {
        return type.builtInRegistryHolder().is(tag);
    }

    // Replaces CommandSourceStack.hasPermission(int)
    public static boolean hasPermission(CommandSourceStack source, int level) {
        if (level <= 0) {
            return true;
        }
        if (level > 4) {
            return false;
        }
        Permission permission = switch (level) {
            case 1 -> Permissions.COMMANDS_MODERATOR;
            case 2 -> Permissions.COMMANDS_GAMEMASTER;
            case 3 -> Permissions.COMMANDS_ADMIN;
            default -> Permissions.COMMANDS_OWNER;
        };
        return source.permissions().hasPermission(permission);
    }

    // Replaces Player.displayClientMessage(Component, boolean)
    public static void displayClientMessage(Player player, Component message, boolean actionBar) {
        if (actionBar) {
            player.sendOverlayMessage(message);
        } else {
            player.sendSystemMessage(message);
        }
    }

    // Replaces CompoundTag.remove(String)
    public static void removeKey(CompoundTag tag, String key) {
        tag.remove(key);
    }

    // Replaces new Slot(Container, int, int, int)
    public static Slot newSlot(Container container, int index, int x, int y) {
        // Slot.Section.CONTAINER matches a plain container slot; the other values are specialized
        // (equipment, crafting/processing inputs, fuel, result, player inventory/hotbar, destroy item).
        return new Slot(container, index, x, y, Slot.Section.CONTAINER);
    }

    // The section of a plain container slot, for mods' own Slot subclasses calling the old constructor.
    public static Slot.Section containerSection() {
        return Slot.Section.CONTAINER;
    }

    /** Mth.sin(float), now taking a double: the same lookup-table sine. */
    public static float sinFloat(float value) {
        return net.minecraft.util.Mth.sin(value);
    }

    /** Mth.cos(float), now taking a double: the same lookup-table cosine. */
    public static float cosFloat(float value) {
        return net.minecraft.util.Mth.cos(value);
    }
}
