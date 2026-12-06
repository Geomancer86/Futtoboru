package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * FIX-DIV3: the moves between the Second Division and the Third Division sections (each section's champion up, as
 * many of the Second's bottom clubs down, one into each section that lost a club, north to north), the levels the
 * sections take from their competition records (the Scottish League's own top level untouched), the era's dates
 * (the Second's re-election off from 1920-21; the 1920 throw-in and 1924 corner laws from the opening days), and the
 * rule measured against the real moves of 1920-21..1937-38 (test-only reference, D17).
 */
class ThirdDivisionTests extends BaseTest {

    private static final String NORTH = "football-league-third-north";
    private static final String SOUTH = "football-league-third-south";

    // ------------------------------------------------------------------------------------------------ the rule

    @Test
    void northernClubsFillNorthernSectionsOnePerSection() {
        // bottom club southern, the one above northern; sections listed south then north
        assertArrayEquals(new int[] { 0, 1 }, ThirdDivision.assign(List.of(51.4, 53.8), List.of(51.5, 53.9)));
        assertArrayEquals(new int[] { 1, 0 }, ThirdDivision.assign(List.of(51.4, 53.8), List.of(53.9, 51.5)));
        // both northern: the more northern goes north, the other fills the southern section's place
        assertArrayEquals(new int[] { 1, 0 }, ThirdDivision.assign(List.of(53.0, 53.4), List.of(53.9, 51.5)));
        // one section (1920-21): the bottom club goes there
        assertArrayEquals(new int[] { 0 }, ThirdDivision.assign(List.of(53.4), List.of(51.5)));
        // an unknown latitude takes the place left over
        assertArrayEquals(new int[] { 1, 0 }, ThirdDivision.assign(List.of(Double.NaN, 51.4), List.of(53.9, 51.5)));
        assertTrue(Double.isNaN(ThirdDivision.latitude("no-such-club")));
        assertEquals(53.41, ThirdDivision.latitude("stockport-county"), 1e-9);
    }

    /**
     * The rule against the real moves (staged research, third_division_moves_1920-39.json, checked against the next
     * season's tables): every relegated club whose section is known. Pure geography misses the clubs that history
     * sent "the wrong way"; keeping both sections whole misses the years both relegated clubs went to one section.
     */
    @Test
    void theRuleMatchesMostRealMoves() throws IOException {
        JsonValue rows;
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("fixdiv3/third_division_moves_1920-39.json")) {
            assertNotNull(in, "the research file");
            rows = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).get("rows");
        }
        int cases = 0;
        int hits = 0;
        List<String> misses = new ArrayList<>();
        for (JsonValue row = rows.child; row != null; row = row.next) {
            List<String> sections = new ArrayList<>();
            List<Double> sectionLat = new ArrayList<>();
            for (JsonValue p = row.get("promotedFromThird").child; p != null; p = p.next) {
                String from = p.getString("from");
                sections.add(from);
                sectionLat.add(from.endsWith("north") ? 54.0 : 51.5); // the North lies north of the South
            }
            List<String> clubs = new ArrayList<>();
            List<String> joined = new ArrayList<>();
            List<Double> lat = new ArrayList<>();
            for (JsonValue r = row.get("relegatedFromSecond").child; r != null; r = r.next) {
                clubs.add(r.getString("club"));
                joined.add(r.getString("joined", null));
                lat.add(ThirdDivision.latitude(r.getString("club")));
            }
            // the bottom club first, as the game lists them
            java.util.Collections.reverse(clubs);
            java.util.Collections.reverse(joined);
            java.util.Collections.reverse(lat);
            int[] to = ThirdDivision.assign(lat, sectionLat);
            for (int i = 0; i < clubs.size(); i++) {
                assertFalse(Double.isNaN(lat.get(i)), clubs.get(i) + " has a latitude");
                if (joined.get(i) == null) {
                    continue; // 1938-39: no next season
                }
                cases++;
                String got = sections.get(to[i]);
                String want = joined.get(i);
                if (want.equals(got) || ("third".equals(got) && want.startsWith("third"))) {
                    hits++;
                } else {
                    misses.add(row.getString("season") + " " + clubs.get(i) + " -> " + got + " (real " + want + ")");
                }
            }
        }
        System.out.println("FIX-DIV3 rule: " + hits + "/" + cases + " real moves; misses " + misses);
        assertEquals(35, cases, "the relegated clubs with a known section, 1920-21..1937-38");
        assertEquals(28, hits, "misses: " + misses);
    }

    // ------------------------------------------------------------------------------------------------ the era

    @Test
    void theSecondDivisionsReElectionEndsWith1920() {
        EraProfile real = EraRules.profile();
        assertEquals(4, real.at(LocalDate.of(1920, 8, 27), null, Leagues.FOOTBALL_LEAGUE)
                .getInt(SecondDivision.REELECTION));
        EraProfile.Resolved opening = real.at(LocalDate.of(1920, 8, 28), null, Leagues.FOOTBALL_LEAGUE);
        assertEquals(0, opening.getInt(SecondDivision.REELECTION));
        assertEquals(3, EraRules.divisions(opening));
        ReElectionRule four = ReElectionRule.of(null, SecondDivision.DATA_ID);
        assertEquals(4, ReElectionManager.withEraPlaces(four, SecondDivision.DATA_ID,
                real.at(LocalDate.of(1920, 5, 10), null, Leagues.FOOTBALL_LEAGUE)).getPlaces(), "the 1920 meeting");
        assertEquals(0, ReElectionManager.withEraPlaces(four, SecondDivision.DATA_ID,
                real.at(LocalDate.of(1921, 5, 10), null, Leagues.FOOTBALL_LEAGUE)).getPlaces(), "the 1921 meeting");
    }

    @Test
    void theThrowInAndCornerLawsStartOnTheOpeningDays() {
        EraProfile real = EraRules.profile();
        assertTrue(real.at(LocalDate.of(1920, 8, 27), null, Leagues.FOOTBALL_LEAGUE)
                .getBoolean("rules.offsideFromThrowIn"), "the eve of 1920-21");
        assertFalse(real.at(LocalDate.of(1920, 8, 28), null, Leagues.FOOTBALL_LEAGUE)
                .getBoolean("rules.offsideFromThrowIn"), "Sat 28 Aug 1920, the opening day");
        assertFalse(real.at(LocalDate.of(1924, 8, 29), null, Leagues.FOOTBALL_LEAGUE)
                .getBoolean("rules.goalFromCorner"), "the eve of 1924-25");
        assertTrue(real.at(LocalDate.of(1924, 8, 30), null, Leagues.FOOTBALL_LEAGUE)
                .getBoolean("rules.goalFromCorner"), "Sat 30 Aug 1924, the opening day");
    }

    // ------------------------------------------------------------------------------------------------ levels

    @Test
    void theSectionsTakeLevelThreeAndScotlandKeepsItsOwn() {
        assertEquals(Integer.valueOf(3), Leagues.pyramidLevel(NORTH));
        assertEquals(Integer.valueOf(3), Leagues.pyramidLevel(SOUTH));
        assertEquals(Integer.valueOf(3), Leagues.pyramidLevel(ThirdDivision.PREFIX));
        assertEquals(Integer.valueOf(1), Leagues.pyramidLevel("scottish-league"), "C2-17: the top of its own pyramid, scotland-sl");
        assertEquals(Integer.valueOf(1), Leagues.pyramidLevel(Leagues.FOOTBALL_LEAGUE)); // C2-05a: the top of england-fl
        EngineTestWorld w = new EngineTestWorld(new Futtoboru(3), 2);
        League north = new League();
        north.setDataId(NORTH);
        League scots = new League();
        scots.setDataId("scottish-league");
        assertEquals(3, Leagues.levelOf(w.game, north), "a save made before levels came from data");
        assertEquals(1, Leagues.levelOf(w.game, scots), "C2-17: level 1 of scotland-sl, not England's level 2");
        League second = new League();
        second.setDataId(SecondDivision.DATA_ID);
        second.setLevel(2);
        assertFalse(Leagues.mayApplyFrom(w.game, second, north), "a Second Division club never applies down");
        assertTrue(Leagues.mayApplyFrom(w.game, north, second));
    }

    // ------------------------------------------------------------------------------------------------ in play

    private EngineTestWorld world;
    private League second;
    private final List<League> sections = new ArrayList<>();

    /** First 4 (0-3), Second 6 (4-9), then sections of 4 by data id; 1925-26 over, tables final unless told. */
    private void build(String... sectionIds) {
        world = new EngineTestWorld(new Futtoboru(1925), 10 + 4 * sectionIds.length);
        world.league.setName("Football League");
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(4, world.clubs.size()));
        second = league(SecondDivision.DATA_ID, "Football League Second Division", 2, 4, 6);
        // the Second's bottom two: 8 northern (Stockport), 9 southern (Bristol City)
        world.club(8).setDataId("stockport-county");
        world.club(9).setDataId("bristol-city");
        String[] north = { "nelson", "barrow", "rochdale", "accrington-stanley" };
        String[] south = { "watford", "reading", "exeter-city", "luton-town" };
        for (int s = 0; s < sectionIds.length; s++) {
            int from = 10 + 4 * s;
            String[] towns = sectionIds[s].endsWith("north") ? north : south;
            for (int i = 0; i < 4; i++) {
                world.club(from + i).setDataId(towns[i]);
            }
            sections.add(league(sectionIds[s], sectionIds[s], 3, from, 4));
        }
        world.game.setGameDate(LocalDateTime.of(1926, 5, 3, 12, 0));
    }

    private League league(String dataId, String name, int level, int from, int size) {
        League l = new League();
        l.setId(world.game.getIdAllocator().nextId());
        l.setName(name);
        l.setDataId(dataId);
        l.setLevel(level);
        l.setRules(CompetitionRules.createHistoricalRules());
        l.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(l);
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(name + " 1925-26");
        e.setStartDate(LocalDateTime.of(1925, 8, 29, 0, 0));
        e.setEndDate(LocalDateTime.of(1926, 5, 1, 0, 0));
        List<LeagueStandingRow> table = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Club c = world.club(from + i);
            Leagues.join(world.game, l, c);
            e.getParticipantClubsIds().add(c.getId());
            table.add(LeagueStandingRow.of(i + 1, c));
        }
        e.setFinalStandings(table);
        l.getEditions().add(e);
        return l;
    }

    private ThirdDivision third() {
        return world.authorityManager.getThirdDivision();
    }

    private List<Message> letters() {
        return world.game.getAllMessages().stream().filter(m -> ThirdDivision.MSG_MOVES.equals(m.getMessageType()))
                .toList();
    }

    @Test
    void eachChampionGoesUpAndTheBottomTwoGoDownNorthAndSouth() {
        build(SOUTH, NORTH); // listed south first: the pairing goes by geography, not by order
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(9).getId());
        world.game.setOwner(owner);
        League south = sections.get(0);
        League north = sections.get(1);
        assertTrue(third().blocks(second), "the moves stand between the Second's season and its next");
        assertTrue(third().blocks(north));
        assertFalse(third().blocks(world.league), "not the First Division's business");

        third().daily(world.game.getGameDate());

        assertTrue(Leagues.lists(second, world.club(10)), "the South's champion goes up");
        assertTrue(Leagues.lists(second, world.club(14)), "the North's champion goes up");
        assertTrue(Leagues.lists(north, world.club(8)), "Stockport goes to the North");
        assertTrue(Leagues.lists(south, world.club(9)), "Bristol City goes to the South");
        assertTrue(Leagues.lists(second, world.club(7)), "fourth from bottom stays");
        assertEquals(6, second.getLeagueClubs().size());
        assertEquals(4, north.getLeagueClubs().size());
        assertEquals(4, south.getLeagueClubs().size());
        assertTrue(Leagues.inTwoLeagues(world.game).isEmpty());
        TestMatchSeries s = second.getEditions().get(0).getTestMatches();
        assertNotNull(s);
        assertTrue(s.isAutomatic() && s.isApplied());
        assertFalse(third().blocks(second));
        assertFalse(third().blocks(north));
        assertEquals(2, letters().size(), "the news and the player's club's letter");

        third().daily(world.game.getGameDate().plusDays(1));
        assertEquals(6, second.getLeagueClubs().size(), "made once");
    }

    @Test
    void oneSectionIn1920SendsOneUpAndTakesTheBottomClub() {
        build(ThirdDivision.PREFIX);
        League only = sections.get(0);
        ReElection vote = new ReElection();
        vote.getRetiringIds().add(world.club(9).getId());
        vote.getRetiringIds().add(world.club(8).getId());
        second.getEditions().get(0).setReElection(vote);

        third().daily(world.game.getGameDate());

        assertTrue(Leagues.lists(second, world.club(10)), "the champion goes up");
        assertTrue(Leagues.lists(only, world.club(9)), "the bottom club goes down");
        assertTrue(Leagues.lists(second, world.club(8)), "one down for one up");
        assertFalse(vote.getRetiringIds().contains(world.club(9).getId()), "its place is decided, no vote");
        assertTrue(vote.getRetiringIds().contains(world.club(8).getId()));
    }

    @Test
    void nothingMovesWhileASectionIsStillPlaying() {
        build(NORTH, SOUTH);
        sections.get(1).getEditions().get(0).setFinalStandings(new ArrayList<>());
        third().daily(world.game.getGameDate());
        assertNull(second.getEditions().get(0).getTestMatches());
        assertTrue(Leagues.lists(second, world.club(8)));
        assertTrue(third().blocks(second), "the Second waits for the sections");
    }

    @Test
    void noSectionNoMoves() {
        build();
        third().daily(world.game.getGameDate());
        assertNull(second.getEditions().get(0).getTestMatches());
        assertFalse(third().blocks(second), "before 1920 the Second goes on as it was");
    }
}
