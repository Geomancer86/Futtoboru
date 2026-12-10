package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.TransferBudget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.recruitment.AskingPrice;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.OpenBid;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-01b (Council FUT-05 Q-4): the bid form on a man of another club's page: the asking price, the fee the secretary
 * offers (less / more / meet the asking price), Send the bid or Walk away, and the seller's answer in words (the same
 * answer arrives as a letter). A seller counters once; the figure it names is then the least it will take.
 */
public final class BidForm {

    /** the form's name (headless tests) */
    public static final String NAME = "bid-form";
    /** the answer line's name */
    public static final String ANSWER = "bid-answer";
    /** the button that sends the bid */
    public static final String SEND = "bid-send";
    public static final String PURSE = "bid-purse";

    private static GameData data() {
        return DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null;
    }

    /** a step of the fee: this many percent of the asking price */
    static final int STEP_PERCENT = 5;

    /** one bid in hand, per buyer and man (a screen rebuilds, the bid stays) */
    private static final class State {
        Integer offer;
        Integer counter;
        String answer;
        boolean sold;
        boolean walked;
    }

    private static final Map<String, State> STATES = new HashMap<>();

    private BidForm() {
    }

    private static State state(Club buyer, Player man) {
        return STATES.computeIfAbsent(buyer.getId() + ":" + man.getId(), k -> new State());
    }

    /** forget every bid in hand (a new game or a loaded one) */
    public static void reset() {
        STATES.clear();
    }

    /**
     * @return the form for the player's club ({@code buyer}) on {@code man}, or null when it has nothing to bid on (his
     *         club is the buyer's, no fee is asked on the day)
     */
    public static VisTable form(SaveGame save, Club buyer, Player man, LocalDateTime today, Runnable refresh) {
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
        State s = state(buyer, man);
        if (s.offer == null) {
            s.offer = ask.pence();
        }
        VisTable t = new VisTable(true);
        t.setName(NAME);
        VisLabel heading = new WrapLabel(LanguageModLoader.format("gp01b_form_title",
                CandidateSources.name(man.getPerson()), seller.getName()));
        heading.setColor(UiTheme.color("text.heading"));
        t.add(heading).left().colspan(3).growX().row();
        if (s.sold) {
            t.add(answerLabel(s.answer, false)).left().colspan(3).growX().row();
            return t;
        }
        if (s.walked) {
            VisTextButton again = button(text("gp01b_reopen"), () -> s.walked = false, refresh);
            t.add(new WrapLabel(text("gp01b_walked"))).left().colspan(3).growX().row();
            t.add(again).left().colspan(3).row();
            return t;
        }
        int ask0 = ask.pence();
        VisLabel offer = new WrapLabel(LanguageModLoader.format("gp01b_offer",
                TransferMoney.sellerText(buyer, seller, s.offer, day)));
        offer.setName("bid-offer");
        t.add(offer).left().colspan(3).growX().row();
        VisTable steps = new VisTable(true);
        steps.add(button(LanguageModLoader.format("gp01b_less", STEP_PERCENT),
                () -> s.offer = OpenBid.step(s.offer, ask0, -STEP_PERCENT), refresh)).left();
        steps.add(button(LanguageModLoader.format("gp01b_more", STEP_PERCENT),
                () -> s.offer = OpenBid.step(s.offer, ask0, STEP_PERCENT), refresh)).left();
        steps.add(button(text("gp01b_meet"), () -> s.offer = ask0, refresh)).left();
        // SIGN-UX-02: one click to the seller's own price (the figure it named, after a counter), and the answer to expect
        int fair = s.counter != null ? s.counter : ask0;
        steps.add(FairOfferView.button(() -> s.offer = fair, refresh)).left();
        t.add(steps).left().colspan(3).row();
        t.add(FairOfferView.odds(read(save, buyer, seller, man, s, day))).left().colspan(3).growX().row();
        if (s.counter != null) {
            VisLabel c = new WrapLabel(LanguageModLoader.format("gp01b_counter_note",
                    TransferMoney.sellerText(buyer, seller, s.counter, day)));
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(3).growX().row();
        }
        TransferBudget.Purse purse = TransferBudget.purse(save, buyer, data()); // GP-09b: the purse beside the offer
        if (purse != null) {
            TransferBudget.Verdict v = TransferBudget.verdict(save, buyer,
                    com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(s.offer), data());
            String key = v == TransferBudget.Verdict.OK ? "gp09b_purse_ok" : v == TransferBudget.Verdict.WARN
                    ? "gp09b_purse_warn" : "gp09b_purse_refuse";
            VisLabel purseLine = new WrapLabel(LanguageModLoader.format(key,
                    BookMoney.text(buyer, BookMoney.toBooks(buyer, purse.left().max(java.math.BigDecimal.ZERO), today.toLocalDate()))));
            purseLine.setName(PURSE);
            purseLine.setColor(UiTheme.color(v == TransferBudget.Verdict.OK ? "text.secondary" : "accent"));
            t.add(purseLine).left().colspan(3).growX().row();
        }
        if (s.answer != null) {
            t.add(answerLabel(s.answer, true)).left().colspan(3).growX().row();
        }
        VisTable buttons = new VisTable(true);
        VisTextButton send = button(text("gp01b_send"), () -> {
            OpenBid.Answer a = OpenBid.bid(save, buyer, seller, man, s.offer, s.counter, today);
            s.answer = a.why();
            if (a.outcome() == OpenBid.Outcome.COUNTER) {
                s.counter = a.counter();
                s.offer = a.counter();
            } else if (a.outcome() == OpenBid.Outcome.ACCEPTED) {
                s.sold = true;
            }
        }, refresh);
        send.setName(SEND);
        buttons.add(send).left();
        buttons.add(button(text("gp01b_walk"), () -> s.walked = true, refresh)).left();
        t.add(buttons).left().colspan(3).row();
        return t;
    }

    /** SIGN-UX-02: the band of the bid in hand: the seller's haggle, or after its counter the figure it named */
    private static com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Read read(SaveGame save, Club buyer,
            Club seller, Player man, State s, LocalDate day) {
        if (s.counter == null) {
            return com.rndmodgames.futtoboru.engine.recruitment.FairOffer.feeRead(save, buyer, seller, man, s.offer, day);
        }
        boolean ok = s.offer >= s.counter; // a seller counters once: that figure or more is taken
        return new com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Read(
                ok ? com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds.SURE
                        : com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds.REFUSE,
                LanguageModLoader.format(ok ? "signux02_fee_ok" : "signux02_fee_refuse", seller.getName(),
                        com.rndmodgames.futtoboru.engine.recruitment.FairOffer.starsText(man)));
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
