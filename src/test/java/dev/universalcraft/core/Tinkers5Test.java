package dev.universalcraft.core;

import dev.universalcraft.forge.ForgeRemainders;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The teleport event and the remainder defaults here; Forge's ingredients in a loader (see Tinkers5Ingredients). */
class Tinkers5Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void teleportEventTargetsAndCancel() {
        EntityTeleportEvent e = new EntityTeleportEvent.TeleportCommand(null, 1, 2, 3);
        e.setTargetY(70);
        assertEquals(70, e.getTarget().y);
        assertEquals(1, e.getTargetX());
        assertTrue(e.isCancelable());
        e.setCanceled(true);
        assertTrue(e.isCanceled());
        EntityTeleportEvent.EnderPearl p = new EntityTeleportEvent.EnderPearl(null, 0, 0, 0, null, 5.0F, null);
        p.setAttackDamage(2.5F);
        assertEquals(2.5F, p.getAttackDamage());
    }

    @Test
    void remainderDefaultsAreTheGamesOwn() {
        assertTrue(ForgeRemainders.vanillaHas(Items.MILK_BUCKET));
        assertEquals(Items.BUCKET, ForgeRemainders.vanilla(Items.MILK_BUCKET).getItem());
        assertFalse(ForgeRemainders.vanillaHas(Items.STICK));
        assertTrue(ForgeRemainders.vanilla(Items.STICK).isEmpty());
    }

    /** Loads the game, Fabric API and UniversalCraft again, child first, with Ingredient no longer final. */
    private static final class OpenIngredientLoader extends URLClassLoader {
        OpenIngredientLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        private static boolean ours(String name) {
            return name.startsWith("net.minecraft.") || name.startsWith("net.minecraftforge.") || name.startsWith("dev.universalcraft.")
                    || name.startsWith("net.fabricmc.fabric.") || name.startsWith("com.mojang.");
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                if (!ours(name)) return super.loadClass(name, resolve);
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    try (InputStream in = getResourceAsStream(name.replace('.', '/') + ".class")) {
                        if (in == null) return super.loadClass(name, resolve);
                        byte[] b = in.readAllBytes();
                        if (name.equals("net.minecraft.world.item.crafting.Ingredient")) {
                            ClassNode n = new ClassNode();
                            new ClassReader(b).accept(n, 0);
                            n.access &= ~Opcodes.ACC_FINAL;
                            n.methods.forEach(m -> {
                                m.access &= ~Opcodes.ACC_FINAL;
                                // Fabric API's access widener also opens the constructor CustomIngredientImpl calls.
                                if (m.name.equals("<init>")) m.access = (m.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                            });
                            ClassWriter w = new ClassWriter(0);
                            n.accept(w);
                            b = w.toByteArray();
                        }
                        c = defineClass(name, b, 0, b.length);
                    } catch (IOException e) {
                        throw new ClassNotFoundException(name, e);
                    }
                }
                if (resolve) resolveClass(c);
                return c;
            }
        }
    }

    @Test
    void forgeIngredients() throws Throwable {
        List<URL> urls = new ArrayList<>();
        for (String p : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) urls.add(new java.io.File(p).toURI().toURL());
        try (OpenIngredientLoader loader = new OpenIngredientLoader(urls.toArray(URL[]::new), Tinkers5Test.class.getClassLoader())) {
            loader.loadClass(Tinkers5Ingredients.class.getName()).getMethod("run").invoke(null);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
