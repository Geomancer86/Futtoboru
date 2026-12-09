package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * START-AUG (D57 Q-G6): an August start. The committee runs the club through the close season (the AI's own path), so
 * the career begins on 1 August 1888 with a registered squad, a trainer, friendlies and the League fixtures, and one
 * letter saying what was done and why; the same seed gives the same game; April is unchanged.
 */
@Tag("slow")
class AugustStartTests extends BaseTest {

    private static final long SEED = 1888L;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Futtoboru freshApp() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        return app;
    }

    private static NewCareerChoices choices(StartDate start) {
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        return new NewCareerChoices().season(DatabaseLoader.getInstance().getSeasonByDataId("1888-89"))
                .manager(owner).countries(selected).startingCountry(england)
                .profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY))
                .club(DatabaseLoader.getInstance().getClubByDataId("preston-north-end")).startDate(start);
    }

    private static Message ofType(SaveGame game, String type) {
        for (Message m : game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theDeskDayIsTheFirstOfAugustOfTheSeasonsYear() {
        LocalDateTime april = LocalDateTime.of(1888, 4, 1, 4, 0);
        assertEquals(april, StartDate.APRIL.deskDay(april));
        assertEquals(LocalDateTime.of(1888, 8, 1, 4, 0), StartDate.AUGUST.deskDay(april));
        // a season that already starts after August keeps its own start
        LocalDateTime late = LocalDateTime.of(1888, 9, 1, 4, 0);
        assertEquals(late, StartDate.AUGUST.deskDay(late));
        for (StartDate s : StartDate.values()) {
            assertFalse(LanguageModLoader.getValue(s.labelKey()).isBlank(), s.labelKey());
            assertFalse(LanguageModLoader.getValue(s.whyKey()).isBlank(), s.whyKey());
        }
    }

    @Test
    void anAugustStartLeavesTheClubReadyAndSaysWhy() {
        SaveGame game = new NewCareerBuilder(freshApp()).start(choices(StartDate.AUGUST));

        assertEquals(LocalDateTime.of(1888, 8, 1, 4, 0), game.getGameDate(), "the career begins on 1 August");
        assertEquals(game.getGameDate(), game.getGameStartDate());
        assertFalse(game.isCommitteeInCharge());
        assertEquals("august", game.getWorld().get(StartDate.WORLD_KEY));
        Club club = game.getCurrentClub();
        assertNotNull(club, "the secretary is at his club");
        assertEquals("preston-north-end", club.getDataId());

        int fit = 0;
        for (Player p : club.getPlayers()) {
            if (Availability.isAvailable(p, game.getGameDate())) {
                fit++;
            }
        }
        assertTrue(fit >= 11, "a registered squad of at least 11 fit men, was " + fit);
        assertNotNull(StaffRoles.trainerOf(game, club), "a trainer engaged");
        LocalDateTime firstLeague = AugustStart.firstLeagueMatch(club);
        assertTrue(firstLeague != null || AugustStart.friendlies(club, null) > 0, "friendlies or the fixtures ready");
        if (firstLeague != null) {
            assertTrue(firstLeague.isAfter(game.getGameDate()), "the first League match is still to come");
        }

        Message letter = ofType(game, AugustStart.MSG_SUMMARY);
        assertNotNull(letter, "the committee's letter");
        assertFalse(Boolean.TRUE.equals(letter.getIsRead()));
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains("Why:"), text);
        assertFalse(text.contains("{"), "every placeholder filled: " + text);
        assertNotNull(ofType(game, "WELCOME"), "the welcome letter too");
        for (Message m : game.getAllMessages()) {
            assertFalse(m.getMessageType() != null && m.getMessageType().equals("JOB_OFFER"),
                    "no job-board letter from the months away: " + m.getTitle());
        }
        // the secretary keeps his post: nobody was appointed to it, no job letter reached him
        assertEquals(game.getOwner().getCurrentClubId(), club.getId());
    }

    @Test
    void theSameSeedGivesTheSameAugustAndAprilIsUnchanged() {
        SaveGame a = new NewCareerBuilder(freshApp()).start(choices(StartDate.AUGUST));
        String fa = GameFingerprint.of(a).toString();
        String letterA = ofType(a, AugustStart.MSG_SUMMARY).getPlainTextMessage();
        SaveGame b = new NewCareerBuilder(freshApp()).start(choices(StartDate.AUGUST));
        assertEquals(fa, GameFingerprint.of(b).toString(), "same seed, same close season");
        assertEquals(letterA, ofType(b, AugustStart.MSG_SUMMARY).getPlainTextMessage());

        SaveGame april = new NewCareerBuilder(freshApp()).start(choices(StartDate.APRIL));
        SaveGame plain = new NewCareerBuilder(freshApp()).start(choices(null));
        assertEquals(LocalDateTime.of(1888, 4, 1, 4, 0), april.getGameDate());
        assertNull(april.getWorld().get(StartDate.WORLD_KEY), "April writes nothing new in the save");
        assertNull(ofType(april, AugustStart.MSG_SUMMARY));
        assertEquals(GameFingerprint.of(plain).toString(), GameFingerprint.of(april).toString(),
                "April is the default start");
    }
}
