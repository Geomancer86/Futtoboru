package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.TransferBudget;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.recruitment.AskingPrice;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.FairOffer;
import com.rndmodgames.futtoboru.engine.recruitment.OpenBid;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-01b (Council FUT-05 Q-4): the bid form on a man of another club's page: the asking price, the fee the secretary
 * offers (less / more / meet the asking price), Send the bid or Walk away, and the seller's answer in words (the same
 * answer arrives as a letter). A seller counters once; the figure it names is then the least it will take.
 * SIGN-FIX-04: the form's state is a {@link BidTalk} in the save. SIGN-FIX decision 7: once the fee is agreed the form
 * turns to his personal terms (a fair wage prefilled, the likely answer, Put terms); nothing moves until he agrees.
 */
public final class BidForm {

    /** the form's name (headless tests) */
    public static final String NAME = "bid-form";
    /** the answer line's name */
    public static final String ANSWER = "bid-answer";
    /** the button that sends the bid */
    public static final String SEND = "bid-send";
    public static final String PURSE = "bid-purse";
    /** the terms step's names (headless tests) */
    public static final String TERMS = "bid-terms";
    public static final String TERMS_WAGE = "bid-terms-wage";
    public static final String TERMS_SEND = "bid-terms-send";
    public static final String TERMS_ANSWER = "bid-terms-answer";

    private static GameData data() {
        return DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null;
    }

    /** a step of the fee: this many percent of the asking price */
    static final int STEP_PERCENT = 5;

    private BidForm() {
    }

    /**
     * @return the form for the player's club ({@code buyer}) on {@code man}, or null when it has nothing to bid on (his
     *         club is the buyer's, no fee is asked on the day)
     */
    public static VisTable form(SaveGame save, Club buyer, Player man, LocalDateTime today, Runnable refresh) {
        return form(save, buyer, man, today, null, refresh);
    }

    /** the form with the game's random source: the terms step reads his answer by it (null: no answer band, no Put) */
    public static VisTable form(SaveGame save, Club buyer, Player man, LocalDateTime today, RandomSource root,
            Runnable refresh) {
        Long clubId = man != null && man.getPerson() != null ? man.getPerson().getCurrentClubId() : null;
        Club seller = clubId != null && save != null ? save.getClubById(clubId) : null;
        if (seller == null || buyer == null || buyer.getId() == null || buyer.getId().equals(seller.getId())
                || today == null || !Shortlists.isHuman(save, buyer)) {
            return null;
        }
        LocalDate day = today.toLocalDate();
        AskingPrice.Ask ask = AskingPrice.of(save, seller, man, day);
        if (ask.pence() == null) {
            return null;
        }
        BidTalk s = BidTalks.of(save, buyer, man); // SIGN-FIX-04: in the save, not static memory
        if (s.getOffer() == null) {
            s.setOffer(ask.pence());
        }
        VisTable t = new VisTable(true);
        t.setName(NAME);
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("signux01_bid_head")); // no plain club/man name: the Signing view names them (LINK-ALL guard)
        heading.setColor(UiTheme.color("text.heading"));
        t.add(heading).left().colspan(3).growX().row();
        if (s.isDone()) {
            t.add(answerLabel(s.getTermsAnswer() != null ? s.getTermsAnswer() : s.getAnswer(), false)).left()
                    .colspan(3).growX().row();
            return t;
        }
        if (s.awaitsTerms()) {
            return terms(save, buyer, seller, man, today, root, s, t, refresh);
        }
        if (s.isWalked()) {
            VisTextButton again = button(text("gp01b_reopen"), () -> s.setWalked(false), refresh);
            t.add(new WrapLabel(text("gp01b_walked"))).left().colspan(3).growX().row();
            t.add(again).left().colspan(3).row();
            return t;
        }
        int ask0 = ask.pence();
        VisLabel offer = new WrapLabel(LanguageModLoader.format("gp01b_offer",
                TransferMoney.sellerText(buyer, seller, s.getOffer(), day)));
        offer.setName("bid-offer");
        t.add(offer).left().colspan(3).growX().row();
        VisTable steps = new VisTable(true);
        steps.add(button(LanguageModLoader.format("gp01b_less", STEP_PERCENT),
                () -> s.setOffer(OpenBid.step(s.getOffer(), ask0, -STEP_PERCENT)), refresh)).left();
        steps.add(button(LanguageModLoader.format("gp01b_more", STEP_PERCENT),
                () -> s.setOffer(OpenBid.step(s.getOffer(), ask0, STEP_PERCENT)), refresh)).left();
        steps.add(button(text("gp01b_meet"), () -> s.setOffer(ask0), refresh)).left();
        // SIGN-UX-02: one click to the seller's own price (the figure it named, after a counter), and the answer to expect
        int fair = s.getCounter() != null ? s.getCounter() : ask0;
        steps.add(FairOfferView.button(() -> s.setOffer(fair), refresh)).left();
        t.add(steps).left().colspan(3).row();
        t.add(FairOfferView.odds(read(save, buyer, seller, man, s, day))).left().colspan(3).growX().row();
        if (s.getCounter() != null) {
            VisLabel c = new WrapLabel(LanguageModLoader.format("gp01b_counter_note",
                    TransferMoney.sellerText(buyer, seller, s.getCounter(), day)));
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(3).growX().row();
        }
        TransferBudget.Purse purse = TransferBudget.purse(save, buyer, data()); // GP-09b: the purse beside the offer
        if (purse != null) {
            TransferBudget.Verdict v = TransferBudget.verdict(save, buyer,
                    com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(s.getOffer()), data());
            String key = v == TransferBudget.Verdict.OK ? "gp09b_purse_ok" : v == TransferBudget.Verdict.WARN
                    ? "gp09b_purse_warn" : "gp09b_purse_refuse";
            VisLabel purseLine = new WrapLabel(LanguageModLoader.format(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.wording(save, buyer, key),
                    BookMoney.text(buyer, BookMoney.toBooks(buyer, purse.left().max(java.math.BigDecimal.ZERO), today.toLocalDate()))));
            purseLine.setName(PURSE);
            purseLine.setColor(UiTheme.color(v == TransferBudget.Verdict.OK ? "text.secondary" : "accent"));
            t.add(purseLine).left().colspan(3).growX().row();
        }
        if (s.getAnswer() != null) {
            t.add(answerLabel(s.getAnswer(), true)).left().colspan(3).growX().row();
        }
        VisTable buttons = new VisTable(true);
        VisTextButton send = button(text("gp01b_send"), () -> {
            OpenBid.Answer a = OpenBid.bid(save, buyer, seller, man, s.getOffer(), s.getCounter(), today);
            s.setAnswer(a.why());
            if (a.outcome() == OpenBid.Outcome.COUNTER) {
                s.setCounter(a.counter());
                s.setOffer(a.counter());
            }
        }, refresh);
        send.setName(SEND);
        buttons.add(send).left();
        buttons.add(button(text("gp01b_walk"), () -> s.setWalked(true), refresh)).left();
        t.add(buttons).left().colspan(3).row();
        return t;
    }

    /** SIGN-FIX decision 7: the terms with the man after his club agreed the fee: a fair default, the band, Put terms */
    private static VisTable terms(SaveGame save, Club buyer, Club seller, Player man, LocalDateTime today,
            RandomSource root, BidTalk s, VisTable t, Runnable refresh) {
        LocalDate day = today.toLocalDate();
        String name = CandidateSources.name(man.getPerson());
        t.setName(TERMS);
        t.add(new WrapLabel(LanguageModLoader.format("signux01_terms_head",
                TransferMoney.sellerText(buyer, seller, s.getFee(), day),
                s.getTermsDue() != null ? GameFormat.mediumDate(s.getTermsDue().toLocalDate()) : "?")))
                .left().colspan(3).growX().row();
        Offer o = Signings.draft(save, buyer, man, today);
        o.setKind(Offer.PROFESSIONAL);
        FairOffer.fairTerms(save, buyer, man, o, day); // the engine's own fair wage, no silent multiple
        int fair = o.getWeeklyPence();
        if (s.getWagePence() != null) {
            o.setWeeklyPence(s.getWagePence());
        }
        int now = o.getWeeklyPence();
        int step = Math.max(12, now / 20 / 12 * 12);
        VisLabel wage = new WrapLabel(LanguageModLoader.format("signfix_terms_wage", Signings.money(buyer.getId(), now)));
        wage.setName(TERMS_WAGE);
        t.add(wage).left().colspan(3).growX().row();
        VisTable steps = new VisTable(true);
        steps.add(tipped(button(text("signfix_terms_less"), () -> s.setWagePence(Math.max(12, now - step)), refresh),
                "signfix_terms_less_tip")).left();
        steps.add(tipped(button(text("signfix_terms_more"), () -> s.setWagePence(now + step), refresh),
                "signfix_terms_more_tip")).left();
        steps.add(FairOfferView.button(() -> s.setWagePence(fair), refresh)).left();
        t.add(steps).left().colspan(3).row();
        if (root != null) {
            t.add(FairOfferView.odds(FairOffer.termsRead(save, buyer, man, o, day, root))).left().colspan(3).growX().row();
        }
        if (s.getTermsAnswer() != null) {
            VisLabel a = new WrapLabel(s.getTermsAnswer());
            a.setName(TERMS_ANSWER);
            a.setColor(UiTheme.color("accent"));
            t.add(a).left().colspan(3).growX().row();
        }
        VisTable buttons = new VisTable(true);
        VisTextButton send = tipped(button(text("signfix_terms_send"), () -> {
            if (root != null) {
                OpenBid.terms(save, buyer, man, o, today, root);
            }
        }, refresh), "signfix_terms_send_tip");
        send.setName(TERMS_SEND);
        buttons.add(send).left();
        buttons.add(tipped(button(text("gp01b_walk"), () -> save.getBidTalks().remove(s), refresh),
                "signfix_terms_walk_tip")).left();
        t.add(buttons).left().colspan(3).row();
        return t;
    }

    private static VisTextButton tipped(VisTextButton b, String tipKey) {
        UiTooltips.tip(b, tipKey);
        return b;
    }

    /** SIGN-UX-02: the band of the bid in hand: the seller's haggle, or after its counter the figure it named */
    private static FairOffer.Read read(SaveGame save, Club buyer, Club seller, Player man, BidTalk s, LocalDate day) {
        if (s.getCounter() == null) {
            return FairOffer.feeRead(save, buyer, seller, man, s.getOffer(), day);
        }
        boolean ok = s.getOffer() >= s.getCounter(); // a seller counters once: that figure or more is taken
        return new FairOffer.Read(ok ? FairOffer.Odds.SURE : FairOffer.Odds.REFUSE,
                LanguageModLoader.format(ok ? "signux02_fee_ok" : "signux02_fee_refuse", seller.getName(),
                        FairOffer.starsText(man)));
    }

    private static VisLabel answerLabel(String line, boolean open) {
        VisLabel l = new WrapLabel(line);
        l.setName(ANSWER);
        l.setColor(UiTheme.color(open ? "accent" : "state.positive"));
        return l;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static VisTextButton button(String label, Runnable action, Runnable refresh) {
        VisTextButton b = new VisTextButton(label);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                refresh.run();
            }
        });
        return b;
    }
}
