package com.rndmodgames.futtoboru.engine.regen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RG-12 (D75, REGENS.md P4): "Export this world's archive". The men who retired in this career (source B of the pool,
 * every club alike: the player's, the AI clubs', free agents and pools) are written with their fame as an
 * {@code archive.json} (schema in {@code docs/DATA_MODEL.md} "Regen archives", read back by {@link RegenArchives}) into
 * a folder of the mod folder, so a later career may tick it on the New Game World step and draw regens from them.
 *
 * <p>Only source B goes out: the record (A) is in every install already, and an archive this career imported (C) is
 * someone else's file. A profile the loader would refuse (no label, country, peak or fewer than three shape
 * attributes) is left out; a value outside the schema's bounds is dropped (peak age) or clamped (traits, fame) so every
 * written profile loads. Nothing here draws a number: the same save writes the same file. Nothing in the save changes.
 */
public final class RegenArchiveExport {

    /** One export: the archive id (the folder name), the file written and how many men it holds. */
    public record Result(String id, File file, int men) {
    }

    private RegenArchiveExport() {
    }

    /** @return the source B profiles of the game that an archive can hold, in pool (retirement) order */
    public static List<RegenProfile> retirees(SaveGame g) {
        List<RegenProfile> out = new ArrayList<>();
        if (g == null || g.getRegenProfiles() == null) {
            return out;
        }
        for (RegenProfile r : g.getRegenProfiles()) {
            if (RegenProfile.CAREER.equals(r.getSource()) && exportable(r)) {
                out.add(r);
            }
        }
        return out;
    }

    /** @return true when the loader would take the profile (the required fields of the schema) */
    static boolean exportable(RegenProfile r) {
        int known = 0;
        for (Map.Entry<String, Double> e : r.getShape().entrySet()) {
            known += e.getValue() != null ? 1 : 0;
        }
        return r.getLabel() != null && !r.getLabel().isBlank() && r.getCountry() != null && !r.getCountry().isBlank()
                && r.getEra() != null && r.getEra() >= RegenArchives.ERA_MIN && r.getEra() <= RegenArchives.ERA_MAX
                && r.getPeakR() != null && known >= RegenArchives.MIN_SHAPE;
    }

    /**
     * @return the archive id for this world: {@code world-<club>-<season>-<seed>} in lower case (the player's club, the
     *         season of the game date, the last four digits of the seed), always a valid archive id
     */
    public static String archiveId(SaveGame g) {
        StringBuilder b = new StringBuilder("world");
        Club club = g != null ? g.getCurrentClub() : null;
        String name = club != null ? (club.getDataId() != null ? club.getDataId() : club.getName()) : null;
        String slug = slug(name);
        if (!slug.isEmpty()) {
            b.append('-').append(slug);
        }
        if (g != null && g.getGameDate() != null) {
            b.append('-').append(CommitteeManager.seasonOf(g, g.getGameDate()));
        }
        if (g != null && g.getSeed() != null) {
            b.append('-').append(String.format(Locale.ROOT, "%04d", Math.floorMod(g.getSeed(), 10000L)));
        }
        return b.toString();
    }

    /** @return the {@code archive.json} text of the game's retirees (format 1), titled {@code title} */
    public static String toJson(SaveGame g, String title, String source) {
        StringBuilder b = new StringBuilder(4096);
        b.append("{\n  \"format\": ").append(RegenArchives.FORMAT).append(",\n");
        b.append("  \"title\": ").append(quote(title)).append(",\n");
        b.append("  \"source\": ").append(quote(source)).append(",\n");
        b.append("  \"profiles\": [");
        Set<String> used = new HashSet<>();
        boolean first = true;
        for (RegenProfile r : retirees(g)) {
            b.append(first ? "\n" : ",\n");
            first = false;
            profile(b, r, uniqueId(r, used));
        }
        b.append(first ? "]\n}\n" : "\n  ]\n}\n");
        return b.toString();
    }

    /**
     * Writes the game's archive to {@code <mods>/<id>/archive.json} (an export of the same world again replaces it).
     *
     * @return the result, or null when there is no mod folder, no one to export or the file cannot be written
     */
    public static Result export(SaveGame g, File mods, String title, String source) {
        int men = retirees(g).size();
        if (mods == null || men == 0) {
            return null;
        }
        String id = archiveId(g);
        File dir = new File(mods, id);
        File file = new File(dir, RegenArchives.FILE);
        try {
            Files.createDirectories(dir.toPath());
            Files.write(file.toPath(), toJson(g, title, source).getBytes(StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            Log.warn(Log.DATA_LOADING, "regen archive " + id + " not written: " + e.getMessage());
            return null;
        }
        Log.info(Log.DATA_LOADING, "regen archive " + id + " written: " + men + " men");
        return new Result(id, file, men);
    }

    // ---------------------------------------------------------------------------------------------- writing

    private static void profile(StringBuilder b, RegenProfile r, String id) {
        b.append("    {\"id\": ").append(quote(id));
        b.append(", \"label\": ").append(quote(r.getLabel()));
        b.append(", \"era\": ").append(r.getEra());
        b.append(", \"country\": ").append(quote(r.getCountry()));
        if (r.getBirthArea() != null && !r.getBirthArea().isBlank()) {
            b.append(", \"birthArea\": ").append(quote(r.getBirthArea()));
        }
        if (r.getPosition() != null && RegenArchives.position(r.getPosition()) != null) {
            b.append(", \"position\": ").append(quote(r.getPosition()));
        }
        if (!r.getRoles().isEmpty()) {
            b.append(", \"roles\": [");
            boolean firstRole = true;
            for (String role : r.getRoles()) {
                if (role != null && !role.isBlank()) {
                    b.append(firstRole ? "" : ", ").append(quote(role));
                    firstRole = false;
                }
            }
            b.append(']');
        }
        b.append(", \"shape\": {");
        boolean firstShape = true;
        for (Map.Entry<String, Double> e : r.getShape().entrySet()) {
            if (e.getValue() != null) {
                double v = Math.max(-RegenArchives.SHAPE_LIMIT, Math.min(RegenArchives.SHAPE_LIMIT, e.getValue()));
                b.append(firstShape ? "" : ", ").append(quote(e.getKey())).append(": ").append(number(v, 1));
                firstShape = false;
            }
        }
        b.append('}');
        b.append(", \"peakR\": ").append(number(Math.max(0, Math.min(1, r.getPeakR())), 3));
        if (r.getPeakAge() != null && r.getPeakAge() >= 15 && r.getPeakAge() <= 45) {
            b.append(", \"peakAge\": ").append(r.getPeakAge());
        }
        if (r.getArc() != null) {
            b.append(", \"arc\": ").append(quote(r.getArc()));
        }
        if (r.getTemperament() != null) {
            b.append(", \"temperament\": ").append(number(clamp100(r.getTemperament()), 1));
        }
        if (r.getConstitution() != null) {
            b.append(", \"constitution\": ").append(number(clamp100(r.getConstitution()), 1));
        }
        if (r.getFame() != null) {
            b.append(", \"fame\": ").append((int) clamp100(r.getFame()));
        }
        if (r.getPersonDataId() != null && !r.getPersonDataId().isBlank()) {
            b.append(", \"dataId\": ").append(quote(r.getPersonDataId())); // a sourced man shares his cooldown
        }
        b.append('}');
    }

    /** the profile id in the file: the pool id less its {@code B:}, as a lower-case id, unique in the file */
    static String uniqueId(RegenProfile r, Set<String> used) {
        String key = r.getId() != null && r.getId().startsWith(RegenProfile.CAREER + ":")
                ? r.getId().substring(2) : r.getId();
        String base = slug(key);
        if (base.isEmpty()) {
            base = "man";
        }
        String id = base;
        for (int n = 2; !used.add(id); n++) {
            id = base + "-" + n;
        }
        return id;
    }

    /** lower case, every character outside {@code [a-z0-9_.-]} a dash, starting with a letter or digit */
    static String slug(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '.' || c == '-';
            char out = ok ? c : '-';
            if (b.length() == 0 && !Character.isLetterOrDigit(out)) {
                continue;
            }
            if (out == '-' && b.length() > 0 && b.charAt(b.length() - 1) == '-') {
                continue;
            }
            b.append(out);
        }
        while (b.length() > 0 && b.charAt(b.length() - 1) == '-') {
            b.setLength(b.length() - 1);
        }
        return b.toString();
    }

    private static double clamp100(double v) {
        return Math.max(0, Math.min(100, v));
    }

    private static String number(double v, int decimals) {
        double scale = Math.pow(10, decimals);
        double rounded = Math.round(v * scale) / scale;
        if (rounded == Math.rint(rounded)) {
            return Long.toString((long) rounded);
        }
        return String.format(Locale.ROOT, "%." + decimals + "f", rounded).replaceAll("0+$", "");
    }

    static String quote(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder b = new StringBuilder(s.length() + 2).append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
            case '"' -> b.append("\\\"");
            case '\\' -> b.append("\\\\");
            case '\n' -> b.append("\\n");
            case '\r' -> b.append("\\r");
            case '\t' -> b.append("\\t");
            default -> {
                if (c < 0x20) {
                    b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                } else {
                    b.append(c);
                }
            }
            }
        }
        return b.append('"').toString();
    }
}
