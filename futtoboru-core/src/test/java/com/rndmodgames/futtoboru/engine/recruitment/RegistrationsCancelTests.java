package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-05: a man who leaves a squad (engagement ended) takes his pending registration with him. */
class RegistrationsCancelTests {

    @Test
    void leavingTheSquadLapsesThePendingRegistration() {
        SaveGame g = new SaveGame();
        Club club = new Club();
        club.setId(1L);
        Club other = new Club();
        other.setId(2L);
        Player p = new Player();
        p.setId(10L);
        LocalDateTime due = LocalDateTime.of(1892, 5, 4, 0, 0);
        Registration here = new Registration(10L, 1L, 1891, due.minusDays(7));
        Registration elsewhere = new Registration(10L, 2L, 1891, due.minusDays(7));
        g.getRegistrations().add(here);
        g.getRegistrations().add(elsewhere);
        p.setRegistrationDue(due);

        Registrations.cancelPending(g, club, p);

        assertEquals(Registration.REFUSED, here.getStatus());
        assertEquals(Registration.PENDING, elsewhere.getStatus());
        assertNull(p.getRegistrationDue());
    }
}
