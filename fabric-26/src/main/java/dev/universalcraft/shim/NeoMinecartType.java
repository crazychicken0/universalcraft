package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;

/** Stands in for AbstractMinecart.Type, removed in 1.21.2: each kind of minecart is its own entity type now. */
public enum NeoMinecartType {
    RIDEABLE("minecart"), CHEST("chest_minecart"), FURNACE("furnace_minecart"), TNT("tnt_minecart"),
    SPAWNER("spawner_minecart"), HOPPER("hopper_minecart"), COMMAND_BLOCK("command_block_minecart");

    private final String entity;

    NeoMinecartType(String entity) {
        this.entity = entity;
    }

    /** AbstractMinecart.getMinecartType(). A mod's own minecart counts as one to ride. */
    public static NeoMinecartType of(AbstractMinecart cart) {
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(cart.getType()).getPath();
        for (NeoMinecartType type : values()) if (type.entity.equals(path)) return type;
        return RIDEABLE;
    }

    /** AbstractMinecart.createMinecart(level, x, y, z, type, stack, player) */
    public static AbstractMinecart create(ServerLevel level, double x, double y, double z, NeoMinecartType type, ItemStack stack,
            Player player) {
        var cart = (AbstractMinecart) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(type.entity))
                .create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        cart.setPos(x, y, z);
        cart.xo = x;
        cart.yo = y;
        cart.zo = z;
        return cart;
    }
}
