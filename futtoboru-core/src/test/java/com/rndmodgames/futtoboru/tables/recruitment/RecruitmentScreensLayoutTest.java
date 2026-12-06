package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HL-B3a, headless (D46): Candidates, Shortlist and Registrations-and-approaches on a seeded new 1888-89 game at
 * 1280x720 and 2560x1440 (scale 2 and 1). Each screen fits its content panel, every button listens, and the main
 * flows are walked: the Compare card, "Offer a trial" (asks first), Add to the shortlist, Withdraw, "Send a man to
 * watch him", the sort and filter bar.
 */
@Tag("slow")
class RecruitmentScreensLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
        // a friendly in the next fortnight, so "Offer a trial" is on
        Club other = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        Match friendly = new Match();
        friendly.setId(save.getIdAllocator().nextId());
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(mine.getId());
        friendly.setAwayClubId(other.getId());
        friendly.setMatchDateTime(today.plusDays(5));
        friendly.setIsAccepted(true);
        mine.getScheduledMatches().add(friendly);
    }

    private CandidatesScreenTable candidates() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return screen;
    }

    private ShortlistScreenTable shortlist() {
        ShortlistScreenTable screen = new ShortlistScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return screen;
    }

    private Player firstMan() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty(), "the club's region has candidates in a new game");
        return men.get(0).getPlayer();
    }

    // ----------------------------------------------------------------------------------------------- Candidates

    @Test
    void candidatesFitAtEverySizeAndEveryButtonListens() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = candidates();
                place(stage, size, screen);
                String where = where("candidates", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("candidates_col_name")), where + ": headings");
                assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("candidates_add")), where + ": Add");
                assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("compare_button")), where + ": Compare");
                assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("trial_button")), where + ": trial");
                // opinions: the trainer's and the committee's columns carry words on every man
                assertTrue(shown.contains(LanguageModLoader.getValue("candidates_col_trainer")), where);
                assertTrue(shown.contains(LanguageModLoader.getValue("candidates_col_committee")), where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theTrialButtonIsOnWithAFriendlyAndAsksBeforeItOffers() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            TextButton trial = buttonLabelled(screen, LanguageModLoader.getValue("trial_button"));
            assertNotNull(trial);
            assertFalse(trial.isDisabled(), "a friendly in the next fortnight: the button is on");
            press(trial);
            assertTrue(save.getTrials().isEmpty(), "nothing is offered before the answer");
            TextButton yes = buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("trial_confirm_yes"));
            assertNotNull(yes, "the question is asked");
            press(yes);
            settle(stage);
            assertEquals(1, save.getTrials().size(), "the trial is offered after yes");
            assertTrue(text(screen).contains(LanguageModLoader.format("trial_on",
                    com.rndmodgames.localization.GameFormat.mediumDate(today.plusDays(5)))), "the row says when");
        } finally {
            UiDialogs.closeOpen();
            stage.dispose();
        }
    }

    @Test
    void theTrialButtonIsOffWithoutAFriendly() {
        mine.getScheduledMatches().removeIf(m -> m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH);
        assertNull(Trials.nextFriendly(save, mine, today));
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            TextButton trial = buttonLabelled(screen, LanguageModLoader.getValue("trial_button"));
            assertNotNull(trial);
            assertTrue(trial.isDisabled());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void compareOpensTheCardAndItsCloseButtonShutsIt() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            String before = text(screen);
            press(buttonLabelled(screen, LanguageModLoader.getValue("compare_button")));
            settle(stage);
            assertNotEquals(before, text(screen), "Compare shows a card");
            assertFits(stage, screen, "compare open");
            assertEveryButtonListens(screen, "compare open");
            TextButton close = buttonLabelled(screen, LanguageModLoader.getValue("compare_close"));
            assertNotNull(close, "the card has its close button");
            press(close);
            settle(stage);
            assertEquals(before, text(screen), "closing returns the list");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void addPutsTheManOnTheShortlistAndTheRowSaysSo() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            int before = Shortlists.listed(save, mine).size();
            int adds = collectAdd(screen);
            press(buttonLabelled(screen, LanguageModLoader.getValue("candidates_add")));
            settle(stage);
            assertEquals(before + 1, Shortlists.listed(save, mine).size());
            assertEquals(adds - 1, collectAdd(screen), "that man shows Listed, not Add");
            assertTrue(text(screen).contains(LanguageModLoader.getValue("candidates_listed")));
            assertFits(stage, screen, "after Add");
        } finally {
            stage.dispose();
        }
    }

    private int collectAdd(CandidatesScreenTable screen) {
        int n = 0;
        for (TextButton b : collect(screen, TextButton.class)) {
            n += LanguageModLoader.getValue("candidates_add").contentEquals(b.getText()) ? 1 : 0;
        }
        return n;
    }

    @Test
    void sortAndFilterBarChangeTheListAndKeepFitting() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            String pick = text(screen);
            // the order button flips our pick to the pool's own order
            press(buttonLabelled(screen, LanguageModLoader.getValue("candidates_sort_rec")));
            settle(stage);
            assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("candidates_sort_pool")),
                    "the button now offers to go back");
            assertFits(stage, screen, "pool order");
            // a heading sort
            Object name = screen.findActor("sort-name");
            assertNotNull(name, "the Name heading sorts");
            ((com.badlogic.gdx.scenes.scene2d.Actor) name).getListeners().forEach(l -> {
                if (l instanceof com.badlogic.gdx.scenes.scene2d.utils.ClickListener) {
                    ((com.badlogic.gdx.scenes.scene2d.utils.ClickListener) l).clicked(null, 0, 0);
                }
            });
            settle(stage);
            assertFits(stage, screen, "sorted by name");
            assertNotNull(pick);
        } finally {
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------------------------------------ Shortlist

    @Test
    void anEmptyShortlistSaysSoAndFits() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = shortlist();
                place(stage, size, screen);
                String where = where("empty shortlist", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("shortlist_empty")), where);
                assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("shortlist_back")), where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aListedManShowsOfferWatchTrialCompareRemoveAndFits() {
        Player man = firstMan();
        assertTrue(Shortlists.add(save, mine, man, today));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = shortlist();
                place(stage, size, screen);
                String where = where("shortlist", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                for (String key : new String[] { "signing_offer", "shortlist_remove", "watch_trip_button",
                        "trial_button", "compare_button" }) {
                    assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue(key)), where + ": " + key);
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void watchAsksWhoGoesThenTheManIsOnHisWay() {
        Player man = firstMan();
        Shortlists.add(save, mine, man, today);
        Stage stage = stage();
        try {
            ShortlistScreenTable screen = shortlist();
            place(stage, SIZES[0], screen);
            TextButton watch = buttonLabelled(screen, LanguageModLoader.getValue("watch_trip_button"));
            assertNotNull(watch);
            if (watch.isDisabled()) {
                // no money or nobody to send: the reason is on the screen, not a silent dead button
                assertFalse(text(screen).isEmpty());
                return;
            }
            press(watch);
            // the dialog lists who can go, plus Cancel
            assertNotNull(buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("cancel")), "who goes? dialog");
            press(buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("cancel")));
            assertNull(com.rndmodgames.futtoboru.engine.recruitment.WatchTrips.pending(save, mine.getId(), man.getId()),
                    "cancel sends nobody");
        } finally {
            UiDialogs.closeOpen();
            stage.dispose();
        }
    }

    @Test
    void anOpenOfferShowsWithdrawWhichAsksThenReopensOffer() {
        Player man = firstMan();
        Shortlists.add(save, mine, man, today);
        com.rndmodgames.futtoboru.data.recruitment.Offer offer = com.rndmodgames.futtoboru.engine.recruitment.Signings
                .draft(save, mine, man, today);
        String sent = com.rndmodgames.futtoboru.engine.recruitment.Signings.send(save, mine, offer, today,
                Futtoboru.randomOf(application));
        if (!com.rndmodgames.futtoboru.engine.recruitment.Signings.SENT.equals(sent)) {
            return; // the committee voted this man down or the rules bar him today: nothing to withdraw
        }
        Stage stage = stage();
        try {
            ShortlistScreenTable screen = shortlist();
            place(stage, SIZES[0], screen);
            assertFits(stage, screen, "open offer");
            TextButton withdraw = buttonLabelled(screen, LanguageModLoader.getValue("offer_withdraw"));
            assertNotNull(withdraw, "an open offer can be withdrawn");
            assertNull(buttonLabelled(screen, LanguageModLoader.getValue("signing_offer")), "no second offer");
            press(withdraw);
            assertNotNull(com.rndmodgames.futtoboru.engine.recruitment.Signings.openOffer(save, mine.getId(),
                    man.getId()), "nothing changes before the answer");
            TextButton yes = null;
            for (TextButton b : collect(stage.getRoot(), TextButton.class)) {
                if (b != withdraw && b.getText().length() > 0 && !LanguageModLoader.getValue("cancel")
                        .contentEquals(b.getText()) && b.getStage() != null && isInDialog(b, screen)) {
                    yes = b;
                    break;
                }
            }
            assertNotNull(yes, "the question has a yes button");
            press(yes);
            settle(stage);
            assertNull(com.rndmodgames.futtoboru.engine.recruitment.Signings.openOffer(save, mine.getId(), man.getId()));
            assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("signing_offer")), "he can be offered again");
        } finally {
            UiDialogs.closeOpen();
            stage.dispose();
        }
    }

    private static boolean isInDialog(TextButton b, ShortlistScreenTable screen) {
        for (com.badlogic.gdx.scenes.scene2d.Group g = b.getParent(); g != null; g = g.getParent()) {
            if (g == screen) {
                return false;
            }
        }
        return true;
    }

    @Test
    void offerOpensTheSigningFormAndFits() {
        Player man = firstMan();
        Shortlists.add(save, mine, man, today);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = shortlist();
                place(stage, size, screen);
                String before = text(screen);
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_offer")));
                settle(stage);
                String where = where("signing form", size);
                assertNotEquals(before, text(screen), where + ": the form opens");
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertNull(screen.findActor("wage-cap"), where + ": no maximum wage in 1888");
            } finally {
                stage.dispose();
            }
        }
    }

    /** RULE-WAGE: in 1901-02 the terms form names the League's maximum wage and still fits */
    @Test
    void theSigningFormNamesTheMaximumWageFrom1901() {
        Player man = firstMan();
        java.time.LocalDateTime oct1901 = java.time.LocalDateTime.of(1901, 10, 7, 12, 0);
        assertNotNull(Signings.wageCap(save, mine, oct1901.toLocalDate()), "a League club is bound in 1901-02: cap "
                + com.rndmodgames.futtoboru.engine.contracts.WageCap.forSeason(1901) + ", league club "
                + com.rndmodgames.futtoboru.engine.contracts.ContractManager.isLeagueClub(save, mine) + ", standing "
                + com.rndmodgames.futtoboru.engine.contracts.ContractManager.standingOf(save, mine, 1901));
        assertNull(Signings.wageCap(save, mine, today.toLocalDate()), "and not in 1888-89");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                com.kotcrab.vis.ui.widget.VisTable form = SigningForm.form(save, mine, man,
                        Signings.draft(save, mine, man, oct1901), Signings.OVER_CAP, oct1901,
                        Futtoboru.randomOf(application), r -> { }, () -> { }, () -> { });
                place(stage, size, form);
                String where = where("signing form 1901", size);
                assertFits(stage, form, where);
                assertEveryButtonListens(form, where);
                assertNotNull(form.findActor("wage-cap"), where + ": the maximum wage line");
                assertTrue(text(form).contains(LanguageModLoader.getValue("signing_result_over_cap")), where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** TRF-04: from 1946-47 the terms form offers the term (1 to 3 seasons) with its why line; before, nothing */
    @Test
    void theSigningFormOffersTheTermFrom1946AndFits() {
        Player man = firstMan();
        java.time.LocalDateTime oct1950 = java.time.LocalDateTime.of(1950, 10, 7, 12, 0);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                Offer draft = Signings.draft(save, mine, man, oct1950);
                Signings.setKind(draft, true);
                com.kotcrab.vis.ui.widget.VisTable form = SigningForm.form(save, mine, man, draft, null, oct1950,
                        Futtoboru.randomOf(application), r -> { }, () -> { }, () -> { });
                place(stage, size, form);
                String where = where("signing form 1950", size);
                assertFits(stage, form, where);
                assertEveryButtonListens(form, where);
                assertNotNull(form.findActor("years"), where + ": the term line");
                assertNotNull(form.findActor("years-less"), where);
                assertNotNull(form.findActor("years-more"), where);
                assertEquals(LanguageModLoader.getValue("contract_years_why"),
                        ((com.badlogic.gdx.scenes.scene2d.ui.Label) form.findActor("years-why")).getText().toString(), where);
                press((VisTextButton) form.findActor("years-more"));
                assertEquals(2, draft.getYears(), where + ": one press, two seasons");
            } finally {
                stage.dispose();
            }
        }
        java.time.LocalDateTime oct1901 = java.time.LocalDateTime.of(1901, 10, 7, 12, 0);
        Offer early = Signings.draft(save, mine, man, oct1901);
        Signings.setKind(early, true);
        com.kotcrab.vis.ui.widget.VisTable form = SigningForm.form(save, mine, man, early, null, oct1901,
                Futtoboru.randomOf(application), r -> { }, () -> { }, () -> { });
        assertNull(form.findActor("years"), "one-season engagements in 1901: no term line");
    }

    /** NEG-UX: the form shows his ask against the offer (word + stars), a suggested wage, help, and fits */
    @Test
    void theTermsFormShowsHisAskAgainstTheOfferAndTheHisAskButtonMovesTheWage() {
        Player man = firstMan();
        Shortlists.add(save, mine, man, today);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = shortlist();
                place(stage, size, screen);
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_offer")));
                settle(stage);
                String where = where("negotiation form", size);
                if (buttonLabelled(screen, LanguageModLoader.getValue("signing_kind_professional")) == null
                        || !text(screen).contains(LanguageModLoader.getValue("signing_kind_professional"))) {
                    continue;
                }
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_kind_professional")));
                settle(stage);
                assertNotNull(screen.findActor("negotiation-versus"), where + ": his ask against your offer");
                assertNotNull(firstHisAsk(screen), where + ": offer his ask");
                String before = text(screen);
                press(buttonLabelled(screen, firstHisAsk(screen)));
                settle(stage);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("negotiation_word_fair"))
                        || text(screen).contains(LanguageModLoader.getValue("negotiation_word_close"))
                        || text(screen).contains(LanguageModLoader.getValue("negotiation_word_generous"))
                        || !before.equals(text(screen)), where + ": the verdict moves with the wage");
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    private String firstHisAsk(ShortlistScreenTable screen) {
        String prefix = LanguageModLoader.format("negotiation_his_ask", "\u0000").split("\u0000")[0];
        for (TextButton b : collect(screen, TextButton.class)) {
            if (b.getText().toString().startsWith(prefix)) {
                return b.getText().toString();
            }
        }
        return null;
    }

    /** NEG-UX: a rival's approach shows the context line (wage with us, rival's offer, vote or alone) and fits */
    @Test
    void anApproachShowsWhatTheCounterOfferWillDo() {
        Player own = null;
        for (Player p : mine.getPlayers()) {
            if (p != null && p.getId() != null && mine.getContractForPlayer(p.getId()) != null) {
                own = p;
                break;
            }
        }
        assertNotNull(own, "the club has a man under contract");
        Club rival = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        com.rndmodgames.futtoboru.data.recruitment.Approach a = new com.rndmodgames.futtoboru.data.recruitment.Approach(
                rival.getId(), mine.getId(), own.getId(), 40 * 12, today, today.plusDays(6));
        a.setId(save.getIdAllocator().nextId());
        save.getApproaches().add(a);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = shortlist();
                place(stage, size, screen);
                String where = where("approach", size);
                assertNotNull(screen.findActor("negotiation-counter-note"), where + ": the context line");
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("poach_let_go")), where + ": Let him go");
                assertFalse(shown.contains("negotiation_"), where + ": no raw key");
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** RULE-FEE: from 1893 an approach shows the fee and Accept / Ask / Refuse; in 1908 the £350 limit; it fits */
    @Test
    void aFeeApproachShowsTheFeeTheLimitAndItsThreeAnswers() {
        Player own = null;
        for (Player p : mine.getPlayers()) {
            if (p != null && p.getId() != null && mine.getContractForPlayer(p.getId()) != null) {
                own = p;
                break;
            }
        }
        assertNotNull(own, "the club has a man under contract");
        Club rival = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        java.time.LocalDateTime mar1908 = java.time.LocalDateTime.of(1908, 3, 2, 12, 0);
        com.rndmodgames.futtoboru.data.recruitment.Approach a = new com.rndmodgames.futtoboru.data.recruitment.Approach(
                rival.getId(), mine.getId(), own.getId(), 40 * 12, mar1908, mar1908.plusDays(6));
        a.setId(save.getIdAllocator().nextId());
        a.setFeePence(300 * 240);
        save.getApproaches().add(a);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                com.kotcrab.vis.ui.widget.VisTable row = SigningForm.approachActions(save, a, mar1908, () -> { });
                place(stage, size, row);
                String where = where("fee approach 1908", size);
                assertNotNull(row.findActor("fee-line"), where + ": the fee offered");
                assertNotNull(row.findActor("fee-cap"), where + ": the £350 limit");
                assertNull(row.findActor("negotiation-counter-note"), where + ": no wage counter under retain");
                String shown = text(row);
                assertTrue(shown.contains(LanguageModLoader.getValue("fee_accept")), where);
                assertTrue(shown.contains(LanguageModLoader.getValue("fee_refuse")), where);
                assertFalse(shown.contains("fee_"), where + ": no raw key");
                assertFits(stage, row, where);
                assertEveryButtonListens(row, where);
            } finally {
                stage.dispose();
            }
        }
        save.getApproaches().remove(a);
    }

    @Test
    void removeTakesTheManOffTheListAndTheEmptyLineReturns() {
        Shortlists.add(save, mine, firstMan(), today);
        Stage stage = stage();
        try {
            ShortlistScreenTable screen = shortlist();
            place(stage, SIZES[0], screen);
            press(buttonLabelled(screen, LanguageModLoader.getValue("shortlist_remove")));
            settle(stage);
            assertTrue(Shortlists.listed(save, mine).isEmpty());
            assertTrue(text(screen).contains(LanguageModLoader.getValue("shortlist_empty")));
        } finally {
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------------------------------- Registrations

    @Test
    void registrationsShowTheFourBlocksAndFitAtEverySize() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RegistrationsScreenTable screen = new RegistrationsScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("registrations", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                // QOL2-U6: a new game has nothing in any block: one empty state says so in words, no empty blocks
                assertTrue(shown.contains(LanguageModLoader.getValue("regs_none_title")), where);
                assertTrue(shown.contains(LanguageModLoader.getValue("regs_none_why")), where);
                assertFalse(shown.contains(LanguageModLoader.getValue("regs_heading_offers")), where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anOpenOfferAppearsInTheOffersBlockWithItsLink() {
        Player man = firstMan();
        Shortlists.add(save, mine, man, today);
        com.rndmodgames.futtoboru.data.recruitment.Offer offer = com.rndmodgames.futtoboru.engine.recruitment.Signings
                .draft(save, mine, man, today);
        if (!com.rndmodgames.futtoboru.engine.recruitment.Signings.SENT.equals(com.rndmodgames.futtoboru.engine.recruitment.Signings
                .send(save, mine, offer, today, Futtoboru.randomOf(application)))) {
            return;
        }
        Stage stage = stage();
        try {
            RegistrationsScreenTable screen = new RegistrationsScreenTable(application);
            screen.setCurrentClub(mine);
            screen.updateDynamicComponents();
            place(stage, SIZES[0], screen);
            assertFalse(text(screen).contains(LanguageModLoader.getValue("regs_none_offers")),
                    "the offer is listed, not 'none'");
            assertTrue(collect(screen, VisTextButton.class).size() >= 1, "a link to where the player acts");
            assertFits(stage, screen, "registrations with an offer");
            // the link is safe to press with no menu attached
            press(collect(screen, VisTextButton.class).get(0));
        } finally {
            stage.dispose();
        }
    }
}
