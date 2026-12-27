package dev.universalcraft.shim;

import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import net.minecraft.world.level.ItemLike;

/**
 * ComposterBlock.COMPOSTABLES, gone since 26.1 (the chance is an item component now): a map that makes what is put in
 * it compostable. It holds only what mods put, not the game's own items.
 */
public final class C27Compost {
    private static final Object2FloatOpenHashMap<Object> MAP = new Object2FloatOpenHashMap<>() {
        @Override
        public float put(Object item, float chance) {
            if (item instanceof ItemLike like) {
                try {
                    T6Compost.add(chance, like);
                } catch (IllegalArgumentException e) {
                    org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn(e.getMessage());
                }
            }
            return super.put(item, chance);
        }
    };

    private C27Compost() {
    }

    public static it.unimi.dsi.fastutil.objects.Object2FloatMap<Object> compostables() {
        return MAP;
    }
}