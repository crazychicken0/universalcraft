package dev.universalcraft.legacy.rt;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Java 9-21 library members that Java 8 lacks, for converted mods. Port112 redirects a call to {@code Owner.name}
 * here when Java 8 lacks it and a method named {@code Owner_name} with the same parameters (receiver first for an
 * instance method) exists. Immutable collections reject nulls and changes, as the originals do; unlike them,
 * Set.of and Map.of keep insertion order, which code may not rely on anyway.
 */
public final class Jdk {
    private Jdk() { }

    // ---- List / Set / Map factories ----
    public static List List_of() { return Collections.emptyList(); }
    public static List List_of(Object a) { return list(a); }
    public static List List_of(Object a, Object b) { return list(a, b); }
    public static List List_of(Object a, Object b, Object c) { return list(a, b, c); }
    public static List List_of(Object a, Object b, Object c, Object d) { return list(a, b, c, d); }
    public static List List_of(Object a, Object b, Object c, Object d, Object e) { return list(a, b, c, d, e); }
    public static List List_of(Object[] all) { return list(all.clone()); }
    public static List List_copyOf(Collection c) { return list(c.toArray()); }
    public static Set Set_of() { return Collections.emptySet(); }
    public static Set Set_of(Object a) { return set(a); }
    public static Set Set_of(Object a, Object b) { return set(a, b); }
    public static Set Set_of(Object a, Object b, Object c) { return set(a, b, c); }
    public static Set Set_of(Object[] all) { return set(all.clone()); }
    public static Set Set_copyOf(Collection c) { return Collections.unmodifiableSet(new LinkedHashSet<Object>(Arrays.asList(nonNull(c.toArray())))); }
    public static Map Map_of() { return Collections.emptyMap(); }
    public static Map Map_of(Object k1, Object v1) { return map(k1, v1); }
    public static Map Map_of(Object k1, Object v1, Object k2, Object v2) { return map(k1, v1, k2, v2); }
    public static Map Map_of(Object k1, Object v1, Object k2, Object v2, Object k3, Object v3) { return map(k1, v1, k2, v2, k3, v3); }
    public static Map Map_copyOf(Map m) { return Collections.unmodifiableMap(new HashMap<>(m)); }

    // ---- String / CharSequence / StringBuilder ----
    public static boolean String_isBlank(String s) { return s.trim().isEmpty() && s.chars().allMatch(Character::isWhitespace); }
    public static String String_strip(String s) { return String_stripTrailing(String_stripLeading(s)); }
    public static String String_stripLeading(String s) {
        int i = 0;
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return s.substring(i);
    }
    public static String String_stripTrailing(String s) {
        int i = s.length();
        while (i > 0 && Character.isWhitespace(s.charAt(i - 1))) i--;
        return s.substring(0, i);
    }
    public static String String_repeat(String s, int n) {
        if (n < 0) throw new IllegalArgumentException("count is negative: " + n);
        StringBuilder b = new StringBuilder(s.length() * n);
        for (int i = 0; i < n; i++) b.append(s);
        return b.toString();
    }
    public static String String_formatted(String s, Object[] args) { return String.format(s, args); }
    public static Stream String_lines(String s) { return new java.io.BufferedReader(new java.io.StringReader(s)).lines(); }
    public static boolean CharSequence_isEmpty(CharSequence s) { return s.length() == 0; }
    public static boolean StringBuilder_isEmpty(StringBuilder s) { return s.length() == 0; }

    // ---- Optional / Stream / Objects ----
    public static boolean Optional_isEmpty(Optional o) { return !o.isPresent(); }
    public static Object Optional_orElseThrow(Optional o) {
        if (!o.isPresent()) throw new NoSuchElementException("No value present");
        return o.get();
    }
    public static List Stream_toList(Stream s) { return Collections.unmodifiableList(new ArrayList<>(Arrays.asList(s.toArray()))); }
    public static Object Objects_requireNonNullElse(Object a, Object b) { return a != null ? a : Objects.requireNonNull(b, "defaultObj"); }

    // ---- IO and buffers (Java 9 gave Buffer subclasses covariant returns) ----
    public static byte[] InputStream_readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        return out.toByteArray();
    }
    public static ByteBuffer ByteBuffer_flip(ByteBuffer b) { ((Buffer) b).flip(); return b; }
    public static ByteBuffer ByteBuffer_clear(ByteBuffer b) { ((Buffer) b).clear(); return b; }
    public static ByteBuffer ByteBuffer_rewind(ByteBuffer b) { ((Buffer) b).rewind(); return b; }
    public static ByteBuffer ByteBuffer_position(ByteBuffer b, int p) { ((Buffer) b).position(p); return b; }
    public static ByteBuffer ByteBuffer_limit(ByteBuffer b, int l) { ((Buffer) b).limit(l); return b; }
    public static FloatBuffer FloatBuffer_flip(FloatBuffer b) { ((Buffer) b).flip(); return b; }
    public static IntBuffer IntBuffer_flip(IntBuffer b) { ((Buffer) b).flip(); return b; }

    // ---- Math (Java 18 / 21) ----
    public static int Math_clamp(long v, int min, int max) {
        if (min > max) throw new IllegalArgumentException(min + " > " + max);
        return (int) Math.min(max, Math.max(v, min));
    }
    public static float Math_clamp(float v, float min, float max) {
        if (min > max) throw new IllegalArgumentException(min + " > " + max);
        return Math.min(max, Math.max(v, min));
    }
    public static double Math_clamp(double v, double min, double max) {
        if (min > max) throw new IllegalArgumentException(min + " > " + max);
        return Math.min(max, Math.max(v, min));
    }
    public static int Math_ceilDiv(int a, int b) { return -Math.floorDiv(-a, b); }

    private static Object[] nonNull(Object[] a) {
        for (Object o : a) Objects.requireNonNull(o);
        return a;
    }
    private static List list(Object... a) { return Collections.unmodifiableList(Arrays.asList(nonNull(a))); }
    private static Set set(Object... a) {
        Set<Object> s = new LinkedHashSet<>();
        for (Object o : nonNull(a)) if (!s.add(o)) throw new IllegalArgumentException("duplicate element: " + o);
        return Collections.unmodifiableSet(s);
    }
    private static Map map(Object... kv) {
        Map<Object, Object> m = new java.util.LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            if (m.put(Objects.requireNonNull(kv[i]), Objects.requireNonNull(kv[i + 1])) != null) throw new IllegalArgumentException("duplicate key: " + kv[i]);
        }
        return Collections.unmodifiableMap(m);
    }
}
