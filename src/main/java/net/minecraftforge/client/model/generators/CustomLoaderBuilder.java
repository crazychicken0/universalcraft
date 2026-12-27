package net.minecraftforge.client.model.generators;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.data.ExistingFileHelper;

/**
 * tinkers13: stand-in for Forge's data generation builder of custom model loaders (Mantle's FallbackModelBuilder,
 * NBTKeyModelBuilder and others extend it). It is made only through a ModelBuilder, which only data generation makes
 * (see ModelBuilder and tinkers13 NOTES.md). Its constructor and methods throw.
 */
public abstract class CustomLoaderBuilder<T extends ModelBuilder<T>> {
    protected CustomLoaderBuilder(ResourceLocation loaderId, T parent, ExistingFileHelper existingFileHelper) {
        throw new UnsupportedOperationException("UniversalCraft: CustomLoaderBuilder is part of Forge's data generation, which is not supported");
    }

    public JsonObject toJson(JsonObject json) {
        throw new UnsupportedOperationException("UniversalCraft: CustomLoaderBuilder.toJson is part of Forge's data generation, which is not supported");
    }
}
