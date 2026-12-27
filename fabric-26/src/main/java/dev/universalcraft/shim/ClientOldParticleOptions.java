package dev.universalcraft.shim;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;

/** The copy for 26.4, with the names a mod's members have after translation to 26.4. See the 1.21.10 copy. */
public interface ClientOldParticleOptions extends ParticleOptions {
    /** writeToNetwork(buf) */
    void writeToNetwork(FriendlyByteBuf buf);

    /** writeToString() */
    String writeToString();
}
