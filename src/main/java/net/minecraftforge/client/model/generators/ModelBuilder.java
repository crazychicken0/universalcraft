package net.minecraftforge.client.model.generators;

import com.google.gson.JsonObject;

/**
 * tinkers13: stand-in for Forge's data generation model builder. Forge's ModelProvider makes them, and only data
 * generation (GatherDataEvent) runs model providers; no code of Mantle or Tinkers' Construct that a game runs reaches
 * one (see tinkers13 NOTES.md). Nothing can make one here, and its methods throw.
 */
public abstract class ModelBuilder<T extends ModelBuilder<T>> {
    private ModelBuilder() {
        throw new UnsupportedOperationException("UniversalCraft: ModelBuilder is part of Forge's data generation, which is not supported");
    }

    public JsonObject toJson() {
        throw new UnsupportedOperationException("UniversalCraft: ModelBuilder.toJson is part of Forge's data generation, which is not supported");
    }
}
