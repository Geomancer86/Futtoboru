package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-14: a season whose data says startAt "opening" (1965-66, 1965) starts its career on the first League Saturday
 * after the board's close season and one letter; the April choice starts on the pack's day.
 */
@Tag("slow")
class StartAtOpeningTests extends BaseTest {

    private static final long SEED = 1965L;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame start(StartDate start) {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        NewCareerBuilder builder = new NewCareerBuilder(app);
        NewCareerChoices choices = new NewCareerChoices().season(db.getSeasonByDataId("1965-66")).manager(owner)
                .countries(selected).startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("liverpool")).seed(SEED).startDate(start);
        assertEquals(StartDate.OPENING, builder.defaultStart(choices.season()), "the data flag makes it the default");
        return builder.start(choices);
    }

    @Test
    void theFlagLandsOnTheOpeningSaturdayWithOneLetterAndTheFixturesIntact() {
        SaveGame game = start(StartDate.OPENING);
        LocalDate day = game.getGameDate().toLocalDate();
        assertEquals(LocalDate.of(1965, 8, 21), day, "the first League Saturday of 1965-66");
        assertEquals(DayOfWeek.SATURDAY, day.getDayOfWeek());
        assertEquals(game.getGameDate(), game.getGameStartDate());
        assertFalse(game.isCommitteeInCharge());
        assertEquals("opening", game.getWorld().get(StartDate.WORLD_KEY));
        Club club = game.getCurrentClub();
        assertNotNull(club);
        assertNotNull(AugustStart.firstLeagueMatch(club), "the League fixtures are intact");
        assertFalse(AugustStart.firstLeagueMatch(club).toLocalDate().isBefore(day), "the first League match is not past");
        int letters = 0;
        for (Message m : game.getAllMessages()) {
            if (AugustStart.MSG_SUMMARY.equals(m.getMessageType())) {
                letters++;
                assertFalse(m.getPlainTextMessage().contains("{"), m.getPlainTextMessage());
            }
        }
        assertEquals(1, letters, "ONE summary letter");
    }

    @Test
    void aprilStartsOnThePacksDay() {
        SaveGame game = start(StartDate.APRIL);
        assertEquals(LocalDateTime.of(1965, 4, 1, 4, 0), game.getGameDate());
        for (Message m : game.getAllMessages()) {
            assertFalse(AugustStart.MSG_SUMMARY.equals(m.getMessageType()), "no close-season letter");
        }
        assertNull(game.getWorld().get(StartDate.WORLD_KEY));
    }

    @Test
    void theOpeningDayFollowsTheCountrysCalendar() {
        assertEquals(LocalDate.of(1965, 8, 21),
                StartDate.openingDay(LocalDateTime.of(1965, 4, 1, 4, 0), "england").toLocalDate());
        LocalDateTime arg = StartDate.openingDay(LocalDateTime.of(1965, 1, 1, 4, 0), "argentina");
        assertTrue(arg.isAfter(LocalDateTime.of(1965, 1, 1, 4, 0)), "the Primera opens after 1 January: " + arg);
    }
}
