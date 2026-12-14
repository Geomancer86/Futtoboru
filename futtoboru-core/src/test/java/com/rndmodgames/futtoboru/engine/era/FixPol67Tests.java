package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

/** FIX-POL67 (D89, D31): the home bodies are electable, advisor budget why, club letters, the default-trust campaign. */
class FixPol67Tests {

    private static final LocalDate ELECTION = LocalDate.of(1969, 1, 1);
    private static final String OFFICES = "\"offices\":[{\"id\":\"executive\",\"seats\":3,\"electorate\":[{\"from\":\"1967-01-01\","
            + "\"voters\":[{\"kind\":\"bloc\",\"of\":\"big\",\"weight\":1},{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}],"
            + "\"majority\":0.5}],\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}],\"mayHoldWith\":[],"
            + "\"generatedHolderFrom\":\"1990-01-01\"}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,\"memberClubs\":\"*\","
            + "\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"]," + OFFICES + "}]}"), null);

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
        g.getBlocs().put("needs/argentina/@", "x");
        g.getBlocs().put("needs/argentina/big", "safety=0.3000;tv=0.7000");
        g.getBlocs().put("needs/argentina/lower", "safety=0.8000;grants=0.6000");
        return g;
    }

    // ---------------------------------------------------------------------------------------------------- POL67-01

    @Test
    void theHomeAssociationsOf1888AreElectableWithAnExecutiveAndAPresidency() {
        LivingHistoryData data = Meetings.data();
        LocalDate day = LocalDate.of(1888, 9, 1);
        for (String id : List.of("fa", "sfa", "faw", "ifa")) {
            Body body = data.body(id);
            assertNotNull(body, id);
            assertTrue(body.alive(day), id + " lives in 1888");
            Office exec = ExecSeat.officeOf(body);
            Office pres = Presidency.officeOf(body);
            assertNotNull(exec, id + " has an executive seat");
            assertNotNull(pres, id + " has a presidency");
            assertNotNull(exec.electorateOn(day), id);
            assertNotNull(exec.termOn(day), id);
            assertNotNull(pres.termOn(day), id);
            assertTrue(pres.generatedOn(day), id + ": holders are generated, never named");
            assertNotNull(Presidency.nextElection(new SaveGame(), data, body, pres, day, RandomSource.seeded(1)), id);
            assertTrue(body.offices().stream().anyMatch(o -> "council".equals(o.id())),
                    id + " keeps the old council office for the delegate seat");
        }
    }

    // ---------------------------------------------------------------------------------------------------- POL67-03

    @Test
    void aRefusedAdvisorHireSaysHowFarOverTheAllowanceItWas() {
        SaveGame g = game();
        Advisors.Candidate dear = new Advisors.Candidate("A", "B", 1930, 15, "lawful", "good", Advisors.budget() + 500);
        assertEquals("budget", Advisors.why(g, Advisors.PLAYER, "assoc", "treasurer", dear));
        assertEquals(500, Advisors.shortfall(g, Advisors.PLAYER, "assoc", dear));
        Advisors.Candidate cheap = new Advisors.Candidate("C", "D", 1930, 8, "chaotic", "neutral", 1);
        assertEquals(0, Advisors.shortfall(g, Advisors.PLAYER, "assoc", cheap));
    }

    // ---------------------------------------------------------------------------------------------------- POL67-04

    @Test
    void aMemberClubWritesToAPlayerInOfficeWithItsWhyAndOnlyOncePerMonth() {
        Body body = DATA.body("assoc");
        Office exec = ExecSeat.officeOf(body);
        SaveGame g = game();
        List<Message> all = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate day = LocalDate.of(1969, month, 10);
            List<Message> sent = ClubAsks.daily(g, DATA, body, exec, day, RandomSource.seeded(7), null);
            assertTrue(sent.size() <= 1);
            assertTrue(ClubAsks.daily(g, DATA, body, exec, day, RandomSource.seeded(7), null).isEmpty(), "once a month");
            all.addAll(sent);
        }
        assertFalse(all.isEmpty(), "a year of draws brings a letter");
        assertTrue(all.size() < 12, "not every month");
        for (Message m : all) {
            assertEquals(ClubAsks.MSG_ASK, m.getMessageType());
            assertTrue(m.getPlainTextMessage().contains("\n\n"), "a why line follows the ask");
            assertFalse(m.getTitle().contains("Club 1"), "never his own club");
        }
        // same seed, same letters
        SaveGame again = game();
        List<String> a = new ArrayList<>();
        List<String> b = new ArrayList<>();
        all.forEach(m -> a.add(m.getTitle()));
        for (int month = 1; month <= 12; month++) {
            ClubAsks.daily(again, DATA, body, exec, LocalDate.of(1969, month, 10), RandomSource.seeded(7), null)
                    .forEach(m -> b.add(m.getTitle()));
        }
        assertEquals(a, b);
    }

    // ---------------------------------------------------------------------------------------------------- POL67-06

    @Test
    void atDefaultTrustACampaignIsWinnableButNotCertain() {
        Body body = DATA.body("assoc");
        Office office = ExecSeat.officeOf(body);
        int won = 0;
        int runs = 30;
        for (int seed = 1; seed <= runs; seed++) {
            SaveGame g = game(); // no trust or favours set: the default of 0.5
            assertTrue(ExecSeat.stand(g, DATA, body, office, ELECTION.toString(),
                    ExecSeat.defaultFocus(g, DATA, body, office, ELECTION.toString())).ok());
            ExecSeat.daily(g, ELECTION, RandomSource.seeded(seed), null, DATA);
            won += ExecSeat.seated(g, body, office) ? 1 : 0;
        }
        assertTrue(won > 0, "winnable at default trust");
        assertTrue(won < runs, "not certain: " + won + " of " + runs);
    }
}
