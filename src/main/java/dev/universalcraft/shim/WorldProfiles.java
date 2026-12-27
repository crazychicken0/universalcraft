package dev.universalcraft.shim;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.ProfileResolver;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

/** Player profiles: authlib made GameProfile a record in 1.21.9 and the game split off NameAndId. */
public final class WorldProfiles {
    private static final UUID NIL = new UUID(0, 0);

    private WorldProfiles() {}

    public static UUID getId(GameProfile p) { return p.id(); }
    public static String getName(GameProfile p) { return p.name(); }
    public static PropertyMap getProperties(GameProfile p) { return p.properties(); }
    public static boolean isComplete(GameProfile p) { return p.id() != null && !p.id().equals(NIL) && !p.name().isBlank(); }
    public static String getPropertyName(Property p) { return p.name(); }
    public static String getValue(Property p) { return p.value(); }
    public static String getSignature(Property p) { return p.signature(); }

    /** 4.0 allowed an absent id or name, never both. */
    public static GameProfile newProfile(UUID id, String name) {
        if (id == null && (name == null || name.isBlank())) throw new IllegalArgumentException("Name and ID cannot both be blank");
        return new GameProfile(id == null ? NIL : id, name == null ? "" : name, new Properties());
    }

    /** Old profiles were created empty and then filled; the property map of today can only be read. */
    private static final class Properties extends PropertyMap {
        private final com.google.common.collect.Multimap<String, Property> values = com.google.common.collect.LinkedHashMultimap.create();
        Properties() { super(com.google.common.collect.ImmutableMultimap.of()); }
        @Override protected com.google.common.collect.Multimap<String, Property> delegate() { return values == null ? super.delegate() : values; }
    }

    public static PropertyMap newProperties() { return new Properties(); }

    static NameAndId id(GameProfile p) { return new NameAndId(p); }
    public static int permissions(MinecraftServer s, GameProfile p) { return s.getProfilePermissions(id(p)); }
    public static boolean isOwner(MinecraftServer s, GameProfile p) { return s.isSingleplayerOwner(id(p)); }
    public static boolean isOp(PlayerList l, GameProfile p) { return l.isOp(id(p)); }
    public static void op(PlayerList l, GameProfile p) { l.op(id(p)); }
    public static void deop(PlayerList l, GameProfile p) { l.deop(id(p)); }
    public static boolean isWhiteListed(PlayerList l, GameProfile p) { return l.isWhiteListed(id(p)); }

    public static GameProfile gameProfile(ResolvableProfile p) { return p.partialProfile(); }
    public static Optional<UUID> resolvableId(ResolvableProfile p) { return p.partialProfile().id().equals(NIL) ? Optional.empty() : Optional.of(p.partialProfile().id()); }
    public static PropertyMap properties(ResolvableProfile p) { return p.partialProfile().properties(); }

    /** Old profiles counted as resolved once they had properties, or if only partly known and nothing more was to be found. */
    public static boolean isResolved(ResolvableProfile p) {
        return !p.partialProfile().properties().isEmpty() || p instanceof ResolvableProfile.Static && isComplete(p.partialProfile());
    }

    public static CompletableFuture<ResolvableProfile> resolve(ResolvableProfile p) {
        if (isResolved(p)) return CompletableFuture.completedFuture(p);
        ProfileResolver resolver = resolver();
        if (resolver == null) return CompletableFuture.completedFuture(p);
        return p.resolveProfile(resolver).thenApply(ResolvableProfile::createResolved);
    }

    @SuppressWarnings("deprecation")
    private static ProfileResolver resolver() {
        Object game = FabricLoader.getInstance().getGameInstance();
        if (game instanceof MinecraftServer server) return server.services().profileResolver();
        return game != null && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? WorldClient.profiles() : null;
    }

    public static ResolvableProfile ofProfile(GameProfile p) { return ResolvableProfile.createResolved(p); }

    public static ResolvableProfile ofParts(Optional<String> name, Optional<UUID> id, PropertyMap properties) {
        if (properties.isEmpty() && id.isEmpty() && name.isPresent()) return ResolvableProfile.createUnresolved(name.get());
        if (properties.isEmpty() && name.isEmpty() && id.isPresent()) return ResolvableProfile.createUnresolved(id.get());
        return ResolvableProfile.createResolved(new GameProfile(id.orElse(NIL), name.orElse(""), properties));
    }

    /** 1.20.1: the profile of a head, null for none. */
    public static GameProfile headOwner(SkullBlockEntity be) { return be.getOwnerProfile() == null ? null : be.getOwnerProfile().partialProfile(); }
}