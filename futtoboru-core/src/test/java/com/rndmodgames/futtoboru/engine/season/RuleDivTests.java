package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.EraRules.Promotion;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * RULE-DIV: the era's {@code league.divisions}, {@code league.promotion} and {@code league.reElectionBottom} decide the
 * Second Division, the test matches, automatic promotion and the re-election places. Fixture era profiles move the
 * dates (a world where automatic promotion comes in 1895); the shipped era keeps the real ones.
 */
class RuleDivTests extends BaseTest {

    private static final String FL = "football-league";

    private static final String BASE = "{\"date\":\"1888-09-08\",\"parameters\":{\"league\":{\"divisions\":1,"
            + "\"promotion\":\"NONE\",\"reElectionBottom\":4,\"topDivisionClubs\":12,\"secondDivisionClubs\":12,"
            + "\"testMatchPairs\":3,\"automaticPlaces\":2}}}";

    private static String event(String id, String effective, String effects) {
        return "{\"id\":\"" + id + "\",\"kind\":\"authority\",\"authority\":\"football-league\",\"announced\":\""
                + effective + "\",\"effective\":\"" + effective + "\",\"scope\":{\"competitions\":[\"" + FL + "\"]},"
                + "\"effects\":[" + effects + "],\"message\":{\"key\":\"era." + id + "\"}}";
    }

    private static String set(String p, String v) {
        return "{\"param\":\"" + p + "\",\"op\":\"set\",\"value\":" + v + "}";
    }

    private static EraProfile profile(String... events) {
        return EraProfile.parse(BASE, List.of("[" + String.join(",", events) + "]"));
    }

    /** Two divisions and test matches from 1892-93, automatic promotion from 1895-96 (three years early). */
    private static EraProfile early() {
        return profile(
                event("two", "1892-09-01", set("league.divisions", "2") + "," + set("league.promotion", "\"TEST_MATCHES\"")),
                event("auto", "1895-09-01", set("league.promotion", "\"AUTOMATIC\"")),
                event("three", "1894-09-01", set("league.reElectionBottom", "3")));
    }

    private static LocalDate opening(int year) {
        return AuthorityManager.nextSeasonStart(year).toLocalDate();
    }

    // ------------------------------------------------------------------------------------------------ the params

    @Test
    void promotionReadsTheDataWordAndNeedsTwoDivisions() {
        assertEquals(Promotion.TEST_MATCHES, Promotion.parse("TEST_MATCHES"));
        assertEquals(Promotion.TEST_MATCHES, Promotion.parse("testMatches"));
        assertEquals(Promotion.AUTOMATIC, Promotion.parse("automatic"));
        assertEquals(Promotion.NONE, Promotion.parse("nonsense"));
        assertEquals(Promotion.NONE, Promotion.parse(null));

        EraProfile p = profile(event("auto", "1890-09-01", set("league.promotion", "\"AUTOMATIC\"")));
        assertEquals(1, EraRules.divisions(p.at(opening(1890), null, FL)));
        assertEquals(Promotion.NONE, EraRules.promotion(p.at(opening(1890), null, FL)), "one division: nobody moves");
        assertEquals(Promotion.AUTOMATIC, EraRules.promotion(early().at(opening(1895), null, FL)));
    }

    @Test
    void theSecondDivisionIsFilledFromTheSeasonTheEraGivesTwoDivisions() {
        EraProfile p = profile(event("two", "1895-09-01", set("league.divisions", "2")));
        assertEquals(Divisions.NONE, ReElectionManager.divisionsOf(p.at(opening(1894), null, FL)));
        assertEquals(new Divisions(ReElectionManager.DEFAULT_SECOND_DIVISION_CLUBS, false),
                ReElectionManager.divisionsOf(p.at(opening(1895), null, FL)));

        EraProfile sized = profile(event("two", "1895-09-01",
                set("league.divisions", "2") + "," + set(ReElectionManager.SECOND_DIVISION_CLUBS, "10")));
        assertEquals(10, ReElectionManager.divisionsOf(sized.at(opening(1895), null, FL)).secondDivisionClubs());

        EraProfile chairsOnly = profile(event("chairs", "1895-09-01", set(ReElectionManager.SECOND_DIVISION_CLUBS, "10")));
        assertEquals(Divisions.NONE, ReElectionManager.divisionsOf(chairsOnly.at(opening(1895), null, FL)),
                "chairs without a second division: league.divisions decides");
    }

    @Test
    void testMatchesWhileThePlayedSeasonSaysTestMatchesThenAutomatic() {
        EraProfile p = early();
        // the pairs function is asked on the next season's opening; the season just played decides the mode
        assertEquals(0, TestMatches.pairsFromEra(p, opening(1892)), "after 1891-92: one division");
        assertEquals(TestMatches.DEFAULT_PAIRS, TestMatches.pairsFromEra(p, opening(1893)), "after 1892-93");
        assertEquals(TestMatches.DEFAULT_PAIRS, TestMatches.pairsFromEra(p, opening(1895)), "after 1894-95");
        assertEquals(0, TestMatches.pairsFromEra(p, opening(1896)), "after 1895-96: automatic");
        assertEquals(0, TestMatches.automaticFromEra(p, 1894));
        assertEquals(TestMatches.DEFAULT_AUTOMATIC_PLACES, TestMatches.automaticFromEra(p, 1895));
        assertEquals(TestMatches.DEFAULT_AUTOMATIC_PLACES, TestMatches.automaticFromEra(p, 1900));

        EraProfile counted = profile(event("two", "1892-09-01", set("league.divisions", "2") + ","
                + set("league.promotion", "\"TEST_MATCHES\"") + "," + set(TestMatches.PAIRS, "2")),
                event("auto", "1895-09-01", set("league.promotion", "\"AUTOMATIC\"") + ","
                        + set(TestMatches.AUTOMATIC_PLACES, "3")));
        assertEquals(2, TestMatches.pairsFromEra(counted, opening(1893)));
        assertEquals(3, TestMatches.automaticFromEra(counted, 1896));
    }

    @Test
    void theShippedEraKeepsTheRealDates() {
        EraProfile real = EraRules.profile();
        assertEquals(Divisions.NONE, ReElectionManager.divisionsOf(real.at(opening(1891), null, FL)));
        assertEquals(ReElectionManager.DEFAULT_SECOND_DIVISION_CLUBS,
                ReElectionManager.divisionsOf(real.at(opening(1892), null, FL)).secondDivisionClubs());
        assertEquals(0, TestMatches.pairsFromEra(real, opening(1892)));
        for (int year = 1893; year <= 1898; year++) {
            assertTrue(TestMatches.pairsFromEra(real, opening(year)) > 0, "test matches after " + (year - 1));
        }
        assertEquals(0, TestMatches.pairsFromEra(real, opening(1899)), "after 1898-99: automatic");
        assertEquals(0, TestMatches.automaticFromEra(real, 1897));
        assertTrue(TestMatches.automaticFromEra(real, 1898) > 0);
    }

    @Test
    void reElectionPlacesFollowTheEraForBothDivisionsOnly() {
        EraProfile p = early();
        ReElectionRule four = new ReElectionRule(4, 1888, 1920, 7);
        assertEquals(4, ReElectionManager.withEraPlaces(four, FL, p.at(opening(1893), null, FL)).getPlaces());
        assertEquals(3, ReElectionManager.withEraPlaces(four, FL, p.at(opening(1894), null, FL)).getPlaces());
        assertEquals(3, ReElectionManager.withEraPlaces(four, "football-league-second", p.at(opening(1894), null, FL))
                .getPlaces());
        assertEquals(4, ReElectionManager.withEraPlaces(four, FoundingRule.ALLIANCE, p.at(opening(1894), null, FL))
                .getPlaces(), "the Alliance keeps its own rule");

        EraProfile own = EraProfile.parse(BASE.replace("\"automaticPlaces\":2", "\"automaticPlaces\":2,"
                + "\"secondDivisionReElection\":4"), List.of("[" + event("sd", "1893-09-01",
                        set(SecondDivision.REELECTION, "2")) + "]"));
        assertEquals(4, ReElectionManager.withEraPlaces(four, "football-league-second", own.at(opening(1892), null, FL))
                .getPlaces());
        assertEquals(2, ReElectionManager.withEraPlaces(four, "football-league-second", own.at(opening(1893), null, FL))
                .getPlaces(), "the Second Division's own word wins");
        assertEquals(4, ReElectionManager.withEraPlaces(four, FL, own.at(opening(1893), null, FL)).getPlaces());
    }

    // ------------------------------------------------------------------------------- automatic promotion, in play

    private static final int FIRST = 16;
    private static final int SECOND = 12;

    private EngineTestWorld world;
    private League second;
    private CompetitionEdition fl;

    /** 1895-96 over in a world where automatic promotion came in 1895 ({@link #early()}). */
    private void build(long seed) {
        world = new EngineTestWorld(new Futtoboru(seed), FIRST + SECOND);
        world.league.setName("Football League");
        world.league.setDataId(FL);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(FIRST, FIRST + SECOND));
        for (int i = 0; i < world.clubs.size(); i++) {
            Club c = world.club(i);
            c.setCommittee(AnnualMeetingTests.committee(60, 4));
            c.getStadium().setDataId("ground-" + i);
        }
        second = new League();
        second.setId(world.game.getIdAllocator().nextId());
        second.setName("Football League Second Division");
        second.setDataId("football-league-second");
        second.setLevel(2);
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(second);
        for (int i = FIRST; i < FIRST + SECOND; i++) {
            Leagues.join(world.game, second, world.club(i));
        }
        ReElectionManager rm = world.authorityManager.getReElectionManager();
        rm.setRules(l -> "football-league-second".equals(l.getDataId()) ? ReElectionRule.of(null, l.getDataId())
                : new ReElectionRule(4, 1888, 1920, 7));
        rm.setSizes((l, d) -> null);
        rm.setDivisions((l, d) -> Divisions.NONE);
        rm.setCupHolder(year -> null);
        EraProfile era = early();
        world.authorityManager.getTestMatches().setPairs((l, d) -> TestMatches.pairsFromEra(era, d));
        world.authorityManager.getTestMatches().setAutomatic((l, y) -> TestMatches.automaticFromEra(era, y));
        fl = season(world.league, 0, FIRST);
        season(second, FIRST, SECOND);
        world.game.setGameDate(LocalDateTime.of(1896, 4, 18, 12, 0));
    }

    private CompetitionEdition season(League league, int from, int size) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(league.getName() + " 1895-96");
        e.setStartDate(LocalDateTime.of(1895, 9, 7, 0, 0));
        e.setEndDate(LocalDateTime.of(1896, 4, 18, 0, 0));
        int games = (size - 1) * 2;
        for (int i = 0; i < size; i++) {
            Club c = world.club(from + i);
            e.getParticipantClubsIds().add(c.getId());
            int points = Math.max(0, 2 * games - 4 - 3 * i);
            c.setMatchesPlayed(games);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(games - points / 2 - points % 2);
            c.setGoalsScored(50 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        league.getEditions().add(e);
        return e;
    }

    private List<Message> letters(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).toList();
    }

    @Test
    void automaticPromotionSwapsTheClubsWithNoMatchAndNoReElection() {
        build(7);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(15).getId());
        world.game.setOwner(owner);
        TestMatches tm = world.authorityManager.getTestMatches();
        assertEquals(TestMatches.DEFAULT_AUTOMATIC_PLACES, tm.automaticAfter(1895));
        assertEquals(0, tm.pairsAfter(1895), "no test matches once promotion is automatic");
        assertEquals(TestMatches.DEFAULT_AUTOMATIC_PLACES, tm.placesFor(world.league, opening(1896)));

        world.authorityManager.checkCompetitionsSchedule();

        TestMatchSeries s = fl.getTestMatches();
        assertNotNull(s);
        assertTrue(s.isAutomatic() && s.isApplied());
        assertEquals(2, s.getTies().size());
        for (TestMatchTie t : s.getTies()) {
            assertTrue(t.getMatchIds().isEmpty(), "no match is played");
        }
        for (Club c : world.clubs) {
            for (Match m : c.getScheduledMatches()) {
                assertFalse(m != null && m.isTestMatch(), "no test match scheduled");
            }
        }
        for (int i : new int[] { 14, 15 }) {
            assertTrue(Leagues.lists(second, world.club(i)), "the bottom two go down");
            assertFalse(Leagues.lists(world.league, world.club(i)));
        }
        for (int i : new int[] { 16, 17 }) {
            assertTrue(Leagues.lists(world.league, world.club(i)), "the top two come up");
        }
        assertTrue(Leagues.lists(second, world.club(18)), "third stays down");
        assertTrue(fl.getReElection() == null || fl.getReElection().getRetiringIds().isEmpty(),
                "the First Division's bottom clubs go down instead of seeking re-election");
        assertFalse(tm.blocks(world.league));
        assertNull(TestMatchReport.latest(world.game), "no test-match report for automatic promotion");
        List<Message> sent = letters(TestMatches.MSG_AUTOMATIC);
        assertEquals(2, sent.size(), "the news and the player's club's letter");
        assertTrue(sent.stream().anyMatch(m -> m.getPriority() == MessagePriority.URGENT));
        // FIX-SQUADTARGET: the player's letter says why, in period words: the rule and the table place
        String own = sent.stream().filter(m -> m.getPriority() == MessagePriority.URGENT).findFirst().orElseThrow()
                .getPlainTextMessage();
        assertTrue(own.contains("The League's rules send the bottom two down; you finished "), own);
        assertFalse(own.contains("move_why") || own.contains("{"), "never a raw key");
        assertTrue(own.matches("(?s).*you finished [a-z-]+ of [a-z-]+\\.\\s*"), "place in words: " + own);
    }
}
