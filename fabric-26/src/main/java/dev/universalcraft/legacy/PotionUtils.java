package dev.universalcraft.legacy;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

public final class PotionUtils {
    public static PotionType func_185191_c(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        String id = contents == null ? "minecraft:empty"
                : contents.potion().flatMap(holder -> holder.unwrapKey()).map(key -> key.identifier().toString()).orElse("minecraft:empty");
        return new PotionType(id);
    }

    public static ItemStack func_185188_a(ItemStack stack, PotionType type) {
        BuiltInRegistries.POTION.get(Identifier.parse(type.id))
                .ifPresent(potion -> stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion)));
        return stack;
    }
}
