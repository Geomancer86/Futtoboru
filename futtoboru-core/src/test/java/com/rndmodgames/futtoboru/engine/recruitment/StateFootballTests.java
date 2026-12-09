package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-15 (D73): state football lets no man out (the exit gate's why line, the bodies named for the Abroad list); a
 * defector is barred by FIFA for the row's months, cannot play, then is cleared; a strict amateur who turns
 * professional abroad is lost to his national side; England and every country without a row are unchanged.
 */
class StateFootballTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);

    private final SaveGame game = new SaveGame();

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        c.setCommonName(id.substring(0, 1).toUpperCase() + id.substring(1));
        return c;
    }

    private Club club(String name, String countryId) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        c.setCountry(country(countryId));
        c.setClubBalance(new BigDecimal("100000"));
        game.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, String nationality, int born) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("A");
        person.setLastname("Man");
        person.setBirthDate(LocalDateTime.of(born, 1, 1, 0, 0));
        person.setCountry(country(nationality));
        p.setPerson(person);
        if (at != null) {
            at.getPlayers().add(p);
            PlayerContract c = new PlayerContract();
            c.setId(game.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(at.getId());
            c.setContractType(ContractType.PROFESSIONAL);
            c.setWeeklyWage(BigDecimal.valueOf(20));
            c.setSummerWage(BigDecimal.ZERO);
            c.setIsActive(true);
            at.addPlayerContract(c);
        }
        return p;
    }

    // ------------------------------------------------------------------------------------------------ exits

    @Test
    void stateFootballRefusesEveryExitWithItsWhyLine() {
        Club dynamo = club("Dynamo", "soviet-union");
        Club milan = club("Milan", "italy");
        Player p = man(dynamo, "soviet-union", 1935);
        assertFalse(StateFootball.hasLeave(p, dynamo, OCT_1965));
        TransferGates.Result r = TransferGates.check(p, dynamo, milan, OCT_1965);
        assertEquals(TransferGates.EXIT, r.refusal().gate());
        assertEquals("The Soviet football federation lets no player sign for a club abroad.", r.why());
        List<String> closed = StateFootball.closedExits(game, milan, OCT_1965);
        assertEquals(List.of("The Soviet football federation lets no player sign for a club abroad."), closed);
        // AI clubs alike (D31): the Italian club's approach list never holds him
        assertTrue(Signings.gateRefuses(game, milan, p, OCT_1965));
        // before the first Soviet row (1936) the open defaults hold
        assertTrue(StateFootball.hasLeave(p, dynamo, LocalDate.of(1930, 1, 1)));
        assertTrue(StateFootball.closedExits(game, milan, LocalDate.of(1930, 1, 1)).isEmpty());
    }

    // ------------------------------------------------------------------------------------------------ defectors

    @Test
    void aDefectorIsBarredThenCleared() {
        Club honved = club("Honved", "hungary");
        Player p = man(honved, "hungary", 1927);
        LocalDate left = LocalDate.of(1956, 11, 1);
        assertEquals(18, StateFootball.barMonths("hungary", left), "the row's months (placeholder)");
        PersonBar bar = StateFootball.defect(game, p, honved, left);
        assertNotNull(bar);
        assertEquals(LocalDate.of(1958, 5, 1), bar.getUntil());
        assertFalse(honved.getPlayers().contains(p), "off his club's books");
        assertFalse(honved.getContractForPlayer(p.getId()) != null
                && Boolean.TRUE.equals(honved.getContractForPlayer(p.getId()).getIsActive()), "engagement ended");
        String why = Bars.whyLine(bar);
        assertTrue(why.startsWith("Barred by FIFA") && why.contains("without its leave"), why);
        // he cannot play while it stands
        Availability.Status s = Availability.of(p, LocalDateTime.of(1957, 9, 1, 15, 0));
        assertEquals(Availability.Reason.DEFECTOR_BAR, s.getReason());
        assertFalse(Availability.isAvailable(p));
        assertTrue(StateFootball.barred(p, LocalDateTime.of(1958, 4, 30, 0, 0)));
        // the clearance gate refuses any move while the FIFA bar stands
        Club real = club("Real Madrid", "spain");
        Club milan = club("Milan", "italy");
        assertEquals(TransferGates.CLEARANCE, TransferGates.check(p, milan, real, LocalDate.of(1957, 9, 1))
                .refusal().gate());
        // cleared once the months have run
        assertTrue(Availability.isAvailable(p, LocalDateTime.of(1958, 5, 1, 15, 0)));
        StateFootball.expire(p, LocalDateTime.of(1958, 4, 30, 0, 0));
        assertNotNull(p.getDefectorBarUntil(), "not yet");
        StateFootball.expire(p, LocalDateTime.of(1958, 5, 1, 0, 0));
        assertNull(p.getDefectorBarUntil());
        assertTrue(Availability.isAvailable(p));
        assertNull(StateFootball.defectorBar(p, LocalDate.of(1958, 5, 1)));
    }

    @Test
    void aManWithLeaveIsNoDefector() {
        Club partizan = club("Partizan", "yugoslavia");
        Player old = man(partizan, "yugoslavia", 1935);
        assertNull(StateFootball.defect(game, old, partizan, OCT_1965), "28 or over: Yugoslavia lets him go");
        assertTrue(partizan.getPlayers().contains(old));
        Player young = man(partizan, "yugoslavia", 1942);
        assertNotNull(StateFootball.defect(game, young, partizan, OCT_1965));
        Club arsenal = club("Arsenal", "england");
        assertNull(StateFootball.defect(game, man(arsenal, "england", 1940), arsenal, OCT_1965), "England lets men go");
    }

    // ------------------------------------------------------------------------------------------------ amateurs

    @Test
    void aStrictAmateurTurningProAbroadIsLostToHisSide() {
        Club milan = club("Milan", "italy");
        Club ifk = club("IFK", "sweden");
        Player swede = man(ifk, "sweden", 1925);
        assertFalse(StateFootball.turnedPro(swede, milan, false, OCT_1965), "an amateur engagement keeps him");
        assertFalse(StateFootball.turnedPro(swede, club("Malmo", "sweden"), true, OCT_1965), "at home: no loss");
        assertNull(swede.getPerson().getAmateurLostTo());
        assertTrue(StateFootball.turnedPro(swede, milan, true, OCT_1965));
        assertEquals("sweden", swede.getPerson().getAmateurLostTo());
        assertTrue(StateFootball.lostTo(swede, "sweden"));
        assertFalse(StateFootball.lostTo(swede, "italy"));
        String line = StateFootball.lostLine(swede);
        assertTrue(line.contains("Sweden") && line.contains("1965") && !line.contains("{"), line);
        // Argentina was strictly amateur to 1931: lost then, not after
        Player early = man(null, "argentina", 1900);
        assertTrue(StateFootball.turnedPro(early, milan, true, LocalDate.of(1925, 9, 1)));
        Player later = man(null, "argentina", 1910);
        assertFalse(StateFootball.turnedPro(later, milan, true, LocalDate.of(1935, 9, 1)));
    }

    @Test
    void englandAndCountriesWithoutARowAreUnchanged() {
        Club arsenal = club("Arsenal", "england");
        Club spurs = club("Spurs", "england");
        Club torino = club("Torino", "italy");
        Player english = man(arsenal, "england", 1940);
        assertTrue(StateFootball.hasLeave(english, arsenal, OCT_1965));
        assertFalse(StateFootball.turnedPro(english, torino, true, OCT_1965), "England is professional: no loss");
        assertNull(english.getPerson().getAmateurLostTo());
        assertTrue(StateFootball.closedExits(game, arsenal, OCT_1965).isEmpty(), "Italy lets men go");
        // 1888: Scotland is strictly amateur, but a Scot going south is the SFA's affair (home nations), not this
        Player scot = man(null, "scotland", 1865);
        assertFalse(StateFootball.turnedPro(scot, spurs, true, LocalDate.of(1889, 9, 1)));
        assertNull(english.getDefectorBarUntil());
        assertTrue(Availability.isAvailable(english, LocalDateTime.of(1965, 10, 2, 15, 0)));
    }
}
