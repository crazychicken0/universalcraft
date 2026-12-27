package net.minecraftforge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A named moment at which a fluid makes a sound, such as filling a bucket. One instance per name. */
public final class SoundAction {
    private static final Map<String, SoundAction> ACTIONS = new ConcurrentHashMap<>();

    private final String name;

    private SoundAction(String name) {
        this.name = name;
    }

    public static SoundAction get(String name) {
        return ACTIONS.computeIfAbsent(name, SoundAction::new);
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return "SoundAction[" + name + "]";
    }
}
