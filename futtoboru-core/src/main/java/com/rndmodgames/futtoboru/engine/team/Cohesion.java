package com.rndmodgames.futtoboru.engine.team;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TAC-07 (Tactics Core §5.3, producer C4/C7): cohesion, "these men know each other". Per club a sparse symmetric
 * matrix of how well each pair of its men understand one another (0..100), grown by the minutes they share on the
 * field, weighted by how near their places were in that match, plus a bonus for shared success. The 1888-89 basis:
 * "the continual chopping and changing of playing men out of their proper positions" (1889); backs who "play together
 * as it were by instinct" (Shearman 1888); combined marking fails "when players are new to one another" (Walters).
 *
 * <p>TAC-08: {@link #reading} and {@link #pairsBySlot} feed the match engines (through
 * {@code engine.team.Understanding}); a club that never played is {@link #seed}ed at its first match. No draws: the
 * update is a pure function of the played match.
 *
 * <p>The value of a pair grows concavely ({@code v += (100 - v)(1 - e^(-RATE w))}, w = the match's weight for the
 * pair), so most of it comes early: about 5-6 full matches as neighbours "know each other", 12-15 "by instinct". It
 * decays when the pair is apart with a half-life of {@link #HALF_LIFE_MATCHES} of the club's matches (about ten weeks of
 * match days; the summer costs nothing), and a new man starts at zero with everyone (pairs of men no longer in the
 * squad are dropped). A man out of his proper position counts at reduced weight, and lowers his line's reading.
 * Every number is a {@code placeholder} (D30).
 *
 * <p>Saved compactly in {@link SaveGame#getCohesion()}, one text per club id: {@code m;a,b,v,l;...} with {@code m} the
 * club's matches counted, then each pair (ids {@code a < b}), its value in tenths and the club match it was last
 * updated at. Pairs fading under {@link #PRUNE_BELOW} go, and at most {@link #MAX_PAIRS} are kept.
 */
public final class Cohesion {

    /** placeholder (D30): pair weight of neighbours on the field (wing pairs, back pair, half-back line...) */
    public static final double NEIGHBOUR = 1.0;
    /** placeholder (D30): pair weight of two men in the same line who are not neighbours */
    public static final double SAME_LINE = 0.5;
    /** placeholder (D30): pair weight of any other two men of the eleven */
    public static final double OTHER = 0.1;
    /** placeholder (D30): growth rate per full match at weight 1 */
    public static final double RATE = 0.12;
    /** placeholder (D30): extra weight per goal scored by the side while both were on (times the pair weight) */
    public static final double GOAL_BONUS = 0.05;
    /** placeholder (D30): extra weight for a win (times the pair weight) */
    public static final double WIN_BONUS = 0.15;
    /** placeholder (D30): extra weight for the passer and the scorer of a goal (ECS events) */
    public static final double ASSIST_BONUS = 0.3;
    /** placeholder (D30): the club matches over which an unused pair loses half its value (~10 weeks of match days) */
    public static final double HALF_LIFE_MATCHES = 10;
    /** placeholder (D30): weight of a man in another position of his own line (an inside right at centre) */
    public static final double SAME_LINE_FIT = 0.75;
    /** placeholder (D30): weight of a man in another line (a forward at half back) */
    public static final double OTHER_LINE_FIT = 0.5;
    /** a pair fading under this is dropped from the save */
    public static final double PRUNE_BELOW = 0.5;
    /** at most this many pairs are kept per club (the strongest) */
    public static final int MAX_PAIRS = 300;
    /** a match without its own length lasts this long */
    static final int MINUTES = 90;

    /** placeholder (D30): the four cuts of the five words and stars (new, acquainted, finding, know, instinct) */
    public static final double[] STAR_CUTS = { 20, 40, 55, 80 };

    /** The lines read for a side (C4: line cohesion). */
    public enum Line {
        KEEPER_BACKS("cohesion_line_keeper_backs"),
        BACKS("cohesion_line_backs"),
        HALF_BACKS("cohesion_line_half_backs"),
        FORWARDS("cohesion_line_forwards");

        private final String key;

        Line(String key) {
            this.key = key;
        }

        /** the bundle key of the line's name */
        public String key() {
            return key;
        }
    }

    /** The five words, worst first. */
    public enum Word {
        NEW("cohesion_word_new"),
        ACQUAINTED("cohesion_word_acquainted"),
        FINDING("cohesion_word_finding"),
        KNOW("cohesion_word_know"),
        INSTINCT("cohesion_word_instinct");

        private final String key;

        Word(String key) {
            this.key = key;
        }

        /** the bundle key of the word */
        public String key() {
            return key;
        }
    }

    /** A pair of men (ids, {@code a < b}). */
    public record Pair(long a, long b) implements Comparable<Pair> {

        /** @return the pair of two ids in either order */
        public static Pair of(long x, long y) {
            return x <= y ? new Pair(x, y) : new Pair(y, x);
        }

        @Override
        public int compareTo(Pair o) {
            int c = Long.compare(a, o.a);
            return c != 0 ? c : Long.compare(b, o.b);
        }
    }

    /**
     * A side's understanding for an eleven in its places: each line's value (absent when the shape has no pair in
     * it), the side's, and the neighbour pairs that are new to each other (under the first cut).
     */
    public record Reading(Map<Line, Double> lines, double side, List<Pair> newPairs) {
    }

    /** One club's matrix: the club's matches counted, and per pair its value and the match it was last updated at. */
    static final class Book {
        int matches;
        final TreeMap<Pair, double[]> pairs = new TreeMap<>();

        /** @return the pair's value now, decayed since it was last updated */
        double value(Pair p) {
            double[] e = pairs.get(p);
            return e == null ? 0 : decayed(e[0], matches - (int) e[1]);
        }
    }

    private Cohesion() {
    }

    // ------------------------------------------------------------------------------------------------- update

    /** After a played match (both engines, every club, friendlies and practice matches too): both sides learn. */
    public static void afterMatch(SaveGame game, Match match) {
        if (game == null || match == null || !Boolean.TRUE.equals(match.getIsPlayed())) {
            return;
        }
        List<int[]> assists = assists(match);
        side(game, match, true, assists);
        side(game, match, false, assists);
    }

    private static void side(SaveGame game, Match match, boolean home, List<int[]> assists) {
        Club club = game.getClubById(home ? match.getHomeClubId() : match.getAwayClubId());
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        if (club == null || club.getId() == null || sheet == null) {
            return;
        }
        int length = length(match);
        int goalsFor = nz(home ? match.getHomeGoals() : match.getAwayGoals());
        int goalsAgainst = nz(home ? match.getAwayGoals() : match.getHomeGoals());
        List<Integer> goalMinutes = home ? match.getHomeGoalMinutes() : match.getAwayGoalMinutes();
        Map<Long, BitSet> on = onField(match, home, sheet, length, TeamSheets.squadById(club));
        List<Pair> assistPairs = new ArrayList<>();
        Team team = home ? Team.HOME : Team.AWAY;
        for (int[] e : assists) {
            if (MatchEvent.refTeam(e[0]) == team && e[1] >= 0 && e[1] < TeamShape.SLOTS && e[2] >= 0
                    && e[2] < TeamShape.SLOTS) {
                Long a = sheet.getPlayerId(e[1]);
                Long b = sheet.getPlayerId(e[2]);
                if (a != null && b != null && !a.equals(b)) {
                    assistPairs.add(Pair.of(a, b));
                }
            }
        }
        update(game, club, sheet, on, length, goalsFor > goalsAgainst, goalMinutes, goalsFor, assistPairs);
    }

    /**
     * The learning of one side's match (package-visible for the tests): the club's match count goes up, every pair of
     * the eleven grows by its shared minutes, place weight, fit and shared success, pairs of men who left are dropped.
     *
     * @param on          minutes each man was on the field (bit i = minute i+1), by player id
     * @param goalMinutes the side's goal minutes (1..length), may be shorter than {@code goals}
     */
    static void update(SaveGame game, Club club, TeamSheet sheet, Map<Long, BitSet> on, int length, boolean won,
            List<Integer> goalMinutes, int goals, List<Pair> assistPairs) {
        Book book = load(game, club);
        int now = book.matches + 1; // values are read decayed to the last match, then stamped with this one
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Long a = sheet.getPlayerId(i);
            if (a == null || !squad.containsKey(a)) {
                continue;
            }
            for (int j = i + 1; j < TeamShape.SLOTS; j++) {
                Long b = sheet.getPlayerId(j);
                if (b == null || b.equals(a) || !squad.containsKey(b)) {
                    continue;
                }
                double near = weight(sheet.getShape(), i, j);
                BitSet both = (BitSet) on.getOrDefault(a, new BitSet()).clone();
                both.and(on.getOrDefault(b, new BitSet()));
                int shared = both.cardinality();
                if (shared <= 0) {
                    continue;
                }
                double fit = fit(squad.get(a), sheet.position(i)) * fit(squad.get(b), sheet.position(j));
                int together = 0;
                for (int g = 0; g < goals; g++) {
                    Integer m = goalMinutes != null && g < goalMinutes.size() ? goalMinutes.get(g) : null;
                    if (m != null ? both.get(Math.max(0, Math.min(length, m) - 1)) : shared >= length) {
                        together++;
                    }
                }
                Pair pair = Pair.of(a, b);
                double w = near * fit * shared / (double) MINUTES
                        + near * (GOAL_BONUS * together + (won ? WIN_BONUS : 0))
                        + ASSIST_BONUS * Collections.frequency(assistPairs, pair);
                double v = book.value(pair);
                v = grow(v, w);
                book.pairs.put(pair, new double[] { Math.round(v * 10) / 10.0, now });
            }
        }
        book.matches = now;
        store(game, club, book, squad.keySet());
    }

    /** @return {@code v} after a match of weight {@code w}: concave, never above 100 */
    public static double grow(double v, double w) {
        if (w <= 0) {
            return v;
        }
        return Math.min(100, v + (100 - v) * (1 - StrictMath.exp(-RATE * w)));
    }

    /** @return {@code v} after {@code matches} club matches apart (half-life {@link #HALF_LIFE_MATCHES}) */
    public static double decayed(double v, int matches) {
        if (matches <= 0) {
            return v;
        }
        return v * StrictMath.pow(0.5, matches / HALF_LIFE_MATCHES);
    }

    /** @return how much a man counts in a place: 1 in his own position, less out of it (unknown position: 1) */
    public static double fit(Player p, Position place) {
        if (p == null || p.getPosition() == null || place == null || p.getPosition().fits(place)) {
            // TAC65-04: the nearest v2 place is his own (a half-back as wing-half); a full-back as centre-half is not
            return 1.0;
        }
        return p.getPosition().getLine() == place.getLine() ? SAME_LINE_FIT : OTHER_LINE_FIT;
    }

    // ---------------------------------------------------------------------------------------------- the field

    /**
     * How near two places of a shape are (slots {@code i}, {@code j}): {@link #NEIGHBOUR} for the keeper and his backs,
     * the back pair, the half-back line, the centre half with the inside forwards and centre(s), and forwards side by
     * side (the wing pairs, inside and centre); {@link #SAME_LINE} for the rest of a line; {@link #OTHER} otherwise.
     */
    public static double weight(TeamShape shape, int i, int j) {
        if (neighbours(shape, i, j)) {
            return NEIGHBOUR;
        }
        return shape.slot(i).getLine() == shape.slot(j).getLine() ? SAME_LINE : OTHER;
    }

    /** @return true when places {@code i} and {@code j} of the shape are neighbours on the field */
    public static boolean neighbours(TeamShape shape, int i, int j) {
        if (i == j) {
            return false;
        }
        Position a = shape.slot(i);
        Position b = shape.slot(j);
        Position.Line la = a.getLine();
        Position.Line lb = b.getLine();
        if (la == Position.Line.GOAL || lb == Position.Line.GOAL) {
            return la == Position.Line.BACK || lb == Position.Line.BACK;
        }
        if (la == lb && (la == Position.Line.BACK || la == Position.Line.HALF)) {
            return true;
        }
        if (la == Position.Line.FORWARD && lb == Position.Line.FORWARD) {
            return Math.abs(forwardOrder(a) - forwardOrder(b)) <= 1;
        }
        if (la == Position.Line.HALF && lb == Position.Line.FORWARD) {
            return isCentreHalf(shape, i) && inner(b);
        }
        if (lb == Position.Line.HALF && la == Position.Line.FORWARD) {
            return isCentreHalf(shape, j) && inner(a);
        }
        return false;
    }

    /** right wing 0, inside right 1, centre 2, inside left 3, left wing 4 (two centres are side by side) */
    private static int forwardOrder(Position p) {
        return switch (p) {
            case RIGHT_WING -> 0;
            case INSIDE_RIGHT -> 1;
            case CENTRE_FORWARD, STRIKER -> 2;
            case INSIDE_LEFT -> 3;
            default -> 4;
        };
    }

    private static boolean inner(Position p) {
        return p == Position.INSIDE_RIGHT || p == Position.CENTRE_FORWARD || p == Position.STRIKER
                || p == Position.INSIDE_LEFT;
    }

    /** @return true when slot {@code s} is the middle one of an odd half-back line (the centre half) */
    static boolean isCentreHalf(TeamShape shape, int s) {
        List<Integer> halves = new ArrayList<>();
        for (int k = 0; k < TeamShape.SLOTS; k++) {
            if (shape.slot(k).getLine() == Position.Line.HALF) {
                halves.add(k);
            }
        }
        return halves.size() % 2 == 1 && halves.get(halves.size() / 2) == s;
    }

    /** @return the line of a pair of places, or null when the pair is in none of the read lines */
    static Line lineOf(TeamShape shape, int i, int j) {
        Position.Line a = shape.slot(i).getLine();
        Position.Line b = shape.slot(j).getLine();
        if ((a == Position.Line.GOAL && b == Position.Line.BACK) || (b == Position.Line.GOAL && a == Position.Line.BACK)) {
            return Line.KEEPER_BACKS;
        }
        if (a != b) {
            return null;
        }
        return switch (a) {
            case BACK -> Line.BACKS;
            case HALF -> Line.HALF_BACKS;
            case FORWARD -> Line.FORWARDS;
            default -> null;
        };
    }

    // -------------------------------------------------------------------------------------------- the minutes

    /** @return the match's length in minutes (an abandoned match stops early) */
    static int length(Match match) {
        Integer at = match.getAbandonedAtMinute();
        return at != null && at > 0 && at < MINUTES ? at : MINUTES;
    }

    /**
     * The minutes each man of the frozen sheet was on the field: the whole match, less the time off for a man carried
     * off (until he came back on), whose injury got worse, who was taken off at the interval, or sent off (ECS).
     */
    static Map<Long, BitSet> onField(Match match, boolean home, TeamSheet sheet, int length,
            Map<Long, Player> squad) {
        Map<Long, BitSet> on = new HashMap<>();
        Map<Long, Long> byPerson = new HashMap<>();
        for (Player p : squad.values()) {
            if (p.getPerson() != null && p.getPerson().getId() != null) {
                byPerson.put(p.getPerson().getId(), p.getId());
            }
        }
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null) {
                BitSet b = new BitSet(length);
                b.set(0, length);
                on.put(id, b);
            }
        }
        List<MatchInjury> hurt = home ? match.getHomeInjuries() : match.getAwayInjuries();
        if (hurt != null) {
            for (MatchInjury i : hurt) {
                BitSet b = i == null || i.getPersonId() == null ? null : on.get(byPerson.get(i.getPersonId()));
                if (b == null || i.getMinute() == null) {
                    continue;
                }
                if (i.getKindEnum() == InjuryKind.CARRIED_OFF) {
                    int back = i.getReturnedMinute() != null ? Math.min(length, i.getReturnedMinute()) : length;
                    clear(b, i.getMinute(), back);
                }
                if (i.getCallEnum() == HurtCall.SHORT || i.getCallEnum() == HurtCall.SUBSTITUTE) {
                    clear(b, MINUTES / 2, length);
                }
                if (i.getWorsenedMinute() != null) {
                    clear(b, i.getWorsenedMinute(), length);
                }
            }
        }
        MatchEventLog log = eventLog(match);
        if (log != null) {
            Team team = home ? Team.HOME : Team.AWAY;
            for (MatchEvent e : log.of(MatchEventType.SENDING_OFF)) {
                int slot = MatchEvent.refSlot(e.actor());
                if (MatchEvent.refTeam(e.actor()) == team && slot >= 0 && slot < TeamShape.SLOTS) {
                    Long id = sheet.getPlayerId(slot);
                    BitSet b = id != null ? on.get(id) : null;
                    if (b != null) {
                        clear(b, e.minute(), length);
                    }
                }
            }
        }
        return on;
    }

    /** off from minute {@code from} (1-based, he played it) to {@code to} */
    private static void clear(BitSet b, int from, int to) {
        int lo = Math.max(0, from);
        int hi = Math.max(lo, to);
        b.clear(lo, hi);
    }

    private static MatchEventLog eventLog(Match match) {
        try {
            return com.rndmodgames.futtoboru.engine.report.MatchEvents.of(match);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * ECS: the passer and the scorer of each goal, read from the event log: the last pass settled before a goal (in
     * the same passage of play), found by the scorer, of his side. Each entry is {scorer ref, passer slot, scorer
     * slot}. Empty for the instant result (no events).
     */
    static List<int[]> assists(Match match) {
        List<int[]> out = new ArrayList<>();
        MatchEventLog log = eventLog(match);
        if (log == null) {
            return out;
        }
        List<MatchEvent> events = log.events();
        for (int k = 0; k < events.size(); k++) {
            MatchEvent g = events.get(k);
            if (g.type() != MatchEventType.GOAL || g.ownGoal() || g.actor() < 0) {
                continue;
            }
            for (int p = k - 1; p >= 0; p--) {
                MatchEvent e = events.get(p);
                if (e.type() == MatchEventType.GOAL || e.type() == MatchEventType.KICK_OFF) {
                    break;
                }
                if (e.type() == MatchEventType.PASS) {
                    if ((e.data() & MatchEvent.PASS_FOUND) != 0 && e.other() == g.actor() && e.actor() >= 0
                            && e.actor() != g.actor() && MatchEvent.refTeam(e.actor()) == MatchEvent.refTeam(g.actor())) {
                        out.add(new int[] { g.actor(), MatchEvent.refSlot(e.actor()), MatchEvent.refSlot(g.actor()) });
                    }
                    break;
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ reading

    /** @return the understanding of two men of {@code club} now (0..100; 0 when they never played together) */
    public static double pair(SaveGame game, Club club, Long a, Long b) {
        if (game == null || club == null || a == null || b == null || a.equals(b)) {
            return 0;
        }
        return load(game, club).value(Pair.of(a, b));
    }

    /** @return how many pairs {@code club} keeps (tests, save size) */
    public static int pairCount(SaveGame game, Club club) {
        return load(game, club).pairs.size();
    }

    /**
     * The read-only accessor (for TAC-08, neutral to results now): each line's understanding for {@code sheet}'s
     * eleven in its places, and the side's: the mean over the line's neighbour pairs, each pair's value times both
     * men's {@link #fit} in their places (a man out of his proper position lowers his line); an empty place counts 0.
     */
    public static Reading reading(SaveGame game, Club club, TeamSheet sheet) {
        Map<Line, Double> lines = new EnumMap<>(Line.class);
        if (game == null || club == null || sheet == null) {
            return new Reading(lines, 0, List.of());
        }
        Book book = load(game, club);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        TeamShape shape = sheet.getShape();
        Map<Line, double[]> sums = new EnumMap<>(Line.class);
        double sideSum = 0;
        int sideCount = 0;
        List<Pair> fresh = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            for (int j = i + 1; j < TeamShape.SLOTS; j++) {
                if (!neighbours(shape, i, j)) {
                    continue;
                }
                Long a = sheet.getPlayerId(i);
                Long b = sheet.getPlayerId(j);
                double v = 0;
                if (a != null && b != null && !a.equals(b)) {
                    Pair pair = Pair.of(a, b);
                    double raw = book.value(pair);
                    v = raw * fit(squad.get(a), shape.slot(i)) * fit(squad.get(b), shape.slot(j));
                    if (raw < STAR_CUTS[0] && !fresh.contains(pair)) {
                        fresh.add(pair);
                    }
                }
                Line line = lineOf(shape, i, j);
                if (line != null) {
                    double[] s = sums.computeIfAbsent(line, k -> new double[2]);
                    s[0] += v;
                    s[1]++;
                }
                sideSum += v;
                sideCount++;
            }
        }
        for (Map.Entry<Line, double[]> e : sums.entrySet()) {
            lines.put(e.getKey(), e.getValue()[0] / e.getValue()[1]);
        }
        return new Reading(lines, sideCount > 0 ? sideSum / sideCount : 0, fresh);
    }

    /** TAC-08: true when the club has a matrix in the save (it has played, or was seeded). */
    public static boolean hasBook(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return false;
        }
        String text = game.getCohesion().get(String.valueOf(club.getId()));
        return text != null && !text.isEmpty();
    }

    /**
     * TAC-08: the start of a club that has never played in this game: every pair of {@code ids} (its first eleven)
     * at {@code value} (the 1888 clubs had played together before the League). Nothing happens when the club already
     * has a matrix. No draws.
     */
    public static void seed(SaveGame game, Club club, List<Long> ids, double value) {
        if (game == null || club == null || club.getId() == null || ids == null || hasBook(game, club)) {
            return;
        }
        Book book = new Book();
        double v = Math.max(0, Math.min(100, value));
        for (int i = 0; i < ids.size(); i++) {
            for (int j = i + 1; j < ids.size(); j++) {
                Long a = ids.get(i);
                Long b = ids.get(j);
                if (a != null && b != null && !a.equals(b)) {
                    book.pairs.put(Pair.of(a, b), new double[] { Math.round(v * 10) / 10.0, 0 });
                }
            }
        }
        store(game, club, book, TeamSheets.squadById(club).keySet());
    }

    /**
     * TAC-08: the understanding of each pair of {@code sheet}'s places, 0..1, as {@code [i * SLOTS + j]} (symmetric,
     * 0 on the diagonal and for an empty place): the pair's value times both men's {@link #fit} in their places.
     */
    public static double[] pairsBySlot(SaveGame game, Club club, TeamSheet sheet) {
        int n = TeamShape.SLOTS;
        double[] out = new double[n * n];
        if (game == null || club == null || sheet == null) {
            return out;
        }
        Book book = load(game, club);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        TeamShape shape = sheet.getShape();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                Long a = sheet.getPlayerId(i);
                Long b = sheet.getPlayerId(j);
                if (a == null || b == null || a.equals(b)) {
                    continue;
                }
                double v = book.value(Pair.of(a, b)) * fit(squad.get(a), shape.slot(i))
                        * fit(squad.get(b), shape.slot(j))
                        / 100.0;
                out[i * n + j] = v;
                out[j * n + i] = v;
            }
        }
        return out;
    }

    /** @return the word for an understanding 0..100 */
    public static Word word(double value) {
        return Word.values()[PerceptionStars.band(value, STAR_CUTS) - 1];
    }

    /** STARS (D46): an understanding 0..100 as exact stars on its words' cuts (the trainer sees his own men) */
    public static PerceptionStars.Rating stars(double value) {
        return PerceptionStars.onScale(value, STAR_CUTS);
    }

    // ------------------------------------------------------------------------------------------------ storage

    /** @return the club's matrix read from the save (empty when none) */
    static Book load(SaveGame game, Club club) {
        Book book = new Book();
        String text = game.getCohesion().get(String.valueOf(club.getId()));
        if (text == null || text.isEmpty()) {
            return book;
        }
        String[] parts = text.split(";");
        try {
            book.matches = Integer.parseInt(parts[0]);
            for (int k = 1; k < parts.length; k++) {
                String[] f = parts[k].split(",");
                if (f.length == 4) {
                    book.pairs.put(Pair.of(Long.parseLong(f[0]), Long.parseLong(f[1])),
                            new double[] { Integer.parseInt(f[2]) / 10.0, Integer.parseInt(f[3]) });
                }
            }
        } catch (NumberFormatException e) {
            return new Book(); // a damaged entry starts again
        }
        return book;
    }

    /** Writes the club's matrix back: pairs of men gone or faded dropped, the strongest {@link #MAX_PAIRS} kept. */
    static void store(SaveGame game, Club club, Book book, Set<Long> squad) {
        List<Map.Entry<Pair, double[]>> keep = new ArrayList<>();
        for (Map.Entry<Pair, double[]> e : book.pairs.entrySet()) {
            Pair p = e.getKey();
            if (squad.contains(p.a()) && squad.contains(p.b()) && book.value(p) >= PRUNE_BELOW) {
                keep.add(e);
            }
        }
        if (keep.size() > MAX_PAIRS) {
            keep.sort((x, y) -> {
                int c = Double.compare(book.value(y.getKey()), book.value(x.getKey()));
                return c != 0 ? c : x.getKey().compareTo(y.getKey());
            });
            keep = new ArrayList<>(keep.subList(0, MAX_PAIRS));
            keep.sort(Map.Entry.comparingByKey());
        }
        StringBuilder sb = new StringBuilder();
        sb.append(book.matches);
        for (Map.Entry<Pair, double[]> e : keep) {
            sb.append(';').append(e.getKey().a()).append(',').append(e.getKey().b()).append(',')
                    .append(Math.round(e.getValue()[0] * 10)).append(',').append((int) e.getValue()[1]);
        }
        game.getCohesion().put(String.valueOf(club.getId()), sb.toString());
    }

    private static int nz(Integer i) {
        return i != null ? i : 0;
    }
}
