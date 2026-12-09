package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-08 (D46, D31): will his club sell this man to that buyer? One check with its reason, read by the Abroad list
 * (the word "Will not sell" and its why line), by the player's offer ({@link Poaching#approachAbroad}) and by an AI
 * club's answer to any approach ({@link Poaching#answerAsClub}), so they never disagree. The reasons, in the order
 * they bite: he is not on the market (a lent man, an amateur, one already approached or pending), his club cannot
 * spare him (eleven men must stay and a 2-3-5 be fielded), a gate refuses him (his body's exit, a bar such as an
 * outlaw's or FIFA's, the buyer's entry rules), and from the retain-and-transfer era (1893) his club will not take a fee
 * for a man it has not listed. Before 1893 no club has a fee to refuse. Pure: no draw, nothing changed.
 */
public final class SellWilling {

    /** why a club will not sell */
    public enum Reason {
        /** he may be bought */
        WILLING,
        /** lent, amateur, pending a registration or already approached */
        NOT_ON_MARKET,
        /** his club could not field a side without him */
        CANNOT_SPARE,
        /** a gate refuses the move (exit, clearance or bar, entry) */
        GATE,
        /** the fee era, and his club has not listed him */
        FEE_REFUSED
    }

    /**
     * @param reason the reason, {@link Reason#WILLING} when he may be bought
     * @param why    the line saying it (null when willing)
     */
    public record Result(Reason reason, String why) {

        /** @return true when his club would sell him */
        public boolean willing() {
            return reason == Reason.WILLING;
        }

        /** @return "Will sell" or "Will not sell" */
        public String word() {
            return LanguageModLoader.getValue(willing() ? "pol08_word_willing" : "pol08_word_refuses");
        }
    }

    private static final Result WILLING = new Result(Reason.WILLING, null);

    private SellWilling() {
    }

    /** @return the club's answer to {@code buyer}'s approach for {@code man} of {@code seller} on {@code day} */
    public static Result check(SaveGame game, Club buyer, Club seller, Player man, LocalDate day) {
        if (!Poaching.onMarket(game, seller, man)) {
            return new Result(Reason.NOT_ON_MARKET, LanguageModLoader.getValue("pol08_why_not_on_market"));
        }
        if (!Poaching.spareable(game, seller, man)) {
            return new Result(Reason.CANNOT_SPARE, LanguageModLoader.getValue("pol08_why_cannot_spare"));
        }
        String gate = TransferGates.refusal(man, seller, buyer, day);
        if (gate != null) {
            return new Result(Reason.GATE, gate);
        }
        if (feeRefused(game, buyer, seller, man, day)) {
            return new Result(Reason.FEE_REFUSED, LanguageModLoader.format("pol08_why_fee_refused",
                    seller != null ? seller.getName() : ""));
        }
        return WILLING;
    }

    /**
     * @return true when his club refuses the fee of this approach: a fee is asked (retain-and-transfer on both sides,
     *         and not an outlaw league's no-clearance move) and he is not listed as open to offers
     */
    public static boolean feeRefused(SaveGame game, Club buyer, Club seller, Player man, LocalDate day) {
        return Poaching.feeAsked(game, buyer, seller, day) && !OpenToOffers.isOpen(seller, man);
    }
}
