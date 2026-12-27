package dev.universalcraft.shim;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The 26.4 copy of C32AdvancementListener. 26.4's listener is no longer told what changed, only that something did
 * (onAdvancementsUpdated, also called once when it is set), and reads the client's tree and progress itself. The
 * default here does that for the old callbacks: it remembers per listener which nodes and which progress objects it
 * has passed on, and on every update passes on the roots and tasks that went (onRemove...), those that came
 * (onAdd..., roots before tasks) and every progress object that is new (the client replaces them, never changes them).
 * Nodes are compared by identity, so after the server resets the advancements (the game calls onAdvancementsCleared,
 * which the mod implements) the new ones are added again. Ids are recorded as in the 1.21.10 copy.
 */
public interface C32AdvancementListener extends ClientAdvancements.Listener {
    void onUpdateAdvancementProgress(Advancement advancement, AdvancementProgress progress);

    void onSelectedTabChanged(@Nullable Advancement advancement);

    void onAddAdvancementRoot(Advancement advancement);

    void onRemoveAdvancementRoot(Advancement advancement);

    void onAddAdvancementTask(Advancement advancement);

    void onRemoveAdvancementTask(Advancement advancement);

    @Override
    default void onSelectedTabChanged(@Nullable AdvancementHolder tab) {
        onSelectedTabChanged(tab == null ? (Advancement) null : C32Advancements.remember(tab));
    }

    @Override
    default void onAdvancementsUpdated() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        ClientAdvancements client = connection.getAdvancements();
        Seen seen;
        synchronized (Seen.ALL) {
            seen = Seen.ALL.computeIfAbsent(this, k -> new Seen());
        }
        Set<AdvancementHolder> roots = Seen.identitySet(), tasks = Seen.identitySet();
        for (AdvancementNode n : client.tree().roots()) roots.add(n.holder());
        for (AdvancementNode n : client.tree().tasks()) tasks.add(n.holder());
        for (AdvancementHolder h : Seen.identitySet(seen.tasks)) {
            if (!tasks.contains(h)) {
                seen.tasks.remove(h);
                onRemoveAdvancementTask(h.value());
            }
        }
        for (AdvancementHolder h : Seen.identitySet(seen.roots)) {
            if (!roots.contains(h)) {
                seen.roots.remove(h);
                onRemoveAdvancementRoot(h.value());
            }
        }
        seen.progress.keySet().removeIf(h -> !roots.contains(h) && !tasks.contains(h));
        for (AdvancementHolder h : roots) {
            if (seen.roots.add(h)) onAddAdvancementRoot(C32Advancements.remember(h));
        }
        for (AdvancementHolder h : tasks) {
            if (seen.tasks.add(h)) onAddAdvancementTask(C32Advancements.remember(h));
        }
        for (Map.Entry<AdvancementHolder, AdvancementProgress> e : client.progress().entrySet()) {
            if (seen.progress.put(e.getKey(), e.getValue()) != e.getValue()) {
                onUpdateAdvancementProgress(C32Advancements.remember(e.getKey()), e.getValue());
            }
        }
    }

    /** What one listener has been told. */
    final class Seen {
        static final Map<Object, Seen> ALL = new WeakHashMap<>();
        final Set<AdvancementHolder> roots = identitySet(), tasks = identitySet();
        final Map<AdvancementHolder, AdvancementProgress> progress = new IdentityHashMap<>();

        static Set<AdvancementHolder> identitySet() {
            return Collections.newSetFromMap(new IdentityHashMap<>());
        }

        static Set<AdvancementHolder> identitySet(Set<AdvancementHolder> of) {
            Set<AdvancementHolder> copy = identitySet();
            copy.addAll(of);
            return copy;
        }
    }
}
