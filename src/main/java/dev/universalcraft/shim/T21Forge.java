package dev.universalcraft.shim;

import dev.universalcraft.forge.mixin21.T21BlockDropsAccess;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.Optional;

/** tinkers21: single members of 1.20.1: ResourceLocation.decompose, Player.disableShield, BlockBehaviour.drops. */
public final class T21Forge {
    private T21Forge() {
    }

    /** {namespace, path} around the separator; the namespace is "minecraft" without one. */
    public static String[] decompose(String location, char separator) {
        String[] parts = {"minecraft", location};
        int at = location.indexOf(separator);
        if (at >= 0) {
            parts[1] = location.substring(at + 1);
            if (at >= 1) parts[0] = location.substring(0, at);
        }
        return parts;
    }

    /** 1.20.1's chance of an axe (or a sprinting attacker) knocking the shield down for five seconds. */
    public static void disableShield(Player player, boolean sprinting) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        int efficiency = held.getEnchantments().getLevel(
                player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY));
        float chance = 0.25F + efficiency * 0.05F + (sprinting ? 0.75F : 0.0F);
        if (player.getRandom().nextFloat() >= chance) return;
        ItemStack shield = player.isUsingItem() ? player.getUseItem() : new ItemStack(Items.SHIELD);
        player.getCooldowns().addCooldown(shield, 100);
        player.stopUsingItem();
        player.level().broadcastEntityEvent(player, (byte) 30);
    }

    /** 1.20.1's BuiltInLootTables.EMPTY. */
    public static ResourceLocation emptyLootTable() {
        return ResourceLocation.withDefaultNamespace("empty");
    }

    public static void setDrops(BlockBehaviour block, ResourceLocation table) {
        ((T21BlockDropsAccess) block).universalcraft$setDrops(table.equals(emptyLootTable()) ? Optional.empty()
                : Optional.of(ResourceKey.create(Registries.LOOT_TABLE, table)));
    }

    /** 1.20.1's AttributeModifier.Operation.toValue. */
    public static int operationValue(AttributeModifier.Operation operation) {
        return operation.id();
    }

    /** Forge's Holder.containsTag. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean containsTag(Holder<?> holder, TagKey<?> tag) {
        return ((Holder) holder).is((TagKey) tag);
    }

    /** 1.20.1's armor formula, which needs no attacker: toughness softens how much a big hit ignores armor. */
    public static float damageAfterAbsorb(float damage, float armor, float toughness) {
        float softness = 2.0F + toughness / 4.0F;
        float effective = Math.max(armor * 0.2F, Math.min(20.0F, armor - damage / softness));
        return damage * (1.0F - effective / 25.0F);
    }

    /** 1.20.1's spin attack hit with the player's own attack damage; the game now asks for it and the weapon. */
    public static void startAutoSpinAttack(Player player, int ticks) {
        player.startAutoSpinAttack(ticks, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), player.getMainHandItem());
    }
}