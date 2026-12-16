package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-NAC67-H (D85 "exactly as sourced", D80): Argentina's Primera B 1967 is two zones ending 5 August and 1968 one
 * round robin ending 14 July (competition {@code stages} data, RSSSF arg2-67/arg2-68), so the Reclasificatorio's
 * entrants (the first two of each 1967 zone) are known in time for its sourced 13 August opening.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixNac67HTests extends BaseTest {

    private static final String B = "argentine-primera-b";

    private EngineTestWorld world(int clubs, int year, List<String> dataIds) {
        EngineTestWorld w = new EngineTestWorld(application, clubs);
        w.league.setDataId(B);
        w.league.setCountryDataId("argentina");
        for (int i = 0; i < clubs; i++) {
            w.club(i).setDataId(dataIds != null ? dataIds.get(i) : "club-" + i);
        }
        CompetitionEdition e = new CompetitionEdition();
        e.setId(w.game.getIdAllocator().nextId());
        e.setName("Primera B " + year);
        e.setStartDate(LocalDateTime.of(year, 3, 1, 0, 0));
        e.setEndDate(LocalDateTime.of(year, 12, 20, 0, 0));
        w.league.getEditions().add(e);
        return w;
    }

    @Test
    void theDatedFormatsAreTheSourcedOnes() {
        GameData data = GameData.loadDefault();
        LeagueFormat.Stage s67 = LeagueFormat.of(data, B, 1967);
        assertEquals(2, s67.groups());
        assertEquals(2, s67.legs());
        assertEquals(LocalDate.of(1967, 8, 5), s67.closes());
        LeagueFormat.Stage s68 = LeagueFormat.of(data, B, 1968);
        assertEquals(1, s68.groups());
        assertEquals(1, s68.legs(), "one round robin");
        assertEquals(LocalDate.of(1968, 7, 14), s68.closes());
        assertEquals(LeagueFormat.Stage.NONE, LeagueFormat.of(data, B, 1969), "no block: as before");
        assertEquals(LeagueFormat.Stage.NONE, LeagueFormat.of(data, "argentine-primera-c", 1967));
    }

    @Test
    void theLinkTakesTheFirstTwoOfEachZoneAndTheReclasificatorioOpensOnItsDate() {
        GameData data = GameData.loadDefault();
        PyramidSeason.Link link = null;
        for (PyramidSeason.Link l : Pyramids.read(data.all(GameData.PYRAMID)).get("argentina-afa").links()) {
            if (l.holdsIn(1967) && l.upper() != null && l.upper() == 1 && l.lower() != null && l.lower() == 2) {
                link = l;
            }
        }
        PyramidSeason.Mechanism m = ReclassificationStage.of(link);
        assertEquals(List.of(1, 2), m.lowerPlaces());
        CompetitionEdition upper = new CompetitionEdition();
        upper.setSections(new ArrayList<>(List.of(zone(1, 100, 11), zone(2, 200, 11))));
        CompetitionEdition lower = new CompetitionEdition();
        lower.setSections(new ArrayList<>(List.of(zone(1, 300, 10), zone(2, 400, 11))));
        assertEquals(List.of(108L, 109L, 110L, 208L, 209L, 210L, 300L, 301L, 400L, 401L),
                ReclassificationStage.entrants(upper, lower, m), "9th-11th of the Metropolitano zones, 1st-2nd of B's");
        ReclassificationStage.Window w = ReclassificationStage.window(data, "argentine-reclasificatorio", 1967);
        List<LocalDate> days = ReclassificationStage.days(new SaveGame(), List.of(), LocalDate.of(1967, 8, 6), 18, w);
        assertEquals(LocalDate.of(1967, 8, 13), days.get(0), "formed by 6 August: opens on its data date");
    }

    private static CupSection zone(int number, long first, int n) {
        List<Long> ids = new ArrayList<>();
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(first + i);
            rows.add(LeagueStandingRow.of(i + 1, first + i, 20, 0, 0, 0, 0, 0, 40 - i));
        }
        CupSection s = new CupSection(number, ids, 2, 2);
        s.setRows(rows);
        return s;
    }

    @Test
    void sourcedZonesOf1967PlayHomeAndAwayAndEndByFiveAugust() {
        List<String> ids = new ArrayList<>(List.of("club-atletico-tigre", "club-atletico-los-andes",
                "deportivo-italiano-buenos-aires", "arsenal-de-sarandi", "villa-dalmine", "club-atletico-sarmiento-junin",
                "excursionistas-buenos-aires", "club-atletico-san-telmo", "talleres-remedios-de-escalada", "all-boys",
                "club-atletico-defensores-de-belgrano", "club-almagro", "club-deportivo-moron", "club-almirante-brown",
                "argentino-de-quilmes", "estudiantes-buenos-aires", "club-atletico-temperley", "sportivo-dock-sud",
                "nueva-chicago", "central-cordoba-rosario", "club-el-porvenir"));
        EngineTestWorld w = world(21, 1967, ids);
        LocalDateTime start = LocalDateTime.of(1967, 3, 1, 0, 0);
        List<Match> fixtures = new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league, start,
                start.plusMonths(9));
        assertEquals(90 + 110, fixtures.size(), "zone A 10 clubs and zone B 11, home and away (RSSSF: 200 matches)");
        LocalDateTime last = fixtures.stream().map(Match::getMatchDateTime).max(LocalDateTime::compareTo).get();
        LocalDateTime first = fixtures.stream().map(Match::getMatchDateTime).min(LocalDateTime::compareTo).get();
        assertFalse(last.toLocalDate().isAfter(LocalDate.of(1967, 8, 5)), "zones finish by 5 August, not in December: " + last);
        assertFalse(first.toLocalDate().isBefore(LocalDate.of(1967, 3, 4)), "from the sourced 4 March: " + first);
        List<CupSection> sections = LeagueSections.sections(w.league, start.plusDays(10));
        assertEquals(2, sections.size());
        assertEquals(10, sections.get(0).getClubIds().size());
        assertEquals(11, sections.get(1).getClubIds().size());
        assertEquals(LeagueSections.PLAY_OFF, w.league.getEditions().get(0).getSectionChampionRule());
    }

    @Test
    void aRolledSeasonDealsTwoZonesAndTheNext1968IsOneRoundRobinEndingInJuly() {
        EngineTestWorld w = world(21, 1967, null);
        LocalDateTime start = LocalDateTime.of(1967, 3, 1, 0, 0);
        List<Match> fixtures = new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league, start,
                start.plusMonths(9));
        assertEquals(90 + 110, fixtures.size(), "no data zone lists: two zones of 11 and 10 dealt in a snake");
        assertFalse(fixtures.stream().map(Match::getMatchDateTime).max(LocalDateTime::compareTo).get().toLocalDate()
                .isAfter(LocalDate.of(1967, 8, 5)));

        EngineTestWorld w68 = world(19, 1968, null);
        LocalDateTime start68 = LocalDateTime.of(1968, 3, 1, 0, 0);
        List<Match> one = new LeagueFixtureGenerator(w68.game).generateLeagueFixtures(w68.league, start68,
                start68.plusMonths(9));
        assertEquals(171, one.size(), "19 clubs, each pair once (RSSSF arg2-68: 171 matches)");
        LocalDate last = one.stream().map(Match::getMatchDateTime).max(LocalDateTime::compareTo).get().toLocalDate();
        assertFalse(last.isAfter(LocalDate.of(1968, 7, 14)), "ends by 14 July: " + last);
        assertNotNull(w68.league.getEditions().get(0));
        assertTrue(LeagueSections.sections(w68.league, start68.plusDays(10)).isEmpty(), "one table");
    }
}
