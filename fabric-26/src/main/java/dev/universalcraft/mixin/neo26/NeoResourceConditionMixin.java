package dev.universalcraft.mixin.neo26;

import dev.universalcraft.shim.NeoResourceConditions;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.function.Predicate;

/** Routes Moonlight's NeoForge condition registration through Fabric's resource-condition API. */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.moonlight.api.platform.RegHelper", remap = false)
public abstract class NeoResourceConditionMixin {
    /** @author UniversalCraft */
    @Overwrite(remap = false)
    public static void registerSimpleRecipeCondition(Identifier id, Predicate<String> predicate) {
        NeoResourceConditions.registerSimple(id, predicate);
    }
}
