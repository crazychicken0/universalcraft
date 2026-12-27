package dev.universalcraft.backend;

import dev.universalcraft.api.USound;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** What the API needs that differs between game versions: this is 26.4's, where block sounds are a registry. */
final class NativeVersion {
    private NativeVersion() {
    }

    static void sound(BlockBehaviour.Properties properties, USound sound) {
        properties.sound(switch (sound) {
            case STONE -> BlockSoundSets.STONE;
            case WOOD -> BlockSoundSets.WOOD;
            case METAL -> BlockSoundSets.METAL;
            case GLASS -> BlockSoundSets.GLASS;
            case WOOL -> BlockSoundSets.WOOL;
            case SAND -> BlockSoundSets.SAND;
            case GRAVEL -> BlockSoundSets.GRAVEL;
            case GRASS -> BlockSoundSets.GRASS;
        });
    }

    static void message(Player player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
