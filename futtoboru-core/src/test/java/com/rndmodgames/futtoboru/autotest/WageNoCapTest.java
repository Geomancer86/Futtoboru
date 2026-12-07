package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;

/**
 * WAGE-NOCAP: the 1965-66 pack's League band says "none" for its maximum wage (the Football League had none after
 * 18 January 1961). The data loads as a flag, never a number; a rich club's band (Liverpool, Division 1) and a poor
 * club's (Division 4) read their own wage bands, AI clubs the same; a save round-trips with the same bands.
 */
@Tag("slow")
class WageNoCapTest extends BaseTest {

    @TempDir
    static Path folder;

    static Career1965 run;
    static Club rich;
    static Club poor;

    @BeforeAll
    static void start() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        run = Career1965.start();
        rich = run.game.getCurrentClub();
        // the League's 1965-66 season is drawn up in the summer: before it no club is a League club (as for 1888)
        run.playTo(java.time.LocalDate.of(1965, 9, 6));
        for (Competition c : run.game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if ("football-league-fourth-1965-66".equals(e.getDataId())) {
                    // FIX-PRESEASON-BAND re-pin: the pre-season play-through moved with the League band and the last
                    // listed club's stored committee standing went "small" -> "middling"; take the last club that is
                    // a small one, as the test always meant (a Fourth Division club on its own wage band)
                    java.util.List<Long> ids = e.getParticipantClubsIds();
                    poor = run.game.getClubById(ids.get(ids.size() - 1));
                    for (int i = ids.size() - 1; i >= 0; i--) {
                        Club cand = run.game.getClubById(ids.get(i));
                        if ("small".equals(com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                                .standingNow(run.game, cand))) {
                            poor = cand;
                            break;
                        }
                    }
                }
            }
        }
    }

    @AfterAll
    static void finish() {
        SaveLoadSystem.setGameFolder(null);
        Career1965.finish();
    }

    private static ContractBand league() {
        return DatabaseLoader.getInstance().getContractBands(1965).stream()
                .filter(b -> ContractBand.LEAGUE.equals(b.getStanding())).findFirst().orElseThrow();
    }

    @Test
    void noneLoadsAsAFlagNotANumber() {
        ContractBand b = league();
        assertTrue(b.isSeasonWageUncapped() && b.isSummerWageUncapped());
        assertEquals(0, b.getSeasonWageMax().signum(), "no number sits behind it");
        assertEquals(100, ContractBand.shillings(b.getSeasonWageMin()), "the floor is still a number");
    }

    @Test
    void aRichAndAPoorClubsBandsReadTheirOwnWageBands() {
        assertNotNull(poor);
        ContractBand r = ContractManager.bandOf(run.game, rich, 1965);
        ContractBand p = ContractManager.bandOf(run.game, poor, 1965);
        System.out.println("WAGE-NOCAP rich " + r.getSeasonWageMax() + " poor " + p.getSeasonWageMax());
        assertTrue(r.isSeasonWageUncapped() && p.isSeasonWageUncapped());
        assertTrue(r.getSeasonWageMax().compareTo(p.getSeasonWageMax()) > 0, "a rich club's top is above a poor club's");
        assertTrue(r.getSeasonWageMax().signum() > 0 && p.getSeasonWageMax().signum() > 0, "not read as amateurs only");
        int midRich = ContractBand.shillings(r.getSeasonWageMin()) + ContractBand.shillings(r.getSeasonWageMax());
        int midPoor = ContractBand.shillings(p.getSeasonWageMin()) + ContractBand.shillings(p.getSeasonWageMax());
        assertTrue(midRich > midPoor, "the offer midpoint follows the club");
        assertFalse(midPoor / 2 >= 1050, "a poor club's midpoint is not the 2000s stand-in's");
        assertEquals(r.getSeasonWageMax(), r.getSummerWageMax());
    }

    /** WAGE-NOCAP-SCO: a Scottish League club reads the Scottish band (no maximum: its own wage band), AI alike */
    @Test
    void aScottishLeagueClubReadsItsOwnBandAndAnEnglishNonLeagueClubKeepsOther() {
        com.rndmodgames.futtoboru.data.League sl = com.rndmodgames.futtoboru.engine.season.Leagues.byDataId(run.game,
                "scottish-league");
        assertNotNull(sl);
        assertFalse(sl.getLeagueClubs().isEmpty());
        for (Club c : sl.getLeagueClubs()) {
            ContractBand b = ContractManager.bandOf(run.game, c, 1965);
            assertTrue(b.isSeasonWageUncapped() && b.isSummerWageUncapped(), c.getDataId() + " has no maximum");
            assertTrue(b.getSeasonWageMax().signum() > 0, "read from its own wage band, not a floor");
            int mid = ContractBand.shillings(b.getSeasonWageMin()) + ContractBand.shillings(b.getSeasonWageMax());
            assertTrue(mid / 2 > 100, "the offer midpoint is above the floor and follows no 200s cap: " + mid / 2);
        }
        // WAGE-NOCAP-SCO: the day-one contracts were priced from the Scottish band, not capped at `other`'s 200s
        BigDecimal top = BigDecimal.ZERO;
        for (Club c : sl.getLeagueClubs()) {
            for (com.rndmodgames.futtoboru.data.PlayerContract pc : c.getPlayerContracts()) {
                if (pc != null && !pc.isAmateur() && pc.getWeeklyWage() != null && pc.getWeeklyWage().compareTo(top) > 0) {
                    top = pc.getWeeklyWage();
                }
            }
        }
        System.out.println("WAGE-NOCAP-SCO top Scottish League wage " + top);
        assertTrue(ContractBand.shillings(top) > 200, "a Scottish League man earns above the 200s `other` cap: " + top);
        for (Club c : run.game.getAllClubs()) {
            if (com.rndmodgames.futtoboru.engine.season.Leagues.of(run.game, c) == null && c.getDataId() != null) {
                ContractBand b = ContractManager.bandOf(run.game, c, 1965);
                if (ContractBand.OTHER.equals(b.getStanding())) {
                    assertFalse(b.isSeasonWageUncapped(), c.getDataId() + " outside every league keeps the `other` max");
                    assertEquals(200, ContractBand.shillings(b.getSeasonWageMax()));
                    return;
                }
            }
        }
    }

    @Test
    void aSaveRoundTripsWithTheSameBands() throws Exception {
        ContractBand before = ContractManager.bandOf(run.game, poor, 1965);
        File file = SaveLoadSystem.saveGame(run.game, "wagenocap");
        LoadResult result = SaveLoadSystem.loadGame(file);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame loaded = result.getGame();
        Club again = loaded.getClubById(poor.getId());
        ContractBand after = ContractManager.bandOf(loaded, again, 1965);
        assertTrue(after.isSeasonWageUncapped());
        assertEquals(0, before.getSeasonWageMax().compareTo(after.getSeasonWageMax()));
        assertEquals(0, new BigDecimal(before.getSeasonWageMin().toString()).compareTo(after.getSeasonWageMin()));
    }
}
