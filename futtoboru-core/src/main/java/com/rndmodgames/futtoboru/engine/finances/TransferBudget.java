package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * GP-09a: the board's transfer budget, a season's sum beside the weekly wage budget: a share (the chairman's trait,
 * {@code transfer-share} in {@code club/board_traits.json}, placeholder D30) of the wage budget over 52 weeks.
 * No budget (null) where the board sets no wage budget or the chairman has no trait yet.
 */
public final class TransferBudget {

    static final int WEEKS = 52;

    private TransferBudget() {
    }

    /** @return the season's transfer budget in the club's own money, or null */
    public static BigDecimal of(SaveGame game, Club club) {
        GameData data = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null;
        return of(game, club, data);
    }

    public static BigDecimal of(SaveGame game, Club club, GameData data) {
        String trait = BoardTraits.chairmanOf(club);
        WageBudget wages = WageBudget.of(game, club);
        if (trait == null || wages == null) {
            return null;
        }
        int season = CommitteeManager.footballYear(game.getGameDate());
        double share = BoardTraits.number(data, "transfer-share", trait, season, 0.2);
        return wages.budget().multiply(BigDecimal.valueOf(WEEKS)).multiply(BigDecimal.valueOf(share))
                .setScale(0, RoundingMode.HALF_UP);
    }
}
