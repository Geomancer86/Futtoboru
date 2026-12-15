package com.rndmodgames.futtoboru.engine.finances;

import com.rndmodgames.futtoboru.data.ClubEconomy;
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
