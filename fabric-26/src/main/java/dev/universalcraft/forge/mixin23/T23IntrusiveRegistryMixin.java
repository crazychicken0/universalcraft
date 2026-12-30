package dev.universalcraft.forge.mixin23;

import dev.universalcraft.forge.IntrusiveRegistryAccess;
import net.minecraft.core.MappedRegistry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Map;

/** Lets Forge's compatibility registry discard holders for rejected, already-constructed vanilla replacements. */
@Mixin(MappedRegistry.class)
public abstract class T23IntrusiveRegistryMixin implements IntrusiveRegistryAccess {
    @Shadow @Nullable
    private Map<?, ?> unregisteredIntrusiveHolders;

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void universalcraft$discardIntrusiveHolder(Object value) {
        if (unregisteredIntrusiveHolders != null) ((Map) unregisteredIntrusiveHolders).remove(value);
    }
}
