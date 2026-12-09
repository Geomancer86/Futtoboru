package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ENG-FOGSTOP: in the fog months the day's fog may thicken during play until the referee cannot see both goals and
 * stops the match; the same path as darkness (both engines at the same minute, one voids budget, replay or score
 * stands, the letter and the viewer say "fog"), every club alike.
 */
public class FogStopsTests extends BaseTest {

    /** A November Saturday of 1890 (after the law of 1889) at 2 pm: the light lasts the match. */
    private static final LocalDateTime NOV_1890 = LocalDateTime.of(1890, 11, 22, 14, 0);

    private static final MatchWeather MISTY = new MatchWeather(Surface.WET, PitchConditions.RAIN);

    private static AtmosphereEra era() {
        AtmosphereEra era = application.getDatabase().getGameData().atmosphere();
        assertNotNull(era, "the shipped atmosphere table");
        return era;
    }

    private static FogParams params() {
        return FogParams.on(NOV_1890.toLocalDate(), null);
    }

    /** The weather {@link MatchSimulator#prepare} reads for {@code match} under {@code seed}. */
    private static MatchWeather weatherOf(long seed, Match match, Club home) {
        return MatchWeather.of(RandomSource.seeded(seed), match.getMatchDateTime().toLocalDate(),
                MatchWeather.groundOf(home));
    }

    private static int fogMinute(long seed, Match match, Club home) {
        return FogStops.decide(era(), match, home, weatherOf(seed, match, home),
                RandomSource.seeded(seed).fork("fogstop:" + MatchSimulator.matchKeyOf(match)));
    }

    /** The first seed whose fog stops {@code match} inside (from, to), with that minute. */
    private static long[] seedStopping(Match match, Club home, int from, int to) {
        for (long seed = 1; seed < 5000; seed++) {
            int minute = fogMinute(seed, match, home);
            if (minute > from && minute < to) {
                return new long[] { seed, minute };
            }
        }
        throw new AssertionError("no seed stops the match for fog between " + from + " and " + to);
    }

    @Test
    void theRefereeStopsOnlyOnceHeCannotSeeBothGoalsAndTheChanceRisesAsTheFogThickens() {
        FogParams p = params();
        assertEquals(55, p.goalDistanceM(), 0, "placeholder: the referee must see 55 m to each goal");
        assertEquals(0, FogStops.hazard(Double.POSITIVE_INFINITY, p), 0, "no fog");
        assertEquals(0, FogStops.hazard(80, p), 0, "the thickest fog of the day alone still shows both goals");
        assertEquals(p.maxHazard(), FogStops.hazard(p.fullVisibilityM(), p), 1e-12);
        assertEquals(p.maxHazard(), FogStops.hazard(5, p), 1e-12, "no higher than the full chance");
        assertTrue(FogStops.hazard(50, p) < FogStops.hazard(40, p) && FogStops.hazard(40, p) < FogStops.hazard(30, p));
        assertEquals(MatchSight.FOG_VISIBILITY_M / 0.5, FogStops.visibility(0.5), 1e-9, "the ECS sight's visibility");
        assertEquals(0.2, FogStops.thickness(0.2, 30, 0.6, 20, 30), 1e-12, "the day's fog until the onset");
        assertEquals(0.5, FogStops.thickness(0.2, 30, 0.6, 20, 40), 1e-12, "thickening evenly");
        assertEquals(0.8, FogStops.thickness(0.2, 30, 0.6, 20, 50), 1e-12, "all of it after the span");
        assertEquals(0.8, FogStops.thickness(0.2, 30, 0.6, 20, 90), 1e-12, "and it stays");
    }

    @Test
    void onlyAStillOrBreezyFoggyDayOfTheFogMonthsMayThicken() {
        FogParams p = params();
        LocalDate nov = NOV_1890.toLocalDate();
        assertTrue(FogStops.mayThicken(MISTY, nov, null, p));
        assertFalse(FogStops.mayThicken(MatchWeather.DRY, nov, null, p), "a dry clear day has no fog");
        assertFalse(FogStops.mayThicken(MISTY.withWind(MatchWeather.Wind.GALE, false), nov, null, p), "blown away");
        assertTrue(FogStops.mayThicken(MISTY.withWind(MatchWeather.Wind.BREEZE, false), nov, null, p));
        assertTrue(FogStops.mayThicken(MISTY, LocalDate.of(1891, 1, 10), null, p), "January wraps the new year");
        assertFalse(FogStops.mayThicken(MISTY, LocalDate.of(1890, 9, 13), null, p), "September is no fog month");
        RandomSource rng = RandomSource.seeded(3);
        for (int i = 0; i < 50; i++) {
            assertEquals(0, FogStops.stopMinute(MISTY, LocalDate.of(1890, 9, 13), null, rng.fork("s" + i), p));
        }
        // with the fog sure to thicken, a misty November day is often stopped, a clear one never
        FogParams sure = new FogParams(11, 1, 1.0, p.thickenMax(), p.thickenMinutes(), p.goalDistanceM(),
                p.fullVisibilityM(), p.maxHazard());
        int stops = 0;
        for (int i = 0; i < 400; i++) {
            stops += FogStops.stopMinute(MISTY, nov, null, rng.fork("t" + i), sure) > 0 ? 1 : 0;
            assertEquals(0, FogStops.stopMinute(MatchWeather.DRY, nov, null, rng.fork("t" + i), sure));
        }
        assertTrue(stops > 60 && stops < 400, "thickening fog stops some matches: " + stops);
    }

    @Test
    void fogStopsAreRareAndOnlyInTheFogMonths() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match nov = world.leagueMatch(world.club(0), world.club(1));
        nov.setMatchDateTime(NOV_1890);
        int stops = 0;
        for (long seed = 1; seed <= 2000; seed++) {
            stops += fogMinute(seed, nov, world.club(0)) > 0 ? 1 : 0;
        }
        assertTrue(stops > 2 && stops < 120, "November 1890: a few in a hundred at most: " + stops);
        Match before = world.leagueMatch(world.club(0), world.club(1));
        before.setMatchDateTime(LocalDateTime.of(1888, 11, 24, 14, 0));
        for (long seed = 1; seed <= 300; seed++) {
            assertEquals(0, fogMinute(seed, before, world.club(0)), "before the law of 1889 play goes on");
        }
    }

    @Test
    @Tag("slow") // about 4 s: the ECS match is played to the stop
    void theSameSeedStopsForFogAtTheSameMinuteInBothEnginesAndTheViewerKnowsWhy() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        match.setMatchType(Match.FRIENDLY_MATCH); // a friendly's score stands: nothing is voided
        match.setMatchDateTime(NOV_1890);
        long[] found = seedStopping(match, world.club(0), 5, 90);
        int minute = (int) found[1];
        RandomSource root = RandomSource.seeded(found[0]);

        MatchSimulator instant = new MatchSimulator(application, root, new InstantMatchEngine());
        MatchSimulator ecs = new MatchSimulator(application, root, new EcsMatchEngineAdapter());
        MatchSimulator.Prepared p = instant.prepare(match);
        assertEquals(minute, p.fogMinute(), "the instant result stops at the drawn minute");
        assertEquals(0, p.darkMinute(), "a 2 pm November kick-off is not dark");
        assertEquals(FogStops.WHY, p.stopWhy());
        assertEquals(minute, p.fixture().abandonAtMinute());
        MatchSimulator.Prepared e = ecs.prepare(match);
        assertEquals(minute, e.fogMinute(), "the ECS engine at the same minute");
        WatchedMatch watched = ecs.watch(e);
        PlayStateComponent play = watched.live().world().engine().getEntitiesFor(
                com.badlogic.ashley.core.Family.all(PlayStateComponent.class).get()).first()
                .getComponent(PlayStateComponent.class);
        assertEquals(FogStops.WHY, play.abandonWhy, "the viewer reads why from the world");
        assertTrue(play.abandonAtTick > 0);
        MatchOutcome played = ecs.compute(e);
        assertNotNull(played.eventLog(), "played on the ECS engine");
        for (List<Integer> goals : List.of(played.homeGoalMinutes(), played.awayGoalMinutes())) {
            for (Integer g : goals) {
                assertTrue(g <= minute, "the ECS match ends at the stop: " + g);
            }
        }

        instant.apply(p, instant.compute(p));
        assertEquals(minute, match.getAbandonedAtMinute().intValue());
        assertEquals(FogStops.WHY, match.getAbandonedWhy());
        assertTrue(DarkStops.stopped(match));
        for (List<Integer> goals : List.of(match.getHomeGoalMinutes(), match.getAwayGoalMinutes())) {
            for (Integer g : goals) {
                assertTrue(g < minute, "no goal after the stop: " + g);
            }
        }
        assertFalse(DarkStops.replayDue(world.game, match), "a friendly is not replayed");
        assertEquals(LanguageModLoader.format("fogstop_score_stands", String.valueOf(minute)),
                DarkStops.resultLine(match), "the letter says fog");
    }

    @Test
    void darknessAndFogShareOneStopAndOneVoidsBudget() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(NOV_1890);
        long[] found = seedStopping(match, home, 0, 90);
        match.setDarkVoids(1); // voided once already, for darkness: the budget (darkMaxVoids 1) is spent
        assertEquals(0, fogMinute(found[0], match, home), "a fixture voided once is seen through, fog or not");
        match.setDarkVoids(null);

        // a late November kick-off may run into the dark and the fog: the earlier stop wins, and only one
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setMatchDateTime(NOV_1890.withHour(15).withMinute(30));
        int both = 0;
        for (long seed = 1; seed < 3000 && both < 3; seed++) {
            int fog = fogMinute(seed, match, home);
            int dark = DarkStops.decide(era(), match, home, false, null,
                    RandomSource.seeded(seed).fork("darkstop:" + MatchSimulator.matchKeyOf(match)));
            if (fog == 0 || dark == 0) {
                continue;
            }
            both++;
            MatchSimulator.Prepared p = new MatchSimulator(application, RandomSource.seeded(seed),
                    new InstantMatchEngine()).prepare(match);
            assertEquals(Math.min(fog, dark), p.stopMinute(), "the earlier of the two");
            assertEquals(fog < dark ? FogStops.WHY : DarkStops.WHY, p.stopWhy());
            assertEquals(p.stopMinute(), p.fixture().abandonAtMinute());
            assertTrue(p.fogMinute() == 0 || p.darkMinute() == 0, "never both");
        }
        assertTrue(both > 0, "some seeds draw both a dark and a fog stop");
    }

    @Test
    void anAiClubsFogboundLeagueMatchIsReplayedAndOnlyTheReplayCounts() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club home = world.club(0);
        Club away = world.club(1);
        Person owner = new Person();
        owner.setCurrentClubId(world.club(2).getId()); // the player's club is not in it
        world.game.setOwner(owner);
        world.game.setGameDate(NOV_1890.withHour(9));
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(NOV_1890);
        takeGate(home, match);
        long[] found = seedStopping(match, home, 0, 60);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(found[0]), new InstantMatchEngine());
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        int lettersBefore = world.game.getAllMessages().size();

        recorder.play(match, sim);
        assertFalse(match.getIsPlayed(), "the fogbound match does not count");
        assertEquals(0, home.getMatchesPlayed());
        assertEquals(FogStops.WHY, match.getPostponedWhy());
        assertEquals(FogStops.WHY, match.getDarkVoidWhy());
        assertEquals((int) found[1], match.getDarkVoidMinute().intValue());
        assertEquals(1, match.getDarkVoids().intValue(), "the one voids budget");
        assertTrue(match.getMatchDateTime().toLocalDate().isAfter(NOV_1890.toLocalDate()), "replayed later");
        assertNotNull(match.getDarkGate(), "the gate choice, as for darkness");
        assertNotNull(match.getDarkGate().getPolicy(), "the AI secretary chooses at once (D31)");
        assertTrue(com.rndmodgames.futtoboru.engine.fans.Supporters.causeLine(home.getSupporters(), 3)
                .contains("fog"), "the supporters remember a fogbound gate");
        assertEquals(lettersBefore, world.game.getAllMessages().size(), "two AI clubs: no letter to the player");

        world.game.setGameDate(match.getMatchDateTime());
        assertTrue(recorder.play(match, sim));
        assertTrue(match.getIsPlayed(), "the replay is seen through");
        assertNull(match.getAbandonedAtMinute());
        assertEquals(1, home.getMatchesPlayed());
        assertEquals(1, away.getMatchesPlayed());
        assertTrue(DarkStops.resultLine(match).contains(String.valueOf(found[1])), "the replay names the void meeting");
        assertEquals(LanguageModLoader.format("fogstop_replay_line", String.valueOf(found[1]),
                match.getDarkVoidScore()), DarkStops.resultLine(match));
    }

    @Test
    void thePlayersClubReadsThatTheFogStoppedItsMatch() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        match.setMatchDateTime(NOV_1890);
        takeGate(world.club(0), match);
        long[] found = seedStopping(match, world.club(0), 0, 60);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(found[0]), new InstantMatchEngine());
        int before = world.game.getAllMessages().size();
        new MatchResultRecorder(application, world.engine.getMessageManager()).play(match, sim);
        assertEquals(before + 1, world.game.getAllMessages().size());
        Message letter = world.game.getAllMessages().get(before);
        assertTrue(letter.getTitle().toLowerCase(java.util.Locale.ROOT).contains("fog"), letter.getTitle());
        assertTrue(letter.getPlainTextMessage().contains("fog"), letter.getPlainTextMessage());
        assertTrue(letter.getPlainTextMessage().contains(String.valueOf(found[1])), letter.getPlainTextMessage());
        Message gate = null;
        for (Message s : world.game.getScheduledMessages()) {
            if (com.rndmodgames.futtoboru.engine.finances.DarkGates.MSG_LETTER.equals(s.getMessageType())) {
                gate = s;
            }
        }
        assertNotNull(gate, "the committee asks about the gate, as for darkness");
        assertTrue(gate.getPlainTextMessage().contains("for fog"), gate.getPlainTextMessage());
    }

    /** The home club took a gate of 80 from 4,000 at {@code match} (the stopped meeting's gate to decide). */
    private static void takeGate(Club home, Match match) {
        java.math.BigDecimal taken = new java.math.BigDecimal("80.00");
        match.setAttendance(4000);
        match.setMatchRevenue(taken);
        home.getMatchIncomes().add(new com.rndmodgames.futtoboru.data.MatchIncome(match.getId(), home.getId(), taken,
                4000, match.getMatchDateTime(), Match.LEAGUE_MATCH));
        home.setClubBalance(new java.math.BigDecimal("1000.00"));
    }

    @Test
    void theNumbersAreEraData() {
        FogParams p = params();
        assertEquals(11, p.monthFirst());
        assertEquals(1, p.monthLast());
        assertEquals(0.15, p.thickenChance(), 0);
        assertEquals(1.2, p.thickenMax(), 0);
        assertEquals(20, p.thickenMinutes());
        assertEquals(25, p.fullVisibilityM(), 0);
        assertEquals(0.1, p.maxHazard(), 0);
        FogParams none = FogParams.of(com.rndmodgames.futtoboru.engine.era.EraRules.on(NOV_1890.toLocalDate(), null)
                .with(java.util.Map.of(FogParams.THICKEN_CHANCE, 0.0), "test"));
        RandomSource rng = RandomSource.seeded(5);
        for (int i = 0; i < 100; i++) {
            assertEquals(0, FogStops.stopMinute(MISTY, NOV_1890.toLocalDate(), null, rng.fork("n" + i), none),
                    "no thickening, no stop");
        }
    }
}
