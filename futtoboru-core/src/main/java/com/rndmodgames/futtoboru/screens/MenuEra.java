package com.rndmodgames.futtoboru.screens;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.save.SaveSummary;

/**
 * MENU-ERA (D31): the era look of the main menu and the splash: the ground picture and the caption under the
 * wordmark follow the Continue save's season (from its header, no save loaded), else the newest start season.
 * The looks are dated data, {@code art/menu/looks.json}: a look holds from its date until the next look starts.
 */
public final class MenuEra {

    /** one era's look: the {@code art/grounds} picture id and the language key of the caption */
    public record Look(LocalDate from, String ground, String caption, String tagline) {
    }

    /** UXP-25: the language key of the line under the caption that says what the game is, in the era's voice */
    public static final String BASE_TAGLINE = "uxp25_menu_tagline";

    private static final String PATH = "/art/menu/looks.json";

    private static List<Look> looks;

    private MenuEra() {
    }

    /** the looks, earliest first (read once) */
    public static synchronized List<Look> looks() {
        if (looks == null) {
            looks = parse(read(PATH));
        }
        return looks;
    }

    /** the look for a Continue save: its season label ("1965-66"), else its game date; the newest look when neither reads */
    public static Look forSave(SaveSummary save) {
        if (save == null) {
            return newest();
        }
        LocalDate day = dayOfSeasonLabel(save.getSeason());
        if (day == null && save.getGameDate() != null) {
            day = save.getGameDate().toLocalDate();
        }
        return day == null ? newest() : forDate(day);
    }

    /** no save: the look of the newest start season (its start date), the newest look when there is none */
    public static Look forNewestStart(LocalDateTime newestStart) {
        return newestStart == null ? newest() : forDate(newestStart.toLocalDate());
    }

    /** the look that holds on a date: the latest one that began by then, the earliest look before the first */
    public static Look forDate(LocalDate day) {
        List<Look> all = looks();
        Look pick = all.get(0);
        for (Look look : all) {
            if (!look.from().isAfter(day)) {
                pick = look;
            }
        }
        return pick;
    }

    /** the newest look in the data */
    public static Look newest() {
        List<Look> all = looks();
        return all.get(all.size() - 1);
    }

    /** the first day of the year a season label starts in ("1965-66" gives 1965-01-01), null when it does not read */
    static LocalDate dayOfSeasonLabel(String label) {
        if (label == null || label.length() < 4) {
            return null;
        }
        try {
            return LocalDate.of(Integer.parseInt(label.substring(0, 4)), 1, 1);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static List<Look> parse(String json) {
        List<Look> out = new ArrayList<>();
        try {
            JsonValue root = new JsonReader().parse(json);
            for (JsonValue v = root.get("looks").child; v != null; v = v.next) {
                out.add(new Look(LocalDate.parse(v.getString("from")), v.getString("ground"), v.getString("caption"),
                        v.getString("tagline", BASE_TAGLINE)));
            }
        } catch (RuntimeException e) {
            out.clear();
        }
        if (out.isEmpty()) {
            out.add(new Look(LocalDate.MIN, "deepdale", "menu_subtitle", BASE_TAGLINE)); // unreadable data: the base look
        }
        out.sort(Comparator.comparing(Look::from));
        return out;
    }

    private static String read(String path) {
        try (InputStream in = MenuEra.class.getResourceAsStream(path)) {
            if (in == null) {
                return "";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException | RuntimeException e) {
            return "";
        }
    }
}
