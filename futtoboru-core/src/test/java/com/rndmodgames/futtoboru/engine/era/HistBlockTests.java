package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;

/**
 * ASM-19: in Historical a sourced size change comes to a vote only when the player holds a blocking seat; carried (or
 * a tie) it happens, thrown out the league keeps its size until the data moves again, and the same seed gives the
 * same vote. A body whose electorate starts after the change falls back to the one it has.
 */
class HistBlockTests {

    private static final LocalDate START = LocalDate.of(1967, 3, 4);
    private static final LocalDate MEETING = LocalDate.of(1967, 6, 15);
    private static final String COMP = "test-primera";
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

    private static SaveGame game(boolean president) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(START.atTime(4, 0));
        g.setGameDate(g.getGameStartDate());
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
        if (president) {
            PoliticsState.of(g).presidencies().put("assoc/president", "1967-01-01");
        }
        return g;
    }

    /** the sourced size: 16 until 1966, then {@code to} from 1967 */
    private static BiFunction<League, LocalDate, Integer> changeTo(int to) {
        return (l, d) -> d.getYear() >= 1967 ? to : 16;
    }

    private static Message vote(SaveGame g, long seed, int to) {
        return HistBlock.vote(g, BODY, MEETING, RandomSource.seeded(seed), changeTo(to));
    }

    @Test
    void onlyAPlayerWithASeatBlocksAndHistoryDecidesForTheRest() {
        SaveGame none = game(false);
        assertFalse(HistBlock.blocking(none, BODY));
        assertTrue(HistBlock.daily(none, MEETING.minusDays(1), RandomSource.seeded(1), null, DATA).isEmpty(),
                "no seat: nothing is asked");
        assertTrue(HistBlock.blocking(game(true), BODY), "the president blocks");
    }

    @Test
    void aSourcedCutGoesToTheVoteAndAThrownOutOneLeavesTheSizeUntilTheDataMovesAgain() {
        SaveGame g = null;
        Message m = null;
        for (long seed = 1; seed < 40 && m == null; seed++) {
            SaveGame trial = game(true);
            Message letter = vote(trial, seed, 8);
            if (letter != null && HistBlock.minute(trial, "assoc", COMP, 1967).startsWith(HistBlock.BLOCKED)) {
                g = trial;
                m = letter;
            }
        }
        assertNotNull(m, "the clubs throw out a cut to 8 on some seed in 40");
        assertEquals(HistBlock.MSG, m.getMessageType());
        assertTrue(m.getPlainTextMessage().length() > 0);
        assertEquals(16, HistBlock.keptSize(g, COMP, 1967, y -> y >= 1967 ? 8 : 16));
        assertEquals(16, HistBlock.keptSize(g, COMP, 1969, y -> y >= 1967 ? 8 : 16), "held while the data stands");
        assertNull(HistBlock.keptSize(g, COMP, 1969, y -> y >= 1969 ? 12 : y >= 1967 ? 8 : 16),
                "the data moved again: that change has its own vote");
        assertNull(HistBlock.keptSize(g, COMP, 1966, y -> 16), "not before the block");
        assertNull(vote(g, 99, 8), "once per body, competition and year");
    }

    @Test
    void aGrowthTheClubsWantIsCarriedAndKeepsNothing() {
        SaveGame g = game(true);
        Message m = vote(g, 3, 24);
        assertNotNull(m);
        assertTrue(HistBlock.minute(g, "assoc", COMP, 1967).startsWith(HistBlock.CARRIED));
        assertNull(HistBlock.keptSize(g, COMP, 1967, y -> y >= 1967 ? 24 : 16), "it happens as sourced");
        assertNull(vote(game(true), 3, 16), "no change dated this year, no vote");
    }

    @Test
    void theSameSeedGivesTheSameVoteAndTheEarlierElectorateIsUsed() {
        SaveGame a = game(true);
        SaveGame b = game(true);
        vote(a, 5, 8);
        vote(b, 5, 8);
        assertEquals(HistBlock.minute(a, "assoc", COMP, 1967), HistBlock.minute(b, "assoc", COMP, 1967));
        assertNotNull(HistBlock.electorate(BODY, LocalDate.of(1966, 6, 15)),
                "before the first dated electorate the first one is used");
    }
}
