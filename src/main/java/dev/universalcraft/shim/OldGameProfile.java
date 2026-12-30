package dev.universalcraft.shim;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;

import java.util.Objects;
import java.util.UUID;

/**
 * {@code com.mojang.authlib.GameProfile} as it was before authlib made it a final record in 1.21.9, for mod classes
 * that extend it. Converted subclasses extend this instead, and {@code core.GameProfiles} turns instances into the
 * authlib record where they meet code that expects {@link GameProfile}.
 */
public class OldGameProfile {
    private static final UUID NIL = new UUID(0, 0);

    private final UUID id;
    private final String name;
    private final PropertyMap properties;
    private boolean legacy;

    public OldGameProfile(UUID id, String name) {
        this(id, name, WorldProfiles.newProperties());
    }

    public OldGameProfile(UUID id, String name, PropertyMap properties) {
        if (id == null && (name == null || name.isBlank())) {
            throw new IllegalArgumentException("Name and ID cannot both be blank");
        }
        this.id = id;
        this.name = name;
        this.properties = properties == null ? WorldProfiles.newProperties() : properties;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public PropertyMap getProperties() {
        return properties;
    }

    public boolean isComplete() {
        return id != null && !id.equals(NIL) && name != null && !name.isBlank();
    }

    public boolean isLegacy() {
        return legacy;
    }

    public void setLegacy(boolean legacy) {
        this.legacy = legacy;
    }

    /** Turns a converted subclass (or an existing {@link GameProfile}) into the authlib record. */
    public static GameProfile toGameProfile(Object profile) {
        if (profile == null) return null;
        if (profile instanceof GameProfile gp) return gp;
        OldGameProfile old = (OldGameProfile) profile;
        UUID id = old.getId();
        String name = old.getName();
        PropertyMap props = old.getProperties();
        return new GameProfile(id == null ? NIL : id, name == null ? "" : name,
                props == null ? WorldProfiles.newProperties() : props);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o instanceof OldGameProfile that) {
            return Objects.equals(getId(), that.getId()) && Objects.equals(getName(), that.getName());
        }
        if (o instanceof GameProfile that) {
            return Objects.equals(getId(), that.id()) && Objects.equals(getName(), that.name());
        }
        return false;
    }

    @Override
    public int hashCode() {
        int result = getId() != null ? getId().hashCode() : 0;
        return 31 * result + (getName() != null ? getName().hashCode() : 0);
    }

    @Override
    public String toString() {
        return "GameProfile{id=" + getId() + ", name=" + getName() + ", properties=" + getProperties() + ", legacy=" + legacy + "}";
    }
}
