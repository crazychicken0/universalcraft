package dev.universalcraft.legacy.forge.fml.common;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface Mod {
    String modid();

    String name() default "";

    String version() default "";

    String dependencies() default "";

    String acceptedMinecraftVersions() default "";

    String guiFactory() default "";

    String updateJSON() default "";

    boolean clientSideOnly() default false;

    boolean serverSideOnly() default false;

    String acceptableRemoteVersions() default "";

    boolean useMetadata() default false;

    @Retention(RetentionPolicy.RUNTIME)
    @interface EventHandler {
    }

    @Retention(RetentionPolicy.RUNTIME)
    @interface Instance {
        String value() default "";
    }

    @Retention(RetentionPolicy.RUNTIME)
    @interface EventBusSubscriber {
        dev.universalcraft.legacy.forge.fml.relauncher.Side[] value() default {};

        String modid() default "";
    }
}
