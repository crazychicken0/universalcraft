package dev.universalcraft.legacy.forge.fml.common;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface SidedProxy {
    String clientSide() default "";

    String serverSide() default "";

    String modId() default "";
}
