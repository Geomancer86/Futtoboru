package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * START-89b (playtest 5 Dec): a career started at 1889-90 as Preston, left alone to 1 September 1889, finds every
 * League club with at least the band's minimum squad (16) and no club in the red, and men free to sign in the close
 * season (the start's retained-list men, so recruitment has someone).
 */
@Tag("slow")
class StartSeason1889CloseSeasonTests extends BaseTest {

    private static final long SEED = 1889L;
    private static final String SEASON = "1889-90";
    private static final LocalDateTime ROLLED_OVER = LocalDateTime.of(1889, 5, 12, 0, 0);
    private static final LocalDateTime FIRST_SATURDAY = LocalDateTime.of(1889, 9, 1, 0, 0);

    static Futtoboru app;
    static SaveGame game;
    static List<Club> league = new ArrayList<>();
    static int freeAtStart;
    /** each League club's men once the 1 May rollover and the secretary's proposal are settled */
    static java.util.Map<String, Integer> afterRollover = new java.util.LinkedHashMap<>();

    @BeforeAll
    static void startAndRunToSeptember() {
        app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (SEASON.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1889-90 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("preston-north-end")).seed(SEED));
        freeAtStart = game.getFreeAgents().size();
        Set<Long> ids = new HashSet<>(leagueIds(db));
        for (Club c : game.getAllClubs()) {
            if (ids.contains(c.getId())) {
                league.add(c);
            }
        }
        FuttoboruGameEngine engine = app.getGameEngine();
        for (int step = 0; step < 600 && game.getGameDate().isBefore(FIRST_SATURDAY); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (afterRollover.isEmpty() && !game.getGameDate().isBefore(ROLLED_OVER)) {
                for (Club c : league) {
                    afterRollover.put(c.getDataId(), c.getPlayers().size());
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
    }

    private static List<Long> leagueIds(DatabaseLoader db) {
        List<Long> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Competition c : game.getAllLeagues()) {
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : c.getEditions()) {
                if (("football-league-" + SEASON).equals(e.getDataId())) {
                    out.addAll(e.getParticipantClubsIds());
                }
            }
        }
        return out;
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theSeptemberIsReachedWithTwelveLeagueClubs() {
        assertTrue(!game.getGameDate().isBefore(FIRST_SATURDAY), "reached " + game.getGameDate());
        assertEquals(12, league.size());
    }

    @Test
    void everyLeagueClubHasItsMinimumSquadOnceTheCloseSeasonIsSettled() {
        assertEquals(12, afterRollover.size());
        afterRollover.forEach((club, men) -> assertTrue(men >= 16, club + " has " + men + " men on 12 May"));
    }

    @Test
    void everyAiLeagueClubStillHasItsMinimumSquadOn1September() {
        // the player's club is the one the close season's poaching works on (R-07); the AI clubs refill their own
        for (Club c : league) {
            if (c != game.getCurrentClub()) {
                assertTrue(c.getPlayers().size() >= 16, c.getDataId() + " has " + c.getPlayers().size() + " men");
            }
        }
    }

    @Test
    void noLeagueClubIsInTheRedOn1September() {
        for (Club c : league) {
            System.out.println("BALANCE " + c.getDataId() + " " + c.getClubBalance() + " men " + c.getPlayers().size() + " may " + afterRollover.get(c.getDataId()));
        }
        for (Club c : league) {
            assertTrue(c.getClubBalance().compareTo(BigDecimal.ZERO) >= 0,
                    c.getDataId() + " owes " + c.getClubBalance());
        }
    }

    @Test
    void menAreFreeToSignFromTheFirstDay() {
        assertTrue(freeAtStart > 0, "free agents at the start: " + freeAtStart);
        for (Player p : game.getFreeAgents()) {
            assertNotNull(p.getPosition());
        }
    }
}
