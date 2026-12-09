package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-07: on an international's day the match is played with the men called up, the result and scorers are kept in
 * the national record and the weekly paper names them; a day with no international does nothing.
 */
@Tag("slow")
class InternationalPlayTests extends BaseTest {

    private static SaveGame game;
    private static String home;
    private static String away;
    private static LocalDate day;
    private static CallUps.Fixture fixture;

    @BeforeAll
    static void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        List<Club> clubs = ContractManager.uniqueClubs(game);
        Map<String, List<Player>> men = new LinkedHashMap<>();
        for (Club c : clubs) {
            for (Player p : c.getPlayers()) {
                String n = NationalSelection.nationality(p);
                if (n != null) {
                    men.computeIfAbsent(n, k -> new ArrayList<>()).add(p);
                }
            }
        }
        List<String> big = new ArrayList<>();
        men.entrySet().stream().filter(e -> e.getValue().size() >= 16)
                .sorted((a, b) -> b.getValue().size() - a.getValue().size()).forEach(e -> big.add(e.getKey()));
        assertTrue(big.size() >= 2, "the world holds two nations of 16 men");
        home = big.get(0);
        away = big.get(1);
        day = game.getGameDate().toLocalDate().plusMonths(6); // in the league season, so a paper is due that Monday
        fixture = new CallUps.Fixture("nat07-test", day, home, away, "", "Friendly");
        for (String country : List.of(home, away)) {
            men.get(country).stream().limit(14).forEach(p -> p.setCallUp(day.atStartOfDay(), fixture.id()));
        }
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anInternationalsDayPlaysItAndKeepsTheResultAndTheScorers() {
        RandomSource root = RandomSource.seeded(7L);
        assertTrue(InternationalPlay.daily(game, day.minusDays(1).atStartOfDay(), root, List.of(fixture)).isEmpty(),
                "a day with no international does nothing");
        assertTrue(game.getNationalRecord().isEmpty());

        List<NationalRecord.Entry> played = InternationalPlay.daily(game, day.atStartOfDay(), root, List.of(fixture));
        assertEquals(1, played.size());
        NationalRecord.Entry e = game.getNationalRecord().get(0);
        assertEquals(home, e.home());
        assertEquals(away, e.away());
        assertEquals(day.toString(), e.date());
        assertEquals(e.homeGoals(), e.toPlayed().homeGoals());
        assertTrue(e.homeScorers().size() <= e.homeGoals() && e.awayScorers().size() <= e.awayGoals());

        assertTrue(InternationalPlay.daily(game, day.atStartOfDay(), root, List.of(fixture)).isEmpty(),
                "a match already played is not played twice");
        assertEquals(1, game.getNationalRecord().size());
    }

    @Test
    void theWeeklyPaperReportsTheToursAndFriendliesOfTheWindows() {
        List<String> none = List.of();
        List<Integer> noMin = List.of();
        game.getNationalRecord().add(new NationalRecord.Entry("ai-tour", day.toString(), AiWindows.KIND_TOUR, "", home,
                away, 2, 1, none, none, noMin, noMin, "classic"));
        game.getNationalRecord().add(new NationalRecord.Entry("ai-friendly", day.toString(), AiWindows.KIND_FRIENDLY,
                "", away, home, 0, 3, none, none, noMin, noMin, "classic"));
        LocalDate monday = day.plusDays(1);
        while (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            monday = monday.plusDays(1);
        }
        if (com.rndmodgames.futtoboru.engine.season.Leagues.all(game).isEmpty()) {
            League league = new League();
            league.setId(game.getIdAllocator().nextId());
            league.setName("Football League");
            league.setLeagueClubs(new ArrayList<>(List.of(game.getCurrentClub())));
            game.getMainAuthority().getLeagues().add(league);
        }
        String body = WeeklyPaper.build(game, monday).getPlainTextMessage();
        game.getNationalRecord().removeIf(e -> e.fixtureId().startsWith("ai-"));
        String h = CallUps.countryName(home);
        String a = CallUps.countryName(away);
        assertTrue(body.contains(a + " tour of " + h + ": " + h + " 2, " + a + " 1"), body);
        assertTrue(body.contains("Friendly: " + a + " 0, " + h + " 3"), body);
    }

    @Test
    void theWeeklyPaperPrintsTheScoreAndTheScorers() {
        if (!NationalRecord.has(game, fixture.id())) {
            InternationalPlay.daily(game, day.atStartOfDay(), RandomSource.seeded(7L), List.of(fixture));
        }
        NationalRecord.Entry e = game.getNationalRecord().get(0);
        LocalDate monday = day.plusDays(1);
        while (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            monday = monday.plusDays(1);
        }
        if (com.rndmodgames.futtoboru.engine.season.Leagues.all(game).isEmpty()) { // the fresh world has none yet
            League league = new League();
            league.setId(game.getIdAllocator().nextId());
            league.setName("Football League");
            league.setLeagueClubs(new ArrayList<>(List.of(game.getCurrentClub())));
            game.getMainAuthority().getLeagues().add(league);
        }
        Message paper = WeeklyPaper.build(game, monday);
        assertNotNull(paper, "a number is printed on " + monday);
        String body = paper.getPlainTextMessage();
        assertTrue(body.contains(CallUps.countryName(e.home()) + " " + e.homeGoals() + ", " + CallUps.countryName(e.away())
                + " " + e.awayGoals()), body);
        for (String scorer : e.homeScorers()) {
            assertTrue(body.contains(scorer), "scorer " + scorer + " is named");
        }
        for (String scorer : e.awayScorers()) {
            assertTrue(body.contains(scorer), "scorer " + scorer + " is named");
        }
    }
}
