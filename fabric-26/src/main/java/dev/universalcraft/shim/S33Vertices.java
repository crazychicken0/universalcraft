package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** VertexConsumer.defaultColor and unsetDefaultColor, gone since 1.21 (screens33-26.rules). */
public final class S33Vertices {
    private static final Set<String> SAID = ConcurrentHashMap.newKeySet();

    private S33Vertices() {
    }

    static void once(String what) {
        if (SAID.add(what)) {
            LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: VertexConsumer.{} of an old mod does nothing here", what);
        }
    }

    public static void defaultColor(VertexConsumer consumer, int r, int g, int b, int a) {
        if (consumer instanceof S33VertexConsumer old) old.defaultColor(r, g, b, a);
        else once("defaultColor");
    }

    public static void unsetDefaultColor(VertexConsumer consumer) {
        if (consumer instanceof S33VertexConsumer old) old.unsetDefaultColor();
    }
}