// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Forge's spawn egg whose entity type is given by a supplier, since mods make their items before their entity types
 * exist. As Forge 1.20.1: the egg's type is the stack's own entity data if it has any, else the supplier's;
 * fromEntityType finds these eggs too; a dispenser spawns the entity (Forge's behaviour, registered here rather than at
 * common setup, which only differs in time). The two colours tinted the egg's model through Forge's item colour
 * handler; the game takes tints from item model definitions now, so they are not used here.
 * 26.4 has its own copy (fabric-26).
 */
public class ForgeSpawnEggItem extends SpawnEggItem {
    private static final List<ForgeSpawnEggItem> MOD_EGGS = new ArrayList<>();
    private static final Map<EntityType<? extends Mob>, ForgeSpawnEggItem> TYPE_MAP = new IdentityHashMap<>();
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("UniversalCraft");

    private final Supplier<? extends EntityType<? extends Mob>> typeSupplier;

    private static final DispenseItemBehavior DEFAULT_DISPENSE_BEHAVIOR = (source, stack) -> {
        Direction face = source.state().getValue(DispenserBlock.FACING);
        EntityType<?> type = ((SpawnEggItem) stack.getItem()).getType(stack);
        try {
            type.spawn(source.level(), stack, null, source.pos().relative(face), EntitySpawnReason.DISPENSER, face != Direction.UP, false);
        } catch (Exception e) {
            LOGGER.error("Error while dispensing spawn egg from dispenser at {}", source.pos(), e);
            return ItemStack.EMPTY;
        }
        stack.shrink(1);
        source.level().gameEvent(GameEvent.ENTITY_PLACE, source.pos(), GameEvent.Context.of(source.state()));
        return stack;
    };

    public ForgeSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int backgroundColor, int highlightColor, Item.Properties props) {
        super(props);
        this.typeSupplier = type;
        synchronized (MOD_EGGS) {
            MOD_EGGS.add(this);
        }
        DispenserBlock.registerBehavior(this, DEFAULT_DISPENSE_BEHAVIOR);
    }

    @Override
    public EntityType<?> getType(ItemStack stack) {
        return stack.get(DataComponents.ENTITY_DATA) != null ? super.getType(stack) : getDefaultType();
    }

    protected EntityType<? extends Mob> getDefaultType() {
        return typeSupplier.get();
    }

    /** The egg of this type: one of these if any, else the game's. */
    public static SpawnEggItem fromEntityType(EntityType<?> type) {
        synchronized (MOD_EGGS) {
            // Forge filled the map at common setup, when every type existed; here on first use for the same reason.
            if (TYPE_MAP.size() < MOD_EGGS.size()) for (ForgeSpawnEggItem egg : MOD_EGGS) TYPE_MAP.putIfAbsent(egg.getDefaultType(), egg);
            SpawnEggItem egg = TYPE_MAP.get(type);
            return egg != null ? egg : SpawnEggItem.byId(type);
        }
    }

    /** All of these eggs, in the order they were made. */
    public static List<ForgeSpawnEggItem> modEggs() {
        synchronized (MOD_EGGS) {
            return List.copyOf(MOD_EGGS);
        }
    }
}
