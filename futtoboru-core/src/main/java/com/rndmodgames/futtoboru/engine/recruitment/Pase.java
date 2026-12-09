package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-RULES (Council FUT-05): the <i>pase</i>, the registration a club owns. Where a club's market row
 * ({@code transfers/markets.json}) has {@code system: PASE} and the club's body is not strictly amateur, a man held by
 * the club cannot sign for another club by a free offer: only a sale (the approach with a fee, {@link Poaching}) or his
 * release (he leaves the squad) frees the pase. Read from the data on the seller's market, no country in the code; the
 * same call for the player's club and the AI's (D31).
 */
public final class Pase {

    /** the market row's system word */
    public static final String SYSTEM = "PASE";

    private Pase() {
    }

    /** @return true when {@code from}'s market holds its men by the pase on {@code day} */
    public static boolean holds(SaveGame game, Club from, LocalDate day) {
        return from != null && day != null && SYSTEM.equals(TransferMarkets.forClub(from, day).system())
                && TransferFees.retainAndTransfer(game, from, day);
    }

    /**
     * @return true when {@code man} is held by {@code from}'s pase (he is in its squad) and {@code to} would sign him
     *         by a free offer, with no sale
     */
    public static boolean blocks(SaveGame game, Club from, Club to, Player man, LocalDate day) {
        return from != null && to != null && !from.equals(to) && man != null && from.getPlayers().contains(man)
                && holds(game, from, day);
    }
}
