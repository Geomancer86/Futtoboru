package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;

/** POL67-02 (D89, producer 17 Dec): the AFA's appointed heads of 1966-73 hold the chair on their own days; the clubs vote from 1973. */
class AfaAppointedHeadsTests {

    private static String chairOn(SaveGame g, LivingHistoryData data, Body body, Office pres, LocalDate day) {
        return OfficeHolders.holderOf(g, data, body, pres, day, RandomSource.seeded(1)).name();
    }

    @Test
    void eachAppointedHeadTakesOverOnHisDayAndNoVoteIsHeldUntil1973() {
        LivingHistoryData data = Meetings.data();
        Body body = data.body("aafl");
        Office pres = Presidency.officeOf(body);
        SaveGame g = new SaveGame();
        assertEquals("Valentín Suárez", chairOn(g, data, body, pres, LocalDate.of(1967, 3, 5)));
        assertEquals(LocalDate.of(1973, 1, 15), Presidency.nextElection(g, data, body, pres, LocalDate.of(1967, 3, 5),
                RandomSource.seeded(1)), "no club vote while appointed heads sit: the next is the first after them");
        assertEquals("Armando Ramos Ruiz", chairOn(g, data, body, pres, LocalDate.of(1968, 8, 1)), "mid-term, on his day");
        assertEquals("Aldo J. Porri", chairOn(g, data, body, pres, LocalDate.of(1969, 8, 1)));
        assertEquals("Oscar L. Ferrari", chairOn(g, data, body, pres, LocalDate.of(1969, 10, 1)));
        assertEquals("Juan Martín Oneto Gaona", chairOn(g, data, body, pres, LocalDate.of(1970, 6, 1)));
        assertEquals("Raúl D'Onofrio", chairOn(g, data, body, pres, LocalDate.of(1972, 6, 1)));
        assertEquals(LocalDate.of(1973, 1, 15),
                Presidency.nextElection(g, data, body, pres, LocalDate.of(1972, 6, 1), RandomSource.seeded(1)),
                "the first club election is the day the last appointed head leaves");
        OfficeHolders.Holder after = OfficeHolders.holderOf(g, data, body, pres, LocalDate.of(1973, 2, 1), RandomSource.seeded(1));
        assertNotNull(after);
        assertFalse(after.name().equals("Raúl D'Onofrio"), "the clubs elected a successor");
        assertEquals(LocalDate.of(1975, 1, 15), after.termEnd(), "a full term from the vote");
    }

    @Test
    void theFirstVoteFollowsTheLastAppointedHead() {
        Office pres = Presidency.officeOf(Meetings.data().body("aafl"));
        assertEquals(LocalDate.of(1973, 1, 15), Presidency.firstVoteAfterSourced(pres, LocalDate.of(1967, 3, 5)));
        assertNull(Presidency.firstVoteAfterSourced(pres, LocalDate.of(1974, 3, 5)), "no named holder then");
    }

    @Test
    void aCareerStartedIn1972SeesDOnofrioNotAGeneratedMan() {
        LivingHistoryData data = Meetings.data();
        Body body = data.body("aafl");
        assertEquals("Raúl D'Onofrio", chairOn(new SaveGame(), data, body, Presidency.officeOf(body), LocalDate.of(1972, 3, 1)));
    }
}
