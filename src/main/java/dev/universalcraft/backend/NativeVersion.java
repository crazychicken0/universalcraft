package dev.universalcraft.backend;

import dev.universalcraft.api.USound;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** What the API needs that differs between game versions: this is 1.21.10's. */
final class NativeVersion {
    private NativeVersion() {
    }

    static void sound(BlockBehaviour.Properties properties, USound sound) {
        properties.sound(switch (sound) {
            case STONE -> SoundType.STONE;
            case WOOD -> SoundType.WOOD;
            case METAL -> SoundType.METAL;
            case GLASS -> SoundType.GLASS;
            case WOOL -> SoundType.WOOL;
            case SAND -> SoundType.SAND;
            case GRAVEL -> SoundType.GRAVEL;
            case GRASS -> SoundType.GRASS;
        });
    }

    static void message(Player player, String text) {
        player.displayClientMessage(Component.literal(text), false);
    }
}
