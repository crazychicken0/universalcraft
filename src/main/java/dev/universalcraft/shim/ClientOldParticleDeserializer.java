package dev.universalcraft.shim;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * ParticleOptions.Deserializer, gone since 1.20.5 (rule "class" in client27.rules); loaded on both sides. It read
 * options from a command and from the network; {@link ClientOldParticleType} reads the network with it. Commands read
 * particles with the type's codec now. Methods carry the intermediary names old mods call them by on 1.21.10; the 26.4
 * copy has Mojang's.
 */
public interface ClientOldParticleDeserializer<T extends ParticleOptions> {
    /** fromCommand(type, reader) */
    T method_10296(ParticleType<T> type, StringReader reader) throws CommandSyntaxException;

    /** fromNetwork(type, buf) */
    T method_10297(ParticleType<T> type, FriendlyByteBuf buf);
}
