package net.minecraftforge.common;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's named tool action; one instance per name, so actions compare by identity. */
public final class ToolAction {
    private static final Map<String, ToolAction> ACTIONS = new ConcurrentHashMap<>();

    private final String name;

    private ToolAction(String name) {
        this.name = name;
    }

    public static Collection<ToolAction> getActions() {
        return Collections.unmodifiableCollection(ACTIONS.values());
    }

    public static ToolAction get(String name) {
        return ACTIONS.computeIfAbsent(name, ToolAction::new);
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return "ToolAction[" + name + "]";
    }
}