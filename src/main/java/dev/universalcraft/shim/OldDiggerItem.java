package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * DiggerItem, removed from the game: a tiered tool that digs one tag of blocks. Its speed, the blocks its tier is too
 * weak for and its attack figures are item components now; hitting something with it wears it by 2, as before.
 */
public class OldDiggerItem extends OldTieredItem {
    public OldDiggerItem(float attackDamage, float attackSpeed, OldTier tier, TagKey<Block> blocks, Item.Properties properties) {
        super(tier, components(attackDamage, attackSpeed, tier, blocks, properties));
    }

    private static Item.Properties components(float damage, float speed, OldTier tier, TagKey<Block> blocks, Item.Properties properties) {
        var lookup = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        List<Tool.Rule> rules = new ArrayList<>();
        int level = tier.universalcraft$level();
        if (level < 3) rules.add(Tool.Rule.deniesDrops(lookup.getOrThrow(BlockTags.NEEDS_DIAMOND_TOOL)));
        if (level < 2) rules.add(Tool.Rule.deniesDrops(lookup.getOrThrow(BlockTags.NEEDS_IRON_TOOL)));
        if (level < 1) rules.add(Tool.Rule.deniesDrops(lookup.getOrThrow(BlockTags.NEEDS_STONE_TOOL)));
        rules.add(Tool.Rule.minesAndDrops(lookup.getOrThrow(blocks), tier.method_8027()));
        return properties.component(DataComponents.TOOL, new Tool(rules, 1.0F, 1, true))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                damage + tier.method_8028(), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                speed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build());
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
    }
}