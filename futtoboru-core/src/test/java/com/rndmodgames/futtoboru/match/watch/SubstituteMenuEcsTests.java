package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC65-09: the watch screen's Substitute button reads the live match with the referee's own check: hidden without a
 * bench (1888), greyed for a fit man in 1965-66 England (injured only), open once a man is carried off; the order it
 * sends goes down the logged command path and the man comes on in the engine.
 */
class SubstituteMenuEcsTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final int HURT_SLOT = 4;
    private static final long ORDER_AT = 100;

    private static RulesProfile league(LocalDate day) {
        int season = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1;
        return RulesProfile.fromEra(ERA.scoped(day, "england", "football-league", null), season);
    }

    private static EcsMatchEngine.Live start(RulesProfile rules, List<AthleteInputs> bench) {
        PhysicsParams p = new PhysicsParams();
        p.rules = rules;
        EcsMatchInput input = new EcsMatchInput("tac6509", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1,
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(bench), TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING));
        return new EcsMatchEngine(p).start(input, RandomSource.seeded(1965L).fork("match:tac6509"));
    }

    private static List<AthleteInputs> oneMan() {
        return List.of(AthleteInputs.stub(Position.HALF_BACK));
    }

    private static PlayStateComponent play(MatchWorld world) {
        for (Entity e : world.engine().getEntities()) {
            PlayStateComponent p = e.getComponent(PlayStateComponent.class);
            if (p != null) {
                return p;
            }
        }
        throw new AssertionError("no laws");
    }

    private static void carryOff(MatchWorld world, int slot) {
        for (Entity e : world.engine().getEntities()) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b != null && b.team == Team.HOME && b.slot == slot) {
                e.getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 1);
                return;
            }
        }
        throw new AssertionError("no body " + slot);
    }

    private static void playTo(EcsMatchEngine.Live live, long tick) {
        PlayStateComponent play = play(live.world());
        while (!live.finished() && (live.ticksDone() < tick || !play.inPlay())) {
            live.tick();
        }
    }

    private static SubstituteMenu.State state(EcsMatchEngine.Live live) {
        return SubstituteMenu.of(live, Team.HOME, slot -> "Man" + slot, place -> "Bench" + place);
    }

    @Test
    void in1888ThereIsNoButton() {
        EcsMatchEngine.Live live = start(RulesProfile.season1888(), List.of());
        playTo(live, ORDER_AT);
        SubstituteMenu.State st = state(live);
        assertFalse(st.shown(), "no bench named before 1965");
        assertNull(SubstituteMenu.send(live, Team.HOME, HURT_SLOT, 0), "nothing can be sent");
        assertTrue(live.commands().isEmpty());
    }

    @Test
    void in1965AFitSideGreysTheButtonAndAnInjuryOpensIt() {
        EcsMatchEngine.Live live = start(league(LocalDate.of(1965, 9, 4)), oneMan());
        playTo(live, ORDER_AT);
        SubstituteMenu.State fit = state(live);
        assertTrue(fit.shown());
        assertFalse(fit.open());
        assertEquals(Refusal.NOT_INJURED, fit.why());
        assertEquals(11, fit.off().size());
        assertNull(SubstituteMenu.send(live, Team.HOME, 7, 0), "a fit man's order is not sent");
        assertTrue(live.commands().isEmpty());

        carryOff(live.world(), HURT_SLOT);
        SubstituteMenu.State hurt = state(live);
        assertTrue(hurt.open(), "an injured man may be replaced");
        for (SubstituteMenu.Man m : hurt.off()) {
            assertEquals(m.index() == HURT_SLOT ? null : Refusal.NOT_INJURED, m.why(), m.toString());
        }
        assertEquals("Man4", hurt.off().get(HURT_SLOT).name());
        assertEquals(List.of(new SubstituteMenu.Man(0, "Bench0", null)), hurt.bench());
    }

    @Test
    void theOrderSentReachesTheEngineAndTheManComesOn() {
        EcsMatchEngine.Live live = start(league(LocalDate.of(1965, 9, 4)), oneMan());
        playTo(live, ORDER_AT);
        carryOff(live.world(), HURT_SLOT);
        MatchCommand sent = SubstituteMenu.send(live, Team.HOME, HURT_SLOT, 0);
        assertNotNull(sent);
        assertEquals(List.of(sent), live.commands(), "logged on the match's command path");
        assertEquals(MatchCommand.Kind.SUBSTITUTE, sent.kind());
        assertEquals(HURT_SLOT, sent.subSlot());
        assertEquals(0, sent.subBench());
        while (!live.finished()) {
            live.tick();
        }
        MatchEventLog log = live.events();
        int subs = 0;
        for (int i = 0; i < log.size(); i++) {
            assertFalse(log.type(i) == MatchEventType.SUB_REFUSED, "not refused");
            if (log.type(i) == MatchEventType.SUBSTITUTION) {
                subs++;
                assertEquals(MatchEvent.ref(Team.HOME.ordinal(), HURT_SLOT), log.get(i).actor());
            }
        }
        assertEquals(1, subs);
        SubstitutionSystem system = live.substitutes();
        assertEquals(1, system.used(Team.HOME));
    }

    @Test
    void aEuropeanTieIn1965RefusesEvenTheInjuredMan() {
        // CONT-12: the competition's own rule (no substitutes in UEFA cups 1965-66) reaches the ECS laws
        LocalDate day = LocalDate.of(1965, 10, 20);
        RulesProfile tie = RulesProfile.fromEra(com.rndmodgames.futtoboru.engine.era.CompetitionRules.apply(
                ERA.scoped(day, null, "european-cup", null), "european-cup", day), 1965);
        assertFalse(tie.substitutesAllowed());
        EcsMatchEngine.Live live = start(tie, oneMan());
        playTo(live, ORDER_AT);
        carryOff(live.world(), HURT_SLOT);
        SubstituteMenu.State st = state(live);
        assertFalse(st.open(), "no substitute in the tie");
        assertEquals(Refusal.NO_SUBSTITUTES, st.why());
        assertNull(SubstituteMenu.send(live, Team.HOME, HURT_SLOT, 0), "nothing can be sent");
        while (!live.finished()) {
            live.tick();
        }
        MatchEventLog log = live.events();
        for (int i = 0; i < log.size(); i++) {
            assertFalse(log.type(i) == MatchEventType.SUBSTITUTION, "nobody comes on in the tie");
        }
        // the domestic match of the same week keeps the injury substitute
        assertTrue(league(day).substitutesAllowed());
    }

    @Test
    void theButtonsCheckIsTheEnginesCheck() {
        RulesProfile injuries = league(LocalDate.of(1965, 9, 4));
        assertNull(SubstitutionSystem.check(injuries, true, true, 0, true, false));
        assertEquals(Refusal.NOT_INJURED, SubstitutionSystem.check(injuries, true, true, 0, false, false));
        assertEquals(Refusal.LIMIT, SubstitutionSystem.check(injuries, true, true, 1, true, false));
        assertEquals(Refusal.NO_MAN, SubstitutionSystem.check(injuries, false, true, 0, true, false));
        assertEquals(Refusal.ALREADY_OFF, SubstitutionSystem.check(injuries, true, false, 0, true, false));
        assertEquals(Refusal.NO_SUBSTITUTES,
                SubstitutionSystem.check(RulesProfile.season1888(), true, true, 0, true, false));
        assertNull(SubstitutionSystem.check(league(LocalDate.of(1967, 9, 2)), true, true, 0, false, false),
                "1967-68: any man");
        // the button's one why: the limit tells more than a fit man, a fit man more than an empty bench place
        assertEquals(Refusal.LIMIT, SubstituteMenu.telling(Refusal.NOT_INJURED, Refusal.LIMIT));
        assertEquals(Refusal.NOT_INJURED, SubstituteMenu.telling(Refusal.NO_MAN, Refusal.NOT_INJURED));
    }
}
