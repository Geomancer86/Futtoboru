package com.rndmodgames.futtoboru.engine.report;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * PT-C02b: the two or three things that decided a match, per side, read from what the instant result already used
 * (the frozen sheets, {@link TeamStrength}, condition) and stored on the {@link Match} as cause codes
 * ({@code homeWhy}/{@code awayWhy}) when it is recorded, for every match. Pure: no engine change (D40-2).
 * Codes: {@code short:N}, {@code out_of_position:N}, {@code jaded}, {@code stronger}, {@code weaker},
 * {@code regular_missing:<playerId>}, {@code bold_shape}; MOR-03: {@code low_spirits} / {@code good_heart} (the
 * eleven's mean spirits past {@link Spirits#WHY_LOW} / {@link Spirits#WHY_HIGH}). All thresholds are placeholders (D30).
 * <p>
 * WHY-ECS (Council FUT-04, D31): a match the ECS engine played (it has an event log) leads with what was played, read
 * from its stored events and stats: {@code goals:<id>,<id>,og}, {@code decision:<minute>:r|u} (a referee's or the
 * umpires' call that led to a goal), {@code men_lost:N}, {@code chances:<mine>:<theirs>}, {@code possession:<pct>},
 * {@code weather:<Surface ordinal>}, after the wordless marker {@code played}; the pre-match causes follow, shown under
 * "On paper". An instant match keeps its pre-match line alone.
 * <p>
 * ENG-SIGHT-c: {@code sight:<f|d|g>} (or {@code sight:<f|d|g>:held}) when a side adapted its game to fog, unlit
 * patches or dusk by at least {@link #SIGHT_MIN_PERMILLE} ({@link Match#getSightShift}): "in the fog they kept the ball
 * on the ground", or, when "long kicks to the forwards" held it back, "in the fog they kept kicking long, as ordered".
 */
public final class MatchWhy {

    public static final String SHORT = "short";
    public static final String OUT_OF_POSITION = "out_of_position";
    public static final String JADED = "jaded";
    public static final String STRONGER = "stronger";
    public static final String WEAKER = "weaker";
    public static final String REGULAR_MISSING = "regular_missing";
    public static final String BOLD_SHAPE = "bold_shape";
    /** MOR-03: "the men were low" (the eleven's mean spirits under {@code why-low}). */
    public static final String LOW_SPIRITS = "low_spirits";
    /** MOR-03: "the men were in good heart" (the eleven's mean spirits at or over {@code why-high}). */
    public static final String GOOD_HEART = "good_heart";

    /** TAC-08: "the men lost their places for a spell" (familiarity with the tactic well under the neutral point). */
    public static final String LOST_PLACES = "lost_places";
    /** TAC-08: "the forwards' want of understanding" (the forwards' cohesion well under it). */
    public static final String WANT_UNDERSTANDING = "want_understanding";
    /** TAC-08: "the backs and half-backs new to one another" (their cohesion well under it). */
    public static final String NEW_BACKS = "new_backs";
    /** TAC-08: "a settled side" (familiarity and cohesion well over it). */
    public static final String SETTLED = "settled";

    /** WHY-ECS: the played causes (an ECS match only). */
    public static final String GOALS = "goals";
    public static final String DECISION = "decision";
    public static final String MEN_LOST = "men_lost";
    public static final String CHANCES = "chances";
    public static final String POSSESSION = "possession";
    public static final String WEATHER = "weather";
    /** ENG-SIGHT-c: the side adapted its game to what it could not see. */
    public static final String SIGHT = "sight";
    /** ENG-SIGHT-c: the {@code sight:} code's mark of an order that held the shift back. */
    static final String HELD = "held";
    /** ORD-FOG: the {@code sight:} code's order for the murk: "keep it on the ground", "play our usual game". */
    static final String MURK_GROUND = "ground", MURK_USUAL = "usual";
    /** ENG-SIGHT-c: the least shift, in thousandths, that makes a side's adaptation a cause (D30: placeholder). */
    public static final int SIGHT_MIN_PERMILLE = 250;
    /** TAC66-18: {@code step:<setting>:<step>}, the instruction in force when late goals were given away. */
    public static final String STEP = "step";
    /** The first code of an ECS match's list (no words): its other causes are told "on paper". */
    public static final String PLAYED = "played";
    /** TAC66-28: {@code wasted:<cautions>}, the referee's answer to a side that slowed its dead balls with the lead. */
    public static final String WASTED = "wasted";
    /** The kinds read from the played match; every other code is "on paper". */
    public static final Set<String> PLAYED_KINDS = Set.of(PLAYED, GOALS, DECISION, MEN_LOST, CHANCES, POSSESSION,
            WEATHER, SIGHT, WASTED);
    /** An own goal in a {@code goals:} code. */
    static final String OWN_GOAL = "og";
    /** A {@code decision:} the referee gave (else the umpires). */
    static final String REFEREE = "r";
    static final String UMPIRES = "u";
    /** Played causes shown per side (D30: placeholder). */
    public static final int MAX_PLAYED = 4;
    /** More shots than the other side by at least this many before it counts as a cause (D30: placeholder). */
    public static final int CHANCES_MARGIN = 3;
    /** A side's share of the ball, in percent, before it counts as a cause (D30: placeholder). */
    public static final int POSSESSION_MIN = 55;
    /** A decision this many minutes before a goal or less led to it (D30: placeholder). */
    public static final int DECISION_MINUTES = 2;

    /** Causes shown per side. */
    public static final int MAX_CAUSES = 3;
    /** Men out of their places before it counts as a cause (D30: placeholder). */
    public static final int OUT_OF_POSITION_MIN = 2;
    /** Within this share of the stronger side's overall, neither is "the stronger side" (D30: placeholder). */
    public static final double EVEN_MARGIN = 0.03;
    /** A regular: in the eleven in at least this many of the club's last {@link #RECENT} matches (D30: placeholder). */
    public static final int REGULAR_STARTS = 4;
    public static final int RECENT = 5;

    private MatchWhy() {
    }

    /**
     * The facts of one side that the causes are read from; {@code spirits}: -1 low, +1 in good heart, 0 neither
     * ({@link Spirits#why}).
     */
    public record Side(TeamStrength strength, boolean jaded, TeamShape shape, List<Long> regularsMissing,
            int spirits) {

        /** A side whose spirits are no cause. */
        public Side(TeamStrength strength, boolean jaded, TeamShape shape, List<Long> regularsMissing) {
            this(strength, jaded, shape, regularsMissing, 0);
        }
    }

    /** The cause codes of {@code mine} against {@code theirs}, most telling first, at most {@link #MAX_CAUSES}. */
    public static List<String> causes(Side mine, Side theirs) {
        List<String> out = new ArrayList<>();
        TeamStrength ms = mine.strength();
        if (ms != null && ms.men() > 0 && ms.men() < TeamShape.SLOTS) {
            out.add(SHORT + ":" + (TeamShape.SLOTS - ms.men()));
        }
        if (ms != null && ms.outOfPosition() >= OUT_OF_POSITION_MIN) {
            out.add(OUT_OF_POSITION + ":" + ms.outOfPosition());
        }
        if (mine.jaded()) {
            out.add(JADED);
        }
        if (mine.spirits() < 0) {
            out.add(LOW_SPIRITS);
        } else if (mine.spirits() > 0) {
            out.add(GOOD_HEART);
        }
        double m = ms != null ? ms.overall() : 0;
        double t = theirs.strength() != null ? theirs.strength().overall() : 0;
        double top = Math.max(m, t);
        if (top > 0 && Math.abs(m - t) > top * EVEN_MARGIN) {
            out.add(m > t ? STRONGER : WEAKER);
        }
        if (mine.regularsMissing() != null) {
            for (Long id : mine.regularsMissing()) {
                out.add(REGULAR_MISSING + ":" + id);
            }
        }
        if (mine.shape() != null && theirs.shape() != null && boldness(mine.shape()) > boldness(theirs.shape())) {
            out.add(BOLD_SHAPE);
        }
        return out.size() > MAX_CAUSES ? new ArrayList<>(out.subList(0, MAX_CAUSES)) : out;
    }

    /** Stores both sides' causes on a played match from its frozen sheets (before its injuries and condition cost). */
    public static void store(Match match, Club home, Club away) {
        if (match == null || match.getHomeSheet() == null || match.getAwaySheet() == null) {
            return;
        }
        Side h = sideOf(match, home, match.getHomeSheet());
        Side a = sideOf(match, away, match.getAwaySheet());
        List<String> homeWhy = causes(h, a);
        List<String> awayWhy = causes(a, h);
        // TAC-08: familiarity and cohesion, when they mattered, lead the causes on paper
        com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding[] read =
                com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding.decodePair(match.getUnderstanding());
        homeWhy = withUnderstanding(homeWhy, understanding(read[0]));
        awayWhy = withUnderstanding(awayWhy, understanding(read[1]));
        MatchEventLog log = MatchEvents.of(match);
        if (log != null && log.size() > 0) { // WHY-ECS: what the player watched comes first
            MatchStats stats = MatchStats.of(match);
            homeWhy = withPlayed(played(match, log, stats, true), homeWhy);
            awayWhy = withPlayed(played(match, log, stats, false), awayWhy);
        }
        homeWhy = withStep(homeWhy, StepRecords.lateBlame(match.getHomeSheet(), match.getAwayGoalMinutes()));
        awayWhy = withStep(awayWhy, StepRecords.lateBlame(match.getAwaySheet(), match.getHomeGoalMinutes()));
        match.setHomeWhy(homeWhy);
        match.setAwayWhy(awayWhy);
    }

    private static List<String> withStep(List<String> why, String step) {
        if (step == null) {
            return why;
        }
        List<String> out = new ArrayList<>(why);
        out.add(step);
        return out;
    }

    /**
     * TAC-08: the one familiarity or cohesion code of a side, or null when they did not matter: its familiarity with
     * the tactic, then its forwards' cohesion, then its backs' and half-backs' (scored against the catalogue's neutral
     * points), past {@code reportBelow} under it; a side over it in both familiarity and cohesion is a settled one.
     */
    public static String understanding(com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding u) {
        if (u == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Understanding k =
                com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault().understanding();
        double bar = -k.reportBelow();
        double f = com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Understanding.score(u.kickOff(),
                k.neutralFamiliarity());
        double fwd = com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Understanding.score(u.forwards(),
                k.neutralCohesion());
        double back = com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Understanding
                .score((u.backs() + u.halfBacks()) / 2, k.neutralCohesion());
        double side = com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Understanding.score(u.side(),
                k.neutralCohesion());
        if (f < bar) {
            return LOST_PLACES;
        }
        if (fwd < bar) {
            return WANT_UNDERSTANDING;
        }
        if (back < bar) {
            return NEW_BACKS;
        }
        if (f > -bar && side > -bar) {
            return SETTLED;
        }
        return null;
    }

    /** TAC-08: the causes with the understanding code first (at most {@link #MAX_CAUSES}). */
    static List<String> withUnderstanding(List<String> causes, String code) {
        if (code == null) {
            return causes;
        }
        List<String> out = new ArrayList<>();
        out.add(code);
        out.addAll(causes);
        return out.size() > MAX_CAUSES ? new ArrayList<>(out.subList(0, MAX_CAUSES)) : out;
    }

    /** WHY-ECS: the marker, the played causes, then the causes on paper. */
    static List<String> withPlayed(List<String> played, List<String> paper) {
        List<String> out = new ArrayList<>();
        out.add(PLAYED);
        out.addAll(played);
        out.addAll(paper);
        return out;
    }

    /**
     * WHY-ECS: the played causes of one side of an ECS match, most telling first, at most {@link #MAX_PLAYED}: its
     * goals and who made them, a call that led to one, men lost to injury, more chances, more of the ball, the ground
     * it won on. {@code stats} may be null (no chances or possession then).
     */
    public static List<String> played(Match match, MatchEventLog log, MatchStats stats, boolean home) {
        List<String> out = new ArrayList<>();
        if (match == null || log == null) {
            return out;
        }
        Team mine = home ? Team.HOME : Team.AWAY;
        List<MatchEvent> events = log.events();
        List<String> scorers = new ArrayList<>();
        String decision = null;
        for (MatchEvent e : events) {
            if (e.type() != MatchEventType.GOAL || e.side() != mine) {
                continue;
            }
            scorers.add(e.ownGoal() ? OWN_GOAL : String.valueOf(playerId(match, e.actor())));
            if (decision == null) {
                decision = decisionBefore(events, e, mine);
            }
        }
        if (!scorers.isEmpty()) {
            out.add(GOALS + ":" + String.join(",", scorers));
        }
        String sight = sight(match.getSightShift(), home);
        if (sight != null) {
            sight = inTheWeatherOf(sight, log.surface()); // FIX-FH-ENG: the line names the weather the match was played in
            out.add(sight); // ENG-SIGHT-c: how the side played what it could not see, next after its goals
        }
        if (decision != null) {
            out.add(decision);
        }
        for (MatchEvent e : events) {
            if (e.type() == MatchEventType.FULL_TIME && e.wastedTime(mine)) {
                out.add(WASTED + ":" + e.wasteCautions(mine)); // TAC66-28: the referee added time, maybe cautioned
            }
        }
        Set<Integer> lost = new HashSet<>();
        for (MatchEvent e : events) {
            if (e.type() == MatchEventType.INJURY && e.side() == mine && e.severity() >= MatchEvent.PASSENGER) {
                lost.add(e.actor() >= 0 ? e.actor() : -1 - lost.size());
            }
        }
        if (!lost.isEmpty()) {
            out.add(MEN_LOST + ":" + lost.size());
        }
        if (stats != null) {
            int my = stats.value(MatchStats.Row.SHOTS, home);
            int their = stats.value(MatchStats.Row.SHOTS, !home);
            if (my != MatchStats.UNKNOWN && their != MatchStats.UNKNOWN && my - their >= CHANCES_MARGIN) {
                out.add(CHANCES + ":" + my + ":" + their);
            }
            int ball = stats.value(MatchStats.Row.POSSESSION, home);
            if (ball != MatchStats.UNKNOWN && ball >= POSSESSION_MIN && ball <= 100) {
                out.add(POSSESSION + ":" + ball);
            }
        }
        int hg = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
        int ag = match.getAwayGoals() != null ? match.getAwayGoals() : 0;
        boolean won = home ? hg > ag : ag > hg;
        int surface = log.surface();
        if (won && surface > Surface.DRY.ordinal() && surface < Surface.values().length) {
            out.add(WEATHER + ":" + surface);
        }
        return out.size() > MAX_PLAYED ? new ArrayList<>(out.subList(0, MAX_PLAYED)) : out;
    }

    /** FIX-FH-ENG: the {@code sight:} cause marks of a fog thickened by rain or by frost (the match's own weather). */
    static final char MIST_RAIN = 'r', MIST_FROST = 'z';

    /**
     * FIX-FH-ENG: the day's "fog" is the mist of its weather (ViewWeather.fog: rain or frost on the ground), so a
     * {@code sight:f} code of a wet, muddy or frozen match is re-marked to name that weather, never a fog the venue
     * line does not show. One source of truth: the surface the match stored.
     */
    static String inTheWeatherOf(String sightCode, int surface) {
        if (sightCode == null || !sightCode.startsWith(SIGHT + ":f")) {
            return sightCode;
        }
        Surface ground = surface > Surface.DRY.ordinal() && surface < Surface.values().length
                ? Surface.values()[surface] : null;
        if (ground == null) {
            return sightCode;
        }
        char mark = ground == Surface.FROZEN ? MIST_FROST : MIST_RAIN;
        return SIGHT + ":" + mark + sightCode.substring((SIGHT + ":f").length());
    }

    /**
     * ENG-SIGHT-c: the {@code sight:} code of one side from the match's stored adaptation, or null when it adapted by
     * less than {@link #SIGHT_MIN_PERMILLE} (or not at all).
     */
    static String sight(String shift, boolean home) {
        com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.Shift s =
                com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.decode(shift, home);
        if (s == null || s.permille() < SIGHT_MIN_PERMILLE) {
            return null;
        }
        // ORD-FOG: the secretary's order for the murk, when one was given, names the why
        return SIGHT + ":" + s.cause().code + switch (s.order()) {
            case GROUND -> ":" + MURK_GROUND;
            case USUAL -> ":" + MURK_USUAL;
            case CAPTAIN -> s.held() ? ":" + HELD : "";
        };
    }

    /**
     * The call that led to {@code goal} of {@code mine}, as a {@code decision:} code, or null: a disputed goal that
     * stood, a penalty scored, or a free kick given its way (a foul by the other side, an offside upheld) up to
     * {@link #DECISION_MINUTES} before it.
     */
    private static String decisionBefore(List<MatchEvent> events, MatchEvent goal, Team mine) {
        for (MatchEvent e : events) {
            if (e.tick() > goal.tick()) {
                break;
            }
            if (e.side() == null || e.type() == null || e.minute() < goal.minute() - DECISION_MINUTES) {
                continue;
            }
            boolean led = switch (e.type()) {
                case DISPUTED_GOAL -> e.goalStood() && e.minute() >= goal.minute() - 1
                        && (e.goalStood() == e.given() ? e.side() : e.side().other()) == mine;
                case PENALTY -> e.side() == mine && e.penaltyResult() == MatchEvent.PENALTY_SCORED;
                case FOUL -> e.given() && e.side() == mine.other();
                case OFFSIDE_APPEAL -> e.given() && e.side() == mine;
                default -> false;
            };
            if (led) {
                boolean referee = e.type() == MatchEventType.PENALTY || e.refereeCalled();
                return DECISION + ":" + goal.minute() + ":" + (referee ? REFEREE : UMPIRES);
            }
        }
        return null;
    }

    /** The player id in the kick-off sheet slot a ref names, 0 when unknown. */
    private static long playerId(Match match, int ref) {
        Team team = MatchEvent.refTeam(ref);
        int slot = MatchEvent.refSlot(ref);
        TeamSheet sheet = team == null ? null : team == Team.HOME ? match.getHomeSheet() : match.getAwaySheet();
        Long id = sheet != null && slot >= 0 && slot < TeamShape.SLOTS ? sheet.getPlayerId(slot) : null;
        return id != null ? id : 0L;
    }

    private static Side sideOf(Match match, Club club, TeamSheet sheet) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> men = new ArrayList<>();
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                men.add(p);
            }
        }
        List<Long> missing = new ArrayList<>();
        for (Long id : regulars(club, match)) {
            if (squad.containsKey(id) && !sheet.isSelected(id)) {
                missing.add(id);
            }
        }
        return new Side(TeamStrength.of(sheet, squad), Training.isJaded(men, TrainingRules.of(DatabaseLoader.getInstance())), sheet.getShape(), missing,
                Spirits.why(men));
    }

    /** The men in the club's eleven in {@link #REGULAR_STARTS} or more of its last {@link #RECENT} matches before this one. */
    static List<Long> regulars(Club club, Match match) {
        List<Long> out = new ArrayList<>();
        if (club == null || club.getId() == null || club.getPlayedMatches() == null) {
            return out;
        }
        List<Match> before = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m != match && (m.getId() == null || !m.getId().equals(match.getId()))
                    && m.getMatchDateTime() != null && sheetOf(m, club) != null) {
                before.add(m);
            }
        }
        if (before.size() < REGULAR_STARTS) {
            return out;
        }
        before.sort(Comparator.comparing(Match::getMatchDateTime));
        Map<Long, Integer> starts = new HashMap<>();
        for (Match m : before.subList(Math.max(0, before.size() - RECENT), before.size())) {
            for (Long id : sheetOf(m, club).selectedIds()) {
                starts.merge(id, 1, Integer::sum);
            }
        }
        starts.forEach((id, n) -> {
            if (n >= REGULAR_STARTS) {
                out.add(id);
            }
        });
        out.sort(Comparator.naturalOrder());
        return out;
    }

    private static TeamSheet sheetOf(Match m, Club club) {
        return club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet()
                : club.getId().equals(m.getAwayClubId()) ? m.getAwaySheet() : null;
    }

    /** How forward-heavy a shape is (the 1888 attacking shapes first). */
    private static int boldness(TeamShape shape) {
        return switch (shape) {
            case ONE_TWO_SEVEN -> 2;
            case TWO_TWO_SIX, ONE_THREE_SIX -> 1;
            default -> 0;
        };
    }

    /**
     * "three men out of their places; a tired eleven; they were the stronger side": the codes in words, or null when
     * there are none. {@code nameOf} gives a player's name from his id (a regular who was missing).
     */
    public static String line(List<String> codes, Function<Long, String> nameOf) {
        if (codes == null || codes.isEmpty()) {
            return null;
        }
        List<String> played = new ArrayList<>();
        List<String> paper = new ArrayList<>();
        boolean labelled = false; // WHY-ECS: an ECS match tells its causes before the kick-off "on paper"
        for (String code : codes) {
            if (code != null && isPlayed(code)) {
                labelled = true;
                String text = playedText(code, nameOf);
                if (text != null) {
                    played.add(text);
                }
            }
        }
        for (String code : codes) {
            if (code != null && !isPlayed(code)) {
                String text = text(code, nameOf, labelled);
                if (text != null) {
                    paper.add(text);
                }
            }
        }
        String sep = LanguageModLoader.getValue("match_why_separator");
        if (!labelled) {
            return paper.isEmpty() ? null : String.join(sep, paper);
        }
        if (paper.isEmpty()) {
            return played.isEmpty() ? null : String.join(sep, played);
        }
        if (played.isEmpty()) {
            return LanguageModLoader.format("match_why_paper_only", String.join(sep, paper));
        }
        // WHY-ECS: what was played first, then the causes before the kick-off under "On paper"
        return LanguageModLoader.format("match_why_with_paper", String.join(sep, played), String.join(sep, paper));
    }

    /** WHY-ECS: true for a code read from the played match (not from the sheets before it). */
    public static boolean isPlayed(String code) {
        int colon = code.indexOf(':');
        return PLAYED_KINDS.contains(colon < 0 ? code : code.substring(0, colon));
    }

    private static String playedText(String code, Function<Long, String> nameOf) {
        String[] parts = code.split(":");
        String arg = parts.length > 1 ? parts[1] : null;
        switch (parts[0]) {
        case GOALS:
            return arg == null ? null : goalsText(arg, nameOf);
        case DECISION:
            if (parts.length < 3) {
                return null;
            }
            String minute = GameFormat.integer(parse(arg));
            return REFEREE.equals(parts[2]) ? LanguageModLoader.format("match_why_decision_referee", minute)
                    : LanguageModLoader.format("match_why_decision_umpires", minute);
        case MEN_LOST:
            long n = parse(arg);
            return n <= 0 ? null : n == 1 ? LanguageModLoader.getValue("match_why_men_lost_one")
                    : LanguageModLoader.format("match_why_men_lost", GameFormat.integer(n));
        case CHANCES:
            return parts.length < 3 ? null : LanguageModLoader.format("match_why_chances",
                    GameFormat.integer(parse(arg)), GameFormat.integer(parse(parts[2])));
        case WASTED: {
            long cautions = arg == null ? 0 : parse(arg);
            return cautions <= 0 ? LanguageModLoader.getValue("match_why_wasted")
                    : LanguageModLoader.format("match_why_wasted_cautioned", GameFormat.integer(cautions));
        }
        case POSSESSION:
            return arg == null ? null : LanguageModLoader.format("match_why_possession", GameFormat.integer(parse(arg)));
        case WEATHER:
            int s = (int) parse(arg);
            Surface ground = s > Surface.DRY.ordinal() && s < Surface.values().length ? Surface.values()[s] : null;
            if (ground == null) {
                return null;
            }
            return switch (ground) {
                case WET -> LanguageModLoader.getValue("match_why_weather_wet");
                case MUDDY -> LanguageModLoader.getValue("match_why_weather_muddy");
                case FROZEN -> LanguageModLoader.getValue("match_why_weather_frozen");
                default -> null;
            };
        case SIGHT:
            if (arg != null && !arg.isEmpty() && (arg.charAt(0) == MIST_RAIN || arg.charAt(0) == MIST_FROST)) {
                String word = LanguageModLoader.getValue(arg.charAt(0) == MIST_FROST
                        ? "match_why_sight_word_frost" : "match_why_sight_word_rain");
                String order = parts.length > 2 ? parts[2] : "";
                return LanguageModLoader.format(MURK_GROUND.equals(order) ? "match_why_sight_mist_ground"
                        : MURK_USUAL.equals(order) ? "match_why_sight_mist_usual"
                        : HELD.equals(order) ? "match_why_sight_mist_held" : "match_why_sight_mist", word);
            }
            com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.Cause cause = arg == null || arg.isEmpty() ? null
                    : com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.Cause.of(arg.charAt(0));
            if (cause == null) {
                return null;
            }
            boolean held = parts.length > 2 && HELD.equals(parts[2]);
            if (parts.length > 2 && MURK_GROUND.equals(parts[2])) { // ORD-FOG
                return LanguageModLoader.getValue(switch (cause) {
                    case FOG -> "match_why_sight_fog_ground";
                    case DARK -> "match_why_sight_dark_ground";
                    case DUSK -> "match_why_sight_dusk_ground";
                });
            }
            if (parts.length > 2 && MURK_USUAL.equals(parts[2])) {
                return LanguageModLoader.getValue(switch (cause) {
                    case FOG -> "match_why_sight_fog_usual";
                    case DARK -> "match_why_sight_dark_usual";
                    case DUSK -> "match_why_sight_dusk_usual";
                });
            }
            return LanguageModLoader.getValue(switch (cause) {
                case FOG -> held ? "match_why_sight_fog_held" : "match_why_sight_fog";
                case DARK -> held ? "match_why_sight_dark_held" : "match_why_sight_dark";
                case DUSK -> held ? "match_why_sight_dusk_held" : "match_why_sight_dusk";
            });
        default:
            return null;
        }
    }

    /** "goals from Goodall (2), Ross, an own goal" */
    private static String goalsText(String list, Function<Long, String> nameOf) {
        Map<String, Integer> byName = new LinkedHashMap<>();
        int own = 0;
        int unnamed = 0;
        for (String id : list.split(",")) {
            if (id.isBlank()) {
                continue;
            }
            if (OWN_GOAL.equals(id)) {
                own++;
                continue;
            }
            long pid = parse(id);
            String name = pid != 0 && nameOf != null ? nameOf.apply(pid) : null;
            if (name == null) {
                unnamed++;
            } else {
                byName.merge(name, 1, Integer::sum);
            }
        }
        List<String> who = new ArrayList<>();
        byName.forEach((name, n) -> who.add(n == 1 ? name
                : LanguageModLoader.format("match_why_goal_brace", name, GameFormat.integer(n))));
        if (unnamed > 0) {
            who.add(unnamed == 1 ? LanguageModLoader.getValue("match_why_goal_unnamed_one")
                    : LanguageModLoader.format("match_why_goal_unnamed", GameFormat.integer(unnamed)));
        }
        if (own > 0) {
            who.add(own == 1 ? LanguageModLoader.getValue("match_why_own_goal_one")
                    : LanguageModLoader.format("match_why_own_goal", GameFormat.integer(own)));
        }
        return who.isEmpty() ? null : LanguageModLoader.format("match_why_goals",
                String.join(LanguageModLoader.getValue("match_why_list_separator"), who));
    }

    private static String text(String code, Function<Long, String> nameOf, boolean onPaper) {
        int colon = code.indexOf(':');
        String kind = colon < 0 ? code : code.substring(0, colon);
        String arg = colon < 0 ? null : code.substring(colon + 1);
        switch (kind) {
        case SHORT:
            return parse(arg) == 1 ? LanguageModLoader.getValue("match_why_short_one")
                    : LanguageModLoader.format("match_why_short", GameFormat.integer(parse(arg)));
        case OUT_OF_POSITION:
            return LanguageModLoader.format("match_why_out_of_position", GameFormat.integer(parse(arg)));
        case JADED:
            return LanguageModLoader.getValue("match_why_jaded");
        case LOW_SPIRITS:
            return LanguageModLoader.getValue("match_why_low_spirits");
        case GOOD_HEART:
            return LanguageModLoader.getValue("match_why_good_heart");
        case STRONGER:
            return LanguageModLoader.getValue("match_why_stronger");
        case WEAKER:
            return LanguageModLoader.getValue(onPaper ? "match_why_weaker_paper" : "match_why_weaker");
        case REGULAR_MISSING:
            String name = nameOf != null ? nameOf.apply(parse(arg)) : null;
            return name != null ? LanguageModLoader.format("match_why_regular_missing", name)
                    : LanguageModLoader.getValue("match_why_regular_missing_unnamed");
        case STEP: {
            String[] sp = arg == null ? new String[0] : arg.split(":");
            String key = sp.length < 2 ? null : StepRecords.labelKey(sp[0], sp[1]);
            return key == null ? null
                    : LanguageModLoader.format("match_why_step_late", LanguageModLoader.getValue(key));
        }
        case BOLD_SHAPE:
            return LanguageModLoader.getValue("match_why_bold_shape");
        case LOST_PLACES:
            return LanguageModLoader.getValue("match_why_lost_places");
        case WANT_UNDERSTANDING:
            return LanguageModLoader.getValue("match_why_want_understanding");
        case NEW_BACKS:
            return LanguageModLoader.getValue("match_why_new_backs");
        case SETTLED:
            return LanguageModLoader.getValue("match_why_settled");
        default:
            return null;
        }
    }

    private static long parse(String arg) {
        try {
            return arg == null ? 0 : Long.parseLong(arg);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
