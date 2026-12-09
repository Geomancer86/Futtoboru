package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-12 (LEAGUE_DETAIL 3.6, national sides row): selectors call up only men who exist: men of a Full or Squads level
 * are in the pool, a club of a Scores (or Names) level adds nobody.
 */
class CallUpsDetailTests {

    private static final LocalDate DAY = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture FIXTURE = new CallUps.Fixture("hc-test", DAY, "scotland", "wales",
            "Somewhere", "British Home Championship");

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        c.setCommonName(id);
        return c;
    }

    private static Player man(long id, String nationality) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Scot" + id);
        person.setCountry(country(nationality));
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(Position.CENTRE_FORWARD);
        Float r = 19f;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    private static SaveGame world(Club queens) {
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(999L);
        game.setOwner(owner);
        game.setAllClubs(new ArrayList<>(List.of(queens)));
        game.setGameDate(DAY.atStartOfDay());
        return game;
    }

    private static Club queens() {
        Club c = new Club("Queen's Park");
        c.setId(10L);
        c.setCountry(country("scotland"));
        c.getPlayers().add(man(1001L, "scotland"));
        return c;
    }

    private static List<CallUps.Pick> picks(Detail scotland) {
        Club queens = queens();
        SaveGame game = world(queens);
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of("scotland", scotland));
        assertEquals(scotland.stars() >= Detail.SQUADS.stars(), LeagueDetail.hasMen(game, queens));
        return CallUps.daily(game, DAY.atStartOfDay(), null, List.of(FIXTURE), id -> id);
    }

    @Test
    void aFullOrSquadsLevelsMenAreCalledUp() {
        for (Detail d : List.of(Detail.FULL, Detail.SQUADS)) {
            List<CallUps.Pick> got = picks(d);
            assertTrue(got.stream().anyMatch(p -> p.player().getId() == 1001L), d + ": the Scot is chosen");
        }
    }

    @Test
    void aScoresLevelAddsNobodyToThePool() {
        for (Detail d : List.of(Detail.SCORES, Detail.NAMES)) {
            assertTrue(picks(d).isEmpty(), d + ": no man of a level with no squads is called up");
        }
        Club queens = queens();
        SaveGame game = world(queens);
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of("scotland", Detail.SCORES));
        assertFalse(CallUps.withMen(game, List.of(queens)).contains(queens));
        Club stateless = new Club("Nowhere");
        stateless.setId(11L);
        assertTrue(CallUps.withMen(game, List.of(stateless)).contains(stateless),
                "a club with no country and no league is not gated");
    }
}
