package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.SecretaryMove;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * JOB-02: AI secretaries change posts the way the player can. A vacant post draws a secretary of a club of lower
 * standing who weighs more than the club's own pick; his old post is advertised (held open) and filled the same way;
 * at most so many moves a week; the paper prints the move and a letter tells the player when it touches a club he
 * served; the same seed makes the same moves.
 */
@Tag("slow") // D111: 25 s, over the 2 s of a per-merge test
class SecretaryMovesTests extends JobGameTestBase {

    /** the standings the committees set for the season (a new game before the League's first table has none) */
    private static final List<String> LEADING = List.of("Aston Villa", "Blackburn Rovers");
    private static final List<String> MIDDLING = List.of("Notts County", "Derby County", "Wolverhampton Wanderers",
            "Burnley");

    /** every AI club has its standing and its secretary again (the base let them all go) */
    @BeforeEach
    void seatEveryAiClub() {
        for (Club club : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (club.getCommittee() != null) {
                club.getCommittee().setStanding(LEADING.contains(club.getName()) ? "leading"
                        : MIDDLING.contains(club.getName()) ? "middling" : "small");
            }
        }
        for (Club club : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (club != game.getCurrentClub() && club.getStaffId(manager.getId()) == null) {
                staff.appointCandidate(club, manager, Futtoboru.randomOf(application).fork("seat:" + club.getId()));
            }
        }
        jobs.updateJobOpenings();
        assertTrue(game.getSecretaryMoves().isEmpty(), "seating the clubs moves nobody");
        assertEquals(LEADING.size(), aiClubsOfRank(2).size());
        assertEquals(MIDDLING.size(), aiClubsOfRank(1).size());
    }

    private List<Club> aiClubsOfRank(int rank) {
        return new java.util.LinkedHashSet<>(game.getAllClubs()).stream()
                .filter(c -> c != game.getCurrentClub() && SecretaryMoves.rank(game, c) == rank)
                .collect(Collectors.toList());
    }

    private Person holder(Club club) {
        return staff.getPersonById(club.getStaffId(manager.getId()));
    }

    /** a leading club's secretary is dismissed (no advert): the jobs step offers the post to other clubs' men */
    private SecretaryMove dismissAt(Club club) {
        staff.leavePost(club, manager);
        int before = game.getSecretaryMoves().size();
        jobs.updateJobOpenings();
        return game.getSecretaryMoves().size() > before
                ? game.getSecretaryMoves().get(game.getSecretaryMoves().size() - 1) : null;
    }

    @Test
    void aVacancyDrawsABetterSecretaryAndHisOldPostIsAdvertised() {
        Club leading = aiClubsOfRank(2).get(0);
        SecretaryMove move = dismissAt(leading);

        assertNotNull(move, "a middling club's secretary weighs more than a stranger and applies");
        Club from = game.getClubById(move.getFromClub());
        assertEquals(leading.getId(), move.getToClub());
        assertTrue(SecretaryMoves.rank(game, from) < 2, "he comes from a club of lower standing");
        Person man = holder(leading);
        assertEquals(move.getPerson(), man.getId());
        assertEquals(leading.getId(), man.getCurrentClubId());
        assertTrue(SecretaryMoves.weighed(game, man, from) > SecretaryMoves.pickWeight(game, leading, null));
        assertNull(from.getStaffId(manager.getId()), "his old post is vacant");
        List<JobOpening> advert = openOpenings(from, manager);
        assertEquals(1, advert.size(), "and advertised");
        assertTrue(advert.get(0).isHeldOpen(), "held open: filled the same way at its deadline, the player may apply");
    }

    @Test
    void aSmallClubHasNobodyBelowItToDrawFrom() {
        Club small = aiClubsOfRank(0).get(0);
        assertNull(dismissAt(small));
    }

    @Test
    void theChainFillsTheOldPostAndStopsAtTheWeeklyLimit() {
        jobs.setSecretaryMovesPerWeek(1);
        List<Club> leading = aiClubsOfRank(2);
        assertTrue(leading.size() >= 2, "two leading clubs in 1888-89");
        staff.leavePost(leading.get(0), manager);
        staff.leavePost(leading.get(1), manager);
        jobs.updateJobOpenings();

        assertEquals(1, game.getSecretaryMoves().size(), "one move this week: the limit");
        SecretaryMove first = game.getSecretaryMoves().get(0);
        Club stopped = first.getToClub().equals(leading.get(0).getId()) ? leading.get(1) : leading.get(0);
        assertNull(stopped.getStaffId(manager.getId()), "the other post waits for its advert");
        assertEquals(1, openOpenings(stopped, manager).size());
        // that club appoints its own pick meanwhile (as StaffRoles would), so the chain is the only vacancy left
        staff.appointCandidate(stopped, manager, Futtoboru.randomOf(application).fork("test:" + stopped.getId()));

        // the old club's held advert reaches its deadline (weeks later): it draws from a club below it in turn
        Club middling = game.getClubById(first.getFromClub());
        JobOpening advert = openOpenings(middling, manager).get(0);
        passDays((int) ChronoUnit.DAYS.between(game.getGameDate(), advert.getApplicationDeadline()) + 1);

        assertNotNull(middling.getStaffId(manager.getId()), "the chain fills the old post");
        assertEquals(2, game.getSecretaryMoves().size(), "a second link of the chain");
        SecretaryMove second = game.getSecretaryMoves().get(1);
        assertEquals(middling.getId(), second.getToClub());
        assertEquals(0, SecretaryMoves.rank(game, game.getClubById(second.getFromClub())));
        assertEquals(middling.getId(), holder(middling).getCurrentClubId());
        assertTrue(openOpenings(game.getClubById(second.getFromClub()), manager).get(0).isHeldOpen());
        // a small club has nobody below it: at its own deadline it appoints its pick and the chain ends
        Club small = game.getClubById(second.getFromClub());
        JobOpening last = openOpenings(small, manager).get(0);
        passDays((int) ChronoUnit.DAYS.between(game.getGameDate(), last.getApplicationDeadline()) + 1);
        assertNotNull(small.getStaffId(manager.getId()));
        assertEquals(2, game.getSecretaryMoves().size(), "the chain ends at a small club");
    }

    @Test
    void aMoveFromAClubThePlayerServedSendsHimALetter() {
        Club leading = aiClubsOfRank(2).get(0);
        staff.leavePost(leading, manager);
        SecretaryMoves moves = jobs.secretaryMoves();
        String key = "test";
        int pick = SecretaryMoves.pickWeight(game, leading, null);
        Person man = moves.applicants(leading, manager, pick, key).get(0);
        Club from = game.getClubById(man.getCurrentClubId());
        owner.setPreviousClubId(from.getId());

        assertEquals(man, moves.fill(leading, manager, pick, key), "the same streams, the same man");

        List<Message> letters = game.getAllMessages().stream()
                .filter(m -> SecretaryMoves.MSG_TYPE.equals(m.getMessageType())).collect(Collectors.toList());
        assertEquals(1, letters.size());
        String body = letters.get(0).getPlainTextMessage();
        assertTrue(body.startsWith(LanguageModLoader.format("secretary_move_line", SecretaryMoves.surname(man),
                from.getName(), leading.getName())), body);
        assertTrue(body.contains(LanguageModLoader.format("secretary_move_why_former", from.getName())), body);
        assertFalse(letters.get(0).getTitle().contains("{"), letters.get(0).getTitle());
    }

    @Test
    void aMoveBetweenClubsThatDoNotTouchThePlayerSendsNoLetter() {
        Club leading = aiClubsOfRank(2).get(0);
        SecretaryMove move = dismissAt(leading);
        assertNotNull(move);
        SecretaryMoves moves = jobs.secretaryMoves();
        boolean touches = moves.isRival(game.getClubById(move.getFromClub())) || moves.isRival(leading);
        long letters = game.getAllMessages().stream().filter(m -> SecretaryMoves.MSG_TYPE.equals(m.getMessageType()))
                .count();
        assertEquals(touches ? 1 : 0, letters);
    }

    @Test
    void theSameSeedMakesTheSameMoves() {
        String first = movesOfAWeek();
        newJobGame();
        seatEveryAiClub();
        assertEquals(first, movesOfAWeek());
    }

    private String movesOfAWeek() {
        for (Club club : aiClubsOfRank(2)) {
            staff.leavePost(club, manager);
        }
        for (Club club : aiClubsOfRank(1)) {
            staff.leavePost(club, manager);
        }
        jobs.updateJobOpenings();
        passDays(JobConstants.JOB_OPENING_MAX_DEADLINE_DAYS + 1);
        assertFalse(game.getSecretaryMoves().isEmpty());
        return game.getSecretaryMoves().stream().map(m -> m.getPerson() + ":" + m.getFromClub() + ">" + m.getToClub()
                + "@" + m.getDate().toLocalDate()).collect(Collectors.joining(","));
    }

}
