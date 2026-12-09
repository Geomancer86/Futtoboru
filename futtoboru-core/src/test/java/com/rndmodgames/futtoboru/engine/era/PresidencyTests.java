package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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

/**
 * ASM-10: an executive member stands for the chair and wins it on the bloc vote; the casting vote decides a tie; the
 * president's agenda changes which question comes up; an AI president sets the agenda too; same seed, same history.
 */
class PresidencyTests {

    private static final LocalDate START = LocalDate.of(1967, 3, 4);
    private static final LocalDate ELECTION = LocalDate.of(1969, 1, 1);
    private static final String ELECTORATE = "\"electorate\":[{\"from\":\"1967-01-01\",\"voters\":[{\"kind\":\"bloc\","
            + "\"of\":\"big\",\"weight\":1},{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}],\"majority\":0.5}],"
            + "\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,\"memberClubs\":\"*\","
            + "\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":["
            + "{\"id\":\"executive\",\"seats\":4," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"},"
            + "{\"id\":\"president\",\"seats\":1," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"}"
            + "]}]}"), null);
    private static final Body BODY = DATA.body("assoc");
    private static final Office EXEC = ExecSeat.officeOf(BODY);
    private static final Office PRES = Presidency.officeOf(BODY);

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameStartDate(START.atTime(4, 0));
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
        owner.setName("Juan");
        owner.setLastname("Secretario");
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        g.assignId(owner);
        g.setDelegateStanding(70);
        g.getBlocs().put("argentina/@", "x");
        g.getBlocs().put("argentina/big", "1,2,3,4");
        g.getBlocs().put("argentina/lower", "5,6,7,8");
        g.getDelegateBook().put(Committee.officeKey("assoc", "executive"), "1967"); // he sits on the executive
        for (String bloc : List.of("big", "lower")) {
            BlocVote.setTrust(g, "assoc", bloc, 1);
            BlocVote.setFavours(g, "assoc", bloc, 1);
        }
        return g;
    }

    /** the game after the presidential election he stood in, on {@code seed} */
    private static SaveGame elected(long seed) {
        SaveGame g = game();
        RandomSource rng = RandomSource.seeded(seed);
        OfficeHolders.daily(g, START, rng, null, DATA);
        String focus = ExecSeat.defaultFocus(g, DATA, BODY, PRES, ELECTION.toString());
        assertTrue(Presidency.stand(g, DATA, BODY, PRES, ELECTION.toString(), focus).ok());
        OfficeHolders.daily(g, ELECTION, rng, null, DATA);
        return g;
    }

    private static long winningSeed() {
        for (long seed = 1; seed < 40; seed++) {
            if (Presidency.holds(elected(seed), "assoc", "president")) {
                return seed;
            }
        }
        throw new AssertionError("no seed in 40 elects a well-trusted executive member");
    }

    @Test
    void anExecutiveMemberIsInvitedStandsAndIsElectedPresident() {
        assertNotNull(PRES);
        assertEquals("president", PRES.id());
        SaveGame g = game();
        RandomSource rng = RandomSource.seeded(1);
        OfficeHolders.daily(g, START, rng, null, DATA);
        assertEquals(ELECTION, Presidency.nextElection(g, DATA, BODY, PRES, START, rng));
        List<Message> sent = Presidency.daily(g, ELECTION.minusDays(14), rng, null, DATA);
        assertEquals(1, sent.size());
        assertEquals(Presidency.MSG_INVITE, sent.get(0).getMessageType());
        assertFalse(Presidency.answered(g, sent.get(0)));

        SaveGame outsider = game();
        outsider.getDelegateBook().remove(Committee.officeKey("assoc", "executive"));
        assertNotNull(Presidency.mayStand(outsider, DATA, BODY, PRES), "only a member of the executive may stand");
        assertFalse(Presidency.stand(outsider, DATA, BODY, PRES, ELECTION.toString(), "safety").ok());

        long seed = winningSeed();
        SaveGame won = elected(seed);
        assertTrue(Presidency.holds(won, BODY));
        OfficeHolders.Holder h = OfficeHolders.Holder.decode(won, won.getOfficeHolders().get("assoc/president"));
        assertEquals(won.getOwner().getId(), h.personId(), "he holds the chair as himself");
        assertFalse(ExecSeat.seated(won, BODY, EXEC), "the president leaves his executive seat to chair it");
        assertEquals(ELECTION.toString(), won.getPolitics().presidencies().get("assoc/president"));
    }

    @Test
    void theCastingVoteDecidesATie() {
        assertEquals(Presidency.YES, Presidency.decide(2, 2, Presidency.YES));
        assertEquals(Presidency.NO, Presidency.decide(2, 2, Presidency.NO));
        assertEquals(Presidency.NO, Presidency.decide(2, 2, null), "no casting vote: the question falls");
        assertEquals(Presidency.YES, Presidency.decide(3, 2, Presidency.NO), "no tie: the casting vote is not used");

        SaveGame g = elected(winningSeed());
        LocalDate put = LocalDate.of(1969, 2, 10);
        int season = Committee.season(put);
        String k = Presidency.motionKey("assoc", "executive", season, "tv");
        g.getPolitics().motions().put(k, put + "|yes,no,abstain||1");
        List<Message> sent = Presidency.daily(g, put, RandomSource.seeded(2), null, DATA);
        Message casting = sent.stream().filter(m -> Presidency.MSG_CASTING.equals(m.getMessageType())).findFirst()
                .orElse(null);
        assertNotNull(casting, "a tie comes to the president as a letter");
        assertNull(Presidency.outcome(g, "assoc", "executive", season, "tv"), "it waits for his vote");
        assertFalse(Presidency.answered(g, casting));
        assertFalse(Presidency.cast(g, DATA, "assoc", "executive", season, "tv", "abstain"), "a casting vote is yes or no");
        assertTrue(Presidency.cast(g, DATA, "assoc", "executive", season, "tv", "yes"));
        assertTrue(Presidency.answered(g, casting));
        sent = Presidency.daily(g, put.plusDays(1), RandomSource.seeded(2), null, DATA);
        String[] o = Presidency.outcome(g, "assoc", "executive", season, "tv");
        assertEquals("yes", o[0], "his casting vote carried it");
        assertEquals(Presidency.CAST_PLAYER, o[4]);
        assertTrue(sent.stream().anyMatch(m -> Presidency.MSG_OUTCOME.equals(m.getMessageType())));

        // an AI president casts too: the drawn cast saved with the motion decides
        SaveGame member = game();
        String k2 = Presidency.motionKey("assoc", "executive", season, "referees");
        PoliticsState.of(member).motions().put(k2, put + "|yes,no|no|2");
        Presidency.daily(member, put, RandomSource.seeded(2), null, DATA);
        String[] o2 = Presidency.outcome(member, "assoc", "executive", season, "referees");
        assertEquals("no", o2[0]);
        assertEquals(Presidency.CAST_AI, o2[4]);
    }

    @Test
    void thePresidentsAgendaChangesWhatComesUp() {
        SaveGame g = elected(winningSeed());
        LocalDate meeting = LocalDate.of(1969, 2, 10); // the fixtures question's own day
        int season = Committee.season(meeting);
        List<Message> sent = Presidency.daily(g, meeting.minusDays(7), RandomSource.seeded(4), null, DATA);
        Message agenda = sent.stream().filter(m -> Presidency.MSG_AGENDA.equals(m.getMessageType())).findFirst()
                .orElse(null);
        assertNotNull(agenda, "the agenda letter comes a week before the meeting");
        assertEquals(4, Presidency.pendingIds(g, "assoc", "executive", season).size());
        assertTrue(Presidency.pickAgenda(g, "assoc", "executive", season, 0, "referees"));
        assertTrue(Presidency.answered(g, agenda));
        Presidency.meeting(g, DATA, BODY, EXEC, meeting, RandomSource.seeded(4), null);
        assertTrue(g.getPolitics().motions().containsKey(Presidency.motionKey("assoc", "executive", season, "referees")),
                "his pick is put");
        assertFalse(g.getPolitics().motions().containsKey(Presidency.motionKey("assoc", "executive", season, "fixtures")));

        SaveGame plain = elected(winningSeed());
        Presidency.meeting(plain, DATA, BODY, EXEC, meeting, RandomSource.seeded(4), null);
        assertTrue(plain.getPolitics().motions().containsKey(
                Presidency.motionKey("assoc", "executive", season, "fixtures")), "with no pick the day's own question");
    }

    @Test
    void anAiPresidentSetsTheAgendaForASeatedMember() {
        SaveGame g = game();
        RandomSource rng = RandomSource.seeded(5);
        OfficeHolders.daily(g, START, rng, null, DATA);
        LocalDate meeting = LocalDate.of(1967, 6, 15);
        List<Message> sent = Presidency.meeting(g, DATA, BODY, EXEC, meeting, rng, null);
        assertEquals(1, sent.size(), "the seated member gets the question the AI president put");
        int season = Committee.season(meeting);
        String put = g.getPolitics().agenda().get(Presidency.agendaKey("assoc", "executive", season, 1));
        assertNotNull(put);
        assertEquals(put + "|" + season, String.valueOf(sent.get(0).getActionData()).replaceAll("\\|[^|]*$", ""),
                "the letter carries the AI president's pick");
        String motion = g.getPolitics().motions().get(Presidency.motionKey("assoc", "executive", season, put));
        assertNotEquals("", motion.split("\\|", -1)[2], "the AI president's casting vote is drawn with the motion");
    }

    @Test
    void theSameSeedGivesTheSameHistory() {
        String[] runs = new String[2];
        for (int i = 0; i < 2; i++) {
            SaveGame g = elected(7);
            RandomSource rng = RandomSource.seeded(7);
            for (LocalDate d = ELECTION; d.isBefore(ELECTION.plusMonths(8)); d = d.plusDays(1)) {
                ExecSeat.daily(g, d, rng, null, DATA);
                OfficeHolders.daily(g, d, rng, null, DATA);
                Presidency.daily(g, d, rng, null, DATA);
            }
            PoliticsState s = PoliticsState.read(g);
            runs[i] = g.getOfficeHolders() + " " + s.presidencies() + s.agenda() + s.motions() + s.outcomes() + s.sent()
                    + g.getDelegateBook();
        }
        assertEquals(runs[0], runs[1]);
    }
}
