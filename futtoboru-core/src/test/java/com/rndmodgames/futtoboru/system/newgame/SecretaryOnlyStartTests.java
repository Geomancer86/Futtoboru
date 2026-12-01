package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/** D36-9a: New Game offers the secretary only; the career starts as "Secretary" at a club. */
class SecretaryOnlyStartTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theOnlySelectableProfessionIsTheSecretary() throws java.io.IOException {
        Futtoboru app = new Futtoboru(1888L);
        app.prepareNewGame();
        List<Profession> offered = new NewCareerBuilder(app).professions();
        assertEquals(1, offered.size());
        assertTrue(offered.get(0).is(Profession.SECRETARY));
        assertTrue(NewCareerBuilder.hasClub(offered.get(0)));
        assertEquals("new_game_role_secretary", NewCareerBuilder.backgroundKey(offered.get(0)));
        LanguageBundleKeysTest.assertKeyInAllBundles("new_game_role_secretary");
        LanguageBundleKeysTest.assertKeyInAllBundles("new_game_role_secretary_hint");
        LanguageBundleKeysTest.assertKeyInAllBundles("new_game_role_secretary_only");
    }

    @Test
    void theCareerStartsAsSecretaryAtTheClub() {
        Futtoboru app = new Futtoboru(1888L);
        app.prepareNewGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(db.getCountryByDataId("england"));
        List<Country> selected = new ArrayList<>();
        selected.add(db.getCountryByDataId("england"));
        NewCareerChoices choices = new NewCareerChoices().season(db.getSeasonByDataId("1888-89")).manager(owner)
                .countries(selected).startingCountry(selected.get(0))
                .profession(new NewCareerBuilder(app).professions().get(0))
                .club(db.getClubByDataId("preston-north-end"));

        SaveGame game = new NewCareerBuilder(app).start(choices);

        assertTrue(game.getOwner().getPrimaryProfession().is(Profession.SECRETARY));
        assertNotNull(game.getCurrentClub());
        assertEquals("preston-north-end", game.getCurrentClub().getDataId());
        assertFalse(game.getAllLeagues().isEmpty());
    }
}
