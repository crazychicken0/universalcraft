package dev.universalcraft.shim;

import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** Registries.ARMOR_MATERIAL, which 26.4 does not have. */
public final class NeoArmors {
    private static final ResourceKey<Registry<NeoArmorMaterial>> KEY = ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("armor_material"));
    private static Registry<NeoArmorMaterial> registry;

    private NeoArmors() { }

    public static synchronized ResourceKey<Registry<NeoArmorMaterial>> key() {
        if (registry == null) registry = FabricRegistryBuilder.create(KEY).buildAndRegister();
        return KEY;
    }

    private static net.minecraft.core.Holder<NeoArmorMaterial> netherite;
    private static net.minecraft.core.Holder<NeoArmorMaterial> leather;

    /** ArmorMaterials.LEATHER as it was in 1.21.1, for mods that make armour of it. */
    public static synchronized net.minecraft.core.Holder<NeoArmorMaterial> leather() {
        if (leather == null) {
            java.util.Map<OldArmorItem.Type, Integer> defense = new java.util.EnumMap<>(OldArmorItem.Type.class);
            defense.put(OldArmorItem.Type.HELMET, 1);
            defense.put(OldArmorItem.Type.CHESTPLATE, 3);
            defense.put(OldArmorItem.Type.LEGGINGS, 2);
            defense.put(OldArmorItem.Type.BOOTS, 1);
            leather = net.minecraft.core.Holder.direct(new NeoArmorMaterial(defense, 15, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.world.item.Items.LEATHER), java.util.List.of(), 0.0F, 0.0F));
        }
        return leather;
    }

    /** ArmorMaterials.NETHERITE as it was in 1.21.1, for mods that make armour of it. */
    public static synchronized net.minecraft.core.Holder<NeoArmorMaterial> netherite() {
        if (netherite == null) {
            java.util.Map<OldArmorItem.Type, Integer> defense = new java.util.EnumMap<>(OldArmorItem.Type.class);
            defense.put(OldArmorItem.Type.HELMET, 3);
            defense.put(OldArmorItem.Type.CHESTPLATE, 8);
            defense.put(OldArmorItem.Type.LEGGINGS, 6);
            defense.put(OldArmorItem.Type.BOOTS, 3);
            netherite = net.minecraft.core.Holder.direct(new NeoArmorMaterial(defense, 15, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.world.item.Items.NETHERITE_INGOT), java.util.List.of(), 3.0F, 0.1F));
        }
        return netherite;
    }
}
