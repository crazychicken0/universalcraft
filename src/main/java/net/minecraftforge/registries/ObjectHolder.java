package net.minecraftforge.registries;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * mantle27: a static field filled with the object registered as {@link #value} in the registry {@link #registryName}
 * once that registry's RegisterEvent is over (dev.universalcraft.forge.ForgeObjectHolders; the converter lists the
 * fields and drops their final flag).
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.TYPE})
public @interface ObjectHolder {
    String registryName();

    String value();
}
