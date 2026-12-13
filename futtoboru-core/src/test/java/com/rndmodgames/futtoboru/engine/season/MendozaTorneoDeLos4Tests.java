package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.RouteGoalState;
import com.rndmodgames.futtoboru.engine.committee.RouteGoals;
import com.rndmodgames.futtoboru.engine.cup.MiniTournament;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.cup.QualificationWorld;
import com.rndmodgames.futtoboru.engine.cup.RouteGoal;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG67-23 (D85, RB3-ARG-MZA-CBA): the Liga Mendocina's Regional place 1968 is earned by the sourced route: the top
 * four of the Liga after round 15 bar the reigning champion play the Torneo de los 4 (goal difference breaks ties), its
 * winner meets the 1967 champion over two legs, and that winner enters Regional group C; AI clubs alike. A world that
 * plays no Torneo sends history's winner (D17); while it is still to be played the group waits.
 */
@Tag("slow") // loads the 1967 start's data, ~10 s
class MendozaTorneoDeLos4Tests extends BaseTest {

    private static final String REGIONAL = "argentine-torneo-regional";
    private static final String NACIONAL = "argentine-nacional";
    private static final String LIGA = "liga-mendocina-primera";
    private static final String T4 = "liga-mendocina-torneo-de-los-4";
    private static final String T4B = "liga-mendocina-segundo-torneo-de-los-4";
    private static final String IR = "club-sportivo-independiente-rivadavia";
    private static final String GODOY = "godoy-cruz-antonio-tomba";
    private static final String ARGENTINO = "atletico-argentino-mendoza";
    private static final String SAN_MARTIN = "club-atletico-san-martin-mendoza";
    private static final String PALMIRA = "atletico-palmira-mendoza";
    private static final String HURACAN = "huracan-las-heras-mendoza";
    private static final String GIMNASIA = "gimnasia-y-esgrima-de-mendoza";

    private static void load() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
    }

    private static Long id(String dataId) {
        return DatabaseLoader.getInstance().getClubByDataId(dataId).getId();
    }

    /** a world whose only outcome is the Torneo de los 4 of 1968: decided (a winner), pending, or not played */
    private record World(Long winner, boolean pending) implements Qualification.Outcomes {
        @Override
        public Long holder(String competition, LocalDate by) {
            return null;
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return Set.of();
        }

        @Override
        public Long club(String dataId) {
            var c = DatabaseLoader.getInstance().getClubByDataId(dataId);
            return c != null ? c.getId() : null;
        }

        @Override
        public String town(Long club) {
            return null;
        }

        @Override
        public Long seasonWinner(String competition, int seasonYear) {
            return T4.equals(competition) && seasonYear == 1968 ? winner : null;
        }

        @Override
        public boolean seasonPending(String competition, int seasonYear) {
            return T4.equals(competition) && seasonYear == 1968 && pending;
        }
    }

    @Test
    void theRowsReadTheTorneoForTheRegionalAndNacionalPlaces() {
        load();
        Qualification.Rule r = Qualification.at(REGIONAL, 1968);
        Qualification.Edge edge = r.edges(Qualification.PLAYOFF).stream().filter(Qualification::miniPlayoff)
                .findFirst().orElse(null);
        assertNotNull(edge, "the Regional 1968 reads the Torneo de los 4");
        assertEquals(T4, edge.competition());
        assertEquals("GC", edge.stage());
        assertFalse(RouteGoal.enteredBy(List.of(r), IR).contains(REGIONAL), "Independiente Rivadavia is not invited");
        for (int y : new int[] { 1969, 1971 }) {
            assertTrue(Qualification.at(REGIONAL, y).edges(Qualification.PLAYOFF).stream()
                    .anyMatch(e -> Qualification.miniPlayoff(e) && T4.equals(e.competition())), "Regional " + y);
        }
        Qualification.Rule n70 = Qualification.at(NACIONAL, 1970);
        assertTrue(n70.edges(Qualification.PLAYOFF).stream().anyMatch(e -> T4.equals(e.competition())));
        assertFalse(n70.edges(Qualification.FIXED).stream().anyMatch(e -> e.clubs().contains(GIMNASIA)),
                "Gimnasia's 1970 plaza is earned, not fixed");
        Qualification.Edge n72 = Qualification.at(NACIONAL, 1972).edges(Qualification.PLAYOFF).stream()
                .filter(Qualification::miniPlayoff).findFirst().orElse(null);
        assertNotNull(n72);
        assertEquals(T4B, n72.competition());
        assertEquals(1971, Qualification.miniSeason(n72, 1972), "the 1972 place is the second Torneo of 1971");

        MiniTournament m = MiniTournament.at(T4, 1968);
        assertEquals(LIGA, m.league());
        assertEquals(15, m.afterRound());
        assertEquals(4, m.places());
        assertTrue(m.previousChampion());
        assertEquals(18, MiniTournament.at(T4, 1971).afterRound());
        assertFalse(MiniTournament.at(T4B, 1971).midSeason(), "the second Torneo reads the final table");
    }

    @Test
    void theGroupTakesTheWinnerWaitsWhilePendingAndKeepsHistoryWithNoTorneo() {
        load();
        Qualification.Rule r = Qualification.at(REGIONAL, 1968);
        World played = new World(id(ARGENTINO), false);
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        Map<String, List<Long>> groups = SplitYear.regionalGroups(r, 1968, played::club, played, picks);
        assertTrue(groups.get("GC").contains(id(ARGENTINO)), "the final's winner (an AI club) enters group C");
        assertFalse(groups.get("GC").contains(id(IR)), "the champion who lost the final does not");
        assertEquals(Qualification.PLAYOFF, picks.get(id(ARGENTINO)).source());

        World waiting = new World(null, true);
        Set<String> pending = new TreeSet<>();
        Map<String, List<Long>> open = SplitYear.regionalGroups(r, 1968, waiting::club, waiting,
                new LinkedHashMap<>(), pending);
        assertEquals(Set.of("GC"), pending, "group C waits for the Torneo");
        assertFalse(open.get("GC").contains(id(IR)));

        World none = new World(null, false);
        Map<Long, Qualification.Edge> history = new LinkedHashMap<>();
        Map<String, List<Long>> held = SplitYear.regionalGroups(r, 1968, none::club, none, history);
        assertTrue(held.get("GC").contains(id(IR)), "no Torneo in the world: history's winner, Independiente Rivadavia");
    }

    @Test
    void theTopFourBarTheChampionPlayTheTorneoThenMeetTheChampionOverTwoLegs() {
        load();
        SaveGame game = mendoza1968();
        MiniTournament m = MiniTournament.at(T4, 1968);
        RandomSource random = RandomSource.seeded(1968L);
        League liga = Leagues.byDataId(game, LIGA);

        // round 14 played by one club: not yet
        game.getClubById(id(HURACAN)).setMatchesPlayed(14);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        assertNull(LeagueMiniTournaments.editionOf(game, T4, 1968, false), "the round is not reached");
        assertTrue(LeagueMiniTournaments.pending(game, T4, 1968));
        game.getClubById(id(HURACAN)).setMatchesPlayed(15);

        LeagueMiniTournaments.step(game, m, 1968, null, random);
        CompetitionEdition ed = LeagueMiniTournaments.editionOf(game, T4, 1968, false);
        assertNotNull(ed);
        assertEquals(List.of(id(GODOY), id(ARGENTINO), id(SAN_MARTIN), id(PALMIRA)), ed.getSections().get(0).getClubIds(),
                "the top four bar the 1967 champion; Palmira over Huracan on goal difference");
        assertEquals(List.of(id(IR)), ed.getSections().get(1).getClubIds(), "the champion waits for the final");
        List<Match> semis = scheduled(game, LeagueMiniTournaments.SEMI);
        assertEquals(2, semis.size());
        for (Match s : semis) {
            assertEquals(Match.CUP_MATCH, s.getMatchType(), "counts in no league table");
            assertEquals(SplitYear.competition(game, T4).getId(), s.getCompetitionId(), "shows as the Torneo de los 4");
            assertEquals(java.time.DayOfWeek.WEDNESDAY, s.getMatchDateTime().getDayOfWeek(), "a free midweek day");
        }

        play(semis.get(0), 2, 3); // Godoy Cruz 2-3 Palmira
        play(semis.get(1), 3, 2); // Argentino 3-2 San Martin
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        Match fin = scheduled(game, LeagueMiniTournaments.FINAL).get(0);
        assertEquals(id(ARGENTINO), fin.getHomeClubId(), "the better placed finalist hosts");
        play(fin, 3, 1);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        List<Match> legs = scheduled(game, LeagueMiniTournaments.LEG);
        assertEquals(2, legs.size(), "the final against the champion is over two legs");
        assertEquals(id(ARGENTINO), legs.get(0).getHomeClubId());
        assertEquals(id(IR), legs.get(1).getHomeClubId());
        play(legs.get(0), 0, 1); // history: Independiente Rivadavia 1-0, 0-0
        play(legs.get(1), 0, 0);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        assertEquals(id(IR), LeagueMiniTournaments.winner(game, T4, 1968), "the champion keeps the place");
        assertFalse(LeagueMiniTournaments.pending(game, T4, 1968));

        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        Map<String, List<Long>> groups = SplitYear.regionalGroups(Qualification.at(REGIONAL, 1968), 1968,
                d -> {
                    Club c = DatabaseLoader.getInstance().getClubByDataId(d);
                    return c != null && game.getClubById(c.getId()) != null ? c.getId() : null;
                }, new QualificationWorld(game, null, null, null, null),
                picks);
        assertTrue(groups.get("GC").contains(id(IR)), "the winner of the final plays Regional group C");
        assertNotNull(liga);
    }

    @Test
    void aMendozaClubsObjectiveNamesTheTorneoAndTheChampion() {
        load();
        SaveGame game = mendoza1968();
        SplitYear.competition(game, T4);
        SplitYear.competition(game, REGIONAL);
        RouteGoal.Goal g = RouteGoal.pick(Qualification.rulesAt(1968), GODOY, LIGA, Set.of(), null);
        assertNotNull(g, "a Mendoza club has a road in 1968");
        assertEquals(REGIONAL, g.target());
        assertEquals(Qualification.PLAYOFF, g.source());
        assertEquals(T4, g.via());
        assertEquals(4, g.place());
        RouteGoalState s = new RouteGoalState();
        s.year = 1968;
        s.target = g.target();
        s.source = g.source();
        s.via = g.via();
        s.place = g.place();
        s.stage = g.stage();
        ClubCommittee c = new ClubCommittee();
        c.setRoute(s);
        String line = RouteGoals.lines(game, c).get(0);
        System.out.println("ARG67-23 objective: " + line);
        assertTrue(line.contains("finish in the top four of the Liga Mendocina at mid-season to play the Torneo de los 4;"
                + " its winner meets last season's champion for the Torneo Regional place"), line);
    }

    /** ARG67-26: the reigning champion's objective is to win the final, and the 1970 entrants are the zones' top four */
    @Test
    void theChampionsObjectiveIsTheFinalAndTheBlocksCarryTheFixes() {
        load();
        SaveGame game = mendoza1968();
        SplitYear.competition(game, T4);
        SplitYear.competition(game, REGIONAL);
        RouteGoal.Goal g = RouteGoal.pick(Qualification.rulesAt(1968), IR, LIGA, Set.of(), null);
        assertNotNull(g);
        assertTrue(RouteGoals.waitsForFinal(game, game.getClubById(id(IR)), g, 1968), "IR is the 1967 champion");
        assertFalse(RouteGoals.waitsForFinal(game, game.getClubById(id(GODOY)), g, 1968), "Godoy Cruz is not");
        RouteGoalState s = new RouteGoalState();
        s.year = 1968;
        s.target = g.target();
        s.source = g.source();
        s.via = g.via();
        s.place = g.place();
        s.waits = true;
        ClubCommittee c = new ClubCommittee();
        c.setRoute(s);
        String line = RouteGoals.lines(game, c).get(0);
        assertEquals("Win the final against the " + SplitYear.competition(game, T4).getName() + " winner for the "
                + SplitYear.competition(game, REGIONAL).getName() + " place.", line);
        assertFalse(line.contains("top four"), line);

        MiniTournament m70 = MiniTournament.at(T4, 1970);
        assertEquals(4, m70.places(), "the zones' top 2 each: four clubs, read from the world's one table");
        assertEquals(14, m70.afterRound(), "the 14 rounds of the zones");
        assertEquals(0, MiniTournament.at(T4, 1968).finalReplays());
        MiniTournament m72 = MiniTournament.at(T4B, 1972);
        assertEquals(6, m72.places());
        assertEquals(2, m72.finalReplays(), "the 1972 final went to two replays");
    }

    /** ARG67-26: a level two-leg final is played again (up to finalReplays times) before extra time and kicks */
    @Test
    void aLevelFinalGoesToReplaysThenDecides() {
        load();
        SaveGame game = mendoza1968();
        MiniTournament m = new MiniTournament(T4, 1968, 1968, LIGA, 15, 4, MiniTournament.PREVIOUS,
                MiniTournament.KNOCKOUT, 2, IR, 2);
        RandomSource random = RandomSource.seeded(1972L);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        List<Match> semis = scheduled(game, LeagueMiniTournaments.SEMI);
        play(semis.get(0), 2, 3);
        play(semis.get(1), 3, 2);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        play(scheduled(game, LeagueMiniTournaments.FINAL).get(0), 3, 1);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        List<Match> legs = scheduled(game, LeagueMiniTournaments.LEG);
        assertEquals(2, legs.size());
        play(legs.get(0), 1, 1);
        play(legs.get(1), 0, 0);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        legs = scheduled(game, LeagueMiniTournaments.LEG);
        assertEquals(4, legs.size(), "level: the replay's two legs are fixed, no extra time");
        assertNull(LeagueMiniTournaments.winner(game, T4, 1968));
        assertNull(legs.get(1).getShootoutHome());
        assertFalse(Boolean.TRUE.equals(legs.get(1).getExtraTime()));
        assertEquals(legs.get(0).getHomeClubId(), legs.get(2).getHomeClubId(), "the replay is hosted as the final was");
        play(legs.get(2), 0, 2);
        play(legs.get(3), 0, 2); // only the replay's own aggregate counts: level again (2-2)
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        legs = scheduled(game, LeagueMiniTournaments.LEG);
        assertEquals(6, legs.size(), "level again: a second replay");
        play(legs.get(4), 1, 1);
        play(legs.get(5), 2, 0);
        LeagueMiniTournaments.step(game, m, 1968, null, random);
        assertEquals(6, scheduled(game, LeagueMiniTournaments.LEG).size(), "no third replay");
        assertEquals(id(IR), LeagueMiniTournaments.winner(game, T4, 1968), "the champion wins the second replay 3-1");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** a world of the Liga Mendocina in June 1968: its 1967 table (champion IR) and 15 rounds of 1968 */
    private static SaveGame mendoza1968() {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDate.of(1968, 6, 15).atStartOfDay());
        List<String> order = List.of(IR, GODOY, ARGENTINO, SAN_MARTIN, PALMIRA, HURACAN, GIMNASIA);
        int[] points = { 24, 22, 22, 21, 18, 18, 12 };
        int[] gd = { 10, 8, 7, 5, 4, 2, -6 };
        List<Club> clubs = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            Club c = DatabaseLoader.getInstance().getClubByDataId(order.get(i));
            c.setMatchesPlayed(15);
            c.setPoints(points[i]);
            c.setGoalsScored(20 + gd[i]);
            c.setGoalsConceded(20);
            c.setScheduledMatches(new ArrayList<>());
            c.setPlayedMatches(new ArrayList<>());
            clubs.add(c);
        }
        game.setAllClubs(new ArrayList<>(clubs));
        League liga = new League();
        liga.setDataId(LIGA);
        liga.setName("Liga Mendocina");
        liga.setCountryDataId("argentina");
        liga.setLeagueClubs(new ArrayList<>(clubs));
        CompetitionEdition e67 = new CompetitionEdition();
        e67.setStartDate(LocalDate.of(1967, 4, 2).atStartOfDay());
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < clubs.size(); i++) {
            rows.add(LeagueStandingRow.of(i + 1, clubs.get(i).getId(), 22, 0, 0, 0, 0, 0, 0));
        }
        e67.setFinalStandings(rows);
        CompetitionEdition e68 = new CompetitionEdition();
        e68.setStartDate(LocalDate.of(1968, 4, 7).atStartOfDay());
        liga.setEditions(new ArrayList<>(List.of(e67, e68)));
        Authority body = new Authority();
        body.setLeagues(new ArrayList<>(List.of(liga)));
        game.addBody(body);
        return game;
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

    private static void play(Match m, int home, int away) {
        m.setHomeGoals(home);
        m.setAwayGoals(away);
        m.setIsPlayed(true);
    }
}
