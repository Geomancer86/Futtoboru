package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.RetainedWatch;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Advice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Reason;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.TrainerFacts;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Voice;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02g: the committee remembers a retained-list decision only when it went against the advice and turned out
 * badly: kept against the committee and declined; let go against the trainer or the committee and did well elsewhere.
 * A decision with the advice, or one the committee itself took, never counts.
 */
class RetainedMemoryTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1889, 5, 1, 0, 0);
    private static final LocalDateTime NEXT_APRIL = LocalDateTime.of(1890, 4, 16, 0, 0);

    private static final Voice KEEP = new Voice(Verdict.KEEP, List.of(Reason.FIRST_ELEVEN), null);
    private static final Voice LET_GO = new Voice(Verdict.LET_GO, List.of(Reason.AGE_VETERAN), null);

    private long ids = 100;

    private Advice man(String lastname, PlayerContract.Retain retain, PlayerContract.Answer answer, Voice trainer,
            Voice committee) {
        Person person = new Person();
        person.setId(ids++);
        person.setName("John");
        person.setLastname(lastname);
        Player p = new Player();
        p.setPerson(person);
        p.setId(person.getId());
        PlayerContract c = new PlayerContract();
        c.setPlayerId(p.getId());
        c.setRetain(retain);
        c.setAnswer(answer);
        return new Advice(p, c, trainer, committee, null, null);
    }

    private static ClubCommittee committee() {
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(50);
        return c;
    }

    private static Set<PlayerContract> none() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    @Test
    void keptAgainstTheCommitteeAndDeclinedIsRemembered() {
        ClubCommittee c = committee();
        List<CommitteeMover> regrets = RetainedMemory.atRollover(c, List.of(
                man("Holmes", PlayerContract.Retain.RETAINED, PlayerContract.Answer.DECLINED, KEEP, LET_GO)), none(),
                MAY, NEXT_APRIL);
        assertEquals(1, regrets.size());
        CommitteeMover r = regrets.get(0);
        assertEquals(CommitteeMover.RETAINED_KEPT_DECLINED, r.getCause());
        assertEquals("John Holmes", r.getSubject());
        assertFalse(r.isUp());
        assertTrue(r.isRetainedList());
        assertEquals(50 - RetainedMemory.REGRET_WEIGHT, c.getConfidence(), "it costs confidence");
        assertEquals(r, c.getRetainedRegrets().get(0), "named later on the Committee screen");
        assertEquals(r, c.getMovers().get(0), "and among the movers");
        String words = LanguageModLoader.format("committee_mover_" + r.getCause(), r.args(""));
        assertTrue(words.contains("John Holmes") && !words.contains("{"), words);
    }

    @Test
    void aDecisionWithTheAdviceOrOneThatTurnedOutWellIsNot() {
        ClubCommittee c = committee();
        List<Advice> advice = List.of(
                // kept as the committee advised, declined: not against advice
                man("A", PlayerContract.Retain.RETAINED, PlayerContract.Answer.DECLINED, LET_GO, KEEP),
                // kept against the committee, but he stayed: no harm done
                man("B", PlayerContract.Retain.RETAINED, PlayerContract.Answer.ACCEPTED, KEEP, LET_GO),
                // let go as both advised: nothing to watch
                man("C", PlayerContract.Retain.NOT_RETAINED, null, LET_GO, LET_GO));
        assertEquals(List.of(), RetainedMemory.atRollover(c, advice, none(), MAY, NEXT_APRIL));
        assertEquals(50, c.getConfidence());
        assertTrue(c.getRetainedRegrets().isEmpty());
        assertTrue(c.getRetainedWatch().isEmpty());
    }

    @Test
    void theCommitteesOwnChoiceIsNeverHeldAgainstTheSecretary() {
        ClubCommittee c = committee();
        Advice kept = man("Holmes", PlayerContract.Retain.RETAINED, PlayerContract.Answer.DECLINED, KEEP, LET_GO);
        Advice gone = man("Ross", PlayerContract.Retain.NOT_RETAINED, null, KEEP, KEEP);
        Set<PlayerContract> byCommittee = none();
        byCommittee.add(kept.contract());
        byCommittee.add(gone.contract());
        assertEquals(List.of(), RetainedMemory.atRollover(c, List.of(kept, gone), byCommittee, MAY, NEXT_APRIL));
        assertTrue(c.getRetainedWatch().isEmpty());
    }

    @Test
    void aManLetGoAgainstTheAdviceIsWatchedUntilTheNextList() {
        ClubCommittee c = committee();
        RetainedMemory.atRollover(c, List.of(
                man("Ross", PlayerContract.Retain.NOT_RETAINED, null, KEEP, LET_GO),
                man("Gray", PlayerContract.Retain.NOT_RETAINED, null, LET_GO, KEEP)), none(), MAY, NEXT_APRIL);
        assertEquals(2, c.getRetainedWatch().size(), "the trainer's or the committee's keep");
        assertEquals("John Ross", c.getRetainedWatch().get(0).getName());
        assertEquals(NEXT_APRIL, c.getRetainedWatch().get(0).getUntil());
        assertEquals(50, c.getConfidence(), "nothing held against him yet");
    }

    @Test
    void heDidWellByTheTrainersOwnRule() {
        Map<String, Double> w = RetainedAdvice.defaults();
        double good = w.get("form-good-from");
        assertTrue(RetainedMemory.didWell(facts(good + 0.2, RetainedMemory.DID_WELL_MIN_PICKED), w));
        assertFalse(RetainedMemory.didWell(facts(good + 0.2, RetainedMemory.DID_WELL_MIN_PICKED - 1), w),
                "too few matches to say");
        assertFalse(RetainedMemory.didWell(facts(good - 0.5, 10), w), "ordinary form");
        assertFalse(RetainedMemory.didWell(facts(0, 10), w), "no rated match");
    }

    @Test
    void theWeeklyCheckEndsAWatchPastItsDayAndSkipsAManStillFree() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club mine = world.club(0);
        ClubCommittee c = committee();
        c.getRetainedWatch().add(new RetainedWatch(424242L, "John Free", NEXT_APRIL));
        c.getRetainedWatch().add(new RetainedWatch(434343L, "John Old", MAY.minusDays(1)));
        List<CommitteeMover> movers = new ArrayList<>();
        assertEquals(0, RetainedMemory.weekly(world.game, mine, c, MAY.plusDays(7), movers));
        assertEquals(1, c.getRetainedWatch().size(), "the old watch ended");
        assertEquals("John Free", c.getRetainedWatch().get(0).getName(), "a free man is still watched");
        assertTrue(movers.isEmpty());
    }

    private static TrainerFacts facts(double form, int picked) {
        return new TrainerFacts(form, picked, 20, 25, 80, 0, 60, 3, 3);
    }
}
