package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * NG-WORLD (DIV-03, WORLD_DIVERGENCE section 10): how well a start season's data is researched, as a word and 1-5
 * stars (D46) with one "why" line, counted from what {@link GameData} already holds: the clubs of the season's
 * editions, their squads, and each squad man's {@code confidence} ({@code placeholder} = a generated filler) and
 * birth date (a full date = known; a bare year = estimated). Pure display: nothing in play reads it.
 *
 * <p>Weights and cuts are {@code placeholder} (D30): players sourced 0.5, squads named in full 0.3, births known 0.2;
 * the stars are the band of that score on {@link #CUTS}.
 */
public final class ResearchDepth {

    /** placeholder (D30): the weight of the share of squad men from a source (not generated) */
    static final double W_PLAYERS = 0.5;
    /** placeholder (D30): the weight of the share of clubs whose whole squad is named from sources */
    static final double W_SQUADS = 0.3;
    /** placeholder (D30): the weight of the share of squad men with a full birth date */
    static final double W_BIRTHS = 0.2;
    /** placeholder (D30): the four cuts of the score into five bands (1 = barely ... 5 = thoroughly researched) */
    static final double[] CUTS = { 0.2, 0.4, 0.6, 0.8 };

    /** the counts behind a season's rating */
    public record Counts(int clubs, int squadsNamed, int players, int playersSourced, int birthsKnown,
            List<Top> tops) {

        /** a counts record without the top-division lines */
        public Counts(int clubs, int squadsNamed, int players, int playersSourced, int birthsKnown) {
            this(clubs, squadsNamed, players, playersSourced, birthsKnown, List.of());
        }

        /** @return the weighted share of research, 0..1 */
        public double score() {
            return W_PLAYERS * share(playersSourced, players) + W_SQUADS * share(squadsNamed, clubs)
                    + W_BIRTHS * share(birthsKnown, players);
        }

        /** @return 1..5 stars, 0 when the season has no clubs to judge */
        public int stars() {
            return clubs == 0 ? 0 : PerceptionStars.band(score(), CUTS);
        }

        /** @return the share of squad men with a known birth date, in whole percent */
        public int birthsPercent() {
            return (int) Math.round(100.0 * share(birthsKnown, players));
        }

        /** @return the share of squad men from a source, in whole percent */
        public int sourcedPercent() {
            return (int) Math.round(100.0 * share(playersSourced, players));
        }

        /** @return the bundle key of the word: {@code research_depth_1} ... {@code _5}, {@code _none} */
        public String wordKey() {
            int s = stars();
            return s == 0 ? "research_depth_none" : "research_depth_" + s;
        }

        /** @return the stars as a rating everyone sees alike (no spread: it is the data, not an observer) */
        public PerceptionStars.Rating rating() {
            return PerceptionStars.whole(stars());
        }

        private static double share(int part, int whole) {
            return whole <= 0 ? 0 : (double) part / whole;
        }
    }

    /** the squads named in full of one top-division edition (the lowest {@code level} of the season's leagues) */
    public record Top(String name, int clubs, int squadsNamed) {
    }

    private ResearchDepth() {
    }

    /** @return the counts of a season ({@code seasonId} like {@code 1888-89}); all zero when the data lacks it */
    public static Counts of(GameData data, String seasonId) {
        if (data == null || seasonId == null) {
            return new Counts(0, 0, 0, 0, 0);
        }
        Set<String> clubs = new LinkedHashSet<>();
        DataRecord season = data.get(GameData.SEASON, seasonId);
        if (season != null) {
            for (DataRecord edition : season.children()) {
                clubs.addAll(edition.refs("participants"));
            }
        }
        Map<String, DataRecord> squads = new HashMap<>();
        // SCO-1890: a club that enters later (a league founded after the start) is not part of this season's world
        Set<String> later = data.laterClubs(seasonId);
        for (DataRecord squad : data.records("squad", seasonId)) {
            String club = squad.ref("club");
            if (club != null && !later.contains(club)) {
                squads.put(club, squad);
                clubs.add(club);
            }
        }
        Set<String> namedClubs = new LinkedHashSet<>();
        int named = 0;
        int players = 0;
        int sourced = 0;
        int births = 0;
        for (String club : clubs) {
            DataRecord squad = squads.get(club);
            if (squad == null) {
                continue;
            }
            boolean whole = !squad.refs("players").isEmpty();
            for (String id : squad.refs("players")) {
                DataRecord person = data.get(GameData.PERSON, id);
                players++;
                // FIX-NAMED-COUNT: named = not generated and has a source, whatever the confidence of his birth
                boolean real = isNamed(person);
                if (real) {
                    sourced++;
                } else {
                    whole = false;
                }
                String born = person != null ? person.str("born") : null;
                if (isNamed(person) && !"placeholder".equals(person.str("confidence")) && born != null
                        && born.length() >= 10) {
                    births++;
                }
            }
            if (whole) {
                named++;
                namedClubs.add(club);
            }
        }
        return new Counts(clubs.size(), named, players, sourced, births, tops(data, season, namedClubs));
    }

    /** @return true for a man who is not generated and has a source (his birth may still be a guess) */
    static boolean isNamed(DataRecord person) {
        if (person == null || Boolean.TRUE.equals(person.bool("generated", false))) {
            return false;
        }
        return person.strs("sources").stream().anyMatch(s -> s != null && !s.isBlank());
    }

    /** the league editions of the lowest level (the top division of each country), read from the data */
    private static List<Top> tops(GameData data, DataRecord season, Set<String> namedClubs) {
        List<Top> out = new ArrayList<>();
        if (season == null) {
            return out;
        }
        int best = Integer.MAX_VALUE;
        for (DataRecord edition : season.children()) {
            DataRecord c = data.get(GameData.COMPETITION, edition.ref("competition"));
            if (c != null && "LEAGUE".equalsIgnoreCase(c.str("type"))) {
                Integer level = c.integer("level");
                best = Math.min(best, level == null ? Integer.MAX_VALUE : level);
            }
        }
        for (DataRecord edition : season.children()) {
            DataRecord c = data.get(GameData.COMPETITION, edition.ref("competition"));
            if (c == null || !"LEAGUE".equalsIgnoreCase(c.str("type"))) {
                continue;
            }
            Integer level = c.integer("level");
            if ((level == null ? Integer.MAX_VALUE : level) != best) {
                continue;
            }
            List<String> members = edition.refs("participants");
            int n = 0;
            for (String club : members) {
                if (namedClubs.contains(club)) {
                    n++;
                }
            }
            out.add(new Top(c.str("name"), members.size(), n));
        }
        return out;
    }
}
