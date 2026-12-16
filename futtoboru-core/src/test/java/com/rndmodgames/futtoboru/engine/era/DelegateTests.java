package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Constants;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * W-13: the club's delegate. The player's seat votes as he chose (Living), a tabled motion needs a seconder, Standing
 * moves, Historical is ceremonial (the schedule stays empty) and the book survives a save.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class DelegateTests {

    private static final String LAW = "fa-test-law";
    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();
    /** no draw band, so every vote is its stance; formation 0.5 */
    private static final Constants FLAT = new Constants(0.5, 0.9, 3, 12, 10, 8, 3, 0.05, 0, 0.10, 0.05, 0.05);
    private static final LocalDate MEETING = LocalDate.of(1889, 6, 1);

    private static EraProfile era(String pressure) throws IOException {
        return era(pressure, "1892-09-01");
    }

    private static EraProfile era(String pressure, String effective) throws IOException {
        String ev = "{\"id\":\"" + LAW + "\",\"kind\":\"rule\",\"authority\":\"fa\",\"announced\":\"1892-06-01\","
                + "\"effective\":\"" + effective + "\",\"effects\":[],\"message\":{\"key\":\"era.test\"},"
                + "\"confidence\":\"placeholder\",\"activation\":\"V\",\"pressure\":\"" + pressure
                + "\",\"coded\":true}";
        try (InputStream in = DelegateTests.class.getClassLoader().getResourceAsStream("gamedata/core/era/baseline.json")) {
            return EraProfile.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), List.of("[" + ev + "]"));
        }
    }

    private static Body fa(double majority) {
        return new Body("fa", "FA", 6, 1, LocalDate.of(1863, 10, 26), List.of(), "*", 2, majority);
    }

    private static Club club(long id, double balance) {
        Club c = new Club();
        c.setId(id);
        c.setClubBalance(BigDecimal.valueOf(balance));
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        england.setDataId("england"); // GBH-01: the FA seats English clubs
        c.setCountry(england);
        return c;
    }

    /** Club 1 is the player's; the rest as given. */
    private static SaveGame world(WorldMode mode, EraProfile era, double... others) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, mode);
        List<Club> clubs = new ArrayList<>();
        clubs.add(club(1, 900));
        for (int i = 0; i < others.length; i++) {
            clubs.add(club(i + 2, others[i]));
        }
        g.setAllClubs(clubs);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        Meetings.ensureSeeded(g, era, DATA);
        return g;
    }

    private static Meetings.Motion meet(SaveGame g, EraProfile era, double majority) {
        Meetings.Meeting m = Meetings.meet(g, fa(majority), MEETING, RandomSource.seeded(3), FLAT, era);
        return m.motions().isEmpty() ? null : m.motions().get(0);
    }

    @Test
    void thePlayersVoteCountsInLivingHistory() throws IOException {
        EraProfile era = era(PressureLedger.CROWD_SAFETY);
        // two well-off clubs back the costly law, one poor club opposes it; the player's seat decides at 60%
        Meetings.Motion forIt = null;
        Meetings.Motion againstIt = null;
        for (Delegate.Choice choice : Delegate.Choice.values()) {
            SaveGame g = world(WorldMode.LIVING_HISTORY, era, 900, 900, -900);
            g.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
            Delegate.vote(g, "fa", 1889, LAW, choice);
            Meetings.Motion m = meet(g, era, 0.6);
            assertNotNull(m, choice.toString());
            if (choice == Delegate.Choice.FOR) {
                forIt = m;
            } else if (choice == Delegate.Choice.AGAINST) {
                againstIt = m;
            }
            if (choice == Delegate.Choice.ABSTAIN) {
                assertEquals(3, m.cast(), "an abstention is not cast");
            }
        }
        assertEquals(Meetings.PASSED, forIt.outcome(), forIt.toString());
        assertEquals(Meetings.FAILED, againstIt.outcome(), againstIt.toString());
        assertTrue(forIt.why().stream().anyMatch(w -> w.contains("your delegate")));
    }

    @Test
    void noAnswerIsAnAbstention() throws IOException {
        EraProfile era = era(PressureLedger.CROWD_SAFETY);
        SaveGame g = world(WorldMode.LIVING_HISTORY, era, 900, 900, -900);
        g.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
        assertEquals(Delegate.Choice.ABSTAIN, Delegate.choice(g, "fa", 1889, LAW));
        Meetings.Motion m = meet(g, era, 0.6);
        assertEquals(3, m.cast());
        assertEquals(Meetings.PASSED, m.outcome(), "two of the three other seats are for");
        assertNull(g.getDelegateStanding(), "an abstention leaves Standing alone");
    }

    @Test
    void votingWithTheWinnersRaisesStanding() throws IOException {
        EraProfile era = era(PressureLedger.CROWD_SAFETY);
        SaveGame won = world(WorldMode.LIVING_HISTORY, era, 900, 900, -900);
        won.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
        Delegate.vote(won, "fa", 1889, LAW, Delegate.Choice.FOR);
        meet(won, era, 0.6);
        assertEquals(Delegate.START + Delegate.WIN, Delegate.standing(won).points());
        SaveGame lost = world(WorldMode.LIVING_HISTORY, era, 900, 900, -900);
        lost.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
        Delegate.vote(lost, "fa", 1889, LAW, Delegate.Choice.AGAINST);
        meet(lost, era, 0.6); // 2 of 4 for: fails, and he voted against: with the winners
        assertEquals(Delegate.START + Delegate.WIN, Delegate.standing(lost).points());
        SaveGame beaten = world(WorldMode.LIVING_HISTORY, era, 900, 900, -900);
        beaten.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
        Delegate.vote(beaten, "fa", 1889, LAW, Delegate.Choice.FOR);
        meet(beaten, era, 0.9); // fails: he voted for, with the losers
        assertEquals(Delegate.START, Delegate.standing(beaten).points());
        assertEquals(3, Delegate.standing(won).stars());
    }

    @Test
    void aTabledMotionWithASeconderIsVotedBelowTheThreshold() throws IOException {
        EraProfile era = era(PressureLedger.SOLVENCY);
        // solvency at 45%: no motion forms; one club in the red wants it and seconds
        SaveGame g = world(WorldMode.LIVING_HISTORY, era, 900, 900, -900);
        g.getPressureLedger().put(PressureLedger.SOLVENCY, "45,45,45,45");
        assertNull(meet(world(WorldMode.LIVING_HISTORY, era, 900, 900, -900), era, 0.5), "nothing formed, nothing voted");
        assertTrue(Delegate.table(g, DATA, "fa", 1889, LAW));
        assertFalse(Delegate.table(g, DATA, "fa", 1889, "other"), "one motion a year");
        Meetings.Motion m = meet(g, era, 0.5);
        assertNotNull(m);
        assertEquals(Meetings.PASSED, m.outcome(), "the player and the club in the red are for: 2 of 4");
        assertTrue(Delegate.tabledState(g, 1889).equals("passed"), Delegate.tabledState(g, 1889));
        assertEquals(Delegate.START + Delegate.TABLE_PASSES, Delegate.standing(g).points());
        assertEquals(MEETING.withYear(1889).withMonth(9), EraSchedule.dates(g).get(LAW));
    }

    @Test
    void aTabledMotionWithoutASeconderLapsesAndCostsStanding() throws IOException {
        EraProfile era = era(PressureLedger.SOLVENCY);
        SaveGame g = world(WorldMode.LIVING_HISTORY, era, 900, 900, 900); // nobody is in the red
        g.getPressureLedger().put(PressureLedger.SOLVENCY, "45,45,45,45");
        assertTrue(Delegate.table(g, DATA, "fa", 1889, LAW));
        Meetings.Motion m = meet(g, era, 0.5);
        assertEquals(Meetings.LAPSED, m.outcome());
        assertEquals("lapsed", Delegate.tabledState(g, 1889));
        assertEquals(Delegate.START + Delegate.TABLE_LAPSES, Delegate.standing(g).points());
        assertNull(EraSchedule.dates(g).get(LAW), "still pending");
        assertTrue(Meetings.log(g).get("1889-06-01 fa").contains(LAW + "=lapsed"));
    }

    @Test
    void historicalIsCeremonialTheScheduleStaysEmpty() throws IOException {
        EraProfile era = era(PressureLedger.CROWD_SAFETY, "1889-09-01");
        LivingHistoryData data = new LivingHistoryData(Map.of("fa", fa(0.5)), FLAT);
        SaveGame g = world(WorldMode.HISTORICAL, era, 900, 900, -900);
        g.setGameDate(LocalDateTime.of(1889, 5, 18, 4, 0));
        List<Message> sent = Delegate.daily(g, LocalDate.of(1889, 5, 18), null, data, era);
        assertEquals(1, sent.size(), "the letter comes fourteen days before the meeting");
        Message letter = sent.get(0);
        assertEquals(Delegate.MSG_BRIEF, letter.getMessageType());
        Delegate.Brief b = Delegate.brief(g, data, era, "fa", 1889);
        assertTrue(b.ceremonial());
        assertEquals(1, b.motions().size());
        assertTrue(b.tableable().isEmpty(), "no tabling in a history that cannot change");
        assertFalse(Delegate.table(g, data, "fa", 1889, LAW));
        Delegate.vote(g, "fa", 1889, LAW, Delegate.Choice.FOR);
        assertTrue(Delegate.daily(g, LocalDate.of(1889, 5, 18), null, data, era).isEmpty(), "one letter only");
        Delegate.daily(g, MEETING, null, data, era);
        assertEquals(LAW + "=for", g.getDelegateBook().get("minutes 1889-06-01 fa"));
        assertTrue(g.getEraSchedule().isEmpty(), "the sourced date holds: no schedule");
        assertTrue(g.getMeetingLog().isEmpty());
        assertEquals(Delegate.START + Delegate.WIN, Delegate.standing(g).points());
    }

    @Test
    void aLetterAwaitsAnAnswerUntilEveryMotionIsAnswered() throws IOException {
        EraProfile era = era(PressureLedger.CROWD_SAFETY, "1889-09-01");
        LivingHistoryData data = new LivingHistoryData(Map.of("fa", fa(0.5)), FLAT);
        SaveGame g = world(WorldMode.HISTORICAL, era, 900);
        g.setGameDate(LocalDateTime.of(1889, 5, 18, 4, 0));
        Message letter = Delegate.daily(g, LocalDate.of(1889, 5, 18), null, data, era).get(0);
        assertTrue(Boolean.TRUE.equals(letter.getNeedsReply()));
        assertFalse(Delegate.answered(g, "fa", 1889, LAW));
        Delegate.vote(g, "fa", 1889, LAW, Delegate.Choice.AGAINST);
        assertTrue(Delegate.answered(g, "fa", 1889, LAW));
        assertFalse(ReplyMarks.lapsed(letter, LocalDate.of(1889, 5, 30)));
    }

    @Test
    void sandboxHasNoSeatAndNoLetter() throws IOException {
        EraProfile era = era(PressureLedger.CROWD_SAFETY, "1889-09-01");
        LivingHistoryData data = new LivingHistoryData(Map.of("fa", fa(0.5)), FLAT);
        SaveGame g = world(WorldMode.SANDBOX, era, 900);
        assertTrue(Delegate.daily(g, LocalDate.of(1889, 5, 18), null, data, era).isEmpty());
        assertNull(Delegate.brief(g, data, era, "fa", 1889));
        assertTrue(g.getDelegateBook().isEmpty());
    }

    @Test
    void theBookAndStandingSurviveASave() throws IOException {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        Delegate.vote(g, "fa", 1889, LAW, Delegate.Choice.FOR);
        g.getDelegateBook().put("table 1889", LAW);
        g.setDelegateStanding(58);
        String text = SaveCodec.encode(g, "W-13", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult r = SaveCodec.decode(text);
        assertTrue(r.isLoaded(), r.toString());
        assertEquals(g.getDelegateBook(), r.getGame().getDelegateBook());
        assertEquals(58, r.getGame().getDelegateStanding());
        assertEquals(text, SaveCodec.encode(r.getGame(), "W-13", LocalDateTime.of(2000, 1, 1, 0, 0)));
        SaveGame plain = new SaveGame();
        plain.setGameStartDate(g.getGameStartDate());
        plain.setGameDate(g.getGameDate());
        assertTrue(SaveCodec.encode(plain, "W-13", LocalDateTime.of(2000, 1, 1, 0, 0)).indexOf("delegateStanding") < 0,
                "an old save writes nothing new");
    }
}
