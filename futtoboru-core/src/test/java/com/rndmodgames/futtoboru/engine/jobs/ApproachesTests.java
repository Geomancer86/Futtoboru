package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.SecretaryMove;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * CAREER-03: a club with a vacant post writes to the player's secretary though he did not apply, when he is its pick;
 * he answers (accept, decline, ask for time); his old club's post is filled by the AI; AI clubs approach employed AI
 * secretaries too, under the weekly cap; the same seed gives the same letters and moves.
 */
@Tag("slow") // D111: 34 s, over the 2 s of a per-merge test
class ApproachesTests extends JobGameTestBase {

    private static final List<String> LEADING = List.of("Aston Villa", "Blackburn Rovers");
    private static final List<String> MIDDLING = List.of("Notts County", "Derby County", "Wolverhampton Wanderers",
            "Burnley");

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
        game.getCurrentClub().getCommittee().setStanding("small");
        game.getSecretaryMoves().clear();
    }

    private List<Club> aiClubsOfRank(int rank) {
        return new java.util.LinkedHashSet<>(game.getAllClubs()).stream()
                .filter(c -> c != game.getCurrentClub() && SecretaryMoves.rank(game, c) == rank)
                .collect(Collectors.toList());
    }

    private void dismissAt(Club club) {
        staff.leavePost(club, manager);
        jobs.updateJobOpenings();
    }

    private JobOffer approachOf(Club club) {
        for (JobOffer o : jobs.getPlayerOffers(owner)) {
            JobOpening job = jobs.getJobOpeningById(o.getJobOpeningId());
            if (o.isApproach() && job != null && job.getClubId().equals(club.getId())) {
                return o;
            }
        }
        return null;
    }

    @Test
    void anUnappliedSecretaryAtFitReputationIsWrittenTo() {
        owner.setReputation(90);
        Club derby = aiClubsOfRank(1).get(0);
        dismissAt(derby);

        JobOffer offer = approachOf(derby);
        assertNotNull(offer, "the vacant club weighs him though he did not apply");
        assertTrue(offer.isApproach());
        assertNotNull(offer.getWhyKey());
        assertFalse(JobManager.approachWhy(offer).isBlank(), "a why line");
        assertTrue(offer.getSalary().signum() > 0 && offer.getContractLengthMonths() > 0, "wage and terms");
        assertNull(derby.getStaffId(manager.getId()), "the post waits for his answer");
        assertTrue(game.getSecretaryMoves().isEmpty(), "no AI man took it meanwhile");
        Message letter = game.getAllMessages().stream().filter(m -> "JOB_OFFER".equals(m.getMessageType()))
                .findFirst().orElseThrow();
        assertTrue(letter.getPlainTextMessage().contains(derby.getName()) && letter.getPlainTextMessage().contains("£"),
                letter.getPlainTextMessage());
        assertTrue(jobs.getPlayerApplications(owner).isEmpty(), "he never applied");
    }

    @Test
    void belowFitReputationIsNotWrittenTo() {
        owner.setReputation(30);
        dismissAt(aiClubsOfRank(1).get(0));
        dismissAt(aiClubsOfRank(2).get(0));
        assertTrue(jobs.getPlayerOffers(owner).isEmpty());
        owner.setReputation(50); // the default is not enough for a bigger club's pick either
        dismissAt(aiClubsOfRank(1).get(1));
        assertTrue(jobs.getPlayerOffers(owner).isEmpty());
        owner.setReputation(55); // short of a leading club's minimum of 60, and of its pick plus the margin
        dismissAt(aiClubsOfRank(2).get(1));
        assertTrue(jobs.getPlayerOffers(owner).isEmpty(), "reputation is short of a leading club's minimum");
    }

    @Test
    void acceptingMovesHimAndTheOldClubFillsItsPost() {
        owner.setReputation(90);
        Club preston = game.getCurrentClub();
        Club derby = aiClubsOfRank(1).get(0);
        dismissAt(derby);
        JobOffer offer = approachOf(derby);
        assertTrue(jobs.acceptOffer(offer));

        assertSame(derby, game.getCurrentClub());
        assertEquals(owner.getId(), derby.getStaffId(manager.getId()));
        assertEquals(preston.getId(), owner.getPreviousClubId());
        assertNull(preston.getStaffId(manager.getId()), "his old post is vacant");
        passDays(1);
        assertEquals(1, openOpenings(preston, manager).size() + (preston.getStaffId(manager.getId()) != null ? 1 : 0),
                "advertised or already filled");
        passDays(JobConstants.JOB_OPENING_MAX_DEADLINE_DAYS + 2);
        assertNotNull(preston.getStaffId(manager.getId()), "an AI man fills it");
        assertTrue(game.getAllPersons().contains(staff.getPersonById(preston.getStaffId(manager.getId()))));
        assertTrue(!owner.getId().equals(preston.getStaffId(manager.getId())));
    }

    @Test
    void decliningPunishesNothingAndTheClubDoesNotWriteAgainForThePost() {
        owner.setReputation(90);
        Club derby = aiClubsOfRank(1).get(0);
        int confidence = game.getCurrentClub().getCommittee().getConfidence();
        dismissAt(derby);
        JobOffer offer = approachOf(derby);
        jobs.rejectOffer(offer);
        assertEquals(confidence, game.getCurrentClub().getCommittee().getConfidence(), "a refusal never punishes");
        passDays(JobConstants.OFFER_EXPIRATION_DAYS + 40);
        assertEquals(1, game.getPendingOffers().stream().filter(JobOffer::isApproach).count(), "no second letter for the post");
        assertNotNull(derby.getStaffId(manager.getId()), "the club appoints someone else");
        assertEquals(game.getCurrentClub().getId(), owner.getCurrentClubId());
    }

    @Test
    void askingForTimeMovesTheDeadlineOnce() {
        owner.setReputation(90);
        Club derby = aiClubsOfRank(1).get(0);
        dismissAt(derby);
        JobOffer offer = approachOf(derby);
        java.time.LocalDateTime first = offer.getExpirationDate();
        assertEquals(first.plusDays(JobConstants.OFFER_EXPIRATION_DAYS), jobs.askForTime(offer));
        assertNull(jobs.askForTime(offer), "once");
        passDays(JobConstants.OFFER_EXPIRATION_DAYS + 1);
        assertEquals(1, jobs.getPlayerOffers(owner).size(), "still open past the first deadline");
        assertTrue(jobs.acceptOffer(offer));
    }

    @Test
    void aSecondClubDoesNotWriteWithinTheSpell() {
        owner.setReputation(90);
        dismissAt(aiClubsOfRank(1).get(0));
        dismissAt(aiClubsOfRank(1).get(1));
        assertEquals(1, game.getPendingOffers().stream().filter(JobOffer::isApproach).count());
        passDays(Approaches.APPROACH_GAP_DAYS + 1);
        dismissAt(aiClubsOfRank(1).get(2));
        assertEquals(2, game.getPendingOffers().stream().filter(JobOffer::isApproach).count(), "later, another may");
    }

    @Test
    void aClubThatDismissedHimDoesNotWriteToHim() {
        owner.setReputation(90);
        Club derby = aiClubsOfRank(1).get(0);
        derby.getCommittee().getDismissedIds().add(owner.getId());
        dismissAt(derby);
        assertNull(approachOf(derby));
    }

    /** AI parity: vacant clubs write to employed AI secretaries who did not apply; the weekly cap holds */
    @Test
    void aiClubsApproachEmployedSecretariesUnderTheWeeklyCap() {
        owner.setReputation(0);
        // CAREER-07: a secretary's fame starts a few points either side of 50 by his background; this scenario is about
        // the approach rule, so the men of the middling clubs (the only ones who outweigh a leading club's pick) are fit
        for (Club club : aiClubsOfRank(1)) {
            com.rndmodgames.futtoboru.data.Person man = staff.getPersonById(club.getStaffId(manager.getId()));
            if (man != null) {
                man.setReputation(56);
            }
        }
        int approached = 0;
        for (int week = 0; week < 12; week++) {
            for (Club club : List.of(aiClubsOfRank(2).get(0), aiClubsOfRank(2).get(1), aiClubsOfRank(1).get(0),
                    aiClubsOfRank(1).get(1))) {
                staff.leavePost(club, manager);
            }
            jobs.updateJobOpenings();
            assertTrue(new SecretaryMoves(game, staff, jobs, Futtoboru.randomOf(application))
                    .movesInWeekOf(game.getGameDate()) <= SecretaryMoves.MOVES_PER_WEEK, "the cap of 3 a week");
            passDays(7);
        }
        for (SecretaryMove m : game.getSecretaryMoves()) {
            if (m.isApproached()) {
                approached++;
            }
        }
        assertTrue(approached > 0, "some moves began with the club writing to a man who held a post");
    }

    @Test
    void theSameSeedMakesTheSameApproachesAndMoves() {
        String first = signature();
        newJobGame();
        seatEveryAiClub();
        assertEquals(first, signature());
    }

    private String signature() {
        owner.setReputation(90);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            dismissAt(aiClubsOfRank(1).get(i));
            dismissAt(aiClubsOfRank(2).get(i % 2));
            passDays(10);
        }
        for (JobOffer o : game.getPendingOffers()) {
            sb.append("o").append(o.getJobOpeningId()).append(o.isApproach()).append(o.getStatus());
        }
        for (SecretaryMove m : game.getSecretaryMoves()) {
            sb.append("m").append(m.getPerson()).append(m.getToClub()).append(m.isApproached());
        }
        return sb.toString();
    }
}
