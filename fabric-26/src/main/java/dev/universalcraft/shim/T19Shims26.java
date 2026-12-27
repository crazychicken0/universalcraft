package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;

import java.util.Optional;

/** tinkers19 (26.4 only). Rules: tinkers19-26.rules. */
public final class T19Shims26 {
    private T19Shims26() {
    }

    /** SimpleWeightedRandomList.getRandomValue: the entry picked by weight, empty for an empty list. */
    public static <E> Optional<E> randomValue(WeightedList<E> list, RandomSource random) {
        return list.getRandom(random);
    }

    /**
     * SimpleWeightedRandomList.wrappedCodecAllowingEmpty: the old data format, a list of {"data": x, "weight": n}
     * (1.20.1's codec is the element codec's listOf).
     */
    public static <E> Codec<WeightedList<E>> wrappedCodecAllowingEmpty(Codec<E> element) {
        return Weighted.codec(element).listOf().xmap(WeightedList::of, WeightedList::unwrap);
    }

    /** SimpleWeightedRandomList.wrappedCodec: the same format, but an empty list is an error. */
    public static <E> Codec<WeightedList<E>> wrappedCodec(Codec<E> element) {
        return wrappedCodecAllowingEmpty(element).validate(list -> list.isEmpty()
                ? com.mojang.serialization.DataResult.error(() -> "Weighted list must not be empty")
                : com.mojang.serialization.DataResult.success(list));
    }
}