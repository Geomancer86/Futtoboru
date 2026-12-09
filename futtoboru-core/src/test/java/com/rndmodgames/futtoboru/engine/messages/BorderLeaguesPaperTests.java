package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * S3-TAIL (Season 3, "Over the Border"): in a 1890-91 follow-on world the two leagues founded in 1890, the Scottish
 * League (30 April, SCO-1890) and the Irish League (14 March, PACK-90), reach the English player's weekly paper once
 * they have played: each prints its table (top rows) under its own name, in English and in Spanish.
 */
@Tag("slow")
class BorderLeaguesPaperTests extends BaseTest {

    static final LocalDate MONDAY = LocalDate.of(1890, 9, 15); // after Ireland's second Saturday, Scotland's fifth

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theScottishAndIrishLeaguesAreInThePaperOfSeptember1890() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "preston-north-end";
        // DC-03c: a league is founded only for a country the career ticked
        s.alsoCountries = List.of("scotland", "ireland");
        PlayerBot bot = PlayerBot.newGame(1888L, s);
        SaveGame g = bot.game();
        // the player's own League is formed in the 1888 summer (its draw): play the career's first days up to it
        for (int day = 0; day < 200 && Leagues.byDataId(g, "football-league") == null; day++) {
            bot.playDay();
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        g.setGameDate(LocalDateTime.of(1890, 3, 14, 0, 0));
        LeagueFoundingDay.daily(ctx, g.getGameDate());
        g.setGameDate(LocalDateTime.of(1890, 4, 30, 0, 0));
        LeagueFoundingDay.daily(ctx, g.getGameDate());
        League scottish = Leagues.byDataId(g, "scottish-league");
        League irish = Leagues.byDataId(g, "irish-league");
        assertNotNull(scottish, "the Scottish League is founded");
        assertNotNull(irish, "the Irish League is founded");

        MatchResultRecorder recorder = new MatchResultRecorder(bot.app, bot.app.getGameEngine().getMessageManager());
        int scotland = playUntil(scottish, recorder);
        int ireland = playUntil(irish, recorder);
        assertTrue(scotland > 0, "Scotland played its first Saturdays (from 16 August 1890)");
        assertTrue(ireland > 0, "Ireland played its first Saturdays (from 6 September 1890)");

        // the player's own League week, so the paper is due (a Preston League match on 13 September)
        Club own = g.getCurrentClub();
        League fl = Leagues.all(g).stream().filter(l -> l.getLeagueClubs() != null && l.getLeagueClubs().contains(own))
                .findFirst().orElse(null);
        assertNotNull(fl, "Preston's League; leagues: " + Leagues.all(g).stream().map(League::getName).toList());
        Club rival = fl.getLeagueClubs().stream().filter(c -> c != null && !c.getId().equals(own.getId())).findFirst()
                .orElseThrow();
        Match mine = new Match();
        mine.setId(g.getIdAllocator().nextId());
        mine.setHomeClubId(own.getId());
        mine.setAwayClubId(rival.getId());
        mine.setMatchType(Match.LEAGUE_MATCH);
        mine.setIsPlayed(false);
        mine.setMatchDateTime(LocalDateTime.of(1890, 9, 13, 15, 30));
        own.getScheduledMatches().add(mine);
        rival.getScheduledMatches().add(mine);
        EngineTestWorld.score(mine, 2, 1);
        recorder.record(mine);
        g.setGameDate(MONDAY.atTime(9, 0));

        for (String language : List.of("en_uk", "sp_sp")) {
            Message paper = WeeklyPaper.build(g, MONDAY, text(language));
            assertNotNull(paper, language + ": the paper of 15 September 1890 is due");
            String body = paper.getPlainTextMessage();
            for (League l : List.of(scottish, irish)) {
                assertTrue(body.contains(l.getName()), language + ": " + l.getName() + " table in the paper:\n" + body);
                Club top = new com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager()
                        .calculateStandings(l).get(0);
                assertTrue(body.contains(top.getName()), language + ": " + l.getName() + "'s leader " + top.getName()
                        + " printed:\n" + body);
            }
        }
    }

    /** every League match of {@code league} up to 13 September 1890 played (home wins, recorded as the game does) */
    private static int playUntil(League league, MatchResultRecorder recorder) {
        List<Match> due = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && !due.contains(m)
                        && m.getMatchDateTime().toLocalDate().isBefore(MONDAY.minusDays(1))) {
                    due.add(m);
                }
            }
        }
        for (Match m : due) {
            EngineTestWorld.score(m, 2, 1);
            recorder.record(m);
        }
        return due.size();
    }

    private static Function<String, String> text(String language) {
        Properties p = com.rndmodgames.localization.BundleFragments.builtIn(language);
        return key -> p.getProperty(key, key);
    }
}
