package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.util.Textifier;
import org.objectweb.asm.util.TraceMethodVisitor;

import java.util.HashMap;
import java.util.Map;

/** Removes duplicate methods made equivalent when distinct source types map to one target type. */
final class MethodCollisions {
    private static final String MODEL_STANDALONE = "dev/universalcraft/shim/NeoClientCalls";
    private static final String MODEL_STANDALONE_DESC = "(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/resources/Identifier;";

    private MethodCollisions() { }

    static Result collapse(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG);
        Map<String, String> seen = new HashMap<>();
        int removed = 0;
        for (var it = node.methods.iterator(); it.hasNext();) {
            MethodNode method = it.next();
            String key = method.name + method.desc;
            String fingerprint = fingerprint(method);
            String previous = seen.putIfAbsent(key, fingerprint);
            if (previous != null && previous.equals(fingerprint)) {
                it.remove();
                removed++;
            }
        }
        if (removed == 0) return new Result(bytes, 0);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return new Result(writer.toByteArray(), removed);
    }

    private static String fingerprint(MethodNode method) {
        Textifier text = new Textifier();
        MethodVisitor trace = new TraceMethodVisitor(text);
        MethodVisitor visitor = new MethodVisitor(Opcodes.ASM9, trace) {
            @Override
            public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                // ModelResourceLocation.standalone() becomes identity in 26.4. Its adapter is redundant when the
                // overloads taking ModelResourceLocation and ResourceLocation collapse to the same Identifier type.
                if (owner.equals(MODEL_STANDALONE) && name.equals("standaloneModel") && descriptor.equals(MODEL_STANDALONE_DESC)) return;
                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
            }
        };
        method.accept(visitor);
        return text.getText().toString();
    }

    record Result(byte[] bytes, int removed) { }
}
