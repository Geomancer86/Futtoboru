package com.rndmodgames.futtoboru.tables.widgets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.country.CountryScreenTable;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;

/**
 * UI-LINKS-A, headless (D46): the generic {@link EntityLink} routes each entity to its screen; the generic person page
 * renders a NON-self person (a committee-man-like person, not the player) and the player's own page; the country page
 * renders. Every wired screen fits at 1280x720 and 2560x1440.
 */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class EntityLinkTest extends ScreenHarness {

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
    }

    @Test
    void eachEntityRoutesToItsOwnScreen() {
        assertEquals(GameScreenId.PLAYER_DETAIL, route(seen -> EntityLink.openPlayer(seen::add, seen::add, new Player())));
        assertEquals(GameScreenId.PERSON_DETAILS, route(seen -> EntityLink.openPerson(seen::add, seen::add, new Person())));
        assertEquals(GameScreenId.CLUB_DETAIL, route(seen -> EntityLink.openClub(seen::add, seen::add, new Club())));
        assertEquals(GameScreenId.LEAGUE_DETAIL, route(seen -> EntityLink.openLeague(seen::add, seen::add, new League())));
        assertEquals(GameScreenId.CUP_DETAIL, route(seen -> EntityLink.openCup(seen::add, seen::add, new Competition())));
        assertEquals(GameScreenId.COUNTRY, route(seen -> EntityLink.openCountry(seen::add, seen::add, new Country())));
    }

    @Test
    void theTargetIsSelectedBeforeItsScreenShows() {
        List<Object> seen = new ArrayList<>();
        Person person = new Person();
        EntityLink.openPerson(seen::add, seen::add, person);
        assertEquals(2, seen.size());
        assertSame(person, seen.get(0), "the person is selected first");
        assertEquals(GameScreenId.PERSON_DETAILS, seen.get(1));

        seen.clear();
        Country country = new Country();
        EntityLink.openCountry(seen::add, seen::add, country);
        assertSame(country, seen.get(0), "the country is selected first");
        assertEquals(GameScreenId.COUNTRY, seen.get(1));
    }

    @Test
    void aClickActivatesTheLink() {
        AtomicInteger opened = new AtomicInteger();
        EntityLink link = new EntityLink("Someone", opened::incrementAndGet);
        Stage stage = stage();
        try {
            stage.addActor(link);
            ClickListener click = null;
            for (EventListener l : link.getListeners()) {
                if (l instanceof ClickListener) {
                    click = (ClickListener) l;
                }
            }
            assertNotNull(click, "a click listener");
            click.clicked(new InputEvent(), 0, 0);
            assertEquals(1, opened.get());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void withoutAMenuOrATargetItIsPlainText() {
        assertFalse(EntityLink.toCountry(null, new Country(), "Nowhere") instanceof EntityLink);
        assertFalse(EntityLink.toPerson(null, new Person(), "Nobody") instanceof EntityLink);
        assertEquals("Nobody", EntityLink.toPerson(null, new Person(), "Nobody").getText().toString());
    }

    @Test
    void theGenericPersonPageRendersANonSelfPerson() {
        Person man = nonSelfPerson();
        PersonDetailsScreenTable page = new PersonDetailsScreenTable(application);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                page.updateDynamicPersonComponents(man);
                place(stage, size, page);
                String where = where("person (non-self)", size);
                assertFits(stage, page, where);
                assertTrue(text(page).contains("Alf Common"), where + ": the person's name is shown");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void thePlayersOwnPageStillRenders() {
        PersonDetailsScreenTable page = new PersonDetailsScreenTable(application);
        Stage stage = stage();
        try {
            page.updateDynamicPersonComponents(save.getOwner());
            place(stage, SIZES[0], page);
            assertFits(stage, page, where("person (self)", SIZES[0]));
            assertTrue(text(page).length() > 0);
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theCountryPageRenders() {
        Country country = save.getOwner().getCountry();
        assertNotNull(country, "the player's country");
        CountryScreenTable page = new CountryScreenTable(application);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                page.updateDynamicComponents(country);
                String where = where("country", size);
                place(stage, size, page);
                assertFits(stage, page, where);
                assertTrue(text(page).contains(country.getCommonName()), where + ": the country's name is shown");
            } finally {
                stage.dispose();
            }
        }
    }

    /** routes an open into a capture list and returns the screen it asked for (the last thing shown) */
    private static GameScreenId route(java.util.function.Consumer<List<Object>> open) {
        List<Object> seen = new ArrayList<>();
        open.accept(seen);
        return (GameScreenId) seen.get(seen.size() - 1);
    }

    /** a person who is not the player: a committee-man-like figure with a name and a known country */
    private Person nonSelfPerson() {
        Person man = new Person();
        man.setName("Alf");
        man.setLastname("Common");
        man.setCountry(save.getOwner().getCountry());
        man.setCurrentCountry(save.getOwner().getCurrentCountry());
        man.setReputation(55);
        return man;
    }
}
