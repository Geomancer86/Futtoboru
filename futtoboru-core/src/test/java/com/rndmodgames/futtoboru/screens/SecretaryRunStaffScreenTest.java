package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.tables.club.StaffScreenTable;

/**
 * CLUB-NOMGR (D31, D46): the Staff page of a 1965 career at a secretary-run club (Queen's Park, the pack's
 * `managerPost: "secretary"`) names the Secretary and the committee in the manager's place, at both window sizes.
 */
@Tag("slow")
class SecretaryRunStaffScreenTest extends SaveScreenHarness {

    @Test
    void theStaffPageShowsTheSecretaryAndTheCommittee() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        application.prepareNewGame(1965L, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country scotland = db.getCountryByDataId("scotland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(scotland);
        SaveGame g = new NewCareerBuilder(application).start(new NewCareerChoices()
                .season(db.getSeasonByDataId("1965-66")).manager(owner).countries(List.of(scotland))
                .startingCountry(scotland).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("queens-park")).seed(1965L));
        NewGameFixture.bind(application, g);
        game = g;
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.STAFF);
            String where = "staff " + size[0] + "x" + size[1];
            assertNotNull(find(StaffScreenTable.CARD_NAME + 0), where + ": the top post's card");
            String page = text(stage().getRoot());
            assertTrue(page.contains("Secretary"), where + "\n" + page);
            assertTrue(page.contains("The committee decides") || page.contains("committee"), where + "\n" + page);
            assertFalse(page.contains("Manager"), where + ": no manager post\n" + page);
            assertFalse(page.contains("staff_overview_"), where + ": a raw key\n" + page);
            assertSound(where);
        }
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }
}
