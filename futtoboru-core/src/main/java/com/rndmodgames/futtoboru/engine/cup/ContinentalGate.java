package com.rndmodgames.futtoboru.engine.cup;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CONT-14 (CONTINENTAL_CUPS 6.2, D76 Q5): the gate of a continental tie. The home club keeps its home leg's gate (the
 * crowd from its ground and standing, as a domestic cup tie); a match on a neutral footing (a play-off, a one-match
 * final) splits the gate by the competition's {@code gate.neutral} rule ({@code shared}, {@code organiser},
 * {@code home}); the organiser's {@code gate.levy} (a fraction, placeholder D30) comes off every gate first.
 * <p>
 * The gate is taken in the money of the ground (the home club's book money). A share that goes to a club of another
 * money is converted at the match day's dated rate ({@link FxRates}: pesetas or escudos to pesos m$n through the
 * US$), else through engine pounds when the table cannot cross the two; the visitor's gate entry keeps the amount in
 * the ground's money ({@link MatchIncome#getGateCurrency()}). Every entry names the competition, so the ledger line
 * reads it. AI clubs book the same way (D31): the match's sale runs for whichever club is at home.
 */
public final class ContinentalGate {

    /** How a gate on a neutral footing is shared. */
    public enum Neutral {
        /** the two clubs share what is left after the levy, half each */
        SHARED,
        /** the organiser takes the whole gate */
        ORGANISER,
        /** the first-named club books it, as at its own ground */
        HOME;

        static Neutral of(String word) {
            return word == null ? SHARED : Neutral.valueOf(word.toUpperCase(Locale.ROOT));
        }
    }

    /** A competition's gate rule: the organiser's levy (a fraction of the gate) and the neutral split. */
    public record Rule(BigDecimal levy, Neutral neutral) {
    }

    /** One gate split, in the ground's money: the organiser's levy, the home club's and the visitors' shares. */
    public record Split(BigDecimal levy, BigDecimal home, BigDecimal away) {
    }

    /** Without a {@code gate} block: no levy, a neutral gate shared (placeholder, D30). */
    public static final Rule DEFAULT = new Rule(BigDecimal.ZERO, Neutral.SHARED);

    private ContinentalGate() {
    }

    /** @return the competition's gate rule ({@code gate} block of its continental file), else {@link #DEFAULT} */
    public static Rule rule(ContinentalCompetitions.Competition c) {
        JsonValue g = c != null ? c.gate() : null;
        if (g == null) {
            return DEFAULT;
        }
        BigDecimal levy = g.has("levy") ? new BigDecimal(g.get("levy").asString()) : BigDecimal.ZERO;
        return new Rule(levy, Neutral.of(g.getString("neutral", null)));
    }

    /**
     * True when the match is played on a neutral footing: a replay or play-off of a tie whose rules play it on a
     * neutral ground, or a one-match last round (the final). Until neutral grounds abroad exist it is played at the
     * first-named club's ground (ContinentalCups.followMatch), but the gate follows the neutral rule.
     */
    public static boolean neutral(Match m, ContinentalCompetitions.Competition c, int start) {
        if (m == null || c == null || c.calendar() == null || m.getRound() == null) {
            return false;
        }
        int rounds = c.calendar().rounds().size();
        TieRules rules = ContinentalCups.tieRules(c, start, TieRules.roundToken(m.getRound(), rounds));
        String path = m.getBracketPath();
        if (path != null && path.endsWith("R")) {
            for (TieRules.Rule r : rules.steps()) {
                if (r.step == TieRules.Step.PLAYOFF_NEUTRAL || r.venue == TieRules.Venue.NEUTRAL) {
                    return true;
                }
            }
            return false;
        }
        return !CupBracketManager.isFollowUp(m) && m.getRound() >= rounds && rules.legs() == 1;
    }

    /** @return {@code gate} (the ground's money) split by {@code rule}; the levy first, then the shares */
    public static Split split(Rule rule, boolean neutral, BigDecimal gate) {
        Neutral how = neutral ? rule.neutral() : Neutral.HOME;
        if (how == Neutral.ORGANISER) {
            return new Split(gate, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal levy = gate.multiply(rule.levy()).setScale(2, RoundingMode.HALF_UP).min(gate);
        BigDecimal rest = gate.subtract(levy);
        if (how == Neutral.SHARED) {
            BigDecimal half = rest.divide(new BigDecimal(2), 2, RoundingMode.DOWN);
            return new Split(levy, half, rest.subtract(half));
        }
        return new Split(levy, rest, BigDecimal.ZERO);
    }

    /** The loaded continental data (null without a database). */
    static ContinentalCompetitions data() {
        if (ContinentalCups.testData != null) {
            return ContinentalCups.testData;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData gd = db != null ? db.getGameData() : null;
        return gd != null ? gd.continental() : null;
    }

    /** {@link #book(SaveGame, Match, Club, Club, int, BigDecimal, LocalDate, ContinentalCompetitions)}, loaded data. */
    public static BigDecimal book(SaveGame game, Match m, Club home, Club away, int tickets, BigDecimal pounds,
            LocalDate day) {
        return book(game, m, home, away, tickets, pounds, day, data());
    }

    /**
     * Books one day's gate of continental match {@code m} ({@code pounds}, engine pounds) to its clubs: the home
     * club's share and the organiser's levy on its entry, the visitors' share (if any) converted into their money.
     *
     * @return what the home club kept, in engine pounds (for the ground loan's share of the takings)
     */
    public static BigDecimal book(SaveGame game, Match m, Club home, Club away, int tickets, BigDecimal pounds,
            LocalDate day, ContinentalCompetitions data) {
        Competition comp = ContinentalCalendar.competitionOf(game, m.getCompetitionId());
        ContinentalCompetitions.Competition c = data != null && comp != null ? data.get(comp.getDataId()) : null;
        String name = comp != null ? comp.getName() : c != null ? c.name() : null;
        int start = ContinentalCups.startYearOf(day, c != null ? c.seasonKey() : null);
        Split s = split(rule(c), neutral(m, c, start), BookMoney.toBooks(home, pounds, day));

        String ground = BookMoney.ledgerMoney(home);
        MatchIncome h = entry(m, home, name);
        h.setAttendance((h.getAttendance() != null ? h.getAttendance() : 0) + tickets);
        h.setOrganiserLevy(h.getOrganiserLevy().add(s.levy()));
        if (s.away().signum() > 0) {
            h.setVisitorsShare(h.getVisitorsShare().subtract(s.away()));
        }
        credit(home, h, s.home());
        if (away != null && s.away().signum() > 0) {
            BigDecimal theirs = inMoneyOf(away, home, ground, s.away(), day);
            MatchIncome a = entry(m, away, name);
            a.setVisitorsShare(a.getVisitorsShare().add(theirs));
            if (!ground.equals(BookMoney.ledgerMoney(away))) {
                a.setGateCurrency(ground);
                a.setGateAmount(a.getGateAmount().add(s.away()));
            }
            credit(away, a, theirs);
        }
        return BookMoney.toPounds(home, s.home(), day);
    }

    /**
     * @return {@code amount} of the ground's money ({@code ground}, the home club's books) in {@code club}'s book
     *         money on {@code day}: the dated rate when the table crosses the two moneys, else through engine pounds
     */
    static BigDecimal inMoneyOf(Club club, Club home, String ground, BigDecimal amount, LocalDate day) {
        String theirs = BookMoney.ledgerMoney(club);
        if (theirs.equals(ground)) {
            return amount;
        }
        BigDecimal r = FxRates.table().convert(amount, ground, theirs, day);
        if (r != null) {
            return r.setScale(2, RoundingMode.HALF_UP);
        }
        return BookMoney.toBooks(club, BookMoney.toPounds(home, amount, day), day);
    }

    private static void credit(Club club, MatchIncome entry, BigDecimal cash) {
        entry.setTicketRevenue(entry.getTicketRevenue().add(cash));
        club.setClubBalance(club.getClubBalance().add(cash));
        club.setSeasonIncome(club.getSeasonIncome().add(cash));
        club.setMonthIncome(club.getMonthIncome().add(cash));
    }

    /** The club's gate entry of the match (made on the first day), named for the competition. */
    private static MatchIncome entry(Match m, Club club, String name) {
        for (MatchIncome i : club.getMatchIncomes()) {
            if (i != null && m.getId() != null && m.getId().equals(i.getMatchId())) {
                if (i.getCompetitionName() == null) {
                    i.setCompetitionName(name);
                }
                return i;
            }
        }
        MatchIncome i = new MatchIncome();
        i.setMatchId(m.getId());
        i.setClubId(club.getId());
        i.setTicketRevenue(BigDecimal.ZERO);
        i.setAttendance(0);
        i.setMatchDate(m.getMatchDateTime());
        i.setMatchType(m.getMatchType());
        i.setCompetitionName(name);
        club.addMatchIncome(i);
        return i;
    }
}
