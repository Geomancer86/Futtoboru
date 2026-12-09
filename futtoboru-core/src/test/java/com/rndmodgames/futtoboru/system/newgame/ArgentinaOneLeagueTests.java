package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ARG-DOUBLE: an Argentina 1893 career started on the default New Career path (Lomas Athletic) opens its league
 * from the 1893 edition; the league's founding day (21 February 1893, competitions.json {@code founded}) must not found
 * it a second time. Played through the founding day into June: one Argentine league, each club plays at most one
 * league match a day, and no "has no clubs" error; then on into January 1894, where the league draws its 1894 season
 * with its clubs (or lapses cleanly), still without the error.
 */
@Tag("slow")
class ArgentinaOneLeagueTests extends BaseTest {

    private static final long SEED = 1893L;

    static final List<String> errors = new ArrayList<>();
    static final Log.ErrorListener LISTENER = (category, tag, message, error) -> {
        if (message != null && message.contains("has no clubs")) {
            errors.add(message);
        }
    };
    static List<String> leaguesInJune = new ArrayList<>();
    static List<String> doubledInJune = new ArrayList<>();
    static int leagueMatchesInJune;
    static int errorsInJune;
    static List<String> leaguesIn1894 = new ArrayList<>();
    static String league1894State;
    static LocalDate reached;

    @BeforeAll
    static void play() {
        Log.addErrorListener(LISTENER);
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1893".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1893 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Country> selected = builder.defaultCountries(season, builder.countries(season));
        NewCareerChoices choices = new NewCareerChoices().season(season).countries(selected);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(choices.startingCountry());
        SaveGame game = builder.start(choices.manager(owner).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("lomas-athletic")).seed(SEED));
        FuttoboruGameEngine engine = app.getGameEngine();
        playUntil(game, engine, LocalDate.of(1893, 6, 30));
        leaguesInJune = argentineLeagues(game);
        errorsInJune = errors.size();
        leagueMatchesInJune = leagueMatchesPerClubDay(game, doubledInJune);
        playUntil(game, engine, LocalDate.of(1894, 1, 10));
        reached = game.getGameDate().toLocalDate();
        leaguesIn1894 = argentineLeagues(game);
        for (League l : game.getMainAuthority().getLeagues()) {
            if (isArgentine(l)) {
                CompetitionEdition last = l.getEditions().isEmpty() ? null : l.getEditions().get(l.getEditions().size() - 1);
                league1894State = l.isLapsed() ? "lapsed"
                        : last != null && last.getStartDate() != null && last.getStartDate().getYear() == 1894
                                && !l.getLeagueClubs().isEmpty() ? "1894 with " + l.getLeagueClubs().size() + " clubs"
                                        : "no 1894 season: " + (last == null ? null : last.getName());
            }
        }
    }

    @AfterAll
    static void finish() {
        Log.removeErrorListener(LISTENER);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    static void playUntil(SaveGame game, FuttoboruGameEngine engine, LocalDate stop) {
        for (int step = 0; step < 800 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
    }

    static boolean isArgentine(League l) {
        return l != null && ("argentina".equals(l.getCountryDataId())
                || (l.getCountry() != null && "argentina".equals(l.getCountry().getDataId())));
    }

    /** the Argentine leagues of the career that are not lapsed, by name */
    static List<String> argentineLeagues(SaveGame game) {
        List<String> out = new ArrayList<>();
        for (League l : game.getMainAuthority().getLeagues()) {
            if (isArgentine(l) && !l.isLapsed()) {
                out.add(l.getName());
            }
        }
        return out;
    }

    /** @return the league matches played; every club-day with more than one league match goes to {@code doubled} */
    static int leagueMatchesPerClubDay(SaveGame game, List<String> doubled) {
        Map<String, Integer> perClubDay = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c.getCountry() == null || !"argentina".equals(c.getCountry().getDataId())) {
                continue;
            }
            for (List<Match> list : List.of(c.getPlayedMatches(), c.getScheduledMatches())) {
                for (Match m : list) {
                    if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH || !seen.add(m.getId())) {
                        continue;
                    }
                    LocalDate day = m.getMatchDateTime().toLocalDate();
                    perClubDay.merge(m.getHomeClubId() + "@" + day, 1, Integer::sum);
                    perClubDay.merge(m.getAwayClubId() + "@" + day, 1, Integer::sum);
                }
            }
        }
        for (Map.Entry<String, Integer> e : perClubDay.entrySet()) {
            if (e.getValue() > 1) {
                doubled.add(e.getKey() + " x" + e.getValue());
            }
        }
        return seen.size();
    }

    @Test
    void oneArgentineLeagueThroughTheFoundingDay() {
        assertEquals(1, leaguesInJune.size(), "Argentine leagues in June 1893: " + leaguesInJune);
        assertTrue(leagueMatchesInJune > 0, "the 1893 league plays");
        assertTrue(doubledInJune.isEmpty(), "two league matches a day: " + doubledInJune);
    }

    @Test
    void noLeagueWithoutClubs() {
        assertEquals(0, errorsInJune, "into June: " + errors);
        assertTrue(errors.isEmpty(), "into 1894: " + errors);
    }

    @Test
    void theLeagueGoesOnInto1894() {
        assertTrue(!reached.isBefore(LocalDate.of(1894, 1, 10)), "reached " + reached);
        assertTrue(leaguesIn1894.size() <= 1, "Argentine leagues in 1894: " + leaguesIn1894);
        assertNotNull(league1894State, "the league is still in the career");
        assertTrue(league1894State.startsWith("1894") || "lapsed".equals(league1894State), league1894State);
    }
}
