package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FIX-PERC-NAV (D46): the marks the player page shows for a man of another club come through the observers' view
 * (a fixed, seeded error), never his true value; his own men are known. A 1965 career.
 */
@Tag("slow")
class PerceivedMarksTest {

    private static final long SEED = 1965L;
    private static Futtoboru application;

    @AfterAll
    static void tearDown() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
    }

    @Test
    void anotherClubsMansMarkIsThePerceivedOneNotTheTrueOne() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        application = new Futtoboru(SEED);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        application.prepareNewGame(SEED, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965-66");
        Country home = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        SaveGame game = new NewCareerBuilder(application).start(new NewCareerChoices().season(season).manager(owner)
                .countries(new ArrayList<>(List.of(home))).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .ecsEngine(false).seed(SEED));

        Club mine = game.getCurrentClub();
        Player own = mine.getPlayers().get(0);
        Player other = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && !c.getPlayers().isEmpty()) {
                other = c.getPlayers().get(0);
                break;
            }
        }
        assertNotNull(other);

        PerceivedMarks ours = PerceivedMarks.of(game, own, application.random());
        assertTrue(ours.isKnown(), "our own man is known");
        assertEquals(6.8, ours.perceive(6.8), 0.0, "his own mark is the true one");

        PerceivedMarks theirs = PerceivedMarks.of(game, other, application.random());
        assertEquals(PlayerDetailData.markSpread(Perception.report(game, other, application.random())),
                theirs.spread(), 1e-9, "the doubt is the observers' view of him");
        assertTrue(theirs.spread() > 0, "another club's man is seen with doubt");

        boolean moved = false;
        for (double mark = 3.0; mark <= 9.0; mark += 0.5) {
            double shown = theirs.perceive(mark);
            assertEquals(shown, theirs.perceive(mark), 0.0, "the same man and mark always read alike");
            assertTrue(shown >= 1.0 && shown <= 10.0);
            moved |= Math.abs(shown - mark) > 1e-9;
        }
        assertTrue(moved, "the shown marks are the perceived ones, not the true ones");
        assertNotEquals(7.0, theirs.perceive(7.0), "a true 7.0 is not shown as a 7.0");
        assertEquals(0.0, theirs.perceive(0.0), 0.0, "not rated stays not rated");
        assertTrue(theirs.stars(theirs.perceive(7.0)).hi() >= theirs.stars(theirs.perceive(7.0)).lo());
    }

    @Test
    void aDoubtfulViewMovesMarksAndAKnownOneDoesNot() {
        PerceivedMarks known = PerceivedMarks.known();
        assertEquals(7.3, known.perceive(7.3), 0.0);
        PerceivedMarks doubtful = PerceivedMarks.withSpread(4.0, com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(1L), 42L);
        assertNotEquals(7.3, doubtful.perceive(7.3));
        assertEquals(doubtful.perceive(7.3), doubtful.perceive(7.3), 0.0);
        assertTrue(doubtful.stars(7.3).hi() > doubtful.stars(7.3).lo(), "doubt shows as a range of stars");
    }
}
