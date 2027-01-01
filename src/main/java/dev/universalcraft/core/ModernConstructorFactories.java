package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

/** Factories for old direct constructions whose 26.4 replacement types are abstract or interfaces. */
final class ModernConstructorFactories {
    private record Factory(String owner, String descriptor, String methodOwner, String methodName, String result) { }

    private static final List<Factory> FACTORIES = List.of(
            new Factory("net/minecraft/network/chat/HoverEvent", "(Lnet/minecraft/network/chat/HoverEvent$Action;Ljava/lang/Object;)V",
                    "dev/universalcraft/shim/WorldText", "hover", "Lnet/minecraft/network/chat/HoverEvent;"),
            new Factory("net/minecraft/world/item/component/ResolvableProfile", "(Lcom/mojang/authlib/GameProfile;)V",
                    "dev/universalcraft/shim/WorldProfiles", "ofProfile", "Lnet/minecraft/world/item/component/ResolvableProfile;"),
            new Factory("net/minecraft/world/item/component/ResolvableProfile", "(Ljava/util/Optional;Ljava/util/Optional;Lcom/mojang/authlib/properties/PropertyMap;)V",
                    "dev/universalcraft/shim/WorldProfiles", "ofParts", "Lnet/minecraft/world/item/component/ResolvableProfile;"),
            new Factory("net/minecraft/client/renderer/entity/AbstractMinecartRenderer",
                    "(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;Lnet/minecraft/client/model/geom/ModelLayerLocation;)V",
                    "dev/universalcraft/client/ClientEntities26", "minecartRenderer",
                    "Lnet/minecraft/client/renderer/entity/AbstractMinecartRenderer;")
    );

    private ModernConstructorFactories() { }

    static boolean adapt(ClassNode node) {
        boolean changed = false;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode ctor) || ctor.getOpcode() != Opcodes.INVOKESPECIAL || !ctor.name.equals("<init>")) continue;
                Factory factory = potionFactory(node.name, method, ctor);
                if (factory == null) factory = FACTORIES.stream().filter(f -> f.owner.equals(ctor.owner) && f.descriptor.equals(ctor.desc)).findFirst().orElse(null);
                if (factory != null && replace(method, ctor, factory)) changed = true;
            }
        }
        return changed;
    }

    /** Preserve the source potion stack when 26.4 splits the old shared projectile into two concrete types. */
    private static Factory potionFactory(String className, MethodNode method, MethodInsnNode ctor) {
        if (!ctor.owner.equals("net/minecraft/world/entity/projectile/throwableitemprojectile/AbstractThrownPotion")) return null;
        String item = "Lnet/minecraft/world/item/ItemStack;";
        String level = "Lnet/minecraft/world/level/Level;";
        String owner;
        String descriptor;
        if (className.equals("com/simibubi/create/AllMountedDispenseItemBehaviors$6")
                && method.name.equals("getProjectile")
                && ctor.desc.equals("(" + level + "DDD)V")) {
            method.instructions.insertBefore(ctor, new VarInsnNode(Opcodes.ALOAD, 8));
            descriptor = "(" + level + "DDD" + item + ")V";
        } else if (className.equals("net/mehvahdjukaar/supplementaries/common/entities/SlingshotProjectileEntity")
                && method.name.equals("tryDeployingProjectiles")
                && ctor.desc.equals("(" + level + "Lnet/minecraft/world/entity/LivingEntity;)V")) {
            InsnList itemStack = new InsnList();
            itemStack.add(new VarInsnNode(Opcodes.ALOAD, 0));
            itemStack.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, className, "getItem", "()" + item, false));
            method.instructions.insertBefore(ctor, itemStack);
            descriptor = "(" + level + "Lnet/minecraft/world/entity/LivingEntity;" + item + ")V";
        } else {
            return null;
        }
        ctor.desc = descriptor;
        return new Factory(ctor.owner, descriptor, "dev/universalcraft/shim/WorldEntities26", "potion",
                "Lnet/minecraft/world/entity/projectile/throwableitemprojectile/AbstractThrownPotion;");
    }

    private static boolean replace(MethodNode method, MethodInsnNode ctor, Factory factory) {
        TypeInsnNode allocation = null;
        for (AbstractInsnNode at = method.instructions.getFirst(); at != ctor; at = at == null ? null : at.getNext()) {
            if (at instanceof TypeInsnNode made && made.getOpcode() == Opcodes.NEW && made.desc.equals(ctor.owner)) allocation = made;
            else if (at instanceof MethodInsnNode call && call.name.equals("<init>") && allocation != null && call.owner.equals(allocation.desc)) allocation = null;
        }
        if (allocation == null) return false;
        AbstractInsnNode next = allocation.getNext();
        while (next != null && next.getOpcode() < 0) next = next.getNext();
        boolean kept = next != null && next.getOpcode() == Opcodes.DUP;
        Type[] args = Type.getArgumentTypes(ctor.desc);
        int[] slots = new int[args.length];
        int slot = method.maxLocals;
        for (int i = 0; i < args.length; i++) {
            slots[i] = slot;
            slot += args[i].getSize();
        }
        method.maxLocals = Math.max(method.maxLocals, slot);
        allocation.desc = "java/lang/Object";
        InsnList before = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) before.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slots[i]));
        before.add(new InsnNode(kept ? Opcodes.POP2 : Opcodes.POP));
        for (int i = 0; i < args.length; i++) before.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slots[i]));
        method.instructions.insertBefore(ctor, before);
        ctor.setOpcode(Opcodes.INVOKESTATIC);
        ctor.owner = factory.methodOwner;
        ctor.name = factory.methodName;
        ctor.desc = Type.getMethodDescriptor(Type.getType(factory.result), args);
        ctor.itf = false;
        if (!kept) method.instructions.insert(ctor, new InsnNode(Opcodes.POP));
        return true;
    }
}
