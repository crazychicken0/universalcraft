package dev.universalcraft.shim;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.world.item.ItemStack;

/**
 * BreakingItemParticle as it was before 1.21.9, for mod classes that extended it (rule "extend" in client27.rules): it
 * was made from the item stack and took its sprite from the item's model; now the sprite is handed in, picked by the
 * game's item particle providers from the item's render state, which is what is done here. The constructor with a
 * speed scales the random initial motion by 0.1 and adds the speed, as the old one did (and the game's private one does).
 */
public class ClientOldItemParticle extends BreakingItemParticle {
    protected ClientOldItemParticle(ClientLevel level, double x, double y, double z, ItemStack stack) {
        super(level, x, y, z, ClientParticles.itemSprite(stack, level));
    }

    public ClientOldItemParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, ItemStack stack) {
        this(level, x, y, z, stack);
        double keep = 0.1F; // of the random motion every particle starts with
        setParticleSpeed(xd + keep * this.xd, yd + keep * this.yd, zd + keep * this.zd);
    }
}
