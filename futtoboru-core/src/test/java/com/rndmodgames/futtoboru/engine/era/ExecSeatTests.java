package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;

/** ASM-09: stand, the bloc vote, the seat; mayHoldWith with a why; the seat's questions as letters; same seed same result. */
class ExecSeatTests {

    private static final LocalDate ELECTION = LocalDate.of(1969, 1, 1);
    private static final String OFFICES = "\"offices\":[{\"id\":\"executive\",\"seats\":3,\"electorate\":[{\"from\":\"1967-01-01\","
            + "\"voters\":[{\"kind\":\"bloc\",\"of\":\"big\",\"weight\":1},{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}],"
            + "\"majority\":0.5}],\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}],\"mayHoldWith\":[%s],"
            + "\"generatedHolderFrom\":\"1990-01-01\"}]";

    private static LivingHistoryData data(String mayHoldWith) {
        String body = "{\"bodies\":[{\"id\":\"assoc\",\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,"
                + "\"memberClubs\":\"*\",\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],"
                + String.format(OFFICES, mayHoldWith) + "}]}";
        return LivingHistoryData.parse(List.of(body), null);
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1967, 3, 4, 4, 0));
        g.setGameDate(g.getGameStartDate());
        Country arg = new Country();
        arg.setDataId("argentina");
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 8; i++) {
            Club c = new Club();
            c.setId(i);
            c.setName("Club " + i);
            c.setCountry(arg);
            c.setClubBalance(BigDecimal.valueOf(500));
            clubs.add(c);
        }
        g.setAllClubs(clubs);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        g.setDelegateStanding(70);
        g.getBlocs().put("argentina/@", "x");
        g.getBlocs().put("argentina/big", "1,2,3,4");
        g.getBlocs().put("argentina/lower", "5,6,7,8");
        return g;
    }

    private static void campaign(SaveGame g) {
        for (String bloc : List.of("big", "lower")) {
            BlocVote.setTrust(g, "assoc", bloc, 1);
            BlocVote.setFavours(g, "assoc", bloc, 1);
        }
    }

    private static boolean stands(SaveGame g, LivingHistoryData d) {
        Body b = d.body("assoc");
        return ExecSeat.stand(g, d, b, ExecSeat.officeOf(b), ELECTION.toString(), "safety").ok();
    }

    @Test
    void aNamedOfficeIsNotNeededTheDataGivesTheSeat() {
        LivingHistoryData d = data("");
        Office o = ExecSeat.officeOf(d.body("assoc"));
        assertNotNull(o);
        assertEquals("executive", o.id());
        assertEquals(ELECTION, ExecSeat.nextElection(o, LocalDate.of(1967, 3, 4)));
        assertTrue(ExecSeat.electionDay(o, ELECTION));
        assertFalse(ExecSeat.electionDay(o, LocalDate.of(1967, 1, 1)));
    }

    @Test
    void standingAndTheBlocVoteSeatThePlayerWithTheWhy() {
        LivingHistoryData d = data("");
        SaveGame g = game();
        campaign(g);
        assertTrue(stands(g, d));
        List<Message> sent = ExecSeat.daily(g, ELECTION, RandomSource.seeded(3), null, d);
        Body b = d.body("assoc");
        assertTrue(ExecSeat.seated(g, b, ExecSeat.officeOf(b)), "the bloc vote seated him");
        assertTrue(sent.stream().anyMatch(m -> ExecSeat.MSG_RESULT.equals(m.getMessageType())));
        assertEquals(2, ExecSeat.members(g, d, b, ExecSeat.officeOf(b), ELECTION, RandomSource.seeded(3)).size(),
                "the other seats are held by generated people");
        // a lone stranger with no trust and no favours does not win a seat on the same draw unless the vote says so
        SaveGame cold = game();
        assertTrue(stands(cold, d));
        ExecSeat.daily(cold, ELECTION, RandomSource.seeded(3), null, d);
        assertTrue(ExecSeat.members(cold, d, b, ExecSeat.officeOf(b), ELECTION, RandomSource.seeded(3)).size() >= 2);
    }

    @Test
    void aForbiddenPairIsRefusedWithAWhyAndAnAllowedOneIsNot() {
        LivingHistoryData none = data("");
        SaveGame g = game();
        g.getDelegateBook().put(Committee.officeKey("fa", "council"), "1967");
        Body b = none.body("assoc");
        String why = ExecSeat.mayHoldWith(g, none, b, ExecSeat.officeOf(b));
        assertNotNull(why, "the council is not on the list");
        assertFalse(ExecSeat.stand(g, none, b, ExecSeat.officeOf(b), ELECTION.toString(), "safety").ok());
        assertEquals(why, ExecSeat.stand(g, none, b, ExecSeat.officeOf(b), ELECTION.toString(), "safety").why());

        LivingHistoryData ok = data("\"fa:council\"");
        Body b2 = ok.body("assoc");
        assertNull(ExecSeat.mayHoldWith(g, ok, b2, ExecSeat.officeOf(b2)));
        assertTrue(ExecSeat.stand(g, ok, b2, ExecSeat.officeOf(b2), ELECTION.toString(), "safety").ok());
    }

    @Test
    void aSeatedPlayerGetsTheBodysQuestionsAsLettersAndAnswersOne() {
        LivingHistoryData d = data("");
        SaveGame g = game();
        campaign(g);
        stands(g, d);
        ExecSeat.daily(g, ELECTION, RandomSource.seeded(3), null, d);
        Body b = d.body("assoc");
        assertTrue(ExecSeat.seated(g, b, ExecSeat.officeOf(b)));
        List<Message> sent = ExecSeat.daily(g, LocalDate.of(1969, 2, 10), RandomSource.seeded(3), null, d);
        Message q = sent.stream().filter(m -> ExecSeat.MSG_QUESTION.equals(m.getMessageType())).findFirst().orElse(null);
        assertNotNull(q, "the February question reaches him as a letter");
        Seat seat = ExecSeat.seatOf(d, q);
        Committee.Asked asked = seat.ofLetter(g, q);
        assertNotNull(asked);
        assertFalse(ExecSeat.answered(g, d, q));
        assertTrue(seat.answer(g, asked.season(), asked.question().id(), "no"));
        assertEquals("no", seat.answer(g, asked.season(), asked.question().id()));
    }

    @Test
    void theSameSeedGivesTheSameElection() {
        LivingHistoryData d = data("");
        String[] runs = new String[2];
        for (int i = 0; i < 2; i++) {
            SaveGame g = game();
            campaign(g);
            stands(g, d);
            ExecSeat.daily(g, ELECTION, RandomSource.seeded(11), null, d);
            runs[i] = g.getBlocs().get("exec/last/assoc/executive") + g.getBlocs().get("exec/members/assoc/executive")
                    + g.getDelegateBook();
        }
        assertEquals(runs[0], runs[1]);
    }

    @Test
    void theInvitationComesFourteenDaysBeforeWithTheWhyOfAnyRefusal() {
        LivingHistoryData d = data("");
        SaveGame g = game();
        List<Message> sent = ExecSeat.daily(g, ELECTION.minusDays(14), RandomSource.seeded(3), null, d);
        assertEquals(1, sent.size());
        assertEquals(ExecSeat.MSG_INVITE, sent.get(0).getMessageType());
        assertEquals("assoc|executive|" + ELECTION, sent.get(0).getActionData());
        assertFalse(ExecSeat.answered(g, d, sent.get(0)));
        assertTrue(ExecSeat.daily(g, ELECTION.minusDays(14), RandomSource.seeded(3), null, d).isEmpty(), "sent once");
    }
}
