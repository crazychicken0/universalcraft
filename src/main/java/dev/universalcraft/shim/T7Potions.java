package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.20.1's PotionUtils readers of a bare tag, as mods keep potions in their own NBT (Tinkers' potion fluids keep a
 * "Potion" id like 1.20.1's potion items did). The empty potion is WorldMore's no-potion value, as for item stacks.
 */
public final class T7Potions {
    private T7Potions() { }

    /** PotionUtils.getPotion(CompoundTag): the potion named by "Potion", the empty one if there is none or no tag. */
    public static Potion potionOf(CompoundTag tag) {
        if (tag == null) return WorldMore.noPotion();
        ResourceLocation id = ResourceLocation.tryParse(tag.getStringOr("Potion", ""));
        Potion p = id == null ? null : BuiltInRegistries.POTION.getValue(id);
        return p == null ? WorldMore.noPotion() : p;
    }

    /** PotionUtils.getCustomEffects(CompoundTag): the effects listed under "CustomPotionEffects". */
    public static List<MobEffectInstance> customEffectsOf(CompoundTag tag) {
        List<MobEffectInstance> out = new ArrayList<>();
        if (tag == null) return out;
        ListTag list = tag.getListOrEmpty("CustomPotionEffects");
        for (Tag t : list) {
            if (!(t instanceof CompoundTag c)) continue;
            MobEffectInstance e = WorldEntities.loadEffect(c);
            if (e != null) out.add(e);
        }
        return out;
    }

    /** Potions.EMPTY_ID: the key of 1.20.1's empty potion, which today's registry does not hold. */
    public static net.minecraft.resources.ResourceKey<Potion> emptyId() {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.POTION, T7Registries.EMPTY_POTION);
    }

    /** Potion.getName(prefix): the prefix and the potion's base name, as in translation keys. */
    public static String potionName(Potion p, String prefix) {
        return prefix + p.name();
    }
}
