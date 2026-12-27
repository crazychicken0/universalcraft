package dev.universalcraft.core;

import dev.universalcraft.forge.ForgeItemHooks;
import dev.universalcraft.shim.OldTiers;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Tier and ArmorItem stand-ins, the instanceof and version-bound class rules, and the Forge item hook helpers. */
class Tinkers4Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final String ARMOR = "dev/universalcraft/shim/OldArmorItem";

    /** A mod class whose test(Object) asks instanceof ArmorItem (already renamed to the stand-in), cast or not. */
    private static byte[] mod(boolean cast) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/Armor", null, "java/lang/Object", new String[] {"java/util/function/Predicate"});
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        m = w.visitMethod(Opcodes.ACC_PUBLIC, "test", "(Ljava/lang/Object;)Z", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitTypeInsn(Opcodes.INSTANCEOF, ARMOR);
        if (cast) {
            m.visitInsn(Opcodes.POP);
            m.visitVarInsn(Opcodes.ALOAD, 1);
            m.visitTypeInsn(Opcodes.CHECKCAST, ARMOR);
            m.visitInsn(Opcodes.POP);
            m.visitInsn(Opcodes.ICONST_0);
        }
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] translate(byte[] mod) throws Exception {
        Rules r = Rules.of("class net/minecraft/class_1738 " + ARMOR, "instanceof net/minecraft/class_1738 OldArmorItem.isArmor");
        r.source("1.20.1");
        Map<String, ClassInfo> all = new HashMap<>();
        all.put("test/Armor", ClassInfo.read(mod));
        return r.members(mod, new Universe(List.of(all)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void instanceofArmorItemAsksWhetherTheItemIsWornAsArmour() throws Exception {
        byte[] out = translate(mod(false));
        ClassLoader loader = new ClassLoader(Tinkers4Test.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) {
                return defineClass(name, out, 0, out.length);
            }
        };
        Predicate<Object> armor = (Predicate<Object>) loader.loadClass("test.Armor").getConstructor().newInstance();
        assertTrue(armor.test(Items.DIAMOND_HELMET));
        assertTrue(armor.test(Items.NETHERITE_BOOTS));
        assertFalse(armor.test(Items.ELYTRA));
        assertFalse(armor.test(Items.CARVED_PUMPKIN));
        assertFalse(armor.test(Items.STICK));
        assertFalse(armor.test("not an item"));
    }

    @Test
    void anInstanceofFollowedByACastIsLeftForTheVerifier() throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(translate(mod(true))).accept(node, 0);
        MethodInsnNode call = (MethodInsnNode) java.util.Arrays.stream(node.methods.get(1).instructions.toArray())
                .filter(i -> i instanceof MethodInsnNode c && c.owner.equals(ARMOR)).findFirst().orElseThrow();
        assertEquals("isArmorWithCast", call.name);
    }

    private static byte[] named(String name, String field) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        if (field != null) w.visitField(Opcodes.ACC_PUBLIC, "material", field, null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** The class still exists (ArmorMaterial became a record of another package, here it simply exists), but meant something else. */
    @Test
    void versionBoundClassRulesApplyOnlyToOlderModsEvenIfTheClassExists() {
        String old = "net/minecraft/class_1741";
        Map<String, ClassInfo> target = Map.of(old, ClassInfo.read(named(old, null)));
        byte[] mod = named("test/Material", "L" + old + ";");
        Rules r = Rules.of("<1.20.5 class " + old + " dev/universalcraft/shim/OldArmorMaterial");
        r.source("1.20.1");
        ClassNode older = new ClassNode();
        new ClassReader(r.classes(mod, target)).accept(older, 0);
        assertEquals("Ldev/universalcraft/shim/OldArmorMaterial;", older.fields.get(0).desc);
        r.source("1.21");
        ClassNode newer = new ClassNode();
        new ClassReader(r.classes(mod, target)).accept(newer, 0);
        assertEquals("L" + old + ";", newer.fields.get(0).desc);
    }

    @Test
    void tiersKeepTheirOldNumbers() {
        assertEquals(250, OldTiers.IRON.method_8025());
        assertEquals(2031, OldTiers.NETHERITE.method_8025());
        assertEquals(22, OldTiers.GOLD.method_8026());
        assertEquals(12.0F, OldTiers.GOLD.method_8027());
        assertEquals(3, OldTiers.DIAMOND.method_8024());
        assertTrue(OldTiers.IRON.method_8023().test(new ItemStack(Items.IRON_INGOT)));
    }

    /** A mod item overriding one of Forge's hooks. */
    static class Hooked extends Item {
        Hooked(Item.Properties properties) {
            super(properties);
        }

        public int getMaxDamage(ItemStack stack) {
            return 7;
        }
    }

    @Test
    void onlyItemsOverridingAHookAreAskedThroughIt() {
        assertTrue(ForgeItemHooks.overrides(Hooked.class, Item.class, "getMaxDamage", ItemStack.class));
        assertFalse(ForgeItemHooks.overrides(Hooked.class, Item.class, "getDamage", ItemStack.class));
        assertFalse(ForgeItemHooks.overrides(Items.DIAMOND_SWORD, "getMaxDamage", ItemStack.class));
    }
}