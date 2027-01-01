package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;

public final class W26MetadataSections {
    private W26MetadataSections() {}

    /** Vanilla types keep their identity. Only a mod's own parser needs a decoding codec. */
    public static MetadataSectionType<?> current(Object serializer) {
        if (serializer instanceof MetadataSectionType<?> type) return type;
        W26MetadataSerializer<?> old = (W26MetadataSerializer<?>) serializer;
        return new MetadataSectionType<>(old.getMetadataSectionName(), Codec.PASSTHROUGH.xmap(
                data -> old.fromJson(data.convert(JsonOps.INSTANCE).getValue().getAsJsonObject()),
                value -> { throw new UnsupportedOperationException("Legacy metadata serializers only read sections"); }));
    }

    /** Like the old stream helper, owns its input and returns null for a missing or malformed section. */
    public static Object fromStream(Object serializer, InputStream input) {
        MetadataSectionType<?> type = current(serializer);
        try (input) {
            return ResourceMetadata.fromJsonStream(input).getSection(type).orElse(null);
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("UniversalCraft").warn("Could not read {} metadata", type.name(), e);
            return null;
        }
    }
}
