package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** ER66-08: the club.dissolved op: an AI club folds, the player's club can be rescued or let go. */
class ClubDissolutionTests extends BaseTest {

    private static final LocalDate LETTER = LocalDate.of(1967, 4, 3);
    private static final LocalDate DAY = LocalDate.of(1967, 6, 7);

    private EngineTestWorld world;
    private Club doomed;
    private Club other;
    private EraProfile era;
    private MessageManager messages;

    private static final String BASELINE = "{\"date\":\"1888-09-08\",\"parameters\":{\"rules\":{\"x\":1}}}";

    private static String events(String clubId) {
        return "[{\"id\":\"test-fold\",\"kind\":\"authority\",\"authority\":\"press\",\"announced\":\"1967-06-07\","
                + "\"effective\":\"1967-06-07\",\"effects\":[],\"clubOps\":[{\"op\":\"club.dissolved\",\"club\":\""
                + clubId + "\",\"rescue\":{\"letter\":\"1967-04-03\",\"cost\":40000}}],"
                + "\"message\":{\"key\":\"era.scotland-1967-third-lanark\"}}]";
    }

    @BeforeEach
    void setUp() {
        world = new EngineTestWorld(application, 3);
        world.game.setGameStartDate(LocalDateTime.of(1966, 8, 1, 12, 0));
        world.game.setGameDate(LocalDateTime.of(1967, 3, 1, 12, 0));
        doomed = world.club(0);
        other = world.club(1);
        doomed.setDataId("test-doomed");
        other.setDataId("test-other");
        era = EraProfile.parse(BASELINE, List.of(events("test-doomed")));
        messages = world.engine.getMessageManager();
    }

    private void run(LocalDate from, LocalDate to) {
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            world.game.setGameDate(d.atTime(12, 0));
            ClubDissolution.daily(world.game, d, era, messages, null);
        }
    }

    private long count(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).count();
    }

    @Test
    void anAiClubFoldsOnItsDay() {
        // a fixture still to play against it, and a man on its books
        world.leagueMatch(other, doomed);
        int men = doomed.getPlayers().size();
        assertTrue(men > 0);
        run(LocalDate.of(1967, 6, 6), LocalDate.of(1967, 6, 6));
        assertNull(ClubDissolution.stateOf(world.game, "test-doomed"), "not before its day");
        assertTrue(world.league.getLeagueClubs().contains(doomed));

        run(DAY, DAY);
        assertEquals(ClubDissolution.FOLDED, ClubDissolution.stateOf(world.game, "test-doomed"));
        assertTrue(ClubDissolution.dissolved(world.game, doomed));
        assertFalse(world.league.getLeagueClubs().contains(doomed), "out of the league");
        assertEquals(2, world.league.getLeagueClubs().size());
        assertTrue(doomed.getPlayers().isEmpty(), "its men are off its books");
        assertEquals(men, world.game.getFreeAgents().size(), "and free agents");
        assertTrue(other.getScheduledMatches().isEmpty(), "its fixtures are dropped from the others' lists");
        assertEquals(1, count(ClubDissolution.MSG_DISSOLVED), "the news");
        assertEquals(0, count(ClubDissolution.MSG_RESCUE), "no rescue letter for an AI club");
        assertFalse(ContractManager.uniqueClubs(world.game).contains(doomed), "it signs no one");

        run(DAY.plusDays(1), DAY.plusDays(30));
        assertEquals(1, count(ClubDissolution.MSG_DISSOLVED), "once");
    }

    @Test
    void anAiFoldFreesItsSecretaryAndStaffWhoCanBeHiredLater() {
        com.rndmodgames.futtoboru.data.Profession sec = new com.rndmodgames.futtoboru.data.Profession();
        sec.setId(900L);
        sec.setDataId(com.rndmodgames.futtoboru.data.Profession.SECRETARY);
        com.rndmodgames.futtoboru.data.Profession mgr = new com.rndmodgames.futtoboru.data.Profession();
        mgr.setId(901L);
        mgr.setDataId(com.rndmodgames.futtoboru.data.Profession.MANAGER);
        Person a = staffer(doomed, sec, "Ann");
        Person b = staffer(doomed, mgr, "Bob");
        com.rndmodgames.futtoboru.data.jobs.JobOpening ad = new com.rndmodgames.futtoboru.data.jobs.JobOpening();
        ad.setClubId(doomed.getId());
        ad.setStatus(com.rndmodgames.futtoboru.data.jobs.JobStatus.OPEN);
        world.game.getActiveJobOpenings().add(ad);

        run(DAY, DAY);
        assertNull(doomed.getStaffId(900L), "secretary post vacated");
        assertNull(doomed.getStaffId(901L), "staff post vacated");
        assertNull(a.getCurrentClubId());
        assertNull(b.getCurrentClubId());
        assertEquals(com.rndmodgames.futtoboru.data.jobs.JobStatus.EXPIRED, ad.getStatus(), "its adverts lapse");
        assertTrue(new com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager(application).getVacantPositions(doomed)
                .isEmpty(), "a folded club advertises nothing");

        // free, they can be hired by another club
        var staffMgr = new com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager(application);
        staffMgr.hireStaff(other, sec, a);
        assertEquals(a.getId(), other.getStaffId(900L));
        assertEquals(other.getId(), a.getCurrentClubId());
    }

    private Person staffer(Club club, com.rndmodgames.futtoboru.data.Profession post, String name) {
        Person p = new Person();
        p.setId(world.game.getIdAllocator().nextId());
        p.setName(name);
        p.setLastname("Staff");
        p.setPrimaryProfession(post);
        p.setCurrentClubId(club.getId());
        world.game.getAllPersons().add(p);
        club.setStaffId(post.getId(), p.getId());
        return p;
    }

    @Test
    void theOpWorksForAnyClubIdAndDate() {
        era = EraProfile.parse(BASELINE, List.of(events("test-other")));
        run(LocalDate.of(1967, 6, 7), DAY);
        assertTrue(ClubDissolution.dissolved(world.game, other));
        assertFalse(ClubDissolution.dissolved(world.game, doomed));
        assertTrue(world.league.getLeagueClubs().contains(doomed));
    }

    @Test
    void aFoldBeforeTheGameBeganIsHistory() {
        world.game.setGameStartDate(LocalDateTime.of(1968, 8, 1, 12, 0));
        run(DAY, DAY);
        assertNull(ClubDissolution.stateOf(world.game, "test-doomed"));
        assertTrue(world.league.getLeagueClubs().contains(doomed));
    }

    @Test
    void aSeasonGeneratedAfterTheFoldNeverSeatsItAgain() {
        run(DAY, DAY);
        world.league.getLeagueClubs().add(doomed); // a roll call naming it from an old table
        ClubDissolution.purge(world.game, world.league);
        assertFalse(world.league.getLeagueClubs().contains(doomed));
    }

    /** the player is the secretary of the doomed club */
    private Person playerAt(Club club) {
        Person me = new Person();
        me.setId(world.game.getIdAllocator().nextId());
        me.setName("Ann");
        me.setLastname("Secretary");
        me.setCurrentClubId(club.getId());
        world.game.getAllPersons().add(me);
        world.game.setOwner(me);
        ClubCommittee c = new ClubCommittee();
        c.setSecretaryId(me.getId());
        club.setCommittee(c);
        return me;
    }

    private Message rescueLetter() {
        return world.game.getAllMessages().stream().filter(m -> ClubDissolution.MSG_RESCUE.equals(m.getMessageType()))
                .findFirst().orElse(null);
    }

    @Test
    void thePlayersClubIsOfferedARescueAndAcceptingKeepsIt() {
        playerAt(doomed);
        doomed.setClubBalance(new BigDecimal("-500"));
        run(LETTER, LETTER);
        Message letter = rescueLetter();
        assertNotNull(letter, "a letter in spring");
        assertEquals(ClubDissolution.PENDING, ClubDissolution.stateOf(world.game, "test-doomed"));
        ClubDissolution.Offer offer = ClubDissolution.offerOf(world.game, era, letter);
        assertEquals(0, offer.pounds().compareTo(new BigDecimal("40000")), "the placeholder price or the debt, the dearer");
        assertTrue(ClubDissolution.canAnswer(world.game, letter));

        BigDecimal before = doomed.getClubBalance();
        ClubDissolution.answer(world.game, era, letter, true, null);
        assertEquals(ClubDissolution.RESCUED, ClubDissolution.stateOf(world.game, "test-doomed"));
        assertTrue(doomed.getClubBalance().compareTo(before) < 0, "the price is booked");
        assertFalse(ClubDissolution.canAnswer(world.game, letter));

        run(LETTER.plusDays(1), DAY.plusDays(10));
        assertTrue(world.league.getLeagueClubs().contains(doomed), "the club lives on");
        assertEquals(0, count(ClubDissolution.MSG_DISSOLVED));
        assertEquals(doomed.getId(), world.game.getOwner().getCurrentClubId(), "he keeps his post");
    }

    @Test
    void refusingEndsTheTenureLikeASackingAndTheClubFolds() {
        Person me = playerAt(doomed);
        run(LETTER, LETTER);
        Message letter = rescueLetter();
        ClubDissolution.answer(world.game, era, letter, false, null);
        assertEquals(ClubDissolution.REFUSED, ClubDissolution.stateOf(world.game, "test-doomed"));
        assertNull(me.getCurrentClubId(), "a job seeker, as after a dismissal");
        assertTrue(world.game.careerRecord().getDismissedBy().contains(doomed.getId()), "on the record as a sacking");
        assertTrue(world.league.getLeagueClubs().contains(doomed), "still playing until its day");

        run(LETTER.plusDays(1), DAY);
        assertTrue(ClubDissolution.dissolved(world.game, doomed));
        assertFalse(world.league.getLeagueClubs().contains(doomed));
    }

    @Test
    void noAnswerByTheDayIsARefusal() {
        Person me = playerAt(doomed);
        run(LETTER, DAY);
        assertNull(me.getCurrentClubId());
        assertTrue(ClubDissolution.dissolved(world.game, doomed));
        assertFalse(ClubDissolution.canAnswer(world.game, rescueLetter()));
    }

    @Test
    void aClubThePlayerDoesNotRunGetsNoLetterEvenWhenHeRunsAnother() {
        playerAt(other);
        run(LETTER, DAY);
        assertNull(rescueLetter());
        assertTrue(ClubDissolution.dissolved(world.game, doomed));
        assertNotNull(world.game.getOwner().getCurrentClubId(), "his own club is untouched");
        SaveGame g = world.game;
        assertEquals(other.getId(), g.getOwner().getCurrentClubId());
    }
}
