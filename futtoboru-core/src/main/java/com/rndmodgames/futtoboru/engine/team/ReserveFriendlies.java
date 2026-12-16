package com.rndmodgames.futtoboru.engine.team;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.ReserveFriendly;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * XI2-FR (D28 A, D60 P5): friendlies of the second eleven. On a free Saturday or a Tuesday to Thursday a club arranges
 * a match for its reserves against another club's second eleven or a local works or junior side, at home or away. The
 * rules are the same for the player and the AI clubs (D31): {@link #arrange} checks one arrangement, the player's
 * screen and {@link #arrangeAi} both call it.
 * <ul>
 *   <li><b>No clash:</b> never on a day the club has a first-team match (scheduled, proposed or already played), and
 *       the second eleven is picked from the men outside the next first eleven ({@link SecondEleven#pick}); a match
 *       that a later fixture or the reserve competition crowds out is called off, with the reason kept.</li>
 *   <li><b>Money (placeholders, D30):</b> the host takes a small gate and pays the pitch and umpire, the visitors pay
 *       their travel; a local side draws less. The men who play keep their match fitness, take the second eleven's lift
 *       of spirits and each get a mark in words and stars on the result ({@link SecondEleven#lastMark}).</li>
 *   <li>The result is the instant result (no ECS); the other club agrees when it is free the same day.</li>
 * </ul>
 * Numbers: group {@code reserve-friendly} of {@code gamedata/core/travel/tuning.json}, over the defaults below.
 */
public final class ReserveFriendlies {

    /** the group of the tuning numbers */
    static final String GROUP = "reserve-friendly";
    /** how long a played or called-off entry stays in the club's list (days) */
    static final int KEEP_DAYS = 21;

    /** The code defaults (the shipped file holds the same values). */
    public static final Map<String, Double> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put("notice-days", 2.0);
        DEFAULTS.put("horizon-days", 28.0);
        DEFAULTS.put("max-open", 2.0);
        DEFAULTS.put("gate-mul", 1.5);
        DEFAULTS.put("local-gate-mul", 0.75);
        DEFAULTS.put("host-cost", 0.5);
        DEFAULTS.put("travel-mul", 1.5);
        DEFAULTS.put("ai-chance", 0.3);
        DEFAULTS.put("ai-local-share", 0.4);
        DEFAULTS.put("ai-horizon-days", 12.0);
    }

    /** Why an arrangement is refused, with its bundle key. */
    public enum Reason {
        NONE("reserve_friendly_ok"), NO_DATE("reserve_friendly_no_date"), TOO_SOON("reserve_friendly_too_soon"),
        TOO_FAR("reserve_friendly_too_far"), OUT_OF_SEASON("reserve_friendly_out_of_season"),
        WRONG_DAY("reserve_friendly_wrong_day"), FIRST_TEAM("reserve_friendly_first_team"),
        COMPETITION("reserve_friendly_competition"), BUSY("reserve_friendly_busy"),
        TOO_MANY("reserve_friendly_too_many"), TOO_FEW("reserve_friendly_too_few"),
        NO_OPPONENT("reserve_friendly_no_opponent"), THEIR_BUSY("reserve_friendly_their_busy");

        private final String key;

        Reason(String key) {
            this.key = key;
        }

        /** the bundle key of the reason */
        public String key() {
            return key;
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Double> cached = DEFAULTS;

    private ReserveFriendlies() {
    }

    /** The number {@code key}: the game data's over the code default. */
    public static synchronized double rule(String key) {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return DEFAULTS.get(key);
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Double> m = new HashMap<>(DEFAULTS);
            for (DataRecord r : data.records("travel_tuning", null)) {
                if (GROUP.equals(r.str("group", null)) && r.decimal("value") != null && r.str("key", null) != null) {
                    m.put(r.str("key"), r.decimal("value").doubleValue());
                }
            }
            cached = m;
            cachedFor = GameData.keyOf(data);
        }
        return cached.get(key);
    }

    /** Saturdays and Tuesday to Thursday (midweek) are days for a second-eleven friendly. */
    public static boolean playableDay(LocalDate day) {
        if (day == null) {
            return false;
        }
        DayOfWeek d = day.getDayOfWeek();
        return d == DayOfWeek.SATURDAY || d == DayOfWeek.TUESDAY || d == DayOfWeek.WEDNESDAY
                || d == DayOfWeek.THURSDAY;
    }

    /** The club's arranged (still open) friendly on {@code day}, or null. */
    public static ReserveFriendly openOn(Club club, LocalDate day) {
        if (club == null || day == null) {
            return null;
        }
        for (ReserveFriendly f : club.getReserveFriendlies()) {
            if (f != null && f.isOpen() && f.getDate() != null && f.getDate().toLocalDate().equals(day)) {
                return f;
            }
        }
        return null;
    }

    /** The club's open friendlies, soonest first. */
    public static List<ReserveFriendly> open(Club club) {
        List<ReserveFriendly> out = new ArrayList<>();
        for (ReserveFriendly f : club.getReserveFriendlies()) {
            if (f != null && f.isOpen()) {
                out.add(f);
            }
        }
        out.sort(Comparator.comparing(ReserveFriendly::getDate));
        return out;
    }

    /** True when the club has a first-team match (scheduled, proposed or played) on {@code day}. */
    public static boolean firstTeamBusy(Club club, LocalDate day) {
        if (FriendlyArranger.hasMatchOn(club, day, null)) {
            return true;
        }
        for (Match m : club.getProposedMatches()) {
            if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                return true;
            }
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                return true;
            }
        }
        return false;
    }

    /** True when the club's second eleven plays the reserve competition on this Saturday. */
    static boolean inCompetition(SaveGame game, Club club, LocalDate day) {
        if (club.getDataId() == null || day.getDayOfWeek() != DayOfWeek.SATURDAY) {
            return false;
        }
        String key = club.getDataId() + ReserveCompetitions.RESERVES;
        for (ReserveCompetitions.Fixture f : ReserveCompetitions.fixturesOn(game, day)) {
            if (key.equals(f.home()) || key.equals(f.away())) {
                return true;
            }
        }
        return false;
    }

    /** The men a second eleven can field beside the first eleven. */
    static int spareMen(Club club) {
        return TeamSheets.available(club).size() - TeamSheets.peek(club).selectedCount();
    }

    /** Whether {@code club} itself is free to arrange a friendly on {@code day} (the opponent is not looked at). */
    public static Reason checkClub(SaveGame game, Club club, LocalDate day, LocalDate today, boolean needNotice) {
        if (day == null || today == null) {
            return Reason.NO_DATE;
        }
        if (needNotice && day.isBefore(today.plusDays(Math.round(rule("notice-days"))))) {
            return Reason.TOO_SOON;
        }
        if (day.isAfter(today.plusDays(Math.round(rule("horizon-days"))))) {
            return Reason.TOO_FAR;
        }
        if (!SecondEleven.inSeason(day)) {
            return Reason.OUT_OF_SEASON;
        }
        if (!playableDay(day)) {
            return Reason.WRONG_DAY;
        }
        if (club.hasTrialMatchOn(day)) {
            return Reason.BUSY; // TS-02b: the trial match is booked that evening
        }
        if (firstTeamBusy(club, day)) {
            return Reason.FIRST_TEAM;
        }
        if (inCompetition(game, club, day)) {
            return Reason.COMPETITION;
        }
        if (openOn(club, day) != null) {
            return Reason.BUSY;
        }
        if (open(club).size() >= Math.round(rule("max-open"))) {
            return Reason.TOO_MANY;
        }
        if (spareMen(club) < SecondEleven.MIN_MEN) {
            return Reason.TOO_FEW;
        }
        return Reason.NONE;
    }

    /**
     * {@link Reason#NONE} when {@code club} may arrange a friendly on {@code day} against {@code opponent} (null: a
     * local side).
     */
    public static Reason check(SaveGame game, Club club, Club opponent, LocalDate day, LocalDate today) {
        Reason own = checkClub(game, club, day, today, true);
        if (own != Reason.NONE) {
            return own;
        }
        if (opponent == null) {
            return Reason.NONE;
        }
        if (opponent.getId() == null || opponent.getId().equals(club.getId())
                || !ContractManager.uniqueClubs(game).contains(opponent)
                || !com.rndmodgames.futtoboru.engine.temporal.FriendlyReach.withinReach(club, opponent)) {
            return Reason.NO_OPPONENT; // FIX-ARG-MATCHDAY: a second eleven does not cross the ocean either
        }
        return checkClub(game, opponent, day, today, false) == Reason.NONE ? Reason.NONE : Reason.THEIR_BUSY;
    }

    /** The town side's name for local side number {@code n} (0..4): "Preston Works". */
    public static String localSideName(Club club, int n) {
        String[] names = SecondEleven.LOCAL_NAMES;
        return LanguageModLoader.format(names[Math.floorMod(n, names.length)], SecondEleven.townOf(club));
    }

    /**
     * Arranges a friendly of {@code club}'s second eleven on {@code day}: against {@code opponent}, or (null) the
     * local side number {@code localSide}; {@code home} when {@code club} hosts. Both clubs get an entry.
     *
     * @return {@link Reason#NONE} when arranged, else why not (nothing changes)
     */
    public static Reason arrange(SaveGame game, Club club, Club opponent, int localSide, boolean home, LocalDate day,
            LocalDate today) {
        Reason why = check(game, club, opponent, day, today);
        if (why != Reason.NONE) {
            return why;
        }
        if (opponent == null) {
            club.getReserveFriendlies()
                    .add(new ReserveFriendly(day.atTime(15, 0), null, localSideName(club, localSide), home));
        } else {
            club.getReserveFriendlies().add(new ReserveFriendly(day.atTime(15, 0), opponent.getId(), null, home));
            opponent.getReserveFriendlies().add(new ReserveFriendly(day.atTime(15, 0), club.getId(), null, !home));
        }
        return Reason.NONE;
    }

    /** The other club's entry for the same match, or null. */
    static ReserveFriendly mirrorOf(SaveGame game, Club club, ReserveFriendly f) {
        Club other = f.getOpponentId() != null ? game.getClubById(f.getOpponentId()) : null;
        if (other == null) {
            return null;
        }
        for (ReserveFriendly g : other.getReserveFriendlies()) {
            if (g != null && g.isOpen() && g.getDate() != null && g.getDate().equals(f.getDate())
                    && club.getId().equals(g.getOpponentId())) {
                return g;
            }
        }
        return null;
    }

    /** The secretary cancels an arranged friendly: it is dropped from both clubs. */
    public static void cancel(SaveGame game, Club club, ReserveFriendly f) {
        ReserveFriendly mirror = mirrorOf(game, club, f);
        club.getReserveFriendlies().remove(f);
        if (mirror != null) {
            Club other = game.getClubById(f.getOpponentId());
            other.getReserveFriendlies().remove(mirror);
        }
    }

    // ------------------------------------------------------------------------------------------------ the UI's lists

    /** The days from now on {@code club} could arrange a friendly (with any opponent), soonest first. */
    public static List<LocalDate> freeDays(SaveGame game, Club club, LocalDate today) {
        List<LocalDate> out = new ArrayList<>();
        int horizon = (int) Math.round(rule("horizon-days"));
        for (int i = 0; i <= horizon; i++) {
            LocalDate d = today.plusDays(i);
            if (check(game, club, null, d, today) == Reason.NONE) {
                out.add(d);
            }
        }
        return out;
    }

    /** The League clubs that would take the friendly on {@code day}, by name. */
    public static List<Club> willingOpponents(SaveGame game, Club club, LocalDate day, LocalDate today) {
        List<Club> out = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && check(game, club, c, day, today) == Reason.NONE) {
                out.add(c);
            }
        }
        out.sort(Comparator.comparing(c -> c.getName() != null ? c.getName() : ""));
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /**
     * D31: Mondays of the playing season each AI club may arrange one second-eleven friendly in the next days, by the
     * same {@link #check}: against another AI club's second eleven or a local side of its town. The player's club is
     * never arranged for (his own screen does that).
     *
     * @return the friendlies arranged (one per club asked, counted once per match)
     */
    public static int arrangeAi(SaveGame game, LocalDate today, RandomSource root) {
        if (game == null || root == null || today.getDayOfWeek() != DayOfWeek.MONDAY || !SecondEleven.inSeason(today)) {
            return 0;
        }
        Club mine = game.getCurrentClub();
        int made = 0;
        int horizon = (int) Math.round(rule("ai-horizon-days"));
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == mine || club.getId() == null) {
                continue;
            }
            RandomSource r = root.fork("reserve:friendly:ai:" + today + ":" + club.getId());
            if (r.nextDouble() >= rule("ai-chance")) {
                continue;
            }
            int start = r.nextInt(Math.max(1, horizon));
            for (int i = 0; i < horizon; i++) {
                LocalDate d = today.plusDays(2 + (start + i) % horizon);
                if (check(game, club, null, d, today) != Reason.NONE) {
                    continue;
                }
                boolean local = r.nextDouble() < rule("ai-local-share");
                Club opp = null;
                if (!local) {
                    List<Club> willing = new ArrayList<>();
                    for (Club c : willingOpponents(game, club, d, today)) {
                        if (c != mine) {
                            willing.add(c);
                        }
                    }
                    willing.sort(Comparator.comparing(Club::getId));
                    if (willing.isEmpty()) {
                        local = true;
                    } else {
                        opp = willing.get(r.nextInt(willing.size()));
                    }
                }
                if (arrange(game, club, opp, r.nextInt(SecondEleven.LOCAL_NAMES.length), r.nextBoolean(), d,
                        today) == Reason.NONE) {
                    made++;
                    break;
                }
            }
        }
        return made;
    }

    // ------------------------------------------------------------------------------------------------ the day

    private static Reason cannotPlay(SaveGame game, Club club, LocalDate day) {
        if (firstTeamBusy(club, day)) {
            return Reason.FIRST_TEAM;
        }
        for (ReserveResult r : club.getReserveResults()) {
            if (r != null && !r.isFriendly() && r.getDate() != null && r.getDate().toLocalDate().equals(day)) {
                return Reason.COMPETITION;
            }
        }
        TeamSheet sheet = SecondEleven.pick(game, club, TeamSheets.peek(club), day);
        return SecondEleven.men(game, club, sheet, day) < SecondEleven.MIN_MEN ? Reason.TOO_FEW : null;
    }

    private static void callOff(ReserveFriendly f, Reason why) {
        f.setState(ReserveFriendly.CALLED_OFF);
        f.setReason(why.key());
    }

    private static BigDecimal pounds(double v) {
        return BigDecimal.valueOf(v).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /** The money terms of an arranged friendly (placeholders from the tuning). */
    static SecondEleven.Terms terms(boolean local) {
        BigDecimal gate = pounds(SecondEleven.HOME_GATE.doubleValue() * rule(local ? "local-gate-mul" : "gate-mul"));
        return new SecondEleven.Terms(gate, pounds(rule("host-cost")),
                pounds(SecondEleven.AWAY_TRAVEL.doubleValue() * rule("travel-mul")), true);
    }

    /**
     * Plays the day's arranged friendlies (every day; the day's other reserve matches were played before). A friendly
     * a first-team match, the reserve competition or a lack of men crowds out is called off with its reason.
     *
     * @return the matches played
     */
    public static List<SecondEleven.Played> playDay(SaveGame game, LocalDate day, RandomSource root,
            TrainingRules rules) {
        List<SecondEleven.Played> out = new ArrayList<>();
        if (game == null || day == null || root == null) {
            return out;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (ReserveFriendly f : new ArrayList<>(club.getReserveFriendlies())) {
                if (f == null || !f.isOpen() || f.getDate() == null || !f.getDate().toLocalDate().equals(day)) {
                    continue;
                }
                if (f.getOpponentId() == null) {
                    Reason why = cannotPlay(game, club, day);
                    if (why != null) {
                        callOff(f, why);
                        continue;
                    }
                    TeamSheet sheet = SecondEleven.pick(game, club, TeamSheets.peek(club), day);
                    out.add(SecondEleven.playAgainst(game, club, sheet, f.getOpponentName(), f.isHome(),
                            SecondEleven.LOCAL_PAR, day, root.fork("reserve:friendly:" + day + ":" + club.getId()),
                            rules, terms(true)));
                    f.setState(ReserveFriendly.PLAYED);
                } else if (f.isHome()) {
                    Club guest = game.getClubById(f.getOpponentId());
                    ReserveFriendly theirs = mirrorOf(game, club, f);
                    Reason mine = cannotPlay(game, club, day);
                    Reason his = guest != null ? cannotPlay(game, guest, day) : Reason.NO_OPPONENT;
                    if (mine != null || his != null) {
                        callOff(f, mine != null ? mine : Reason.THEIR_BUSY);
                        if (theirs != null) {
                            callOff(theirs, his != null ? his : Reason.THEIR_BUSY);
                        }
                        continue;
                    }
                    TeamSheet hs = SecondEleven.pick(game, club, TeamSheets.peek(club), day);
                    TeamSheet as = SecondEleven.pick(game, guest, TeamSheets.peek(guest), day);
                    out.add(SecondEleven.play(game, club, hs, guest, as, day,
                            root.fork("reserve:friendly:" + day + ":" + club.getId()), rules, terms(false)));
                    f.setState(ReserveFriendly.PLAYED);
                    if (theirs != null) {
                        theirs.setState(ReserveFriendly.PLAYED);
                    }
                } else if (mirrorOf(game, club, f) == null) {
                    callOff(f, Reason.NO_OPPONENT); // the host's entry is gone
                }
            }
            club.getReserveFriendlies()
                    .removeIf(f -> f == null || (f.getDate() != null && !f.isOpen()
                            && f.getDate().toLocalDate().isBefore(day.minusDays(KEEP_DAYS))));
        }
        return out;
    }
}
