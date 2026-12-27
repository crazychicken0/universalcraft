package dev.universalcraft.shim;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ComposterBlock.add(chance, item) for 26.4, where an item is compostable through its COMPOSTABLE component, which
 * names a context int provider giving the layers to add. 1.20.1 added a layer always to an empty composter and
 * otherwise with the item's chance; vanilla's providers in data/minecraft/context_int_provider/compostable do the same
 * for its five chances, and UniversalCraft's data pack has one of the same shape for each whole per cent
 * (universalcraft:compostable/chance_N). A chance of 1 is minecraft:compostable/always_add_one, as in vanilla, and
 * 0 a constant 0 (accepted, never a layer, as 1.20.1's map entry of 0). Other chances are refused, not rounded.
 *
 * <p>Item components are built anew with each data load, and Fabric API's DefaultItemComponentEvents.MODIFY runs then,
 * so an item added during mod setup (where Forge mods call this) has the component from the first load on. The last
 * chance given for an item wins, as with 1.20.1's map.
 */
public final class T6Compost {
    private static final Map<ItemLike, ResolvableInt> LAYERS = new LinkedHashMap<>();
    private static boolean listening;

    private T6Compost() {
    }

    public static synchronized void add(float chance, ItemLike item) {
        LAYERS.put(item, layers(chance));
        if (!listening) {
            if (!FabricLoader.getInstance().isModLoaded("fabric-item-api-v1")) {
                throw new IllegalStateException("UniversalCraft: making an item compostable on this version needs Fabric API (fabric-item-api-v1)");
            }
            listening = true;
            DefaultItemComponentEvents.MODIFY.register(context -> {
                Map<ItemLike, ResolvableInt> all;
                synchronized (T6Compost.class) {
                    all = new LinkedHashMap<>(LAYERS);
                }
                all.forEach((like, layers) -> {
                    Item i = like.asItem();
                    context.modify(i, builder -> builder.set(DataComponents.COMPOSTABLE, new Compostable(layers)));
                });
            });
        }
    }

    static ResolvableInt layers(float chance) {
        if (chance == 1.0F) return ResolvableInt.fromKey(key("minecraft", "compostable/always_add_one"));
        if (chance == 0.0F) return new ResolvableInt.Constant(0);
        long percent = Math.round(chance * 100.0D);
        if (percent < 1 || percent > 99 || Math.abs(chance * 100.0D - percent) > 1.0E-4) {
            throw new IllegalArgumentException("UniversalCraft: compost chance " + chance + " is not a whole per cent from 0.01 to 1, "
                    + "which is all it has composting rules for on this version");
        }
        return ResolvableInt.fromKey(key("universalcraft", "compostable/chance_" + percent));
    }

    private static ResourceKey<ContextIntProvider> key(String namespace, String path) {
        return ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(namespace, path));
    }
}
