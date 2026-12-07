package com.rndmodgames.futtoboru.engine.temporal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.GalaKinds.Kind;
import com.rndmodgames.futtoboru.engine.temporal.GalaKinds.Rules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * GALA-01 (MATCH_ERA_ATMOSPHERE.md 4.3, S16, S17): the game layer of the daytime gala. The same gates serve the
 * player's arrange form and the AI clubs (D31): the kind's era window and months, a Saturday, notice, one a season per
 * club, the league-wide cap, the host's purse. A gala is a home friendly that carries {@link Match#getGalaKind()} and
 * {@link Occasions#GALA}: the cost is booked once when the offer is accepted (tagged {@link #TAG} in the ledger), the
 * crowd is multiplied by the kind's gate bonus ({@link #crowdFactor}), and what the bonus brought is kept on the match
 * when it is played ({@link #afterMatch}) for the gate book. The AI roll is on its own fork.
 */
public final class GalaArranger {

    /** The ledger tag of a gala's cost. */
    public static final String TAG = "GALA";

    /** Why a gala cannot be offered ({@code key} is the bundle text of the arrange form). */
    public enum Refusal {
        NONE(null),
        NOT_OFFERED("gala_error_not_offered"),
        NOT_HOST("gala_error_host"),
        WRONG_DAY("gala_error_day"),
        SHORT_NOTICE("gala_error_notice"),
        HAS_ONE("gala_error_has_one"),
        LEAGUE_CAP("gala_error_cap"),
        NO_MONEY("gala_error_money");

        public final String key;

        Refusal(String key) {
            this.key = key;
        }
    }

    private GalaArranger() {
    }

    /** The cost of {@code kind} in pounds (engine pounds). */
    public static BigDecimal costPounds(Kind kind) {
        return BigDecimal.valueOf(kind.costShillings()).divide(BigDecimal.valueOf(20), 2, RoundingMode.HALF_UP);
    }

    /** Distinct galas (proposed, scheduled or played) of {@code season}, by match id; {@code hostId} null counts every club. */
    static int count(SaveGame g, int season, Long hostId) {
        Set<Long> seen = new HashSet<>();
        for (Club c : g.getAllClubs()) {
            if (c == null) {
                continue;
            }
            for (List<Match> list : java.util.List.of(nz(c.getProposedMatches()), nz(c.getScheduledMatches()),
                    nz(c.getPlayedMatches()))) {
                for (Match m : list) {
                    if (m != null && m.getGalaKind() != null && m.getMatchDateTime() != null
                            && ContractCalendar.seasonOf(m.getMatchDateTime().toLocalDate()) == season
                            && (hostId == null || hostId.equals(m.getHomeClubId()))) {
                        seen.add(m.getId());
                    }
                }
            }
        }
        return seen.size();
    }

    private static List<Match> nz(List<Match> l) {
        return l == null ? List.of() : l;
    }

    /**
     * May {@code host} hold {@code kind} at home on {@code date}? In the order of the form's lines: the kind in range,
     * the day, notice, the club's one a season, the league-wide cap, the purse (the balance must cover the cost).
     */
    public static Refusal check(SaveGame g, GameData data, Club host, LocalDate date, Kind kind, boolean hostAtHome) {
        return check(g, data, host, date, kind, hostAtHome, true);
    }

    /** {@code checkNotice} false: the AI's friendly is already fixed with its own notice ({@code MIN_NOTICE_DAYS}). */
    private static Refusal check(SaveGame g, GameData data, Club host, LocalDate date, Kind kind, boolean hostAtHome,
            boolean checkNotice) {
        GalaKinds galas = data.galas();
        Rules rules = galas.rules();
        if (rules == null || kind == null || date == null || host == null) {
            return Refusal.NOT_OFFERED;
        }
        if (!hostAtHome) {
            return Refusal.NOT_HOST;
        }
        if (galas.availableOn(date).stream().noneMatch(k -> k.id().equals(kind.id()))) {
            return Refusal.NOT_OFFERED;
        }
        if (!galas.dayFits(date)) {
            return Refusal.WRONG_DAY;
        }
        if (checkNotice && !galas.noticeEnough(g.getGameDate().toLocalDate(), date)) {
            return Refusal.SHORT_NOTICE;
        }
        int season = ContractCalendar.seasonOf(date);
        if (count(g, season, host.getId()) >= rules.perClubPerSeason()) {
            return Refusal.HAS_ONE;
        }
        if (count(g, season, null) >= rules.leagueWidePerSeason()) {
            return Refusal.LEAGUE_CAP;
        }
        if (BookMoney.balancePounds(host).compareTo(costPounds(kind)) < 0) {
            return Refusal.NO_MONEY;
        }
        return Refusal.NONE;
    }

    /** The kinds {@code host} may hold on {@code date} (every gate passed), in file order. */
    public static List<Kind> offered(SaveGame g, GameData data, Club host, LocalDate date) {
        List<Kind> out = new java.util.ArrayList<>();
        if (g == null || data == null || host == null || date == null) {
            return out;
        }
        for (Kind k : data.galas().availableOn(date)) {
            if (check(g, data, host, date, k, true) == Refusal.NONE) {
                out.add(k);
            }
        }
        return out;
    }

    /** Turns a just-written friendly offer into a gala: the occasion stamped and the kind kept. */
    public static void attach(Match match, Kind kind) {
        match.setOccasion(Occasions.GALA);
        match.setGalaKind(kind.id());
    }

    /**
     * The crowd factor of a gala match: {@code 1 + gateBonus} of its kind; 1.0 for every other match, with no data
     * lookup, so ordinary gates (and every seeded golden) are untouched.
     */
    public static double crowdFactor(Match match) {
        if (match == null || match.getGalaKind() == null) {
            return 1.0;
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        Kind kind = data == null ? null : data.galas().kind(match.getGalaKind());
        return kind == null ? 1.0 : 1.0 + kind.gateBonus();
    }

    /**
     * The AI's gala (D31): does {@code host}, about to fix a home friendly on {@code day}, hold it as a gala? The roll
     * is {@code rules.aiChance()} on {@code fork("gala:<club>:<day>")}; at a chance of 0 nothing is drawn at all, so a
     * game with no gala is as before. A success needs the same gates as the player's ({@link #check}).
     *
     * @return the kind, or null for an ordinary friendly
     */
    public static Kind aiRoll(SaveGame g, GameData data, RandomSource root, Club host, LocalDate day) {
        Rules rules = data.galas().rules();
        if (rules == null || rules.aiChance() <= 0 || host == null || host.getId() == null || day == null) {
            return null;
        }
        List<Kind> kinds = data.galas().availableOn(day);
        if (kinds.isEmpty()) {
            return null;
        }
        RandomSource r = root.fork("gala:" + host.getId() + ":" + day);
        if (r.nextDouble() >= rules.aiChance()) {
            return null;
        }
        Kind kind = kinds.get(r.nextInt(kinds.size()));
        return check(g, data, host, day, kind, true, false) == Refusal.NONE ? kind : null;
    }

    /**
     * A gala offer was accepted: the cost is booked once off the host's balance, in the matchday expenses of a
     * {@link Shortlists#ONE_OFF} record tagged {@link #TAG}. Does nothing for another match or one already booked.
     */
    public static void onAccepted(SaveGame g, GameData data, Match match) {
        if (match == null || match.getGalaKind() == null || match.getGalaCostShillings() != null) {
            return;
        }
        Kind kind = data.galas().kind(match.getGalaKind());
        Club host = g.getClubById(match.getHomeClubId());
        if (kind == null || host == null) {
            return;
        }
        match.setGalaCostShillings(kind.costShillings());
        if (kind.costShillings() > 0) {
            var e = Shortlists.pay(host, BookMoney.toBooks(host, costPounds(kind)), g.getGameDate(),
                    (x, v) -> x.setMatchdayExpenses(v));
            if (e != null) {
                e.setTag(TAG);
            }
        }
        Log.info(Log.ENGINE_SCHEDULING, "GalaArranger", "Gala " + match.getId() + " accepted: " + kind.id()
                + ", cost " + kind.costShillings() + "s");
    }

    /**
     * After a gala is played: what the bonus brought at the gate, in pounds, kept on the match
     * (gate x bonus / (1 + bonus)). Nothing for another match.
     */
    public static void afterMatch(GameData data, Match match) {
        if (match == null || match.getGalaKind() == null || match.getMatchRevenue() == null) {
            return;
        }
        Kind kind = data.galas().kind(match.getGalaKind());
        if (kind == null) {
            return;
        }
        BigDecimal bonus = BigDecimal.valueOf(kind.gateBonus());
        match.setGalaBonusTaken(match.getMatchRevenue().multiply(bonus)
                .divide(BigDecimal.ONE.add(bonus), 2, RoundingMode.HALF_UP));
    }

    /**
     * What the form shows: the forecast gate of a gala at {@code home} on {@code day}, and the bonus part of it (the
     * middle of the forecast with the gala less the middle without), so the secretary can weigh it against the cost.
     */
    public record Outlook(ExpectedGate gate, BigDecimal extra, BigDecimal cost) {
        /** Extra gate over cost: below 1 the day does not pay for itself. */
        public double worth() {
            return cost.signum() <= 0 ? 9.0 : extra.doubleValue() / cost.doubleValue();
        }
    }

    public static Outlook outlook(SaveGame g, Club home, LocalDate day, Kind kind) {
        ExpectedGate with = GateBook.forecastGala(g, home, day, kind);
        ExpectedGate without = GateBook.forecastFriendly(g, home, day);
        if (with == null || without == null) {
            return null;
        }
        BigDecimal two = BigDecimal.valueOf(2);
        BigDecimal midWith = with.getLow().add(with.getHigh()).divide(two, 2, RoundingMode.HALF_UP);
        BigDecimal midWithout = without.getLow().add(without.getHigh()).divide(two, 2, RoundingMode.HALF_UP);
        return new Outlook(with, midWith.subtract(midWithout).max(BigDecimal.ZERO), costPounds(kind));
    }

    /** Words for {@link Outlook#worth()}: the bundle key suffix 1..5 and its star count. */
    public static int starsOf(double worth) {
        return worth >= 2.0 ? 5 : worth >= 1.4 ? 4 : worth >= 1.0 ? 3 : worth >= 0.6 ? 2 : 1;
    }

    /** The line an AI club's invitation carries when its friendly is a gala ("" when it is not). */
    public static String offerLine(GameData data, Match match, Club from) {
        if (match == null || match.getGalaKind() == null) {
            return "";
        }
        Kind kind = data != null ? data.galas().kind(match.getGalaKind()) : null;
        return "\n" + FriendlyArranger.fill(com.rndmodgames.localization.LanguageModLoader.getValue("gala_offered_ai"),
                from.getName(), kind != null ? kind.name() : match.getGalaKind());
    }
}
