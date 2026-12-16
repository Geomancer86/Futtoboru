package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.rndmodgames.futtoboru.data.BoardBook;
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

    // ------------------------------------------------------------------------------------------------ GP-09b: the purse

    /** a bid against the purse: fine, over it but within the chairman's leeway (a warning), or past it (he refuses) */
    public enum Verdict {
        OK, WARN, REFUSE
    }

    /** the purse in pounds (currency-neutral): the budget, what was granted and what sales gave back, less the spent */
    public record Purse(BigDecimal budget, BigDecimal spent, BigDecimal left, BigDecimal leeway) {
    }

    /** @return the club's purse for the season now, or null where the board sets none */
    public static Purse purse(SaveGame game, Club club, GameData data) {
        BigDecimal books = of(game, club, data);
        BoardBook b = club != null ? club.getBoard() : null;
        if (books == null || b == null) {
            return null;
        }
        int season = CommitteeManager.footballYear(game.getGameDate());
        sync(b, season);
        BigDecimal budget = BookMoney.toPounds(club, books, game.getGameDate().toLocalDate())
                .add(b.getPurseExtra()).add(b.getPurseBack());
        BigDecimal left = budget.subtract(b.getPurseSpent());
        double leeway = BoardTraits.number(data, "budget-leeway", BoardTraits.chairmanOf(club), season, 0);
        return new Purse(budget, b.getPurseSpent(), left, budget.multiply(BigDecimal.valueOf(leeway)));
    }

    /** a new football year starts the purse afresh */
    static void sync(BoardBook b, int season) {
        if (b.getPurseSeason() != season) {
            b.setPurseSeason(season);
            b.setPurseSpent(BigDecimal.ZERO);
            b.setPurseBack(BigDecimal.ZERO);
            b.setPurseExtra(BigDecimal.ZERO);
        }
    }

    /** what the chairman says of a fee (pounds): within the purse, over it by his leeway, or too far over */
    public static Verdict verdict(SaveGame game, Club club, BigDecimal feePounds, GameData data) {
        Purse p = purse(game, club, data);
        if (p == null || feePounds.compareTo(p.left()) <= 0) {
            return Verdict.OK;
        }
        return feePounds.subtract(p.left()).compareTo(p.leeway()) <= 0 ? Verdict.WARN : Verdict.REFUSE;
    }

    /** the buyer's purse is spent by an agreed fee; the seller's gets a share back */
    public static void settle(SaveGame game, Club buyer, Club seller, BigDecimal feePounds, GameData data) {
        if (game == null || game.getGameDate() == null || feePounds == null) {
            return;
        }
        int season = CommitteeManager.footballYear(game.getGameDate());
        if (buyer != null && purse(game, buyer, data) != null) {
            BoardBook b = buyer.getBoard();
            b.setPurseSpent(b.getPurseSpent().add(feePounds));
        }
        if (seller != null && purse(game, seller, data) != null) {
            BoardBook b = seller.getBoard();
            double share = BoardTraits.number(data, "request", "sale-share", season, 0.5);
            b.setPurseBack(b.getPurseBack().add(feePounds.multiply(BigDecimal.valueOf(share))));
        }
    }

    /**
     * FIX-COUNCIL-REFUND (D31): {@link #settle} taken back, for a move agreed on {@code agreed} that was never made. A
     * purse of a later football year started afresh and is left alone.
     */
    public static void unsettle(SaveGame game, Club buyer, Club seller, BigDecimal feePounds, java.time.LocalDateTime agreed,
            GameData data) {
        if (game == null || game.getGameDate() == null || feePounds == null || agreed == null) {
            return;
        }
        int season = CommitteeManager.footballYear(game.getGameDate());
        if (CommitteeManager.footballYear(agreed) != season) {
            return;
        }
        if (buyer != null && purse(game, buyer, data) != null) {
            BoardBook b = buyer.getBoard();
            b.setPurseSpent(b.getPurseSpent().subtract(feePounds).max(BigDecimal.ZERO));
        }
        if (seller != null && purse(game, seller, data) != null) {
            BoardBook b = seller.getBoard();
            double share = BoardTraits.number(data, "request", "sale-share", season, 0.5);
            b.setPurseBack(b.getPurseBack().subtract(feePounds.multiply(BigDecimal.valueOf(share))).max(BigDecimal.ZERO));
        }
    }

    /** the AI weekly bid chance is scaled by this for the club's manager trait (data; 1 when none) */
    public static double bidRate(SaveGame game, Club club, GameData data) {
        String trait = BoardTraits.managerOf(club);
        return trait == null || game.getGameDate() == null ? 1 : BoardTraits.number(data, "ai-offer-rate", trait,
                CommitteeManager.footballYear(game.getGameDate()), 1);
    }

    /**
     * The manager asks his chairman for more money for a signing ({@link #MONEY}) or to extend the ground
     * ({@link #GROUND}), once a football year each. He says yes when the board's confidence meets his trait's bar
     * (data); a yes to money adds a share of the budget to the purse. The answer is kept on the book.
     *
     * @return "yes", "no", or "already" (asked this year, or no chairman)
     */
    public static String request(SaveGame game, Club club, String kind, GameData data) {
        return request(game, club, kind, data, null);
    }

    /** as {@link #request(SaveGame, Club, String, GameData)}, with the inbox the ground works' letter goes to */
    public static String request(SaveGame game, Club club, String kind, GameData data,
            com.rndmodgames.futtoboru.engine.messages.MessageManager messages) {
        BoardBook b = club != null ? club.getBoard() : null;
        if (b == null || b.getChairmanTrait() == null || game == null || game.getGameDate() == null) {
            return "already";
        }
        int season = CommitteeManager.footballYear(game.getGameDate());
        boolean money = MONEY.equals(kind);
        if ((money ? b.getMoneyAskedSeason() : b.getGroundAskedSeason()) == season) {
            return "already";
        }
        Purse p = money ? purse(game, club, data) : null;
        if (money && p == null) {
            return "already";
        }
        if (money) {
            b.setMoneyAskedSeason(season);
        } else {
            b.setGroundAskedSeason(season);
        }
        int confidence = club.getCommittee() != null ? club.getCommittee().getConfidence() : 0;
        double bar = BoardTraits.number(data, money ? "request-money-confidence" : "request-ground-confidence",
                b.getChairmanTrait(), season, 100);
        boolean yes = confidence >= bar;
        if (yes && money) {
            double share = BoardTraits.number(data, "request", "extra-share", season, 0.25);
            BigDecimal base = p.budget().subtract(b.getPurseExtra()).subtract(b.getPurseBack());
            b.setPurseExtra(b.getPurseExtra().add(base.multiply(BigDecimal.valueOf(share))
                    .setScale(0, RoundingMode.HALF_UP)));
        }
        if (yes && !money) {
            com.rndmodgames.futtoboru.engine.grounds.GroundExtension.answerYes(game, club, data,
                    messages); // GP-09c
        }
        String answer = yes ? "yes" : "no";
        b.setLastRequest(kind + ":" + answer);
        return answer;
    }

    public static final String MONEY = "money";
    public static final String GROUND = "ground";
}
