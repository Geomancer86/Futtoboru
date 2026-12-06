package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.RetainedSettlement;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-05 (D73, MANAGER_CAREER §3): at the manager's rung (Sandbox {@code rung:<club>}) the top post holds the
 * retained list: at the 1 May rollover the committee settles nothing, the men he marked go as he marked them, and
 * the men he left undecided follow his trainer's advice.
 */
@Tag("slow")
class ManagerRetainedListTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance(); // the new game mutated the shared database's clubs
    }

    @Test
    void atTheManagersRungTheTopPostSettlesTheListAndUndecidedMenFollowTheTrainer() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        ContractManager contracts = application.getGameEngine().getContractManager();
        Club club = game.getCurrentClub();
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        game.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + club.getDataId(), "manager");

        LocalDateTime april = LocalDateTime.of(1889, 4, 16, 4, 0);
        game.setGameDate(april);
        com.rndmodgames.futtoboru.engine.season.ClubArrivals.daily(new com.rndmodgames.futtoboru.engine.season
                .ClubArrivals.Context(game, DatabaseLoader.getInstance(), application.random(), null), april);
        contracts.afterDay(april);
        assertTrue(ClubPowers.topPostDecides(game, club, ClubPowers.RETAINED_LIST), "the top post holds the list");
        List<PlayerContract> ending = contracts.endingContracts(club);
        assertTrue(ending.size() > 3);
        PlayerContract released = ending.get(0);
        Player releasedMan = playerOf(club, released);
        contracts.release(released);
        List<String> names = new ArrayList<>();
        for (PlayerContract c : ending) {
            names.add(ContractManager.nameOf(playerOf(club, c)));
        }

        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        game.setGameDate(may);
        // the trainer's advice on the men left undecided, as the rollover reads it (no draws)
        List<Player> trainerLetsGo = new ArrayList<>();
        for (RetainedAdvice.Advice a : RetainedAdvice.forClub(game, application.random(), club, 1888,
                may.toLocalDate())) {
            if (FollowAdvice.undecided(a.contract()) && a.trainer().verdict() == RetainedAdvice.Verdict.LET_GO) {
                trainerLetsGo.add(a.player());
            }
        }
        assertFalse(trainerLetsGo.isEmpty(), "the trainer would let some undecided man go");
        contracts.afterDay(may);

        assertEquals(Integer.valueOf(1889), game.getContractsSeason());
        assertFalse(club.getPlayers().contains(releasedMan), "the man he released has gone");
        for (Player p : trainerLetsGo) {
            assertFalse(club.getPlayers().contains(p), ContractManager.nameOf(p) + ": the trainer said let him go");
        }
        RetainedSettlement settled = game.getRetainedSettlement();
        if (settled != null) {
            for (String line : settled.getLeft()) {
                for (String name : names) {
                    assertFalse(line.equals(LanguageModLoader.format("retained_left_committee", name)),
                            "the committee settled nobody: " + line);
                }
            }
        }
    }

    private static Player playerOf(Club club, PlayerContract c) {
        for (Player p : club.getPlayers()) {
            if (p.getId().equals(c.getPlayerId())) {
                return p;
            }
        }
        return null;
    }
}
