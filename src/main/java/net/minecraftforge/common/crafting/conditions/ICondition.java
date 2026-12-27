// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraftforge.common.crafting.CraftingHelper;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * Forge's data-loading condition. Recipes and advancements of converted mods carry their conditions to Fabric API's
 * resource conditions (see UniversalCraft's ForgeConditions), which test them while the data pack loads.
 */
public interface ICondition {
    /** Forge's check for the "forge:conditions" key, without tags. */
    static boolean shouldRegisterEntry(JsonElement json) {
        if (!(json instanceof JsonObject obj) || !obj.has("forge:conditions")) return true;
        return CraftingHelper.processConditions(obj, "forge:conditions", IContext.TAGS_INVALID);
    }

    ResourceLocation getID();

    boolean test(IContext context);

    interface IContext {
        IContext EMPTY = new IContext() {
            @Override
            public <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry) {
                return Map.of();
            }
        };

        IContext TAGS_INVALID = new IContext() {
            @Override
            public <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry) {
                throw new UnsupportedOperationException("Usage of tag-based conditions is not permitted in this context!");
            }
        };

        /** The tag's entries as loaded for the data being read, or none if there is no such tag. */
        default <T> Collection<Holder<T>> getTag(TagKey<T> key) {
            return getAllTags(key.registry()).getOrDefault(key.location(), Set.of());
        }

        <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry);
    }
}
