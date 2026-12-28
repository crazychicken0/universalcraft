package dev.universalcraft.shim;

import com.google.common.collect.MapMaker;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The ids of the advancements the client has handed to an old mod's advancement listener (C32AdvancementListener).
 * Since 1.20.2 an advancement no longer knows its id; T14Advancements.id finds a server's advancements by going
 * through the server, but the client's are other objects (read from the network), so it asks here first.
 * Ported to 26.4 as it is.
 * The ids are kept by object: an Advancement is a record, and two recipe advancements as a client receives them (no
 * display, no criteria) can be equal.
 */
public final class C32Advancements {
    // weak keys are compared by identity; the map is safe to use from any thread
    private static final Map<Advancement, ResourceLocation> IDS = new MapMaker().weakKeys().makeMap();

    private C32Advancements() { }

    public static Advancement remember(AdvancementHolder holder) {
        IDS.put(holder.value(), holder.id());
        return holder.value();
    }

    @Nullable
    public static ResourceLocation id(Advancement advancement) {
        return IDS.get(advancement);
    }
}
