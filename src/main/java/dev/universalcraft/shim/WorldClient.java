package dev.universalcraft.shim;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.players.ProfileResolver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;

/** What needs client classes. Loaded only on a client. */
public final class WorldClient {
    private WorldClient() {}

    static RegistryAccess registries() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null) return mc.getSingleplayerServer().registryAccess();
        ClientPacketListener connection = mc.getConnection();
        return connection != null ? connection.registryAccess() : null;
    }

    static Level level() { return Minecraft.getInstance().level; }
    static Player player() { return Minecraft.getInstance().player; }
    static ProfileResolver profiles() { return Minecraft.getInstance().services().profileResolver(); }

    public static net.minecraft.resources.ResourceLocation blockAtlas() { return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS; }
    public static void play(SoundManager m, SoundInstance sound) { m.play(sound); }

    private static ResourceLocation path(ClientAsset.Texture t) { return t == null ? null : t.texturePath(); }
    public static ResourceLocation texture(PlayerSkin s) { return path(s.body()); }
    public static ResourceLocation capeTexture(PlayerSkin s) { return path(s.cape()); }
    public static ResourceLocation elytraTexture(PlayerSkin s) { return path(s.elytra()); }
    public static String textureUrl(PlayerSkin s) { return s.body() instanceof ClientAsset.DownloadedTexture d ? d.url() : null; }

    private static ClientAsset.Texture asset(ResourceLocation path, String url) {
        return path == null ? null : new ClientAsset.DownloadedTexture(path, url);
    }

    public static PlayerSkin newSkin(ResourceLocation texture, String url, ResourceLocation cape, ResourceLocation elytra,
                                     net.minecraft.world.entity.player.PlayerModelType model, boolean secure) {
        return new PlayerSkin(asset(texture, url), asset(cape, null), asset(elytra, null), model, secure);
    }

    /** The skin now known, the default one while it loads. */
    public static PlayerSkin insecureSkin(SkinManager m, GameProfile profile) { return m.createLookup(profile, false).get(); }
    public static java.util.function.Supplier<PlayerSkin> lookup(SkinManager m, GameProfile profile) { return m.createLookup(profile, false); }

    /** 1.21.1 answered with a skin, later versions with an optional one. */
    public static java.util.concurrent.CompletableFuture<PlayerSkin> getOrLoad(SkinManager m, GameProfile profile) {
        return m.get(profile).thenApply(found -> found.orElseGet(() -> net.minecraft.client.resources.DefaultPlayerSkin.get(profile)));
    }

    public static Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> skinInformation(SkinManager m, GameProfile profile) {
        com.mojang.authlib.minecraft.MinecraftSessionService service = Minecraft.getInstance().services().sessionService();
        com.mojang.authlib.minecraft.MinecraftProfileTextures found = service.getTextures(profile);
        Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> map = new java.util.EnumMap<>(MinecraftProfileTexture.Type.class);
        if (found.skin() != null) map.put(MinecraftProfileTexture.Type.SKIN, found.skin());
        if (found.cape() != null) map.put(MinecraftProfileTexture.Type.CAPE, found.cape());
        if (found.elytra() != null) map.put(MinecraftProfileTexture.Type.ELYTRA, found.elytra());
        return map;
    }
}