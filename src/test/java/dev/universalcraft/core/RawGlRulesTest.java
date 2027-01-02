package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RawGlRulesTest {
    private static MethodInsnNode call(String owner, String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, desc, false);
    }

    @Test
    void onlyOpenGlCallsAreRaw() {
        assertTrue(Rules.rawGl(call("org/lwjgl/opengl/GL11", "glDisable", "(I)V")));
        assertTrue(Rules.rawGl(call("org/lwjgl/opengl/ARBCopyImage", "glCopyImageSubData", "()V")));
        assertFalse(Rules.rawGl(call("org/lwjgl/opengl/GL", "getCapabilities", "()V")));
        assertFalse(Rules.rawGl(call("org/lwjgl/glfw/GLFW", "glfwGetTime", "()D")));
    }

    @Test
    void theArgumentsAreDroppedAndZeroAnswered() {
        MethodNode m = new MethodNode();
        MethodInsnNode i = call("org/lwjgl/opengl/GL11", "glOdd", "(IJ)I");
        m.instructions.add(i);
        Rules.silence(m, i);
        assertArrayEquals(new int[] {Opcodes.POP2, Opcodes.POP, Opcodes.ICONST_0},
                Arrays.stream(m.instructions.toArray()).mapToInt(n -> ((InsnNode) n).getOpcode()).toArray());
    }
}