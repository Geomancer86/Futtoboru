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

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Constants;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * W-06: the minutes letter after a Living meeting, the ceremonial minutes in Historical, the press editorial on a
 * notable result, nothing in Sandbox, and the Authorities page's Meeting card data.
 */
class MinutesTests {

    private static final String LAW = "fa-test-law";
    private static final Constants FLAT = new Constants(0.5, 0.9, 3, 12, 10, 8, 3, 0.05, 0, 0.10, 0.05, 0.05);
    private static final LocalDate MEETING = LocalDate.of(1889, 6, 1);
    private static final Body FA = new Body("fa", "FA", 6, 1, LocalDate.of(1863, 10, 26), List.of(), "*", 2, 0.6);
    private static final LivingHistoryData DATA = new LivingHistoryData(Map.of("fa", FA), FLAT);

    private static EraProfile era(String effective) throws IOException {
        String ev = "{\"id\":\"" + LAW + "\",\"kind\":\"rule\",\"authority\":\"fa\",\"announced\":\"1892-06-01\","
                + "\"effective\":\"" + effective + "\",\"effects\":[],\"message\":{\"key\":\"era.test\"},"
                + "\"confidence\":\"placeholder\",\"activation\":\"V\",\"pressure\":\"crowd-safety\",\"coded\":true}";
        try (InputStream in = MinutesTests.class.getClassLoader().getResourceAsStream("gamedata/core/era/baseline.json")) {
            return EraProfile.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), List.of("[" + ev + "]"));
        }
    }

    private static Club club(long id, double balance) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club " + id);
        c.setClubBalance(BigDecimal.valueOf(balance));
        return c;
    }

    private static SaveGame world(WorldMode mode, EraProfile era) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, mode);
        List<Club> clubs = new ArrayList<>(List.of(club(1, 900), club(2, 900), club(3, 900), club(4, -900)));
        g.setAllClubs(clubs);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        Meetings.ensureSeeded(g, era, DATA);
        g.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
        return g;
    }

    private static List<Message> meetAndMinute(SaveGame g, EraProfile era) {
        Meetings.meet(g, FA, MEETING, RandomSource.seeded(3), FLAT, era);
        g.setGameDate(MEETING.atTime(4, 0));
        return Minutes.daily(g, MEETING, null, DATA, era);
    }

    @Test
    void aLivingMeetingSendsMinutesAndAnEditorialOnAPass() throws IOException {
        EraProfile era = era("1892-09-01");
        SaveGame g = world(WorldMode.LIVING_HISTORY, era);
        Delegate.vote(g, "fa", 1889, LAW, Delegate.Choice.FOR);
        List<Message> sent = meetAndMinute(g, era);
        assertEquals(2, sent.size(), "the minutes and the editorial");
        Message minutes = sent.get(0);
        assertEquals(Minutes.MSG_MINUTES, minutes.getMessageType());
        assertTrue(minutes.getTitle().contains("Minutes of the Football Association meeting"), minutes.getTitle());
        String text = minutes.getPlainTextMessage();
        assertTrue(text.contains("Carried: 3 for, 1 against"), text);
        assertTrue(text.contains("1889"), "the date the law takes effect: " + text);
        assertTrue(text.contains(" for ") || text.contains("against"), "a why line: " + text);
        Message editorial = sent.get(1);
        assertEquals(Minutes.MSG_EDITORIAL, editorial.getMessageType());
        assertTrue(editorial.getPlainTextMessage().contains("carried"), editorial.getPlainTextMessage());
        assertTrue(editorial.getPlainTextMessage().contains("/5 stars"), "words + stars (D46)");
        assertTrue(Minutes.daily(g, MEETING, null, DATA, era).isEmpty(), "sent once");
    }

    @Test
    void aQuietFailureGetsMinutesButNoEditorial() throws IOException {
        EraProfile era = era("1892-09-01");
        SaveGame g = world(WorldMode.LIVING_HISTORY, era);
        Delegate.vote(g, "fa", 1889, LAW, Delegate.Choice.AGAINST);
        List<Message> sent = meetAndMinute(g, era);
        assertEquals(1, sent.size(), "a failed, calm, clear division is not an editorial");
        assertTrue(sent.get(0).getPlainTextMessage().contains("Lost"), sent.get(0).getPlainTextMessage());
        assertTrue(sent.get(0).getPlainTextMessage().contains("will return"));
    }

    @Test
    void anUrgentFailureIsAnEditorial() {
        List<Minutes.Entry> e = Minutes.parse("a=failed 1/4 urgent;b=deferred;c=passed 3/4 narrowly");
        assertEquals(3, e.size());
        assertEquals("a", Minutes.notable(e).eventId(), "the urgent loss outranks a close pass");
        assertEquals("c", Minutes.notable(Minutes.parse("a=failed 1/4;c=passed 3/4")).eventId());
        assertNull(Minutes.notable(Minutes.parse("a=failed 1/4;b=deferred;c=lapsed")));
    }

    @Test
    void historicalMinutesAreCeremonial() throws IOException {
        EraProfile era = era("1889-09-01");
        SaveGame g = world(WorldMode.HISTORICAL, era);
        g.setGameDate(LocalDateTime.of(1889, 5, 18, 4, 0));
        Delegate.daily(g, LocalDate.of(1889, 5, 18), null, DATA, era);
        Delegate.vote(g, "fa", 1889, LAW, Delegate.Choice.FOR);
        Delegate.daily(g, MEETING, null, DATA, era);
        g.setGameDate(MEETING.atTime(4, 0));
        List<Message> sent = Minutes.daily(g, MEETING, null, DATA, era);
        assertEquals(1, sent.size(), "minutes, no editorial: history is not changed");
        String text = sent.get(0).getPlainTextMessage();
        assertTrue(text.contains("Your delegate voted for"), text);
        assertTrue(text.contains("sourced date"), text);
        assertTrue(g.getEraSchedule().isEmpty());
    }

    @Test
    void sandboxHasNoMinutes() throws IOException {
        EraProfile era = era("1892-09-01");
        SaveGame g = world(WorldMode.SANDBOX, era);
        g.getMeetingLog().put("1889-06-01 fa", LAW + "=passed 3/4");
        g.getDelegateBook().put("minutes 1889-06-01 fa", LAW + "=for");
        assertTrue(Minutes.daily(g, MEETING, null, DATA, era).isEmpty());
        assertNull(MeetingCard.of(g, DATA, era));
    }

    @Test
    void theMeetingCardShowsNextMeetingMotionsAndTheLastResult() throws IOException {
        EraProfile era = era("1892-09-01");
        SaveGame g = world(WorldMode.LIVING_HISTORY, era);
        g.setGameDate(LocalDateTime.of(1889, 5, 1, 4, 0));
        MeetingCard card = MeetingCard.of(g, DATA, era);
        assertNotNull(card);
        assertEquals("fa", card.bodyId());
        assertEquals(MEETING, card.next());
        assertEquals(1, card.motions().size(), "the formed motion, with its words + stars reading");
        assertTrue(card.motions().get(0).reading().stars() >= 1);
        assertNull(card.lastDate());
        meetAndMinute(g, era);
        g.setGameDate(LocalDateTime.of(1889, 7, 1, 4, 0));
        MeetingCard after = MeetingCard.of(g, DATA, era);
        assertEquals(MEETING, after.lastDate());
        assertEquals(LAW, after.lastResult().get(0).eventId());
        assertFalse(after.lastResult().isEmpty());
        assertEquals(LocalDate.of(1890, 6, 1), after.next());
    }
}
