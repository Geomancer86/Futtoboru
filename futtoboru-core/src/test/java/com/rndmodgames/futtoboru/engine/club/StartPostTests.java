package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * MGR-10 (D73): a new career starts in the rung the club holds on the start day: Secretary at Preston in 1888
 * (Wolves' AI man: Secretary-manager, sourced), Manager at an English club in 1965, the AI top posts alike (D31).
 */
@Tag("slow")
class StartPostTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private Club wolves;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        game.getOwner().setPrimaryProfession(
                DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
        preston = DatabaseLoader.getInstance().getClubByDataId("preston-north-end");
        wolves = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        assertNotNull(preston);
        assertNotNull(wolves);
    }

    @Test
    void an1888StartIsUnchanged() {
        assertEquals("secretary", StartPost.assign(game));
        assertEquals("secretary", game.getOwner().getContractTitle());
        assertEquals("Secretary", RoleTitles.shown(game, preston));
        Person wolvesMan = StaffRoles.topPostOf(game, wolves);
        assertNotNull(wolvesMan);
        assertEquals("secretary-manager", wolvesMan.getContractTitle(), "Wolves' sourced secretary-manager (D31)");
        StartPost.Card card = StartPost.of(RoleTitles.roles(game), preston, game.getGameDate().toLocalDate());
        assertEquals("Secretary", card.title());
        assertTrue(card.line().startsWith("Secretary"), card.line());
    }

    @Test
    void a1965StartMakesHimManagerWithTheContractTitle() throws java.io.IOException {
        game.setGameDate(LocalDateTime.of(1965, 8, 1, 12, 0));
        // a fresh 1965 world: no AI top post holds a title yet
        for (Person p : game.getAllPersons()) {
            if (p != null && p != game.getOwner()) {
                p.setContractTitle(null);
            }
        }
        assertEquals("manager", StartPost.assign(game));
        assertEquals("manager", game.getOwner().getContractTitle());
        assertEquals("manager", preston.getRung(), "the club latched its rung on the start day");
        assertEquals("Manager", RoleTitles.shown(game, preston));
        Person wolvesMan = StaffRoles.topPostOf(game, wolves);
        assertNotNull(wolvesMan);
        assertEquals("manager", wolvesMan.getContractTitle(), "an AI top post takes the same rung (D31)");

        StartPost.Card card = StartPost.of(RoleTitles.roles(game), preston, game.getGameDate().toLocalDate());
        assertEquals("manager", card.rung());
        assertTrue(card.powers().contains("the side"), card.powers());
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr10_sum_post");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr10_post_line");
    }

    @Test
    void withoutAClubHeHoldsNoPost() {
        game.getOwner().setContractTitle("manager");
        game.getOwner().setCurrentClubId(null);
        assertNull(StartPost.assign(game));
        assertNull(game.getOwner().getContractTitle(), "a saved profile carries no post into a new world");
    }

    @Test
    void theNewGameCardReadsTheRungOnTheStartDay() {
        assertEquals("manager",
                StartPost.preview(preston, LocalDate.of(1965, 8, 1), WorldMode.HISTORICAL, 1L).rung());
        assertEquals("secretary",
                StartPost.preview(preston, LocalDate.of(1888, 9, 1), WorldMode.HISTORICAL, 1L).rung());
        assertEquals("secretary-manager",
                StartPost.preview(wolves, LocalDate.of(1888, 9, 1), WorldMode.HISTORICAL, 1L).rung());
        assertNull(StartPost.preview(null, LocalDate.of(1888, 9, 1), WorldMode.HISTORICAL, 1L));

        NewCareerBuilder builder = new NewCareerBuilder(application);
        NewCareerChoices choices = new NewCareerChoices();
        choices.season(DatabaseLoader.getInstance().getSeasonByDataId("1888-89"));
        choices.profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
        assertNull(builder.startPost(choices), "no club, no post");
        choices.club(wolves);
        assertEquals("Secretary-manager", builder.startPost(choices).title());
        choices.profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SCOUT));
        assertNull(builder.startPost(choices), "a scout is not a club's top post");
    }
}
