package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.AskingPrice;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.TransferGates;
import com.rndmodgames.futtoboru.engine.recruitment.TransferWindow;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SIGN-UX-01, headless: the Signing view (a stepper: Target, Talks with his club, Talks with him, Done) carries the
 * 1965 England fee route and the 1888 free-man route by pressing its own buttons, says where things stand in words,
 * greys what the era forbids with a why, and fits 1920x1080, 2560x1440 and 3840x2160 (1280x720 a smoke check).
 */
@Tag("slow")
class SigningViewTests extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1920, 1080, 1 }, { 2560, 1440, 1 }, { 3840, 2160, 1 }, { 1280, 720, 1 } };

    private Futtoboru app;
    private SaveGame game;

    @AfterEach
    void tearDown() {
        LanguageModLoader.useCountry(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private SaveGame start(long seed, String seasonId, String countryId, String clubId, String profession,
            LocalDateTime birth) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        app = new Futtoboru(seed);
        app.prepareNewGame(seed, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country home = db.getCountryByDataId(countryId);
        Person owner = new Person();
        owner.setName("Sign");
        owner.setLastname("Tester");
        owner.setBirthDate(birth);
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        selected.add(home);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId(seasonId))
                .manager(owner).countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(profession)).club(db.getClubByDataId(clubId))
                .ecsEngine(false).seed(seed));
        app.getScriptsManager().checkGameScripts();
        return game;
    }

    private void nextDay() {
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime before = game.getGameDate();
        for (int press = 0; press < 8; press++) {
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
            if (game.getGameDate().isAfter(before)) {
                return;
            }
        }
        throw new AssertionError("the day did not move from " + before);
    }

    private LocalDate today() {
        return game.getGameDate().toLocalDate();
    }

    private Club clubOf(Player p) {
        return game.getClubById(p.getPerson().getCurrentClubId());
    }

    private Player findMan(Club buyer) {
        for (Club seller : ContractManager.uniqueClubs(game)) {
            if (seller.getId() == null || seller.getId().equals(buyer.getId()) || seller.getCountry() == null
                    || buyer.getCountry() == null
                    || !seller.getCountry().getDataId().equals(buyer.getCountry().getDataId())) {
                continue;
            }
            List<Player> men = new ArrayList<>(seller.getPlayers());
            men.sort((a, b) -> Long.compare(a.getId(), b.getId()));
            for (Player p : men) {
                if (p.getPerson() == null || !TransferGates.allowed(p, seller, buyer, today())
                        || (seller.getPlayers().size() < 20 && men.indexOf(p) < 14)) {
                    continue;
                }
                AskingPrice.Ask ask = AskingPrice.answer(game, seller, p, today().atTime(10, 0));
                if (ask.pence() != null && !ask.willNotSell() && ask.pence() < 240 * 30000) {
                    return p;
                }
            }
        }
        return null;
    }

    private VisTable view(Club buyer, Player man, RandomSource root) {
        return SigningView.view(game, buyer, man, game.getGameDate(), root, () -> { });
    }

    private static VisTextButton named(VisTable v, String name) {
        return (VisTextButton) v.findActor(name);
    }

    private static String steps(VisTable v) {
        return ((Label) v.findActor(SigningView.STEPS)).getText().toString();
    }

    @Test
    void england1965TheFeeRouteRunsThroughTheStepper() {
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        Club buyer = game.getCurrentClub();
        buyer.setClubBalance(new BigDecimal("900000"));
        Player man = findMan(buyer);
        assertNotNull(man, "a man on another club's books");
        Club seller = clubOf(man);
        for (int i = 0; i < 200 && TransferWindow.closed(game, buyer, seller, today()); i++) {
            nextDay();
        }
        RandomSource root = Futtoboru.randomOf(app);

        // 1 Target: who he is, his club, the gates in words, one Begin
        assertEquals(SigningView.Step.TARGET, SigningView.step(game, buyer, man));
        VisTable v = view(buyer, man, root);
        assertTrue(steps(v).contains("[1 " + LanguageModLoader.getValue("signux01_step_target") + "]"), steps(v));
        String where = ((Label) v.findActor(SigningView.WHERE)).getText().toString();
        assertTrue(where.contains(seller.getName()) && !where.contains("signux01_"), where);
        assertNotNull(v.findActor(SigningView.GATES));
        VisTextButton begin = named(v, SigningView.BEGIN);
        assertNotNull(begin);
        assertFalse(begin.isDisabled(), "the gates are open");
        press(begin);

        // 2 Talks with his club: the bid form, a fair offer in one click, send
        assertEquals(SigningView.Step.CLUB, SigningView.step(game, buyer, man));
        for (int round = 0; round < 3 && SigningView.step(game, buyer, man) == SigningView.Step.CLUB; round++) {
            v = view(buyer, man, root);
            assertNotNull(v.findActor(BidForm.NAME), "the bid form is the step body");
            assertNotNull(named(v, SigningView.BACK), "undo-safe: a way back to the target");
            press(named(v, FairOfferView.BUTTON));
            v = view(buyer, man, root);
            press(named(v, BidForm.SEND));
        }

        // 3 Talks with him: the terms step with a fair default, nothing paid yet
        assertEquals(SigningView.Step.HIM, SigningView.step(game, buyer, man), "the fee is agreed");
        assertTrue(seller.getPlayers().contains(man), "nothing moves before he agrees");
        for (int round = 0; round < 4 && SigningView.step(game, buyer, man) == SigningView.Step.HIM; round++) {
            v = view(buyer, man, root);
            assertNotNull(v.findActor(BidForm.TERMS), "the terms step is the body");
            if (round == 0) { // he may ask for more: the form then holds his figure, and the second send meets it
                press(named(v, FairOfferView.BUTTON));
                v = view(buyer, man, root);
            }
            press(named(v, BidForm.TERMS_SEND));
        }

        // 4 Done
        assertEquals(SigningView.Step.DONE, SigningView.step(game, buyer, man));
        BidTalk talk = BidTalks.find(game, buyer, man);
        assertTrue(talk != null && talk.isDone());
        for (int i = 0; i < 20 && !buyer.getPlayers().contains(man); i++) {
            nextDay();
        }
        assertTrue(buyer.getPlayers().contains(man), "he is in the squad once registered");
        assertFalse(seller.getPlayers().contains(man));
    }

    @Test
    void england1888TheFreeManSkipsTheClubStep() {
        start(1888L, "1888-89", "england", "preston-north-end", Profession.SECRETARY,
                LocalDateTime.of(1856, 3, 1, 0, 0));
        Club club = game.getCurrentClub();
        String region = CandidatePools.homeRegionOf(game, club).dataId();
        Player man = null;
        for (Candidate c : CandidatePools.inRegion(game, region)) {
            Player p = c.getPlayer();
            if (p != null && p.getPerson() != null && Signings.whyNot(game, club, p, today()) == null
                    && !Signings.gentleman(game, p)) {
                man = p;
                break;
            }
        }
        assertNotNull(man, "a free man the club may engage");
        assertTrue(Shortlists.add(game, club, man, game.getGameDate()));
        RandomSource root = Futtoboru.randomOf(app);

        VisTable v = view(club, man, root);
        assertEquals(SigningView.Step.TARGET, SigningView.step(game, club, man));
        String s = steps(v);
        assertTrue(s.contains(LanguageModLoader.getValue("signux01_step_skipped")), "step 2 is marked not needed: " + s);
        press(named(v, SigningView.BEGIN));

        assertEquals(SigningView.Step.HIM, SigningView.step(game, club, man), "straight to his terms");
        v = view(club, man, root);
        assertNull(v.findActor(BidForm.NAME), "no club to settle with");
        VisTextButton send = (VisTextButton) buttonLabelled(v, LanguageModLoader.getValue("signing_send"));
        assertNotNull(send, "the terms form is the step body");
        press(send);

        assertEquals(SigningView.Step.DONE, SigningView.step(game, club, man));
        assertNotNull(Signings.openOffer(game, club.getId(), man.getId()), "the terms are with him");
        v = view(club, man, root);
        assertNotNull(v.findActor(SigningView.DONE));
    }

    @Test
    void theTargetStepShowsTheGatesAndFitsOnThePlayerPage() {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        Club villa = null;
        for (Club c : g.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            }
        }
        g.setGameDate(LocalDateTime.of(1894, 10, 1, 9, 0));
        Player theirs = villa.getPlayers().get(Math.min(villa.getPlayers().size() - 1, 5));
        for (float[] size : PAGE_SIZES) {
            Stage stage = stage();
            try {
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(theirs);
                place(stage, size, screen);
                String w = where("signing target", size);
                assertNotNull(screen.findActor(SigningView.NAME), w);
                Label steps = screen.findActor(SigningView.STEPS);
                assertNotNull(steps, w);
                assertTrue(steps.getText().toString().contains("[1 "), w);
                assertNotNull(screen.findActor(SigningView.BEGIN), w);
                assertFalse(text(screen).contains("signux01_"), w + ": no raw keys");
                assertFits(stage, screen, w);
                // Begin opens the club step (the bid form) when the gates are open
                VisTextButton begin = screen.findActor(SigningView.BEGIN);
                if (!begin.isDisabled()) {
                    press(begin);
                    settle(stage);
                    assertNotNull(screen.findActor(BidForm.NAME), w + ": the club step");
                    assertTrue(((Label) screen.findActor(SigningView.STEPS)).getText().toString().contains("[2 "), w);
                    assertFits(stage, screen, w + " club step");
                    // undo-safe: Back returns to the target
                    press(screen.findActor(SigningView.BACK));
                    settle(stage);
                    assertNotNull(screen.findActor(SigningView.BEGIN), w + ": back at the target");
                }
            } finally {
                stage.dispose();
            }
        }
    }
}
