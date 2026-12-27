package dev.universalcraft.shim;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;

/**
 * ParticleOptions as it was before 1.20.5, for mod classes that implemented it (rule "implement" in client27.rules);
 * loaded on both sides. Options wrote themselves to the network, which {@link ClientOldParticleType}'s stream codec
 * asks. They also wrote themselves as text, which the game then used to save an area effect cloud's particle; it now
 * saves particles with the type's codec and asks no options for text. Methods carry the intermediary names old mods
 * call them by on 1.21.10; the 26.4 copy has Mojang's.
 */
public interface ClientOldParticleOptions extends ParticleOptions {
    /** writeToNetwork(buf) */
    void method_10294(FriendlyByteBuf buf);

    /** writeToString() */
    String method_10293();
}
