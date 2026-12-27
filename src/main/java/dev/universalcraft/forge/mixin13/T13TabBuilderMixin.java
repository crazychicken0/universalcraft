package dev.universalcraft.forge.mixin13;

import dev.universalcraft.forge.T13CreativeTabs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * tinkers13: Forge's CreativeModeTab.Builder.withTabsBefore / withTabsAfter (by id or by key). As in Forge each call
 * replaces the earlier list; the built tab's constraints go to T13CreativeTabs, which orders the tabs as Forge did.
 */
@Mixin(CreativeModeTab.Builder.class)
abstract class T13TabBuilderMixin {
    @Unique
    private List<ResourceLocation> universalcraft$before = List.of(), universalcraft$after = List.of();

    public CreativeModeTab.Builder withTabsBefore(ResourceLocation... tabs) {
        universalcraft$before = List.of(tabs);
        return (CreativeModeTab.Builder) (Object) this;
    }

    public CreativeModeTab.Builder withTabsAfter(ResourceLocation... tabs) {
        universalcraft$after = List.of(tabs);
        return (CreativeModeTab.Builder) (Object) this;
    }

    @SafeVarargs
    public final CreativeModeTab.Builder withTabsBefore(ResourceKey<CreativeModeTab>... tabs) {
        universalcraft$before = universalcraft$ids(tabs);
        return (CreativeModeTab.Builder) (Object) this;
    }

    @SafeVarargs
    public final CreativeModeTab.Builder withTabsAfter(ResourceKey<CreativeModeTab>... tabs) {
        universalcraft$after = universalcraft$ids(tabs);
        return (CreativeModeTab.Builder) (Object) this;
    }

    @Unique
    private static boolean universalcraft$searchBarNoted;

    /** Forge's default search bar width. */
    public CreativeModeTab.Builder withSearchBar() {
        return withSearchBar(89);
    }

    /**
     * Forge's per-tab search bar. Not built yet (user's call, 2026-12-25: leave it out for now): the tab works and lists
     * its items, it just has no search box of its own. Logged once so the gap is visible, never silent.
     */
    public CreativeModeTab.Builder withSearchBar(int width) {
        if (!universalcraft$searchBarNoted) {
            universalcraft$searchBarNoted = true;
            org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn(
                    "A mod asked for a creative tab search bar (Forge withSearchBar); that is not built yet, so the tab has none");
        }
        return (CreativeModeTab.Builder) (Object) this;
    }

    @Unique
    private static List<ResourceLocation> universalcraft$ids(ResourceKey<CreativeModeTab>[] tabs) {
        List<ResourceLocation> out = new ArrayList<>();
        for (ResourceKey<CreativeModeTab> k : tabs) out.add(k.location());
        return List.copyOf(out);
    }

    @Inject(method = "build", at = @At("RETURN"))
    private void universalcraft$recordOrder(CallbackInfoReturnable<CreativeModeTab> cir) {
        T13CreativeTabs.record(cir.getReturnValue(), universalcraft$before, universalcraft$after);
    }
}
