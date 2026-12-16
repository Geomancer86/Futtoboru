package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;

/**
 * ENG-SIDE: the per-man side factors the instant result applies (TR-3a fatigue and rust, VH-4b drink and illness) and
 * the fatigue-scaled knock reach the ECS engine; a settled man costs nothing, so a settled match is bit for bit as
 * before (the golden below was taken on the code before ENG-SIDE).
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class EcsSideFactorsTest extends BaseTest {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 10, 6, 15, 0);

    /** Score, snapshot and stats of the settled match below, played on develop before ENG-SIDE (ecs-0.43). */
    // PASS-WHY (stats T3: long balls counted apart) moved only the stats hash; score and engine snapshot unchanged
    // INST-PAR (D31): the stats line is T4 now (substitutes used appended); stats hash only, score and snapshot unchanged
    // ENG-SIGHT-b (ecs-0.53): the day's mist now dims far men (snapshot unchanged; score 0-0 -> 0-2)
    // ENG-BATCH (ecs-0.54): measured on the merged tree, ENG-SIGHT-b's score with INST-PAR's T4 stats line (ENG-SPIRITS moves nothing at level)
    // FATIGUE-BITE (ecs-0.81): tired men late defend slower and pass looser (engine/ticks.json bite; snapshot unchanged; score 0-2 -> 0-0)
    static final String GOLDEN_SETTLED = "0-0|-1121301959|969088620";

    @Test
    void aSettledManIsReturnedAsHeIs() {
        Player p = new Player();
        p.setId(42L);
        p.setDrinkHabit(0.0); // sober
        p.setConstitution(50.0); // the mean
        AthleteInputs in = EcsMatchEngineAdapter.inputs(p, Position.HALF_BACK, null);
        assertEquals(1.0, EcsMatchEngineAdapter.dayFactor(p, KICK_OFF.toLocalDate()), 0);
        assertSame(in, EcsMatchEngineAdapter.onTheDay(in, p, null));
        assertEquals(1.0, in.knock(), 0);
    }

    @Test
    void aTiredManPlaysWeakerAndIsHurtMoreOften() {
        Player p = new Player();
        p.setId(42L);
        p.setFatigue(95.0);
        p.setConstitution(50.0);
        p.setSpeed(15f);
        double f = EcsMatchEngineAdapter.dayFactor(p, null);
        assertEquals(1 - Fatigue.RESULT_WEIGHT * (95 - Fatigue.RESULT_PIVOT) / 100, f, 1e-12);
        AthleteInputs in = EcsMatchEngineAdapter.inputs(p, Position.HALF_BACK, null);
        AthleteInputs day = EcsMatchEngineAdapter.onTheDay(in, p, null);
        assertEquals(15 * f, day.speed(), 1e-12);
        assertEquals(1 + Fatigue.KNOCK_EXTRA * (95 - Fatigue.START) / 100, day.knock(), 1e-12);
        BodyParams bp = new BodyParams();
        assertEquals(AthleteComponent.from(in, bp).fragility * day.knock(),
                AthleteComponent.from(in.withKnock(day.knock()), bp).fragility, 1e-12);
    }

    @Test
    void aDelicateManIsKnockedMoreAndAToughOneLess() {
        Player p = new Player();
        p.setId(42L);
        p.setDrinkHabit(0.0);
        p.setConstitution(20.0); // delicate
        AthleteInputs in = EcsMatchEngineAdapter.inputs(p, Position.HALF_BACK, null);
        AthleteInputs day = EcsMatchEngineAdapter.onTheDay(in, p, null);
        assertEquals(com.rndmodgames.futtoboru.engine.injuries.Constitution.knockFactor(p), day.knock(), 1e-12);
        assertTrue(day.knock() > 1.0);
        assertEquals(in.speed(), day.speed(), 0); // constitution moves only the knock, not the ratings
        p.setConstitution(80.0); // tough
        assertTrue(EcsMatchEngineAdapter.onTheDay(in, p, null).knock() < 1.0);
        p.setFatigue(95.0); // both: the factors multiply
        assertEquals(Fatigue.knockFactor(p) * com.rndmodgames.futtoboru.engine.injuries.Constitution.knockFactor(p),
                EcsMatchEngineAdapter.onTheDay(in, p, null).knock(), 1e-12);
    }

    @Test
    void aRustyManAndOneJustUpFromIllnessDip() {
        Player rusty = new Player();
        rusty.setId(7L);
        rusty.setFatigue(5.0); // short of work
        assertTrue(EcsMatchEngineAdapter.dayFactor(rusty, KICK_OFF.toLocalDate()) < 1.0);
        Player ill = new Player();
        ill.setId(8L);
        ill.setBackFromIllnessOn(KICK_OFF.minusDays(1));
        assertTrue(EcsMatchEngineAdapter.dayFactor(ill, KICK_OFF.toLocalDate()) < 1.0);
    }

    @Test
    void theSnapshotKeepsTheKnockAndASettledOneIsAsBefore() {
        TeamSheet sheet = TeamSheet.stub(Shape.TWO_THREE_FIVE);
        String settled = EngineSnapshot.encode(1, sheet, TeamStyle.COMBINATION, sheet, TeamStyle.COMBINATION);
        java.util.List<AthleteInputs> players = new java.util.ArrayList<>(sheet.players());
        players.set(4, players.get(4).withKnock(1.27));
        TeamSheet tired = new TeamSheet(Shape.TWO_THREE_FIVE, players);
        String knocked = EngineSnapshot.encode(1, tired, TeamStyle.COMBINATION, sheet, TeamStyle.COMBINATION);
        assertEquals(settled.length(), EngineSnapshot.encode(1, sheet, TeamStyle.DRIBBLING, sheet,
                TeamStyle.DRIBBLING).length());
        assertNotEquals(settled.length(), knocked.length());
        EngineSnapshot.Decoded d = EngineSnapshot.decode(knocked);
        assertNotNull(d);
        assertEquals(1.27, d.homeSheet().players().get(4).knock(), 1e-12);
        assertEquals(1.0, d.homeSheet().players().get(3).knock(), 0);
        assertEquals(1.0, d.awaySheet().players().get(4).knock(), 0);
        boolean[] bare = new boolean[EngineSnapshot.CELLS];
        bare[5] = true;
        EngineSnapshot.Decoded both = EngineSnapshot.decode(EngineSnapshot.encode(1, tired, TeamStyle.COMBINATION,
                sheet, TeamStyle.COMBINATION, bare));
        assertTrue(both.bare()[5]);
        assertEquals(1.27, both.homeSheet().players().get(4).knock(), 1e-12);
    }

    @Test
    void aSettledMatchIsBitForBitAsBeforeAndATiredOneIsNot() {
        assertEquals(GOLDEN_SETTLED, play(false));
        assertNotEquals(GOLDEN_SETTLED, play(true));
    }

    /** One ECS league match of the test world; the home men worn out and rusty when {@code tired}. */
    private String play(boolean tired) {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        for (int c = 0; c < 2; c++) {
            for (Player p : world.club(c).getPlayers()) {
                p.setId(p.getPerson().getId()); // so the sheet picks the real men, not stand-ins
                p.setDrinkHabit(0.0); // sober
                p.setConstitution(50.0); // the mean: no VH-3a knock factor
                if (tired && c == 0) {
                    p.setFatigue(90.0);
                    p.setLastGameOn(LocalDateTime.of(1888, 9, 1, 15, 0));
                }
            }
        }
        world.game.setGameDate(KICK_OFF);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(11), new EcsMatchEngineAdapter());
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        Match match = world.leagueMatch(world.club(0), world.club(1));
        // TRAVEL-01 tires an away side by its journey at kick-off (which moved this snapshot's knocks): the journey is
        // taken as already made, so only the home men's own state differs between the settled and the tired match
        match.setAwayTravelPence(0);
        assertTrue(recorder.play(match, sim));
        return match.getHomeGoals() + "-" + match.getAwayGoals() + "|" + match.getEngineSnapshot().hashCode() + "|"
                + String.valueOf(match.getStats()).hashCode();
    }
}
