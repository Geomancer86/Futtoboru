package com.rndmodgames.futtoboru.engine.season;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.cup.PenaltyShootout;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG67-28 (D85, D80): a staged knockout with entry stages, one dated {@code bracket} block of a competition's
 * {@code stages} (the Torneo Regional 1970). Its clubs come from the entry row's {@code INVITATION} edges whose stage is
 * {@code K<n>}: they join at stage n. Each stage is paired by its {@code draws} line: tokens read in pairs (the first
 * hosts the first leg), {@code W<i>} the winner of the stage before's tie i, {@code E<i>} the stage's i-th entrant; an
 * empty line pairs the winners, then the entrants, in order. A tie is {@code legs} matches; a level aggregate goes to
 * extra time when the block's {@code tie} says {@code EXTRA_TIME}, then to kicks. The last stage's winners go on (the
 * Nacional's {@code STAGE GW} edge). A slot whose club is not in the world gives its opponent a walkover. {@code winners}
 * are history's, read only by a world that does not play the bracket (D17). No club, competition or year is in Java.
 *
 * <pre>
 * { "from": "1970", "until": "1970", "kind": "bracket", "rounds": "1-F", "legs": 2, "tie": ["AGGREGATE", "PENALTIES"],
 *   "draws": ["", "W2 W1 W3 E1 ...", "E1 W1 ...", "W2 W1 W3 W4"], "winners": ["..."] }
 * </pre>
 */
public record RegionalBracket(int legs, boolean extraTime, List<String> draws, List<String> winners) {

    public static final String KIND = "bracket";
    /** an entry edge's stage: {@code K} then the stage its clubs join */
    public static final String ENTRY = "K";
    /** a bracket match's path: {@code RK<stage>T<tie>L<leg>} */
    static final String PATH = "RK";

    /** the number of stages (one draw line each) */
    public int stages() {
        return draws.size();
    }

    /** The competition's bracket block covering {@code year}, or null (none, or no data loaded). */
    public static RegionalBracket at(String competition, int year) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        DataRecord c = data != null && competition != null ? data.get(GameData.COMPETITION, competition) : null;
        JsonValue blocks = c != null ? c.raw("stages") : null;
        RegionalBracket found = null;
        for (JsonValue b = blocks != null && blocks.isArray() ? blocks.child : null; b != null; b = b.next) {
            if (KIND.equals(b.getString("kind", null)) && year >= seasonYear(b.getString("from", null), Integer.MIN_VALUE)
                    && year <= seasonYear(b.getString("until", null), Integer.MAX_VALUE)) {
                found = parse(b);
            }
        }
        return found;
    }

    /** One block from its JSON. */
    public static RegionalBracket parse(JsonValue b) {
        List<String> draws = new ArrayList<>();
        for (JsonValue d = b.get("draws") != null ? b.get("draws").child : null; d != null; d = d.next) {
            draws.add(d.asString() != null ? d.asString().trim() : "");
        }
        List<String> winners = new ArrayList<>();
        for (JsonValue w = b.get("winners") != null ? b.get("winners").child : null; w != null; w = w.next) {
            winners.add(w.asString());
        }
        boolean extra = false;
        for (JsonValue t = b.get("tie") != null ? b.get("tie").child : null; t != null; t = t.next) {
            extra |= "EXTRA_TIME".equals(t.asString());
        }
        return new RegionalBracket(Math.max(1, b.getInt("legs", 2)), extra, draws, winners);
    }

    private static int seasonYear(String key, int none) {
        try {
            return key != null && key.length() >= 4 ? Integer.parseInt(key.substring(0, 4)) : none;
        } catch (NumberFormatException e) {
            return none;
        }
    }

    /**
     * Each stage's entrants (index 0 = stage 1) from the row's {@code K<n>} {@code INVITATION} edges, in edge order;
     * a club not in the world stays as a null slot so the draw's positions hold. Every club placed goes into
     * {@code picks} with its edge (the route goals read them).
     */
    public List<List<Long>> entrants(Qualification.Rule entry, Function<String, Long> club,
            Map<Long, Qualification.Edge> picks) {
        List<List<Long>> out = new ArrayList<>();
        for (int s = 0; s < stages(); s++) {
            out.add(new ArrayList<>());
        }
        for (Qualification.Edge e : entry != null ? entry.edges(Qualification.INVITATION) : List.<Qualification.Edge>of()) {
            int s = entryStage(e.stage());
            if (s < 1 || s > stages() || e.clubs() == null) {
                continue;
            }
            for (String d : e.clubs()) {
                Long c = club.apply(d);
                out.get(s - 1).add(c);
                if (c != null) {
                    picks.putIfAbsent(c, e);
                }
            }
        }
        return out;
    }

    /** the stage an entry edge's clubs join ({@code K<n>}), or 0 */
    static int entryStage(String stage) {
        if (stage == null || stage.length() < 2 || !stage.startsWith(ENTRY)) {
            return 0;
        }
        try {
            return Integer.parseInt(stage.substring(ENTRY.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** A stage's ties as {home of the first leg, the other}; a null side is a walkover for the other. */
    public static List<Long[]> pairs(String draw, List<Long> winners, List<Long> entrants) {
        List<Long> slots = new ArrayList<>();
        if (draw == null || draw.isBlank()) {
            slots.addAll(winners);
            slots.addAll(entrants);
        } else {
            for (String t : draw.trim().split("\\s+")) {
                slots.add(slot(t, winners, entrants));
            }
        }
        List<Long[]> out = new ArrayList<>();
        for (int i = 0; i < slots.size(); i += 2) {
            out.add(new Long[] { slots.get(i), i + 1 < slots.size() ? slots.get(i + 1) : null });
        }
        return out;
    }

    private static Long slot(String token, List<Long> winners, List<Long> entrants) {
        if (token.length() < 2) {
            return null;
        }
        List<Long> from = token.charAt(0) == 'W' ? winners : token.charAt(0) == 'E' ? entrants : null;
        try {
            int i = Integer.parseInt(token.substring(1)) - 1;
            return from != null && i >= 0 && i < from.size() ? from.get(i) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * The whole bracket decided by {@code decide} (the two clubs of a tie, home first, to its winner): the last
     * stage's winners, in tie order. Walkovers need no decision.
     */
    public List<Long> play(List<List<Long>> entrants, BiFunction<Long, Long, Long> decide) {
        List<Long> winners = new ArrayList<>();
        for (int s = 0; s < stages(); s++) {
            List<Long> next = new ArrayList<>();
            for (Long[] p : pairs(draws.get(s), winners, entrants.get(s))) {
                next.add(p[0] == null ? p[1] : p[1] == null ? p[0] : decide.apply(p[0], p[1]));
            }
            winners = next;
        }
        List<Long> out = new ArrayList<>();
        for (Long w : winners) {
            if (w != null) {
                out.add(w);
            }
        }
        return out;
    }

    /**
     * A world that does not play the bracket (the foreign digest): history's {@code winners} take every tie they are
     * in; any other tie goes to its first-named club (placeholder, D30).
     */
    public List<Long> historyWinners(List<List<Long>> entrants, Function<String, Long> club) {
        List<Long> held = new ArrayList<>();
        for (String d : winners) {
            Long c = club.apply(d);
            if (c != null) {
                held.add(c);
            }
        }
        return play(entrants, (a, b) -> held.contains(b) && !held.contains(a) ? b : a);
    }

    // ------------------------------------------------------------------------------------------------ the world

    /**
     * Runs the year's bracket in the save: opens the edition (its stage-1 ties on Sundays, so the last stage ends the
     * week before {@code by}), fixes each stage once the one before is decided, and settles every tie after its legs.
     * The edition's sections are the last stage's ties (winner first), so the Nacional reads their winners like group
     * winners; its final standings are every club, the furthest first.
     *
     * @return true when the bracket is decided or nobody of it is in the world
     */
    boolean step(SaveGame game, Competition record, Qualification.Rule entry, int year, LocalDate by,
            Function<String, Long> club, RandomSource random) {
        CompetitionEdition ed = SplitYear.regionalOf(game, record.getDataId(), year);
        if (ed != null && !ed.getFinalStandings().isEmpty()) {
            return true;
        }
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        List<List<Long>> entrants = entrants(entry, club, picks);
        if (ed == null) {
            if (picks.isEmpty()) {
                return true;
            }
            ed = open(game, record, year, by, picks);
            com.rndmodgames.futtoboru.engine.committee.RouteGoals.settle(game, entry, year, picks); // ARG67-10b
        }
        List<Match> all = matches(game, ed);
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : ed.getStartDate().toLocalDate();
        LocalDate after = null;
        List<Long> winners = new ArrayList<>();
        List<List<Long>> out = new ArrayList<>(); // the clubs out at each stage
        List<Long[]> last = List.of();
        List<List<Match>> lastLegs = new ArrayList<>();
        for (int s = 1; s <= stages(); s++) {
            List<Long[]> ties = pairs(draws.get(s - 1), winners, entrants.get(s - 1));
            List<Match> stage = byPrefix(all, PATH + s + "T");
            if (stage.isEmpty() && ties.stream().anyMatch(p -> p[0] != null && p[1] != null)) {
                LocalDate day = s == 1 ? ed.getStartDate().toLocalDate()
                        : nextSunday(after != null && after.isAfter(today) ? after : today);
                fix(game, record, ed, s, ties, day);
                return false;
            }
            if (!allPlayed(stage)) {
                return false;
            }
            List<Long> next = new ArrayList<>();
            List<Long> lost = new ArrayList<>();
            lastLegs = new ArrayList<>();
            for (int t = 0; t < ties.size(); t++) {
                Long[] p = ties.get(t);
                List<Match> legs = byPrefix(stage, PATH + s + "T" + (t + 1) + "L");
                legs.sort(Comparator.comparing(Match::getBracketPath));
                lastLegs.add(legs);
                Long w = p[0] == null ? p[1] : p[1] == null ? p[0] : settle(game, legs, p[0], p[1], random);
                next.add(w);
                if (p[0] != null && !p[0].equals(w)) {
                    lost.add(p[0]);
                }
                if (p[1] != null && !p[1].equals(w)) {
                    lost.add(p[1]);
                }
            }
            for (Match m : stage) {
                LocalDate d = m.getMatchDateTime().toLocalDate();
                after = after == null || d.isAfter(after) ? d : after;
            }
            out.add(lost);
            winners = next;
            last = ties;
        }
        finish(game, ed, last, lastLegs, winners, out, after);
        return true;
    }

    private CompetitionEdition open(SaveGame game, Competition record, int year, LocalDate by,
            Map<Long, Qualification.Edge> picks) {
        int weeks = stages() * legs() + Math.max(0, stages() - 1);
        LocalDate lastDay = by.minusDays(7).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate first = lastDay.minusWeeks(Math.max(0, weeks - 1));
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : first;
        if (!first.isAfter(today)) {
            first = nextSunday(today);
        }
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(game.getIdAllocator().nextId());
        ed.setName(record.getName() + " " + year);
        ed.getParticipantClubsIds().addAll(picks.keySet());
        ed.setParticipantClubs(picks.size());
        ed.setStartDate(first.atStartOfDay());
        ed.setEndDate(lastDay.isAfter(first) ? lastDay.atTime(23, 0) : first.atTime(23, 0));
        if (record.getEditions() == null) {
            record.setEditions(new ArrayList<>());
        }
        record.getEditions().add(ed);
        Log.info(Log.ENGINE_AUTHORITY, "RegionalBracket", ed.getName() + ": " + picks.size() + " clubs, " + stages()
                + " stages from " + first);
        return ed;
    }

    /** the stage's ties, {@code legs} Sundays from {@code day}, the first-named hosting the first leg */
    private void fix(SaveGame game, Competition record, CompetitionEdition ed, int stage, List<Long[]> ties,
            LocalDate day) {
        List<Match> made = new ArrayList<>();
        for (int t = 0; t < ties.size(); t++) {
            Long[] p = ties.get(t);
            if (p[0] == null || p[1] == null) {
                continue;
            }
            for (int leg = 1; leg <= legs(); leg++) {
                boolean first = leg % 2 == 1;
                made.add(SplitYear.match(game, first ? p[0] : p[1], first ? p[1] : p[0], day.plusWeeks(leg - 1),
                        record.getId(), ed.getId(), PATH + stage + "T" + (t + 1) + "L" + leg));
            }
        }
        SplitYear.schedule(game, made);
        LocalDate end = day.plusWeeks(legs() - 1);
        if (ed.getEndDate() == null || end.isAfter(ed.getEndDate().toLocalDate())) {
            ed.setEndDate(end.atTime(23, 0));
        }
        Log.info(Log.ENGINE_AUTHORITY, "RegionalBracket", ed.getName() + ": stage " + stage + ", " + made.size()
                + " matches from " + day);
    }

    /** a tie's winner after its legs: the aggregate, then extra time (when the block plays it), then kicks */
    private Long settle(SaveGame game, List<Match> legs, Long a, Long b, RandomSource random) {
        if (legs.isEmpty()) {
            return a; // placeholder (D30): no legs were played (a save from before the stage was fixed)
        }
        Match last = legs.get(legs.size() - 1);
        int[] agg = aggregate(legs, a);
        if (agg[0] == agg[1] && extraTime() && !Boolean.TRUE.equals(last.getExtraTime())) {
            CupBracketManager.playExtraTime(game, last, random);
            agg = aggregate(legs, a);
        }
        if (agg[0] == agg[1] && last.getShootoutHome() == null) {
            PenaltyShootout.record(last, PenaltyShootout.playAfter(game, last, random));
        }
        if (agg[0] != agg[1]) {
            return agg[0] > agg[1] ? a : b;
        }
        if (last.getShootoutHome() != null && last.getShootoutAway() != null
                && !last.getShootoutHome().equals(last.getShootoutAway())) {
            return last.getShootoutHome() > last.getShootoutAway() ? last.getHomeClubId() : last.getAwayClubId();
        }
        return a; // placeholder (D30): a tie no rule settles goes to the first-named club
    }

    /** the last stage's ties as the edition's sections (winner first), and every club in the final standings */
    private static void finish(SaveGame game, CompetitionEdition ed, List<Long[]> ties, List<List<Match>> legs,
            List<Long> winners, List<List<Long>> out, LocalDate end) {
        List<CupSection> sections = new ArrayList<>();
        for (int t = 0; t < ties.size(); t++) {
            Long w = winners.get(t);
            if (w == null) {
                continue;
            }
            Long[] p = ties.get(t);
            Long l = w.equals(p[0]) ? p[1] : p[0];
            List<Long> clubs = l != null ? List.of(w, l) : List.of(w);
            CupSection s = new CupSection(sections.size() + 1, clubs, 2, 1);
            List<LeagueStandingRow> rows = new ArrayList<>();
            for (Long c : clubs) {
                rows.add(row(rows.size() + 1, c, legs.get(t)));
            }
            s.setRows(rows);
            sections.add(s);
        }
        ed.setSections(sections);
        List<Long> order = new ArrayList<>();
        for (Long w : winners) {
            if (w != null) {
                order.add(w);
            }
        }
        for (int s = out.size() - 1; s >= 0; s--) {
            order.addAll(out.get(s));
        }
        List<LeagueStandingRow> standings = new ArrayList<>();
        for (Long c : order) {
            standings.add(LeagueStandingRow.of(standings.size() + 1, c, 0, 0, 0, 0, 0, 0, 0));
        }
        ed.setFinalStandings(standings);
        if (end != null) {
            ed.setEndDate(end.atTime(23, 0));
        }
        Log.info(Log.ENGINE_AUTHORITY, "RegionalBracket", ed.getName() + " decided: " + order.subList(0, sections.size())
                .stream().map(c -> name(game, c)).toList());
    }

    /** a club's line over a tie's legs (two points a win) */
    private static LeagueStandingRow row(int position, Long club, List<Match> legs) {
        int w = 0;
        int d = 0;
        int l = 0;
        int gf = 0;
        int ga = 0;
        for (Match m : legs) {
            boolean home = club.equals(m.getHomeClubId());
            int f = n(home ? m.getHomeGoals() : m.getAwayGoals());
            int a = n(home ? m.getAwayGoals() : m.getHomeGoals());
            gf += f;
            ga += a;
            if (f > a) {
                w++;
            } else if (f == a) {
                d++;
            } else {
                l++;
            }
        }
        return LeagueStandingRow.of(position, club, legs.size(), w, d, l, gf, ga, 2 * w + d);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** the edition's bracket matches: its clubs' matches of this edition, each once */
    static List<Match> matches(SaveGame game, CompetitionEdition ed) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Long id : ed.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            if (c == null) {
                continue;
            }
            for (List<Match> list : Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && m.getId() != null && ed.getId().equals(m.getCompetitionEditionId())
                            && m.getBracketPath() != null && m.getBracketPath().startsWith(PATH)) {
                        out.putIfAbsent(m.getId(), m);
                    }
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    private static List<Match> byPrefix(List<Match> all, String prefix) {
        List<Match> out = new ArrayList<>();
        for (Match m : all) {
            if (m.getBracketPath().startsWith(prefix)) {
                out.add(m);
            }
        }
        return out;
    }

    private static boolean allPlayed(List<Match> list) {
        for (Match m : list) {
            if (!Boolean.TRUE.equals(m.getIsPlayed())) {
                return false;
            }
        }
        return true;
    }

    /** goals over the legs: {for {@code a}, for the other} */
    private static int[] aggregate(List<Match> legs, Long a) {
        int[] g = new int[2];
        for (Match m : legs) {
            boolean home = a.equals(m.getHomeClubId());
            g[0] += home ? n(m.getHomeGoals()) : n(m.getAwayGoals());
            g[1] += home ? n(m.getAwayGoals()) : n(m.getHomeGoals());
        }
        return g;
    }

    private static LocalDate nextSunday(LocalDate from) {
        return from.plusDays(3).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    private static int n(Integer v) {
        return v != null ? v : 0;
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }
}
