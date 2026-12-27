package dev.universalcraft.forge;

import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * mantle27: Forge's ObjectHolderRegistry. After a registry's RegisterEvent the static @ObjectHolder fields naming that
 * registry get the object registered under their id, as the mod knows it (RegistryValues). An id nothing registered
 * leaves the field as it is, as in Forge (which only logs it). The converter lists the fields in the mod's metadata
 * ("holders") and has dropped their final flag.
 */
public final class ForgeObjectHolders {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final List<Holder> HOLDERS = new ArrayList<>();

    private ForgeObjectHolders() { }

    private record Holder(String className, String field, ResourceLocation registry, ResourceLocation id) { }

    static void add(CustomValue.CvArray holders) {
        for (CustomValue v : holders) {
            CustomValue.CvObject o = v.getAsObject();
            HOLDERS.add(new Holder(o.get("class").getAsString(), o.get("field").getAsString(),
                    ResourceLocation.parse(o.get("registry").getAsString()), ResourceLocation.parse(o.get("value").getAsString())));
        }
    }

    /** Fills the holders of this registry; called after its RegisterEvent. */
    static void apply(Registry<?> registry) {
        ResourceLocation name = registry.key().location();
        for (Holder h : HOLDERS) {
            if (!h.registry().equals(name)) continue;
            if (!registry.containsKey(h.id())) {
                LOG.debug("@ObjectHolder {}.{}: nothing is registered as {} in {}", h.className(), h.field(), h.id(), name);
                continue;
            }
            Object value = RegistryValues.toMod(registry, registry.getValue(h.id()));
            try {
                Field f = Class.forName(h.className(), true, ForgeObjectHolders.class.getClassLoader()).getDeclaredField(h.field());
                if (!Modifier.isStatic(f.getModifiers())) throw new IllegalStateException("not static");
                f.setAccessible(true);
                f.set(null, value);
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new IllegalStateException("Could not fill @ObjectHolder " + h.className() + "." + h.field() + " with " + h.id(), e);
            }
        }
    }
}
