package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CAREER-04a on a seeded game: the player's answered letters become deeds by the day step; a letter he handed over
 * teaches him 35%, one under a standing policy 20%, and the staff man who answered learns the rest; a single-answer
 * letter teaches nothing; an answer taken back inside the undo window teaches nothing; the player's level reads its
 * rows, the delegate always Normal; the craft survives a save.
 */
@Tag("slow")
class CraftDeskTests extends BaseTest {

    private static SaveGame g;
    private static Club mine;
    private static Person me;
    private static Person trainer;
    private static long nextId = 9_000_000L;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        mine = g.getCurrentClub();
        me = g.getOwner();
        StaffRoles.ensure(g, g.getGameDate(), application.random());
        trainer = StaffRoles.trainerOf(g, mine);
        assertNotNull(mine);
        assertNotNull(trainer, "the club has a trainer");
        // the new game's own letters are noted once, so each test sees only its own
        CraftLearning.daily(g, today());
        CraftLearning.daily(g, today().plusDays(1));
    }

    @BeforeEach
    void fresh() {
        me.setCraft(null);
        trainer.setCraft(null);
        g.getWorld().remove(DifficultyOptions.DIFFICULTY);
    }

    private static LocalDate today() {
        // a Tuesday: the day after is no Monday, so the practice is not yet spent on growth
        return g.getGameDate().toLocalDate().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.TUESDAY));
    }

    /** a signing proposal (negotiating, no outcome to wait for) on the player's desk */
    private static Message letter() {
        Message m = new Message();
        m.setId(nextId++);
        m.setTitle("Signing proposal");
        m.setMessageType(ContractManager.MESSAGE_SIGNING_PROPOSAL);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(today().atStartOfDay());
        m.setNeedsReply(true);
        g.getAllMessages().add(m);
        return m;
    }

    private static Message delegated(boolean byPolicy, int options) {
        Message m = letter();
        m.setHandledByPersonId(trainer.getId());
        m.setHandledByRole("trainer");
        m.setHandledOn(today().atStartOfDay());
        m.setHandledWeighed(new java.util.ArrayList<>(options == 1 ? List.of("a") : List.of("a", "b")));
        m.setHandledByPolicy(byPolicy ? Boolean.TRUE : null);
        return m;
    }

    private static double negotiating(Person p) {
        return p.getCraft() == null ? 0 : p.getCraft().getPractice().getOrDefault(CraftLearning.NEGOTIATING, 0.0);
    }

    @Test
    void aLetterHeAnswersHimselfTeachesHimInFull() {
        Message m = letter();
        assertTrue(com.rndmodgames.futtoboru.engine.messages.ReplyMarks.answered(g, m), "no proposal waits: answered");
        CraftLearning.daily(g, today());
        assertEquals(CraftLearning.W_LETTER, negotiating(me), 1e-9);
        assertEquals("done", m.getCraftNote());
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(CraftLearning.W_LETTER, negotiating(me), 1e-9, "a letter is counted once");
        g.getAllMessages().remove(m);
    }

    @Test
    void delegationSplitsTheLearning35And20() {
        Message byHand = delegated(false, 2);
        CraftLearning.daily(g, today());
        assertEquals(0, negotiating(me), 1e-9, "inside the undo window nothing is counted yet");
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(CraftLearning.W_LETTER * 0.35, negotiating(me), 1e-9, "35% when he handed it over");
        assertEquals(CraftLearning.W_LETTER * 0.65, negotiating(trainer), 1e-9, "the trainer learns the rest");
        String why = CraftLearning.whyLines(me, 1).get(0);
        assertTrue(why.startsWith("craft_why_hand"), why);
        assertTrue(WhyLine.text(why).contains("about a third"), WhyLine.text(why));
        g.getAllMessages().remove(byHand);

        fresh();
        Message byPolicy = delegated(true, 2);
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(CraftLearning.W_LETTER * 0.20, negotiating(me), 1e-9, "20% under a standing policy");
        assertEquals(CraftLearning.W_LETTER * 0.80, negotiating(trainer), 1e-9);
        assertTrue(WhyLine.text(CraftLearning.whyLines(me, 1).get(0)).contains("about a fifth"));
        g.getAllMessages().remove(byPolicy);
    }

    @Test
    void aSingleAnswerLetterAndANoticeTeachNothing() {
        Message single = delegated(false, 1);
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(0, negotiating(me), 1e-9);
        assertEquals(0, negotiating(trainer), 1e-9);
        assertEquals("done", single.getCraftNote());
        g.getAllMessages().remove(single);

        Message notice = letter();
        notice.setMessageType("FIXTURE_RELEASE");
        notice.setIsRead(true); // read: "answered" for a plain notice
        CraftLearning.daily(g, today());
        assertNull(me.getCraft() == null ? null : me.getCraft().getPractice().get(CraftLearning.ADMINISTRATION));
        assertTrue(me.getCraft() == null || me.getCraft().getDeeds().isEmpty(), "no deed from a notice");
        g.getAllMessages().remove(notice);
    }

    @Test
    void anAnswerTakenBackTeachesNothing() {
        Message m = delegated(false, 2);
        CraftLearning.daily(g, today());
        // DelegateUndo.undo clears the stamp and calls forget; the letter is his again
        m.setHandledByPersonId(null);
        m.setHandledByRole(null);
        m.setHandledOn(null);
        m.setHandledWeighed(null);
        m.setDelegationTakenBack(Boolean.TRUE);
        CraftLearning.forget(m);
        m.setNeedsReply(null); // not yet answered by him
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(0, negotiating(me), 1e-9);
        assertEquals(0, negotiating(trainer), 1e-9, "the delegate's taken-back answer teaches him nothing either");
        // he answers it himself: one deed, his full share
        m.setNeedsReply(true);
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(CraftLearning.W_LETTER, negotiating(me), 1e-9);
        g.getAllMessages().remove(m);
    }

    @Test
    void thePlayersLevelReadsItsRowsAndTheDelegateStaysNormal() {
        DifficultyOptions.record(g, Difficulty.EASY, null);
        assertEquals(CraftRates.of(Difficulty.EASY, null), CraftRates.forMan(g, me));
        assertEquals(CraftRates.normal(), CraftRates.forMan(g, trainer), "the AI and staff always learn on Normal");
        Message m = delegated(true, 2);
        CraftLearning.daily(g, today().plusDays(1));
        assertEquals(CraftLearning.W_LETTER * 1.0, negotiating(me), 1e-9, "Easy: a delegated desk teaches in full");
        assertEquals(CraftLearning.W_LETTER * 0.80, negotiating(trainer), 1e-9, "the trainer at Normal numbers");
        g.getAllMessages().remove(m);
        DifficultyOptions.record(g, Difficulty.NORMAL, null);
        assertEquals(CraftRates.normal(), CraftRates.forMan(g, me));
    }

    @Test
    void talksAndStatementsAreDeedsOfTheirSkills() {
        com.rndmodgames.futtoboru.data.Player man = mine.getPlayers().get(0);
        double first = CraftLearning.talks(g, man, 1, today());
        assertTrue(first >= 0.5 && first <= 1.5, "weight 1 times the man's stakes: " + first);
        assertEquals(0, CraftLearning.talks(g, man, 2, today().plusDays(3)), 1e-9, "the same man within 30 days");
        assertTrue(CraftLearning.statement(g, "paper-a", today()) > 0);
        assertTrue(me.getCraft().getPractice().get(CraftLearning.PRESS) > 0);
        CraftLearning.aiSeason(g, me, today());
        assertTrue(me.getCraft().getPractice().containsKey(CraftLearning.PRESS),
                "the aggregate AI step never touches the player's man");
    }

    @Test
    void theCraftSurvivesASave() {
        Message m = delegated(true, 2);
        CraftLearning.daily(g, today().plusDays(1));
        me.craft().setPress(12);
        me.craft().getProgress().put(CraftLearning.PRESS, 0.25);
        LoadResult result = SaveCodec.decode(SaveCodec.encode(g, "craft", LocalDateTime.of(1888, 9, 1, 0, 0)));
        assertTrue(result.isLoaded(), result.toString());
        SaveGame loaded = result.getGame();
        Person again = loaded.getOwner();
        assertEquals(12, CraftLearning.level(again, CraftLearning.PRESS));
        assertEquals(0.25, again.getCraft().getProgress().get(CraftLearning.PRESS), 1e-9);
        assertEquals(me.getCraft().getPractice(), again.getCraft().getPractice());
        assertEquals(me.getCraft().getDeeds(), again.getCraft().getDeeds());
        assertEquals(me.getCraft().getWhy(), again.getCraft().getWhy());
        Message back = null;
        for (Message x : loaded.getAllMessages()) {
            if (m.getId().equals(x.getId())) {
                back = x;
            }
        }
        assertNotNull(back);
        assertTrue(back.wasByPolicy());
        assertEquals("done", back.getCraftNote());
        g.getAllMessages().remove(m);
    }
}
