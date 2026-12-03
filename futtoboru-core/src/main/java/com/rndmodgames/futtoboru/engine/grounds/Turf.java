package com.rndmodgames.futtoboru.engine.grounds;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * WEAR-01: the turf of a ground carries through the season. One wear value 0 (fresh) .. 1 (bare) per cell of the patch
 * grid ({@link PatchPitch#COLS} x {@link PatchPitch#ROWS}), kept with the {@link Stadium} (optional in saves: none
 * means fresh).
 * <ul>
 * <li>Each match played on the ground wears it ({@link #afterMatch}): the goalmouths and the centre most, the rest a
 * little, all more on a wet or muddy day.</li>
 * <li>Each day it mends a little ({@link #recover}), strongly in the close season (May to August), faster with a
 * groundsman's care ({@link #care}: the groundsmen a club of that capacity keeps, the same count the weekly expenses
 * pay).</li>
 * <li>{@link #daily} runs every club, the AI clubs and the player's alike.</li>
 * </ul>
 * <b>View and screens only.</b> The viewer starts its surface marks from {@link #cells} (bare goalmouths by March) and
 * the ground card and match preview read {@link #quality}. The match engine's {@code PatchPitch} input is NOT fed from
 * here, so results, StateHash and goldens are unchanged. PITCH-01 can feed {@link #cells} to the sim later (the
 * cells line up with {@code PatchPitch}'s grid). All rates are placeholders (D30).
 */
public final class Turf {

    public static final int COLS = PatchPitch.COLS, ROWS = PatchPitch.ROWS, CELLS = COLS * ROWS;

    /** wear one match adds (dry day) to a goalmouth cell, to the centre spot's cell and to any other cell */
    static final float GOALMOUTH_WEAR = 0.09f, CENTRE_WEAR = 0.07f, FIELD_WEAR = 0.012f;
    /** a wetness of 1 makes a match wear this much more; a muddy day this much again */
    static final double WET_EXTRA = 1.0, MUDDY_EXTRA = 0.4;
    /** wear mended per day in the playing season and in the close season, at care 1 */
    static final float SEASON_MEND = 0.0015f, SUMMER_MEND = 0.012f;
    /** one groundsman is kept per this much capacity (as FinanceRules capacity-per-groundsman), at least one */
    static final int CAPACITY_PER_GROUNDSMAN = 5000;
    /** each groundsman beyond the first speeds mending by this much, up to MAX_CARE */
    static final double CARE_PER_MAN = 0.15, MAX_CARE = 1.6;

    private Turf() {
    }

    /** how much a cell wears: goalmouths (the two end columns, middle rows), the centre spot, any other cell */
    static float weight(int cell) {
        int c = cell % COLS;
        int r = cell / COLS;
        if ((c == 0 || c == COLS - 1) && r >= 2 && r <= ROWS - 3) {
            return GOALMOUTH_WEAR;
        }
        return c == COLS / 2 && r == ROWS / 2 ? CENTRE_WEAR : FIELD_WEAR;
    }

    /** @return a copy of the ground's wear per cell (all 0 when it has none: fresh); never null */
    public static float[] cells(Stadium ground) {
        float[] t = ground != null ? ground.getTurf() : null;
        return t != null && t.length == CELLS ? t.clone() : new float[CELLS];
    }

    /** a match was played on the ground in this weather: the turf wears */
    public static void afterMatch(Stadium ground, Surface surface, double wetness) {
        if (ground == null) {
            return;
        }
        double scale = 1 + WET_EXTRA * Math.max(0, Math.min(1, wetness)) + (surface == Surface.MUDDY ? MUDDY_EXTRA : 0);
        float[] t = cells(ground);
        for (int k = 0; k < CELLS; k++) {
            t[k] = (float) Math.min(1, t[k] + weight(k) * scale);
        }
        ground.setTurf(t);
    }

    /** one day's mending at this care (1 = the groundsman alone); the close season mends far more */
    public static void recover(Stadium ground, LocalDateTime today, double care) {
        if (ground == null || ground.getTurf() == null || today == null) {
            return;
        }
        float mend = (float) ((GroundWorks.closeSeason(today) ? SUMMER_MEND : SEASON_MEND) * Math.max(1, care));
        float[] t = cells(ground);
        boolean any = false;
        for (int k = 0; k < CELLS; k++) {
            t[k] = Math.max(0, t[k] - mend);
            any |= t[k] > 0;
        }
        ground.setTurf(any ? t : null); // fully mended: back to fresh, nothing to save
    }

    /** the speed-up of mending a club's groundsmen give: 1 for one man, more for a bigger ground that keeps more */
    public static double care(Club club) {
        Stadium s = club != null ? club.getStadium() : null;
        int cap = s != null && s.getCapacity() != null ? s.getCapacity() : 0;
        int men = Math.max(1, cap / CAPACITY_PER_GROUNDSMAN);
        return Math.min(MAX_CARE, 1 + CARE_PER_MAN * (men - 1));
    }

    /** the pitch's condition 0 (bare) .. 100 (fresh): the mean wear weighted towards the worst cell, mirrored */
    public static int quality(Stadium ground) {
        float[] t = cells(ground);
        double sum = 0;
        double max = 0;
        for (float w : t) {
            sum += w;
            max = Math.max(max, w);
        }
        double wear = 0.4 * (sum / CELLS) + 0.6 * max;
        return (int) Math.round(100 * (1 - Math.min(1, wear)));
    }

    /** the day step: every club's ground mends a day (a ground two clubs share mends once) */
    public static int daily(SaveGame game, LocalDateTime today) {
        if (game == null || today == null) {
            return 0;
        }
        Set<Stadium> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            Stadium s = club.getStadium();
            if (s != null && s.getTurf() != null && seen.add(s)) {
                recover(s, today, care(club));
                n++;
            }
        }
        return n;
    }
}
