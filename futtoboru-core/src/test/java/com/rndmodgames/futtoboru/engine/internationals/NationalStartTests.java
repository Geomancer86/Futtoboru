package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * NAT-24 (D88 Q-NAT-1 = B): a New Career may start in a national post where the start date's selection row allows it.
 * A sourced holder's side is listed as unavailable with its why line; the flow starts a 1965-66 career with no club in
 * a side the data allows, the desk shows on day one and Continue runs seven days.
 */
@Tag("slow") // D111: 62 s, over the 2 s of a per-merge test
class NationalStartTests {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";

    @AfterAll
    static void finish() {
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Futtoboru prepare() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        return app;
    }

    @Test
    void aSideWithASourcedHolderIsListedAsUnavailableWithItsWhyLine() {
        Futtoboru app = prepare();
        LocalDate day = NewCareerBuilder.startDay(DatabaseLoader.getInstance().getSeasonByDataId(SEASON));
        NationalData data = NationalOffers.loaded();
        assertNotNull(data);
        List<NationalStart.Option> options = NationalStart.options(data, day);
        assertFalse(options.isEmpty(), "the data lists its sides");
        boolean sourced = false;
        boolean open = false;
        for (NationalStart.Option o : options) {
            NationalData.Selection row = data.selection(o.country(), day);
            boolean holder = row != null && row.person() != null && !row.person().isBlank();
            if (holder) {
                sourced = true;
                assertFalse(o.available(), o.country() + ": a sourced holder is never displaced");
                assertTrue(o.why().contains(row.person()), o.why());
            } else if (row != null && !"manager".equals(row.mode()) && !"committee-manager".equals(row.mode())) {
                assertFalse(o.available(), o.country() + ": a committee-mode row offers no post");
                assertFalse(o.why().isBlank());
            } else {
                open = true;
                assertTrue(o.available(), o.country());
            }
            assertFalse(o.why().isBlank());
        }
        assertTrue(sourced && open, "the data of the start has both kinds of side");
        assertNotNull(app);
    }

    @Test
    void aCareerStartsInANationalPostWithNoClubAndContinueRunsSevenDays() {
        Futtoboru app = prepare();
        DatabaseLoader db = DatabaseLoader.getInstance();
        LocalDate day = NewCareerBuilder.startDay(db.getSeasonByDataId(SEASON));
        NationalData data = NationalOffers.loaded();
        String side = null;
        String held = null;
        for (NationalStart.Option o : NationalStart.options(data, day)) {
            if (o.available() && side == null) {
                side = o.country();
            } else if (!o.available() && held == null) {
                held = o.country();
            }
        }
        assertNotNull(side, "the data allows a side");
        assertNotNull(held, "the data holds a side back");

        Person owner = new Person();
        owner.setName("Bot");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        Country home = db.getCountryByDataId("scotland");
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>(List.of(db.getCountryByDataId("england"), home));
        NewCareerChoices choices = new NewCareerChoices().season(db.getSeasonByDataId(SEASON)).manager(owner)
                .countries(selected).startingCountry(home).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(null).ecsEngine(false).seed(SEED).nationalPost(held);

        assertFalse(NationalStart.available(data, held, day), "a held-back side is never taken");
        choices.nationalPost(side);
        SaveGame game = new NewCareerBuilder(app).start(choices);
        assertTrue(NationalJob.holds(game, side));
        assertTrue(NationalJob.deskOnly(game), "no club: the national desk is the whole job");
        assertTrue(MenuEntries.hasNationalPost(game));
        assertFalse(MenuEntries.hasClub(game));
        NationalDesk desk = NationalDesk.of(game, game.getGameDate().toLocalDate());
        assertNotNull(desk, "the desk shows on day one");
        assertEquals(side, desk.country());

        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime first = game.getGameDate();
        for (int i = 0; i < 7; i++) {
            LocalDateTime before = game.getGameDate();
            for (int press = 0; press < 8 && !game.getGameDate().isAfter(before); press++) {
                for (Message m : game.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    engine.playMatchAndContinue();
                } else {
                    engine.continueGame();
                }
            }
            assertTrue(game.getGameDate().isAfter(before), "day " + i + " moved");
        }
        assertEquals(first.plusDays(7), game.getGameDate());
        assertTrue(NationalJob.holds(game, side), "the post stays his");
    }

    /** a body that does not allow both (unsourced: not allowed) refuses a club and its post together */
    @Test
    void aClubAndAPostTheBodyDoesNotAllowTogetherAreRefused() {
        Futtoboru app = prepare();
        DatabaseLoader db = DatabaseLoader.getInstance();
        LocalDate day = NewCareerBuilder.startDay(db.getSeasonByDataId(SEASON));
        NationalData data = NationalOffers.loaded();
        String side = null;
        for (NationalStart.Option o : NationalStart.options(data, day)) {
            if (o.available() && !NationalStart.mayHoldClub(data, o.country(), day)) {
                side = o.country();
                break;
            }
        }
        assertNotNull(side, "an open side whose body does not allow both");
        Person owner = new Person();
        owner.setName("Bot");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        Country england = db.getCountryByDataId("england");
        owner.setCountry(england);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId(SEASON))
                .manager(owner).countries(new ArrayList<>(List.of(england))).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .ecsEngine(false).seed(SEED).nationalPost(side));
        assertFalse(NationalJob.holds(game), "refused: he keeps the club");
        assertNotNull(game.getCurrentClub());
    }
}
