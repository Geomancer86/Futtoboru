package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingContext;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TAC-06: tactical familiarity. Concave growth on the producer's clock (5 matches "knows it well", 13 "second nature"),
 * the slow decay, complexity slowing the detail bar, the minutes split by mid-match orders, training and practice
 * matches, the compiler's hook, the save round trip, the recorder (both sides, D31) and a seeded season: a constant
 * tactic becomes second nature while a side that switches every match never gets fluent.
 */
@Tag("slow") // new games: over 2 s cold
class FamiliarityTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 8, 15, 0);

    @Test
    void growthIsConcaveAndReachesTheWordsOnTheProducersClock() {
        double v = 0;
        double previousGain = Double.MAX_VALUE;
        List<Double> after = new ArrayList<>();
        for (int n = 1; n <= 15; n++) {
            double next = Familiarity.grow(v, 1.0);
            assertTrue(next - v < previousGain, "each match adds less than the one before");
            previousGain = next - v;
            v = next;
            after.add(v);
        }
        assertEquals(Familiarity.Word.KNOWS, Familiarity.word(after.get(4)), "5 matches: knows it well");
        assertTrue(Familiarity.word(after.get(3)).ordinal() < Familiarity.Word.KNOWS.ordinal(), "not after 4");
        assertEquals(Familiarity.Word.SECOND_NATURE, Familiarity.word(after.get(12)), "13 matches: second nature");
        assertTrue(Familiarity.word(after.get(11)).ordinal() < Familiarity.Word.SECOND_NATURE.ordinal(), "not after 12");
        assertTrue(Familiarity.grow(99.9, 50) <= 100, "never above 100");
        assertEquals(30, Familiarity.grow(30, 0), 1e-12, "no minutes, no gain");
    }

    @Test
    void anUnusedEntryDecaysWithAHalfLifeOfTenMatches() {
        assertEquals(40, Familiarity.decayed(80, 10), 1e-9);
        assertTrue(Familiarity.decayed(80, 1) > 74, "one match unused costs little");

        SaveGame game = NewGameFixture.newGame(application);
        Club club = club(game, "preston-north-end");
        Tactic a = plain(TeamShape.TWO_THREE_FIVE);
        Tactic b = plain(TeamShape.TWO_TWO_SIX);
        for (int n = 0; n < 8; n++) {
            Familiarity.learn(game, club, List.of(new Familiarity.Segment(a, 90)), 90, false);
        }
        double before = Familiarity.reading(game, club, a).shape();
        for (int n = 0; n < 10; n++) {
            Familiarity.learn(game, club, List.of(new Familiarity.Segment(b, 90)), 90, false);
        }
        assertEquals(before / 2, Familiarity.reading(game, club, a).shape(), 0.2, "half after ten matches at another");
    }

    @Test
    void manyDetailsAndNotesSlowTheDetailBarAndNewDetailsCostSomeOfIt() {
        Tactic simple = plain(TeamShape.TWO_THREE_FIVE);
        Tactic busy = plain(TeamShape.TWO_THREE_FIVE);
        busy.setStep("wings", "toWings");
        busy.setStep("backs", "playUp");
        busy.setStep("closing", "goToMan");
        busy.setStep("effort", "allOut"); // a match-day choice: not a detail of the system
        busy.setNote(Position.CENTRE_FORWARD, "anything");
        assertEquals(4, Familiarity.detailSignature(busy).split("\\+").length, "three settings and a note");
        assertEquals("", Familiarity.detailSignature(simple));
        assertTrue(Familiarity.complexityFactor(busy) < Familiarity.complexityFactor(simple));

        SaveGame g1 = NewGameFixture.newGame(application);
        SaveGame g2 = NewGameFixture.newGame(application);
        Club c1 = club(g1, "preston-north-end");
        Club c2 = club(g2, "preston-north-end");
        for (int n = 0; n < 5; n++) {
            Familiarity.learn(g1, c1, List.of(new Familiarity.Segment(simple, 90)), 90, false);
            Familiarity.learn(g2, c2, List.of(new Familiarity.Segment(busy, 90)), 90, false);
        }
        Familiarity.Reading r1 = Familiarity.reading(g1, c1, simple);
        Familiarity.Reading r2 = Familiarity.reading(g2, c2, busy);
        assertEquals(r1.shape(), r2.shape(), 1e-9, "the shape learns alike");
        assertTrue(r2.detail() < r1.detail(), "the busy plan's details learn slower: " + r2.detail() + " < " + r1.detail());

        Tactic other = busy.copy();
        other.setStep("wings", "centre");
        assertTrue(Familiarity.reading(g2, c2, other).detail() < r2.detail(), "a detail changed costs some of the bar");
        assertEquals(1, Familiarity.differences(Familiarity.detailSignature(busy), Familiarity.detailSignature(other)));
    }

    @Test
    void aChangeInTheMatchSplitsTheMinutesAndTheNewTacticPlaysAtItsOwnValue() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        Match m = match(home, away, 980_000L, 0);
        TeamSheet sheet = TeamSheets.standing(home).copy();
        sheet.applyTactic(plain(TeamShape.TWO_THREE_FIVE));
        m.setHomeSheet(sheet);
        m.setAwaySheet(TeamSheets.standing(away).copy());
        long perMinute = 60L * 30;
        m.setOrders(MatchCommand.encode(List.of(
                MatchCommand.shape(60 * perMinute, Team.HOME, Shape.TWO_TWO_SIX),
                MatchCommand.instruction(75 * perMinute, Team.HOME, TeamInstruction.LONG_KICKS),
                MatchCommand.shape(10 * perMinute, Team.AWAY, Shape.ONE_TWO_SEVEN))));
        List<Familiarity.Segment> segs = Familiarity.segments(m, true, sheet, 90);
        assertEquals(3, segs.size(), "kick-off plan, the new shape, then long kicks: " + segs);
        assertEquals(60, segs.get(0).minutes());
        assertEquals(15, segs.get(1).minutes());
        assertEquals(15, segs.get(2).minutes());
        assertEquals(TeamShape.TWO_TWO_SIX, segs.get(2).tactic().getShape());
        assertEquals("longRushes", segs.get(2).tactic().getStep(Tactic.PASSING));

        Familiarity.afterMatch(game, m);
        Tactic plan = plain(TeamShape.TWO_THREE_FIVE);
        Tactic changed = plain(TeamShape.TWO_TWO_SIX);
        assertEquals(Familiarity.grow(0, 60 / 90.0), Familiarity.reading(game, home, plan).shape(), 0.05);
        assertEquals(Familiarity.grow(0, 30 / 90.0), Familiarity.reading(game, home, changed).shape(), 0.05);
        Tactic rush = changed.copy();
        rush.setStep(Tactic.PASSING, "longRushes");
        assertEquals(Familiarity.grow(0, 15 / 90.0), Familiarity.reading(game, home, rush).passing(), 0.05);
        assertTrue(Familiarity.reading(game, home, changed).overall() < Familiarity.reading(game, home, plan).overall(),
                "the side changed into plays at its lower familiarity");
        assertTrue(Familiarity.reading(game, away, plain(TeamShape.ONE_TWO_SEVEN)).shape() > 0,
                "the away side's order counts for the away side");
    }

    @Test
    void practisingTheCombinationInTrainingTeachesTheTacticInForce() {
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        TrainingRules.Activity a = rules.activity(Familiarity.SESSION_ACTIVITY);
        assertEquals(Familiarity.SESSION_ACTIVITY, a.id(), "the session is in the data");
        assertEquals(TrainingRules.TECHNICAL, a.group());
        assertTrue(a.condition() > 0 && a.injury() > 0, "it costs and gives like the other sessions");

        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Tactic inForce = Familiarity.inForce(club);
        assertEquals(0, Familiarity.reading(game, club, inForce).overall(), 1e-12);
        Training.setPlan(club, Collections.nCopies(ClubTraining.DAYS, Familiarity.SESSION_ACTIVITY), "normal");
        RandomSource root = RandomSource.seeded(1888L);
        LocalDateTime day = game.getGameDate();
        for (int d = 1; d <= 7; d++) {
            Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), day.plusDays(d));
        }
        double week = Familiarity.reading(game, club, inForce).overall();
        assertTrue(week > 0, "a week of practice teaches the plan: " + week);
        assertTrue(week < Familiarity.grow(0, 7 * Familiarity.SESSION_SHARE) + 1e-9, "a fraction of a match a session");

        double before = Familiarity.reading(game, club, inForce).shape();
        Familiarity.practiceMatch(game, club, 60);
        assertTrue(Familiarity.reading(game, club, inForce).shape() > before, "a practice match counts");
    }

    @Test
    void theCompilerHookCarriesTheReadingAndTac08MovesTheNumbers() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = club(game, "preston-north-end");
        Tactic t = plain(TeamShape.TWO_THREE_FIVE);
        for (int n = 0; n < 4; n++) {
            Familiarity.learn(game, club, List.of(new Familiarity.Segment(t, 90)), 90, true);
        }
        double overall = Familiarity.reading(game, club, t).overall();
        TacticEffect e = TacticCompiler.compile(t, Familiarity.context(game, club, DAY));
        assertEquals(overall / 100.0, e.familiarity(), 1e-12, "the slot holds the reading");
        TacticEffect neutral = TacticCompiler.compile(t, com.rndmodgames.futtoboru.engine.tactics.TacticContext.of(DAY));
        // TAC-08: four matches from nothing is under the neutral point (a seeded club starts there): a little less
        assertTrue(e.understood().attack() < 1.0, "under the neutral point: " + e.understood());
        assertEquals(neutral.attack() * e.understood().attack(), e.attack(), 1e-12, "the reading moves the attack");
    }

    @Test
    void theBooksSurviveTheSaveAndTheRecorderFillsBothSides() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888L));
        MatchResultRecorder recorder = new MatchResultRecorder(application, null);
        for (int n = 0; n < 3; n++) {
            Match m = match(home, away, 981_000L + n, n);
            m.setIsPlayed(false);
            home.getScheduledMatches().add(m);
            away.getScheduledMatches().add(m);
            assertTrue(recorder.play(m, sim), "played and recorded");
        }
        Tactic homeTactic = Familiarity.inForce(home);
        assertTrue(Familiarity.reading(game, home, homeTactic).overall() > 0, "the recorder taught the home side");
        assertTrue(Familiarity.reading(game, away, Familiarity.inForce(away)).overall() > 0, "and the AI side (D31)");

        String text = SaveCodec.encode(game, "tac06", LocalDateTime.of(1888, 10, 1, 12, 0));
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.getMessage());
        SaveGame loaded = back.getGame();
        assertEquals(game.getFamiliarity(), loaded.getFamiliarity(), "the packed books round-trip");
        assertEquals(Familiarity.reading(game, home, homeTactic), Familiarity.reading(loaded,
                loaded.getClubById(home.getId()), homeTactic));
        String one = game.getFamiliarity().get(String.valueOf(home.getId()));
        assertTrue(one.length() < 200, "compact: " + one);
    }

    @Test
    void aConstantTacticBecomesSecondNatureAndASwitchingSideNeverGetsFluent() {
        SaveGame game = NewGameFixture.newGame(application);
        Club steady = club(game, "preston-north-end");
        Club fickle = club(game, "aston-villa");
        Tactic plan = plain(TeamShape.TWO_THREE_FIVE);
        List<Tactic> menu = switching();
        for (int n = 0; n < 15; n++) {
            Match m = match(steady, fickle, 982_000L + n, n);
            TeamSheet s = TeamSheets.standing(steady).copy();
            s.applyTactic(plan);
            TeamSheet f = TeamSheets.standing(fickle).copy();
            f.applyTactic(menu.get(n % menu.size()));
            m.setHomeSheet(s);
            m.setAwaySheet(f);
            Familiarity.afterMatch(game, m);
        }
        double good = Familiarity.reading(game, steady, plan).overall();
        Tactic next = menu.get(15 % menu.size());
        double poor = Familiarity.reading(game, fickle, next).overall();
        Log.info(Log.ENGINE_GAME, "FamiliarityTests", "steady " + good + " / switching " + poor);
        assertEquals(Familiarity.Word.SECOND_NATURE, Familiarity.word(good), "15 matches at one plan: " + good);
        assertTrue(Familiarity.word(poor).ordinal() < Familiarity.Word.KNOWS.ordinal(),
                "a side that switches every match never knows any plan well: " + poor);
        assertEquals(text(15), text(15), "deterministic: no draw");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private String text(int matches) {
        SaveGame game = NewGameFixture.newGame(application);
        Club a = club(game, "preston-north-end");
        Club b = club(game, "aston-villa");
        List<Tactic> menu = switching();
        for (int n = 0; n < matches; n++) {
            Match m = match(a, b, 983_000L + n, n);
            TeamSheet s = TeamSheets.standing(a).copy();
            s.applyTactic(menu.get(n % menu.size()));
            m.setHomeSheet(s);
            m.setAwaySheet(TeamSheets.standing(b).copy());
            Familiarity.afterMatch(game, m);
        }
        return game.getFamiliarity().toString();
    }

    /** a different plan every match: shapes, passing games, defences and details all turning over */
    private static List<Tactic> switching() {
        String[] passing = { "combination", "longShort", "longRushes", "dribbling" };
        String[] defence = { "independent", "combined" };
        String[] wings = { "asItComes", "toWings", "centre", "switchPlay" };
        TeamShape[] shapes = TeamShape.values();
        List<Tactic> out = new ArrayList<>();
        for (int k = 0; k < 12; k++) {
            Tactic t = plain(shapes[k % shapes.length]);
            t.setStep(Tactic.PASSING, passing[k % passing.length]);
            t.setStep("defence", defence[k % defence.length]);
            t.setStep("wings", wings[(k + 1) % wings.length]);
            out.add(t);
        }
        return out;
    }

    private static Tactic plain(TeamShape shape) {
        return new Tactic(Tactic.DEFAULT_ID, null, shape, null);
    }

    private static Match match(Club home, Club away, long id, int week) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY.plusDays(7L * week));
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        return m;
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }
}
