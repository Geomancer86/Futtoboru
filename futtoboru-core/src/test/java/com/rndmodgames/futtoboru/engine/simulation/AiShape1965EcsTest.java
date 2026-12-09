package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.ClubShape;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * ENG-AI65 (FUT-05 RULES F12): AI clubs line up in their 1965 shape on ECS and hold it. In a 1965-66 English career
 * and a 1965 Argentine career, a League match between two AI clubs whose sheets (the real kick-off path,
 * {@code MatchSimulator.prepare}) are 4-2-4 or 4-3-3 is played headless and seeded on the adapter's unwatched path. At
 * kick-off and over minutes 20-30 each side's men are read by line (defence, midfield, attack): the engine plays the
 * sheet's shape, the lines hold the shape's counts (4 / 2 / 4 or 4 / 3 / 3) in depth order, and the back four stands
 * as a line. Tolerances {@code placeholder} (D30).
 */
@Tag("slow")
class AiShape1965EcsTest extends BaseTest {

    private static final long SEED = 1965L;
    private static final Set<TeamShape> SHAPES = EnumSet.of(TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE);
    /** placeholder (D30): the back four's depth spread (metres, deepest to highest) at minute 30 */
    private static final double BACK_LINE_SPREAD = 12.0;
    /** placeholder (D30): men allowed out of their line's depth rank at minute 30 (a winger tracking back) */
    private static final int OUT_OF_RANK = 2;
    /** the minutes the held shape is averaged over (one sample a second) */
    private static final int FROM_MINUTE = 20, AT_MINUTE = 30;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aiClubsLineUpAndHoldTheir1965ShapeOnEcs() {
        List<String> report = new ArrayList<>();
        report.addAll(career("1965-66", "england", "liverpool", List.of("england", "scotland"), "football-league"));
        report.addAll(career("1965", "argentina", "boca-juniors", List.of("argentina"),
                "argentine-primera-division"));
        report.forEach(System.out::println);
    }

    private static List<String> career(String seasonId, String country, String clubId, List<String> countries,
            String leagueId) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonId);
        Country home = db.getCountryByDataId(country);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        for (String c : countries) {
            selected.add(db.getCountryByDataId(c));
        }
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .ecsEngine(true).seed(SEED));
        League league = Leagues.byDataId(game, leagueId);
        assertNotNull(league, leagueId);
        RandomSource root = Futtoboru.randomOf(app);
        Match match = aiPair(game, league, root);
        assertNotNull(match, leagueId + ": no League match between two AI clubs in 4-2-4 / 4-3-3");
        EcsMatchEngineAdapter adapter = new EcsMatchEngineAdapter();
        MatchSimulator sim = new MatchSimulator(app, root, adapter);
        MatchSimulator.Prepared p = sim.prepare(match);
        assertNotNull(p, "prepared");
        MatchFixture fixture = p.fixture();
        // POS-b: the kick-off pick becomes the club's standing sheet, so ClubShape reads the shape it plays
        assertEquals(fixture.homeSheet().getShape(), ClubShape.of(game, fixture.home()), "home ClubShape");
        assertEquals(fixture.awaySheet().getShape(), ClubShape.of(game, fixture.away()), "away ClubShape");
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "ENG-AI65 %s: %s (%s) v %s (%s) %s", leagueId, fixture.home().getName(),
                fixture.homeSheet().getShape().label(), fixture.away().getName(),
                fixture.awaySheet().getShape().label(), fixture.kickOff().toLocalDate()));
        play(adapter, fixture, root.fork("match:" + p.fixture().matchKey()), lines);
        return lines;
    }

    /** The first League match of two AI clubs whose kick-off picks are both 4-2-4 or 4-3-3. */
    private static Match aiPair(SaveGame game, League league, RandomSource root) {
        List<Match> all = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && !m.getIsPlayed()
                        && c.getId().equals(m.getHomeClubId()) && m.getMatchDateTime() != null) {
                    all.add(m);
                }
            }
        }
        all.sort(Comparator.comparing(Match::getMatchDateTime).thenComparing(Match::getHomeClubId));
        Club mine = game.getCurrentClub();
        for (Match m : all) {
            Club h = game.getClubById(m.getHomeClubId());
            Club a = game.getClubById(m.getAwayClubId());
            if (h == null || a == null || h == mine || a == mine) {
                continue;
            }
            TeamSheet hs = TeamSheets.preview(m, h, true, game, root);
            TeamSheet as = TeamSheets.preview(m, a, false, game, root);
            if (SHAPES.contains(hs.getShape()) && SHAPES.contains(as.getShape())) {
                return m;
            }
        }
        return null;
    }

    /** The unwatched path as {@link EcsMatchEngineAdapter#play} runs it, read at kick-off and over minutes 20-30. */
    private static void play(EcsMatchEngineAdapter adapter, MatchFixture fixture, RandomSource rng,
            List<String> lines) {
        EcsMatchEngineAdapter.Eleven[] sides = EcsMatchEngineAdapter.Eleven.pair(fixture);
        TickProfile profile = adapter.unwatchedProfile(fixture);
        EcsMatchEngine engine = adapter.engineFor(fixture, profile);
        EcsMatchEngine.Live live = engine.start(EcsMatchEngineAdapter.input(fixture, sides[0], sides[1],
                EcsMatchEngineAdapter.tossOf(fixture, rng), EcsMatchEngineAdapter.bareOf(fixture)), rng);
        live.autoTalks(Team.HOME, Team.AWAY);
        live.autoCaptains(Team.HOME, Team.AWAY);
        live.autoSubs(Team.HOME, Team.AWAY);
        TeamShape[] sheetShapes = { fixture.homeSheet().getShape(), fixture.awaySheet().getShape() };
        TeamTacticsComponent[] tc = tactics(live);
        for (Team t : Team.values()) {
            assertEquals(EcsMatchEngineAdapter.shapeOf(sheetShapes[t.ordinal()]), tc[t.ordinal()].shape,
                    t + ": the engine plays the sheet's shape");
        }
        List<Entity> men = men(live);
        // kick-off: every man on his slot's spot
        double[][] depth = new double[2][16];
        sample(men, tc, depth, new int[2][16]);
        check("kick-off", tc, depth, lines, 0.0, 6.0);
        long tickHz = engine.params().tickHz;
        long from = FROM_MINUTE * 60L * tickHz;
        long to = AT_MINUTE * 60L * tickHz;
        double[][] sum = new double[2][16];
        int[][] n = new int[2][16];
        int samples = 0;
        while (live.ticksDone() < to && !live.finished()) {
            live.tick();
            if (live.ticksDone() >= from && live.ticksDone() % tickHz == 0) {
                sample(men, tc, sum, n);
                samples++;
            }
        }
        assertTrue(samples > 0, "sampled");
        for (int t = 0; t < 2; t++) {
            for (int s = 0; s < 16; s++) {
                sum[t][s] = n[t][s] > 0 ? sum[t][s] / n[t][s] : Double.NaN;
            }
        }
        check("minute " + FROM_MINUTE + "-" + AT_MINUTE, tc, sum, lines, OUT_OF_RANK, BACK_LINE_SPREAD);
    }

    private static TeamTacticsComponent[] tactics(EcsMatchEngine.Live live) {
        TeamTacticsComponent[] tc = new TeamTacticsComponent[2];
        for (Entity e : live.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent t = e.getComponent(TeamTacticsComponent.class);
            tc[t.team.ordinal()] = t;
        }
        return tc;
    }

    private static List<Entity> men(EcsMatchEngine.Live live) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : live.world().engine().getEntitiesFor(
                Families.all(BodyComponent.class, AthleteComponent.class, IdentityComponent.class))) {
            out.add(e);
        }
        return out;
    }

    /** Adds each man's depth (metres toward the goal his side attacks) by his shape slot. */
    private static void sample(List<Entity> men, TeamTacticsComponent[] tc, double[][] sum, int[][] n) {
        for (Entity e : men) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            TeamTacticsComponent t = tc[b.team.ordinal()];
            if (b.slot < 0 || b.slot >= t.slotOf.length) {
                continue;
            }
            int slot = t.slotOf[b.slot];
            if (slot < 0 || slot >= 16) {
                continue;
            }
            sum[b.team.ordinal()][slot] += t.attackSign * b.x;
            n[b.team.ordinal()][slot]++;
        }
    }

    /**
     * Each side: the lines in depth order (defence behind midfield behind attack, by their means), the shape's line
     * counts held (the deepest four are the back four, the highest the forwards, up to {@code outOfRank} men out of
     * place), and the back four within {@code spread} metres of depth.
     */
    private static void check(String when, TeamTacticsComponent[] tc, double[][] depth,
            List<String> lines, double outOfRank, double spread) {
        for (Team team : Team.values()) {
            TeamTacticsComponent t = tc[team.ordinal()];
            Shape shape = t.shape;
            List<int[]> outfield = new ArrayList<>(); // {slot, line ordinal}
            double[] mean = new double[Position.Line.values().length];
            int[] count = new int[mean.length];
            double backMin = Double.MAX_VALUE, backMax = -Double.MAX_VALUE;
            for (int s = 0; s < shape.slots().size(); s++) {
                Position.Line line = shape.slot(s).position().getLine();
                if (line == Position.Line.GOAL) {
                    continue;
                }
                double d = depth[team.ordinal()][s];
                assertTrue(!Double.isNaN(d), team + " slot " + s + " not seen");
                outfield.add(new int[] { s, line.ordinal() });
                mean[line.ordinal()] += d;
                count[line.ordinal()]++;
                if (line == Position.Line.BACK) {
                    backMin = Math.min(backMin, d);
                    backMax = Math.max(backMax, d);
                }
            }
            for (int l = 0; l < mean.length; l++) {
                mean[l] = count[l] > 0 ? mean[l] / count[l] : Double.NaN;
            }
            int back = Position.Line.BACK.ordinal(), half = Position.Line.HALF.ordinal(),
                    fwd = Position.Line.FORWARD.ordinal();
            String label = shape.label();
            assertEquals(4, count[back], label + ": a back four");
            // rank: sorted by depth, each man's rank should fall in his line's band
            double[][] dd = depth;
            outfield.sort(Comparator.comparingDouble(a -> dd[team.ordinal()][a[0]]));
            int out = 0;
            for (int r = 0; r < outfield.size(); r++) {
                int line = outfield.get(r)[1];
                int band = r < count[back] ? back : r < count[back] + count[half] ? half : fwd;
                if (line != band) {
                    out++;
                }
            }
            lines.add(String.format(Locale.ROOT,
                    "  %-14s %-5s %-6s back %6.1f mid %6.1f fwd %6.1f (n %d/%d/%d) back spread %4.1f m, out of rank %d",
                    when, team, label, mean[back], mean[half], mean[fwd], count[back], count[half], count[fwd],
                    backMax - backMin, out));
            assertTrue(mean[back] < mean[half] && mean[half] < mean[fwd],
                    when + " " + team + " " + label + ": lines out of order " + mean[back] + " / " + mean[half] + " / "
                            + mean[fwd]);
            assertTrue(out <= outOfRank, when + " " + team + " " + label + ": " + out + " men out of their line");
            assertTrue(backMax - backMin <= spread, when + " " + team + " " + label + ": back four spread "
                    + (backMax - backMin) + " m");
        }
    }
}
