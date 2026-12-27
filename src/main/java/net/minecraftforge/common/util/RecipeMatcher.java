package net.minecraftforge.common.util;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/** Forge: whether every input can be given its own test among as many tests (shapeless recipes of mods' own types). */
public final class RecipeMatcher {
    private RecipeMatcher() {
    }

    /** For each input the index of the test it was given, or null if there is no way to match them all. */
    public static <T> int[] findMatches(List<T> inputs, List<? extends Predicate<T>> tests) {
        int n = inputs.size();
        if (n != tests.size()) return null;
        int[] takenBy = new int[n];
        Arrays.fill(takenBy, -1);
        for (int i = 0; i < n; i++) {
            if (!assign(i, inputs, tests, takenBy, new boolean[n])) return null;
        }
        int[] out = new int[n];
        for (int test = 0; test < n; test++) out[takenBy[test]] = test;
        return out;
    }

    private static <T> boolean assign(int input, List<T> inputs, List<? extends Predicate<T>> tests, int[] takenBy, boolean[] tried) {
        for (int test = 0; test < tests.size(); test++) {
            if (tried[test] || !tests.get(test).test(inputs.get(input))) continue;
            tried[test] = true;
            if (takenBy[test] < 0 || assign(takenBy[test], inputs, tests, takenBy, tried)) {
                takenBy[test] = input;
                return true;
            }
        }
        return false;
    }
}