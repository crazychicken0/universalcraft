package net.minecraftforge.common;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Forge's spawn egg whose entity type is given by a supplier, for 26.4. A spawn egg's type is its ENTITY_DATA component
 * there (what Item.Properties.spawnEgg sets), so each of these eggs gets that component from the supplier when item
 * components are built (Fabric API's DefaultItemComponentEvents.MODIFY, run with each data load, after mods made their
 * entity types). A stack's own entity data still wins, as in Forge. fromEntityType finds these eggs first.
 * The two colours are retained for the legacy model's tint layers. Dispenser behaviour is selected separately by data.
 */
public class ForgeSpawnEggItem extends SpawnEggItem {
    private static final List<ForgeSpawnEggItem> MOD_EGGS = new ArrayList<>();
    private static final Map<EntityType<? extends Mob>, ForgeSpawnEggItem> TYPE_MAP = new IdentityHashMap<>();
    private static boolean listening;

    private final Supplier<? extends EntityType<? extends Mob>> typeSupplier;

    public ForgeSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int backgroundColor, int highlightColor, Item.Properties props) {
        super(dev.universalcraft.shim.LegacyEggColors.remember(props, backgroundColor, highlightColor));
        this.typeSupplier = type;
        synchronized (MOD_EGGS) {
            MOD_EGGS.add(this);
            if (!listening) {
                if (!FabricLoader.getInstance().isModLoaded("fabric-item-api-v1")) {
                    throw new IllegalStateException("UniversalCraft: Forge spawn eggs need Fabric API (fabric-item-api-v1) on this version");
                }
                listening = true;
                DefaultItemComponentEvents.MODIFY.register(context -> {
                    for (ForgeSpawnEggItem egg : modEggs()) {
                        context.modify(egg, b -> b.set(DataComponents.ENTITY_DATA, TypedEntityData.of(egg.getDefaultType(), new CompoundTag())));
                    }
                });
            }
        }
    }

    protected EntityType<? extends Mob> getDefaultType() {
        return typeSupplier.get();
    }

    /** The egg of this type: one of these if any, else the game's. */
    public static SpawnEggItem fromEntityType(EntityType<?> type) {
        synchronized (MOD_EGGS) {
            if (TYPE_MAP.size() < MOD_EGGS.size()) for (ForgeSpawnEggItem egg : MOD_EGGS) TYPE_MAP.putIfAbsent(egg.getDefaultType(), egg);
            SpawnEggItem egg = TYPE_MAP.get(type);
            if (egg != null) return egg;
        }
        return SpawnEggItem.byId(type).map(h -> h.value() instanceof SpawnEggItem s ? s : null).orElse(null);
    }

    /** All of these eggs, in the order they were made. */
    public static List<ForgeSpawnEggItem> modEggs() {
        synchronized (MOD_EGGS) {
            return List.copyOf(MOD_EGGS);
        }
    }
}
