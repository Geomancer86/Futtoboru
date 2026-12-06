package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCOT-PRO: the Scotch professors lever. An English club sends a man north for a Scot of a Scottish club while the SFA
 * bars professionals (to May 1893): expenses at once, a seeded answer on the day (refused, kept by his club's
 * under-the-counter job, or signed and barred by the SFA), letters, the AI on both sides.
 */
class ScotchProfessorsTests extends BaseTest {

    static final LocalDateTime JAN_1891 = LocalDateTime.of(1891, 1, 5, 4, 0); // a Monday
    static final Position[] SHAPE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.FULL_BACK, Position.HALF_BACK,
            Position.CENTRE_FORWARD };

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private static Player man(long id, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("Jock");
        person.setLastname("M" + id);
        person.setCountry(country("scotland"));
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(SHAPE[(int) (id % 100 % SHAPE.length)]);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    private static Club club(long id, String country, int men, float level) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setCountry(country(country));
        c.setClubBalance(new BigDecimal("500"));
        for (int i = 0; i < men; i++) {
            Player p = man(id * 100 + i, level);
            c.getPlayers().add(p);
            PlayerContract pc = new PlayerContract(p.getId(), id, 12);
            pc.setSeason(1890);
            pc.setWeeklyWage(BigDecimal.ZERO);
            pc.setIsActive(true);
            c.addPlayerContract(pc);
        }
        return c;
    }

    /** a game where the player runs {@code mine}, with the other clubs in the world */
    private static SaveGame game(Club mine, Club... others) {
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        clubs.addAll(List.of(others));
        g.setAllClubs(clubs);
        g.setGameDate(JAN_1891);
        g.setContractsSeason(1890);
        return g;
    }

    @Test
    void theLeverIsOpenUntilScotlandAllowsProfessionals() {
        assertTrue(ScotchProfessors.season(LocalDate.of(1890, 9, 1)));
        assertTrue(ScotchProfessors.season(LocalDate.of(1893, 4, 30)));
        assertFalse(ScotchProfessors.season(LocalDate.of(1893, 6, 1)), "Scotland legalised professionalism, May 1893");
        Club eng = club(1, "england", 14, 10f);
        Club scot = club(2, "scotland", 14, 15f);
        SaveGame g = game(eng, scot);
        assertEquals(ScotchProfessors.CLOSED, ScotchProfessors.whyNot(g, eng, scot.getPlayers().get(0), scot,
                LocalDate.of(1893, 6, 1)));
        assertEquals(ScotchProfessors.NOT_ENGLISH, ScotchProfessors.whyNot(g, scot, eng.getPlayers().get(0), eng,
                JAN_1891.toLocalDate()));
    }

    @Test
    void anEnglishClubSendsAManNorthAndPaysTheExpenses() {
        Club eng = club(1, "england", 14, 10f);
        Club scot = club(2, "scotland", 14, 15f);
        SaveGame g = game(eng, scot);
        RandomSource root = RandomSource.seeded(7L);
        List<ScotchProfessors.Target> targets = ScotchProfessors.targets(g, eng, root);
        assertEquals(14, targets.size(), "every man of the Scottish club, none of ours");
        Player p = targets.get(0).player();
        BigDecimal before = eng.getClubBalance();

        assertEquals(ScotchProfessors.SENT, ScotchProfessors.approach(g, eng, p, scot, JAN_1891, root));

        assertEquals(0, before.subtract(eng.getClubBalance()).compareTo(Shortlists.pounds(ScotchProfessors.EXPENSES_PENCE)),
                "the expenses are paid at once");
        ScotchApproach a = ScotchProfessors.openFor(g, p);
        assertNotNull(a);
        long days = a.getDue().toLocalDate().toEpochDay() - JAN_1891.toLocalDate().toEpochDay();
        assertTrue(days >= ScotchProfessors.ANSWER_MIN_DAYS && days <= ScotchProfessors.ANSWER_MAX_DAYS);
        assertEquals(ScotchProfessors.BUSY, ScotchProfessors.approach(g, eng, p, scot, JAN_1891, root),
                "one journey per man");
        assertEquals(13, ScotchProfessors.targets(g, eng, root).size(), "a man already sought is not listed");
    }

    @Test
    void theAnswersAreSeededAndEveryOutcomeHappens() {
        Set<String> seen = new HashSet<>();
        for (long seed = 1; seed <= 40; seed++) {
            String first = outcome(seed);
            assertEquals(first, outcome(seed), "same seed, same answer");
            seen.add(first);
        }
        assertTrue(seen.contains(ScotchApproach.SIGNED), "some come south: " + seen);
        assertTrue(seen.contains(ScotchApproach.KEPT), "some are kept by a job: " + seen);
        assertTrue(seen.contains(ScotchApproach.REFUSED), "some fear the ban: " + seen);
    }

    private String outcome(long seed) {
        Club eng = club(1, "england", 14, 10f);
        Club scot = club(2, "scotland", 14, 15f);
        SaveGame g = game(eng, scot);
        RandomSource root = RandomSource.seeded(seed);
        Player p = scot.getPlayers().get(3);
        ScotchProfessors.approach(g, eng, p, scot, JAN_1891, root);
        ScotchApproach a = ScotchProfessors.openFor(g, p);
        ScotchProfessors.resolve(g, a.getDue(), root);
        assertFalse(a.isOpen());
        boolean letter = g.getAllMessages().stream()
                .anyMatch(m -> ScotchProfessors.MSG_OUTCOME.equals(m.getMessageType()));
        assertTrue(letter, "the player's club hears the outcome by letter");
        if (ScotchApproach.SIGNED.equals(a.getStatus())) {
            assertTrue(eng.getPlayers().contains(p) && !scot.getPlayers().contains(p), "he came south");
            PlayerContract c = eng.getContractForPlayer(p.getId());
            assertNotNull(c);
            assertFalse(c.isAmateur(), "on professional forms");
            assertEquals(a.getOfferedPence(), Signings.pence(c.getWeeklyWage()));
            assertTrue(Bars.sfaBarred(p), "the SFA bars him");
            assertTrue(ScotchProfessors.barred(scot, p, a.getDue().toLocalDate()), "no Scottish club may take him");
            assertFalse(ScotchProfessors.barred(scot, p, LocalDate.of(1893, 6, 1)), "until Scotland allows professionals");
        } else {
            assertTrue(scot.getPlayers().contains(p));
            assertFalse(Bars.sfaBarred(p));
        }
        return a.getStatus();
    }

    @Test
    void aHumanScottishClubIsWarnedAndMayFindHimAJob() {
        Club scot = club(2, "scotland", 14, 15f);
        Club eng = club(1, "england", 14, 10f);
        SaveGame g = game(scot, eng);
        RandomSource root = RandomSource.seeded(3L);
        Player p = scot.getPlayers().get(2);
        ScotchApproach a = ScotchProfessors.make(g, eng, p, scot, 600, JAN_1891, root);
        Message notice = null;
        for (Message m : g.getAllMessages()) {
            if (ScotchProfessors.MSG_NOTICE.equals(m.getMessageType())) {
                notice = m;
            }
        }
        assertNotNull(notice, "the Scottish secretary hears of it");
        assertEquals(a, ScotchProfessors.ofLetter(g, notice.getId()));
        BigDecimal before = scot.getClubBalance();
        ScotchProfessors.counter(g, a, true, JAN_1891);
        assertEquals(0, before.subtract(scot.getClubBalance()).compareTo(Shortlists.pounds(ScotchProfessors.JOB_PENCE)),
                "the job costs the club");
        ScotchProfessors.counter(g, a, false, JAN_1891);
        assertTrue(a.getCounter(), "the first answer stands");
        ScotchProfessors.resolve(g, a.getDue(), root);
        assertFalse(a.isOpen());
    }

    @Test
    void aScottishAiClubThatCannotSpareHimAlwaysKeepsHimUnlessHeFearsTheBan() {
        for (long seed = 1; seed <= 20; seed++) {
            Club eng = club(1, "england", 14, 10f);
            Club scot = club(2, "scotland", 11, 15f); // eleven men: none to spare
            Club other = club(3, "england", 14, 10f);
            SaveGame g = game(other, eng, scot);
            RandomSource root = RandomSource.seeded(seed);
            Player p = scot.getPlayers().get(5);
            ScotchApproach a = ScotchProfessors.make(g, eng, p, scot, 600, JAN_1891, root);
            ScotchProfessors.resolve(g, a.getDue(), root);
            assertTrue(ScotchApproach.KEPT.equals(a.getStatus()) || ScotchApproach.REFUSED.equals(a.getStatus()),
                    "seed " + seed + ": " + a.getStatus());
            assertTrue(scot.getPlayers().contains(p));
        }
    }

    @Test
    void englishAiClubsSendMenNorthOnMondays() {
        Club mine = club(9, "england", 14, 10f);
        Club scot = club(2, "scotland", 14, 15f);
        List<Club> ai = new ArrayList<>();
        for (long id = 10; id < 40; id++) {
            Club c = club(id, "england", 12, 10f);
            c.setClubBalance(new BigDecimal("5000"));
            ai.add(c);
        }
        List<Club> others = new ArrayList<>(ai);
        others.add(scot);
        SaveGame g = game(mine, others.toArray(new Club[0]));
        RandomSource root = RandomSource.seeded(11L);
        LocalDateTime monday = JAN_1891;
        for (int w = 0; w < 30 && g.getScotchApproaches().isEmpty(); w++) {
            ScotchProfessors.aiApproaches(g, monday.plusWeeks(w), root);
        }
        assertFalse(g.getScotchApproaches().isEmpty(), "an English AI club sends a man north");
        ScotchApproach a = g.getScotchApproaches().get(0);
        assertTrue(a.getClub() >= 10, "an AI club, not the player's");
        assertEquals(scot.getId(), a.getScotClub());
        assertNull(a.getLetter(), "no letter between AI clubs");
    }
}
