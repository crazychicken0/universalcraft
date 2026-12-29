package dev.universalcraft.shim;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerAdvancementManager;

/** Advancement lookup as mods before 1.20.2 expected it. */
public final class T14Advancements {
    private T14Advancements() { }

    public static Advancement get(ServerAdvancementManager manager, Identifier id) {
        AdvancementHolder holder = manager.get(id);
        return holder == null ? null : holder.value();
    }
}
