package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * W-07 (WORLD_SETTINGS 4.4 and 7): a seat's stance on a law, a signed term added to the support in
 * {@link Meetings}. A club seat reads how the law would hit that club (its balance, wage bill share, crowd against
 * the ground, injuries suffered, last league position); an association seat reads its era outlook constant
 * ({@code era/livinghistory.json}, placeholder D30). Every term is at most the {@code ownState} unit and comes with a
 * short "why" for the minutes (W-06). Pure: no draws, so determinism stays with the meeting's fork chain.
 */
final class Stances {

    /** A signed support term and its reason ("" when the seat has no stake). */
    record Stance(double value, String why) {
        static final Stance NONE = new Stance(0, "");
    }

    /** What a club looks like on the day of a meeting. */
    record ClubState(double balance, double wageShare, double fill, double injuryDays, int position, int tableSize,
            int matches) {
    }

    private static final double FULL = 0.9;

    private Stances() {
    }

    /** The state of every club, from the last twelve months of its played matches (one pass per meeting). */
    static Map<Long, ClubState> states(SaveGame game, LocalDate date) {
        LocalDate from = date.minusYears(1);
        Map<Long, int[]> table = positions(game, date);
        Map<Long, ClubState> out = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getId() == null || !seen.add(c.getId())) {
                continue;
            }
            double days = 0;
            double att = 0;
            int home = 0;
            int matches = 0;
            int cap = c.getStadium() == null || c.getStadium().getCapacity() == null ? 0 : c.getStadium().getCapacity();
            if (c.getPlayedMatches() != null) {
                for (Match m : c.getPlayedMatches()) {
                    if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                            || m.getMatchDateTime().toLocalDate().isBefore(from)
                            || m.getMatchDateTime().toLocalDate().isAfter(date)) {
                        continue;
                    }
                    matches++;
                    boolean isHome = c.getId().equals(m.getHomeClubId());
                    days += daysOut(isHome ? m.getHomeInjuries() : m.getAwayInjuries());
                    if (isHome && m.getAttendance() != null) {
                        att += m.getAttendance();
                        home++;
                    }
                }
            }
            double fill = cap > 0 && home > 0 ? att / home / cap : Double.NaN;
            double wageShare = Double.NaN;
            if (c.getSeasonIncome() != null && c.getSeasonPrizeIncome() != null) {
                double income = c.getSeasonIncome().add(c.getSeasonPrizeIncome()).doubleValue();
                if (income > 0) {
                    wageShare = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(c, ContractTerms.wageBill(c, false)).doubleValue() * seasonWeeks(date) / income;
                }
            }
            int[] pos = table.get(c.getId());
            out.put(c.getId(), new ClubState(com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(c).doubleValue(),
                    wageShare, fill, matches == 0 ? Double.NaN : days / matches, pos == null ? 0 : pos[0],
                    pos == null ? 0 : pos[1], matches));
        }
        return out;
    }

    /** The stance of {@code v} on a law driven by {@code word}. */
    static Stance of(Meetings.Voter v, String word, Map<Long, ClubState> states, double meanInjury, double unit,
            LivingHistoryData data) {
        if (v.club() == null) {
            double lean = data.tuning().outlook(v.id(), word);
            return lean == 0 ? Stance.NONE : new Stance(lean, "outlook of " + v.id() + (lean > 0 ? " favours" : " resists"));
        }
        ClubState s = states.get(v.club().getId());
        if (s == null) {
            return Stance.NONE;
        }
        boolean red = s.balance() < 0;
        boolean flush = s.balance() > 0;
        return switch (word) {
            case PressureLedger.INJURIES -> {
                if (Double.isNaN(s.injuryDays()) || meanInjury <= 0) {
                    yield Stance.NONE;
                }
                double r = clamp(s.injuryDays() / meanInjury - 1);
                yield new Stance(unit * r, r == 0 ? "" : r > 0 ? "more of its men hurt than most" : "its men kept fit");
            }
            case PressureLedger.CROWD_SAFETY -> {
                double t = 0;
                String why = "";
                if (!Double.isNaN(s.fill())) {
                    t += unit * clamp((s.fill() - 0.6) / 0.4);
                    why = s.fill() >= FULL ? "gates near the ground's limit" : s.fill() < 0.6 ? "ground never full" : "";
                }
                // a costly law: the poor club opposes it, the well-off one can pay
                if (red) {
                    t -= unit;
                    why = join(why, "in the red, cannot pay for it");
                } else if (flush) {
                    t += unit * 0.5;
                    why = join(why, "can afford it");
                }
                yield new Stance(t, why);
            }
            case PressureLedger.SOLVENCY -> {
                if (red) {
                    yield new Stance(unit, "in the red");
                }
                yield flush ? new Stance(-unit * 0.5, "sound, wants no new burden") : Stance.NONE;
            }
            case PressureLedger.WAGES -> {
                if (red) {
                    yield new Stance(unit, "in the red, wants the wage bill capped");
                }
                if (!Double.isNaN(s.wageShare()) && s.wageShare() > 0.6) {
                    yield new Stance(-unit * 0.5, "pays high wages from a sound purse");
                }
                yield Stance.NONE;
            }
            case PressureLedger.COMPETITIVENESS -> {
                if (s.position() <= 0 || s.tableSize() < 3) {
                    yield Stance.NONE;
                }
                if (s.position() <= Math.max(1, s.tableSize() / 4)) {
                    yield new Stance(-unit, "near the top, resists a levelling rule");
                }
                if (s.position() > s.tableSize() * 3 / 4) {
                    yield new Stance(unit, "near the bottom, wants a levelling rule");
                }
                yield Stance.NONE;
            }
            default -> Stance.NONE;
        };
    }

    /** The mean injury-days per match of the clubs that played, for the injury stance. */
    static double meanInjury(Map<Long, ClubState> states) {
        double sum = 0;
        int n = 0;
        for (ClubState s : states.values()) {
            if (!Double.isNaN(s.injuryDays())) {
                sum += s.injuryDays();
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }

    private static String join(String a, String b) {
        return a.isEmpty() ? b : a + ", " + b;
    }

    private static double clamp(double v) {
        return Double.isNaN(v) ? 0 : Math.max(-1, Math.min(1, v));
    }

    private static long seasonWeeks(LocalDate date) {
        LocalDate start = SeasonWindow.leagueMonthsStart(date); // ARG-PLAY-2
        return Math.max(1, java.time.temporal.ChronoUnit.WEEKS.between(start, date));
    }

    private static long daysOut(List<MatchInjury> list) {
        long d = 0;
        if (list != null) {
            for (MatchInjury i : list) {
                d += i.getDaysOut() == null ? 0 : i.getDaysOut();
            }
        }
        return d;
    }

    /** Last finished table position of each club ({position, size}), from the newest final standings before {@code date}. */
    private static Map<Long, int[]> positions(SaveGame game, LocalDate date) {
        Map<Long, int[]> out = new HashMap<>();
        for (Competition comp : game.getAllLeagues()) {
            CompetitionEdition latest = null;
            for (CompetitionEdition ed : comp.getEditions()) {
                if (ed.getEndDate() != null && !ed.getEndDate().toLocalDate().isAfter(date)
                        && !ed.getFinalStandings().isEmpty()
                        && (latest == null || ed.getEndDate().isAfter(latest.getEndDate()))) {
                    latest = ed;
                }
            }
            if (latest == null) {
                continue;
            }
            List<LeagueStandingRow> rows = new ArrayList<>(latest.getFinalStandings());
            for (LeagueStandingRow r : rows) {
                if (r.getClubId() != null && r.getPosition() != null) {
                    out.put(r.getClubId(), new int[] { r.getPosition(), rows.size() });
                }
            }
        }
        return out;
    }

    static String label(double v) {
        return String.format(Locale.ROOT, "%+.2f", v);
    }
}
