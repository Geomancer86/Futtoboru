package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.NamePool;

/** FIX-JUJ (D31): JUJ-03 fill target, JUJ-04 club pay scale, JUJ-05 unpaid men, JUJ-07 famous coaches' surnames. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixJujTests extends BaseTest {

    private static PlayerContract contract(Club club, long id, String wage, boolean amateur) {
        PlayerContract c = new PlayerContract();
        c.setPlayerId(id);
        c.setIsActive(true);
        c.setWeeklyWage(new BigDecimal(wage));
        c.setContractType(amateur ? com.rndmodgames.futtoboru.data.ContractType.AMATEUR
                : com.rndmodgames.futtoboru.data.ContractType.PROFESSIONAL);
        club.getPlayerContracts().add(c);
        return c;
    }

    @Test
    void juj04AClubOfHalfAmateursSignsHalfAmateursAndNeverAboveItsBestPaidMan() {
        Club club = new Club();
        assertNull(StartingTerms.payScaleTop(club), "a bare club has no scale");
        for (int i = 0; i < 4; i++) {
            contract(club, i, "0", true);
        }
        for (int i = 4; i < 8; i++) {
            contract(club, i, "4000", false);
        }
        contract(club, 8, "4330", false);
        assertEquals(0, new BigDecimal("4330").compareTo(StartingTerms.payScaleTop(club)));
        assertEquals(5 / 9.0, StartingTerms.proShareAtClub(club, 1.0), 1e-9, "the club's own mix, not the band's");
        Club small = new Club();
        contract(small, 1, "100", false);
        assertEquals(1.0, StartingTerms.proShareAtClub(small, 1.0), 1e-9, "a few men: the band leads");
        assertNull(StartingTerms.payScaleTop(small));
    }

    @Test
    void juj05AnUnpaidManIsNotPaidLessThanHeAsked() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Player p = club.getPlayers().get(0);
        PlayerContract c = club.getContractForPlayer(p.getId());
        assertNotNull(c);
        c.setContractType(com.rndmodgames.futtoboru.data.ContractType.AMATEUR);
        c.setWeeklyWage(BigDecimal.ZERO);
        LocalDate day = game.getGameDate().toLocalDate();
        assertTrue(Double.isNaN(Spirits.wageRatio(game, club, p, day)), "no pay ratio for an unpaid man");
    }

    @Test
    void juj03TheCommitteeFillsPastTheBareMinimumTowardsTheAiTarget() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        ContractBand band = ContractManager.bandOf(game, club, game.getContractsSeason() != null
                ? game.getContractsSeason() : 1888);
        assertTrue(band.getSquadSize() >= band.getMinimumSquad() + ContractManager.FILL_OVER_MINIMUM
                || band.getSquadSize() == band.getMinimumSquad());
        while (club.getPlayers().size() > band.getMinimumSquad()) {
            Player gone = club.getPlayers().remove(club.getPlayers().size() - 1);
            club.getPlayerContracts().remove(club.getContractForPlayer(gone.getId()));
        }
        if (band.getSquadSize() > band.getMinimumSquad()) {
            assertTrue(ContractManager.needsMenToTarget(game, club, band), "at the bare minimum it still tops up");
        }
    }

    @Test
    void juj07AGeneratedArgentineTrainerNeverCarriesAFamousCoachsSurname() {
        NamePool pool = DatabaseLoader.getInstance().getOwnNamePool(
                DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        assertNotNull(pool);
        assertTrue(pool.isBarredSurname("Zubeldía") && pool.isBarredSurname("ZUBELDIA"), "accent and case ignored");
        assertFalse(pool.isBarredSurname("Gómez"));
        for (int i = 0; i < 400; i++) {
            String[] n = NameGenerator.generateInWorld(DatabaseLoader.getInstance().getCountryByDataId("argentina"),
                    1927, RandomSource.seeded(i), null, null, null);
            assertFalse(pool.isBarredSurname(n[1]), n[0] + " " + n[1]);
        }
    }
}
