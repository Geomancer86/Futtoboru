package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ARGM-07 (D31): an AI club whose wage bill is over its means and which is in debt asks its men to take less, as a
 * real committee did when the gates and dues did not cover the pay. On the first Monday of a month the bill comes down
 * by at most {@link #MONTHLY_CUT} of itself towards the means ({@link StartingTerms#engagingMeans}); the new wage is
 * the man's ask too. A club not in debt, within its means, or the player's own club is left alone. Draw-free.
 */
public final class AiWageTrim {

    /** placeholder (D30): the largest share of the bill a committee takes off in a month */
    public static final double MONTHLY_CUT = 0.10;

    private AiWageTrim() {
    }

    /** @return how many clubs trimmed their bill today */
    public static int daily(SaveGame game, int season, LocalDate day) {
        if (game == null || day == null || day.getDayOfWeek() != DayOfWeek.MONDAY || day.getDayOfMonth() > 7) {
            return 0;
        }
        int trimmed = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club != null && trim(game, club, season, day)) {
                trimmed++;
            }
        }
        return trimmed;
    }

    /** PAR-RESCUE (placeholder, D30): a man whose spirits are under this refuses the cut (the rule for player and AI) */
    public static final double REFUSE_BELOW = 35.0;
    /** PAR-RESCUE (placeholder, D30): the spirits a man who takes less loses */
    public static final double CUT_SPIRITS = -2.0;
    /** PAR-RESCUE (placeholder, D30): the spirits a man who refuses loses (more than taking it: he is cross at being asked) */
    public static final double REFUSE_SPIRITS = -5.0;

    /** One man of a trim: his wage now, what the committee asks him to take, and whether he refuses. */
    public record Man(Player player, PlayerContract contract, BigDecimal from, BigDecimal to,
            BigDecimal summerTo, boolean refuses) {
    }

    /** A club's trim, drawn up and not yet done: the bill, the men asked and what it would save (refusals counted). */
    public record Cut(BigDecimal bill, List<Man> men) {
        public int cutCount() {
            return (int) men.stream().filter(m -> !m.refuses()).count();
        }

        public int refuseCount() {
            return (int) men.stream().filter(Man::refuses).count();
        }

        /** the weekly saving if every man who does not refuse takes the cut */
        public BigDecimal saving() {
            BigDecimal s = BigDecimal.ZERO;
            for (Man m : men) {
                if (!m.refuses()) {
                    s = s.add(m.from().subtract(m.to()));
                }
            }
            return s;
        }
    }

    /** the one rule of refusal (draw-free): a man in low spirits will not take less */
    public static boolean refuses(Player p) {
        return Spirits.of(p) < REFUSE_BELOW;
    }

    /**
     * PAR-RESCUE: the club is over its means (in debt, a bill above {@link StartingTerms#engagingMeans}). Same test for
     * the AI and the player's club.
     */
    public static boolean overMeans(SaveGame game, Club club, int season, LocalDate day) {
        if (game == null || club == null || club.getPlayerContracts() == null || BudgetManager.debtLevel(club) < 1) {
            return false;
        }
        BigDecimal means = StartingTerms.engagingMeans(game, club, season, day);
        return means != null && means.signum() > 0 && ContractTerms.wageBill(club, false).compareTo(means) > 0;
    }

    /** PAR-RESCUE: the trim drawn up for an over-means club (null when it is not), the books untouched. */
    public static Cut plan(SaveGame game, Club club, int season, LocalDate day) {
        if (!overMeans(game, club, season, day)) {
            return null;
        }
        BigDecimal means = StartingTerms.engagingMeans(game, club, season, day);
        BigDecimal bill = ContractTerms.wageBill(club, false);
        BigDecimal floor = bill.multiply(BigDecimal.valueOf(1.0 - MONTHLY_CUT)).setScale(2, RoundingMode.HALF_UP);
        java.util.Map<PlayerContract, BigDecimal[]> before = new java.util.IdentityHashMap<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && c.getWeeklyWage() != null) {
                before.put(c, new BigDecimal[] { c.getWeeklyWage(), c.getSummerWage() });
            }
        }
        StartingTerms.cutToMeans(club, means.max(floor));
        List<Man> men = new ArrayList<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            BigDecimal[] was = c != null ? before.get(c) : null;
            if (was != null && c.getWeeklyWage().compareTo(was[0]) < 0) {
                Player p = playerOf(club, c);
                men.add(new Man(p, c, was[0], c.getWeeklyWage(), c.getSummerWage(), p != null && refuses(p)));
            }
        }
        for (var e : before.entrySet()) { // the plan touches nothing
            e.getKey().setWeeklyWage(e.getValue()[0]);
            e.getKey().setSummerWage(e.getValue()[1]);
        }
        return men.isEmpty() ? null : new Cut(bill, men);
    }

    private static Player playerOf(Club club, PlayerContract c) {
        if (club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null && p.getId().equals(c.getPlayerId())) {
                    return p;
                }
            }
        }
        return null;
    }

    /**
     * PAR-RESCUE: the one place a trim is done, for the player's club (his choice) and an AI club (its pick) alike.
     * Each man who does not refuse takes the new wage (it is his ask too) and loses {@link #CUT_SPIRITS}; a man who
     * refuses keeps his wage and loses {@link #REFUSE_SPIRITS} (low spirits are what the weekly transfer request
     * reads). Draw-free.
     *
     * @return the cut as done (the men and their wages as they were), or null when there was nothing to cut
     */
    public static Cut carryOut(SaveGame game, Club club, int season, LocalDate day) {
        Cut cut = plan(game, club, season, day);
        if (cut == null) {
            return null;
        }
        for (Man m : cut.men()) {
            if (m.refuses()) {
                Spirits.shift(m.player(), REFUSE_SPIRITS);
                continue;
            }
            m.contract().setWeeklyWage(m.to());
            m.contract().setSummerWage(m.summerTo());
            if (m.player() != null) {
                Spirits.shift(m.player(), CUT_SPIRITS);
            }
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0
                    && c.getSeason() != null) {
                c.signAsk(c.getWeeklyWage());
            }
        }
        return cut;
    }

    /** @return true when the club's bill was cut (an AI club: its pick, through {@link #carryOut}) */
    static boolean trim(SaveGame game, Club club, int season, LocalDate day) {
        if (club.getPlayerContracts() == null || Shortlists.isHuman(game, club)) {
            return false;
        }
        Cut cut = carryOut(game, club, season, day);
        if (cut == null) {
            return false;
        }
        BigDecimal saved = cut.bill().subtract(ContractTerms.wageBill(club, false));
        boolean done = saved.signum() > 0;
        if (done) {
            // PAR-LINE: the world says so, with an estimate of the saving (at most one line a month per club)
            com.rndmodgames.futtoboru.engine.finances.AiClubEvents.noteTrim(game, club, day,
                    Math.max(1, cut.cutCount()), saved);
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(club, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.TRIM);
        }
        return done;
    }
}
