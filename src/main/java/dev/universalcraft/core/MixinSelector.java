package dev.universalcraft.core;

import org.objectweb.asm.Type;

/**
 * A member selector as written in mixin annotations, for example {@code Lnet/a/B;name*(I)V}. Parsed the way Mixin's own
 * MemberInfo does it. Any part may be null, meaning "not specified".
 *
 * @param min  fewest matches the author demands (Mixin fails below it)
 * @param max  most matches used, or -1 when no quantifier was written: one for methods, all for instructions
 * @param tail everything after "->", unparsed
 */
record MixinSelector(String owner, String name, String desc, int min, int max, String tail) {
    static MixinSelector of(String owner, String name, String desc) {
        return new MixinSelector(owner, name, desc, 0, -1, null);
    }

    /** Selectors resolved by code or by pattern rather than by name. */
    static boolean dynamic(String s) {
        return s.startsWith("@") || s.startsWith("/");
    }

    static MixinSelector parse(String input) {
        String s = input.replaceAll("\\s", ""), tail = null, desc = null, owner = null;
        int arrow = s.indexOf("->");
        if (arrow >= 0) {
            tail = s.substring(arrow + 2);
            s = s.substring(0, arrow);
        }
        int paren = s.indexOf('('), colon = s.indexOf(':');
        if (paren >= 0) {
            desc = s.substring(paren);
            s = s.substring(0, paren);
        } else if (colon >= 0) {
            desc = s.substring(colon + 1);
            s = s.substring(0, colon);
        }
        int dot = s.lastIndexOf('.'), semi = s.indexOf(';');
        if (dot >= 0) {
            owner = s.substring(0, dot).replace('.', '/');
            s = s.substring(dot + 1);
            // Mixin rejects "Lfoo/Bar;.name", but tolerating it here does no harm: the owner simply matches nothing.
        } else if (semi >= 0 && s.startsWith("L")) {
            owner = s.substring(1, semi).replace('.', '/');
            s = s.substring(semi + 1);
        }
        if (owner == null && s.indexOf('/') >= 0) {
            owner = s;
            s = "";
        }
        int min = 0, max = -1, brace = s.indexOf('{');
        if (s.endsWith("*")) {
            max = Integer.MAX_VALUE;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("+")) {
            min = 1;
            max = Integer.MAX_VALUE;
            s = s.substring(0, s.length() - 1);
        } else if (brace >= 0 && s.endsWith("}")) {
            String[] range = s.substring(brace + 1, s.length() - 1).split(",", -1);
            s = s.substring(0, brace);
            try {
                min = range[0].isEmpty() ? 0 : Integer.parseInt(range[0]);
                max = range.length == 1 ? min : range[1].isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(range[1]);
            } catch (NumberFormatException e) {
                max = 0; // Mixin rejects malformed quantifiers
            }
        }
        return new MixinSelector(owner, s.isEmpty() ? null : s, desc, min, max, tail);
    }

    boolean matches(String o, String n, String d) {
        return (owner == null || o == null || owner.equals(o)) && (name == null || name.equals(n)) && (desc == null || desc.equals(d));
    }

    boolean isField() {
        return desc != null && !desc.startsWith("(");
    }

    /** What NEW compares with: the constructed class, from "Lfoo;", "foo", "(args)Lfoo;" or "Lfoo;name". */
    String newType() {
        if (desc != null && desc.startsWith("(")) {
            Type t = Type.getReturnType(desc);
            return t.getSort() == Type.OBJECT ? t.getInternalName() : t.getDescriptor();
        }
        return owner != null ? owner : name;
    }

    MixinSelector with(String newOwner, String newName, String newDesc) {
        return new MixinSelector(newOwner, newName, newDesc, min, max, tail);
    }

    @Override
    public String toString() {
        String quantifier = max == -1 ? "" : max == Integer.MAX_VALUE ? min == 0 ? "*" : min == 1 ? "+" : "{" + min + ",}"
                : min == max ? "{" + min + "}" : "{" + min + "," + max + "}";
        return (owner == null ? "" : "L" + owner + ";") + (name == null ? "" : name) + quantifier
                + (desc == null ? "" : isField() ? ":" + desc : desc) + (tail == null ? "" : "->" + tail);
    }
}
