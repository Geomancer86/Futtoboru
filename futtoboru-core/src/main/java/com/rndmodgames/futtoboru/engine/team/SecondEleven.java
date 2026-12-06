package com.rndmodgames.futtoboru.engine.team;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchFixture;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * RES-01: the second eleven. On a Saturday when a club's first eleven plays, its second eleven plays the second eleven
 * of the same opponent, the ground reversed (the first eleven away means the reserves at home), on the instant result
 * ({@link InstantMatchEngine}; no ECS, no letters, no injuries). Every club runs the same rule (D31): the player's club
 * plays the sheet he picked ({@link Club#getSecondSheet()}) completed by the committee, or the committee's pick.
 * <ul>
 *   <li><b>The committee's pick:</b> the fit men not in the first eleven; the men who need minutes most go in first
 *       ({@link #need}: back from injury, then out of sorts, then young men), the places left by the best man per
 *       place ({@link TeamSelector#fillEmpty}).</li>
 *   <li><b>Never in both sheets:</b> the second sheet is made from the men not on the frozen first-eleven sheet; and
 *       the player's chosen second-eleven men are kept out of his first eleven on a Saturday ({@link #chosenOn},
 *       read by {@code TeamSheets} at kick-off and by the committee's night).</li>
 *   <li><b>Minutes:</b> the men who played lose condition as in any match ({@link Training#afterSheet}) and take a
 *       small lift of spirits ({@link #SPIRITS_LIFT}); a man back from injury has had his minutes.</li>
 *   <li><b>RES-02, who plays there matters:</b> men left out of the first eleven with no game for
 *       {@link #LEFT_OUT_DAYS} days also need minutes; a man on trial gets a place; each man has a why line
 *       ({@link #whyLine}); a game keeps his match fitness ({@link MatchFitness}), so his next match costs less
 *       condition; each man gets a mark (words + stars, D46) kept on the result ({@link #lastMark}).</li>
 *   <li><b>Money:</b> the home club takes a small gate, the visitors pay their travel (placeholders, D30).</li>
 *   <li>A club that cannot raise {@link #MIN_MEN} fit men off the first eleven plays no reserve match; its partner
 *       plays another club left without a partner that day, if there is one.</li>
 * </ul>
 * All numbers here are <b>placeholder</b> (D30) until a club's reserve accounts are researched.
 */
public final class SecondEleven {

    /** placeholder (D30): the fewest fit men a second eleven turns out with */
    public static final int MIN_MEN = 7;
    /** placeholder (D30): a man is "back from injury" this many days after he is fit again */
    public static final int RETURN_DAYS = 28;
    /** placeholder (D30): a man this age or younger is a young man who wants minutes */
    public static final int YOUNG_AGE = 20;
    /** placeholder (D30): spirits a man takes from a game in the second eleven (a left-out man loses 3 a match) */
    public static final double SPIRITS_LIFT = 2.0;
    /** placeholder (D30): the home club's gate at a reserve match */
    public static final BigDecimal HOME_GATE = new BigDecimal("2.00");
    /** placeholder (D30): what the visiting second eleven's travel costs its club */
    public static final BigDecimal AWAY_TRAVEL = new BigDecimal("1.00");
    /** results kept per club */
    static final int KEEP_RESULTS = 8;
    /** D46: the cuts of the need-for-minutes stars (0..100) */
    public static final double[] NEED_CUTS = { 20, 40, 60, 80 };
    /** placeholder (D30): RES-02: a fit man with no game (first or second eleven) for this many days is left out */
    public static final int LEFT_OUT_DAYS = 14;
    /** placeholder (D30): RES-02: how far a man's mark moves per goal of his side's margin (tenths, capped) */
    static final int MARGIN_TENTHS = 2;
    /** placeholder (D30): RES-02: a mark is lowered by a tenth per this many points of match fitness lacking */
    static final double RUST_PER_TENTH = 6.0;

    /** Why a man needs minutes, most pressing first. */
    public enum Need {
        BACK_FROM_INJURY("second_xi_need_injury"),
        OUT_OF_SORTS("second_xi_need_spirits"),
        /** RES-02: a fit man left out of the first eleven with no game for {@link #LEFT_OUT_DAYS} days */
        LEFT_OUT("second_xi_need_left_out"),
        YOUNG("second_xi_need_young"),
        NONE("second_xi_need_none");

        private final String key;

        Need(String key) {
            this.key = key;
        }

        /** the bundle key of the reason */
        public String key() {
            return key;
        }
    }

    /** A man who needs minutes, why, and how badly (0..100). */
    public record Minutes(Player player, Need reason, double score) {
    }

    private SecondEleven() {
    }

    /** @return true when second elevens play on {@code day} (Saturdays) */
    public static boolean playsOn(LocalDate day) {
        return day != null && day.getDayOfWeek() == DayOfWeek.SATURDAY;
    }

    /** The men on the player's own second sheet on {@code day} (empty on other days or when the committee picks). */
    public static Set<Long> chosenOn(Club club, LocalDate day) {
        TeamSheet chosen = club != null ? club.getSecondSheet() : null;
        if (chosen == null || !playsOn(day)) {
            return Set.of();
        }
        return new LinkedHashSet<>(chosen.selectedIds());
    }

    /** The fit men the first eleven may use on {@code day}: not those on the player's second sheet that day. */
    public static List<Player> firstTeamCandidates(Club club, LocalDate day) {
        List<Player> fit = new ArrayList<>(TeamSheets.available(club));
        Set<Long> kept = chosenOn(club, day);
        if (!kept.isEmpty()) {
            fit.removeIf(p -> kept.contains(p.getId()));
        }
        return fit;
    }

    // ------------------------------------------------------------------------------------------------ the need

    /** Why and how badly {@code p} needs minutes on {@code day}. */
    public static Minutes need(Player p, LocalDate day) {
        Need reason = Need.NONE;
        double score = 0;
        if (p.getFitAgainOn() != null && day != null) {
            long since = ChronoUnit.DAYS.between(p.getFitAgainOn().toLocalDate(), day);
            if (since >= 0 && since <= RETURN_DAYS) {
                reason = Need.BACK_FROM_INJURY;
                score = 100 - 40.0 * since / RETURN_DAYS;
            }
        }
        long idle = MatchFitness.daysWithoutGame(p, day);
        if (idle >= LEFT_OUT_DAYS) {
            double s = 40 + Math.min(15, (idle - LEFT_OUT_DAYS) / 2.0);
            if (s > score) {
                reason = Need.LEFT_OUT;
                score = s;
            }
        }
        double low = Spirits.rules().get(Spirits.WHY_LOW);
        double spirits = Spirits.of(p);
        if (spirits < low) {
            double s = 50 + Math.min(35, low - spirits);
            if (s > score) {
                reason = Need.OUT_OF_SORTS;
                score = s;
            }
        }
        if (day != null && p.getPerson() != null && p.getPerson().getBirthDate() != null
                && ContractTerms.age(p, day) <= YOUNG_AGE && score < 35) {
            reason = Need.YOUNG;
            score = 35;
        }
        return new Minutes(p, reason, score);
    }

    /** The fit men off {@code exclude} who need minutes, most pressing first (ties to the lower id). */
    public static List<Minutes> whoNeedsMinutes(Club club, Set<Long> exclude, LocalDate day) {
        List<Minutes> out = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (exclude != null && exclude.contains(p.getId())) {
                continue;
            }
            Minutes m = need(p, day);
            if (m.reason() != Need.NONE) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparingDouble((Minutes m) -> -m.score()).thenComparing(m -> m.player().getId()));
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the pick

    /**
     * The second eleven of {@code club} beside {@code first} (the first eleven's sheet that day): the player's chosen
     * men who are fit and not in the first eleven, then the men who need minutes, then the best man per place.
     */
    public static TeamSheet pick(Club club, TeamSheet first, LocalDate day) {
        return pick(null, club, first, day);
    }

    /**
     * RES-02: as {@link #pick(Club, TeamSheet, LocalDate)}; when the club has a man on trial that day
     * ({@link com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting#trialistOf}), a full sheet leaves him one
     * place: of the men picked only as the best left for a place (no need, not the player's choice), the one who fits
     * his place worst gives way.
     */
    public static TeamSheet pick(SaveGame game, Club club, TeamSheet first, LocalDate day) {
        Set<Long> inFirst = first != null ? new LinkedHashSet<>(first.selectedIds()) : Set.of();
        List<Player> free = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!inFirst.contains(p.getId())) {
                free.add(p);
            }
        }
        TeamSheet chosen = club.getSecondSheet();
        TeamSheet sheet = new TeamSheet(club.getId(), chosen != null ? chosen.getShape() : TeamShape.TWO_THREE_FIVE,
                chosen != null ? chosen.getStyle() : ClubStyle.COMBINATION);
        if (chosen != null) {
            Set<Long> freeIds = new LinkedHashSet<>();
            for (Player p : free) {
                freeIds.add(p.getId());
            }
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                Long id = chosen.getPlayerId(s);
                if (id != null && freeIds.contains(id)) {
                    sheet.setPlayerId(s, id);
                }
            }
        }
        int open = TeamShape.SLOTS - sheet.selectedCount();
        List<Player> needy = new ArrayList<>();
        Set<Long> skip = new LinkedHashSet<>(inFirst);
        skip.addAll(sheet.selectedIds());
        for (Minutes m : whoNeedsMinutes(club, skip, day)) {
            if (needy.size() >= open) {
                break;
            }
            needy.add(m.player());
        }
        TeamSelector.fillEmpty(sheet, needy, null);
        TeamSelector.fillEmpty(sheet, free, null);
        if (game != null && sheet.selectedCount() == TeamShape.SLOTS && trialistOn(game, club, day) != null) {
            makeRoomForTrialist(club, sheet, chosen, day);
        }
        return sheet;
    }

    /** RES-02: the man on trial who plays for the club's second eleven on {@code day}, or null */
    public static Player trialistOn(SaveGame game, Club club, LocalDate day) {
        com.rndmodgames.futtoboru.data.recruitment.Trial t = com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting
                .trialistOf(game, club, day);
        return t != null ? com.rndmodgames.futtoboru.engine.recruitment.Shortlists.man(game, t.getPlayer()) : null;
    }

    private static void makeRoomForTrialist(Club club, TeamSheet sheet, TeamSheet chosen, LocalDate day) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        int out = -1;
        double worst = Double.MAX_VALUE;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p == null || (chosen != null && chosen.isSelected(id)) || need(p, day).reason() != Need.NONE) {
                continue;
            }
            double fit = TeamRatings.inSlot(p, sheet.position(s));
            if (fit < worst) {
                worst = fit;
                out = s;
            }
        }
        if (out >= 0) {
            sheet.setPlayerId(out, null);
            if (sheet.getCaptainId() != null && !sheet.isSelected(sheet.getCaptainId())) {
                sheet.setCaptainId(TeamSelector.captain(sheet, TeamSheets.available(club)));
            }
        }
    }

    /**
     * RES-02: why {@code p} is in the second eleven on {@code day}, as a line for the player: his need for minutes
     * (with the days or his age), else the player's own choice, else the best man left for the place.
     */
    public static String whyLine(Player p, LocalDate day, boolean chosenByPlayer) {
        if (p == null) {
            return "";
        }
        Minutes m = need(p, day);
        switch (m.reason()) {
        case BACK_FROM_INJURY:
            return LanguageModLoader.format("second_xi_why_injury",
                    ChronoUnit.DAYS.between(p.getFitAgainOn().toLocalDate(), day));
        case OUT_OF_SORTS:
            return LanguageModLoader.getValue("second_xi_why_spirits");
        case LEFT_OUT:
            return LanguageModLoader.format("second_xi_why_left_out", MatchFitness.daysWithoutGame(p, day));
        case YOUNG:
            return LanguageModLoader.format("second_xi_why_young", ContractTerms.age(p, day));
        default:
            return LanguageModLoader.getValue(chosenByPlayer ? "second_xi_why_yours" : "second_xi_why_place");
        }
    }

    /** RES-02: the why line of the man on trial in the second eleven */
    public static String trialistWhy() {
        return LanguageModLoader.getValue("second_xi_why_trialist");
    }

    /**
     * The second eleven as it stands for the player's next Saturday (the Team Sheet screen): beside the standing first
     * eleven without the men he put on the second sheet. Nothing is stored.
     */
    public static TeamSheet preview(Club club, LocalDate day) {
        return preview(null, club, day);
    }

    /** RES-02: as {@link #preview(Club, LocalDate)}, leaving a place for the club's trialist when {@code game} is known */
    public static TeamSheet preview(SaveGame game, Club club, LocalDate day) {
        TeamSheet first = TeamSheets.peek(club);
        TeamSheet chosen = club.getSecondSheet();
        if (chosen != null) {
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                Long id = first.getPlayerId(s);
                if (id != null && chosen.isSelected(id)) {
                    first.setPlayerId(s, null);
                }
            }
        }
        return pick(game, club, first, day);
    }

    /** The player picks the second eleven himself, starting from the committee's pick for {@code day}. */
    public static TeamSheet takeOver(Club club, LocalDate day) {
        TeamSheet sheet = preview(club, day).copy();
        sheet.setClubId(club.getId());
        club.setSecondSheet(sheet);
        return sheet;
    }

    /** The committee picks the second eleven again. */
    public static void leaveToCommittee(Club club) {
        club.setSecondSheet(null);
    }

    /** After an edit of the first eleven: a man now in it leaves the player's second sheet. */
    public static void dropFirstTeamMen(Club club) {
        TeamSheet second = club != null ? club.getSecondSheet() : null;
        TeamSheet first = club != null ? club.getTeamSheet() : null;
        if (second == null || first == null) {
            return;
        }
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = second.getPlayerId(s);
            if (id != null && first.isSelected(id)) {
                second.setPlayerId(s, null);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** One reserve match played. */
    public record Played(Club home, Club away, TeamSheet homeSheet, TeamSheet awaySheet, int homeGoals,
            int awayGoals, String localSide) {
        /** a League club's second eleven against another's */
        public Played(Club home, Club away, TeamSheet homeSheet, TeamSheet awaySheet, int homeGoals, int awayGoals) {
            this(home, away, homeSheet, awaySheet, homeGoals, awayGoals, null);
        }
    }

    /** placeholder (D30): the goals a middling second eleven scores against a local side's, a match */
    static final double LOCAL_GOALS = 1.6;
    /** placeholder (D30): how far a second eleven's ability beyond {@link #LOCAL_PAR} moves the goals */
    static final double LOCAL_EDGE = 4.0;
    /** placeholder (D30): the ability (0..1) of a local side that a second eleven of the same ability draws with */
    static final double LOCAL_PAR = 0.4;
    /** the town-side names in the bundle ("{0} Works") */
    static final String[] LOCAL_NAMES = { "reserve_local_side_1", "reserve_local_side_2", "reserve_local_side_3",
            "reserve_local_side_4", "reserve_local_side_5" };
    /** the words after the town that a club's name drops to give the town */
    private static final String[] TOWN_TAILS = { " North End", " Wanderers", " Rovers", " Albion", " Villa", " Athletic",
            " United", " Town", " County", " Alexandra", " Stanley" };

    /**
     * The day's reserve matches (Saturdays): every club whose first eleven played today, paired against its first
     * eleven's opponent with the ground reversed. Run after the day's matches are recorded.
     *
     * @return the matches played, in the order of the first-eleven matches' ids
     */
    public static List<Played> playDay(SaveGame game, LocalDate day, RandomSource root, TrainingRules rules) {
        List<Played> out = new ArrayList<>();
        if (game == null || !playsOn(day) || game.getAllClubs() == null || root == null) {
            return out;
        }
        List<Match> today = new ArrayList<>();
        Map<Match, Boolean> seen = new IdentityHashMap<>();
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getMatchDateTime() != null && day.equals(m.getMatchDateTime().toLocalDate())
                        && m.getHomeSheet() != null && m.getAwaySheet() != null && seen.put(m, Boolean.TRUE) == null) {
                    today.add(m);
                }
            }
        }
        today.sort(Comparator.comparing(Match::getId, Comparator.nullsLast(Comparator.<Long>naturalOrder())));
        Set<Long> busy = new LinkedHashSet<>();
        // RES-03b: a club whose second eleven plays its competition today is not paired with a first-eleven opponent
        Map<Long, TeamSheet> firstSheets = new java.util.HashMap<>();
        for (Match m : today) {
            if (m.getHomeClubId() != null) {
                firstSheets.put(m.getHomeClubId(), m.getHomeSheet());
            }
            if (m.getAwayClubId() != null) {
                firstSheets.put(m.getAwayClubId(), m.getAwaySheet());
            }
        }
        Set<Long> inCompetition = new LinkedHashSet<>();
        for (Played p : ReserveCompetitions.playDay(game, day, root, rules, firstSheets)) {
            out.add(p);
            if (p.home() != null) {
                inCompetition.add(p.home().getId());
            }
            if (p.away() != null) {
                inCompetition.add(p.away().getId());
            }
        }
        List<Club> unpaired = new ArrayList<>();
        Map<Club, TeamSheet> unpairedSheets = new IdentityHashMap<>();
        for (Match m : today) {
            Club firstHome = game.getClubById(m.getHomeClubId());
            Club firstAway = game.getClubById(m.getAwayClubId());
            if (firstHome == null || firstAway == null || busy.contains(firstHome.getId())
                    || busy.contains(firstAway.getId())) {
                continue;
            }
            busy.add(firstHome.getId());
            busy.add(firstAway.getId());
            // the ground reversed: the first eleven's visitors are the reserves' hosts
            TeamSheet homeSheet = pick(game, firstAway, m.getAwaySheet(), day);
            TeamSheet awaySheet = pick(game, firstHome, m.getHomeSheet(), day);
            boolean homeCan = !inCompetition.contains(firstAway.getId())
                    && men(game, firstAway, homeSheet, day) >= MIN_MEN;
            boolean awayCan = !inCompetition.contains(firstHome.getId())
                    && men(game, firstHome, awaySheet, day) >= MIN_MEN;
            if (homeCan && awayCan) {
                out.add(play(game, firstAway, homeSheet, firstHome, awaySheet, day, root, rules));
            } else if (homeCan) {
                unpaired.add(firstAway);
                unpairedSheets.put(firstAway, homeSheet);
            } else if (awayCan) {
                unpaired.add(firstHome);
                unpairedSheets.put(firstHome, awaySheet);
            }
        }
        // a second eleven left without its partner meets another one left over (in the order found)
        int i = 0;
        for (; i + 1 < unpaired.size(); i += 2) {
            Club home = unpaired.get(i);
            Club away = unpaired.get(i + 1);
            out.add(play(game, home, unpairedSheets.get(home), away, unpairedSheets.get(away), day, root, rules));
        }
        // RES-01b: the odd one left over, and every club whose first eleven has no match today, meets a local side
        if (i < unpaired.size()) {
            Club alone = unpaired.get(i);
            out.add(playLocal(game, alone, unpairedSheets.get(alone), day, root, rules));
        }
        if (inSeason(day)) {
            for (Club club : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
                if (club.getId() == null || busy.contains(club.getId()) || inCompetition.contains(club.getId())
                        || ReserveFriendlies.openOn(club, day) != null) {
                    continue; // XI2-FR: a friendly arranged for today takes the place of the local side
                }
                TeamSheet sheet = pick(game, club, TeamSheets.peek(club), day);
                if (men(game, club, sheet, day) >= MIN_MEN) {
                    out.add(playLocal(game, club, sheet, day, root, rules));
                }
            }
        }
        return out;
    }

    /** RES-02: the men a second eleven turns out with: the sheet and the man on trial */
    static int men(SaveGame game, Club club, TeamSheet sheet, LocalDate day) {
        return sheet.selectedCount() + (trialistOn(game, club, day) != null ? 1 : 0);
    }

    /** RES-01b: September to April (a local side plays in the season only) */
    static boolean inSeason(LocalDate day) {
        return SeasonWindow.inPlayingSeason(day); // ARG-PLAY-2
    }

    /** RES-01b: the town of a club, from its name ("Preston North End" is Preston) */
    public static String townOf(Club club) {
        String name = club.getShortName() != null && !club.getShortName().isBlank() ? club.getShortName()
                : club.getName() != null ? club.getName() : "";
        for (String tail : TOWN_TAILS) {
            if (name.endsWith(tail) && name.length() > tail.length()) {
                return name.substring(0, name.length() - tail.length());
            }
        }
        return name;
    }

    /** RES-01b: the generated name of one of the town's local sides ("Preston Works"), the same on the same day */
    public static String localSideName(Club club, LocalDate day, RandomSource root) {
        int n = root.fork("reserve:side:" + day + ":" + club.getId()).nextInt(LOCAL_NAMES.length);
        return com.rndmodgames.localization.LanguageModLoader.format(LOCAL_NAMES[n], townOf(club));
    }

    /** a goal count from a mean (placeholder Poisson, on the match's own stream) */
    private static int goals(RandomSource rng, double mean) {
        double limit = Math.exp(-Math.max(0.2, Math.min(4.5, mean)));
        double p = 1;
        int k = 0;
        do {
            k++;
            p *= rng.nextDouble();
        } while (p > limit && k < 12);
        return k - 1;
    }

    /**
     * RES-01b: the club's second eleven against a local side of its town (works team, church institute, old boys): no
     * League partner that day. Settled without the engine, from the sheet's ability against a local side of par
     * ability; booked like any reserve match (condition, spirits, the result line; no gate). The trialist plays, and a
     * local man may stand out ({@link ReserveScouting}).
     */
    static Played playLocal(SaveGame game, Club club, TeamSheet sheet, LocalDate day, RandomSource root,
            TrainingRules rules) {
        String side = localSideName(club, day, root);
        boolean home = (club.getId() + day.toEpochDay()) % 2 == 0;
        return playAgainst(game, club, sheet, side, home, LOCAL_PAR, day, root, rules);
    }

    /** RES-03b: two independent sides' goals, for the table only (no sheets, no engine) */
    static int[] sideGoals(RandomSource rng, double homePar, double awayPar) {
        double edge = homePar - awayPar;
        return new int[] { goals(rng.fork("home"), LOCAL_GOALS + LOCAL_EDGE * edge),
                goals(rng.fork("away"), LOCAL_GOALS - LOCAL_EDGE * edge) };
    }

    /**
     * RES-03b: the club's second eleven against a named local side of ability {@code par} (0..1), at home or away:
     * the body of {@link #playLocal}, also the match of a reserve competition against an independent side.
     */
    static Played playAgainst(SaveGame game, Club club, TeamSheet sheet, String side, boolean home, double par,
            LocalDate day, RandomSource root, TrainingRules rules) {
        return playAgainst(game, club, sheet, side, home, par, day, root, rules, STANDARD);
    }

    /** XI2-FR: as above, on the given money terms (an arranged friendly's gate and costs). */
    static Played playAgainst(SaveGame game, Club club, TeamSheet sheet, String side, boolean home, double par,
            LocalDate day, RandomSource root, TrainingRules rules, Terms terms) {
        RandomSource rng = root.fork("reserve:local:result:" + day + ":" + club.getId());
        double sum = 0;
        int n = 0;
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                sum += ContractTerms.ability(p);
                n++;
            }
        }
        double edge = (n == 0 ? par : sum / n) - par;
        int gf = goals(rng.fork("for"), LOCAL_GOALS + LOCAL_EDGE * edge);
        int ga = goals(rng.fork("against"), LOCAL_GOALS - LOCAL_EDGE * edge);
        after(club, sheet, gf, ga, null, home, day, root, rules, terms);
        last(club).setOpponentName(side);
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.playTrialist(game, club, home, side, day, root);
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.localStandout(game, club, home, side, day, root);
        return new Played(club, null, sheet, null, gf, ga, side);
    }

    /** Plays one reserve match on the instant result and books what follows. */
    static Played play(SaveGame game, Club home, TeamSheet homeSheet, Club away, TeamSheet awaySheet, LocalDate day,
            RandomSource root, TrainingRules rules) {
        return play(game, home, homeSheet, away, awaySheet, day, root, rules, STANDARD);
    }

    /** XI2-FR: as above, on the given money terms (an arranged friendly's gate and costs). */
    static Played play(SaveGame game, Club home, TeamSheet homeSheet, Club away, TeamSheet awaySheet, LocalDate day,
            RandomSource root, TrainingRules rules, Terms terms) {
        String key = "reserve:" + day + ":" + home.getId() + "-" + away.getId();
        LocalDateTime kickOff = day.atTime(15, 0);
        MatchWeather weather = MatchWeather.of(root, day, MatchWeather.groundOf(home));
        MatchFixture fixture = new MatchFixture(key, home, away, kickOff, weather, false, homeSheet, awaySheet);
        MatchOutcome outcome = new InstantMatchEngine().play(fixture, root.fork(key));
        after(home, homeSheet, outcome.homeGoals(), outcome.awayGoals(), away, true, day, root, rules, terms);
        after(away, awaySheet, outcome.awayGoals(), outcome.homeGoals(), home, false, day, root, rules, terms);
        // RES-01b: a man on trial plays in his club's second eleven
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.playTrialist(game, home, true, away.getName(), day,
                root);
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.playTrialist(game, away, false, home.getName(),
                day, root);
        return new Played(home, away, homeSheet, awaySheet, outcome.homeGoals(), outcome.awayGoals());
    }

    /** XI2-FR: what a reserve match costs and brings: the home gate, the host's costs, the visitors' travel. */
    record Terms(BigDecimal gate, BigDecimal hostCost, BigDecimal travel, boolean friendly) {
    }

    /** the League reserve match of a Saturday: the small gate and travel above */
    static final Terms STANDARD = new Terms(HOME_GATE, BigDecimal.ZERO, AWAY_TRAVEL, false);

    private static void spend(Club club, BigDecimal pounds, LocalDateTime at) {
        if (club.getClubBalance() == null || pounds == null || pounds.signum() <= 0) {
            return;
        }
        BigDecimal amount = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pounds); // ECO-06: in the club's own money
        com.rndmodgames.futtoboru.data.ClubExpenses e = new com.rndmodgames.futtoboru.data.ClubExpenses(club.getId(),
                at, at, com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF);
        e.setTravelExpenses(amount);
        e.calculateTotal();
        club.addExpense(e);
        club.setClubBalance(club.getClubBalance().subtract(amount));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(amount));
        club.setMonthExpenditure(club.getMonthExpenditure().add(amount));
    }

    private static void after(Club club, TeamSheet sheet, int goalsFor, int goalsAgainst, Club opponent, boolean home,
            LocalDate day, RandomSource root, TrainingRules rules, Terms terms) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        // RES-02: every man gets his mark (before the game counts for his match fitness: a rusty man plays below it)
        List<Integer> marks = new ArrayList<>();
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            marks.add(p != null ? markOf(p, club, goalsFor - goalsAgainst, day, root) : null);
        }
        if (rules != null) {
            Training.afterSheet(club, sheet, rules, day);
        }
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                Spirits.shift(p, SPIRITS_LIFT);
                p.setFitAgainOn(null); // he has had his minutes
                MatchFitness.played(p, day);
            }
        }
        // FIN-OD (D31): the reserves' gate and travel go through the books as one-off records (before, they moved the
        // balance with no record, so the season's books did not explain it)
        if (club.getClubBalance() != null) {
            LocalDateTime at = day.atTime(17, 0);
            if (home) {
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receive(club, terms.gate(), at);
                spend(club, terms.hostCost(), at);
            } else {
                spend(club, terms.travel(), at);
            }
        }
        List<ReserveResult> results = club.getReserveResults();
        ReserveResult result = new ReserveResult(day.atTime(15, 0), opponent != null ? opponent.getId() : null, home,
                goalsFor, goalsAgainst, sheet.selectedIds());
        result.setMarks(marks);
        result.setFriendly(terms.friendly());
        results.add(result);
        while (results.size() > KEEP_RESULTS) {
            results.remove(0);
        }
    }

    /** The club's reserve results from {@code from} to {@code to} (both included), oldest first. */
    public static List<ReserveResult> resultsBetween(Club club, LocalDate from, LocalDate to) {
        if (club == null) {
            return Collections.emptyList();
        }
        List<ReserveResult> out = new ArrayList<>();
        for (ReserveResult r : club.getReserveResults()) {
            if (r != null && r.getDate() != null && !r.getDate().toLocalDate().isBefore(from)
                    && !r.getDate().toLocalDate().isAfter(to)) {
                out.add(r);
            }
        }
        return out;
    }

    /**
     * RES-02: a man's mark (tenths) in a second-eleven match: his showing on a stream of its own
     * ({@link com.rndmodgames.futtoboru.engine.recruitment.Trials#markOn}), moved by his side's margin and lowered when
     * he was short of match fitness.
     */
    static int markOf(Player p, Club club, int margin, LocalDate day, RandomSource root) {
        int mark = root != null ? com.rndmodgames.futtoboru.engine.recruitment.Trials.markOn(p,
                "reserve:mark:" + day + ":" + club.getId() + ":" + p.getId(), root) : 50;
        mark += Math.max(-3, Math.min(3, margin)) * MARGIN_TENTHS;
        mark -= (int) Math.round((100 - MatchFitness.of(p, day)) / RUST_PER_TENTH);
        return Math.max(10, Math.min(100, mark));
    }

    /** RES-02: the man's mark (tenths) in the club's latest second-eleven match he played, or null */
    public static Integer lastMark(Club club, Long playerId) {
        List<ReserveResult> r = club != null ? club.getReserveResults() : List.of();
        for (int i = r.size() - 1; i >= 0; i--) {
            Integer mark = r.get(i) != null ? r.get(i).markOf(playerId) : null;
            if (mark != null) {
                return mark;
            }
        }
        return null;
    }

    /** The club's last reserve result, or null. */
    public static ReserveResult last(Club club) {
        List<ReserveResult> r = club != null ? club.getReserveResults() : List.of();
        return r.isEmpty() ? null : r.get(r.size() - 1);
    }
}
