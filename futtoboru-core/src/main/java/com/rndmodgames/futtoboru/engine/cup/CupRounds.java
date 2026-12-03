package com.rndmodgames.futtoboru.engine.cup;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CUP-02: the name of a cup round. An edition with qualifying rounds ({@link CupEntry}) names them "Qualifying Round
 * n" and counts the proper rounds from the first round proper; the last three are named by their clubs (final,
 * semi-final, quarter-final), as before.
 */
public final class CupRounds {

    private CupRounds() {
    }

    /**
     * @param edition the edition (null: no qualifying rounds)
     * @param round the round number in the edition's bracket (1 = its first round)
     * @param clubs the clubs of the round (twice its ties)
     */
    public static String name(CompetitionEdition edition, Integer round, int clubs) {
        if (round == null) {
            return LanguageModLoader.format("msg_round_number", "?");
        }
        int qualifying = edition != null ? edition.getQualifyingRounds() : 0;
        if (round <= qualifying) {
            return LanguageModLoader.format("msg_round_qualifying", round);
        }
        if (clubs == 2) {
            return LanguageModLoader.getValue("msg_round_final");
        }
        if (clubs == 4) {
            return LanguageModLoader.getValue("msg_round_semi_final");
        }
        if (clubs == 8) {
            return LanguageModLoader.getValue("msg_round_quarter_final");
        }
        switch (round - qualifying) {
        case 1: return LanguageModLoader.getValue("msg_round_first");
        case 2: return LanguageModLoader.getValue("msg_round_second");
        case 3: return LanguageModLoader.getValue("msg_round_third");
        case 4: return LanguageModLoader.getValue("msg_round_fourth");
        case 5: return LanguageModLoader.getValue("msg_round_fifth");
        case 6: return LanguageModLoader.getValue("msg_round_sixth");
        default: return LanguageModLoader.format("msg_round_number", round - qualifying);
        }
    }
}
