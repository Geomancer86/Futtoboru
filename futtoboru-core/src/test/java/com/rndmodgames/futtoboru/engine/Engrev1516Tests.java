package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.localization.LanguageModLoader;

/** ENGREV-15 (a 20-man squad is not "short of a side") and ENGREV-16 (only the player's league sends its draw). */
class Engrev1516Tests extends BaseTest {

    @Test
    void aTwentyManSquadIsNotShortOfASide() {
        assertEquals("scotreg_kept_eleven_body", Signings.keptBodyKey(7));
        assertEquals("engrev15_kept_shape_body", Signings.keptBodyKey(20));
        String body = LanguageModLoader.format(Signings.keptBodyKey(20), "Celtic", "20", "1", "X");
        assertFalse(body.contains("short of a side"), body);
        assertTrue(body.contains("20"), body);
    }

    @Test
    void onlyTheOwnLeagueSendsItsDraw() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club mine = world.club(0);
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        assertTrue(ScriptsManager.leagueDrawConcernsPlayer(world.game, world.league));
        League other = new League();
        other.setName("Elsewhere");
        other.setLeagueClubs(new java.util.ArrayList<>());
        assertFalse(ScriptsManager.leagueDrawConcernsPlayer(world.game, other));
    }
}
