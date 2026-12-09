package com.rndmodgames.futtoboru.tables.recruitment;

import java.math.BigDecimal;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BUG-06: the question before money leaves the club (an advert, an agent's fee) and before a man is released. The
 * screen stays read-only until the answer is yes; the engine's {@link CandidateSources#canAfford} decides whether the
 * button is on at all.
 */
public final class SpendConfirm {

    private static final int YES = 1;
    private static final int NO = 0;

    private SpendConfirm() {
    }

    /** @return why the button is off (no money), or null when the club can pay {@code pence} */
    public static String whyNot(Club club, int pence) {
        if (CandidateSources.canAfford(club, pence)) {
            return null;
        }
        return LanguageModLoader.format("confirm_spend_short", Money.format(Shortlists.pounds(pence)),
                Money.format(CandidateSources.balanceAfter(club, pence)));
    }

    /** "Pay 12s? Balance after: ..." then {@code action} on Yes. */
    public static void spend(Stage stage, Club club, int pence, Runnable action) {
        BigDecimal after = CandidateSources.balanceAfter(club, pence);
        ask(stage, LanguageModLoader.getValue("confirm_spend_title"),
                LanguageModLoader.format("confirm_spend_text", // ARG-PLAY-4: "(about £X)" in a peso career
                        com.rndmodgames.futtoboru.engine.finances.CareerCurrency.withPoundLine(Shortlists.pounds(pence)),
                        Money.format(after)),
                LanguageModLoader.getValue("confirm_spend_yes"), action);
    }

    /** "Release X?" then {@code action} on Yes. */
    public static void release(Stage stage, String man, Runnable action) {
        ask(stage, LanguageModLoader.getValue("confirm_release_title"),
                LanguageModLoader.format("confirm_release_text", man),
                LanguageModLoader.getValue("confirm_release_yes"), action);
    }

    /** SQD-01: "Release X? He is paid 15s to the end of the month. Balance after: ..." then {@code action} on Yes. */
    public static void releaseMidSeason(Stage stage, Club club, String man, int pence, Runnable action) {
        ask(stage, LanguageModLoader.getValue("release_title"),
                LanguageModLoader.format("release_text", man, Money.format(Shortlists.pounds(pence)),
                        Money.format(CandidateSources.balanceAfter(club, pence))),
                LanguageModLoader.getValue("release_yes"), action);
    }

    /** TRN-01: "Give X a week's notice?" then {@code action} on Yes. */
    public static void dismissTrainer(Stage stage, String man, Runnable action) {
        ask(stage, LanguageModLoader.getValue("training_trainer_dismiss_title"),
                LanguageModLoader.format("training_trainer_dismiss_text", man),
                LanguageModLoader.getValue("training_trainer_dismiss_yes"), action);
    }

    /** SQD-02: "Raise X to 40s a week (was 30s)?" then {@code action} on Yes. */
    public static void betterTerms(Stage stage, String man, int oldPence, int newPence, Runnable action) {
        ask(stage, LanguageModLoader.getValue("terms_title"),
                LanguageModLoader.format("terms_text", man, Money.format(Shortlists.pounds(newPence)),
                        Money.format(Shortlists.pounds(oldPence))),
                LanguageModLoader.getValue("terms_yes"), action);
    }

    /** AMATEUR-PRO: "Offer X semi-professional terms: 12s a week? ..." then {@code action} on Yes. */
    public static void turnProfessional(Stage stage, String man, String terms, String likely, Runnable action) {
        ask(stage, LanguageModLoader.getValue("turnpro_title"),
                LanguageModLoader.format("turnpro_text", man, terms, likely),
                LanguageModLoader.getValue("turnpro_yes"), action);
    }

    /** SQD-03: "List X as open to offers?" (or take him off the list) then {@code action} on Yes. */
    public static void openToOffers(Stage stage, String man, boolean list, Runnable action) {
        ask(stage, LanguageModLoader.getValue("opento_title"),
                LanguageModLoader.format(list ? "opento_text_on" : "opento_text_off", man),
                LanguageModLoader.getValue(list ? "opento_yes_on" : "opento_yes_off"), action);
    }

    /** MOR-04: "Have a word with X: praise him?" then {@code action} on Yes; {@code kind} is praise, warn or promise. */
    public static void word(Stage stage, String kind, String man, Runnable action) {
        boolean praise = com.rndmodgames.futtoboru.engine.morale.Words.PRAISE.equals(kind);
        boolean warn = com.rndmodgames.futtoboru.engine.morale.Words.WARN.equals(kind);
        String text = praise ? LanguageModLoader.format("word_text_praise", man)
                : warn ? LanguageModLoader.format("word_text_warn", man)
                : LanguageModLoader.format("word_text_promise", man,
                        com.rndmodgames.futtoboru.engine.morale.Words.DEFAULT_MATCHES);
        ask(stage, LanguageModLoader.getValue("word_title"), text,
                LanguageModLoader.getValue(praise ? "word_yes_praise" : warn ? "word_yes_warn" : "word_yes_promise"),
                action);
    }

    /** COM-01: "Put a motion to the committee: ...? It asks for 12s." then {@code action} on Yes. */
    public static void motion(Stage stage, String kind, int pence, Runnable action) {
        String what = LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.committee.Motions.kindKey(kind));
        ask(stage, LanguageModLoader.getValue("motion_title"),
                pence > 0 ? LanguageModLoader.format("motion_text_money", what, Money.format(Shortlists.pounds(pence)))
                        : LanguageModLoader.format("motion_text", what),
                LanguageModLoader.getValue("motion_yes"), action);
    }

    /** "Withdraw the offer to X?" then {@code action} on Yes (R-07w). */
    public static void withdraw(Stage stage, String man, Runnable action) {
        ask(stage, LanguageModLoader.getValue("offer_withdraw_title"),
                LanguageModLoader.format("offer_withdraw_text", man),
                LanguageModLoader.getValue("offer_withdraw_yes"), action);
    }

    private static void ask(Stage stage, String title, String text, String yes, Runnable action) {
        if (stage == null) { // no stage (a table not yet shown): nothing to ask on, do not act unasked
            return;
        }
        UiDialogs.confirm(stage, title, text,
                new String[] { yes, LanguageModLoader.getValue("cancel") }, new Integer[] { YES, NO }, NO,
                result -> {
                    if (result == YES) {
                        action.run();
                    }
                });
    }
}
