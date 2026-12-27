package dev.universalcraft.shim;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.DataInput;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.nbt.TagTypes;

/** The NBT methods of 1.20.1 to 1.21.4: a getter answers 0, "" or something empty when the value is absent or of another type. */
public final class WorldNbt {
    private WorldNbt() {}

    /** The number types 1 to 6 read as each other, as they always did. */
    private static NumericTag number(Tag tag) { return tag instanceof NumericTag n ? n : null; }

    public static byte getByte(CompoundTag t, String key) { NumericTag n = number(t.get(key)); return n == null ? 0 : n.byteValue(); }
    public static short getShort(CompoundTag t, String key) { NumericTag n = number(t.get(key)); return n == null ? 0 : n.shortValue(); }
    public static int getInt(CompoundTag t, String key) { NumericTag n = number(t.get(key)); return n == null ? 0 : n.intValue(); }
    public static long getLong(CompoundTag t, String key) { NumericTag n = number(t.get(key)); return n == null ? 0 : n.longValue(); }
    public static float getFloat(CompoundTag t, String key) { NumericTag n = number(t.get(key)); return n == null ? 0 : n.floatValue(); }
    public static double getDouble(CompoundTag t, String key) { NumericTag n = number(t.get(key)); return n == null ? 0 : n.doubleValue(); }
    public static boolean getBoolean(CompoundTag t, String key) { return getByte(t, key) != 0; }
    public static String getString(CompoundTag t, String key) { return t.get(key) instanceof StringTag s ? s.value() : ""; }
    public static byte[] getByteArray(CompoundTag t, String key) { return t.get(key) instanceof ByteArrayTag a ? a.getAsByteArray() : new byte[0]; }
    public static int[] getIntArray(CompoundTag t, String key) { return t.get(key) instanceof IntArrayTag a ? a.getAsIntArray() : new int[0]; }
    public static long[] getLongArray(CompoundTag t, String key) { return t.get(key) instanceof LongArrayTag a ? a.getAsLongArray() : new long[0]; }
    public static CompoundTag getCompound(CompoundTag t, String key) { return t.get(key) instanceof CompoundTag c ? c : new CompoundTag(); }

    public static ListTag getList(CompoundTag t, String key, int type) {
        if (!(t.get(key) instanceof ListTag list)) return new ListTag();
        return list.isEmpty() || elementType(list) == type ? list : new ListTag();
    }

    public static byte getTagType(CompoundTag t, String key) {
        Tag tag = t.get(key);
        return tag == null ? 0 : tag.getId();
    }

    public static boolean contains(CompoundTag t, String key, int type) {
        int found = getTagType(t, key);
        return found == type || type == 99 && found >= Tag.TAG_BYTE && found <= Tag.TAG_DOUBLE;
    }

    public static boolean hasUuid(CompoundTag t, String key) {
        return t.get(key) instanceof IntArrayTag a && a.getAsIntArray().length == 4;
    }

    public static UUID getUuid(CompoundTag t, String key) { return loadUuid(t.get(key)); }

    public static void putUuid(CompoundTag t, String key, UUID id) { t.put(key, createUuid(id)); }

    public static IntArrayTag createUuid(UUID id) { return new IntArrayTag(UUIDUtil.uuidToIntArray(id)); }

    public static UUID loadUuid(Tag tag) {
        if (tag.getType() != IntArrayTag.TYPE) {
            throw new IllegalArgumentException("Expected UUID-Tag to be of type " + IntArrayTag.TYPE.getName() + ", but found " + tag.getType().getName() + ".");
        }
        int[] parts = ((IntArrayTag) tag).getAsIntArray();
        if (parts.length != 4) throw new IllegalArgumentException("Expected UUID-Array to be of length 4, but found " + parts.length + ".");
        return UUIDUtil.uuidFromIntArray(parts);
    }

    public static void putByteList(CompoundTag t, String key, List<Byte> list) {
        byte[] a = new byte[list.size()];
        for (int i = 0; i < a.length; i++) { Byte b = list.get(i); a[i] = b == null ? 0 : b; }
        t.putByteArray(key, a);
    }

    public static void putIntList(CompoundTag t, String key, List<Integer> list) {
        int[] a = new int[list.size()];
        for (int i = 0; i < a.length; i++) { Integer b = list.get(i); a[i] = b == null ? 0 : b; }
        t.putIntArray(key, a);
    }

    public static void putLongList(CompoundTag t, String key, List<Long> list) {
        long[] a = new long[list.size()];
        for (int i = 0; i < a.length; i++) { Long b = list.get(i); a[i] = b == null ? 0 : b; }
        t.putLongArray(key, a);
    }

    // Lists

    /** The type of all elements, 0 for an empty list. A list of mixed types, new in 1.21.5, is saved as a list of compounds. */
    static byte elementType(ListTag list) {
        byte type = 0;
        for (Tag tag : list) {
            if (type == 0) type = tag.getId();
            else if (type != tag.getId()) return Tag.TAG_COMPOUND;
        }
        return type;
    }

    private static Tag at(ListTag list, int i) { return i >= 0 && i < list.size() ? list.get(i) : null; }

    public static byte getElementType(CollectionTag tag) {
        if (tag instanceof ListTag list) return elementType(list);
        return tag instanceof ByteArrayTag ? Tag.TAG_BYTE : tag instanceof IntArrayTag ? Tag.TAG_INT : Tag.TAG_LONG;
    }

    public static byte getListElementType(ListTag list) { return elementType(list); }
    public static CompoundTag getCompoundAt(ListTag l, int i) { return at(l, i) instanceof CompoundTag c ? c : new CompoundTag(); }
    public static ListTag getListAt(ListTag l, int i) { return at(l, i) instanceof ListTag c ? c : new ListTag(); }
    public static short getShortAt(ListTag l, int i) { return at(l, i) instanceof net.minecraft.nbt.ShortTag n ? n.shortValue() : 0; }
    public static int getIntAt(ListTag l, int i) { return at(l, i) instanceof net.minecraft.nbt.IntTag n ? n.intValue() : 0; }
    public static float getFloatAt(ListTag l, int i) { return at(l, i) instanceof net.minecraft.nbt.FloatTag n ? n.floatValue() : 0; }
    public static double getDoubleAt(ListTag l, int i) { return at(l, i) instanceof net.minecraft.nbt.DoubleTag n ? n.doubleValue() : 0; }
    public static int[] getIntArrayAt(ListTag l, int i) { return at(l, i) instanceof IntArrayTag a ? a.getAsIntArray() : new int[0]; }
    public static long[] getLongArrayAt(ListTag l, int i) { return at(l, i) instanceof LongArrayTag a ? a.getAsLongArray() : new long[0]; }

    public static String getStringAt(ListTag l, int i) {
        Tag tag = at(l, i);
        return tag == null ? "" : getAsString(tag);
    }

    public static ListTag newList(List<Tag> list, byte type) {
        ListTag tag = new ListTag();
        tag.addAll(list);
        return tag;
    }

    public static void addToCollection(CollectionTag l, int i, Tag tag) {
        if (!addTo(l, i, tag)) throw new UnsupportedOperationException("Trying to add tag of type " + tag.getId() + " to list of " + getElementType(l));
    }

    public static void addToList(ListTag l, int i, Tag tag) { addToCollection(l, i, tag); }

    public static Tag setInCollection(CollectionTag l, int i, Tag tag) {
        Tag old = l.get(i);
        if (l instanceof ListTag list && list.size() > 1 && tag.getId() != elementType(list) || !l.setTag(i, tag)) {
            throw new UnsupportedOperationException("Trying to add tag of type " + tag.getId() + " to list of " + getElementType(l));
        }
        return old;
    }

    public static Tag setInList(ListTag l, int i, Tag tag) { return setInCollection(l, i, tag); }

    private static boolean addTo(CollectionTag l, int i, Tag tag) {
        return (!(l instanceof ListTag list) || list.isEmpty() || elementType(list) == tag.getId()) && l.addTag(i, tag);
    }

    // Values

    public static String getAsString(Tag tag) { return tag instanceof StringTag s ? s.value() : tag.toString(); }
    public static String getStringValue(StringTag tag) { return tag.value(); }
    public static byte byteOf(NumericTag n) { return n.byteValue(); }
    public static short shortOf(NumericTag n) { return n.shortValue(); }
    public static int intOf(NumericTag n) { return n.intValue(); }
    public static long longOf(NumericTag n) { return n.longValue(); }
    public static float floatOf(NumericTag n) { return n.floatValue(); }
    public static double doubleOf(NumericTag n) { return n.doubleValue(); }
    public static Number numberOf(NumericTag n) { return n.box(); }

    public static CompoundTag newCompound(Map<String, Tag> tags) {
        CompoundTag tag = new CompoundTag();
        tags.forEach(tag::put);
        return tag;
    }

    // Helpers

    /** Before 1.20.5: {X, Y, Z}. */
    public static CompoundTag writeBlockPos(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", pos.getX());
        tag.putInt("Y", pos.getY());
        tag.putInt("Z", pos.getZ());
        return tag;
    }

    public static BlockPos readBlockPos(CompoundTag tag) { return new BlockPos(getInt(tag, "X"), getInt(tag, "Y"), getInt(tag, "Z")); }

    /** 1.20.5 to 1.21.4: an array of three. */
    public static Tag writeBlockPosArray(BlockPos pos) { return new IntArrayTag(new int[] {pos.getX(), pos.getY(), pos.getZ()}); }

    public static Optional<BlockPos> readBlockPosArray(CompoundTag tag, String key) {
        int[] a = getIntArray(tag, key);
        return a.length == 3 ? Optional.of(new BlockPos(a[0], a[1], a[2])) : Optional.empty();
    }

    public static GameProfile readGameProfile(CompoundTag tag) {
        UUID id = hasUuid(tag, "Id") ? getUuid(tag, "Id") : new UUID(0, 0);
        com.google.common.collect.Multimap<String, Property> all = com.google.common.collect.LinkedHashMultimap.create();
        CompoundTag properties = getCompound(tag, "Properties");
        for (String name : properties.keySet()) {
            ListTag list = getList(properties, name, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag one = getCompoundAt(list, i);
                String value = getString(one, "Value");
                all.put(name, contains(one, "Signature", Tag.TAG_STRING) ? new Property(name, value, getString(one, "Signature")) : new Property(name, value));
            }
        }
        return new GameProfile(id, getString(tag, "Name"), new PropertyMap(all));
    }

    public static CompoundTag writeGameProfile(CompoundTag tag, GameProfile profile) {
        if (!profile.name().isEmpty()) tag.putString("Name", profile.name());
        if (!profile.id().equals(new UUID(0, 0))) putUuid(tag, "Id", profile.id());
        if (!profile.properties().isEmpty()) {
            CompoundTag properties = new CompoundTag();
            for (String name : profile.properties().keySet()) {
                ListTag list = new ListTag();
                for (Property p : profile.properties().get(name)) {
                    CompoundTag one = new CompoundTag();
                    one.putString("Value", p.value());
                    if (p.signature() != null) one.putString("Signature", p.signature());
                    list.add(one);
                }
                properties.put(name, list);
            }
            tag.put("Properties", properties);
        }
        return tag;
    }

    public static CompoundTag parseTag(String text) throws CommandSyntaxException { return TagParser.parseCompoundFully(text); }
    public static TagParser<Tag> newParser(StringReader reader) { throw new UnsupportedOperationException("TagParser over a reader"); }
    public static CompoundTag readStruct(StringReader reader) throws CommandSyntaxException { return TagParser.parseCompoundAsArgument(reader); }

    // Files

    public static NbtAccounter newAccounter(long quota) { return new NbtAccounter(quota, 512); }
    public static NbtAccounter unlimited() { return NbtAccounter.unlimitedHeap(); }
    public static CompoundTag readCompressedStream(InputStream in) throws IOException { return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()); }
    public static CompoundTag readCompressedFile(File file) throws IOException { return NbtIo.readCompressed(file.toPath(), NbtAccounter.unlimitedHeap()); }
    public static void writeCompressedFile(CompoundTag tag, File file) throws IOException { NbtIo.writeCompressed(tag, file.toPath()); }
    public static CompoundTag readFile(File file) throws IOException { return NbtIo.read(file.toPath()); }
    public static void writeFile(CompoundTag tag, File file) throws IOException { NbtIo.write(tag, file.toPath()); }
}
