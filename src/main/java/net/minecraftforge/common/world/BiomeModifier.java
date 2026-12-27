// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.forge.ForgeBiomes;
import dev.universalcraft.shim.B26Codecs;
import net.minecraft.core.Holder;

/**
 * Forge's biome modifier (biomes26): an entry of the data registry forge:biome_modifier, read from
 * data/&lt;ns&gt;/forge/biome_modifier/*.json and chosen by its "type" among the codecs of
 * forge:biome_modifier_serializers. Forge's own types (forge:none, add_features, remove_features, add_spawns,
 * remove_spawns) are applied through Fabric API's biome modification API (dev.universalcraft.forge.ForgeBiomes).
 *
 * <p>LIST_CODEC (a holder set of modifiers) is left out: nothing reads one. Forge's {@code modify(Holder, Phase, ModifiableBiomeInfo.BiomeInfo.Builder)} is not offered: ModifiableBiomeInfo
 * and its builders are not translated yet, so a mod's own coded modifier stays reported as a blocker.
 */
public interface BiomeModifier {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Codec<BiomeModifier> DIRECT_CODEC = Codec.lazyInitialized(() -> (Codec) ForgeBiomes.serializers().byNameCodec())
            .dispatch(m -> (Codec<BiomeModifier>) ((BiomeModifier) m).codec(), c -> MapCodec.assumeMapUnsafe((Codec<BiomeModifier>) c));
    Codec<Holder<BiomeModifier>> REFERENCE_CODEC = B26Codecs.create(ForgeBiomes.KEY, DIRECT_CODEC);

    Codec<? extends BiomeModifier> codec();

    /** Forge's hook. Forge's own types are applied without it (ForgeBiomes); a mod's own type adds through it. */
    default void modify(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome, Phase phase,
                        ModifiableBiomeInfo.BiomeInfo.Builder builder) { }

    /** The order Forge applied modifiers in: every modifier's phase in turn, all modifiers each time. */
    enum Phase {
        BEFORE_EVERYTHING,
        ADD,
        REMOVE,
        MODIFY,
        AFTER_EVERYTHING
    }
}
