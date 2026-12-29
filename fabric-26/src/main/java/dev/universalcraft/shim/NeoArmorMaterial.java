package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** ArmorMaterial of 1.20.5 to 1.21.1: a registry entry. NeoArmors holds the registry, OldArmorItem uses one. */
public record NeoArmorMaterial(Map<OldArmorItem.Type, Integer> defense, int enchantmentValue, Holder<SoundEvent> equipSound,
        Supplier<Ingredient> repairIngredient, List<Layer> layers, float toughness, float knockbackResistance) {

    public int getDefense(OldArmorItem.Type type) {
        return defense.getOrDefault(type, 0);
    }

    /** How the game at that time named the textures of armour worn; nothing draws them yet. */
    public record Layer(Identifier assetName, String suffix, boolean dyeable) {
        public Layer(Identifier assetName) {
            this(assetName, "", false);
        }
    }

    OldArmorMaterial old() {
        NeoArmorMaterial m = this;
        return new OldArmorMaterial() {
            @Override public int getDurabilityForType(OldArmorItem.Type type) { return 0; }
            @Override public int getDefenseForType(OldArmorItem.Type type) { return m.getDefense(type); }
            @Override public int getEnchantmentValue() { return m.enchantmentValue(); }
            @Override public SoundEvent getEquipSound() { return m.equipSound() == null ? null : m.equipSound().value(); }
            @Override public Ingredient getRepairIngredient() { return m.repairIngredient().get(); }
            @Override public String getName() { return String.valueOf(BuiltInRegistries.ITEM.getKey(net.minecraft.world.item.Items.AIR)); }
            @Override public float getToughness() { return m.toughness(); }
            @Override public float getKnockbackResistance() { return m.knockbackResistance(); }
        };
    }
}
