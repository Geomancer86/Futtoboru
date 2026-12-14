package com.rndmodgames.futtoboru.autotest;

import com.rndmodgames.futtoboru.DumpStamp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.autotest.CalibrationBands.Real;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CAL-PROBE: tallies every played League match of a bot career per season and division (call {@link #scan} weekly and
 * at the end; each match once) and prints the table beside the real band ({@link CalibrationBands}).
 *
 * <p>What the result model records: goals and H/D/A always; penalties from {@code Match.penalties} (instant) or the
 * PENALTY events (ECS); set-piece goals only from an ECS event log (a goal within {@link #SET_PIECE_SECONDS} of a corner
 * or free kick for the same side, not a penalty); sendings-off only from an ECS log (the instant result sends nobody
 * off); injuries from the match's injury lists (the instant result rolls its injuries before kick-off); the XI's rating
 * is {@link TeamStrength#overall} of the frozen sheets with the men's attributes of the day of the scan (weekly).
 */
public final class CalibrationProbe {

    static final int SET_PIECE_SECONDS = 10;

    /** One division of one season. */
    static final class Acc {
        int matches;
        int goals;
        int penalties;
        int setPieces;
        int home;
        int draws;
        int away;
        int logged; // matches with an ECS event log (the set pieces and sendings-off are counted on those only)
        int sendings;
        int injuries;
        double xi;
        int xiSides;
        final java.util.List<CalibrationRealism.Game> games = new java.util.ArrayList<>();

        double goalsPerGame() {
            return matches == 0 ? 0 : (double) goals / matches;
        }

        double pct(int n) {
            return matches == 0 ? 0 : 100.0 * n / matches;
        }
    }

    private final Map<String, Acc> rows = new TreeMap<>();
    private final Set<Long> seen = new HashSet<>();

    /** Tallies the League matches played since the last scan. */
    public void scan(SaveGame g) {
        League first = Leagues.topOf(g, "england-fl");
        League second = SecondDivision.of(g);
        // a league match carries no edition id: it belongs to the edition of its season whose clubs both play in it
        Map<Integer, java.util.List<Object[]>> byYear = new HashMap<>();
        for (League l : g.getMainAuthority().getLeagues()) {
            for (CompetitionEdition e : l.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getParticipantClubsIds() != null) {
                    String kind = l == first ? "first" : l == second ? "second" : "other";
                    byYear.computeIfAbsent(e.getStartDate().getYear(), x -> new java.util.ArrayList<>())
                            .add(new Object[] { kind, l.getName(), new HashSet<>(e.getParticipantClubsIds()) });
                }
            }
        }
        for (Club c : g.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH || m.isTestMatch()
                        || m.getHomeGoals() == null || m.getAwayGoals() == null || m.getId() == null
                        || m.getMatchDateTime() == null || seen.contains(m.getId())) {
                    continue;
                }
                java.time.LocalDate d = m.getMatchDateTime().toLocalDate();
                int year = d.getMonthValue() >= 7 ? d.getYear() : d.getYear() - 1;
                Object[] hit = null;
                for (Object[] ed : byYear.getOrDefault(year, java.util.List.of())) {
                    @SuppressWarnings("unchecked")
                    Set<Long> ids = (Set<Long>) ed[2];
                    if (ids.contains(m.getHomeClubId()) && ids.contains(m.getAwayClubId())) {
                        hit = ed;
                        break;
                    }
                }
                if (hit == null) {
                    continue;
                }
                seen.add(m.getId());
                tally(rows.computeIfAbsent(year + "|" + hit[0] + "|" + hit[1], x -> new Acc()), g, m);
            }
        }
    }

    private static void tally(Acc a, SaveGame g, Match m) {
        a.games.add(new CalibrationRealism.Game(String.valueOf(m.getHomeClubId()), String.valueOf(m.getAwayClubId()),
                m.getHomeGoals(), m.getAwayGoals(), m.getAttendance() == null ? 0 : m.getAttendance()));
        a.matches++;
        a.goals += m.getHomeGoals() + m.getAwayGoals();
        if (m.getHomeGoals() > m.getAwayGoals()) {
            a.home++;
        } else if (m.getHomeGoals().equals(m.getAwayGoals())) {
            a.draws++;
        } else {
            a.away++;
        }
        a.injuries += size(m.getHomeInjuries()) + size(m.getAwayInjuries());
        MatchEventLog log = MatchEvents.of(m);
        if (log != null && log.size() > 0) {
            a.logged++;
            long[] lastSet = { Long.MIN_VALUE, Long.MIN_VALUE };
            long[] lastPen = { Long.MIN_VALUE, Long.MIN_VALUE };
            for (MatchEvent e : log.events()) {
                int s = e.side() == Team.HOME ? 0 : 1;
                switch (e.type()) {
                case CORNER:
                case FREE_KICK:
                    lastSet[s] = e.tick();
                    break;
                case PENALTY:
                    if (e.penaltyResult() == MatchEvent.PENALTY_SCORED) {
                        a.penalties++;
                        lastPen[s] = e.tick();
                    }
                    break;
                case GOAL:
                    boolean pen = lastPen[s] != Long.MIN_VALUE && e.tick() - lastPen[s] <= 2L * log.tickHz();
                    if (!pen && !e.ownGoal() && lastSet[s] != Long.MIN_VALUE
                            && e.tick() - lastSet[s] <= (long) SET_PIECE_SECONDS * log.tickHz()) {
                        a.setPieces++;
                    }
                    break;
                case SENDING_OFF:
                    a.sendings++;
                    break;
                default:
                    break;
                }
            }
        } else {
            for (PenaltyKicks.Kick k : PenaltyKicks.decode(m.getPenalties())) {
                if (k.result() == PenaltyKicks.Result.SCORED) {
                    a.penalties++;
                }
            }
        }
        for (boolean home : new boolean[] { true, false }) {
            TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
            Club club = g.getClubById(home ? m.getHomeClubId() : m.getAwayClubId());
            if (sheet == null || club == null || club.getPlayers() == null) {
                continue;
            }
            Map<Long, Player> squad = new HashMap<>();
            for (Player p : club.getPlayers()) {
                squad.put(p.getId(), p);
            }
            TeamStrength ts = TeamStrength.of(sheet, squad);
            if (ts.men() > 0) {
                a.xi += ts.overall();
                a.xiSides++;
            }
        }
    }

    private static int size(java.util.List<MatchInjury> l) {
        return l == null ? 0 : l.size();
    }

    /** The table, one line per season and division, the real band beside each simulated stat. */
    public String table(String engine) {
        Path docs = DriftMetrics.findDocsData();
        StringBuilder sb = new StringBuilder();
        sb.append("CAL-PROBE engine=").append(engine).append(" (goals +/-").append(CalibrationBands.GOALS_TOLERANCE)
                .append(", H/D/A +/-").append(CalibrationBands.SHARE_TOLERANCE).append(" points; real = results CSVs)\n");
        sb.append("set pieces / sendings-off: ECS event logs only (n/a on instant); real band: goals and H/D/A only\n");
        for (Map.Entry<String, Acc> e : rows.entrySet()) {
            String[] k = e.getKey().split("\\|");
            Acc a = e.getValue();
            int year = Integer.parseInt(k[0]);
            Real real = null;
            try {
                if (!k[1].equals("other")) {
                    real = CalibrationBands.read(docs, year, k[1].equals("second"));
                }
            } catch (IOException ex) {
                throw new java.io.UncheckedIOException(ex);
            }
            StringBuilder out = new StringBuilder();
            sb.append(year).append('-').append(String.format("%02d", (year + 1) % 100)).append(' ').append(k[2])
                    .append(" n=").append(a.matches).append(" | goals ").append(f(a.goalsPerGame()));
            if (real != null) {
                boolean g = CalibrationBands.goalsIn(a.goalsPerGame(), real);
                boolean h = CalibrationBands.shareIn(a.pct(a.home), real.homePct());
                boolean d = CalibrationBands.shareIn(a.pct(a.draws), real.drawPct());
                boolean w = CalibrationBands.shareIn(a.pct(a.away), real.awayPct());
                sb.append(" (").append(f(real.goalsPerGame())).append(") ").append(CalibrationBands.mark(g));
                sb.append(" | H ").append(f1(a.pct(a.home))).append(" (").append(f1(real.homePct())).append(") ")
                        .append(CalibrationBands.mark(h)).append(" D ").append(f1(a.pct(a.draws))).append(" (")
                        .append(f1(real.drawPct())).append(") ").append(CalibrationBands.mark(d)).append(" A ")
                        .append(f1(a.pct(a.away))).append(" (").append(f1(real.awayPct())).append(") ")
                        .append(CalibrationBands.mark(w));
                out.append(g ? "" : " goals").append(h ? "" : " home").append(d ? "" : " draw").append(w ? "" : " away");
            } else {
                sb.append(" (no real band) | H ").append(f1(a.pct(a.home))).append(" D ").append(f1(a.pct(a.draws)))
                        .append(" A ").append(f1(a.pct(a.away)));
            }
            sb.append(" | open ").append(f((double) (a.goals - a.penalties) / Math.max(1, a.matches))).append(" pen ")
                    .append(f(per(a.penalties, a.matches))).append(" setp ")
                    .append(a.logged == 0 ? "n/a" : f(per(a.setPieces, a.logged))).append(" | XI ")
                    .append(a.xiSides == 0 ? "n/a" : f(a.xi / a.xiSides)).append(" | SO/m ")
                    .append(a.logged == 0 ? "n/a" : f(per(a.sendings, a.logged))).append(" | inj/m ")
                    .append(f(per(a.injuries, a.matches))).append(" | ")
                    .append(real == null ? "no band" : out.length() == 0 ? "all in" : "OUT:" + out).append('\n');
            // CAL-R1 advisory readings: table spread, scoreline distribution, attendance median (never fails)
            try {
                boolean second = k[1].equals("second");
                boolean known = !k[1].equals("other");
                sb.append(CalibrationRealism.line(a.games, known ? CalibrationRealism.readGames(docs, year, second) : null,
                        known ? CalibrationRealism.readSpread(docs, year, second) : null)).append('\n');
            } catch (IOException | RuntimeException ex) {
                sb.append("  realism (advisory): no data (").append(ex).append(")\n");
            }
        }
        return sb.toString();
    }

    private static double per(int n, int of) {
        return of == 0 ? 0 : (double) n / of;
    }

    private static String f(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    private static String f1(double v) {
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    /** Prints the table and writes {@code target/cal-probe-<engine>.txt}. */
    public void write(String engine) throws IOException {
        String t = table(engine);
        System.out.println(t);
        Path out = Paths.get("target", "cal-probe-" + engine + ".txt");
        Files.createDirectories(out.getParent());
        DumpStamp.write(out, "CalibrationProbe", DumpStamp.systemSettings(), t);
    }
}
