package dev.universalcraft.forge.mixin20;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedSet;

/**
 * Forge's "remove" list in tag files. A tag one of whose files has it is read again, file by file in pack order, and
 * each removal is an entry marked by its source; building the tag takes those away from what came before.
 */
@Mixin(TagLoader.class)
public class T20TagLoaderMixin {
    @Shadow
    @Final
    private String directory;

    @Unique
    private static final String universalcraft$REMOVE = "\u0000remove ";

    @Inject(method = "load", at = @At("RETURN"))
    private void universalcraft$removals(ResourceManager resources, CallbackInfoReturnable<Map<ResourceLocation, List<TagLoader.EntryWithSource>>> cir) {
        FileToIdConverter files = FileToIdConverter.json(directory);
        for (Map.Entry<ResourceLocation, List<Resource>> stack : files.listMatchingResourceStacks(resources).entrySet()) {
            List<TagLoader.EntryWithSource> entries = new ArrayList<>();
            boolean removes = false;
            for (Resource resource : stack.getValue()) {
                try (Reader reader = resource.openAsReader()) {
                    JsonElement json = JsonParser.parseReader(reader);
                    TagFile file = TagFile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
                    if (file.replace()) entries.clear();
                    String source = resource.sourcePackId();
                    for (TagEntry entry : file.entries()) entries.add(new TagLoader.EntryWithSource(entry, source));
                    if (json instanceof JsonObject object && object.has("remove")) {
                        removes = true;
                        for (TagEntry entry : TagEntry.CODEC.listOf().parse(JsonOps.INSTANCE, object.get("remove")).getOrThrow()) {
                            entries.add(new TagLoader.EntryWithSource(entry, universalcraft$REMOVE + source));
                        }
                    }
                } catch (IOException | RuntimeException e) {
                    // The game has already logged a file it cannot read, and left it out
                }
            }
            if (removes) cir.getReturnValue().put(files.fileToId(stack.getKey()), entries);
        }
    }

    @Inject(method = "tryBuildTag", at = @At("HEAD"), cancellable = true)
    private <T> void universalcraft$build(TagEntry.Lookup<T> lookup, List<TagLoader.EntryWithSource> entries,
                                          CallbackInfoReturnable<Either<List<TagLoader.EntryWithSource>, List<T>>> cir) {
        if (entries.stream().noneMatch(e -> e.source().startsWith(universalcraft$REMOVE))) return;
        SequencedSet<T> values = new LinkedHashSet<>();
        List<TagLoader.EntryWithSource> missing = new ArrayList<>();
        for (TagLoader.EntryWithSource entry : entries) {
            if (entry.source().startsWith(universalcraft$REMOVE)) entry.entry().build(lookup, values::remove);
            else if (!entry.entry().build(lookup, values::add)) missing.add(entry);
        }
        cir.setReturnValue(missing.isEmpty() ? Either.right(List.copyOf(values)) : Either.left(missing));
    }
}
