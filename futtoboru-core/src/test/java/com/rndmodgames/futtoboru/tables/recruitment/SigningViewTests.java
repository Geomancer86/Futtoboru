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
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.tables.widgets.MarkedText;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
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
    /** countries the next career also plays (none by default) */
    private String[] alsoCountries = {};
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
        for (String also : alsoCountries) { // SIGN-FOLLOW: other countries in the world (the abroad route)
            selected.add(db.getCountryByDataId(also));
        }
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
        return findMan(buyer, false);
    }

    /** his club could field its side without him: it refuses the bid otherwise */
    private static boolean spared(Club seller, Player p) {
        List<Player> rest = new ArrayList<>(seller.getPlayers());
        rest.remove(p);
        return com.rndmodgames.futtoboru.engine.team.ClubShape.canField(
                com.rndmodgames.futtoboru.engine.team.ClubShape.of(seller), rest);
    }

    /** a man another club would sell at a price we can pay: at home, or ({@code abroad}) at a club of another country */
    private Player findMan(Club buyer, boolean abroad) {
        for (Club seller : ContractManager.uniqueClubs(game)) {
            if (seller.getId() == null || seller.getId().equals(buyer.getId()) || seller.getCountry() == null
                    || buyer.getCountry() == null
                    || seller.getCountry().getDataId().equals(buyer.getCountry().getDataId()) == abroad) {
                continue;
            }
            List<Player> men = new ArrayList<>(seller.getPlayers());
            men.sort((a, b) -> Long.compare(a.getId(), b.getId()));
            for (Player p : men) {
                if (p.getPerson() == null || !TransferGates.allowed(p, seller, buyer, today())
                        // the FA Council refuses one such registration in five (CouncilRefundTests): not this man's
                        || !com.rndmodgames.futtoboru.engine.recruitment.Registrations.councilConsents(
                                Futtoboru.randomOf(app), p.getId(), buyer.getId(),
                                com.rndmodgames.futtoboru.engine.recruitment.CandidatePools.poolSeason(game, today()))
                        || (seller.getPlayers().size() < 20 && men.indexOf(p) < 14)
                        || !spared(seller, p)) {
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

    /** SIGN-FOLLOW: what a click on a name in the where line opened */
    private static final class Opened implements java.util.function.Consumer<LetterTokens.Target> {
        final List<LetterTokens.Target> seen = new ArrayList<>();

        @Override
        public void accept(LetterTokens.Target t) {
            seen.add(t);
        }
    }

    private static SaveGame reload(SaveGame g) {
        LoadResult back = SaveCodec.decode(SaveCodec.encode(g, "SIGN-FOLLOW", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), back.toString());
        return back.getGame();
    }

    @Test
    void theStepAndTheDraftSurviveASaveAndALoad() {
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
        assertNotNull(man);
        assertTrue(Shortlists.add(game, club, man, game.getGameDate()));
        RandomSource root = Futtoboru.randomOf(app);
        press(named(view(club, man, root), SigningView.BEGIN));
        assertEquals(SigningView.Step.HIM, SigningView.step(game, club, man));
        Offer draft = game.getSigningSteps().get(0).getDraft();
        assertNotNull(draft, "the draft is in the save");
        Signings.stepWage(draft, 3);
        int weekly = draft.getWeeklyPence();

        SaveGame loaded = reload(game);
        Club club2 = loaded.getClubById(club.getId());
        Player man2 = Registrations.findMan(loaded, man.getId());
        assertNotNull(man2, "the man is in the loaded game");
        assertEquals(SigningView.Step.HIM, SigningView.step(loaded, club2, man2), "the same step after a load");
        assertEquals(weekly, loaded.getSigningSteps().get(0).getDraft().getWeeklyPence(), "the same draft");
        // a v21 save (no steps) loads empty and its views open at the Target
        game.getSigningSteps().clear();
        String v21 = SaveCodec.encode(game, "SIGN-FOLLOW", LocalDateTime.of(2000, 1, 1, 0, 0))
                .replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 21");
        LoadResult old = SaveCodec.decode(v21);
        assertTrue(old.isLoaded(), old.toString());
        assertTrue(old.getGame().getSigningSteps().isEmpty());
        assertTrue(SaveCodec.SAVE_VERSION >= 22);
    }

    @Test
    void england1965TheClubStepSurvivesALoadAndTheWhereLineLinks() {
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        Club buyer = game.getCurrentClub();
        buyer.setClubBalance(new BigDecimal("900000"));
        Player man = findMan(buyer);
        assertNotNull(man);
        Club seller = clubOf(man);
        RandomSource root = Futtoboru.randomOf(app);
        Opened opened = new Opened();
        VisTable v = SigningView.view(game, buyer, man, game.getGameDate(), root, () -> { }, opened);
        List<EntityLink> links = new ArrayList<>();
        for (EntityLink l : collect(v, EntityLink.class)) {
            if (MarkedText.LINK.equals(l.getName())) {
                links.add(l);
            }
        }
        assertTrue(links.size() >= 2, "his club and its country (and league) are links: " + links.size());
        String where = MarkedText.text(v.findActor(SigningView.WHERE));
        assertTrue(where.contains(seller.getCountry().getCommonName()), where);
        for (EntityLink l : links) {
            l.activate();
        }
        assertTrue(opened.seen.stream().anyMatch(t -> t.club() != null && t.club().getId().equals(seller.getId())));
        assertTrue(opened.seen.stream().anyMatch(t -> t.country() != null));

        if (named(v, SigningView.BEGIN).isDisabled()) {
            return; // the window is shut today: the step state is the point below, not the gates
        }
        press(named(v, SigningView.BEGIN));
        assertEquals(SigningView.Step.CLUB, SigningView.step(game, buyer, man));
        SaveGame loaded = reload(game);
        assertEquals(SigningView.Step.CLUB, SigningView.step(loaded, loaded.getClubById(buyer.getId()),
                Registrations.findMan(loaded, man.getId())), "talks begun survive the load");
        // Back empties the state: nothing kept in the save
        v = view(buyer, man, root);
        press(named(v, SigningView.BACK));
        assertEquals(SigningView.Step.TARGET, SigningView.step(game, buyer, man));
        assertTrue(game.getSigningSteps().isEmpty());
    }

    @Test
    void england1965AManAbroadIsSignedThroughTheStepper() {
        alsoCountries = new String[] { "scotland" }; // a world with a border: a career that plays England alone has none
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        Club buyer = game.getCurrentClub();
        buyer.setClubBalance(new BigDecimal("900000"));
        Player man = null;
        for (int i = 0; i < 60 && man == null; i++) {
            man = findMan(buyer, true);
            if (man == null || TransferWindow.closed(game, buyer, clubOf(man), today())) {
                man = null;
                nextDay();
            }
        }
        assertNotNull(man, "a man at a club in another country, his window open");
        Club seller = clubOf(man);
        assertFalse(seller.getCountry().getDataId().equals(buyer.getCountry().getDataId()), seller.getName());
        RandomSource root = Futtoboru.randomOf(app);

        VisTable v = view(buyer, man, root);
        String where = ((Label) v.findActor(SigningView.WHERE)).getText().toString();
        assertTrue(where.contains(seller.getName()) && where.contains(seller.getCountry().getCommonName()), where);
        VisTextButton begin = named(v, SigningView.BEGIN);
        assertFalse(begin.isDisabled(), "the gates are open: " + MarkedText.text(v.findActor(SigningView.GATES)));
        press(begin);
        for (int round = 0; round < 3 && SigningView.step(game, buyer, man) == SigningView.Step.CLUB; round++) {
            v = view(buyer, man, root);
            press(named(v, FairOfferView.BUTTON));
            v = view(buyer, man, root);
            press(named(v, BidForm.SEND));
        }
        assertEquals(SigningView.Step.HIM, SigningView.step(game, buyer, man),
                "his club agreed the fee: " + BidTalks.find(game, buyer, man).getAnswer());
        for (int round = 0; round < 4 && SigningView.step(game, buyer, man) == SigningView.Step.HIM; round++) {
            v = view(buyer, man, root);
            if (round == 0) {
                press(named(v, FairOfferView.BUTTON));
                v = view(buyer, man, root);
            }
            press(named(v, BidForm.TERMS_SEND));
        }
        assertEquals(SigningView.Step.DONE, SigningView.step(game, buyer, man), BidTalks.find(game, buyer, man)
                .getTermsAnswer());
        for (int i = 0; i < 30 && !buyer.getPlayers().contains(man); i++) {
            nextDay();
        }
        assertTrue(buyer.getPlayers().contains(man), "he is registered and in the squad");
        assertFalse(seller.getPlayers().contains(man));
        assertEquals(buyer.getId(), man.getPerson().getCurrentClubId());
    }
}
