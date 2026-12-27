package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.tags.TagEntry;

import java.util.List;

/** Forge 1.20.1's TagFile (class_7475), which also has the "remove" list. Members have intermediary names. */
public record T20TagFile(List<TagEntry> comp_811, boolean comp_812, List<TagEntry> remove) {
    /** CODEC */
    public static final Codec<T20TagFile> field_39269 = RecordCodecBuilder.create(instance -> instance.group(
            TagEntry.CODEC.listOf().fieldOf("values").forGetter(T20TagFile::comp_811),
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(T20TagFile::comp_812),
            TagEntry.CODEC.listOf().optionalFieldOf("remove", List.of()).forGetter(T20TagFile::remove)
    ).apply(instance, T20TagFile::new));

    public T20TagFile(List<TagEntry> entries, boolean replace) {
        this(entries, replace, List.of());
    }

}
