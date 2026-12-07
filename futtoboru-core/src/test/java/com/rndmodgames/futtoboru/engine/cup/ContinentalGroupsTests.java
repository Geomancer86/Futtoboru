package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * CONT-16a: the Copa Libertadores 1966 format from its data: first-round groups by country, semi-final groups with the
 * holders, a final on points with a play-off; level on points at a qualifying place is played off.
 */
class ContinentalGroupsTests {

    private static ContinentalCompetitions.Competition libertadores() throws Exception {
        return ContinentalCompetitions.parse(List.of(
                ContinentalCupsTests.resource("/gamedata/core/continental/copa-libertadores.json")))
                .get("copa-libertadores");
    }

    @Test
    void theShippedFormatIsGroupsThenSemiFinalGroupsWithTheHoldersThenAFinalOnPoints() throws Exception {
        ContinentalCompetitions.Competition c = libertadores();
        List<ContinentalGroups.Stage> s = ContinentalGroups.stages(c, 1966);
        assertEquals(3, s.size());
        assertTrue(s.get(0).groups() && s.get(0).count() == 3 && s.get(0).qualify() == 2 && !s.get(0).holders());
        assertTrue(s.get(1).groups() && s.get(1).count() == 2 && s.get(1).qualify() == 1 && s.get(1).holders());
        assertFalse(s.get(2).groups());
        assertTrue(s.get(2).byPoints(), "the final is decided on points");
        assertTrue(s.get(0).tie().contains("PLAYOFF_NEUTRAL"), "level on points: a play-off");
        assertTrue(ContinentalGroups.opensWithGroups(c, 1966));
        assertTrue(ContinentalGroups.stages(c, 1965).isEmpty(), "no format block before 1966");
        assertEquals(3, c.calendar().rounds().size(), "one calendar round per stage");
    }

    @Test
    void theDrawKeepsCompatriotsTogether() {
        List<Long> clubs = new ArrayList<>();
        Map<Long, String> country = new HashMap<>();
        String[] countries = { "argentina", "uruguay", "chile", "paraguay", "peru", "ecuador", "bolivia", "venezuela" };
        long id = 1;
        for (String k : countries) {
            for (int i = 0; i < 2; i++) {
                clubs.add(id);
                country.put(id++, k);
            }
        }
        List<List<Long>> groups = ContinentalGroups.regional(clubs, 3, country::get, RandomSource.seeded(1966L));
        List<Integer> sizes = new ArrayList<>();
        for (List<Long> g : groups) {
            sizes.add(g.size());
            for (Long c : g) {
                long mates = g.stream().filter(x -> country.get(x).equals(country.get(c))).count();
                assertEquals(2, mates, "both clubs of " + country.get(c) + " in one group");
            }
        }
        sizes.sort(null);
        assertEquals(List.of(4, 6, 6), sizes, "16 clubs, 3 groups: the 1966 shape");

        // the semi-final groups of 1966, in qualifier order: winners first, then runners-up, the holders last
        List<Long> semi = List.of(1L, 3L, 5L, 2L, 4L, 6L, 7L);
        Map<Long, String> k = Map.of(1L, "argentina", 2L, "argentina", 7L, "argentina", 3L, "uruguay", 4L, "uruguay",
                5L, "chile", 6L, "paraguay");
        List<List<Long>> two = ContinentalGroups.regional(semi, 2, k::get, null);
        assertEquals(List.of(List.of(1L, 2L, 7L, 6L), List.of(3L, 4L, 5L)), two,
                "Argentina's three with Paraguay's runner-up, Uruguay's two with Chile's winner, as in 1966");
    }

    @Test
    void aFinalOnPointsIsLevelWhenEachSideWinsALegWhateverTheGoals() throws Exception {
        ContinentalCompetitions.Competition c = libertadores();
        TieRules rules = ContinentalCups.tieRules(c, 1966, "F");
        assertEquals(2, rules.legs());
        // Penarol 2-0 River, River 3-2 Penarol: aggregate 4-3 to Penarol, level on points
        List<TieResolver.Played> legs = List.of(new TieResolver.Played(1, true, 2, 0, false),
                new TieResolver.Played(2, false, 2, 3, false));
        TieResolver.Decision goals = TieResolver.resolve(rules, legs, null, 1966, RandomSource.seeded(1));
        assertEquals(TieResolver.Kind.DECIDED, goals.kind, "on goals the aggregate would decide it");
        TieResolver.Decision points = TieResolver.resolve(rules, ContinentalGroups.pointsView(legs), null, 1966,
                RandomSource.seeded(1));
        assertEquals(TieResolver.Kind.REPLAY, points.kind, "on points: a play-off");
        assertTrue(points.playoff);
        // the play-off keeps its goals: Penarol 4-2 a.e.t.
        List<TieResolver.Played> three = new ArrayList<>(legs);
        three.add(new TieResolver.Played(3, true, 4, 2, true));
        TieResolver.Decision po = TieResolver.resolve(rules, ContinentalGroups.pointsView(three), null, 1966,
                RandomSource.seeded(1));
        assertEquals(TieResolver.Kind.DECIDED, po.kind);
        assertTrue(po.aWins);
        // a win and a draw is decided on points
        List<TieResolver.Played> winDraw = List.of(new TieResolver.Played(1, true, 1, 0, false),
                new TieResolver.Played(2, false, 3, 3, false));
        assertEquals(TieResolver.Kind.DECIDED,
                TieResolver.resolve(rules, ContinentalGroups.pointsView(winDraw), null, 1966, null).kind);
    }

    @Test
    void levelOnPointsAtTheQualifyingPlaceIsPlayedOffAndTheWinnerPlacedAbove() throws Exception {
        ContinentalGroups.Stage first = ContinentalGroups.stages(libertadores(), 1966).get(0);
        CupSection s = new CupSection(2, List.of(10L, 11L, 12L, 13L), 2, 2);
        s.setRows(List.of(LeagueStandingRow.of(1, 10L, 6, 4, 1, 1, 9, 4, 9),
                LeagueStandingRow.of(2, 11L, 6, 3, 1, 2, 8, 6, 7), LeagueStandingRow.of(3, 12L, 6, 3, 1, 2, 5, 6, 7),
                LeagueStandingRow.of(4, 13L, 6, 0, 1, 5, 2, 8, 1)));
        assertTrue(ContinentalGroups.needsPlayoff(s, first), "second and third level on 7 points (Guarani, Olimpia)");
        List<LeagueStandingRow> after = ContinentalGroups.placeAbove(s.getRows(), 12L, 11L);
        assertEquals(List.of(10L, 12L, 11L, 13L), after.stream().map(LeagueStandingRow::getClubId).toList());
        assertEquals(2, after.get(1).getPosition());
        s.setRows(List.of(LeagueStandingRow.of(1, 10L, 6, 4, 1, 1, 9, 4, 9),
                LeagueStandingRow.of(2, 11L, 6, 3, 1, 2, 8, 6, 7), LeagueStandingRow.of(3, 12L, 6, 2, 2, 2, 5, 6, 6),
                LeagueStandingRow.of(4, 13L, 6, 0, 2, 4, 2, 8, 2)));
        assertFalse(ContinentalGroups.needsPlayoff(s, first), "a point clear: no play-off");
    }

    /**
     * The whole 1966 edition with seventeen foreign entrants (every match in the background, D31's one path): the
     * groups, the play-offs, the semi-final groups with the holders, the final, a champion; every group match dated
     * on a Wednesday of the calendar's weeks.
     */
    @Test
    void theWholeEditionPlaysFromTheGroupsToAChampion() throws Exception {
        ContinentalCompetitions.Competition c = libertadores();
        ContinentalCompetitions data = ContinentalCompetitions.parse(List.of(
                ContinentalCupsTests.resource("/gamedata/core/continental/copa-libertadores.json")));
        LocalDate today = LocalDate.of(1966, 1, 10);
        SaveGame game = new SaveGame();
        game.setGameDate(today.atTime(12, 0));
        game.setGameStartDate(game.getGameDate());
        RandomSource random = RandomSource.seeded(1966L);
        List<Long> clubs = new ArrayList<>();
        Club boca = club(game, "Boca Juniors", "argentina", today, random);
        Club river = club(game, "River Plate", "argentina", today, random);
        Club holders = club(game, "Independiente", "argentina", today, random);
        clubs.add(holders.getId());
        clubs.add(boca.getId());
        clubs.add(river.getId());
        for (ContinentalCompetitions.Entrant en : c.edition("1966").entries()) {
            clubs.add(club(game, en.club(), en.country(), today, random).getId());
        }
        Qualification.Edge holder = new Qualification.Edge(Qualification.HOLDER, null, null, null, false, List.of(),
                false, null, null, List.of(), null, null, null);
        CompetitionEdition e = ContinentalCups.create(game, c, "1966", clubs, today, random, data,
                Map.of(holders.getId(), holder));
        assertEquals(3, e.getSections().size(), "three first-round groups");
        assertTrue(e.getExemptClubsIds().contains(holders.getId()), "the holders wait for the semi-final groups");
        for (CupSection s : e.getSections()) {
            assertFalse(s.getClubIds().contains(holders.getId()));
            if (s.getClubIds().contains(boca.getId())) {
                assertTrue(s.getClubIds().contains(river.getId()), "Boca and River in one group");
            }
        }
        Set<LocalDate> weeks = new HashSet<>();
        for (Match m : ContinentalCups.matches(game, e)) {
            assertEquals(1, m.getRound());
            assertTrue(ContinentalGroups.isGroupMatch(m), m.getBracketPath());
            assertEquals(DayOfWeek.WEDNESDAY, m.getMatchDateTime().getDayOfWeek());
            weeks.add(m.getMatchDateTime().toLocalDate());
        }
        assertEquals(10, weeks.size(), "a group of six plays ten match days");
        assertEquals(LocalDate.of(1966, 2, 9), weeks.stream().min(LocalDate::compareTo).get());

        for (LocalDate d = today; !d.isAfter(LocalDate.of(1966, 8, 31)) && e.getChampionsId() == null; d = d.plusDays(1)) {
            game.setGameDate(d.atTime(12, 0));
            ContinentalBackground.settle(game, d, random, data);
        }
        assertNotNull(e.getChampionsId(), "the edition reaches a champion");
        assertEquals(5, e.getSections().size(), "two semi-final groups follow the three");
        boolean holdersInSemis = false;
        int semiClubs = 0;
        for (CupSection s : e.getSections().subList(3, 5)) {
            holdersInSemis |= s.getClubIds().contains(holders.getId());
            semiClubs += s.getClubIds().size();
        }
        assertTrue(holdersInSemis, "the holders join the semi-final groups");
        assertEquals(7, semiClubs, "six qualifiers and the holders");
        long finals = ContinentalCups.matches(game, e).stream().filter(m -> m.getRound() == 3
                && !CupBracketManager.isFollowUp(m)).count();
        assertEquals(1, finals, "one final tie");
        Match final1 = ContinentalCups.matches(game, e).stream().filter(m -> m.getRound() == 3).findFirst().get();
        assertTrue(List.of(final1.getHomeClubId(), final1.getAwayClubId()).contains(e.getChampionsId()));
        assertTrue(List.of(final1.getHomeClubId(), final1.getAwayClubId()).contains(e.getRunnersUpId()));
        for (Match m : ContinentalCups.matches(game, e)) {
            assertTrue(Boolean.TRUE.equals(m.getIsPlayed()), "every match played: " + m.getBracketPath());
        }
    }

    private static Club club(SaveGame game, String name, String country, LocalDate today, RandomSource random) {
        Club club = ContinentalCups.foreignClub(game, null, name, today, random);
        club.setDataId(name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-"));
        Country k = new Country();
        k.setDataId(country);
        club.setCountry(k);
        return club;
    }
}
