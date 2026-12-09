package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * GB-2: the League management committee. AI secretaries stand by their club's stature, the election seats the best
 * Standing + record, the office cap (two, one per route) holds, an answer moves the judged values, a defeat or three
 * low seasons drop one rung, the letters come on their days and Sandbox has none.
 */
class CommitteeTests {

    private static final LocalDate AGM = LocalDate.of(1889, 5, 25);

    /** The League with two committee seats, its clubs = every English club of the test world. */
    private static LivingHistoryData data(int seats) {
        Body league = new Body(Committee.BODY, "Football League", 5, 25, LocalDate.of(1888, 4, 17), List.of(), "*", 0,
                0.5, "england", "league", null, List.of(), List.of(),
                List.of(new LivingHistoryData.Office(Committee.OFFICE, seats)), null, null, Map.of());
        return new LivingHistoryData(Map.of(Committee.BODY, league), LivingHistoryData.loadDefault().constants());
    }

    private static Club club(long id, Double stature) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club " + id);
        c.setClubBalance(BigDecimal.valueOf(500));
        c.setStature(stature);
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        england.setDataId("england");
        c.setCountry(england);
        return c;
    }

    /** Club 1 is the player's (no stature); the others carry the given statures. */
    private static SaveGame world(WorldMode mode, Double... statures) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, mode);
        List<Club> clubs = new ArrayList<>();
        clubs.add(club(1, null));
        for (int i = 0; i < statures.length; i++) {
            clubs.add(club(i + 2, statures[i]));
        }
        g.setAllClubs(clubs);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        return g;
    }

    @Test
    void aiSecretariesStandByTheirClubsStature() {
        SaveGame g = world(WorldMode.LIVING_HISTORY, 80.0, 30.0, null);
        List<Committee.Candidate> c = Committee.candidates(g, data(2), 1889);
        assertEquals(List.of("club:2", "club:4"), c.stream().map(Committee.Candidate::id).toList(),
                "stature 80 and the unset 40 stand, 30 does not; the player was not asked");
        assertFalse(c.stream().anyMatch(Committee.Candidate::player));
    }

    @Test
    void theElectionSeatsTheBestStandingAndRecord() {
        SaveGame won = world(WorldMode.LIVING_HISTORY, 80.0, 70.0);
        won.setDelegateStanding(90);
        assertTrue(Committee.stand(won, 1889, true));
        assertEquals("elected", Committee.elect(won, data(2), 1889));
        assertTrue(Committee.seated(won));
        assertEquals(Integer.valueOf(1889), Committee.since(won, Committee.BODY, Committee.OFFICE));
        assertEquals(List.of(1L, 2L), Committee.members(won, 1889), "the player and the 80 club; the 70 club is out");
        assertEquals(90 + Committee.ELECTED, Delegate.standing(won).points());

        SaveGame lost = world(WorldMode.LIVING_HISTORY, 80.0, 70.0);
        lost.setDelegateStanding(55);
        Committee.stand(lost, 1889, true);
        assertEquals("defeated", Committee.elect(lost, data(2), 1889));
        assertFalse(Committee.seated(lost));
        assertEquals(List.of(2L, 3L), Committee.members(lost, 1889));
    }

    @Test
    void theClubsRecordCounts() {
        assertEquals(1.0, Committee.record(new Stances.ClubState(0, 0, 0, 0, 1, 12, 22)), 1e-9);
        assertEquals(0.0, Committee.record(new Stances.ClubState(0, 0, 0, 0, 12, 12, 22)), 1e-9);
        assertEquals(0.5, Committee.record(null), 1e-9, "no table yet reads as the middle");
    }

    @Test
    void atMostTwoOfficesOnePerRoute() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        assertTrue(Committee.mayTake(g, Committee.BODY));
        g.getDelegateBook().put("office fa council", "1889");
        assertTrue(Committee.mayTake(g, Committee.BODY), "one League office beside one Association office");
        g.getDelegateBook().put("office scottish-league committee", "1889");
        assertFalse(Committee.mayTake(g, Committee.BODY), "two offices already");
        g.getDelegateBook().remove("office fa council");
        assertFalse(Committee.mayTake(g, Committee.BODY), "a second office on the League route");

        SaveGame capped = world(WorldMode.LIVING_HISTORY, 30.0);
        capped.getDelegateBook().put("office fa council", "1888");
        capped.getDelegateBook().put("office ifa council", "1888");
        capped.setDelegateStanding(90);
        Committee.stand(capped, 1889, true);
        assertEquals("defeated", Committee.elect(capped, data(2), 1889), "the cap keeps him off");
        assertFalse(Committee.seated(capped));
        assertEquals(2, Committee.offices(capped).size());
    }

    @Test
    void anAnswerMovesTheJudgedValuesOnce() {
        SaveGame g = world(WorldMode.LIVING_HISTORY, 50.0);
        g.setDelegateStanding(60);
        assertFalse(Committee.answer(g, 1889, "fixture", "play"), "only a member answers");
        g.getDelegateBook().put("office football-league committee", "1889");
        assertTrue(Committee.answer(g, 1889, "fixture", "play"));
        assertEquals(56, Committee.reading(g, Committee.Index.FAIRNESS).points());
        assertEquals(48, Committee.reading(g, Committee.Index.SPECTACLE).points());
        assertEquals(50, Committee.reading(g, Committee.Index.SAFETY).points());
        assertEquals(62, Committee.reading(g, Committee.Index.STANDING).points(), "Standing is the delegate's");
        assertFalse(Committee.answer(g, 1889, "fixture", "award"), "one answer a question");
        assertEquals("play", Committee.answer(g, 1889, "fixture"));
        assertTrue(Committee.answer(g, 1889, "crowd", "barriers"));
        assertEquals(58, Committee.reading(g, Committee.Index.SAFETY).points());
        assertEquals(46, Committee.reading(g, Committee.Index.SOLVENCY).points());
    }

    @Test
    void aDefeatOrThreeLowSeasonsDropOneRung() {
        SaveGame beaten = world(WorldMode.LIVING_HISTORY, 80.0, 70.0);
        beaten.getDelegateBook().put("office football-league committee", "1888");
        beaten.setDelegateStanding(20);
        assertEquals("defeated", Committee.elect(beaten, data(2), 1889), "a sitting member stands again");
        assertFalse(Committee.seated(beaten));
        assertEquals(20, Delegate.standing(beaten).points(), "Standing is kept: one rung down, not to zero");

        SaveGame low = world(WorldMode.LIVING_HISTORY, 10.0);
        low.getDelegateBook().put("office football-league committee", "1888");
        low.setDelegateStanding(20);
        for (Committee.Index i : Committee.Index.values()) {
            low.getDelegateBook().put("index " + i.name().toLowerCase(java.util.Locale.ROOT), "20");
        }
        assertEquals("re-elected", Committee.elect(low, data(2), 1889));
        assertEquals("re-elected", Committee.elect(low, data(2), 1890));
        assertEquals("dropped", Committee.elect(low, data(2), 1891), "the third low season");
        assertFalse(Committee.seated(low));
    }

    @Test
    void theLettersComeOnTheirDays() {
        SaveGame g = world(WorldMode.HISTORICAL, 50.0, 50.0);
        g.setDelegateStanding(60);
        LivingHistoryData d = data(2);
        List<Message> invite = Committee.daily(g, AGM.minusDays(14), null, d);
        assertEquals(1, invite.size());
        assertEquals(Committee.MSG_INVITE, invite.get(0).getMessageType());
        assertEquals(Integer.valueOf(1889), Committee.inviteYear(invite.get(0)));
        assertFalse(Committee.answered(g, invite.get(0)));
        Committee.stand(g, 1889, true);
        assertTrue(Committee.answered(g, invite.get(0)));
        assertTrue(Committee.daily(g, AGM.minusDays(14), null, d).isEmpty(), "one invitation a year");

        List<Message> result = Committee.daily(g, AGM, null, d);
        assertEquals(Committee.MSG_RESULT, result.get(0).getMessageType());
        assertTrue(Committee.seated(g), "Standing 60 + a middling record beats two stature-50 clubs");

        List<Message> q = Committee.daily(g, LocalDate.of(1889, 10, 20), null, d);
        assertEquals(1, q.size());
        Committee.Asked asked = Committee.ofLetter(g, q.get(0));
        assertEquals("fixture", asked.question().id());
        assertEquals(1889, asked.season());
        assertFalse(asked.club().getId() == 1L, "the question is about another club");
        assertTrue(Committee.answer(g, asked.season(), "fixture", "rearrange"), "questions count in Historical");
        assertTrue(Committee.answered(g, q.get(0)));
    }

    @Test
    void lowStandingOrSandboxGetsNoInvitation() {
        SaveGame low = world(WorldMode.LIVING_HISTORY, 50.0);
        low.setDelegateStanding(Committee.THRESHOLD - 1);
        assertTrue(Committee.daily(low, AGM.minusDays(14), null, data(2)).isEmpty());

        SaveGame sandbox = world(WorldMode.SANDBOX, 50.0);
        sandbox.setDelegateStanding(90);
        assertTrue(Committee.daily(sandbox, AGM.minusDays(14), null, data(2)).isEmpty());
        assertNull(Committee.elect(sandbox, data(2), 1889));
        assertTrue(Committee.candidates(sandbox, data(2), 1889).isEmpty());
    }
}
