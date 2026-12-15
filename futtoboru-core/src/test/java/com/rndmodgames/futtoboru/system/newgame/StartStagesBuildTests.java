package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** FIX-LOADING: a real August 1888 career build tells its stages in order, with the close season's days between */
@Tag("slow")
class StartStagesBuildTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theBuildAdvancesThroughNamedStages() {
        Futtoboru app = new Futtoboru(1888L);
        app.prepareNewGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>(List.of(england));
        List<String> stages = new ArrayList<>();
        int[] days = { 0 };
        StartProgress progress = new StartProgress() {
            @Override
            public void stage(String key) {
                stages.add(key);
            }

            @Override
            public void day(int done, int total, java.time.LocalDate date) {
                days[0]++;
                if (stages.isEmpty() || !StartRun.CLOSE_SEASON.equals(stages.get(stages.size() - 1))) {
                    stages.add(StartRun.CLOSE_SEASON);
                }
            }
        };
        new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1888-89"))
                .manager(owner).countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("preston-north-end")).startDate(StartDate.AUGUST).progress(progress));
        assertEquals(List.of(StartRun.SETUP, StartRun.CLOSE_SEASON, StartRun.DESK), stages);
        assertTrue(days[0] > 1, "the days were told");
    }
}
