package dev.universalcraft.shim;

import dev.universalcraft.forge.T40ArmorStandHook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers40: enchanted books, armour stands and end gateways as 1.20.1 code used them. */
public final class T40Game {
    private T40Game() { }

    /** EnchantedBookItem.createForEnchantment. */
    public static ItemStack enchantedBook(EnchantmentInstance enchantment) {
        return EnchantmentHelper.createBook(enchantment);
    }

    /** EnchantedBookItem.getEnchantments(stack): the stored ones, as the tag listed them. */
    public static ListTag bookEnchantments(ItemStack stack) {
        ListTag out = new ListTag();
        var stored = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (var holder : stored.keySet()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", holder.getRegisteredName());
            tag.putShort("lvl", (short) stored.getLevel(holder));
            out.add(tag);
        }
        return out;
    }

    /** ArmorStand.brokenByAnything(source): drops what it wears and holds. */
    public static void brokenByAnything(ArmorStand stand, DamageSource source) {
        if (stand.level() instanceof net.minecraft.server.level.ServerLevel level) {
            ((T40ArmorStandHook) stand).universalcraft$brokenByAnything(level, source);
        }
    }

    /** TheEndGatewayBlockEntity.teleportEntity: the entity goes through, as the block itself takes one now. */
    public static void teleportThroughGateway(Level level, BlockPos pos, BlockState state, Entity entity, TheEndGatewayBlockEntity gateway) {
        if (state.getBlock() instanceof Portal portal && entity.canUsePortal(false)) {
            entity.setAsInsidePortal(portal, pos);
        }
    }
}
