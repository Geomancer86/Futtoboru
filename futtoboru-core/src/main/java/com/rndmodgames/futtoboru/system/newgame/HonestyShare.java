package com.rndmodgames.futtoboru.system.newgame;

import java.util.LinkedHashSet;
import java.util.Set;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * HON-c (FUT-05 V-15): how much of a start world is history, counted at runtime from the loaded data (always current,
 * no report to go stale): every man named in a squad of the season (optionally only the clubs of one country) is
 * <b>generated</b> (the {@code generated} flag: made up by the game), <b>guessed</b> (a {@code placeholder}-grade
 * record, or one with no source) or <b>from the record</b> (not generated, a source, a grade above placeholder).
 * Same reading as {@code Provenance.madeUp}. Pure display: nothing in play reads it.
 *
 * <p>The stars are the band of the record share on {@link #CUTS} (placeholder, D30).
 */
public final class HonestyShare {

    /** placeholder (D30): the four cuts of the record share into five bands (1 = mostly invented ... 5 = history) */
    static final double[] CUTS = { 0.2, 0.4, 0.6, 0.8 };

    /** the counts of men; {@code record + generated + guessed == men} */
    public record Counts(int men, int record, int generated, int guessed) {

        /** @return the three shares in whole percent {record, generated, guessed}, summing to 100 (0s when no men) */
        public int[] percents() {
            int[] out = new int[3];
            if (men <= 0) {
                return out;
            }
            int[] parts = { record, generated, guessed };
            int[] rest = new int[3];
            int sum = 0;
            for (int i = 0; i < 3; i++) {
                out[i] = (int) (100L * parts[i] / men);
                rest[i] = (int) (100L * parts[i] % men);
                sum += out[i];
            }
            while (sum < 100) { // largest remainder, so the three always add up to 100
                int best = 0;
                for (int i = 1; i < 3; i++) {
                    if (rest[i] > rest[best]) {
                        best = i;
                    }
                }
                out[best]++;
                rest[best] = -1;
                sum++;
            }
            return out;
        }

        /** @return 1..5 stars of the record share, 0 when there are no men to judge */
        public int stars() {
            return men <= 0 ? 0 : PerceptionStars.band((double) record / men, CUTS);
        }

        /** @return the bundle key of the word: {@code honesty_1} ... {@code _5}, {@code honesty_none} */
        public String wordKey() {
            int s = stars();
            return s == 0 ? "honesty_none" : "honesty_" + s;
        }

        /** @return the stars as a rating everyone sees alike (it is the data, not an observer) */
        public PerceptionStars.Rating rating() {
            return PerceptionStars.whole(stars());
        }
    }

    private HonestyShare() {
    }

    /** @return the men of every club of the season ({@code seasonId} like {@code 1888-89}); all zero without data */
    public static Counts of(GameData data, String seasonId) {
        return of(data, seasonId, null);
    }

    /**
     * @param countryId the country data id whose clubs count, or null for the whole season
     * @return the men of the clubs' squads; a man in two squads counts once
     */
    public static Counts of(GameData data, String seasonId, String countryId) {
        if (data == null || seasonId == null) {
            return new Counts(0, 0, 0, 0);
        }
        // FIX-NEWCAREER-LOAD: counted once per read of the packs and season (the data does not change after it is read)
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(data, d -> new java.util.HashMap<>())
                    .computeIfAbsent(seasonId + "|" + countryId, k -> count(data, seasonId, countryId));
        }
    }

    private static final java.util.Map<GameData, java.util.Map<String, Counts>> CACHE = new java.util.WeakHashMap<>();
    private static int counted;

    /** how many times the squads were really walked (tests check the cache) */
    static synchronized int countedRuns() {
        return counted;
    }

    private static Counts count(GameData data, String seasonId, String countryId) {
        synchronized (HonestyShare.class) {
            counted++;
        }
        Set<String> later = data.laterClubs(seasonId);
        Set<String> seen = new LinkedHashSet<>();
        int record = 0;
        int generated = 0;
        int guessed = 0;
        for (DataRecord squad : data.records("squad", seasonId)) {
            String club = squad.ref("club");
            if (club == null || later.contains(club)) {
                continue;
            }
            if (countryId != null) {
                DataRecord c = data.get(GameData.CLUB, club);
                if (c == null || !countryId.equals(c.ref("country"))) {
                    continue;
                }
            }
            for (String id : squad.refs("players")) {
                if (!seen.add(id)) {
                    continue;
                }
                switch (kindOf(data.get(GameData.PERSON, id))) {
                case RECORD:
                    record++;
                    break;
                case GENERATED:
                    generated++;
                    break;
                default:
                    guessed++;
                }
            }
        }
        return new Counts(seen.size(), record, generated, guessed);
    }

    enum Kind {
        RECORD, GENERATED, GUESSED
    }

    /** @return how one man of the data stands; a missing record is a guess */
    static Kind kindOf(DataRecord person) {
        if (person == null) {
            return Kind.GUESSED;
        }
        if (Boolean.TRUE.equals(person.bool("generated", false))) {
            return Kind.GENERATED;
        }
        if ("placeholder".equals(person.str("confidence")) || !ResearchDepth.isNamed(person)) {
            return Kind.GUESSED;
        }
        return Kind.RECORD;
    }
}
