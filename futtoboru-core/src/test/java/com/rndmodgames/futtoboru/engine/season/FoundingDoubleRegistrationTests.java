package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-DOUBLEREG (D31): a club entering the world on a league's founding day (Hearts, 1890) leaves out of its data
 * squad a man the game already has (John Waterston, at St Bernard's since its 1889 arrival): he keeps his one
 * registration, and the entering club loses his contract with him.
 */
class FoundingDoubleRegistrationTests {

    private static Player man(long id) {
        Player p = new Player();
        p.setId(id);
        return p;
    }

    private static Club club(long id, String name, Player... men) {
        Club c = new Club(name);
        c.setId(id);
        for (Player p : men) {
            c.getPlayers().add(p);
            c.getPlayerContracts().add(new PlayerContract(p.getId(), id, 0));
        }
        return c;
    }

    @Test
    void aManAlreadyRegisteredStaysWhereTheSaveHasHim() {
        SaveGame save = new SaveGame();
        Club stBernards = club(1, "St Bernard's", man(1367));
        save.addClub(stBernards);
        save.setFreeAgents(new ArrayList<>(List.of(man(7))));
        Candidate waiting = new Candidate();
        waiting.setPlayer(man(3));
        save.setCandidates(new ArrayList<>(List.of(waiting)));

        Club hearts = club(2, "Heart of Midlothian", man(1367), man(3), man(5), man(7));
        assertEquals(2, LeagueFoundingDay.leaveMenInGame(save, hearts));

        assertEquals(List.of(3L, 5L), hearts.getPlayers().stream().map(Player::getId).toList());
        assertNull(hearts.getContractForPlayer(1367L));
        assertNull(hearts.getContractForPlayer(7L));
        assertEquals(1, stBernards.getPlayers().size());
        assertTrue(save.getCandidates().isEmpty(), "the candidate joins his club instead");
    }
}
