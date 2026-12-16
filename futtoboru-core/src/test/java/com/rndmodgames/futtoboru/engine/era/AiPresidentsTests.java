package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ASM-20: an AI president's traits give his vision (Living History), his vision shifts the format he tables, he
 * lobbies the blocs and the paper reports it; in Historical none of it changes.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class AiPresidentsTests {

    private static final LocalDate START = LocalDate.of(1967, 3, 4);
    private static final LocalDate MEETING = LocalDate.of(1967, 6, 15);
    private static final String COMP = "test-primera";
    private static final String HOLDER = "Carlos Presidente";
    private static final String ELECTORATE = "\"electorate\":[{\"from\":\"1967-01-01\",\"voters\":[{\"kind\":\"bloc\","
            + "\"of\":\"big\",\"weight\":1},{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}],\"majority\":0.5}],"
            + "\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,\"memberClubs\":\"test\","
            + "\"meets\":\"06-15\",\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":["
            + "{\"id\":\"executive\",\"seats\":4," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"},"
            + "{\"id\":\"president\",\"seats\":1," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"}"
            + "]}]}"), null);
    private static final Body BODY = DATA.body("assoc");

    private static SaveGame game(WorldMode mode, String vision) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(START.atTime(4, 0));
        g.setGameDate(g.getGameStartDate());
        g.getWorld().put(WorldOptions.WORLD_MODE, mode.id());
        Country arg = new Country();
        arg.setDataId("argentina");
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 16; i++) {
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
        g.getBlocs().put("argentina/@", "x");
        g.getBlocs().put("argentina/big", "1,2,3,4,5,6,7,8");
        g.getBlocs().put("argentina/lower", "9,10,11,12,13,14,15,16");
        g.getBlocs().put("needs/argentina/@", "x");
        g.getBlocs().put("needs/argentina/big", "places=0.7000;access=0.5000;split=0.3000");
        g.getBlocs().put("needs/argentina/lower", "places=0.9000;access=0.7000");
        for (String bloc : List.of("big", "lower")) {
            BlocVote.setTrust(g, "assoc", bloc, 1);
            BlocVote.setFavours(g, "assoc", bloc, 1);
        }
        League l = new League();
        l.setName("Test Primera");
        l.setDataId(COMP);
        l.setLeagueClubs(new ArrayList<>(clubs));
        Authority a = new Authority();
        a.setLeagues(new ArrayList<>(List.of(l)));
        g.addBody(a);
        Person p = OfficeHolders.makePerson(g, "Carlos", "Presidente", 1920, arg);
        g.getOfficeHolders().put("assoc/president", new OfficeHolders.Holder(p.getId(), HOLDER, LocalDate.of(1966, 1, 1),
                LocalDate.of(1969, 1, 1), true).encode());
        PoliticsState.of(g).visions().put("assoc/" + PoliticsState.AI_PREFIX + HOLDER, vision);
        return g;
    }

    @Test
    void aTraitMapsToTheVisionInLivingHistoryButNotInHistorical() {
        // find a man whose traits answer every question: his vision is then fixed by data, no draw
        String name = null;
        List<String> traits = null;
        SaveGame probe = game(WorldMode.LIVING_HISTORY, "x");
        for (int i = 0; i < 500 && name == null; i++) {
            List<String> t = PresidentTraits.of(probe, "assoc", "Man " + i);
            boolean all = true;
            for (VisionQuiz.Question q : VisionQuiz.questions()) {
                all &= PresidentTraits.answer(t, q.id()) != null;
            }
            if (all) {
                name = "Man " + i;
                traits = t;
            }
        }
        assertNotNull(name, "some pair of traits answers every question");
        assertEquals(traits, PresidentTraits.of(probe, "assoc", name), "the same man, the same traits");
        Map<String, Integer> tally = new LinkedHashMap<>();
        for (String a : VisionQuiz.axes()) {
            tally.put(a, 0);
        }
        for (VisionQuiz.Question q : VisionQuiz.questions()) {
            q.weights(PresidentTraits.answer(traits, q.id())).forEach((axis, w) -> tally.merge(axis, w, Integer::sum));
        }
        List<String> expected = VisionQuiz.stated(tally);
        assertFalse(expected.isEmpty());
        assertEquals(expected, VisionQuiz.aiVision(probe, "assoc", name), "Living: his traits are his vision");
    }

    @Test
    void inLivingAnExpansionPresidentTablesABiggerLeagueLobbiesAndThePaperReportsIt() {
        SaveGame lower = game(WorldMode.LIVING_HISTORY, "lower");
        SaveGame competitive = game(WorldMode.LIVING_HISTORY, "competitive");
        Proposal big = FormatProposal.aiProposal(lower, BODY, MEETING);
        Proposal small = FormatProposal.aiProposal(competitive, BODY, MEETING);
        assertNotNull(big, "a president for lower levels grows the league");
        assertTrue(small == null || small.size() < big.size(), "a competitive one grows it less or not at all");

        List<Message> sent = FormatProposal.daily(lower, MEETING, RandomSource.seeded(3), null, DATA);
        assertEquals(2, sent.size(), "the paper's report and the vote's result");
        assertEquals(FormatProposal.MSG_PROPOSES, sent.get(0).getMessageType());
        assertEquals(1, FormatProposal.minutes(lower).size());
        SaveGame again = game(WorldMode.LIVING_HISTORY, "lower");
        FormatProposal.daily(again, MEETING, RandomSource.seeded(3), null, DATA);
        assertEquals(FormatProposal.minutes(lower), FormatProposal.minutes(again), "seeded: the same game, the same vote");
        assertEquals(Promises.ledger(lower, "assoc").size(), Promises.ledger(again, "assoc").size(), "and the same canvass");
    }

    @Test
    void inHistoricalTheVisionDoesNotMoveWhatHeTablesAndThereIsNoPaperReport() {
        SaveGame lower = game(WorldMode.HISTORICAL, "lower");
        SaveGame competitive = game(WorldMode.HISTORICAL, "competitive");
        Proposal a = FormatProposal.aiProposal(lower, BODY, MEETING);
        Proposal b = FormatProposal.aiProposal(competitive, BODY, MEETING);
        assertNotNull(a);
        assertEquals(a, b, "the same plain rule as before ASM-20");
        List<Message> sent = FormatProposal.daily(lower, MEETING, RandomSource.seeded(3), null, DATA);
        assertEquals(1, sent.size());
        assertNull(sent.stream().filter(m -> FormatProposal.MSG_PROPOSES.equals(m.getMessageType())).findFirst().orElse(null));
    }

    /** true when the canvass of the seed moved a group's trust or wrote a promise (trust starts at 0.4) */
    private static boolean canvassActs(long seed) {
        SaveGame g = game(WorldMode.LIVING_HISTORY, "lower");
        BlocVote.setTrust(g, "assoc", "big", 0.4);
        BlocVote.setTrust(g, "assoc", "lower", 0.4);
        double big = BlocVote.trust(g, "assoc", "big");
        double low = BlocVote.trust(g, "assoc", "lower");
        FormatProposal.lobby(g, BODY, MEETING, RandomSource.seeded(seed));
        return BlocVote.trust(g, "assoc", "big") != big || BlocVote.trust(g, "assoc", "lower") != low
                || !Promises.ledger(g, "assoc").isEmpty();
    }

    @Test
    void theCanvassMovesAGroupsTrustOrWritesAPromise() {
        assertTrue(canvassActs(3), "seed 3 (found once by search, pinned): the chair canvasses and a trust or a promise moves");
        assertTrue(canvassActs(3) == canvassActs(3), "seeded: the same canvass again");
    }
}
