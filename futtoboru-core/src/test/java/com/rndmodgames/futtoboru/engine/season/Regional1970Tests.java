package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG67-28 (D85, RB3-ARG-REGALL): the Torneo Regional 1970 as printed: 18 clubs over four two-legged knockout stages
 * (8 in the first, 8 more join the second, 2 more the third, then a final stage of two ties), no groups; the final
 * stage's winners enter the Nacional; Talleres (Cordoba) takes its Nacional place by a tie with Belgrano.
 */
@Tag("slow") // loads the 1967 start's data, ~10 s
class Regional1970Tests extends BaseTest {

    private static final String REGIONAL = "argentine-torneo-regional";
    private static final String NACIONAL = "argentine-nacional";
    private static final String SAN_JUAN = "club-atletico-san-martin-san-juan";
    private static final String JUJUY = "gimnasia-y-esgrima-de-jujuy";
    private static final String TALLERES = "talleres-cordoba";
    private static final String BELGRANO = "club-atletico-belgrano";

    /** each stage's printed winners (RSSSF argint70) */
    private static final List<Set<String>> PRINTED = List.of(
            Set.of("racing-trelew", "all-boys-santa-rosa", "americo-tesorieri-la-rioja", "bartolome-mitre-posadas"),
            Set.of("all-boys-santa-rosa", "americo-tesorieri-la-rioja", "club-atletico-patronato",
                    "central-norte-argentino-chaco", JUJUY, "juventud-antoniana-salta"),
            Set.of("all-boys-santa-rosa", SAN_JUAN, "club-atletico-patronato", JUJUY),
            Set.of(SAN_JUAN, JUJUY));

    private static void load() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
    }

    private static Long id(String dataId) {
        Club c = DatabaseLoader.getInstance().getClubByDataId(dataId);
        assertNotNull(c, dataId + " is a club of the world");
        return c.getId();
    }

    private static String dataId(Long id) {
        for (Club c : DatabaseLoader.getInstance().getClubs()) {
            if (id.equals(c.getId())) {
                return c.getDataId();
            }
        }
        return null;
    }

    @Test
    void theEighteenEntrantsJoinAtTheirPrintedStage() {
        load();
        Qualification.Rule row = Qualification.at(REGIONAL, 1970);
        RegionalBracket b = RegionalBracket.at(REGIONAL, 1970);
        assertNotNull(b, "1970 is a bracket");
        assertEquals(4, b.stages());
        assertEquals(2, b.legs());
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        List<List<Long>> entrants = b.entrants(row, Regional1970Tests::id, picks);
        assertEquals(List.of(8, 8, 2, 0), entrants.stream().map(List::size).toList(), "8, then 8 more, then 2 more");
        assertEquals(18, picks.size(), "18 distinct clubs, every one in the world");
        assertTrue(entrants.get(0).contains(id("sol-de-mayo-viedma")) && entrants.get(0).contains(id("americo-tesorieri-la-rioja")),
                "the two first-stage clubs this card added");
        assertEquals(List.of(id("rosario-puerto-belgrano-punta-alta"), id(SAN_JUAN)), entrants.get(2));
        assertTrue(row.edges().stream().noneMatch(e -> e.stage() != null && e.stage().startsWith("G")), "no groups");
        assertEquals(2, Qualification.at(NACIONAL, 1970).edges(Qualification.STAGE).stream()
                .filter(e -> REGIONAL.equals(e.competition())).findFirst().orElseThrow().count());
    }

    @Test
    void theDrawPairsTheTiesAsPrintedAndHistoryGivesItsTwoWinners() {
        load();
        RegionalBracket b = RegionalBracket.at(REGIONAL, 1970);
        List<List<Long>> entrants = b.entrants(Qualification.at(REGIONAL, 1970), Regional1970Tests::id, new LinkedHashMap<>());
        List<String> ties = new ArrayList<>();
        int[] stage = { 0 };
        int[] seen = { 0 };
        int[] sizes = { 4, 6, 4, 2 };
        List<Long> winners = b.play(entrants, (h, a) -> {
            if (seen[0] == sizes[stage[0]]) {
                stage[0]++;
                seen[0] = 0;
            }
            seen[0]++;
            ties.add(dataId(h) + " v " + dataId(a));
            return PRINTED.get(stage[0]).contains(dataId(h)) ? h : a;
        });
        assertEquals(List.of("racing-trelew v conferpet-chubut", "sol-de-mayo-viedma v all-boys-santa-rosa",
                "estudiantes-san-luis v americo-tesorieri-la-rioja", "lipton-corrientes v bartolome-mitre-posadas",
                "all-boys-santa-rosa v racing-trelew", "americo-tesorieri-la-rioja v independiente-neuquen",
                "bartolome-mitre-posadas v club-atletico-patronato", "central-norte-argentino-chaco v sportivo-patria-formosa",
                "club-atletico-central-cordoba-santiago-del-estero v gimnasia-y-esgrima-de-jujuy",
                "sarmiento-catamarca v juventud-antoniana-salta",
                "rosario-puerto-belgrano-punta-alta v all-boys-santa-rosa", SAN_JUAN + " v americo-tesorieri-la-rioja",
                "central-norte-argentino-chaco v club-atletico-patronato", "juventud-antoniana-salta v " + JUJUY,
                SAN_JUAN + " v all-boys-santa-rosa", "club-atletico-patronato v " + JUJUY), ties);
        assertEquals(List.of(id(SAN_JUAN), id(JUJUY)), winners);
        // a world that does not play it (the foreign digest): history's winners take their ties (D17)
        assertEquals(List.of(id(SAN_JUAN), id(JUJUY)), b.historyWinners(entrants, Regional1970Tests::id));
    }

    @Test
    void aClubOutsideTheWorldGivesAWalkover() {
        List<Long[]> pairs = RegionalBracket.pairs("W2 W1 W3 E1", List.of(1L, 2L, 3L), new ArrayList<>(List.of(4L)));
        assertEquals(List.of(2L, 1L), List.of(pairs.get(0)));
        assertEquals(List.of(3L, 4L), List.of(pairs.get(1)));
        List<Long> slots = new ArrayList<>();
        slots.add(null);
        slots.add(7L);
        RegionalBracket b = new RegionalBracket(2, false, List.of(""), List.of());
        assertEquals(List.of(7L), b.play(List.of(slots), (h, a) -> h), "the missing club's opponent goes through");
    }

    @Test
    void theWorldPlaysTheBracketAndItsWinnersAndTalleresEnterTheNacional() {
        load();
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDate.of(1970, 3, 1).atStartOfDay());
        List<Club> clubs = new ArrayList<>();
        for (Club c : DatabaseLoader.getInstance().getClubs()) {
            c.setScheduledMatches(new ArrayList<>());
            c.setPlayedMatches(new ArrayList<>());
            clubs.add(c);
        }
        game.setAllClubs(clubs);
        Competition record = SplitYear.competition(game, REGIONAL);
        RegionalBracket b = RegionalBracket.at(REGIONAL, 1970);
        Function<String, Long> club = d -> {
            Club c = DatabaseLoader.getInstance().getClubByDataId(d);
            return c != null ? c.getId() : null;
        };
        RandomSource random = RandomSource.seeded(1970L);
        LocalDate by = LocalDate.of(1970, 9, 6);
        int[] matches = { 8, 12, 8, 4 };
        for (int s = 0; s < 4; s++) {
            assertFalse(b.step(game, record, Qualification.at(REGIONAL, 1970), 1970, by, club, random),
                    "stage " + (s + 1) + " is to be played");
            List<Match> legs = scheduled(game, RegionalBracket.PATH + (s + 1) + "T");
            assertEquals(matches[s], legs.size(), "stage " + (s + 1) + ": two legs a tie");
            for (Match m : legs) {
                assertEquals(java.time.DayOfWeek.SUNDAY, m.getMatchDateTime().getDayOfWeek());
                assertTrue(m.getMatchDateTime().toLocalDate().isBefore(by));
            }
            score(legs, PRINTED.get(s));
        }
        assertTrue(b.step(game, record, Qualification.at(REGIONAL, 1970), 1970, by, club, random), "decided");
        CompetitionEdition ed = SplitYear.regionalOf(game, REGIONAL, 1970);
        assertEquals(18, ed.getFinalStandings().size(), "every club in the standings");
        Match mitre = scheduled(game, RegionalBracket.PATH + "2T3L2").get(0);
        assertNotNull(mitre.getShootoutHome(), "a level aggregate went to kicks (Mitre v Patronato 0-0, 2-2)");
        Map<String, List<Long>> winners = SplitYear.regionalWinners(game, NACIONAL, 1970);
        assertEquals(List.of(id(SAN_JUAN), id(JUJUY)), winners.get(REGIONAL), "the final stage's winners, as printed");
        for (CupSection s : ed.getSections()) {
            assertEquals(2, s.getRows().size(), "a final-stage tie: winner, then loser");
        }
        // the Nacional 1970 takes the two winners and Talleres, who beats Belgrano in the Cordoba tie
        CompetitionEdition metro = new CompetitionEdition();
        List<Long> ids = new ArrayList<>();
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            ids.add(900_000L + i);
            rows.add(LeagueStandingRow.of(i + 1, 900_000L + i, 40, 0, 0, 0, 30 - i, 20, 60 - 2 * i));
        }
        CupSection one = new CupSection(1, ids, 2, 1);
        one.setRows(rows);
        metro.setSections(List.of(one));
        List<Long> nac = SplitYear.nacionalClubs(metro, "argentine-metropolitano", SplitYear.nacionalRule(NACIONAL, 1970),
                1970, 20, club, List.of(900_012L, 900_013L), winners);
        assertTrue(nac.contains(id(SAN_JUAN)) && nac.contains(id(JUJUY)), "the Regional's winners");
        assertTrue(nac.contains(id(TALLERES)), "Talleres, by the Cordoba tie");
        assertFalse(nac.contains(id(BELGRANO)), "Belgrano lost the Cordoba tie");
        assertTrue(nac.contains(id("kimberley-mar-del-plata")), "Kimberley keeps its plaza fija");
        Set<Long> outRegional = new HashSet<>(ed.getParticipantClubsIds());
        outRegional.removeAll(List.of(id(SAN_JUAN), id(JUJUY)));
        assertTrue(nac.stream().noneMatch(outRegional::contains), "no club beaten in the Regional");
    }

    @Test
    void talleresEntersByAPlayOffNotAFixedPlace() {
        load();
        Qualification.Rule n70 = Qualification.at(NACIONAL, 1970);
        assertTrue(n70.edges(Qualification.FIXED).stream().noneMatch(e -> e.clubs().contains(TALLERES)), "not FIXED");
        Qualification.Edge tie = n70.edges(Qualification.PLAYOFF).stream().filter(e -> e.clubs().contains(TALLERES))
                .findFirst().orElseThrow();
        assertEquals(List.of(TALLERES, BELGRANO), tie.clubs(), "history's holder first (D17)");
        assertEquals("route_story_cordoba_1970", tie.story());
        assertEquals(List.of(TALLERES), tie.storyClubs());
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** a tie's legs scored so the printed winner goes through (the kicks ties level, the Mitre tie left to the engine) */
    private static void score(List<Match> legs, Set<String> printed) {
        Map<String, List<Match>> ties = new LinkedHashMap<>();
        for (Match m : legs) {
            String path = m.getBracketPath();
            ties.computeIfAbsent(path.substring(0, path.indexOf('L')), k -> new ArrayList<>()).add(m);
        }
        for (List<Match> tie : ties.values()) {
            Match first = tie.get(0);
            Match second = tie.get(1);
            boolean homeWins = printed.contains(dataId(first.getHomeClubId()));
            String pair = dataId(first.getHomeClubId()) + dataId(first.getAwayClubId());
            if (pair.contains("mitre") && pair.contains("patronato")) {
                set(first, 0, 0);
                set(second, 2, 2); // history: Patronato on kicks; here the engine's kicks decide
                continue;
            }
            if (pair.contains("san-martin-san-juan") && pair.contains("all-boys")
                    || pair.contains("rosario-puerto-belgrano") || pair.contains("sportivo-patria")
                    || pair.contains("central-cordoba-santiago")) { // level ties, kicks as printed
                set(first, 1, 1);
                set(second, 1, 1);
                second.setShootout(homeWins ? 0 : 3, homeWins ? 3 : 0); // the second leg's home is the first leg's away
                continue;
            }
            set(first, homeWins ? 2 : 0, homeWins ? 0 : 2);
            set(second, 1, 1);
        }
    }

    private static void set(Match m, int home, int away) {
        m.setHomeGoals(home);
        m.setAwayGoals(away);
        m.setIsPlayed(true);
    }

    private static List<Match> scheduled(SaveGame game, String prefix) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getBracketPath() != null && m.getBracketPath().startsWith(prefix)) {
                    out.putIfAbsent(m.getId(), m);
                }
            }
        }
        List<Match> list = new ArrayList<>(out.values());
        list.sort(Comparator.comparing(Match::getBracketPath));
        return list;
    }
}
