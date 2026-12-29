package dev.universalcraft.forge;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraftforge.fml.loading.modscan.ModAnnotation;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.forgespi.language.ModFileScanData;
import net.minecraftforge.forgespi.locating.IModFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.ElementType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/** A mod's jar as Forge describes it, over what Fabric knows of the installed mod. */
public final class ForgeModFile implements IModFileInfo, IModFile {
    private static final Map<String, ForgeModFile> FILES = new ConcurrentHashMap<>();

    private final ModContainer mod;
    private ModFileScanData scan;

    private ForgeModFile(ModContainer mod) {
        this.mod = mod;
    }

    /** The file of an installed mod, or null. */
    public static ForgeModFile of(String id) {
        ModContainer mod = FabricLoader.getInstance().getModContainer(id).orElse(null);
        return mod == null ? null : FILES.computeIfAbsent(mod.getMetadata().getId(), k -> new ForgeModFile(mod));
    }

    @Override
    public List<IModInfo> getMods() {
        return ForgeMods.all().values().stream().map(net.minecraftforge.fml.ModContainer::getModInfo)
                .filter(i -> of(i.getModId()) == this).toList();
    }

    @Override
    public IModFile getFile() {
        return this;
    }

    @Override
    public String versionString() {
        return mod.getMetadata().getVersion().getFriendlyString();
    }

    @Override
    public List<IModInfo> getModInfos() {
        return getMods();
    }

    @Override
    public IModFileInfo getModFileInfo() {
        return this;
    }

    /** The jar, or for a bundled mod the root of the jar's contents. */
    @Override
    public Path getFilePath() {
        if (mod.getOrigin().getKind() == ModOrigin.Kind.PATH) return mod.getOrigin().getPaths().get(0);
        return mod.getRootPaths().get(0);
    }

    @Override
    public Path findResource(String... pathName) {
        String path = String.join("/", pathName);
        return mod.findPath(path).orElseGet(() -> mod.getRootPaths().get(0).resolve(path));
    }

    @Override
    public String getFileName() {
        return String.valueOf(getFilePath().getFileName());
    }

    @Override
    public synchronized ModFileScanData getScanResult() {
        if (scan != null) return scan;
        ModFileScanData out = new ModFileScanData();
        for (Path root : mod.getRootPaths()) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path p : files.filter(p -> p.toString().endsWith(".class")).sorted().toList()) scan(Files.readAllBytes(p), out);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return scan = out;
    }

    private static void scan(byte[] bytes, ModFileScanData out) {
        ClassNode c = new ClassNode();
        new ClassReader(bytes).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        Type self = Type.getObjectType(c.name);
        add(out, c.visibleAnnotations, ElementType.TYPE, self, self.getClassName());
        add(out, c.invisibleAnnotations, ElementType.TYPE, self, self.getClassName());
        c.fields.forEach(f -> {
            add(out, f.visibleAnnotations, ElementType.FIELD, self, f.name);
            add(out, f.invisibleAnnotations, ElementType.FIELD, self, f.name);
        });
        c.methods.forEach(m -> {
            add(out, m.visibleAnnotations, ElementType.METHOD, self, m.name + m.desc);
            add(out, m.invisibleAnnotations, ElementType.METHOD, self, m.name + m.desc);
        });
    }

    private static void add(ModFileScanData out, List<AnnotationNode> annotations, ElementType kind, Type self, String member) {
        if (annotations == null) return;
        for (AnnotationNode a : annotations) {
            out.getAnnotations().add(new ModFileScanData.AnnotationData(Type.getType(a.desc), kind, self, member, values(a)));
        }
    }

    private static Map<String, Object> values(AnnotationNode a) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) out.put((String) a.values.get(i), value(a.values.get(i + 1)));
        return out;
    }

    private static Object value(Object v) {
        if (v instanceof String[] e) return new ModAnnotation.EnumHolder(e[0], e[1]);
        if (v instanceof AnnotationNode a) return values(a);
        if (v instanceof List<?> l) return l.stream().map(ForgeModFile::value).toList();
        return v;
    }
}