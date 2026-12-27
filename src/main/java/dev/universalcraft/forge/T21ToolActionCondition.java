package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.common.ToolAction;

/** tinkers21: Forge's loot condition forge:can_tool_perform_action: the tool in the context can do the named action. */
public record T21ToolActionCondition(ToolAction action) implements LootItemCondition {
    public static final MapCodec<T21ToolActionCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.xmap(ToolAction::get, ToolAction::name).fieldOf("action").forGetter(T21ToolActionCondition::action))
            .apply(i, T21ToolActionCondition::new));
    private static LootItemConditionType type;

    public static void register() {
        type = Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "can_tool_perform_action"),
                new LootItemConditionType(CODEC));
    }

    @Override
    public LootItemConditionType getType() {
        return type;
    }

    @Override
    public boolean test(LootContext context) {
        ItemStack tool = context.getOptionalParameter(LootContextParams.TOOL);
        return tool != null && ForgeTools.canPerformAction(tool, action);
    }
}