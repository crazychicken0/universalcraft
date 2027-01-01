package dev.universalcraft.shim;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Call shapes that older NeoForge mods (Moonlight, Supplementaries) use on the model shim. */
class ModelsOldBakeTest {
    @Test
    void moonlightCustomGeometryCanBakeWithoutALocation() {
        Method bake = null;
        try {
            bake = ModelsBlockModel.class.getMethod("bake", ModelsModelBaker.class, Function.class, ModelsModelState.class);
        } catch (NoSuchMethodException ignored) {
        }
        assertTrue(bake != null, "CustomGeometry calls bake(baker, sprites, state); Supplementaries' jar needs it");
    }

    @Test
    void awningLoaderCanTurnAnElement() throws NoSuchFieldException {
        Field rotation = ModelsBlockElement.class.getField("rotation");
        assertFalse(Modifier.isFinal(rotation.getModifiers()), "Supplementaries' AwningModelLoader writes element.rotation");
    }
}
