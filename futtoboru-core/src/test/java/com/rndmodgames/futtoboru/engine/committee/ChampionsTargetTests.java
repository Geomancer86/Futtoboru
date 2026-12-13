package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/** FIX-REV3-CAREER (REV3-11): Liverpool 1965-66 (champions 1963-64) are asked to aim high, not "top 18 of 22". */
@Tag("slow")
class ChampionsTargetTests {

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void recentChampionsAreAskedToAimHigh() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1965L);
        app.prepareNewGame(1965L, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(england);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1965-66"))
                .manager(owner).countries(new ArrayList<>(List.of(england))).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .ecsEngine(false).seed(1965L));
        ClubCommittee c = game.getCurrentClub().getCommittee();
        CommitteeManager.setExpectations(game, game.getCurrentClub(), c, 1965, game.getGameDate());
        assertNotNull(c.getTargetPosition());
        assertTrue(c.getTargetPosition() <= 5, "top " + c.getTargetPosition() + " of " + c.getLeagueSize());
        assertEquals(2, CommitteeManager.championAgo(game.getCurrentClub(), 1965));
    }
}
