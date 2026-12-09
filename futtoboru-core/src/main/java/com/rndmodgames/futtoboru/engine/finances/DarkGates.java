package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DarkGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-DARKGATE: the gate of a match the referee stopped for bad light and voided (ENG-DARKSTOP, a League match stopped
 * early or any cup tie). The crowd paid and saw part of a match; the replay takes a second gate. The home club's
 * secretary chooses what the period did with the first one:
 * <ul>
 * <li><b>keep the gate</b> ({@link Policy#KEEP}): every penny kept, but the crowd feels robbed: the supporters' mood
 * drops, and with it the next gates ({@link Supporters#crowdFactor}, FAN-02);</li>
 * <li><b>hand it back at the gate</b> ({@link Policy#REFUND}): the takings go back, goodwill holds;</li>
 * <li><b>pass-out checks</b> ({@link Policy#CHECKS}): the takings are kept, and the share of the crowd who come back to
 * the replay on their check come free, so the replay's paying sale is that much smaller (counted like season-ticket
 * holders, {@link #checksAt}); goodwill mostly holds.</li>
 * </ul>
 * The player's club gets the committee's letter the morning after, each choice costed in money and goodwill (words and
 * 1-5 stars, D46); unanswered by its reply day, the committee's choice ({@link #advise}) is taken. An AI club's secretary
 * chooses at once by the same rule, from its books and its supporters (D31), through the same {@link #choose}.
 *
 * <p>No period rule was found for the gate of a match abandoned for darkness: the numbers and the default are
 * {@code placeholder} (D30), read through the era data per country and competition ({@code rules.darkGate*}, dated).
 * Deterministic: no draw.
 */
public final class DarkGates {

    /** The committee's letter. */
    public static final String MSG_LETTER = "DARK_GATE";

    /** The three choices of the period. */
    public enum Policy {
        KEEP, REFUND, CHECKS;

        /** @return the choice of a stored name, null for none */
        public static Policy of(String name) {
            for (Policy p : values()) {
                if (p.name().equals(name)) {
                    return p;
                }
            }
            return null;
        }
    }

    /**
     * What a choice does: {@code kept} the takings of the stopped meeting the club keeps (book money), {@code replayLoss}
     * what the replay's paying gate is short by the men on checks (an estimate, book money), {@code checks} the men who
     * come back free, {@code mood} the supporters' mood points it moves.
     */
    public record Effect(BigDecimal kept, BigDecimal replayLoss, int checks, int mood) {
    }

    public static final String KEEP_MOOD = "rules.darkGateKeepMood";
    public static final String REFUND_MOOD = "rules.darkGateRefundMood";
    public static final String CHECKS_MOOD = "rules.darkGateChecksMood";
    public static final String CHECKS_RETURN = "rules.darkGateChecksReturn";
    public static final String TIGHT_BOOKS = "rules.darkGateTightBooks";
    public static final String REPLY_DAYS = "rules.darkGateReplyDays";

    private DarkGates() {
    }

    // ------------------------------------------------------------------------------------------------ the stop

    /**
     * The stopped meeting's gate as the home club booked it, read before the match is cleared for its replay; null
     * when the home club took nothing (a gate that went to the Association or a charity: nothing to decide).
     */
    public static DarkGate snapshot(Match match, Club home) {
        if (match == null || home == null || match.getId() == null || match.getDarkGate() != null) {
            return null;
        }
        BigDecimal taken = BigDecimal.ZERO;
        if (home.getMatchIncomes() != null) {
            for (MatchIncome income : home.getMatchIncomes()) {
                if (income != null && match.getId().equals(income.getMatchId()) && income.getTicketRevenue() != null) {
                    taken = taken.add(income.getTicketRevenue());
                }
            }
        }
        if (taken.signum() <= 0) {
            return null;
        }
        DarkGate gate = new DarkGate();
        gate.setTaken(taken);
        gate.setRevenue(match.getMatchRevenue() != null ? match.getMatchRevenue() : BigDecimal.ZERO);
        gate.setCrowd(match.getAttendance() != null ? match.getAttendance() : 0);
        return gate;
    }

    /**
     * After the stopped match was voided: the gate is put to its home club. The player's club gets the committee's
     * letter the morning after; an AI club chooses at once.
     *
     * @param gate     the {@link #snapshot} taken before the void (null: nothing to decide)
     * @param stopDay  the day of the stopped meeting
     * @param messages where the player's letter is scheduled (null: the committee's choice is taken at once)
     */
    public static void open(SaveGame game, Match match, Club home, DarkGate gate, LocalDate stopDay,
            MessageManager messages) {
        if (game == null || match == null || home == null || gate == null || stopDay == null) {
            return;
        }
        EraProfile.Resolved r = rules(game, match, stopDay);
        gate.setStoppedOn(stopDay.atStartOfDay());
        gate.setReplyBy(stopDay.plusDays(Math.max(1, Math.round(num(r, REPLY_DAYS, 2)))).atTime(23, 59, 59));
        match.setDarkGate(gate);
        if (TeamSheets.isManaged(home, game) && messages != null) {
            Message letter = letter(game, match, home, gate, stopDay.plusDays(1));
            messages.scheduleMessage(letter);
            gate.setLetterId(letter.getId());
            return;
        }
        choose(game, match, home, advise(game, match, home), stopDay.atTime(18, 0), false); // D31: the AI secretary
    }

    // ------------------------------------------------------------------------------------------------ the choice

    /** @return what {@code p} does for the gate of {@code match} (zero effects when it has none) */
    public static Effect effect(SaveGame game, Match match, Policy p) {
        DarkGate gate = match != null ? match.getDarkGate() : null;
        if (gate == null || p == null) {
            return new Effect(BigDecimal.ZERO, BigDecimal.ZERO, 0, 0);
        }
        EraProfile.Resolved r = rules(game, match, day(gate));
        BigDecimal taken = gate.getTaken();
        return switch (p) {
            case KEEP -> new Effect(taken, BigDecimal.ZERO, 0, (int) Math.round(num(r, KEEP_MOOD, -6)));
            case REFUND -> new Effect(BigDecimal.ZERO, BigDecimal.ZERO, 0, (int) Math.round(num(r, REFUND_MOOD, 1)));
            case CHECKS -> {
                double share = Math.max(0, Math.min(1, num(r, CHECKS_RETURN, 0.6)));
                int checks = (int) Math.round(gate.getCrowd() * share);
                BigDecimal loss = taken.multiply(BigDecimal.valueOf(share)).setScale(2, RoundingMode.HALF_UP);
                yield new Effect(taken, loss, checks, (int) Math.round(num(r, CHECKS_MOOD, -1)));
            }
        };
    }

    /**
     * The committee's choice, and the AI clubs' (D31): books tight against the stopped takings, the gate is kept; a
     * cross crowd (below {@link Supporters#CROSS_BELOW}), the money goes back; otherwise pass-out checks.
     */
    public static Policy advise(SaveGame game, Match match, Club home) {
        DarkGate gate = match != null ? match.getDarkGate() : null;
        if (gate == null || home == null) {
            return Policy.KEEP;
        }
        double tight = num(rules(game, match, day(gate)), TIGHT_BOOKS, 4);
        BigDecimal balance = home.getClubBalance() != null ? home.getClubBalance() : BigDecimal.ZERO;
        if (balance.compareTo(gate.getTaken().multiply(BigDecimal.valueOf(tight))) < 0) {
            return Policy.KEEP;
        }
        SupportersMood s = home.getSupporters();
        int mood = s != null ? s.getMood() : SupportersMood.EVEN;
        return mood < Supporters.CROSS_BELOW ? Policy.REFUND : Policy.CHECKS;
    }

    /** @return the bundle key of the committee's reason for {@link #advise}'s choice */
    public static String adviseWhyKey(SaveGame game, Match match, Club home) {
        return "darkgate_advice_" + advise(game, match, home).name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Applies a choice once: the money (a refund comes off the books and the stopped meeting's gate entry), the
     * checks for the replay, and the supporters' mood with its cause. Every club alike.
     *
     * @param lapsed true when the committee chose because the secretary did not answer
     * @return true when the choice was taken (false: no open gate)
     */
    public static boolean choose(SaveGame game, Match match, Club home, Policy p, LocalDateTime when, boolean lapsed) {
        DarkGate gate = match != null ? match.getDarkGate() : null;
        if (gate == null || !gate.isOpen() || home == null || p == null) {
            return false;
        }
        Effect e = effect(game, match, p);
        gate.setPolicy(p.name());
        gate.setLapsed(lapsed);
        gate.setChecks(e.checks());
        gate.setMoodDelta(e.mood());
        if (p == Policy.REFUND) {
            gate.setRefunded(refund(match, home, gate));
        }
        // ENG-FOGSTOP: the supporters remember a fogbound match's gate as such
        Supporters.shift(home, when, e.mood(), (fog(match) ? "foggate_" : "darkgate_")
                + p.name().toLowerCase(java.util.Locale.ROOT));
        Log.info(Log.ENGINE_MATCH, "DarkGates", home.getName() + " " + p + (lapsed ? " (committee)" : "")
                + " the gate of the stopped match " + match.getId() + ": " + Money.format(gate.getTaken())
                + ", checks " + e.checks() + ", mood " + e.mood());
        return true;
    }

    /** The stopped takings handed back: off the balance and income, and off the match's gate entry. */
    private static BigDecimal refund(Match match, Club home, DarkGate gate) {
        BigDecimal cash = gate.getTaken();
        BigDecimal balance = home.getClubBalance() != null ? home.getClubBalance() : BigDecimal.ZERO;
        home.setClubBalance(balance.subtract(cash));
        if (home.getSeasonIncome() != null) {
            home.setSeasonIncome(home.getSeasonIncome().subtract(cash));
        }
        if (home.getMonthIncome() != null) {
            home.setMonthIncome(home.getMonthIncome().subtract(cash).max(BigDecimal.ZERO));
        }
        BigDecimal left = cash;
        if (home.getMatchIncomes() != null) {
            for (MatchIncome income : home.getMatchIncomes()) {
                if (left.signum() <= 0) {
                    break;
                }
                if (income != null && match.getId().equals(income.getMatchId()) && income.getTicketRevenue() != null) {
                    BigDecimal off = income.getTicketRevenue().min(left);
                    income.setTicketRevenue(income.getTicketRevenue().subtract(off));
                    left = left.subtract(off);
                }
            }
        }
        if (match.getMatchRevenue() != null && gate.getRevenue() != null) {
            match.setMatchRevenue(match.getMatchRevenue().subtract(gate.getRevenue()).max(BigDecimal.ZERO));
        }
        return cash;
    }

    /** The men who come into {@code match}'s replay free on a pass-out check, counted at {@code club}'s sale. */
    public static int checksAt(Club club, Match match) {
        DarkGate gate = match != null ? match.getDarkGate() : null;
        if (gate == null || club == null || club.getId() == null || !club.getId().equals(match.getHomeClubId())
                || !Policy.CHECKS.name().equals(gate.getPolicy())) {
            return 0;
        }
        return gate.getChecks();
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** Called once a day: the player's open gates past their reply day take the committee's choice. */
    public static void daily(SaveGame game, LocalDateTime today) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (mine == null || today == null) {
            return;
        }
        for (Match m : openOf(mine)) {
            DarkGate gate = m.getDarkGate();
            if (gate.getReplyBy() != null && today.toLocalDate().isAfter(gate.getReplyBy().toLocalDate())) {
                choose(game, m, mine, advise(game, m, mine), today, true);
            }
        }
    }

    /** The club's home matches whose stopped gate waits for a choice. */
    static List<Match> openOf(Club club) {
        List<Match> open = new ArrayList<>();
        for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && m.getDarkGate() != null && m.getDarkGate().isOpen() && club.getId() != null
                        && club.getId().equals(m.getHomeClubId()) && !open.contains(m)) {
                    open.add(m);
                }
            }
        }
        return open;
    }

    // ------------------------------------------------------------------------------------------------ the letter

    /** @return the match a committee letter is about (its action data is the match id), or null */
    public static Match ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_LETTER.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        Club mine = game.getCurrentClub();
        if (mine == null) {
            return null;
        }
        for (List<Match> list : java.util.Arrays.asList(mine.getScheduledMatches(), mine.getPlayedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && m.getId() != null && m.getId() == id && m.getDarkGate() != null) {
                    return m;
                }
            }
        }
        return null;
    }

    /** @return true once the gate of this letter's match is settled (or the letter names none) */
    public static boolean answered(SaveGame game, Message letter) {
        Match m = ofLetter(game, letter);
        return m == null || !m.getDarkGate().isOpen();
    }

    static Message letter(SaveGame game, Match match, Club home, DarkGate gate, LocalDate morning) {
        Club away = game.getClubById(match.getAwayClubId());
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_LETTER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("darkgate_title", away != null ? away.getName() : "?"));
        String bodyKey = fog(match) ? "darkgate_body_fog" : "darkgate_body"; // ENG-FOGSTOP
        m.setPlainTextMessage(LanguageModLoader.format(bodyKey,
                GameFormat.mediumDate(day(gate)), GameFormat.integer(gate.getCrowd()),
                money(home, gate.getTaken()), GameFormat.mediumDate(gate.getReplyBy().toLocalDate())));
        m.setActionData(match.getId());
        m.setScheduledDate(morning.atStartOfDay());
        m.setMessageTime(morning.atStartOfDay());
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, gate.getReplyBy().toLocalDate());
        return m;
    }

    /** ENG-FOGSTOP: true when the voided meeting was stopped for fog (its letter and the supporters say so). */
    static boolean fog(Match match) {
        return match != null && com.rndmodgames.futtoboru.engine.simulation.FogStops.WHY.equals(match.getDarkVoidWhy());
    }

    // ------------------------------------------------------------------------------------------------ words (D46)

    /** 1-5 stars for the money a choice keeps of the stopped takings, net of the replay's men on checks. */
    public static int moneyStars(SaveGame game, Match match, Policy p) {
        DarkGate gate = match != null ? match.getDarkGate() : null;
        if (gate == null || gate.getTaken().signum() <= 0) {
            return 1;
        }
        Effect e = effect(game, match, p);
        double kept = e.kept().subtract(e.replayLoss()).doubleValue() / gate.getTaken().doubleValue();
        return 1 + (int) Math.round(4 * Math.max(0, Math.min(1, kept)));
    }

    /** 1-5 stars for the goodwill a choice keeps (5: the crowd is pleased, 1: it feels robbed). */
    public static int goodwillStars(int mood) {
        if (mood > 0) {
            return 5;
        }
        if (mood == 0) {
            return 4;
        }
        if (mood >= -2) {
            return 3;
        }
        return mood >= -5 ? 2 : 1;
    }

    /** @return the money line of a choice: what is kept, handed back or lost at the replay */
    public static String moneyLine(SaveGame game, Match match, Club home, Policy p) {
        Effect e = effect(game, match, p);
        DarkGate gate = match.getDarkGate();
        return switch (p) {
            case KEEP -> LanguageModLoader.format("darkgate_money_keep", money(home, e.kept()));
            case REFUND -> LanguageModLoader.format("darkgate_money_refund", money(home, gate.getTaken()));
            case CHECKS -> LanguageModLoader.format("darkgate_money_checks", money(home, e.kept()),
                    GameFormat.integer(e.checks()), money(home, e.replayLoss()));
        };
    }

    /** @return the "why" line of a choice */
    public static String whyKey(Policy p) {
        return "darkgate_why_" + p.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** @return the button's bundle key of a choice */
    public static String nameKey(Policy p) {
        return "darkgate_btn_" + p.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** @return the word for money stars {@code n} (1-5) */
    public static String moneyWordKey(int n) {
        return "darkgate_purse_" + Math.max(1, Math.min(5, n));
    }

    /** @return the word for goodwill stars {@code n} (1-5) */
    public static String goodwillWordKey(int n) {
        return "darkgate_crowd_" + Math.max(1, Math.min(5, n));
    }

    /** @return the line of a settled gate: what was chosen, by whom, and what it did */
    public static String doneText(SaveGame game, Match match, Club home) {
        DarkGate gate = match.getDarkGate();
        Policy p = Policy.of(gate.getPolicy());
        if (p == null) {
            return "";
        }
        String what = switch (p) {
            case KEEP -> LanguageModLoader.format("darkgate_done_keep", money(home, gate.getTaken()));
            case REFUND -> LanguageModLoader.format("darkgate_done_refund", money(home, gate.getRefunded() != null
                    ? gate.getRefunded() : gate.getTaken()));
            case CHECKS -> LanguageModLoader.format("darkgate_done_checks", GameFormat.integer(gate.getChecks()));
        };
        return gate.isLapsed() ? LanguageModLoader.format("darkgate_done_lapsed", what) : what;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static String money(Club club, BigDecimal value) {
        return Money.format(Amount.of(value != null ? value : BigDecimal.ZERO, BookMoney.ledgerMoney(club)));
    }

    private static LocalDate day(DarkGate gate) {
        return gate.getStoppedOn() != null ? gate.getStoppedOn().toLocalDate() : null;
    }

    /** The era rules of the match's competition on {@code day} (its country's, dated). */
    public static EraProfile.Resolved rules(SaveGame game, Match match, LocalDate day) {
        return EraRules.at(day, EraRules.competitionOf(game, match));
    }

    private static double num(EraProfile.Resolved r, String param, double fallback) {
        return r != null && r.has(param) ? r.getDouble(param) : fallback;
    }
}
