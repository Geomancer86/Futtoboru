package com.rndmodgames.futtoboru.engine.finances;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Provenance;

/**
 * HON-a (D82 Q-7): which lines of the books are built from guessed or estimated data. A line is estimated when the
 * data records behind it are not sourced ({@link Provenance#kind}); a record the data lacks counts as a guess.
 */
public final class FinanceEstimates {

    /** the finance rules behind the running-cost rows (ground and pitch upkeep, kit, trainers, administration) */
    private static final String[] RUNNING_COSTS = { FinanceRules.GROUND_UPKEEP_SHARE, FinanceRules.PITCH_UPKEEP_SHARE,
            FinanceRules.KIT_MIN, FinanceRules.TRAINER_MIN, FinanceRules.GROUNDSMAN_MIN, FinanceRules.ADMIN_MIN };
    private static final String[] SECRETARY = { FinanceRules.SECRETARY_WAGE };
    /** the id fragment of the travel tuning records that are fares */
    private static final String FARE = "fare";

    private FinanceEstimates() {
    }

    /** @return true when the record is not a sourced one (missing counts as a guess) */
    public static boolean estimated(DataRecord r) {
        return r == null || Provenance.kind(r.str("confidence"), r.strs("sources")) != Provenance.Kind.SOURCE;
    }

    /** @return true when the running-cost rows (upkeep, kit, staff, administration) rest on placeholder rules */
    public static boolean runningCosts(GameData data) {
        return anyEstimated(data, RUNNING_COSTS);
    }

    /** @return true when the secretary's salary rests on a placeholder rule */
    public static boolean secretary(GameData data) {
        return anyEstimated(data, SECRETARY);
    }

    /** @return true when the fares of a journey (the travel tuning records of a fare) are not sourced */
    public static boolean fares(GameData data) {
        if (data == null) {
            return false;
        }
        boolean any = false;
        for (DataRecord r : data.records("travel_tuning", null)) {
            if (r.id() != null && r.id().contains(FARE)) {
                any = true;
                if (estimated(r)) {
                    return true;
                }
            }
        }
        return !any;
    }

    /** @return true when the wage band (what a man is paid) is not sourced; no band counts as an estimate */
    public static boolean wageBand(ContractBand band) {
        return band == null || Provenance.kind(band.getConfidence(), band.getSources()) != Provenance.Kind.SOURCE;
    }

    /** @return true when the gate and admission figures of the club's economy are not sourced */
    public static boolean gate(ClubEconomy economy) {
        return economy == null
                || Provenance.kind(economy.getConfidence(), economy.getSources()) != Provenance.Kind.SOURCE;
    }

    /**
     * SEEN-M1: @return true when a friendly's guarantee (the home club's foreign-visitor figure, scaled by division, or
     * the visitors' standing figure) rests on an economy row that is not sourced
     */
    public static boolean friendlyGuarantee(ClubEconomy economy) {
        return gate(economy);
    }

    /** SEEN-M1: @return true when the guarantee read from {@code visitor}'s economy on {@code day} is an estimate */
    public static boolean friendlyGuarantee(SaveGame game, Club visitor, LocalDate day) {
        return game != null && visitor != null && day != null
                && friendlyGuarantee(ClubEconomies.of(game, visitor, day));
    }

    /**
     * SEEN-M1: @return true when the wage bill and means the board reads are an estimate: the wage band the club's men
     * are engaged in, or the economy row the means are reckoned on, is not sourced
     */
    public static boolean boardWages(ContractBand band, ClubEconomy economy) {
        return wageBand(band) || gate(economy);
    }

    /** SEEN-M1: {@link #boardWages(ContractBand, ClubEconomy)} for {@code club} on the game's day */
    public static boolean boardWages(SaveGame game, Club club) {
        if (game == null || club == null || game.getGameDate() == null) {
            return false;
        }
        LocalDate day = game.getGameDate().toLocalDate();
        return boardWages(ContractManager.bandOf(game, club, ContractCalendar.seasonOf(day)),
                ClubEconomies.of(game, club, day));
    }

    /** the squad note's clause on the opening balance: "balance 63300 gbp is a placeholder", "balance 11646000 ars-mn and ... placeholders" */
    private static final java.util.regex.Pattern BALANCE_GUESS = java.util.regex.Pattern
            .compile("balance [0-9.]+ \\S+[^.;]*placeholder");

    /**
     * SEEN-67: @return true when the club's opening bank balance is a guess: its squad record of the start pack names the
     * balance a placeholder in its notes (the balance field itself has no confidence of its own)
     */
    public static boolean openingBalance(GameData data, String clubDataId) {
        if (data == null || clubDataId == null) {
            return false;
        }
        String club = data.resolve(GameData.CLUB, clubDataId);
        for (DataRecord sq : data.records("squad", null)) {
            if (club != null && club.equals(sq.ref("club")) && sq.str("notes") != null) {
                return BALANCE_GUESS.matcher(sq.str("notes")).find();
            }
        }
        return false;
    }

    private static boolean anyEstimated(GameData data, String... ids) {
        if (data == null) {
            return false;
        }
        for (String id : ids) {
            if (estimated(data.get(GameData.FINANCE_RULE, id))) {
                return true;
            }
        }
        return false;
    }
}
