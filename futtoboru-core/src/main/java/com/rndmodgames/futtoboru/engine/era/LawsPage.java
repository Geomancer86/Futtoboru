package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * POL-06 (not START65-13's {@link SeasonLaws} card line): the laws in force for one scope on one date, in words, and the dated changes to them before the season
 * ends. The "Laws of this season" page shows one of these per competition of the player's club (and one for its
 * friendlies). It reads the era profile the way matches do ({@link EraRules#matchAt}, POL-01): a competition reads its
 * own scope, a friendly the era default of the home country, so the page never states a rule the player's matches do
 * not play by. No text here: a {@link Line} is a bundle key ({@code season_laws_...}) plus its figures; the screen words it.
 */
public final class LawsPage {

    /** The topics, in the order the page lists them (bundle key {@code season_laws_topic_<topic>}). */
    public static final List<String> TOPICS = List.of("offside", "penalties", "officials", "referee", "discipline",
            "goals", "restarts", "keeper", "substitutes", "ball", "time", "table");

    /** First day no source in the data tells about cards: before it the game states there were none (1888 to 1970). */
    public static final String CARDS_FLAG = "rules.cardsInLaws"; // DC-04a: dated in core/era/events.json (1970)

    /** One rule in words: its topic, the bundle key of the sentence and the figures it takes ({0}, {1}...). */
    public record Line(String topic, String key, List<Object> args) {
        public Line(String topic, String key, Object... args) {
            this(topic, key, List.of(args));
        }
    }

    /** One rule that changes on a day of the season ("from 1 Sep 1891: goal nets"). */
    public record Change(LocalDate from, Line line) {
    }

    /** The rules on {@code date}, and what changes between it and {@code seasonEnd}. */
    public record Laws(LocalDate date, LocalDate seasonEnd, List<Line> inForce, List<Change> changes) {

        /** The lines of one topic, in order. */
        public List<Line> topic(String topic) {
            List<Line> out = new ArrayList<>();
            for (Line l : inForce) {
                if (l.topic().equals(topic)) {
                    out.add(l);
                }
            }
            return out;
        }

        /** True when {@code other} reads and changes the same: two competitions that share one card. */
        public boolean sameAs(Laws other) {
            return other != null && inForce.equals(other.inForce) && changes.equals(other.changes);
        }

        /** True when a line with this bundle key is in force. */
        public boolean has(String key) {
            for (Line l : inForce) {
                if (l.key().equals(key)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** LAWS-65: one era event whose effective day falls in the season: its day, the bundle key of its title and its source. */
    public record NewLaw(LocalDate from, String id, String key, String source) {
    }

    private LawsPage() {
    }

    /**
     * LAWS-65 (GP-13): the season's new laws, in day order: the era events of the season {@code date} falls in (the one
     * being prepared from April on) that take effect in it, for {@code country} (an event with no country applies to all)
     * and one of {@code competitions} (an event with none is open). Events with no title in the bundle, and the engine-only
     * rows, are left out. Nothing here names a country or a year: it reads the era data.
     */
    public static List<NewLaw> newThisSeason(LocalDate date, String country, java.util.Collection<String> competitions) {
        LocalDate end = seasonEnd(date);
        if (date.getMonthValue() >= 4 && date.getMonthValue() <= 6) { // SEASON-WINDOW-OK the season being prepared from April
            end = end.plusYears(1);
        }
        LocalDate start = end.minusYears(1).plusDays(1);
        List<NewLaw> out = new ArrayList<>();
        for (EraProfile.Event e : EraRules.profile().events()) {
            LocalDate d = e.effective();
            if (d == null || e.silent() || e.messageKey() == null || d.isBefore(start) || d.isAfter(end)
                    || !com.rndmodgames.localization.LanguageModLoader.hasValue(e.messageKey() + ".title")) {
                continue;
            }
            if (country != null && !e.countries().isEmpty() && !e.countries().contains(country)) {
                continue;
            }
            if (!e.competitions().isEmpty() && java.util.Collections.disjoint(e.competitions(), competitions)) {
                continue;
            }
            out.add(new NewLaw(d, e.id(), e.messageKey(), e.sources().isEmpty() ? null : e.sources().get(0)));
        }
        out.sort(java.util.Comparator.comparing(NewLaw::from).thenComparing(NewLaw::id));
        return out;
    }

    /** LAWS-65: the first day of the season {@code date} belongs to or is being prepared for (1 July), for the calendar's year */
    public static int seasonStartYear(LocalDate date) {
        LocalDate end = seasonEnd(date);
        if (date.getMonthValue() >= 4 && date.getMonthValue() <= 6) { // SEASON-WINDOW-OK the season being prepared from April
            end = end.plusYears(1);
        }
        return end.getYear() - 1;
    }

    /** The 30 June that ends the season {@code date} falls in (a season runs 1 July to 30 June). */
    public static LocalDate seasonEnd(LocalDate date) {
        int year = date.getMonthValue() >= 7 ? date.getYear() + 1 : date.getYear(); // SEASON-WINDOW-OK the laws' year (1 July), not a club season
        return LocalDate.of(year, 6, 30); // SEASON-WINDOW-OK the laws' year ends 30 June everywhere
    }

    /**
     * The laws of a competition ({@code competition} a data id) on {@code date}, or of a friendly (null competition)
     * of a club of {@code homeCountry}; {@code table} says the competition is a league (points and tie-break are
     * stated). Changes are the era events that take effect after {@code date} up to the end of the season.
     */
    public static Laws build(LocalDate date, String competition, String homeCountry, boolean table) {
        LocalDate end = seasonEnd(date);
        List<Line> now = lines(EraRules.matchAt(date, competition, homeCountry), date, table);
        TreeSet<LocalDate> days = new TreeSet<>();
        for (EraProfile.Event e : EraRules.profile().events()) {
            LocalDate d = e.effective();
            if (d != null && d.isAfter(date) && !d.isAfter(end)) {
                days.add(d);
            }
        }
        List<Change> changes = new ArrayList<>();
        List<Line> before = now;
        for (LocalDate day : days) {
            List<Line> after = lines(EraRules.matchAt(day, competition, homeCountry), day, table);
            for (Line l : after) {
                if (!before.contains(l)) {
                    changes.add(new Change(day, l));
                }
            }
            before = after;
        }
        return new Laws(date, end, List.copyOf(now), List.copyOf(changes));
    }


    /**
     * UXP-23: when each rule in force came in and when it ends this season, from the dated era events. {@code since}: the
     * latest event day on or before {@code date} on which the line was not in force the day before (a rule no event
     * changed has no entry: the data does not date it); {@code endsOn}: the first event day up to the season's end after
     * which the line is gone.
     */
    public record Marks(java.util.Map<Line, LocalDate> since, java.util.Map<Line, LocalDate> endsOn) {
    }

    /** UXP-23: the {@link Marks} of {@code laws} (as built for the same competition, country and table flag) */
    public static Marks marks(Laws laws, String competition, String homeCountry, boolean table) {
        java.util.Map<Line, LocalDate> since = new java.util.HashMap<>();
        java.util.Map<Line, LocalDate> endsOn = new java.util.HashMap<>();
        TreeSet<LocalDate> back = new TreeSet<>(java.util.Comparator.reverseOrder());
        TreeSet<LocalDate> ahead = new TreeSet<>();
        for (EraProfile.Event e : EraRules.profile().events()) {
            LocalDate d = e.effective();
            if (d == null) {
                continue;
            }
            if (!d.isAfter(laws.date())) {
                back.add(d);
            } else if (!d.isAfter(laws.seasonEnd())) {
                ahead.add(d);
            }
        }
        List<Line> after = laws.inForce();
        for (LocalDate day : back) {
            List<Line> before = lines(EraRules.matchAt(day.minusDays(1), competition, homeCountry), day.minusDays(1), table);
            for (Line l : after) {
                if (!before.contains(l) && !since.containsKey(l) && laws.inForce().contains(l)) {
                    since.put(l, day);
                }
            }
            after = before;
        }
        List<Line> now = laws.inForce();
        for (LocalDate day : ahead) {
            List<Line> then = lines(EraRules.matchAt(day, competition, homeCountry), day, table);
            for (Line l : now) {
                if (!then.contains(l) && !endsOn.containsKey(l)) {
                    endsOn.put(l, day);
                }
            }
            now = then;
        }
        return new Marks(since, endsOn);
    }

    // ------------------------------------------------------------------------------------------------ the words

    private static List<Line> lines(EraProfile.Resolved r, LocalDate day, boolean table) {
        List<Line> out = new ArrayList<>();
        // offside
        int opponents = r.has("rules.offsideOpponents") ? r.getInt("rules.offsideOpponents") : 2;
        out.add(new Line("offside", opponents >= 3 ? "season_laws_offside_3" : "season_laws_offside_2"));
        out.add(new Line("offside", yes(r, "rules.offsideOwnHalf") ? "season_laws_offside_own_half_yes"
                : "season_laws_offside_own_half_no"));
        out.add(new Line("offside", yes(r, "rules.offsideFromThrowIn") ? "season_laws_offside_throw_yes"
                : "season_laws_offside_throw_no"));
        // penalties
        if (yes(r, "rules.penaltyKick")) {
            out.add(new Line("penalties", "season_laws_penalty_kick"));
            String area = r.has("rules.penaltyArea") ? r.getString("rules.penaltyArea") : "NONE";
            if (area.startsWith("LINE")) {
                out.add(new Line("penalties", "season_laws_penalty_area_line"));
            } else if (area.startsWith("BOX")) {
                out.add(new Line("penalties", "season_laws_penalty_area_box"));
            }
        } else {
            out.add(new Line("penalties", yes(r, EraRules.PENALTY_KICK_PROPOSED) ? "season_laws_penalty_debated"
                    : "season_laws_penalty_none"));
        }
        // officials and the referee's say
        boolean umpires = !r.has("rules.officials") || "UMPIRES_AND_REFEREE".equals(r.getString("rules.officials"));
        out.add(new Line("officials", umpires ? "season_laws_officials_umpires" : "season_laws_officials_referee"));
        out.add(new Line("referee", refereeKey(r)));
        // discipline: no source tells about cards, and there were none, before the 1970s
        if (!yes(r, CARDS_FLAG)) {
            out.add(new Line("discipline", "season_laws_no_cards"));
        }
        // goals
        out.add(new Line("goals", yes(r, "rules.goalNets") ? "season_laws_nets_yes" : "season_laws_nets_no"));
        // restarts
        out.add(new Line("restarts", yes(r, "rules.directFreeKicks") ? "season_laws_fk_direct" : "season_laws_fk_indirect"));
        if (r.has("rules.restartDistanceYd")) {
            out.add(new Line("restarts", "season_laws_distance", r.getInt("rules.restartDistanceYd")));
        }
        out.add(new Line("restarts", yes(r, "rules.goalFromGoalKick") ? "season_laws_goalkick_yes" : "season_laws_goalkick_no"));
        out.add(new Line("restarts", yes(r, "rules.goalFromCorner") ? "season_laws_corner_yes" : "season_laws_corner_no"));
        // keeper
        String handling = r.has("rules.keeperHandling") ? r.getString("rules.keeperHandling") : "OWN_HALF";
        out.add(new Line("keeper", "OWN_HALF".equals(handling) ? "season_laws_keeper_half" : "season_laws_keeper_area"));
        out.add(new Line("keeper", yes(r, "rules.keeperChargeProtected") ? "season_laws_keeper_charge_no"
                : "season_laws_keeper_charge_yes"));
        // substitutes
        out.add(substitutes(r));
        // ball and light
        out.add(new Line("ball", !r.has("ball.laced") || r.getBoolean("ball.laced") ? "season_laws_ball_laced"
                : "season_laws_ball_laceless"));
        out.add(new Line("ball", PostwarRules.whiteBall(r) ? "season_laws_ball_white_yes" : "season_laws_ball_white_no"));
        out.add(new Line("ball", PostwarRules.floodlitMatches(r) ? "season_laws_lights_yes" : "season_laws_lights_no"));
        // time
        out.add(new Line("time", "season_laws_minutes", r.has("rules.minutes") ? r.getInt("rules.minutes") : 90));
        out.add(new Line("time", yes(r, "rules.addedTime") ? "season_laws_added_yes" : "season_laws_added_no"));
        // the table (a league's own)
        if (table) {
            out.add(new Line("table", "season_laws_points", PostwarRules.pointsWin(r),
                    r.has("league.pointsDraw") ? r.getInt("league.pointsDraw") : 1));
            out.add(new Line("table", PostwarRules.tieBreak(r) == PostwarRules.TieBreak.GOAL_DIFFERENCE
                    ? "season_laws_tie_difference" : "season_laws_tie_average"));
            MonthDay deadline = PostwarRules.transferDeadline(r);
            if (deadline != null) {
                out.add(new Line("table", "season_laws_deadline", deadline));
            }
        }
        return out;
    }

    private static Line substitutes(EraProfile.Resolved r) {
        SubstituteReason reason = PostwarRules.substituteReason(r);
        int max = PostwarRules.maxSubstitutes(r);
        return switch (reason) {
        case NONE -> new Line("substitutes", "season_laws_subs_none");
        case GOALKEEPER_INJURY -> new Line("substitutes", "season_laws_subs_keeper", max);
        case INJURY -> new Line("substitutes", "season_laws_subs_injury", max);
        case ANY -> new Line("substitutes", "season_laws_subs_any", max);
        };
    }

    private static String refereeKey(EraProfile.Resolved r) {
        if (yes(r, "rules.refereeFullControl")) {
            return "season_laws_ref_full";
        }
        if (yes(r, "rules.refereeDecisionFinal")) {
            return "season_laws_ref_final";
        }
        if (yes(r, "rules.refereeActsWithoutAppeal")) {
            return "season_laws_ref_acts";
        }
        if (yes(r, "rules.refereeFreeKickWithoutAppeal")) {
            return "season_laws_ref_freekick";
        }
        return "season_laws_ref_appeal";
    }

    private static boolean yes(EraProfile.Resolved r, String param) {
        return r.has(param) && r.getBoolean(param);
    }

    /** The lower-case form of a topic's bundle key, {@code season_laws_topic_<topic>}. */
    public static String topicKey(String topic) {
        return "season_laws_topic_" + topic.toLowerCase(Locale.ROOT);
    }
}
