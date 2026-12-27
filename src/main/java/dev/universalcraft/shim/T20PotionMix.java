package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.IForgeRegistry;

/** 1.20.1's PotionBrewing$Mix, with Forge's holder fields. Members have their intermediary names. */
public class T20PotionMix<T> {
    /** ingredient */
    public final Ingredient field_8960;
    /** to */
    public final Holder.Reference<T> field_8961;
    /** from */
    public final Holder.Reference<T> field_8962;

    // the others under 26.4's names, and the ingredient under 1.21.10's (26.4's port calls that one ingredient)
    public final Ingredient comp_2191;
    public final Holder.Reference<T> to;
    public final Holder.Reference<T> from;

    /** Forge's constructor, whose registry says what the two objects are. */
    public T20PotionMix(IForgeRegistry<T> registry, T from, Ingredient ingredient, T to) {
        this(from, ingredient, to);
    }

    @SuppressWarnings("unchecked")
    public T20PotionMix(T from, Ingredient ingredient, T to) {
        this.field_8962 = (Holder.Reference<T>) holder(from);
        this.field_8960 = ingredient;
        this.field_8961 = (Holder.Reference<T>) holder(to);
        this.comp_2191 = ingredient;
        this.from = field_8962;
        this.to = field_8961;
    }

    private static Object holder(Object value) {
        if (value instanceof Item item) return item.builtInRegistryHolder();
        Object holder = BuiltInRegistries.POTION.wrapAsHolder((Potion) value);
        if (holder instanceof Holder.Reference<?>) return holder;
        throw new IllegalStateException("UniversalCraft: potion is not registered: " + value);
    }

    Object fromValue() {
        return field_8962.value();
    }

    Object toValue() {
        return field_8961.value();
    }

    @SuppressWarnings("unchecked")
    Holder<Potion> toPotion() {
        return (Holder<Potion>) field_8961;
    }
}
