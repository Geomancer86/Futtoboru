package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;

/** AGE-01: the yearly curve, retirements, every club alike, pools, determinism, the player page and the letter. */
class AgeingTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 5, 1);
    private static final int SEASON = 1888;

    private EngineTestWorld world;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        world.game.setSeed(1888L);
        mine = world.club(0);
        ai = world.club(1);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
    }

    private Player man(int age) {
        Player p = new Player();
        Person person = new Person();
        person.setId(world.game.getIdAllocator().nextId());
        person.setName("Man");
        person.setLastname("N" + person.getId());
        p.setPerson(person);
        p.setId(person.getId());
        p.setPosition(Position.HALF_BACK);
        person.setBirthDate(LocalDateTime.of(1889 - age, 1, 1, 0, 0));
        new PlayerAttributeGenerator().generatePlayerAttributes(p, person, world.game.getGameDate(),
                RandomSource.seeded(person.getId()));
        for (String a : Ageing.ATTRIBUTES) {
            TrainingDrift.set(p, a, 12f);
        }
        // RG-3b re-pin: the attributes were just overwritten, so his ceiling is re-derived from them (present R plus his
        // age's headroom: growth exactly on the curve), else the generator's ceiling would scale these curve tests
        Ceiling.assignDerived(p, DAY);
        return p;
    }

    private static double mean(Player p) {
        double sum = 0;
        for (String a : Ageing.ATTRIBUTES) {
            sum += TrainingDrift.get(p, a);
        }
        return sum / Ageing.ATTRIBUTES.length;
    }

    private void sign(Club club, Player p) {
        club.getPlayers().add(p);
        p.getPerson().setCurrentClubId(club.getId());
        PlayerContract c = new PlayerContract();
        c.setId(world.game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(club.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setSeason(SEASON);
        c.setStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        c.setEndDate(ContractCalendar.seasonEnd(SEASON));
        c.setWeeklyWage(ContractBand.ofShillings(30));
        c.setSummerWage(ContractBand.ofShillings(0));
        club.addPlayerContract(c);
    }

    @Test
    void curveRisesHoldsAndFalls() {
        assertTrue(Ageing.yearlyChange(19) > 0.5);
        assertEquals(0.0, Ageing.yearlyChange(28));
        assertTrue(Ageing.yearlyChange(31) < 0);
        assertTrue(Ageing.yearlyChange(36) < Ageing.yearlyChange(31), "harder past 33");
        Player young = man(19);
        Player prime = man(28);
        Player old = man(36);
        Ageing.age(world.game, SEASON, DAY, young);
        Ageing.age(world.game, SEASON, DAY, prime);
        Ageing.age(world.game, SEASON, DAY, old);
        assertTrue(mean(young) > 12.5, "young men grow: " + mean(young));
        assertEquals(12.0, mean(prime), 0.25, "the late twenties hold");
        assertTrue(mean(old) < 11.5, "old men fall: " + mean(old));
    }

    /** MGR-09b: a youth coach makes the club's young men grow more; the old and the clubs without one as before */
    @Test
    void aYouthCoachMakesTheYoungGrowMoreAndNothingElseMoves() {
        Player bare = man(18);
        Player coached = twin(bare);
        Player none = twin(bare);
        Player prime = man(28);
        Player primeBare = twin(prime);
        Ageing.age(world.game, SEASON, DAY, bare, mine); // no youth coach: as with no club
        Ageing.age(world.game, SEASON, DAY, none);
        assertEquals(mean(none), mean(bare), 1e-6, "without the man, play identical");

        com.rndmodgames.futtoboru.data.Profession post = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance()
                .getProfessionByDataId(com.rndmodgames.futtoboru.data.Profession.YOUTH_COACH);
        Person coach = new Person();
        coach.setId(world.game.getIdAllocator().nextId());
        coach.setJudgement(new com.rndmodgames.futtoboru.data.StaffJudgement(18, 18, 18, 18, null,
                java.util.Collections.emptyList()));
        coach.setCurrentClubId(mine.getId());
        world.game.getAllPersons().add(coach);
        mine.setStaffId(post.getId(), coach.getId());
        Ageing.age(world.game, SEASON, DAY, coached, mine);
        assertTrue(mean(coached) > mean(bare), "coached " + mean(coached) + " > " + mean(bare));
        Ageing.age(world.game, SEASON, DAY, prime, mine);
        Ageing.age(world.game, SEASON, DAY, primeBare, ai);
        assertEquals(mean(primeBare), mean(prime), 1e-6, "a man past the youth age is not his");
    }

    /** a man of the same age and id (so the same dice), attributes at 12 */
    private Player twin(Player of) {
        Player p = man(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.age(of, DAY));
        p.getPerson().setId(of.getPerson().getId());
        p.setId(of.getId());
        // RG-3b re-pin: the same keys and ceiling too, so the same distance to the ceiling (same growth scale)
        p.setTeamwork(of.getTeamwork());
        p.setPositioning(of.getPositioning());
        p.setCeiling(of.getCeiling());
        return p;
    }

    @Test
    void retireChanceRisesWithAgeAndFallsForGoodMen() {
        assertEquals(0.0, Ageing.retireChance(25, 0.3, false));
        assertEquals(0.0, Ageing.retireChance(31, 0.3, false));
        assertTrue(Ageing.retireChance(31, 0.3, true) > 0);
        assertTrue(Ageing.retireChance(38, 0.5, false) > Ageing.retireChance(34, 0.5, false));
        assertTrue(Ageing.retireChance(38, 0.8, false) < Ageing.retireChance(38, 0.2, false));
        assertTrue(Ageing.retireChance(36, 0.5, true) > Ageing.retireChance(36, 0.5, false));
        assertEquals(1.0, Ageing.retireChance(50, 0.9, false), 1e-9);
    }

    @Test
    void oldMenRetireYoungMenNever() {
        List<Player> olds = new ArrayList<>();
        List<Player> youngs = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Player o = man(52);
            Player y = man(22);
            olds.add(o);
            youngs.add(y);
            sign(mine, o);
            sign(mine, y);
        }
        Ageing.run(world.game, SEASON, DAY);
        for (Player o : olds) {
            assertEquals(SEASON, o.getPerson().getRetiredSeason());
            assertFalse(mine.getPlayers().contains(o));
            assertNull(mine.getContractForPlayer(o.getId()), "off the books");
            assertNull(o.getPerson().getCurrentClubId());
        }
        for (Player y : youngs) {
            assertNull(y.getPerson().getRetiredSeason());
            assertTrue(mine.getPlayers().contains(y));
            assertNotNull(mine.getContractForPlayer(y.getId()));
        }
    }

    @Test
    void anAiClubIsAgedLikeThePlayersClub() {
        Player a = man(52);
        Player b = man(52);
        sign(mine, a);
        sign(ai, b);
        Ageing.run(world.game, SEASON, DAY);
        assertEquals(SEASON, a.getPerson().getRetiredSeason());
        assertEquals(SEASON, b.getPerson().getRetiredSeason());
        assertFalse(ai.getPlayers().contains(b));
        assertNull(ai.getContractForPlayer(b.getId()));
    }

    @Test
    void aRetiredManLeavesTheFreeAgents() {
        Player old = man(52);
        Player young = man(22);
        world.game.getFreeAgents().add(old);
        world.game.getFreeAgents().add(young);
        Ageing.run(world.game, SEASON, DAY);
        assertFalse(world.game.getFreeAgents().contains(old));
        assertTrue(world.game.getFreeAgents().contains(young));
        assertTrue(old.getPerson().isRetired());
    }

    @Test
    void sameSeedSameResult() {
        List<Player> men = new ArrayList<>();
        List<Player> twins = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Player p = man(30 + i);
            Player q = man(30 + i);
            q.getPerson().setId(p.getPerson().getId());
            q.setId(p.getId());
            men.add(p);
            twins.add(q);
        }
        for (int i = 0; i < men.size(); i++) {
            boolean a = Ageing.age(world.game, SEASON, DAY, men.get(i));
            boolean b = Ageing.age(world.game, SEASON, DAY, twins.get(i));
            assertEquals(a, b);
            assertEquals(mean(men.get(i)), mean(twins.get(i)), 1e-6);
        }
    }

    @Test
    void thePlayerPageSaysWhenHeRetired() {
        Player p = man(40);
        assertNull(PlayerDetailData.retiredSeasonText(p));
        p.getPerson().setRetiredSeason(1888);
        assertEquals("1888-89", PlayerDetailData.retiredSeasonText(p));
    }

    @Test
    void theCloseSeasonLetterListsTheRetired() {
        Player old = man(52);
        old.getPerson().setLastname("Veteran");
        sign(mine, old);
        sign(mine, man(25));
        world.engine.getContractManager().rollover(SEASON, LocalDateTime.of(1889, 5, 1, 4, 0));
        String body = null;
        for (Message m : world.game.getAllMessages()) {
            if (ContractManager.MESSAGE_CLOSE_SEASON.equals(m.getMessageType())) {
                body = m.getPlainTextMessage();
            }
        }
        assertNotNull(body);
        assertTrue(body.contains("Veteran (52)"), body);
        assertFalse(body.contains("{5}"), body);
        assertTrue(old.getPerson().isRetired());
    }
}
