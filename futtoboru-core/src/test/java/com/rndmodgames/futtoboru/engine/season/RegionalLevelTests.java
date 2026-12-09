package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * ARG67-04b: a regional league is level 1 of its own pyramid, but every system that compares clubs across pyramids
 * (stature, fee and wage scale, gates, job board) reads {@link Leagues#effectiveLevelOf}: below the national bottom
 * division. National leagues keep their plain level.
 */
@Tag("slow") // a Testland world, ~5 s
class RegionalLevelTests {

    private static final long SEED = 1904L;

    @AfterEach
    void reset() {
        GameData.setModsFolder(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aRegionalLeagueRanksBelowTheNationalBottomDivisionAndNationalLeaguesAreUnchanged() throws Exception {
        GameData.setModsFolder(new File(getClass().getClassLoader().getResource("regional/data").toURI()));
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1900");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country home = db.getCountryByDataId("testland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(home);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1900"))
                .manager(owner).countries(List.of(home)).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("testland-ashby"))
                .ecsEngine(false).seed(SEED));
        League top = Leagues.byDataId(game, "testland-league");
        League north = Leagues.byDataId(game, "testland-north-league");
        assertNotNull(north);
        assertEquals(1, Leagues.levelOf(game, north), "its own pyramid's top: the plain level is unchanged");
        assertEquals(1, Leagues.effectiveLevelOf(game, top), "national clubs unchanged");
        assertEquals(2, Pyramids.levelsAbove("testland-north"), "below the national pyramid's two levels");
        assertEquals(0, Pyramids.levelsAbove("testland-pyramid"));
        assertEquals(3, Leagues.effectiveLevelOf(game, north), "a regional champion sits below national level 2");
    }
}
