package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.TransferFees;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CARRY-93: the April retained-list letter says a man not re-engaged goes free while the coming rollover is still free:
 * April 1893 is (retain and transfer comes in on 1 September 1893, so the 1 May 1893 rollover frees him), April 1894 is
 * not. It used to stop saying so a year early (a fixed 1893 against the season after the rollover).
 */
class RetainedListFreeLineTests extends BaseTest {

    private String april(int season) {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club mine = world.club(0);
        for (Player p : mine.getPlayers()) {
            p.setId(p.getPerson().getId());
            p.getPerson().setName("Man");
            p.getPerson().setLastname("Test");
            p.getPerson().setBirthDate(LocalDateTime.of(1865, 1, 1, 0, 0));
            p.getPerson().setCurrentClubId(mine.getId());
            PlayerContract c = new PlayerContract();
            c.setId(world.game.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(mine.getId());
            c.setContractType(ContractType.PROFESSIONAL);
            c.setSeason(season);
            c.setStartDate(LocalDateTime.of(season, 5, 1, 0, 0));
            c.setEndDate(ContractCalendar.seasonEnd(season));
            c.setWeeklyWage(ContractBand.ofShillings(30));
            c.setSummerWage(ContractBand.ofShillings(0));
            mine.addPlayerContract(c);
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setContractsSeason(season);
        LocalDateTime day = ContractCalendar.retainedListOpens(season).atTime(4, 0);
        world.game.setGameDate(day);
        world.engine.getContractManager().afterDay(day);
        List<String> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (ContractManager.MESSAGE_RETAINED_LIST.equals(m.getMessageType())) {
                out.add(m.getPlainTextMessage());
            }
        }
        assertEquals(1, out.size(), "one April letter for " + season);
        return out.get(0);
    }

    @Test
    void april1893StillSaysTheMenGoFreeAndApril1894DoesNot() {
        String free = LanguageModLoader.getValue("contracts_retained_list_free");
        assertFalse(TransferFees.holdsAtRollover(1892), "1 May 1893: no retain and transfer yet");
        assertTrue(TransferFees.holdsAtRollover(1893), "1 May 1894: retain and transfer");
        assertTrue(april(1892).contains(free), "April 1893: the men not re-engaged go free on 1 May");
        assertFalse(april(1893).contains(free), "April 1894: the League holds them");
    }
}
