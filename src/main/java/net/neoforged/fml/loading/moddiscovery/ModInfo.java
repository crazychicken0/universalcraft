package net.neoforged.fml.loading.moddiscovery;

import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class ModInfo implements IModInfo, IConfigurable {
    private record Dependency(String getModId, VersionRange getVersionRange, DependencyType getType, Optional<String> getReason, Ordering getOrdering,
                              DependencySide getSide, IModInfo getOwner, Optional<URL> getReferralURL) implements ModVersion {
        @Override
        public void setOwner(IModInfo owner) {
            throw new UnsupportedOperationException();
        }
    }

    private final ModFileInfo file;
    private final String id, name, description;
    private final ArtifactVersion version;
    private final IConfigurable config;
    private final List<ModVersion> dependencies = new ArrayList<>();

    ModInfo(ModFileInfo file, String id, String name, String description, String version, IConfigurable config) {
        this.file = file;
        this.id = id;
        this.name = name;
        this.description = description;
        this.version = new DefaultArtifactVersion(version);
        this.config = config;
        for (IConfigurable d : file.getConfigList("dependencies", id)) {
            VersionRange range;
            try {
                range = VersionRange.createFromVersionSpec(d.<String>getConfigElement("versionRange").orElse(""));
            } catch (InvalidVersionSpecificationException e) {
                range = UNBOUNDED;
            }
            dependencies.add(new Dependency(d.<String>getConfigElement("modId").orElse(""), range,
                    constant(DependencyType.class, d.<String>getConfigElement("type"), DependencyType.REQUIRED), d.getConfigElement("reason"),
                    constant(Ordering.class, d.<String>getConfigElement("ordering"), Ordering.NONE),
                    constant(DependencySide.class, d.<String>getConfigElement("side"), DependencySide.BOTH), this, url(d.<String>getConfigElement("referralUrl"))));
        }
    }

    private static <E extends Enum<E>> E constant(Class<E> type, Optional<String> value, E otherwise) {
        return value.map(v -> Enum.valueOf(type, v.toUpperCase(Locale.ROOT))).orElse(otherwise);
    }

    static Optional<URL> url(Optional<String> text) {
        return text.flatMap(t -> {
            try {
                return Optional.of(URI.create(t).toURL());
            } catch (MalformedURLException | IllegalArgumentException e) {
                return Optional.empty();
            }
        });
    }

    @Override
    public ModFileInfo getOwningFile() {
        return file;
    }

    @Override
    public String getModId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return name;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public ArtifactVersion getVersion() {
        return version;
    }

    @Override
    public List<? extends ModVersion> getDependencies() {
        return dependencies;
    }

    @Override
    public String getNamespace() {
        return id;
    }

    @Override
    public Map<String, Object> getModProperties() {
        return file.<Map<String, Object>>getConfigElement("modproperties", id).orElse(Map.of());
    }

    @Override
    public Optional<URL> getUpdateURL() {
        return url(getConfigElement("updateJSONURL"));
    }

    @Override
    public Optional<URL> getModURL() {
        return url(getConfigElement("modUrl"));
    }

    @Override
    public Optional<String> getLogoFile() {
        return getConfigElement("logoFile");
    }

    @Override
    public boolean getLogoBlur() {
        return this.<Boolean>getConfigElement("logoBlur").orElse(true);
    }

    @Override
    public IConfigurable getConfig() {
        return this;
    }

    @Override
    public <T> Optional<T> getConfigElement(String... key) {
        return config.getConfigElement(key);
    }

    @Override
    public List<? extends IConfigurable> getConfigList(String... key) {
        return config.getConfigList(key);
    }
}
