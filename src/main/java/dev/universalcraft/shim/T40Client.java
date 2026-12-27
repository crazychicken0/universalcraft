package dev.universalcraft.shim;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers40: client members 1.20.1 mods call that moved. Only client code reaches these. */
public final class T40Client {
    private T40Client() { }

    /** LevelRenderer.blockChanged: redraw a block whose look changed. The level tells its renderer now. */
    public static void blockChanged(LevelRenderer renderer, BlockGetter level, BlockPos pos, BlockState old, BlockState now, int flags) {
        if (level instanceof ClientLevel client) {
            client.sendBlockUpdated(pos, old, now, flags);
        }
    }

    /** I18n.exists. */
    public static boolean exists(String key) {
        return Language.getInstance().has(key);
    }

    /** MultiPlayerGameMode.getPickRange: how far the player can reach a block, now an attribute. */
    public static float pickRange(MultiPlayerGameMode mode) {
        var player = Minecraft.getInstance().player;
        return player == null ? 4.5F : (float) player.blockInteractionRange();
    }
}
