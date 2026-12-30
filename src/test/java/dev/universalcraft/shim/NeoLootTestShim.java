package dev.universalcraft.shim;

import com.mojang.datafixers.Products;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.StreamCodec;

public final class NeoLootTestShim {
    private NeoLootTestShim() { }

    public static Products.P1 legacyCommonFields(RecordCodecBuilder.Instance<?> instance) {
        return null;
    }

    public static StreamCodec<?, ?> dyeColorStreamCodec() {
        return null;
    }

}
