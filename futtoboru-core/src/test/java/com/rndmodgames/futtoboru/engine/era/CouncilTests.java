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
 * GB-3: the FA council. The way in (Standing alone, or the lower bar through the county rung or years on the League
 * committee), the election at the FA's annual meeting with AI secretaries standing by stature, the council beside the
 * League committee within the cap, an answer moving the judged values, the letters on their days, and Sandbox.
 */
class CouncilTests {

    private static final LocalDate AGM = LocalDate.of(1889, 6, 1);

    /** The FA (council of {@code seats}) and the League (committee of two), both over every English club. */
    private static LivingHistoryData data(int seats) {
        Body fa = new Body(Council.BODY, "Football Association", 6, 1, LocalDate.of(1863, 10, 26), List.of(), "*", 0,
                0.5, "england", "national", null, List.of(), List.of(),
                List.of(new LivingHistoryData.Office(Council.OFFICE, seats)), null, null, Map.of());
        Body league = new Body(Committee.BODY, "Football League", 5, 25, LocalDate.of(1888, 4, 17), List.of(), "*", 0,
                0.5, "england", "league", null, List.of(), List.of(),
                List.of(new LivingHistoryData.Office(Committee.OFFICE, 2)), null, null, Map.of());
        return new LivingHistoryData(Map.of(Council.BODY, fa, Committee.BODY, league),
                LivingHistoryData.loadDefault().constants());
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

    private static SaveGame world(WorldMode mode, Double... statures) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1889, 5, 18, 4, 0));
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
    void theWayInIsStandingOrTheCountyRungOrTheCommittee() {
        SaveGame g = world(WorldMode.LIVING_HISTORY, 50.0);
        assertEquals(Council.THRESHOLD, Council.FA.bar(g), "Standing alone");
        g.setDelegateStanding(Council.COUNTY_LINE);
        assertTrue(Council.countyRung(g, 1888), "the county rung at the FA meeting, Standing at the line");
        assertFalse(Council.countyRung(g, 1889), "once");
        assertEquals(Council.ROUTE_BAR, Council.FA.bar(g), "the county rung lowers the bar from the next season");

        SaveGame low = world(WorldMode.LIVING_HISTORY, 50.0);
        low.setDelegateStanding(Council.COUNTY_LINE - 1);
        assertFalse(Council.countyRung(low, 1888));
        low.getDelegateBook().put("office football-league committee", "1886");
        assertEquals(Council.ROUTE_BAR, Council.FA.bar(low), "two seasons on the League committee");

        SaveGame invited = world(WorldMode.LIVING_HISTORY, 50.0);
        invited.setDelegateStanding(Council.ROUTE_BAR);
        assertTrue(Council.daily(invited, AGM.minusDays(14), null, data(2)).isEmpty(), "55 without a rung: no letter");
        invited.getDelegateBook().put("county seat", "1887");
        List<Message> letter = Council.daily(invited, AGM.minusDays(14), null, data(2));
        assertEquals(1, letter.size());
        assertEquals("COUNCIL_INVITE", letter.get(0).getMessageType());
        assertEquals(Integer.valueOf(1889), Council.FA.inviteYear(letter.get(0)));
        assertNull(Committee.inviteYear(letter.get(0)), "not the League's invitation");
    }

    @Test
    void aiSecretariesStandAndTheBestAreElected() {
        SaveGame g = world(WorldMode.LIVING_HISTORY, 80.0, 50.0, 70.0);
        List<Committee.Candidate> c = Council.FA.candidates(g, data(2), 1889);
        assertEquals(List.of("club:2", "club:4"), c.stream().map(Committee.Candidate::id).toList(),
                "stature 80 and 70 stand; 50 is under the council's line");

        g.setDelegateStanding(95);
        assertTrue(Council.FA.stand(g, 1889, true));
        assertEquals("elected", Council.FA.elect(g, data(2), 1889));
        assertTrue(Council.seated(g));
        assertEquals(Integer.valueOf(1889), Committee.since(g, Council.BODY, Council.OFFICE));
        assertEquals(List.of(1L, 2L), Council.FA.members(g, 1889));
        assertFalse(Committee.answeredInvite(g, 1889), "the council's keys are its own");
    }

    @Test
    void theCouncilBesideTheCommitteeRespectsTheCap() {
        SaveGame both = world(WorldMode.LIVING_HISTORY, 30.0);
        both.getDelegateBook().put("office football-league committee", "1888");
        both.setDelegateStanding(90);
        Council.FA.stand(both, 1889, true);
        assertEquals("elected", Council.FA.elect(both, data(2), 1889), "one League office and one Association office");
        assertEquals(List.of("fa council", "football-league committee"), Committee.offices(both));

        SaveGame capped = world(WorldMode.LIVING_HISTORY, 30.0);
        capped.getDelegateBook().put("office ifa council", "1888");
        capped.setDelegateStanding(90);
        Council.FA.stand(capped, 1889, true);
        assertEquals("defeated", Council.FA.elect(capped, data(2), 1889), "a second Association office");
        assertFalse(Council.seated(capped));

        SaveGame beaten = world(WorldMode.LIVING_HISTORY, 90.0, 90.0);
        beaten.getDelegateBook().put("office fa council", "1888");
        beaten.getDelegateBook().put("office football-league committee", "1888");
        beaten.setDelegateStanding(20);
        assertEquals("defeated", Council.FA.elect(beaten, data(2), 1889));
        assertFalse(Council.seated(beaten), "a failure drops one rung");
        assertTrue(Committee.seated(beaten), "the League seat stays");
        assertEquals(20, Delegate.standing(beaten).points());
    }

    @Test
    void anAnswerMovesTheJudgedValuesOnce() {
        SaveGame g = world(WorldMode.LIVING_HISTORY, 50.0);
        g.setDelegateStanding(60);
        assertFalse(Council.FA.answer(g, 1889, "registration", "first"), "only a councillor answers");
        g.getDelegateBook().put("office fa council", "1889");
        assertTrue(Council.FA.answer(g, 1889, "registration", "first"));
        assertEquals(56, Committee.reading(g, Committee.Index.FAIRNESS).points());
        assertEquals(61, Committee.reading(g, Committee.Index.STANDING).points());
        assertFalse(Council.FA.answer(g, 1889, "registration", "choose"), "one answer a question");
        assertTrue(Council.FA.answer(g, 1889, "cuptie", "replay"));
        assertEquals(53, Committee.reading(g, Committee.Index.SAFETY).points());
        assertEquals(59, Committee.reading(g, Committee.Index.FAIRNESS).points());
        assertNull(Committee.answer(g, 1889, "registration"), "the League's answers are apart");
    }

    @Test
    void theLettersComeOnTheirDaysAndCountInHistorical() {
        SaveGame g = world(WorldMode.HISTORICAL, 50.0, 50.0);
        g.getDelegateBook().put("office fa council", "1889");
        LivingHistoryData d = data(2);
        List<Message> sent = new ArrayList<>();
        for (Committee.Question q : Council.QUESTIONS) {
            int year = q.month() >= 7 ? 1889 : 1890;
            sent.addAll(Council.daily(g, LocalDate.of(year, q.month(), q.day()), null, d));
        }
        assertEquals(4, sent.size(), "four council letters a season");
        Committee.Asked asked = Council.FA.ofLetter(g, sent.get(0));
        assertEquals("registration", asked.question().id());
        assertEquals(1889, asked.season());
        assertFalse(asked.club().getId() == 1L);
        assertNull(Committee.ofLetter(g, sent.get(0)), "not a League question");
        assertTrue(sent.get(0).getPlainTextMessage().contains(
                com.rndmodgames.localization.LanguageModLoader.getValue("council_q_ask_historical")));
        assertFalse(Council.FA.answered(g, sent.get(0)));
        assertTrue(Council.FA.answer(g, 1889, "registration", "suspend"), "council business counts in Historical");
        assertTrue(Council.FA.answered(g, sent.get(0)));
    }

    @Test
    void sandboxHasNoCouncil() {
        SaveGame sandbox = world(WorldMode.SANDBOX, 80.0);
        sandbox.setDelegateStanding(95);
        assertTrue(Council.daily(sandbox, AGM.minusDays(14), null, data(2)).isEmpty());
        assertNull(Council.FA.elect(sandbox, data(2), 1889));
        assertTrue(Council.FA.candidates(sandbox, data(2), 1889).isEmpty());
        assertFalse(Council.countyRung(sandbox, 1889));
    }
}
