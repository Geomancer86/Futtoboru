package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * SOAK-GUARDS: the four invariants the overnight soak caught broken on 4-5 Dec 2026 ({@link SeasonGuards}), checked on
 * one short headless season from each start the game offers in its first years: a new game in 1888-89 and a new
 * career in 1889-90 (START-89). Every club starts within its means; at season end every cup the season started has a
 * winner; on the money day at most the soak's share of the clubs is in debt and the committees dismissed no more
 * secretaries than the soak's bound. Instant result, as the soak. Season runs: Jenkins only ({@code slow}).
 */
@Tag("slow")
class SeasonGuardsSeasonTests extends BaseTest {

    @AfterEach
    void finish() {
        MatchEngines.reset();
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void the188889SeasonKeepsTheSoakInvariants() {
        Futtoboru app = new Futtoboru(1888L);
        SaveGame game = NewGameFixture.newGameInSession(app);
        playOneSeason("1888-89", app, game);
    }

    @Test
    void the188990StartKeepsTheSoakInvariants() {
        Futtoboru app = new Futtoboru(1889L);
        SaveGame game = startCareer(app, 1889L, "1889-90", "preston-north-end");
        assertTrue(game.getGameDate().getYear() >= 1889, "a 1889-90 start: " + game.getGameDate());
        playOneSeason("1889-90", app, game);
    }

    static void playOneSeason(String label, Futtoboru app, SaveGame game) {
        MatchEngines.select(com.rndmodgames.futtoboru.engine.simulation.MatchEngine.INSTANT);
        assertEquals(List.of(), SeasonGuards.clubsOverMeans(game), label + ": every club starts within its means");
        LocalDateTime from = game.getGameDate();
        int dismissedAtStart = SeasonGuards.dismissals(game.getAllClubs());
        int index = firstIndex(game);

        SoakTests.playToSeasonEnd(app, game, label, index);
        String where = label + " (" + game.getGameDate() + ")";
        assertEquals(List.of(), SeasonGuards.cupsWithoutWinner(game.getAllCups(), from, game.getGameDate()),
                where + ": every cup finished with a winner");
        assertTrue(SeasonGuards.cupsStarted(game.getAllCups(), from, game.getGameDate()) > 0, where + ": a cup");

        SoakTests.playToMoneyDay(app, game, index);
        where = label + " (" + game.getGameDate() + ")";
        assertNull(SeasonGuards.debtBroken(game.getAllClubs(), SeasonGuards.MAX_INSOLVENT_SHARE), where);
        int dismissed = SeasonGuards.dismissals(game.getAllClubs()) - dismissedAtStart;
        System.out.println("SOAK-GUARDS " + where + ": dismissals " + dismissed + ", debt "
                + java.util.Arrays.toString(SeasonGuards.debt(game.getAllClubs())));
        assertNull(SeasonGuards.dismissalsBroken(game.getAllClubs(), dismissed, SeasonGuards.DISMISSALS_PER_SEASON),
                where);
    }

    /** the edition index of the starting season: a later start's leagues may carry finished history editions */
    static int firstIndex(SaveGame game) {
        int index = 0;
        for (League league : game.getMainAuthority().getLeagues()) {
            int finished = 0;
            for (CompetitionEdition e : league.getEditions()) {
                if (!e.getFinalStandings().isEmpty()) {
                    finished++;
                }
            }
            index = Math.max(index, finished);
        }
        return index;
    }

    /** a new career in {@code seasonId} at {@code clubId}, as the New career screen (ThirdDivisionFoundingTests) */
    static SaveGame startCareer(Futtoboru app, long seed, String seasonId, String clubId) {
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (seasonId.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, seasonId + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Guard");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1856, 3, 1, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        return builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId(clubId)).seed(seed).ecsEngine(false));
    }
}
