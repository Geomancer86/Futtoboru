package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventDetector;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCue;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCuePass;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCues;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * PEN-WHISTLE: a penalty is whistled on the tick the referee awards it, not only once the kick is settled. A push in
 * the zone (a penalty offence from 1893) logs PENALTY_AWARDED on the foul's tick, before any kick, whether the wronged
 * side appealed or the referee took it up himself (the adjudicator logs both as a FOUL appeal given, so the tap blows
 * one short whistle on that tick for the two events). Under the 1888 laws the same push is a free kick: no award, no award
 * cue. The tap is output only: the world's state hash is the same with it on or off.
 */
class PenaltyAwardWhistleTest {

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final double HL = Laws.PITCH.halfLength();

    private static PhysicsParams params(int season, boolean ownCall) {
        PhysicsParams p = Laws.params(season);
        p.rules = RulesProfile.fromEra(ERA.at(LocalDate.of(season + 1, 3, 1)), season);
        p.laws.appealPush = ownCall ? 0 : 1;
        p.laws.appealTrip = ownCall ? 0 : 1;
        p.laws.refereeDiscretionShare = ownCall ? 1 : 0;
        p.laws.penaltyAwardShare = 1;
        return p;
    }

    /** What one scene left behind. */
    private record Scene(LawRecord foul, List<MatchEvent> events, SoundCues cues, long stateHash) {
    }

    /**
     * An away forward pushed from behind by a home back near the west goal (home defends west), ball at his feet;
     * ticks until the foul is decided. With {@code tap} the cue tap reads every tick.
     */
    private static Scene push(int season, boolean ownCall, boolean tap) {
        MatchWorld w = Laws.world(params(season, ownCall), 11);
        PitchGeometry pitch = new PitchGeometry(PitchParams.forSeason(season, 110, 70));
        Laws.laws(w).setPitch(pitch);
        Entity a = Laws.player(w, Team.HOME, Position.FULL_BACK, -HL + 7, 0, StrictMath.PI);
        Laws.player(w, Team.AWAY, Position.CENTRE_FORWARD, -HL + 6, 0, StrictMath.PI);
        Entity ball = Laws.ball(w, 0, 20, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        Laws.place(ball, -HL + 5, 0);
        Laws.body(a).vx = -6;
        a.getComponent(MoveCommand.class).set(-6, 0);
        MatchEventDetector detector = new MatchEventDetector(w, pitch, ball, Laws.state(ball),
                new UniformPitch(Surface.DRY, 0), 45, w.params().ballDryMassKg);
        ViewFrame view = new ViewFrame(GraphicsQuality.load());
        view.viewCamera().resize(1280, 720);
        SoundCuePass sounds = null;
        if (tap) {
            sounds = new SoundCuePass(view);
            sounds.setRefereeOnField(w.params().rules.refereeOnField());
            sounds.setEventLog(detector.log());
            w.engine().addSystem(sounds);
            w.setDrawGuard(true);
        }
        LawRecord foul = null;
        for (int t = 0; t < 30 && foul == null; t++) {
            w.tick();
            detector.afterTick();
            if (sounds != null) {
                sounds.capture(w.tickCount() - 1);
            }
            foul = Laws.find(w, LawRecord.FOUL);
        }
        return new Scene(foul, detector.log().events(), view.soundCues(), w.stateHash());
    }

    private static List<MatchEvent> of(Scene s, MatchEventType type) {
        return s.events().stream().filter(e -> e.type() == type).toList();
    }

    private static void assertAwardWhistled(Scene s, String what) {
        assertNotNull(s.foul(), what + ": the push is decided");
        assertTrue(s.foul().given, what + ": given");
        assertEquals(RestartType.PENALTY_KICK.ordinal(), s.foul().restartType, what + ": a penalty");
        List<MatchEvent> awards = of(s, MatchEventType.PENALTY_AWARDED);
        assertEquals(1, awards.size(), what + ": one award");
        MatchEvent award = awards.get(0);
        assertEquals(s.foul().tick, award.tick(), what + ": logged on the tick it is given");
        assertEquals(Team.AWAY, award.side(), what + ": the wronged side takes it");
        assertEquals(LawRecord.FOUL, award.data());
        assertEquals(MatchEventLevel.FULL, award.level(), "no reporter's line");
        assertTrue(of(s, MatchEventType.PENALTY).isEmpty(), what + ": no kick yet");
        SoundCues c = s.cues();
        assertEquals(1, c.count(SoundCue.WHISTLE_SHORT), what + ": one short whistle");
        for (int i = 0; i < c.size(); i++) {
            if (c.cue(i) == SoundCue.WHISTLE_SHORT) {
                assertEquals(s.foul().tick, c.tick(i), what + ": on the award tick");
                assertFalse(c.touchline(i), what + ": the referee on the pitch blows it");
            }
        }
    }

    @Test
    void anAppealedPenaltyIsWhistledOnTheAwardTick() {
        Scene s = push(1893, false, true);
        assertAwardWhistled(s, "appealed");
        assertEquals(1, of(s, MatchEventType.FOUL).size(), "the appeal is logged too (one whistle for both)");
    }

    @Test
    void aPenaltyTheRefereeGivesHimselfIsWhistledOnTheAwardTick() {
        Scene s = push(1893, true, true);
        assertAwardWhistled(s, "own call");
        assertEquals(1, of(s, MatchEventType.FOUL).size(), "the own call is logged as a FOUL given (one whistle for both)");
    }

    @Test
    void the1888LawsGiveNoPenaltyAndNoAwardCue() {
        Scene s = push(1888, false, true);
        assertNotNull(s.foul());
        assertTrue(s.foul().given);
        assertEquals(RestartType.FREE_KICK.ordinal(), s.foul().restartType, "1888-89: a free kick");
        assertTrue(of(s, MatchEventType.PENALTY_AWARDED).isEmpty(), "no award before 1891");
        assertTrue(of(s, MatchEventType.PENALTY).isEmpty());
    }

    @Test
    void theCueTapChangesNoBitOfTheMatch() {
        for (int season : new int[] { 1888, 1893 }) {
            for (boolean ownCall : new boolean[] { false, true }) {
                Scene on = push(season, ownCall, true);
                Scene off = push(season, ownCall, false);
                assertEquals(off.stateHash(), on.stateHash(), season + " own call " + ownCall);
                assertEquals(off.events(), on.events(), season + " own call " + ownCall);
                assertEquals(0, off.cues().pushed());
            }
        }
    }
}
