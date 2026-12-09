package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.grounds.Floodlights;
import com.rndmodgames.futtoboru.engine.grounds.GroundHistory;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.view.NightLight;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FU-FLOODLIT: a ground record's {@code floodlights.date} puts the lights up at the start of the game, for AI clubs and
 * the player's alike. A 1965 Argentine start has lit grounds where the data flags them (Boca Juniors, generated
 * "floodlights yes") and plain ones elsewhere (9 de Julio de Merlo); an 1888 start has none; a flag later than the
 * day builds nothing.
 */
@Tag("slow")
class FloodlightFlagTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final LocalDate START_1965 = LocalDate.of(1965, 1, 1);

    private static SaveGame game;
    private static GameData data;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        data = db.getGameData();
        Season season = db.getSeasonByDataId("1965");
        assertNotNull(season);
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("boca-juniors")).seed(SEED));
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Club club(String id) {
        Club c = game.getAllClubs().stream().filter(x -> id.equals(x.getDataId())).findFirst().orElse(null);
        assertNotNull(c, id);
        return c;
    }

    @Test
    void aFlaggedGroundIsLitAtTheStartAndAnUnflaggedOneIsNot() {
        Club boca = club("boca-juniors"); // the player's club
        Club merlo = club("9-de-julio-merlo-1965"); // an AI club, generated "floodlights no"
        assertTrue(GroundHistory.floodlitFrom(data.get(GameData.GROUND, boca.getStadium().getDataId())) != null);
        assertTrue(Floodlights.lit(boca), "the flag puts the lights up");
        assertTrue(GroundWorks.built(boca, GroundWorks.FLOODLIGHTS));
        assertEquals(1, boca.getStadium().getBuilt().stream().filter(b -> GroundWorks.FLOODLIGHTS.equals(b.getKind()))
                .count(), "the ground record keeps the work for the viewer");
        assertFalse(Floodlights.lit(merlo));
    }

    @Test
    void everyClubFollowsItsGroundsFlag() {
        int lit = 0;
        for (Club c : game.getAllClubs()) {
            DataRecord g = c.getStadium() == null || c.getStadium().getDataId() == null ? null
                    : data.get(GameData.GROUND, c.getStadium().getDataId());
            boolean flagged = GroundHistory.floodlitFrom(g) != null
                    && !GroundHistory.floodlitFrom(g).isAfter(START_1965);
            assertEquals(flagged, Floodlights.lit(c), c.getDataId());
            lit += flagged ? 1 : 0;
        }
        assertTrue(lit > 0, "some 1965 grounds are flagged");
    }

    @Test
    void nightLightSeesAFlaggedGround() {
        LocalDateTime evening = LocalDateTime.of(1965, 3, 4, 20, 0);
        assertTrue(NightLight.groundLit(club("boca-juniors"), evening));
        assertFalse(NightLight.groundLit(club("9-de-julio-merlo-1965"), evening));
    }

    @Test
    void aFlagLaterThanTheDayBuildsNothingAndRunningAgainAddsNoSecondSet() {
        Club boca = club("boca-juniors");
        int before = boca.getCommittee().getGroundBuilt().size();
        assertEquals(0, Floodlights.fitAll(game, data, START_1965), "already lit: nothing fitted twice");
        assertEquals(before, boca.getCommittee().getGroundBuilt().size());
        Club merlo = club("9-de-julio-merlo-1965");
        assertFalse(Floodlights.fitFromData(merlo, data, LocalDate.of(1888, 9, 8)), "no flag, no lights");
    }
}
