package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason.Link;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason.Mechanism;
import com.rndmodgames.futtoboru.engine.season.Pyramids;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.season.ReElectionRule;
import com.rndmodgames.futtoboru.engine.season.TestMatches;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * LG-1892g, C2-17 (D73, docs/design/COMPETITIONS_V2.md F18): the zone marks of a league table, headless, read from the
 * links of the league's pyramid ({@code pyramids.json}) for the season the table is of, the same for the player's
 * league and the AI's (the Scottish League, the Argentine Primera):
 * <ul>
 * <li>{@code testMatches} on the link below the league marks its bottom {@code pairs} places, on the link above its top
 * places; {@code playoff} marks its {@code upperPlaces} / {@code places};</li>
 * <li>{@code auto} marks the top places that go up and the bottom places that go down ({@code perGroup} times the
 * groups of the level below, in the game);</li>
 * <li>an {@code exit} {@code reElection} marks the bottom places that seek re-election, unless a match mechanism
 * already decides the bottom (the First Division's test matches replaced its vote).</li>
 * </ul>
 * A mechanism with an {@code eraKey} takes its count from the era (the nearest link of that kind, so an era moved by
 * the schedule keeps the data's details: England's links); one without takes its count from the link, which must
 * hold in the season. A league outside every pyramid (the Alliance) keeps its rule file's re-election places. Where
 * two marks fall on one place the match and re-election marks win over {@code auto}. Nothing here decides a vote or a
 * tie.
 */
public final class LeagueZones {

    /** What a table place stands for; the word is a bundle key, the colour a theme token. */
    public enum Kind {
        PROMOTION("league_zone_promotion", "state.positive"), TEST_MATCH("league_zone_test_match", "state.warning"),
        PLAY_OFF("league_zone_playoff", "state.warning"), RELEGATION("league_zone_relegation", "state.critical"),
        RE_ELECTION("league_zone_reelection", "state.negative");

        public final String wordKey;
        public final String colourToken;

        Kind(String wordKey, String colourToken) {
            this.wordKey = wordKey;
            this.colourToken = colourToken;
        }
    }

    static final String TEST_MATCHES = "testMatches";
    static final String PLAYOFF = "playoff";
    static final String AUTO = "auto";
    static final String RE_ELECTION_KIND = "reElection";

    private LeagueZones() {
    }

    /** Tests: the era's word for the pairs / re-election places, for a headless screen (null: read the era and data). */
    private static BiFunction<League, LocalDate, Integer> pairsStub;
    private static BiFunction<League, LocalDate, Integer> reElectionStub;

    /** Tests only: replace what the era and the rule files say; pass nulls to read them again. */
    public static void stub(BiFunction<League, LocalDate, Integer> pairs, BiFunction<League, LocalDate, Integer> reElection) {
        pairsStub = pairs;
        reElectionStub = reElection;
    }

    /** @return place (1-based) to zone for a league table of {@code clubs} rows; empty when no place is marked */
    public static Map<Integer, Kind> marks(SaveGame game, League league, int clubs) {
        return marks(game, league, clubs, pairsStub != null ? pairsStub : LeagueZones::pairsFromEra,
                reElectionStub != null ? reElectionStub : (l, day) -> reElectionFromData(game, l, day));
    }

    /** Tests: the era's pairs and re-election places for the season that opens on a day (automatic places: the era). */
    public static Map<Integer, Kind> marks(SaveGame game, League league, int clubs,
            BiFunction<League, LocalDate, Integer> pairs, BiFunction<League, LocalDate, Integer> reElection) {
        return marks(game, league, clubs, pairs, reElection, LeagueZones::automaticFromEra);
    }

    /**
     * Tests: every era word given.
     *
     * @param pairs      the test-match pairs of a {@code testMatches} mechanism with an {@code eraKey}
     * @param reElection the places of an {@code exit reElection} with an {@code eraKey} (and of a league outside every
     *                   pyramid)
     * @param automatic  the places of an {@code auto} mechanism with an {@code eraKey}
     */
    public static Map<Integer, Kind> marks(SaveGame game, League league, int clubs,
            BiFunction<League, LocalDate, Integer> pairs, BiFunction<League, LocalDate, Integer> reElection,
            BiFunction<League, LocalDate, Integer> automatic) {
        Map<Integer, Kind> out = new LinkedHashMap<>();
        if (game == null || league == null || clubs < 2) {
            return out;
        }
        int year = startYear(game, league);
        LocalDate opening = AuthorityManager.nextSeasonStart(year + 1).toLocalDate();
        String pyramid = Leagues.pyramidOf(game, league);
        if (pyramid == null) { // outside every pyramid: the rule file's re-election (the Alliance)
            bottom(out, clubs, Math.min(nz(reElection.apply(league, opening)), clubs - 1), Kind.RE_ELECTION, true);
            return out;
        }
        int level = Leagues.levelOf(game, league);

        // the matches: the link below the league decides its bottom, the link above its top
        int bottomMatch = 0;
        Link below = PyramidSeason.moveLink(pyramid, level, level + 1, year, TEST_MATCHES);
        Mechanism tm = below != null ? below.mechanism(TEST_MATCHES) : null;
        int pairsDown = Math.min(count(tm, below, year, pairs, league, opening, 1), clubs / 2);
        Link above = level > 1 ? PyramidSeason.moveLink(pyramid, level - 1, level, year, TEST_MATCHES) : null;
        Mechanism tmUp = above != null ? above.mechanism(TEST_MATCHES) : null;
        int pairsUp = Math.min(count(tmUp, above, year, pairs, league, opening, 1), clubs / 2);
        bottomMatch += pairsDown;

        Link playoffBelow = holding(PyramidSeason.moveLink(pyramid, level, level + 1, year, PLAYOFF), year);
        Mechanism po = playoffBelow != null ? playoffBelow.mechanism(PLAYOFF) : null;
        List<Integer> playoffUpper = po != null ? po.upperPlaces() : List.of();
        Link playoffAbove = level > 1 ? holding(PyramidSeason.moveLink(pyramid, level - 1, level, year, PLAYOFF), year)
                : null;
        Mechanism poUp = playoffAbove != null ? playoffAbove.mechanism(PLAYOFF) : null;
        List<Integer> playoffLower = poUp != null ? poUp.places() : List.of();
        for (Integer p : playoffUpper) {
            if (p != null && p > clubs / 2) {
                bottomMatch++; // a bottom place in a play-off: the vote does not decide it
            }
        }

        // the vote at the bottom (an exit link of this level)
        int reElect = bottomMatch > 0 ? 0 : Math.min(reElectionPlaces(pyramid, level, year, reElection, league, opening),
                clubs - 1);
        bottom(out, clubs, reElect, Kind.RE_ELECTION, true);

        // the automatic moves, unless the matches decide that side this season
        if (pairsDown == 0) {
            Link autoBelow = PyramidSeason.moveLink(pyramid, level, level + 1, year, AUTO);
            Mechanism down = autoBelow != null ? autoBelow.down(AUTO) : null;
            int groups = Math.max(1, groupsAt(game, pyramid, level + 1));
            int n = Math.min(count(down, autoBelow, year, automatic, league, opening, groups), clubs / 2);
            bottom(out, clubs, n, Kind.RELEGATION, false);
        }
        if (pairsUp == 0 && level > 1) {
            Link autoAbove = PyramidSeason.moveLink(pyramid, level - 1, level, year, AUTO);
            Mechanism up = autoAbove != null ? autoAbove.up(AUTO) : null;
            // perGroup: this group's own top places
            int n = Math.min(count(up, autoAbove, year, automatic, league, opening, 1), clubs / 2);
            top(out, n, Kind.PROMOTION, false);
        }

        // the matches last: they replace whatever else would mark the place
        bottom(out, clubs, pairsDown, Kind.TEST_MATCH, true);
        top(out, pairsUp, Kind.TEST_MATCH, true);
        for (Integer p : playoffUpper) {
            if (p != null && p >= 1 && p <= clubs) {
                out.put(p, Kind.PLAY_OFF);
            }
        }
        for (Integer p : playoffLower) {
            if (p != null && p >= 1 && p <= clubs) {
                out.put(p, Kind.PLAY_OFF);
            }
        }
        return out;
    }

    /** Marks the bottom {@code n} places (the last first); {@code replace} false keeps a place already marked. */
    private static void bottom(Map<Integer, Kind> out, int clubs, int n, Kind kind, boolean replace) {
        for (int i = 0; i < Math.max(0, n); i++) {
            put(out, clubs - i, kind, replace);
        }
    }

    private static void top(Map<Integer, Kind> out, int n, Kind kind, boolean replace) {
        for (int i = 0; i < Math.max(0, n); i++) {
            put(out, i + 1, kind, replace);
        }
    }

    private static void put(Map<Integer, Kind> out, int place, Kind kind, boolean replace) {
        if (replace) {
            out.put(place, kind);
        } else {
            out.putIfAbsent(place, kind);
        }
    }

    /**
     * A mechanism's count for the season: from the era when it has an {@code eraKey} (the link may be the nearest of its
     * kind), else from the link, which must hold in the season ({@code perGroup} times {@code groups}).
     */
    private static int count(Mechanism m, Link link, int year, BiFunction<League, LocalDate, Integer> era,
            League league, LocalDate opening, int groups) {
        if (m == null || link == null) {
            return 0;
        }
        if (m.eraKey() != null) {
            return Math.max(0, nz(era.apply(league, opening)));
        }
        if (!link.holdsIn(year)) {
            return 0;
        }
        if (TEST_MATCHES.equals(m.kind())) {
            return Math.max(0, PyramidSeason.size(m, null, 0));
        }
        return Math.max(0, PyramidSeason.count(m, groups));
    }

    private static Link holding(Link link, int year) {
        return link != null && link.holdsIn(year) ? link : null;
    }

    /** The places of the {@code exit reElection} of this level: the era's (eraKey, nearest link) or the link's. */
    private static int reElectionPlaces(String pyramid, int level, int year, BiFunction<League, LocalDate, Integer> era,
            League league, LocalDate opening) {
        Link nearest = null;
        long gap = Long.MAX_VALUE;
        for (Link l : Pyramids.links(pyramid)) {
            Mechanism m = l.lower() != null && l.lower() == level ? l.exit(RE_ELECTION_KIND) : null;
            if (m == null) {
                continue;
            }
            if (l.holdsIn(year) && m.eraKey() == null) {
                return Math.max(0, m.count() != null ? m.count() : 0);
            }
            if (m.eraKey() != null) {
                long g = l.holdsIn(year) ? 0 : year < l.from() ? (long) l.from() - year : (long) year - l.until();
                if (g < gap) {
                    nearest = l;
                    gap = g;
                }
            }
        }
        return nearest != null ? Math.max(0, nz(era.apply(league, opening))) : 0;
    }

    /** @return how many leagues of the game sit on this level of the pyramid (its regional groups) */
    private static int groupsAt(SaveGame game, String pyramid, int level) {
        int n = 0;
        for (League l : Leagues.all(game)) {
            if (pyramid.equals(Leagues.pyramidOf(game, l)) && Leagues.levelOf(game, l) == level) {
                n++;
            }
        }
        return n;
    }

    /** @return the start year of the league's latest edition, else of the season the game date is in */
    static int startYear(SaveGame game, League league) {
        int year = -1;
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getStartDate() != null) {
                    year = Math.max(year, e.getStartDate().getYear());
                }
            }
        }
        if (year < 0) {
            LocalDate day = game.getGameDate() != null ? game.getGameDate().toLocalDate() : LocalDate.of(1888, 9, 1);
            year = SeasonWindow.yearOf(day, java.time.Month.JULY);
        }
        return year;
    }

    private static int nz(Integer n) {
        return n != null ? n : 0;
    }

    /** RULE-DIV: the same word as the test matches themselves ({@code league.promotion} TEST_MATCHES). */
    private static Integer pairsFromEra(League league, LocalDate day) {
        return TestMatches.pairsFromEra(league, day);
    }

    /** RULE-DIV: the same word as the automatic moves themselves ({@code league.promotion} AUTOMATIC). */
    private static Integer automaticFromEra(League league, LocalDate day) {
        return day != null ? TestMatches.automaticFromEra(EraRules.profile(), day.getYear() - 1) : 0;
    }

    private static Integer reElectionFromData(SaveGame game, League league, LocalDate day) {
        String dataId = Leagues.dataIdOf(game, league);
        DatabaseLoader db = DatabaseLoader.getInstance();
        ReElectionRule rule = dataId != null && db != null ? ReElectionRule.of(db.getGameData(), dataId) : null;
        if (rule == null) {
            return 0;
        }
        if (day != null) {
            rule = ReElectionManager.withEraPlaces(rule, dataId, EraRules.at(day, Leagues.FOOTBALL_LEAGUE));
        }
        return rule.appliesTo(startYear(game, league)) ? rule.getPlaces() : 0;
    }
}
