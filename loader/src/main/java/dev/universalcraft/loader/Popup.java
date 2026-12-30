package dev.universalcraft.loader;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** What the start-up window says and what its answer means. No window and no files here. */
final class Popup {
    enum Choice { LOAD_ANYWAY, WITHOUT, QUIT }

    /** One raw mod of this start: its jar, every id it declares and the converter's verdict. */
    record Mod(String file, Set<String> ids, Verdict verdict) { }

    record Section(String title, List<String> lines) { }

    record Model(List<Section> sections, boolean canLoadAnyway, String report) {
        /** The window's text file: tab separated, read by {@link PopupWindow} in its own JVM. */
        List<String> lines() {
            List<String> out = new ArrayList<>();
            out.add("anyway\t" + canLoadAnyway);
            out.add("report\t" + report);
            for (Section s : sections) {
                out.add("mod\t" + s.title);
                s.lines.forEach(l -> out.add("line\t" + l));
            }
            return out;
        }

        static Model of(List<String> lines) {
            List<Section> sections = new ArrayList<>();
            boolean anyway = false;
            String report = "";
            for (String line : lines) {
                int tab = line.indexOf('\t');
                String key = tab < 0 ? line : line.substring(0, tab), value = tab < 0 ? "" : line.substring(tab + 1);
                switch (key) {
                    case "anyway" -> anyway = Boolean.parseBoolean(value);
                    case "report" -> report = value;
                    case "mod" -> sections.add(new Section(value, new ArrayList<>()));
                    case "line" -> sections.get(sections.size() - 1).lines.add(value);
                    default -> { }
                }
            }
            return new Model(sections, anyway, report);
        }
    }

    private Popup() { }

    static Model model(List<Mod> mods, List<ModJar> installed) {
        List<Section> sections = new ArrayList<>();
        boolean canLoadAny = false;
        String report = "";
        Set<String> possible = loaded(mods, Choice.LOAD_ANYWAY);
        for (Mod m : mods) {
            Verdict v = m.verdict;
            boolean dragged = v.canLoad && !possible.contains(m.file);
            if (!v.report.isEmpty()) report = v.report;
            if (!v.troubled() && !dragged) continue;
            canLoadAny |= v.troubled() && possible.contains(m.file);
            List<String> lines = new ArrayList<>();
            if (v.failed) lines.add("UniversalCraft could not convert this mod. See the full report.");
            else if (v.problems > 0) lines.add(v.problems + " known problem" + (v.problems == 1 ? "" : "s") + ". The mod may crash the game or work only partly.");
            for (String id : v.missing) lines.add(missing(id, installed));
            for (Verdict.Range r : v.ranges.values()) {
                lines.add("Needs the mod '" + r.id() + "' in a version of " + r.needed() + ", but version " + r.found() + " is installed.");
            }
            if (!v.canLoad) lines.add("This mod cannot be loaded anyway. It will be left out.");
            if (dragged) lines.add("It needs a mod that cannot be loaded, so it is left out too.");
            if (v.canLoad && !dragged && !v.leftOut.isEmpty()) lines.add("Parts left out so the game can start: " + String.join(", ", v.leftOut));
            if (v.canLoad && !dragged && !v.optional.isEmpty()) lines.add("Parts made optional: " + String.join(", ", v.optional));
            if (v.canLoad && !dragged && !v.atRun.isEmpty()) lines.add("Mixins that did not work the last time the game ran: " + String.join(", ", v.atRun));
            for (String w : v.warnings) lines.add(w);
            String title = v.name.isEmpty() ? m.file : v.name + " (" + m.file + ")";
            sections.add(new Section(title, lines));
        }
        return new Model(sections, canLoadAny, report);
    }

    private static String missing(String id, List<ModJar> installed) {
        for (ModJar j : installed) {
            if (j.ids().contains(id)) return "Needs the mod '" + id + "'. " + j.file() + " is installed, but it is built for " + j.builtFor() + ".";
        }
        return "Needs the mod '" + id + "', which is not installed.";
    }

    /** The files to load for a choice. A mod that needs a mod left out is left out too. */
    static Set<String> loaded(List<Mod> mods, Choice choice) {
        Set<String> out = new LinkedHashSet<>();
        if (choice == Choice.QUIT) return out;
        for (Mod m : mods) {
            if (m.verdict.canLoad && (!m.verdict.troubled() || choice == Choice.LOAD_ANYWAY)) out.add(m.file);
        }
        for (boolean changed = true; changed; ) {
            changed = false;
            Set<String> gone = new LinkedHashSet<>(), here = new LinkedHashSet<>();
            for (Mod m : mods) (out.contains(m.file) ? here : gone).addAll(m.ids);
            gone.removeAll(here);
            for (Mod m : mods) {
                if (out.contains(m.file) && m.verdict.requires.stream().anyMatch(gone::contains)) {
                    out.remove(m.file);
                    changed = true;
                }
            }
        }
        return out;
    }

    /** The remembered answer for exactly these mods and findings, or null. */
    static Choice remembered(String stored, String key) {
        String[] f = stored.strip().split("\t");
        if (f.length != 2 || !f[0].equals(key)) return null;
        for (Choice c : Choice.values()) if (c != Choice.QUIT && c.name().equals(f[1])) return c;
        return null;
    }

    /** The window's exit code: 10 load anyway, 11 without, 12 quit; 20 and 21 also remember. */
    static Choice choice(int exit) {
        return switch (exit) {
            case 10, 20 -> Choice.LOAD_ANYWAY;
            case 11, 21 -> Choice.WITHOUT;
            case 12 -> Choice.QUIT;
            default -> null;
        };
    }

    static boolean remember(int exit) {
        return exit == 20 || exit == 21;
    }
}
