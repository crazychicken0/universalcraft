package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DispenserBlock.registerBehavior on 26.4 (call rule in tinkers11-26.rules): the old code map item -> behaviour, read
 * first by the dispenser (forge.mixin11.T11DispenserMixin) as the old dispenser did. See tinkers11's DESIGN.md.
 */
public final class T11Dispense26 {
    private static final Map<Item, List<DispenseBehavior>> CODE = new ConcurrentHashMap<>();

    private T11Dispense26() { }

    public static void registerBehavior(ItemLike item, T11DispenseItemBehavior behavior) {
        CODE.put(item.asItem(), List.of(new Code(behavior)));
    }

    /**
     * screens33: the old DispenserBlock.DISPENSER_REGISTRY, to read: the code behaviour of an item, or the plain one
     * that drops it, as the old map answered. Behaviours the game gives items as data are not in it.
     */
    public static Map<Item, T11DispenseItemBehavior> registry() {
        return new java.util.AbstractMap<>() {
            private final T11DispenseItemBehavior drop = new T11DefaultDispense();

            @Override
            public T11DispenseItemBehavior get(Object item) {
                List<DispenseBehavior> code = CODE.get(item);
                return code == null ? drop : ((Code) code.get(0)).old();
            }

            @Override
            public T11DispenseItemBehavior put(Item item, T11DispenseItemBehavior behavior) {
                T11DispenseItemBehavior previous = get(item);
                CODE.put(item, List.of(new Code(behavior)));
                return previous;
            }

            @Override
            public java.util.Set<Entry<Item, T11DispenseItemBehavior>> entrySet() {
                var entries = new java.util.HashSet<Entry<Item, T11DispenseItemBehavior>>();
                CODE.forEach((item, code) -> entries.add(Map.entry(item, ((Code) code.get(0)).old())));
                return entries;
            }
        };
    }

    /** The code behaviour bound to the item, or null. */
    public static List<DispenseBehavior> behaviors(Item item) {
        return CODE.get(item);
    }

    /** An old behaviour as a 26.4 one: it already plays its own sound and animation, so this plays none. */
    public record Code(T11DispenseItemBehavior old) implements DispenseBehavior {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack dispensed) {
            return DispenseResult.success(old.dispense(source, dispensed));
        }

        @Override
        public void playSuccessSound(BlockSource source) { }

        @Override
        public void playFailureSound(BlockSource source) { }

        @Override
        public void playAnimation(BlockSource source, Direction direction) { }

        /** Never registered as a behaviour type, so never encoded; a unit codec of this behaviour. */
        @Override
        public MapCodec<Code> codec() {
            return MapCodec.unit(this);
        }
    }
}
