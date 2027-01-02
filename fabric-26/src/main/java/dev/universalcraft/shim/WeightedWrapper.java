package dev.universalcraft.shim;

import net.minecraft.util.RandomSource;

import java.util.List;
import java.util.Optional;

/** The old WeightedEntry.Wrapper, and the picking of one by weight, which 26.4 replaced with its own weighted lists. */
public record WeightedWrapper(Object data, int weight) {
    public static WeightedWrapper wrap(Object data, int weight) {
        return new WeightedWrapper(data, weight);
    }

    public static Optional<?> pick(RandomSource random, List<?> entries) {
        int total = 0;
        for (Object entry : entries) total += ((WeightedWrapper) entry).weight;
        if (total <= 0) return Optional.empty();
        int at = random.nextInt(total);
        for (Object entry : entries) {
            at -= ((WeightedWrapper) entry).weight;
            if (at < 0) return Optional.of(entry);
        }
        return Optional.empty();
    }
}