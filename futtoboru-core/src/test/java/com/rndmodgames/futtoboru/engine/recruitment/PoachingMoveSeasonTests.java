package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-DISMISS: found by the ALL-01b bot run once its club kept its secretary. Burnley's man, approached by Bolton in
 * late April 1888-89 (a registration for 1888), was re-engaged by Burnley for 1889 at the 1 May rollover; the council
 * approved the move on 9 May and Bolton engaged him for 1888, a season already over: no engagement for 1889.
 */
class PoachingMoveSeasonTests extends BaseTest {

    @Test
    void aMoveApprovedAfterTheRolloverEngagesHimForTheRunningSeason() {
        SaveGame g = new SaveGame();
        g.setContractsSeason(1889);
        Club from = new Club();
        from.setId(1L);
        Club to = new Club();
        to.setId(2L);
        Player p = new Player();
        p.setId(10L);
        from.getPlayers().add(p);
        PlayerContract old = new PlayerContract(10L, 1L, 2);
        old.setSeason(1889);
        old.setWeeklyWage(new BigDecimal("1.65"));
        old.setIsActive(true);
        from.addPlayerContract(old);
        Registration r = new Registration(10L, 2L, 1888, LocalDateTime.of(1889, 4, 25, 4, 0));
        LocalDateTime now = LocalDateTime.of(1889, 5, 9, 4, 0);

        Poaching.move(g, from, to, p, r, now);

        assertTrue(to.getPlayers().contains(p));
        PlayerContract c = to.getContractForPlayer(10L);
        assertEquals(1889, c.getSeason(), "the running season");
        assertEquals(ContractCalendar.seasonEnd(1889), c.getEndDate(), "to 30 April 1890");
        assertTrue(c.getEndDate().isAfter(now));
    }

    @Test
    void aMoveInTheSeasonKeepsTheRegistrationsSeason() {
        SaveGame g = new SaveGame();
        g.setContractsSeason(1888);
        Club from = new Club();
        from.setId(1L);
        Club to = new Club();
        to.setId(2L);
        Player p = new Player();
        p.setId(10L);
        from.getPlayers().add(p);
        Registration r = new Registration(10L, 2L, 1888, LocalDateTime.of(1888, 11, 1, 4, 0));

        Poaching.move(g, from, to, p, r, LocalDateTime.of(1888, 11, 15, 4, 0));

        assertEquals(1888, to.getContractForPlayer(10L).getSeason());
    }
}
