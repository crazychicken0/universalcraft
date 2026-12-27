package dev.universalcraft.legacy.mc;

import net.minecraft.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** UniversalCraft's log on 1.12.2. */
public final class UniversalCraftLog {
    public static final Logger LOG = LogManager.getLogger("UniversalCraft");
    static int registered;

    private UniversalCraftLog() { }

    static void registered(String kind, Identifier id, int raw) {
        registered++;
        LOG.info("Registered {} {} with numeric id {}", kind, id, raw);
    }

    public static int registeredCount() {
        return registered;
    }
}