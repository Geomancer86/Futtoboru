package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.GroundBuilt;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.engine.season.Ageing;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.officials.Official;
import com.rndmodgames.futtoboru.engine.officials.OfficialsPool;
import com.rndmodgames.futtoboru.engine.temporal.Postponements;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-09 (WORLD_SETTINGS 4.6 and 5): hazards of the world's own state, Living History only (Sandbox when its
 * {@link #SANDBOX_KEY} tick is on; Historical never rolls). Once a month, on the 1st, each club (the player's and the AI's
 * alike) is drawn for each kind: chance {@code base x cause}, from {@code fork("hazards").fork(kind).fork(yyyymm)}
 * (and a fork per club). Two kinds:
 * <ul>
 * <li>{@link #CROWD}: cause = how far a recent gate rose over the ground's safe capacity (the best gate of the last 60
 * days; "ground condition" is not tracked, so ground age from {@code builtYear}/the built list scales it). Effect: dead
 * and injured spectators, a fine, the condemned part of the ground (capacity cut). Feeds {@code crowd-safety}.</li>
 * <li>{@link #CLUB}: cause = the club's debt level (BudgetManager; level 2 and 3). Effect: the club is taken over, its
 * debt written off (the club is never deleted: no place opens). Feeds {@code solvency}.</li>
 * </ul>
 * W-10 adds three more kinds, each with its own reader (a hazard whose cause measure the game does not track is not
 * rolled):
 * <ul>
 * <li>{@link #SCANDAL}: cause = the club's debt level (BudgetManager). Effect: a player banned by the FA, a points
 * deduction. Feeds {@code discipline} and {@code solvency}.</li>
 * <li>{@link #ACCIDENT}: cause = the club's own injury-days per 1 000 player-matches over the era baseline in its last
 * matches. Effect: a squad player dies (he leaves for good); the inquest follows. Feeds {@code injuries}.</li>
 * <li>{@link #RIOT}: cause = the biggest gate of a home derby (rivals, RIV-01) against the ground's capacity. Effect: a
 * fine and a closed end (the capacity is cut). Feeds {@code officiating-disputes} and {@code crowd-safety}.</li>
 * </ul>
 * W-10b adds the reader that was missing and three effects the doc names:
 * <ul>
 * <li>{@link #FRAUD}: cause = a club with money in the bank and a treasurer of weak judgement of character (the books
 * are his: his {@code StaffJudgement} mental, 3..23; no treasurer, no roll). Effect: a share of the balance goes
 * missing and the treasurer is sacked (he leaves the committee). Feeds {@code solvency}.</li>
 * <li>{@link #ACCIDENT} also puts off the club's next League or cup match within {@code postponeDays} (the League's
 * rearranging rule, why "bereavement"); {@link #RIOT} also marks the derby it came from as abandoned
 * ({@code abandonMinute}; the score stands, a placeholder rule); {@link #SCANDAL} also bans a referee for
 * {@code officialBanDays} ({@link SaveGame#getBannedOfficials}): he stands at no match inside his ban
 * ({@code MatchOfficials}). A kind without those numbers does none of them.</li>
 * </ul>
 * {@link #CLUB} folds the club (no takeover) when its debt is past {@code foldBalance} and it sits in a league: it leaves
 * the table at the next re-election, which opens its place ({@link #takeFolds}); the player's club is only ever taken over.
 * The news goes to the secretary on the day, the follow-up (inquest or campaign, a letter) {@code followUpDays} later.
 * Each hazard is a line of {@link SaveGame#getHazardLog()} (optional), and raises the pressure word it feeds
 * ({@link #bump}) for {@code windowMonths}, so W-05's meetings can respond. Numbers are placeholders (D30), read from
 * {@code era/livinghistory.json} under {@code hazards}.
 */
public final class Hazards {

    public static final String CROWD = "crowd-collapse";
    public static final String CLUB = "club-collapse";
    public static final String SCANDAL = "bribery-scandal";
    public static final String ACCIDENT = "fatal-accident";
    public static final String RIOT = "pitch-riot";
    public static final String FRAUD = "official-fraud";
    /** the rolled kinds */
    public static final List<String> KINDS = List.of(CROWD, CLUB, SCANDAL, ACCIDENT, RIOT, FRAUD);

    /** world key: "true" turns hazards on in a Sandbox career (its hazards tick) */
    public static final String SANDBOX_KEY = "sandboxHazards";

    private static final String TITLE = "_title";
    private static final String TEXT = "_text";

    public static final String MSG_NEWS = "HAZARD_NEWS";
    public static final String MSG_FOLLOW_UP = "HAZARD_FOLLOW_UP";

    /** One kind's numbers. */
    public record Kind(String id, String pressure, Map<String, Double> n) {
        double num(String key, double dflt) {
            Double v = n.get(key);
            return v == null ? dflt : v;
        }

        /** true when this kind feeds the pressure word (a kind may feed several, comma separated) */
        boolean feeds(String word) {
            if (pressure == null || word == null) {
                return false;
            }
            for (String p : pressure.split(",")) {
                if (word.equals(p.trim())) {
                    return true;
                }
            }
            return false;
        }
    }

    private static volatile Map<String, Kind> shipped;

    private Hazards() {
    }

    // ------------------------------------------------------------------------------------------------ data

    public static Map<String, Kind> data() {
        Map<String, Kind> d = shipped;
        if (d == null) {
            d = parse(read());
            shipped = d;
        }
        return d;
    }

    static Map<String, Kind> parse(String json) {
        Map<String, Kind> out = new LinkedHashMap<>();
        if (json == null) {
            return out;
        }
        JsonValue h = new JsonReader().parse(json).get("hazards");
        if (h == null) {
            return out;
        }
        for (JsonValue k = h.child; k != null; k = k.next) {
            Map<String, Double> n = new LinkedHashMap<>();
            String pressure = null;
            for (JsonValue v = k.child; v != null; v = v.next) {
                if (v.isNumber()) {
                    n.put(v.name(), v.asDouble());
                } else if ("pressure".equals(v.name())) {
                    pressure = v.asString();
                }
            }
            out.put(k.name(), new Kind(k.name(), pressure, n));
        }
        return out;
    }

    private static String read() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = Hazards.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(LivingHistoryData.CONSTANTS)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /** True when this game rolls hazards: Living History, or Sandbox with its hazards tick on. */
    public static boolean active(SaveGame game) {
        WorldMode mode = WorldOptions.worldMode(game);
        return mode == WorldMode.LIVING_HISTORY
                || mode == WorldMode.SANDBOX && "true".equals(game.getWorld().get(SANDBOX_KEY));
    }

    // ------------------------------------------------------------------------------------------------ causes

    /** The crowd cause of a club's ground (0 = none, 1 = a full gate at the limit, more over it), scaled by ground age. */
    public static double crowdCause(Club club, LocalDate today, Kind k) {
        Stadium s = club.getStadium();
        if (s == null || s.getCapacity() == null || s.getCapacity() <= 0 || club.getPlayedMatches() == null) {
            return 0;
        }
        double best = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                    || m.getAttendance() == null || !club.getId().equals(m.getHomeClubId())) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(today) || d.isBefore(today.minusDays((long) k.num("gateDays", 60)))) {
                continue;
            }
            best = Math.max(best, (double) m.getAttendance() / s.getCapacity());
        }
        double from = k.num("fullFrom", 0.8);
        double over = Math.min(2.0, Math.max(0, (best - from) / (1 - from)));
        if (over <= 0) {
            return 0;
        }
        double ageYears = Math.max(1, k.num("ageYears", 40));
        return over * (1 + Math.min(groundAge(s, today), ageYears) / ageYears);
    }

    private static int groundAge(Stadium s, LocalDate today) {
        Integer built = s.getBuiltYear();
        if (built == null && s.getBuilt() != null) {
            for (GroundBuilt g : s.getBuilt()) {
                built = built == null ? g.getYear() : Math.min(built, g.getYear());
            }
        }
        return built == null ? 0 : Math.max(0, today.getYear() - built);
    }

    /** The club cause: 0 below {@code minDebtLevel}, then 1 at that level and 2 at the next (BudgetManager.debtLevel). */
    public static double clubCause(Club club, Kind k) {
        int level = BudgetManager.debtLevel(club);
        int min = (int) k.num("minDebtLevel", 2);
        return level < min ? 0 : level - min + 1;
    }

    /** W-10 scandal cause: the club's debt level, 0 below {@code minDebtLevel} (default 1: in overdraft). */
    public static double scandalCause(Club club, Kind k) {
        int level = BudgetManager.debtLevel(club);
        int min = (int) k.num("minDebtLevel", 1);
        return level < min ? 0 : level - min + 1;
    }

    /**
     * W-10 accident cause: the club's own injury-days per 1 000 player-matches over the last {@code injuryDays} days,
     * as a multiple of the era baseline; 0 under {@code minMatches} matches or under {@code minRatio} times it.
     */
    public static double accidentCause(Club club, LocalDate today, Kind k) {
        if (club.getPlayedMatches() == null || club.getId() == null) {
            return 0;
        }
        int matches = 0;
        long days = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(today) || d.isBefore(today.minusDays((long) k.num("injuryDays", 90)))) {
                continue;
            }
            matches++;
            days += daysOut(club.getId().equals(m.getHomeClubId()) ? m.getHomeInjuries() : m.getAwayInjuries());
        }
        if (matches < k.num("minMatches", 4)) {
            return 0;
        }
        double base = Math.max(1, k.num("baseline", PressureLedger.BASE_INJURY_DAYS_PER_1000));
        double ratio = days * 1000.0 / (matches * 11.0) / base;
        return ratio < k.num("minRatio", 1.0) ? 0 : Math.min(k.num("maxCause", 10), ratio);
    }

    private static long daysOut(List<MatchInjury> list) {
        long d = 0;
        if (list != null) {
            for (MatchInjury i : list) {
                if (i != null && i.getDaysOut() != null) {
                    d += i.getDaysOut();
                }
            }
        }
        return d;
    }

    /**
     * W-10 riot cause: the biggest gate of a home derby in the last {@code gateDays} days over the ground's capacity,
     * from {@code fullFrom} (as {@link #crowdCause}, without the ground's age); 0 when the club played no home derby.
     */
    public static double riotCause(SaveGame game, Club club, LocalDate today, Kind k) {
        Stadium s = club.getStadium();
        if (s == null || s.getCapacity() == null || s.getCapacity() <= 0) {
            return 0;
        }
        Match m = riotMatch(game, club, today, k);
        double best = m == null ? 0 : (double) m.getAttendance() / s.getCapacity();
        double from = k.num("fullFrom", 0.8);
        return Math.min(2.0, Math.max(0, (best - from) / (1 - from)));
    }

    /** W-10b: the home derby of the window with the biggest gate (null: none); the match a riot comes from. */
    static Match riotMatch(SaveGame game, Club club, LocalDate today, Kind k) {
        Stadium s = club.getStadium();
        if (s == null || s.getCapacity() == null || s.getCapacity() <= 0 || club.getPlayedMatches() == null
                || club.getId() == null) {
            return null;
        }
        Match found = null;
        double best = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                    || m.getAttendance() == null || !club.getId().equals(m.getHomeClubId())
                    || !Derbies.isDerby(game, m)) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(today) || d.isBefore(today.minusDays((long) k.num("gateDays", 60)))) {
                continue;
            }
            double fill = (double) m.getAttendance() / s.getCapacity();
            if (found == null || fill > best) {
                found = m;
                best = fill;
            }
        }
        return found;
    }

    /**
     * W-10b fraud cause: 0 without a treasurer who has a judgement, or with no money in the club's books; else how weak
     * his judgement of character is (0 at the top of the 3..23 scale, 1 at the bottom) times the money, as a share of
     * {@code moneyFrom} (at most 2).
     */
    public static double fraudCause(Club club, Kind k) {
        CommitteeMember t = treasurer(club);
        if (t == null || balance(club).signum() <= 0) {
            return 0;
        }
        double weak = (double) (StaffJudgement.MAX - t.getJudgement().getMental())
                / (StaffJudgement.MAX - StaffJudgement.MIN);
        double money = Math.min(2.0, com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).doubleValue() / Math.max(1, k.num("moneyFrom", 100)));
        return Math.max(0, weak) * money;
    }

    private static CommitteeMember treasurer(Club club) {
        if (club.getCommittee() == null) {
            return null;
        }
        for (CommitteeMember m : club.getCommittee().getMembers()) {
            if (m != null && CommitteeMember.TREASURER.equals(m.getRole()) && m.getJudgement() != null) {
                return m;
            }
        }
        return null;
    }

    /** The monthly chance of a club's hazard: {@code base x cause}, at most 1. */
    public static double chance(Kind k, double cause) {
        return Math.min(1.0, k.num("base", 0) * cause);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The daily hook: on the 1st, the month's draw for every club and kind; every day, the follow-ups that are due.
     *
     * @return the log keys of the hazards that fired today
     */
    public static List<String> daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages) {
        return daily(game, today, root, messages, data());
    }

    static List<String> daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages,
            Map<String, Kind> data) {
        List<String> fired = new ArrayList<>();
        if (game == null || today == null || root == null || !active(game)) {
            return fired;
        }
        if (today.getDayOfMonth() == 1) {
            List<Club> clubs = new ArrayList<>(ContractManager.uniqueClubs(game));
            clubs.sort(Comparator.comparing(Club::getId, Comparator.nullsFirst(Comparator.naturalOrder())));
            String ym = String.format(Locale.ROOT, "%04d%02d", today.getYear(), today.getMonthValue());
            for (String id : KINDS) {
                Kind k = data.get(id);
                if (k == null) {
                    continue;
                }
                RandomSource stream = root.fork("hazards").fork(id).fork(ym);
                for (Club club : clubs) {
                    if (club.getId() == null) {
                        continue;
                    }
                    double cause = cause(game, club, today, k);
                    RandomSource draw = stream.fork("club" + club.getId());
                    if (cause > 0 && draw.nextDouble() < chance(k, cause)) {
                        fired.add(strike(game, club, k, cause, today, draw, messages));
                    }
                }
            }
        }
        followUps(game, today, messages, data);
        return fired;
    }

    private static double cause(SaveGame game, Club club, LocalDate today, Kind k) {
        return switch (k.id()) {
            case CROWD -> crowdCause(club, today, k);
            case CLUB -> clubCause(club, k);
            case SCANDAL -> scandalCause(club, k);
            case ACCIDENT -> accidentCause(club, today, k);
            case RIOT -> riotCause(game, club, today, k);
            case FRAUD -> fraudCause(club, k);
            default -> 0;
        };
    }

    private static String strike(SaveGame game, Club club, Kind k, double cause, LocalDate today, RandomSource rng,
            MessageManager messages) {
        StringBuilder v = new StringBuilder("cause=").append(String.format(Locale.ROOT, "%.2f", cause));
        switch (k.id()) {
        case CROWD -> {
            int dead = 1 + rng.nextInt((int) Math.max(1, k.num("deadMax", 6)));
            int injured = dead * (2 + rng.nextInt((int) Math.max(1, k.num("injuredPerDead", 8))));
            Stadium s = club.getStadium();
            s.setCapacity((int) Math.round(s.getCapacity() * (1 - k.num("lossShare", 0.2))));
            fine(club, today, BigDecimal.valueOf(k.num("fine", 50)));
            v.append(";dead=").append(dead).append(";injured=").append(injured);
        }
        case CLUB -> {
            if (folds(game, club, k)) {
                v.append(";fold=pending");
            } else {
                // FIX-ECOSEASON (D31): the books start again at nothing, the write-off booked like any other move
                BigDecimal was = balance(club);
                if (was.signum() < 0) {
                    com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receiveBooks(club, was.negate(),
                            today.atStartOfDay(), "hazard");
                } else {
                    com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pay(club, was, today.atStartOfDay(),
                            com.rndmodgames.futtoboru.data.ClubExpenses::setOtherExpenses);
                }
                club.setClubBalance(BigDecimal.ZERO);
            }
        }
        case SCANDAL -> {
            int off = (int) k.num("pointsOff", 2);
            club.setPoints(Math.max(0, club.getPoints() - off));
            Player banned = pick(club, rng);
            if (banned != null) {
                banned.setFaBanUntil(today.plusDays((long) k.num("banDays", 90)).atStartOfDay());
                v.append(";who=").append(who(banned));
            }
            Official ref = banReferee(game, club, k, today, rng);
            if (ref != null) {
                v.append(";official=").append(ref.name().replaceAll("[;=]", " "));
            }
            v.append(";points=").append(off);
        }
        case ACCIDENT -> {
            Player lost = pick(club, rng);
            if (lost != null) {
                v.append(";who=").append(who(lost));
                Ageing.leaveForGood(game, club, lost, CommitteeManager.seasonOf(game, today.atStartOfDay()));
            }
            LocalDate moved = postponeNext(game, club, today, k);
            if (moved != null) {
                v.append(";postponed=").append(moved);
            }
        }
        case RIOT -> {
            Stadium s = club.getStadium();
            s.setCapacity((int) Math.round(s.getCapacity() * (1 - k.num("lossShare", 0.1))));
            fine(club, today, BigDecimal.valueOf(k.num("fine", 30)));
            Match derby = k.num("abandonMinute", 0) > 0 ? riotMatch(game, club, today, k) : null;
            if (derby != null) {
                int last = 0;
                for (Integer g : derby.getHomeGoalMinutes()) {
                    last = Math.max(last, g == null ? 0 : g);
                }
                for (Integer g : derby.getAwayGoalMinutes()) {
                    last = Math.max(last, g == null ? 0 : g);
                }
                derby.setAbandonedAtMinute(Math.min(90, Math.max((int) k.num("abandonMinute", 60), last)));
                v.append(";abandoned=").append(derby.getMatchDateTime().toLocalDate());
            }
        }
        case FRAUD -> {
            CommitteeMember t = treasurer(club);
            BigDecimal lost = balance(club).multiply(BigDecimal.valueOf(k.num("lossShare", 0.4)))
                    .setScale(0, java.math.RoundingMode.HALF_UP);
            com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pay(club, lost, today.atStartOfDay(),
                    com.rndmodgames.futtoboru.data.ClubExpenses::setOtherExpenses); // FIX-ECOSEASON: booked (D31)
            if (t != null) {
                v.append(";who=").append(t.getFullName().replaceAll("[;=]", " "));
                if (club.getCommittee().getMembers().size() > 1) {
                    club.getCommittee().getMembers().remove(t);
                }
            }
            v.append(";lost=").append(com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, lost).replaceAll("[;=]", " "));
        }
        default -> {
        }
        }
        LocalDate follow = today.plusDays((long) k.num("followUpDays", 30));
        v.append(";follow=").append(follow);
        String key = today + " " + k.id() + " " + club.getId();
        game.getHazardLog().put(key, v.toString());
        if (messages != null && game.getCurrentClub() != null) {
            messages.deliverMessage(message(MSG_NEWS, k, club, today, fields(v.toString()), false));
        }
        return key;
    }

    /** FIX-ECOSEASON (D31): a fine in engine pounds, booked in the club's own money with its record. */
    private static void fine(Club club, LocalDate today, BigDecimal pounds) {
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pay(club,
                com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pounds), today.atStartOfDay(),
                com.rndmodgames.futtoboru.data.ClubExpenses::setOtherExpenses);
    }

    /** W-10b: bans a referee of the pool for {@code officialBanDays}; null when the kind sets none or all are banned. */
    private static Official banReferee(SaveGame game, Club club, Kind k, LocalDate today, RandomSource rng) {
        int days = (int) k.num("officialBanDays", 0);
        if (days <= 0) {
            return null;
        }
        List<Official> free = new ArrayList<>();
        for (Official o : OfficialsPool.forClub(club).referees()) { // ARG-PLAY-5: the club's country's referees
            String until = game.getBannedOfficials().get(o.id());
            if (until == null || LocalDate.parse(until).isBefore(today)) {
                free.add(o);
            }
        }
        if (free.size() < 2) {
            return null; // a match always has a referee
        }
        Official o = free.get(rng.nextInt(free.size()));
        game.getBannedOfficials().put(o.id(), today.plusDays(days).toString());
        return o;
    }

    /** W-10b: puts off the club's next League or cup match within {@code postponeDays}; the new day, or null. */
    private static LocalDate postponeNext(SaveGame game, Club club, LocalDate today, Kind k) {
        int days = (int) k.num("postponeDays", 0);
        if (days <= 0 || club.getScheduledMatches() == null) {
            return null;
        }
        Match next = null;
        for (Match m : club.getScheduledMatches()) {
            if (m == null || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                    || m.getMatchType() == null || m.getMatchType() == Match.FRIENDLY_MATCH) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(today) && !d.isAfter(today.plusDays(days))
                    && (next == null || m.getMatchDateTime().isBefore(next.getMatchDateTime()))) {
                next = m;
            }
        }
        return next == null ? null : Postponements.postponeFor(game, next, today, "bereavement");
    }

    /** a squad player drawn by id order (null for an empty squad) */
    private static Player pick(Club club, RandomSource rng) {
        List<Player> squad = new ArrayList<>();
        if (club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && ContractManager.idOf(p) != null) {
                    squad.add(p);
                }
            }
        }
        if (squad.isEmpty()) {
            return null;
        }
        squad.sort(Comparator.comparing(ContractManager::idOf));
        return squad.get(rng.nextInt(squad.size()));
    }

    private static String who(Player p) {
        String n = ((p.getPerson().getName() == null ? "" : p.getPerson().getName()) + " "
                + (p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname())).trim();
        return n.replaceAll("[;=]", " ");
    }

    // ------------------------------------------------------------------------------------------------ the fold

    /**
     * True when the club folds instead of being taken over: it sits in a league, is not the player's club, and its
     * balance is below {@code -foldBalance} (the deeper threshold; absent: always taken over).
     */
    static boolean folds(SaveGame game, Club club, Kind k) {
        double depth = k.num("foldBalance", 0);
        if (depth <= 0 || game == null || club.getId() == null
                || game.getCurrentClub() != null && club.getId().equals(game.getCurrentClub().getId())
                || Leagues.of(game, club) == null) {
            return false;
        }
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).compareTo(BigDecimal.valueOf(-depth)) < 0;
    }

    /** True when the club folded (a hazard of the log marks it); a folded club does not apply for a place. */
    public static boolean folded(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return false;
        }
        for (Map.Entry<String, String> e : game.getHazardLog().entrySet()) {
            if (e.getKey().endsWith(" " + CLUB + " " + club.getId()) && e.getValue().contains("fold=")) {
                return true;
            }
        }
        return false;
    }

    /**
     * The re-election of {@code league} calls this: the clubs of the league that folded leave its table now (their
     * place is voted on). Each is taken once ({@code fold=pending} becomes {@code fold=done}).
     */
    public static List<Club> takeFolds(SaveGame game, League league) {
        List<Club> out = new ArrayList<>();
        if (game == null || league == null) {
            return out;
        }
        for (Map.Entry<String, String> e : new ArrayList<>(game.getHazardLog().entrySet())) {
            String[] key = e.getKey().split(" ");
            if (key.length < 3 || !CLUB.equals(key[1]) || !e.getValue().contains("fold=pending")) {
                continue;
            }
            Club club = game.getClubById(Long.valueOf(key[2]));
            if (club != null && Leagues.lists(league, club)) {
                Leagues.leave(league, club);
                game.getHazardLog().put(e.getKey(), e.getValue().replace("fold=pending", "fold=done"));
                out.add(club);
            }
        }
        return out;
    }

    private static BigDecimal balance(Club club) {
        return club.getClubBalance() == null ? BigDecimal.ZERO : club.getClubBalance();
    }

    private static void followUps(SaveGame game, LocalDate today, MessageManager messages, Map<String, Kind> data) {
        for (Map.Entry<String, String> e : new ArrayList<>(game.getHazardLog().entrySet())) {
            Map<String, String> f = fields(e.getValue());
            if (!today.toString().equals(f.get("follow"))) {
                continue;
            }
            String[] key = e.getKey().split(" ");
            Kind k = data.get(key[1]);
            Club club = game.getClubById(Long.valueOf(key[2]));
            game.getHazardLog().put(e.getKey(), e.getValue().replace("follow=" + today, "follow=done"));
            if (k != null && club != null && messages != null && game.getCurrentClub() != null) {
                messages.deliverMessage(message(MSG_FOLLOW_UP, k, club, LocalDate.parse(key[0]), f, true));
            }
        }
    }

    /** NAC67-05: the ground's own name ({9} of the hazard texts); "the <club> ground" only when the data names none */
    static String groundOf(Club club) {
        com.rndmodgames.futtoboru.data.Stadium s = club.getStadium();
        return s != null && s.getName() != null && !s.getName().isEmpty() ? s.getName()
                : LanguageModLoader.format("msg_postponed_ground_of", club.getName());
    }

    private static Message message(String type, Kind k, Club club, LocalDate when, Map<String, String> f,
            boolean followUp) {
        String what = followUp ? "followup" : "news";
        // W-10b: a kind with a second effect has its own wording (fold, postponed, abandoned, official)
        String extra = f.containsKey("fold") ? "_fold" : followUp ? "" : f.containsKey("postponed") ? "_postponed"
                : f.containsKey("abandoned") ? "_abandoned" : f.containsKey("official") ? "_official" : "";
        String stem = "hazard_" + k.id().replace('-', '_') + extra + "_" + what;
        String other = f.containsKey("postponed") ? f.get("postponed") : f.get("abandoned");
        Object[] args = { club.getName(), f.getOrDefault("dead", "0"), f.getOrDefault("injured", "0"),
                GameFormat.mediumDate(when), f.getOrDefault("who", ""), f.getOrDefault("points", "0"),
                f.getOrDefault("official", ""), other == null ? "" : GameFormat.mediumDate(LocalDate.parse(other)),
                f.getOrDefault("lost", ""), groundOf(club) };
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format(stem + TITLE, args));
        m.setPlainTextMessage(LanguageModLoader.format(stem + TEXT, args));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    static Map<String, String> fields(String value) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String p : value.split(";")) {
            int i = p.indexOf('=');
            if (i > 0) {
                out.put(p.substring(0, i), p.substring(i + 1));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ pressure

    /**
     * The rise a pressure word has from hazards that fired in {@code [from, to]} and within the kind's
     * {@code windowMonths} of {@code to} (0 for a word no hazard feeds; Historical has no log).
     */
    public static double bump(SaveGame game, String word, LocalDate from, LocalDate to) {
        return bump(game, word, from, to, data());
    }

    static double bump(SaveGame game, String word, LocalDate from, LocalDate to, Map<String, Kind> data) {
        if (game == null || word == null || game.getHazardLog().isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (String key : game.getHazardLog().keySet()) {
            String[] p = key.split(" ");
            Kind k = p.length < 3 ? null : data.get(p[1]);
            if (k == null || !k.feeds(word)) {
                continue;
            }
            LocalDate d = LocalDate.parse(p[0]);
            if (!d.isBefore(from) && !d.isAfter(to) && !d.isBefore(to.minusMonths((long) k.num("windowMonths", 12)))) {
                sum += k.num("bump", 0.15);
            }
        }
        return sum;
    }
}
