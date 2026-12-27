package dev.universalcraft.shim;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/** The copy for 26.4, with the names a mod's members have after translation to 26.4. See the 1.21.10 copy. */
public interface ClientOldParticleDeserializer<T extends ParticleOptions> {
    /** fromCommand(type, reader) */
    T fromCommand(ParticleType<T> type, StringReader reader) throws CommandSyntaxException;

    /** fromNetwork(type, buf) */
    T fromNetwork(ParticleType<T> type, FriendlyByteBuf buf);
}
