package com.rndmodgames.futtoboru.ui.gfx;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;
import com.rndmodgames.futtoboru.match.ecs.view.KitColours;
import com.rndmodgames.futtoboru.match.ecs.view.SpriteIndex;
import com.rndmodgames.futtoboru.system.Log;

/**
 * DESK-ART: a club's kit for the desk pictures (crest, portrait shirt), read from the same sprite index the pitch
 * dresses its men from (ERA-KIT: the kit of the date's season, else the nearest earlier one). A kit is
 * {@code {pattern, rgb...}} with {@link PortraitArt}'s pattern numbers. Reads only.
 */
public final class ClubKits {

    private static SpriteIndex index;
    private static boolean failed;

    private ClubKits() {
    }

    /** The sprite index, read once; null when it cannot be read (logged). */
    public static synchronized SpriteIndex index() {
        if (index == null && !failed) {
            try {
                index = SpriteIndex.load();
            } catch (RuntimeException e) {
                failed = true;
                Log.warn(Log.UI_CLUB, "ClubKits", "kit index unavailable: " + e);
            }
        }
        return index;
    }

    /**
     * The football season of a date ("1888-89": July starts a season), null for a null date. ARG-PLAY-2b: the
     * career's season label ({@link SeasonWindow#label}: "1893" on an Argentine calendar-year career).
     */
    static String seasonOf(LocalDate date) {
        if (date == null) {
            return null;
        }
        return SeasonWindow.label(date, java.time.Month.JULY);
    }

    /** The club's own kit as the pitch draws it on that date, or null when the index has no kit for it. */
    public static int[] kit(String clubDataId, LocalDate date) {
        SpriteIndex idx = index();
        SpriteIndex.Sheet sheet = sheet(idx, clubDataId, date);
        if (sheet == null || sheet.colours().isEmpty()) {
            return null;
        }
        List<Integer> colours = sheet.colours();
        int[] kit = new int[colours.size() + 1];
        kit[0] = pattern(sheet.pattern());
        for (int i = 0; i < colours.size(); i++) {
            kit[i + 1] = colours.get(i);
        }
        return kit;
    }

    /** The cap colour the club's whole outfield side wears on that date (0xRRGGBB), -1 when none. */
    public static int cap(String clubDataId, LocalDate date) {
        SpriteIndex.Sheet sheet = sheet(index(), clubDataId, date);
        return sheet == null ? -1 : sheet.cap();
    }

    private static SpriteIndex.Sheet sheet(SpriteIndex idx, String clubDataId, LocalDate date) {
        if (idx == null || clubDataId == null) {
            return null;
        }
        String season = KitColours.drawnSeason(idx, seasonOf(date));
        String kitSeason = idx.kitSeason(season, clubDataId);
        return kitSeason == null ? null : idx.kit(kitSeason, clubDataId, 1);
    }

    /** The pattern number of a sprite-index pattern name; plain when unknown. */
    static int pattern(String name) {
        if (name == null) {
            return PortraitArt.PLAIN;
        }
        switch (name) {
        case "halves":
            return PortraitArt.HALVES;
        case "quarters":
            return PortraitArt.QUARTERS;
        case "hoops":
        case "band":
            return PortraitArt.HOOPS;
        case "stripes":
            return PortraitArt.STRIPES;
        case "sash":
            return PortraitArt.SASH;
        case "spots":
            return PortraitArt.SPOTS;
        default:
            return PortraitArt.PLAIN;
        }
    }
}
