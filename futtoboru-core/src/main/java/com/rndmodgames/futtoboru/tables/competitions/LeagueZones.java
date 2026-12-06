package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.season.ReElectionRule;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.engine.season.TestMatches;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * LG-1892g: the zone marks of a league table, headless. The First Division's bottom places are the test-match zone when
 * the era gives the next season {@code league.testMatchPairs} &gt; 0, else the re-election zone; the Second Division's
 * top places are the test-match zone and its bottom places the re-election zone (design LEAGUE_1892 §4). The era and
 * the rule files say how many; nothing here decides a vote or a tie.
 */
public final class LeagueZones {

    /** What a table place stands for; the word is a bundle key, the colour a theme token. */
    public enum Kind {
        TEST_MATCH("league_zone_test_match", "state.warning"), RE_ELECTION("league_zone_reelection", "state.negative");

        public final String wordKey;
        public final String colourToken;

        Kind(String wordKey, String colourToken) {
            this.wordKey = wordKey;
            this.colourToken = colourToken;
        }
    }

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

    /** Tests: the pairs and the re-election places for the season that opens on a day. */
    public static Map<Integer, Kind> marks(SaveGame game, League league, int clubs,
            BiFunction<League, LocalDate, Integer> pairs, BiFunction<League, LocalDate, Integer> reElection) {
        Map<Integer, Kind> out = new LinkedHashMap<>();
        if (game == null || league == null || clubs < 2) {
            return out;
        }
        LocalDate opening = AuthorityManager.nextSeasonStart(startYear(game, league) + 1).toLocalDate();
        boolean first = Leagues.isTopOf(game, league, Leagues.ENGLAND_FL);
        boolean second = league == SecondDivision.of(game);
        int pairsNow = first || second ? Math.max(0, Math.min(nz(pairs.apply(league, opening)), clubs / 2)) : 0;
        int reElect = Math.max(0, Math.min(nz(reElection.apply(league, opening)), clubs - 1));
        if (first && pairsNow > 0) {
            reElect = 0; // the tests replace the First Division's re-election
        }
        for (int i = 0; i < reElect; i++) {
            out.put(clubs - i, Kind.RE_ELECTION);
        }
        for (int i = 0; i < pairsNow; i++) {
            out.put(first ? clubs - i : i + 1, Kind.TEST_MATCH);
        }
        return out;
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
