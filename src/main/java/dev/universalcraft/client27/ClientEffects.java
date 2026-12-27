package dev.universalcraft.client27;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's client mob effect extensions: what an effect gave MobEffect.initializeClient (added by
 * Client27MobEffectMixin), and the filters Forge's patches put on the HUD and inventory effect lists.
 */
public final class ClientEffects {
    private ClientEffects() { }

    /** Implemented by MobEffect through Client27MobEffectMixin. */
    public interface Holder {
        /** What the effect gave initializeClient, asked on the first call; null if it gave nothing. */
        Object universalcraft$clientExtensions();
    }

    public static IClientMobEffectExtensions extensions(MobEffect effect) {
        return effect instanceof Holder h && h.universalcraft$clientExtensions() instanceof IClientMobEffectExtensions e ? e : IClientMobEffectExtensions.DEFAULT;
    }

    // Lists of MobEffectInstance, untyped: generic signatures keep the 1.21.10 ids when ported to 26.4.

    /** Gui.renderEffects: Forge skipped effects that are not visible in the GUI before anything was counted or drawn. */
    public static List<Object> visibleInGui(List<?> effects) {
        List<Object> out = new ArrayList<>(effects.size());
        for (Object o : effects) if (o instanceof MobEffectInstance e && IClientMobEffectExtensions.of(e).isVisibleInGui(e)) out.add(e);
        return out;
    }

    /** The inventory list: Forge (ForgeHooksClient.shouldRenderEffect) left out effects not visible in the inventory. */
    public static List<Object> visibleInInventory(List<?> effects) {
        List<Object> out = new ArrayList<>(effects.size());
        for (Object o : effects) if (o instanceof MobEffectInstance e && IClientMobEffectExtensions.of(e).isVisibleInInventory(e)) out.add(e);
        return out;
    }
}
