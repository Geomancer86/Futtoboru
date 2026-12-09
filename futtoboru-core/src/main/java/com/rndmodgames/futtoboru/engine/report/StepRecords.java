package com.rndmodgames.futtoboru.engine.report;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TAC66-18 (D86): a club's results per instruction step, per season: W-D-L and goals of the matches played with each
 * step of the tactic on the sheet (the shape and the passing game keep their own records in {@link ShapeRecords} and
 * {@link TacticLedger}; they are skipped here). Kept for every club, AI included (D31), from the played match and its
 * frozen sheet for both engines. Data only: no draw. Optional in saves ({@link SaveGame#getStepRecords()}): an old
 * save simply starts counting.
 *
 * <p>Packed per club: {@code ST1;season:setting:step=w.d.l.gf.ga;...}.
 */
public final class StepRecords {

    /** placeholder (D30): matches with a step in a season before it is judged */
    public static final int MIN_JUDGED = 3;
    /** placeholder (D30): a goal at or after this minute is a late goal */
    public static final int LATE_FROM = 60;
    /** placeholder (D30): late goals given away in a match before a step is blamed */
    public static final int LATE_BLAME = 2;

    private static final String SKIP_SHAPE = "shape";

    private StepRecords() {
    }

    private static String key(int season, String setting, String step) {
        return season + ":" + setting + ":" + step;
    }

    private static Map<String, long[]> unpack(String s) {
        Map<String, long[]> m = new TreeMap<>();
        if (s == null || !s.startsWith("ST1")) {
            return m;
        }
        try {
            for (String part : s.split(";")) {
                int eq = part.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String[] p = part.substring(eq + 1).split("\\.");
                long[] a = new long[5];
                for (int i = 0; i < 5 && i < p.length; i++) {
                    a[i] = Long.parseLong(p[i]);
                }
                m.put(part.substring(0, eq), a);
            }
        } catch (RuntimeException e) {
            return new TreeMap<>();
        }
        return m;
    }

    private static String pack(Map<String, long[]> m) {
        StringBuilder sb = new StringBuilder("ST1");
        m.forEach((k, v) -> sb.append(';').append(k).append('=').append(v[0]).append('.').append(v[1]).append('.')
                .append(v[2]).append('.').append(v[3]).append('.').append(v[4]));
        return sb.toString();
    }

    /** The club's record with {@code setting}/{@code step} in {@code season}: {W, D, L, GF, GA} (zeros when none). */
    public static long[] of(SaveGame game, Club club, int season, String setting, String step) {
        if (game == null || club == null || club.getId() == null) {
            return new long[5];
        }
        long[] r = unpack(game.getStepRecords().get(String.valueOf(club.getId()))).get(key(season, setting, step));
        return r == null ? new long[5] : r;
    }

    /** Takes a played match into both clubs' records (data only, no draw). */
    public static void afterMatch(SaveGame game, Match match) {
        if (game == null || match == null || !Boolean.TRUE.equals(match.getIsPlayed()) || match.getHomeGoals() == null
                || match.getAwayGoals() == null) {
            return;
        }
        int season = TacticLedger.seasonOf(
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null);
        record(game, game.getClubById(match.getHomeClubId()), match.getHomeSheet(), season, match.getHomeGoals(),
                match.getAwayGoals());
        record(game, game.getClubById(match.getAwayClubId()), match.getAwaySheet(), season, match.getAwayGoals(),
                match.getHomeGoals());
    }

    private static void record(SaveGame game, Club club, TeamSheet sheet, int season, int gf, int ga) {
        if (club == null || club.getId() == null || sheet == null || sheet.getTactic() == null) {
            return;
        }
        Map<String, String> steps = recordedSteps(sheet.getTactic());
        if (steps.isEmpty()) {
            return;
        }
        String id = String.valueOf(club.getId());
        Map<String, long[]> m = unpack(game.getStepRecords().get(id));
        steps.forEach((setting, step) -> {
            long[] a = m.computeIfAbsent(key(season, setting, step), k -> new long[5]);
            a[gf > ga ? ShapeRecords.W : gf == ga ? ShapeRecords.D : ShapeRecords.L]++;
            a[ShapeRecords.GF] += gf;
            a[ShapeRecords.GA] += ga;
        });
        game.getStepRecords().put(id, pack(m));
    }

    /** The steps of a tactic that keep a record here: the chosen ones, but not the shape and the passing game. */
    public static Map<String, String> recordedSteps(Tactic t) {
        Map<String, String> out = new TreeMap<>();
        if (t != null) {
            t.getSettings().forEach((s, st) -> {
                if (!s.equals(SKIP_SHAPE) && !s.equals(Tactic.PASSING)) {
                    out.put(s, st);
                }
            });
        }
        return out;
    }

    /**
     * MatchWhy: the {@code step:<setting>:<step>} code of the first recorded step of the side's tactic when the side
     * gave away at least {@link #LATE_BLAME} goals from minute {@link #LATE_FROM}; null otherwise.
     */
    public static String lateBlame(TeamSheet sheet, List<Integer> goalsAgainstMinutes) {
        if (sheet == null || goalsAgainstMinutes == null) {
            return null;
        }
        long late = goalsAgainstMinutes.stream().filter(m -> m != null && m >= LATE_FROM).count();
        if (late < LATE_BLAME) {
            return null;
        }
        for (Map.Entry<String, String> e : recordedSteps(sheet.getTactic()).entrySet()) {
            return MatchWhy.STEP + ":" + e.getKey() + ":" + e.getValue();
        }
        return null;
    }

    /** The label key of a step in the catalogue, or null. */
    public static String labelKey(String setting, String step) {
        for (TacticCatalogue.Setting s : TacticCatalogue.loadDefault().settings()) {
            if (s.id().equals(setting)) {
                TacticCatalogue.Step st = s.step(step);
                return st == null ? null : st.labelKey();
            }
        }
        return null;
    }
}
