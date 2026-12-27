package net.minecraftforge.items.wrapper;

import net.minecraft.world.entity.player.Inventory;

/** Forge's PlayerOffhandInvWrapper: the off hand slot. */
public class PlayerOffhandInvWrapper extends RangedWrapper {
    public PlayerOffhandInvWrapper(Inventory inv) {
        super(new InvWrapper(inv), Inventory.SLOT_OFFHAND, Inventory.SLOT_OFFHAND + 1);
    }
}