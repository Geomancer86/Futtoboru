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

    /** Why a man needs minutes, most pressing first. */
    public enum Need {
        BACK_FROM_INJURY("second_xi_need_injury"),
        OUT_OF_SORTS("second_xi_need_spirits"),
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
        return sheet;
    }

    /**
     * The second eleven as it stands for the player's next Saturday (the Team Sheet screen): beside the standing first
     * eleven without the men he put on the second sheet. Nothing is stored.
     */
    public static TeamSheet preview(Club club, LocalDate day) {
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
        return pick(club, first, day);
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
            TeamSheet homeSheet = pick(firstAway, m.getAwaySheet(), day);
            TeamSheet awaySheet = pick(firstHome, m.getHomeSheet(), day);
            boolean homeCan = homeSheet.selectedCount() >= MIN_MEN;
            boolean awayCan = awaySheet.selectedCount() >= MIN_MEN;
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
                if (club.getId() == null || busy.contains(club.getId())) {
                    continue;
                }
                TeamSheet sheet = pick(club, TeamSheets.peek(club), day);
                if (sheet.selectedCount() >= MIN_MEN) {
                    out.add(playLocal(game, club, sheet, day, root, rules));
                }
            }
        }
        return out;
    }

    /** RES-01b: September to April (a local side plays in the season only) */
    static boolean inSeason(LocalDate day) {
        int m = day.getMonthValue();
        return m >= 9 || m <= 4;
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
        double edge = (n == 0 ? LOCAL_PAR : sum / n) - LOCAL_PAR;
        int gf = goals(rng.fork("for"), LOCAL_GOALS + LOCAL_EDGE * edge);
        int ga = goals(rng.fork("against"), LOCAL_GOALS - LOCAL_EDGE * edge);
        boolean home = (club.getId() + day.toEpochDay()) % 2 == 0;
        after(club, sheet, gf, ga, null, home, day, rules);
        last(club).setOpponentName(side);
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.playTrialist(game, club, home, side, day, root);
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.localStandout(game, club, home, side, day, root);
        return new Played(club, null, sheet, null, gf, ga, side);
    }

    /** Plays one reserve match on the instant result and books what follows. */
    static Played play(SaveGame game, Club home, TeamSheet homeSheet, Club away, TeamSheet awaySheet, LocalDate day,
            RandomSource root, TrainingRules rules) {
        String key = "reserve:" + day + ":" + home.getId() + "-" + away.getId();
        LocalDateTime kickOff = day.atTime(15, 0);
        MatchWeather weather = MatchWeather.of(root, day, MatchWeather.groundOf(home));
        MatchFixture fixture = new MatchFixture(key, home, away, kickOff, weather, false, homeSheet, awaySheet);
        MatchOutcome outcome = new InstantMatchEngine().play(fixture, root.fork(key));
        after(home, homeSheet, outcome.homeGoals(), outcome.awayGoals(), away, true, day, rules);
        after(away, awaySheet, outcome.awayGoals(), outcome.homeGoals(), home, false, day, rules);
        // RES-01b: a man on trial plays in his club's second eleven
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.playTrialist(game, home, true, away.getName(), day,
                root);
        com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.playTrialist(game, away, false, home.getName(),
                day, root);
        return new Played(home, away, homeSheet, awaySheet, outcome.homeGoals(), outcome.awayGoals());
    }

    private static void after(Club club, TeamSheet sheet, int goalsFor, int goalsAgainst, Club opponent, boolean home,
            LocalDate day, TrainingRules rules) {
        if (rules != null) {
            Training.afterSheet(club, sheet, rules);
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                Spirits.shift(p, SPIRITS_LIFT);
                p.setFitAgainOn(null); // he has had his minutes
            }
        }
        // FIN-OD (D31): the reserves' gate and travel go through the books as one-off records (before, they moved the
        // balance with no record, so the season's books did not explain it)
        if (club.getClubBalance() != null) {
            LocalDateTime at = day.atTime(17, 0);
            if (home) {
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receive(club, HOME_GATE, at);
            } else {
                com.rndmodgames.futtoboru.data.ClubExpenses e = new com.rndmodgames.futtoboru.data.ClubExpenses(
                        club.getId(), at, at, com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF);
                e.setTravelExpenses(AWAY_TRAVEL);
                e.calculateTotal();
                club.addExpense(e);
                club.setClubBalance(club.getClubBalance().subtract(AWAY_TRAVEL));
                club.setSeasonExpenditure(club.getSeasonExpenditure().add(AWAY_TRAVEL));
                club.setMonthExpenditure(club.getMonthExpenditure().add(AWAY_TRAVEL));
            }
        }
        List<ReserveResult> results = club.getReserveResults();
        results.add(new ReserveResult(day.atTime(15, 0), opponent != null ? opponent.getId() : null, home, goalsFor, goalsAgainst,
                sheet.selectedIds()));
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

    /** The club's last reserve result, or null. */
    public static ReserveResult last(Club club) {
        List<ReserveResult> r = club != null ? club.getReserveResults() : List.of();
        return r.isEmpty() ? null : r.get(r.size() - 1);
    }
}
