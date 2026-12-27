package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Tells from the code, not the metadata, whose names a mod uses for the game's classes. */
final class JarNames {
    private JarNames() { }

    /**
     * Whether most game classes the code mentions carry Mojang's names instead of Fabric's class_123. Some jars hold a
     * fabric.mod.json that was never meant to be read, so its presence alone proves nothing.
     */
    static boolean mojang(Collection<byte[]> classes) {
        Set<String> named = new HashSet<>(), numbered = new HashSet<>();
        for (byte[] b : classes) {
            ClassReader r = new ClassReader(b);
            char[] buffer = new char[r.getMaxStringLength()];
            for (int i = 1; i < r.getItemCount(); i++) {
                int at = r.getItem(i);
                if (at == 0 || r.readByte(at - 1) != 7) continue; // 7: a class entry in the constant pool
                String name = r.readUTF8(at, buffer);
                if (name == null || !name.startsWith("net/minecraft/")) continue;
                (name.matches("net/minecraft/class_\\d+.*") ? numbered : named).add(name);
            }
        }
        return named.size() > numbered.size();
    }
}