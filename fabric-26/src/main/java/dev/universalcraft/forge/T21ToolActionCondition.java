package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.ToolAction;

/** tinkers21: Forge's loot condition forge:can_tool_perform_action for 26.4: the tool can do the named action. */
public record T21ToolActionCondition(ToolAction action) implements LootItemCondition {
    public static final MapCodec<T21ToolActionCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.xmap(ToolAction::get, ToolAction::name).fieldOf("action").forGetter(T21ToolActionCondition::action))
            .apply(i, T21ToolActionCondition::new));

    public static void register() {
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Identifier.fromNamespaceAndPath("forge", "can_tool_perform_action"), CODEC);
    }

    @Override
    public MapCodec<? extends LootItemCondition> codec() {
        return CODEC;
    }

    @Override
    public void validate(ValidationContext context) {
    }

    @Override
    public Boolean constantValue(LootItemCondition.ConstantConditionEvaluationContext context) {
        return null;
    }

    @Override
    public boolean test(LootContext context) {
        return context.getOptional(LootContextParams.TOOL) instanceof ItemStack tool && ForgeTools.canPerformAction(tool, action);
    }
}