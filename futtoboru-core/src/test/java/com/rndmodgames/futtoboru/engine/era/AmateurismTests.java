package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.TurnProfessional;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.TransferFees;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-3 (D71 Q4): strict amateurism is a rule of the governing body (authorities.json {@code amateurUntil}), not
 * of a country: the AAFL's clubs pay no wages (band professional share 0), take no fees and hold no man by retain and
 * transfer, and may not turn a man professional, until 1931. England's clubs keep every English rule.
 */
@org.junit.jupiter.api.Tag("slow")
class AmateurismTests extends BaseTest {

    static final String AAFL = "argentine-association-football-league";
    static final LocalDate MAY_1893 = LocalDate.of(1893, 5, 1);
    static final LocalDate NOV_1894 = LocalDate.of(1894, 11, 5);

    private SaveGame game;
    private Club mine;
    private Club rival;
    private Club lomas;
    private Club flores;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        rival = ContractManager.uniqueClubs(game).stream().filter(c -> !Shortlists.isHuman(game, c)).findFirst()
                .orElseThrow();
        rival.setClubBalance(BigDecimal.valueOf(5000));
        lomas = argentine("Lomas Test", 900_001L);
        flores = argentine("Flores Test", 900_101L);
        flores.setClubBalance(BigDecimal.valueOf(5000));
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.add(lomas);
        clubs.add(flores);
        game.setAllClubs(clubs);
    }

    static Club argentine(String name, long id) {
        Country argentina = new Country();
        argentina.setDataId("argentina");
        Club c = new Club(name);
        c.setId(id);
        c.setCountry(argentina);
        c.setClubBalance(new BigDecimal("200"));
        for (int i = 1; i <= 14; i++) {
            Person person = new Person();
            person.setId(id + i);
            person.setName("Juan");
            person.setLastname("M" + i);
            person.setCountry(argentina);
            Player p = new Player();
            p.setId(id + i);
            p.setPerson(person);
            c.getPlayers().add(p);
            PlayerContract pc = new PlayerContract(p.getId(), id, 12);
            pc.setSeason(1893);
            pc.setContractType(ContractType.AMATEUR);
            pc.setWeeklyWage(BigDecimal.ZERO);
            pc.setIsActive(true);
            c.addPlayerContract(pc);
        }
        return c;
    }

    @Test
    void theAaflIsAnAuthorityAndTheLeaguesBody() {
        DatabaseLoader db = application.getSession().database();
        Authority aafl = db.getAuthorityByDataId(AAFL);
        assertNotNull(aafl, "the AAFL in authorities.json");
        assertEquals("argentina", aafl.getCountry().getDataId());
        assertEquals(LocalDate.of(1893, 2, 21), aafl.getFoundingDate().toLocalDate());
        assertEquals(LocalDate.of(1931, 1, 1), db.getAmateurUntil(AAFL), "amateur until the professional league");
        assertNotNull(db.getAuthorityByDataId(AAFL + "-1891"), "the 1891 league as well");
        assertEquals(AAFL, db.getCompetitionAuthority("argentine-primera-division"), "the league's authority ref");
        assertNull(db.getAmateurUntil("football-association"), "the FA has no amateur rule");
        assertNull(db.getAmateurUntil("football-league"));
    }

    @Test
    void theBodyIsTheLeaguesAuthorityElseTheCountrysAmateurBody() {
        assertEquals(AAFL, Amateurism.bodyOf(game, lomas), "no league yet: the country's amateur body");
        assertTrue(Amateurism.strict(game, lomas, MAY_1893));
        assertTrue(Amateurism.strict(game, lomas, LocalDate.of(1930, 12, 31)));
        // TRF-13 re-pin: amateur.status is the market row's, off on 31 May 1931; a club in no league stays with the
        // amateur association until the 1934 merger
        assertTrue(Amateurism.strict(game, lomas, LocalDate.of(1931, 1, 1)), "the professional league starts in May");
        assertTrue(Amateurism.strict(game, lomas, LocalDate.of(1931, 6, 1)), "no league: the amateur association");
        assertFalse(Amateurism.strict(game, lomas, LocalDate.of(1934, 11, 3)), "one professional body from the merger");
        assertEquals("AAFL", Amateurism.bodyName(game, lomas));

        League league = new League();
        league.setDataId("argentine-primera-division");
        league.setName("Argentine Primera Division");
        league.setLeagueClubs(new ArrayList<>(List.of(lomas, flores)));
        Authority main = new Authority();
        main.setLeagues(new ArrayList<>(List.of(league)));
        SaveGame g = new SaveGame();
        g.setMainAuthority(main);
        g.setAllClubs(List.of(lomas, flores));
        assertEquals(AAFL, Amateurism.bodyOf(g, flores), "a league club: its competition's authority");

        assertFalse(Amateurism.strict(game, mine, MAY_1893), "an English League club is not amateur");
        assertFalse(Amateurism.strict(game, rival, MAY_1893));
    }

    @Test
    void anAmateurBodysClubPaysNoWagesAndEnglandsBandIsUnchanged() {
        ContractBand band = ContractManager.bandOf(game, lomas, 1893);
        assertEquals(0, band.getProfessionalShare(), 0.0, "professional share 0");
        assertEquals(0, band.getSeasonWageMax().signum(), "no wage");
        assertEquals(0, band.getSummerWageMax().signum(), "no summer pay");
        assertTrue(band.getAmateurExpenses().signum() >= 0, "expenses stay");

        ContractBand english = ContractManager.bandOf(game, mine, 1893);
        assertSame(english, ContractManager.bandOf(game, mine, 1893), "England: the data band itself");
        assertTrue(english.getProfessionalShare() > 0, "England pays professionals");

        ContractBand paid = ContractBand.defaults().get(0);
        ContractBand amateur = paid.amateurOnly();
        assertEquals(0, amateur.getProfessionalShare(), 0.0);
        assertEquals(paid.getSquadSize(), amateur.getSquadSize());
        assertTrue(paid.getProfessionalShare() > 0, "the data band is never changed");
        assertSame(amateur, amateur.amateurOnly());
    }

    @Test
    void noRetainAndTransferNoFeesForAnAmateurBody() {
        assertTrue(TransferFees.retainAndTransfer(NOV_1894), "the English rule of the day");
        assertTrue(TransferFees.retainAndTransfer(game, mine, NOV_1894), "England unchanged");
        assertFalse(TransferFees.retainAndTransfer(game, lomas, NOV_1894), "a member is free under the AAFL");
        assertTrue(TransferFees.holdsAtRollover(game, rival, 1893));
        assertFalse(TransferFees.holdsAtRollover(game, lomas, 1893));
        assertFalse(ContractManager.retainsAtRollover(game, lomas, 1894), "no man held at the rollover");
    }

    @Test
    void noProfessionalTermsUnderAnAmateurBody() {
        assertTrue(Registrations.professionalsAllowed(MAY_1893), "England registers professionals");
        assertTrue(Registrations.professionalsAllowed(game, mine, MAY_1893));
        assertFalse(Registrations.professionalsAllowed(game, lomas, MAY_1893), "not under the AAFL");
        Player p = lomas.getPlayers().get(1);
        assertEquals(TurnProfessional.AMATEUR_BODY, TurnProfessional.whyNot(game, lomas, p, MAY_1893),
                "no paid terms for a member");
        assertFalse(Registrations.professionalsAllowed(game, lomas, LocalDate.of(1930, 6, 1)));
        assertTrue(Registrations.professionalsAllowed(game, lomas, LocalDate.of(1934, 11, 3))); // TRF-13 re-pin
    }
}
