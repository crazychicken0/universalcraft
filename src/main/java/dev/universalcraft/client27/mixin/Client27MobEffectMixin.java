package dev.universalcraft.client27.mixin;

import dev.universalcraft.client27.ClientEffects;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Consumer;

/**
 * Forge's MobEffect.initializeClient, which a Forge mod's effect overrides to hand over its client extensions
 * (IClientMobEffectExtensions). The game's own effects have none. It is asked once, when the client first wants them.
 */
@Mixin(MobEffect.class)
public abstract class Client27MobEffectMixin implements ClientEffects.Holder {
    @Unique
    private Object universalcraft$client;
    @Unique
    private boolean universalcraft$asked;

    /** Forge's hook; effects override it. The argument is a Consumer of IClientMobEffectExtensions. */
    public void initializeClient(Consumer<?> consumer) {
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object universalcraft$clientExtensions() {
        if (!universalcraft$asked) {
            universalcraft$asked = true;
            Object[] given = new Object[1];
            initializeClient((Consumer) e -> given[0] = e);
            universalcraft$client = given[0];
        }
        return universalcraft$client;
    }
}
