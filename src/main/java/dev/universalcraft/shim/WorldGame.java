package dev.universalcraft.shim;

import java.util.Date;

import java.util.concurrent.ExecutorService;
import net.minecraft.WorldVersion;
import net.minecraft.core.BlockPos;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.StringUtil;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/** Small things around the game itself. */
public final class WorldGame {
    private WorldGame() {}

    public static String versionName(WorldVersion v) { return v.name(); }
    public static String versionId(WorldVersion v) { return v.id(); }
    public static boolean versionStable(WorldVersion v) { return v.stable(); }
    public static int versionProtocol(WorldVersion v) { return v.protocolVersion(); }
    public static Date versionTime(WorldVersion v) { return v.buildTime(); }
    /** Pack versions have a minor part since 1.21.9; the major one is what the number was. */
    public static int packVersion(WorldVersion v, PackType type) { return v.packVersion(type).major(); }
    public static net.minecraft.world.level.storage.DataVersion dataVersion(WorldVersion v) { return v.dataVersion(); }

    public static void tell(BlockableEventLoop<?> loop, Runnable task) { tellTyped(loop, task); }
    @SuppressWarnings("unchecked")
    private static <R extends Runnable> void tellTyped(BlockableEventLoop<R> loop, Runnable task) { loop.schedule(loop.wrapRunnable(task)); }

    public static BlockPos spawnPos(ClientboundSetDefaultSpawnPositionPacket p) { return p.respawnData().pos(); }
    public static float spawnAngle(ClientboundSetDefaultSpawnPositionPacket p) { return p.respawnData().yaw(); }

    public static ExecutorService background() { return net.minecraft.Util.backgroundExecutor().service(); }
    public static ExecutorService io() { return net.minecraft.Util.ioPool().service(); }
    public static boolean isAllowedChar(char c) { return StringUtil.isAllowedChatCharacter(c); }
    public static String filterText(String s) { return StringUtil.filterText(s); }

    /** Up to 1.21.1 every entity could be sent a message, but only players did something with it. */
    public static void sendMessage(Entity e, Component text) {
        if (e instanceof ServerPlayer p) p.sendSystemMessage(text);
        else if (e instanceof Player p) p.displayClientMessage(text, false);
    }

    public static String literal(PlainTextContents c) { return c.text(); }
    public static float exhaustion(FoodData f) { return ((dev.universalcraft.world.mixin.FoodDataAccess) f).universalcraft$exhaustion(); }
    public static void setExhaustion(FoodData f, float value) { ((dev.universalcraft.world.mixin.FoodDataAccess) f).universalcraft$setExhaustion(value); }
}
