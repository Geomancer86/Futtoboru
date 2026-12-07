package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.recruitment.Agent;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ENG65-AGENTS: a 1965 English or Scottish club hears from the 1960s agents (never an 1888 Scotch agent), the 1888
 * England career keeps its four Scotch agents, and a 1965 club reads its region's 1960s paper, not the fallback.
 */
@Tag("slow")
class EnglandAgents1965Tests extends BaseTest {

    private static final LocalDateTime MAY_1965 = LocalDateTime.of(1965, 5, 1, 0, 0);
    private static final LocalDateTime MAY_1888 = LocalDateTime.of(1888, 5, 1, 0, 0);
    private static final List<String> NEW_AGENTS = List.of("agent-newcastle-atkinson", "agent-manchester-harris",
            "agent-birmingham-hall", "agent-bristol-baker", "agent-glasgow-fraser", "agent-aberdeen-mclean");

    @BeforeAll
    static void load1965() {
        DatabaseLoader.chooseStartSeason("1965-66");
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterAll
    static void reset() {
        EraRules.useGame(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame career(int season, LocalDateTime start, String... countries) {
        SaveGame game = new SaveGame();
        List<Country> selected = new ArrayList<>();
        for (String id : countries) {
            selected.add(DatabaseLoader.getInstance().getCountryByDataId(id));
        }
        game.setSelectedCountries(selected);
        CandidatePools.build(game, season, start, RandomSource.seeded(season));
        return game;
    }

    private static Club club(String dataId, String country) {
        Club c = new Club(dataId);
        c.setDataId(dataId);
        c.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        return c;
    }

    private static List<String> agentIds(SaveGame game, Club club, LocalDateTime day) {
        return CandidateSources.agentsFor(game, club, day).stream().map(Agent::dataId).toList();
    }

    @Test
    void a1965EnglishClubGetsOnlyThe1960sAgents() {
        SaveGame game = career(1965, MAY_1965, "england", "scotland");
        List<String> ids = agentIds(game, club("preston-north-end", "england"), MAY_1965);
        assertFalse(ids.isEmpty());
        assertTrue(NEW_AGENTS.containsAll(ids), ids.toString());
        assertFalse(ids.stream().anyMatch(i -> i.contains("mcintyre") || i.contains("rankin") || i.contains("gillies")
                || i.contains("forbes")), ids.toString());
        // AI clubs take the same path (D31): the agents depend on the club's country and the game, not on who plays it
        assertEquals(ids, agentIds(game, club("aston-villa", "england"), MAY_1965));
        assertEquals(ids, agentIds(game, club("cardiff-city", "wales"), MAY_1965));
    }

    @Test
    void a1965ScottishClubGetsOnlyThe1960sAgents() {
        SaveGame game = career(1965, MAY_1965, "england", "scotland");
        List<String> ids = agentIds(game, club("celtic", "scotland"), MAY_1965);
        assertFalse(ids.isEmpty());
        assertTrue(NEW_AGENTS.containsAll(ids), ids.toString());
        assertTrue(ids.contains("agent-glasgow-fraser") && ids.contains("agent-aberdeen-mclean"), ids.toString());
        assertFalse(ids.stream().anyMatch(i -> i.contains("mcintyre")), ids.toString());
        Set<String> regions = Set.of("north-east-65", "lancashire-65", "west-midlands-65", "south-west-65",
                "west-scotland-65", "north-scotland-65");
        for (Agent a : CandidateSources.agentsFor(game, club("celtic", "scotland"), MAY_1965)) {
            assertTrue(regions.contains(a.region()), a.dataId());
            assertEquals(Set.of("england", "scotland", "wales"), Set.copyOf(a.clubCountries()), a.dataId());
        }
    }

    @Test
    void the1888EnglandCareerKeepsItsFourScotchAgents() {
        SaveGame england = career(1888, MAY_1888, "england");
        assertEquals(List.of("agent-glasgow-mcintyre", "agent-glasgow-rankin", "agent-dumbarton-gillies",
                "agent-edinburgh-forbes"), agentIds(england, club("preston-north-end", "england"), MAY_1888));
    }

    @Test
    void a1965ClubReadsItsRegionsPaperAndNotTheFallback() {
        SaveGame g65 = new SaveGame();
        g65.setCandidatePoolSeason(1965);
        Press press = DatabaseLoader.getInstance().getPress();
        EraRules.useGame(g65);
        assertEquals("red-rose-football-final", WeeklyPaper.paperOf(club("preston-north-end", "england"), press).id());
        assertEquals("midland-saturday-football-mail", WeeklyPaper.paperOf(club("aston-villa", "england"), press).id());
        assertEquals("metropolitan-saturday-final", WeeklyPaper.paperOf(club("royal-arsenal", "england"), press).id());
        assertEquals("scottish-saturday-sports-post", WeeklyPaper.paperOf(club("celtic", "scotland"), press).id());
        // every 1965 region has a paper of its own
        for (String region : EnglandPools1965Tests.UK65) {
            assertTrue(press.forRegion(region).regions().contains(region), region);
        }
        // only the papers of the era are printed: no 1888 paper among a 1965 club's
        List<String> printed = WeeklyPaper.pressOf(club("preston-north-end", "england"), press).all().stream()
                .map(Press.Paper::id).toList();
        assertFalse(printed.contains("mill-towns-pioneer"), printed.toString());
        assertTrue(printed.contains("red-rose-football-final"), printed.toString());
        assertTrue(printed.contains("northern-football-gazette"), "the fallback stays");
    }

    @Test
    void the1888PaperOfAClubIsStillThe1888PaperAndNoneOfThe1960sPrint() {
        SaveGame g88 = new SaveGame();
        g88.setCandidatePoolSeason(1888);
        Press press = DatabaseLoader.getInstance().getPress();
        EraRules.useGame(g88);
        assertEquals("mill-towns-pioneer", WeeklyPaper.paperOf(club("preston-north-end", "england"), press).id());
        List<String> printed = WeeklyPaper.pressOf(club("preston-north-end", "england"), press).all().stream()
                .map(Press.Paper::id).toList();
        assertTrue(printed.contains("mill-towns-pioneer"), printed.toString());
        assertFalse(printed.contains("red-rose-football-final"), printed.toString());
        assertNotNull(DatabaseLoader.getInstance().getPress().byId("ulster-football-sun"));
    }
}
