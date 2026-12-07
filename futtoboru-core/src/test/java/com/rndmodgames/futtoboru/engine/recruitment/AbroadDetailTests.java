package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-12 (LEAGUE_DETAIL 3.6, transfers row): the Abroad list reads the detail of each club's level: men of a Full or
 * Squads level are listed; a Scores level lists nobody and the list says why, naming it once.
 */
class AbroadDetailTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);

    private static final Position[] LINE_UP = { Position.CENTRE_FORWARD, Position.GOALKEEPER, Position.FULL_BACK,
            Position.FULL_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING,
            Position.INSIDE_RIGHT, Position.INSIDE_LEFT, Position.LEFT_WING, Position.CENTRE_FORWARD };

    private SaveGame game;

    private static Country country(String id, String name) {
        Country c = new Country();
        c.setDataId(id);
        c.setCommonName(name);
        return c;
    }

    private Club club(String name, Country country) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        c.setCountry(country);
        c.setClubBalance(new BigDecimal("100000"));
        game.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, Country nationality) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Omar");
        person.setLastname("Sivo" + p.getId());
        person.setBirthDate(LocalDateTime.of(1938, 1, 1, 0, 0));
        person.setCountry(nationality);
        p.setPerson(person);
        p.setPosition(LINE_UP[at.getPlayers().size() % LINE_UP.length]);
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
        return p;
    }

    /** Milan (ours) and River Plate with twelve men; Argentina at the given detail */
    private Club world(Detail argentina) {
        game = new SaveGame();
        Country italy = country("italy", "Italy");
        Country arg = country("argentina", "Argentina");
        Club milan = club("Milan", italy);
        Club river = club("River Plate", arg);
        for (int i = 0; i < 12; i++) {
            man(river, arg);
        }
        Person owner = new Person();
        owner.setId(game.getIdAllocator().nextId());
        owner.setCurrentClubId(milan.getId());
        game.setOwner(owner);
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS,
                Map.of("italy", Detail.FULL, "argentina", argentina));
        return milan;
    }

    @Test
    void aFullOrSquadsLevelsMenAreListed() {
        for (Detail d : List.of(Detail.FULL, Detail.SQUADS)) {
            Club milan = world(d);
            List<Poaching.AbroadMan> men = Poaching.abroad(game, milan, OCT_1965, RandomSource.seeded(1L), 99);
            assertTrue(men.stream().anyMatch(m -> "River Plate".equals(m.club().getName())), d + ": listed");
            assertTrue(Poaching.abroadNoMen(game, milan).isEmpty(), d + ": no why line");
        }
    }

    @Test
    void aScoresLevelListsNobodyAndSaysWhy() {
        Club milan = world(Detail.SCORES);
        assertTrue(Poaching.abroad(game, milan, OCT_1965, RandomSource.seeded(1L), 99).isEmpty(),
                "nobody from a Scores level");
        List<String> why = Poaching.abroadNoMen(game, milan);
        assertEquals(1, why.size(), why.toString());
        assertTrue(why.get(0).contains("Argentina"), why.get(0));
    }
}
