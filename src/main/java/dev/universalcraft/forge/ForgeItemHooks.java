package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Hooks Forge added to Item, ItemStack, Block, BlockState and Entity, which mixins in {@code forge.mixin4} add to
 * the game with Forge's default answers and call where Forge called them. Converted mods override the defaults.
 * The game is only steered through a hook when the object's class overrides it, so everything else keeps the
 * game's own behaviour exactly.
 */
public final class ForgeItemHooks {
    private ForgeItemHooks() { }

    /** Item's hooks (IForgeItem). */
    public interface ItemAccess {
        int getMaxStackSize(ItemStack stack);
        int getDamage(ItemStack stack);
        void setDamage(ItemStack stack, int damage);
        int getMaxDamage(ItemStack stack);
        <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken);
        void onStopUsing(ItemStack stack, LivingEntity entity, int count);
        boolean canContinueUsing(ItemStack oldStack, ItemStack newStack);
        boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity);
        boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player);
        boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot);
        boolean hasCustomEntity(ItemStack stack);
        @Nullable Entity createEntity(Level level, Entity location, ItemStack stack);
        boolean isDamageable(ItemStack stack);
        boolean canElytraFly(ItemStack stack, LivingEntity entity);
        /** The 1.20.1 Item.canBeDepleted, which mods override and Forge's isDamageable asks. */
        boolean canBeDepleted();
    }

    /** ItemStack's hooks (IForgeItemStack), which ask the item. */
    public interface StackAccess {
        void onStopUsing(LivingEntity entity, int count);
        boolean onBlockStartBreak(BlockPos pos, Player player);
        boolean isNotReplaceableByPickAction(Player player, int inventorySlot);
    }

    /** Block's hooks (IForgeBlock). */
    public interface BlockAccess {
        ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player);
        @Nullable PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob);
    }

    /** BlockState's hooks (IForgeBlockState), which ask the block. */
    public interface StateAccess {
        ItemStack getCloneItemStack(HitResult target, BlockGetter level, BlockPos pos, Player player);
        @Nullable PathType getBlockPathType(BlockGetter level, BlockPos pos, @Nullable Mob mob);
    }


    private static final Map<Class<?>, Map<String, Boolean>> OVERRIDES = new ConcurrentHashMap<>();

    /** Whether {@code type} overrides a hook that the layer declares on {@code base}. */
    public static boolean overrides(Class<?> type, Class<?> base, String name, Class<?>... parameters) {
        if (type == base) return false;
        return OVERRIDES.computeIfAbsent(type, k -> new ConcurrentHashMap<>()).computeIfAbsent(name + java.util.Arrays.toString(parameters), k -> {
            for (Class<?> c = type; c != null && c != base; c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod(name, parameters);
                    if (!java.lang.reflect.Modifier.isStatic(m.getModifiers())) return true;
                } catch (NoSuchMethodException e) {
                    // look further up
                } catch (NoClassDefFoundError e) {
                    // Another of its methods names a class that is not on this side, which stops all reflection on it.
                    if (declares(c, name, parameters)) return true;
                }
            }
            return false;
        });
    }

    public static boolean declares(Class<?> type, String name, Class<?>[] parameters) {
        String prefix = org.objectweb.asm.Type.getMethodDescriptor(org.objectweb.asm.Type.VOID_TYPE,
                java.util.Arrays.stream(parameters).map(org.objectweb.asm.Type::getType).toArray(org.objectweb.asm.Type[]::new));
        String arguments = prefix.substring(0, prefix.length() - 1);
        boolean[] found = new boolean[1];
        String file = type.getName().replace('.', '/') + ".class";
        try (var in = type.getClassLoader().getResourceAsStream(file)) {
            if (in == null) return false;
            new org.objectweb.asm.ClassReader(in).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
                @Override
                public org.objectweb.asm.MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] thrown) {
                    if (method.equals(name) && desc.startsWith(arguments) && (access & org.objectweb.asm.Opcodes.ACC_STATIC) == 0) found[0] = true;
                    return null;
                }
            }, org.objectweb.asm.ClassReader.SKIP_CODE);
        } catch (java.io.IOException e) {
            return false;
        }
        return found[0];
    }

    public static boolean overrides(Item item, String name, Class<?>... parameters) {
        return overrides(item.getClass(), Item.class, name, parameters);
    }

    public static boolean overrides(Block block, String name, Class<?>... parameters) {
        return overrides(block.getClass(), Block.class, name, parameters);
    }


    public static ItemAccess item(Item item) {
        return (ItemAccess) item;
    }

    // What the game itself answers, which the hooks' defaults return (Forge's defaults gave the game's answers too).

    public static int vanillaMaxStackSize(ItemStack stack) {
        return stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
    }

    public static int vanillaMaxDamage(ItemStack stack) {
        return stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
    }

    public static int vanillaDamage(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(DataComponents.DAMAGE, 0), 0, stack.getMaxDamage());
    }

    public static void vanillaSetDamage(ItemStack stack, int damage) {
        stack.set(DataComponents.DAMAGE, Math.clamp(damage, 0, stack.getMaxDamage()));
    }

    /** Forge's IForgeBlock.getBlockPathType: lava and fire are known to be dangerous, everything else is left to the game. */
    public static @Nullable PathType defaultPathType(BlockState state) {
        if (state.getBlock() == net.minecraft.world.level.block.Blocks.LAVA) return PathType.LAVA;
        if (state.getBlock() == net.minecraft.world.level.block.Blocks.FIRE) return FIRE;
        return null;
    }

    /** The path type of a burning block: DAMAGE_FIRE until 1.21.10, FIRE on 26.4. */
    private static final PathType FIRE = fire();

    private static PathType fire() {
        for (String name : new String[] {"DAMAGE_FIRE", "FIRE"}) {
            try {
                return PathType.valueOf(name);
            } catch (IllegalArgumentException e) {
                // the other name
            }
        }
        throw new IllegalStateException("no fire path type");
    }

    /**
     * Forge's damageItem, asked where Forge asked it: on the server, for a damageable stack of a holder that is not in
     * creative mode, before the damage is applied. Returns what is left to apply.
     */
    public static int damageItem(ItemStack stack, int amount, LivingEntity holder, Consumer<LivingEntity> onBroken) {
        if (stack.isEmpty() || !overrides(stack.getItem(), "damageItem", ItemStack.class, int.class, LivingEntity.class, Consumer.class)) return amount;
        if (!(holder.level() instanceof net.minecraft.server.level.ServerLevel)) return amount;
        if (holder instanceof Player p && p.hasInfiniteMaterials()) return amount;
        if (!stack.isDamageableItem()) return amount;
        return item(stack.getItem()).damageItem(stack, amount, holder, onBroken);
    }

    /** Forge's IForgeItem.canContinueUsing. */
    public static boolean defaultCanContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack == newStack || !oldStack.isEmpty() && !newStack.isEmpty() && ItemStack.isSameItem(newStack, oldStack);
    }

    /** Forge's ForgeHooks.canContinueUsing. */
    public static boolean canContinueUsing(ItemStack from, ItemStack to) {
        if (!from.isEmpty() && !to.isEmpty()) return item(from.getItem()).canContinueUsing(from, to);
        return false;
    }
}
