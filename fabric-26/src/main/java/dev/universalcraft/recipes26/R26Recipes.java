package dev.universalcraft.recipes26;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.recipes26.mixin.R26HolderAccess;
import dev.universalcraft.recipes26.mixin.R26RecipeManagerAccess;
import dev.universalcraft.recipes26.mixin.R26RecipeMapAccess;
import dev.universalcraft.recipes26.mixin.R26RegistryAccess;
import dev.universalcraft.shim.T15Serializers;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * recipes26 (26.4 only): recipes of old serializers ({@link dev.universalcraft.shim.OldRecipeSerializer}) are read once
 * item components are bound.
 *
 * <p>26.4 reads recipes as elements of the reloadable registry {@code minecraft:recipe}
 * (ReloadableServerRegistries.reload), then builds the data component initializers, then the RecipeManager (from that
 * registry), and only then, on the main thread, binds item components (ReloadableServerResources
 * .updateComponentsAndStaticRegistryTags), followed by RecipeManager.finalizeRecipeLoading (displays for the recipe book,
 * the property sets and stonecutter recipes sent to clients). An old serializer's fromJson makes ItemStacks, which needs
 * components ("Components not bound yet"), so it cannot run where the game reads recipe files. 1.20.1 and 1.21.10 read
 * recipes in RecipeManager's reload listener, where items were already complete.
 *
 * <p>So while the recipe registry is read (R26RecipeLoadMixin) an old serializer's codec gives a {@link Pending}
 * holding the file's id and JSON; at the end of updateComponentsAndStaticRegistryTags (R26ResourcesMixin: at server
 * start and on every /reload, always before finalizeRecipeLoading and before players are sent anything) each one is
 * read by the mod's fromJson, bound into its registry holder in place of the placeholder, and the RecipeManager's
 * recipe map is made again from the registry. After that the recipe is the mod's own object everywhere: the registry,
 * RecipeManager lookups, the recipe book and the synchronized property sets. A recipe whose fromJson fails is logged
 * and left out of the RecipeManager, as Forge 1.20.1 skipped it; its inert placeholder stays in the registry (26.4 would
 * have refused the whole data pack instead).
 */
public final class R26Recipes {
    private R26Recipes() { }

    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final ThreadLocal<Boolean> LOADING = new ThreadLocal<>();

    /** Whether a recipe file is being read by the registry loader on this thread (R26RecipeLoadMixin). */
    public static void loading(boolean on) {
        if (on) LOADING.set(Boolean.TRUE);
        else LOADING.remove();
    }

    /** Whether an old serializer must leave the recipe for later: item components are not bound while files are read. */
    public static boolean deferring() {
        return LOADING.get() != null;
    }

    /** The placeholder for a recipe file of an old serializer (the game's record of it). */
    public static Recipe<?> pending(RecipeSerializer<?> serializer, Identifier id, JsonObject json) {
        return new Pending(serializer, id, json);
    }

    private static final RecipeType<Recipe<?>> PENDING_TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return "universalcraft:pending_old_recipe";
        }
    };

    /**
     * A recipe file of an old serializer that is read once item components are bound. It lives only between the
     * registry load and updateComponentsAndStaticRegistryTags, or stays (inert, in the registry only) if reading failed.
     */
    public static final class Pending implements Recipe<RecipeInput> {
        final RecipeSerializer<?> serializer;
        final Identifier id;
        final JsonObject json;

        Pending(RecipeSerializer<?> serializer, Identifier id, JsonObject json) {
            this.serializer = serializer;
            this.id = id;
            this.json = json;
        }

        Recipe<?> read(RegistryOps<JsonElement> ops) {
            T15Serializers.reading(id);
            try {
                return serializer.codec().codec().parse(ops, json).getOrThrow();
            } finally {
                T15Serializers.reading(null);
            }
        }

        @Override public boolean matches(RecipeInput input, Level level) { return false; }
        @Override public ItemStack assemble(RecipeInput input) { throw unread(); }
        @Override public boolean isSpecial() { return true; }
        @Override public boolean showNotification() { return false; }
        @Override public String group() { return ""; }
        @Override @SuppressWarnings({"unchecked", "rawtypes"}) public RecipeSerializer getSerializer() { return serializer; }
        @Override @SuppressWarnings({"unchecked", "rawtypes"}) public RecipeType getType() { return PENDING_TYPE; }
        @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
        @Override public RecipeBookCategory recipeBookCategory() { throw unread(); }

        private IllegalStateException unread() {
            return new IllegalStateException("the old recipe " + id + " is read once item components are bound, or failed to read");
        }

        @Override
        public String toString() {
            return "R26Recipes.Pending[" + id + "]";
        }
    }

    /**
     * At the end of ReloadableServerResources.updateComponentsAndStaticRegistryTags: reads the pending recipes of the
     * registries just loaded, binds them into the registry, and remakes the RecipeManager's map. Main thread.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void resolve(HolderLookup.Provider registries, RecipeManager manager) {
        HolderLookup.RegistryLookup<Recipe<?>> lookup = registries.lookupOrThrow(Registries.RECIPE);
        List<Holder.Reference<Recipe<?>>> pending = lookup.listElements().filter(h -> h.value() instanceof Pending).toList();
        if (pending.isEmpty()) return;
        RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        Set<ResourceKey<Recipe<?>>> failed = new HashSet<>();
        for (Holder.Reference<Recipe<?>> h : pending) {
            Pending p = (Pending) h.value();
            Recipe<?> recipe;
            try {
                recipe = p.read(ops);
            } catch (RuntimeException e) {
                LOG.error("Parsing error loading recipe {}: {}", p.id, e.getMessage());
                failed.add(h.key());
                continue;
            }
            ((R26HolderAccess) h).universalcraft$bindValue(recipe);
            if (lookup instanceof MappedRegistry<?> reg) {
                R26RegistryAccess access = (R26RegistryAccess) reg;
                Map<Object, Object> byValue = access.universalcraft$byValue();
                byValue.remove(p);
                byValue.put(recipe, h);
                var toId = access.universalcraft$toId();
                if (toId.containsKey(p)) toId.put(recipe, toId.removeInt(p));
            }
        }
        // RecipeMap.create, leaving out the recipes that failed
        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> byType = ImmutableMultimap.builder();
        ImmutableMap.Builder<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = ImmutableMap.builder();
        List<RecipeHolder<?>> learnable = new ArrayList<>();
        lookup.listElements().forEach(h -> {
            if (failed.contains(h.key())) return;
            RecipeHolder<?> holder = new RecipeHolder(h.key(), h.value());
            byType.put(h.value().getType(), holder);
            byKey.put(h.key(), holder);
            if (!h.value().isSpecial()) learnable.add(holder);
        });
        R26RecipeManagerAccess m = (R26RecipeManagerAccess) manager;
        m.universalcraft$setRecipes(R26RecipeMapAccess.universalcraft$create(byType.build(), byKey.build()));
        m.universalcraft$setLearnableRecipes(List.copyOf(learnable));
        LOG.info("Read {} recipes of old serializers once item components were bound{}", pending.size() - failed.size(),
                failed.isEmpty() ? "" : " (" + failed.size() + " failed and were left out)");
    }
}
