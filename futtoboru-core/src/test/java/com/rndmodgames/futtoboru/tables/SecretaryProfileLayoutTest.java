package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.DressingRoom;
import com.rndmodgames.futtoboru.engine.career.Spells;
import com.rndmodgames.futtoboru.engine.jobs.FameLog;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-08, headless (D46): the secretary profile (five audiences in words and stars, background, spells table) on
 * the player's page and on another secretary's, at 1280x720 and 2560x1440; the page fits and every button listens.
 */
@Tag("slow")
class SecretaryProfileLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        assertNotNull(mine);
    }

    private void check(Person man, String what, String... expected) {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(man);
                place(stage, size, screen);
                String where = where(what, size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                for (String key : new String[] { "sp_title", "sp_aud_committee", "sp_aud_players", "sp_aud_press",
                        "sp_aud_fame", "sp_aud_peers", "sp_spells", "career_background" }) {
                    assertTrue(shown.contains(LanguageModLoader.getValue(key)), where + ": " + key);
                }
                for (String e : expected) {
                    assertTrue(shown.contains(e), where + ": " + e);
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void thePlayersOwnPageShowsTheFiveAudiencesTheWhyLinesAndHisSpells() {
        Person me = save.getOwner();
        DressingRoom.promise(me, false, LocalDate.of(1889, 3, 1));
        Spells.observe(mine, me, LocalDate.of(1888, 9, 1));
        FameLog.add(me, 1888, 6, List.of("title"));
        check(me, "profile owner", LanguageModLoader.getValue("dr_why_promise_broken"), mine.getName(),
                LanguageModLoader.getValue("sp_offices_none")); // GB-2: the offices row
        save.getDelegateBook().put("office football-league committee", "1889");
        check(me, "profile owner, committee", LanguageModLoader.format("sp_offices_committee", "1889"));
        save.getDelegateBook().put("office fa council", "1890"); // GB-3: both routes in the one row
        check(me, "profile owner, committee and council", LanguageModLoader.format("sp_offices_committee", "1889"),
                LanguageModLoader.format("sp_offices_council", "1890"));
    }

    @Test
    void anotherSecretarysPageShowsTheSameProfile() {
        Person ai = new Person();
        ai.setName("Harry");
        ai.setLastname("Jones");
        ai.setBackgroundId("schoolmaster");
        ai.setCurrentClubId(mine.getId());
        DressingRoom.promise(ai, true, LocalDate.of(1890, 3, 1));
        Spells.observe(mine, ai, LocalDate.of(1889, 9, 1));
        check(ai, "profile ai", LanguageModLoader.getValue("career_bg_schoolmaster"),
                LanguageModLoader.getValue("dr_why_promise_kept"), LanguageModLoader.getValue("sp_aud_peers_unknown"));
    }

    @Test
    void aSecretaryOutOfAPostAndWithNoSpellsStillReads() {
        Person man = new Person();
        man.setName("Tom");
        man.setLastname("Watson");
        man.setBackgroundId("clerk");
        check(man, "profile idle", LanguageModLoader.getValue("sp_spells_none"));
    }
}
