package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;

/**
 * CAREER-06: the player's committee reacts when another club approaches him (match, grumble, wish well, by confidence,
 * fame and the club's means); showing the letter earns trust and may bring a counter-offer; the paper prints notable
 * approaches; an AI club counters for its own approached secretary by the same rule; no punishment for declining.
 */
@Tag("slow") // D111: 35 s, over the 2 s of a per-merge test
class CommitteeReactionTests extends JobGameTestBase {

    private static final BigDecimal SMALL = new BigDecimal("5.00");
    private static final BigDecimal HUGE = new BigDecimal("900000.00");

    private Club preston;
    private ClubCommittee committee;

    @BeforeEach
    void ownCommittee() {
        preston = game.getCurrentClub();
        committee = preston.getCommittee();
        assertNotNull(committee, "the player's club has a committee");
        owner.setReputation(80);
    }

    /** an approach from one of the AI clubs (the nth), at the given monthly wage */
    private JobOffer approach(int n, BigDecimal salary) {
        List<Club> others = new java.util.LinkedHashSet<>(game.getAllClubs()).stream().filter(c -> c != preston)
                .collect(Collectors.toList());
        Club club = others.get(n);
        JobOpening opening = jobs.createJobOpening(club, manager);
        if (opening == null) {
            opening = jobs.getOpenOpening(club, manager);
        }
        int confidence = committee.getConfidence();
        JobOffer offer = jobs.makeApproach(opening, owner, "approach_why_serving", preston.getName());
        assertNotNull(offer);
        // the paper may have heard of it already (a draw on the offer): start these tests from "he told nobody"
        offer.setSalary(salary);
        offer.setReported(false);
        offer.setReaction(null);
        committee.setConfidence(confidence);
        game.getAllMessages().removeIf(m -> CommitteeReaction.MSG_TYPE.equals(m.getMessageType()));
        return offer;
    }

    private Club offering(JobOffer offer) {
        return game.getClubById(jobs.getJobOpeningById(offer.getJobOpeningId()).getClubId());
    }

    private long lettersOfThisKind() {
        return game.getAllMessages().stream().filter(m -> CommitteeReaction.MSG_TYPE.equals(m.getMessageType())).count();
    }

    private Message lastLetter() {
        List<Message> all = game.getAllMessages().stream()
                .filter(m -> CommitteeReaction.MSG_TYPE.equals(m.getMessageType())).collect(Collectors.toList());
        return all.get(all.size() - 1);
    }

    @Test
    void theStateFollowsConfidenceFameAndMeans() {
        JobOffer small = approach(0, SMALL);
        committee.setConfidence(75);
        assertEquals(CommitteeReaction.MATCH, CommitteeReaction.stateOf(game, preston, owner, small.getSalary()),
                "trusted, known and the club can pay");
        owner.setReputation(40);
        assertEquals(CommitteeReaction.GRUMBLE, CommitteeReaction.stateOf(game, preston, owner, SMALL),
                "trusted but not known well enough to match for");
        owner.setReputation(80);
        committee.setConfidence(50);
        assertEquals(CommitteeReaction.GRUMBLE, CommitteeReaction.stateOf(game, preston, owner, SMALL),
                "middling confidence, a wage it can pay: it grumbles");
        assertEquals(CommitteeReaction.WISH_WELL, CommitteeReaction.stateOf(game, preston, owner, HUGE),
                "a poor club lets him go");
        committee.setConfidence(30);
        assertEquals(CommitteeReaction.WISH_WELL, CommitteeReaction.stateOf(game, preston, owner, SMALL),
                "a weak committee lets him go");
        committee.setConfidence(75);
        assertEquals(CommitteeReaction.GRUMBLE, CommitteeReaction.stateOf(game, preston, owner, HUGE),
                "a trusting committee that cannot pay grumbles, it does not wish him gone");
    }

    @Test
    void showingTheLetterMatchesWithACounterAndEarnsTrust() {
        committee.setConfidence(70);
        JobOffer offer = approach(0, SMALL);
        long before = lettersOfThisKind();
        assertTrue(jobs.showToCommittee(offer));
        assertTrue(offer.isShown());
        assertEquals(CommitteeReaction.MATCH, offer.getReaction());
        assertEquals(70 + CommitteeReaction.SHOW_TRUST, committee.getConfidence(), "a little trust");
        assertEquals(before + 1, lettersOfThisKind(), "the counter-offer letter");
        assertTrue(lastLetter().getPlainTextMessage().contains("£"), lastLetter().getPlainTextMessage());
        assertFalse(CommitteeReaction.reactionWhy(game, offer).isBlank(), "a why line");
        assertFalse(jobs.showToCommittee(offer), "once");
        assertEquals(70 + CommitteeReaction.SHOW_TRUST, committee.getConfidence());
    }

    @Test
    void showingWhenTheyGrumbleCountersOnlyWithConfidenceAndMeans() {
        committee.setConfidence(52);
        JobOffer counter = approach(0, SMALL);
        jobs.showToCommittee(counter);
        assertEquals(CommitteeReaction.GRUMBLE, counter.getReaction());
        assertTrue(lastLetter().getPlainTextMessage().contains("will match"), lastLetter().getPlainTextMessage());

        committee.setConfidence(45); // 47 after trust, below the counter's floor
        JobOffer none = approach(1, SMALL);
        jobs.showToCommittee(none);
        assertEquals(CommitteeReaction.GRUMBLE, none.getReaction());
        assertTrue(lastLetter().getPlainTextMessage().contains("cannot match"), lastLetter().getPlainTextMessage());
    }

    @Test
    void aWeakCommitteeWishesHimWellAndStillThanksHisHonesty() {
        committee.setConfidence(30);
        JobOffer offer = approach(0, SMALL);
        assertTrue(jobs.showToCommittee(offer));
        assertEquals(CommitteeReaction.WISH_WELL, offer.getReaction());
        assertTrue(lastLetter().getPlainTextMessage().contains("wish you well"));
        assertEquals(32, committee.getConfidence());
        // ROLL-FLOW: the why line reads as English ("They think Satisfied (3.5 stars) of you" did not)
        String why = CommitteeReaction.reactionWhy(game, offer);
        assertTrue(why.startsWith("Their opinion of you: " + CommitteeReaction.standingWords(32) + "."), why);
    }

    @Test
    void grumblingCostsTrustOnlyWhenHeKeptItQuietAndThePaperHeardOfIt() {
        committee.setConfidence(50);
        JobOffer offer = approach(0, SMALL);
        offer.setReaction(null);
        int quiet = committee.getConfidence();
        // the unreported approach has not cost him anything yet
        assertEquals(quiet, committee.getConfidence());
        CommitteeReaction.react(game, preston, owner, offering(offer), offer, false);
        assertEquals(CommitteeReaction.GRUMBLE, offer.getReaction());
        assertEquals(quiet - CommitteeReaction.GRUMBLE_COST, committee.getConfidence(), "a little dip");
        assertTrue(lastLetter().getPlainTextMessage().contains("would have liked to hear it from you"));
    }

    @Test
    void matchAndWishWellCostNothingWhenTheyLearnOfItThemselves() {
        committee.setConfidence(70);
        JobOffer match = approach(0, SMALL);
        match.setReaction(null);
        CommitteeReaction.react(game, preston, owner, offering(match), match, false);
        assertEquals(CommitteeReaction.MATCH, match.getReaction());
        assertEquals(70, committee.getConfidence());
        committee.setConfidence(30);
        JobOffer well = approach(1, SMALL);
        well.setReaction(null);
        CommitteeReaction.react(game, preston, owner, offering(well), well, false);
        assertEquals(CommitteeReaction.WISH_WELL, well.getReaction());
        assertEquals(30, committee.getConfidence());
    }

    @Test
    void thePaperHearsOfSomeApproachesAndOnlyThoseReactAtOnce() {
        committee.setConfidence(50);
        List<JobOffer> offers = new ArrayList<>();
        List<Club> others = new java.util.LinkedHashSet<>(game.getAllClubs()).stream().filter(c -> c != preston)
                .collect(Collectors.toList());
        for (int i = 0; i < 12; i++) {
            Club club = others.get(i);
            JobOpening opening = jobs.createJobOpening(club, manager);
            if (opening == null) {
                opening = jobs.getOpenOpening(club, manager);
            }
            // a fresh offer each time (the gap rule belongs to Approaches, not to this hook)
            JobOffer offer = jobs.makeApproach(opening, owner, "approach_why_serving", preston.getName());
            offer.setSalary(SMALL);
            offers.add(offer);
        }
        long reported = offers.stream().filter(JobOffer::isReported).count();
        assertTrue(reported > 0 && reported < offers.size(), "the paper hears of some: " + reported);
        for (JobOffer o : offers) {
            assertEquals(o.isReported(), o.getReaction() != null, "a reaction only when the paper reported it");
        }
        for (JobOffer o : offers) { // declining punishes nothing, reported or not
            int c = committee.getConfidence();
            jobs.rejectOffer(o);
            assertEquals(c, committee.getConfidence());
        }
    }

    @Test
    void theSameGameGivesTheSameLeaks() {
        String first = leaks();
        newJobGame();
        ownCommittee();
        assertEquals(first, leaks());
    }

    private String leaks() {
        StringBuilder sb = new StringBuilder();
        List<Club> others = new java.util.LinkedHashSet<>(game.getAllClubs()).stream().filter(c -> c != preston)
                .collect(Collectors.toList());
        for (int i = 0; i < 8; i++) {
            JobOpening opening = jobs.createJobOpening(others.get(i), manager);
            if (opening == null) {
                opening = jobs.getOpenOpening(others.get(i), manager);
            }
            JobOffer offer = jobs.makeApproach(opening, owner, "approach_why_serving", preston.getName());
            sb.append(offer.isReported() ? 'r' : '-').append(offer.getReaction());
        }
        return sb.toString();
    }

    @Test
    void anAiClubCountersForItsApproachedSecretaryByTheSameRule() {
        com.rndmodgames.futtoboru.data.Person man = new com.rndmodgames.futtoboru.data.Person();
        man.setReputation(80);
        // FIX-RED460: a club starts its first day within the means its votes read (stature seeded, wages refitted).
        // CAL-GATE88: with the 1888-89 crowds at their sourced size a club over its means is cut to them exactly (Derby,
        // 3,000 a match, has no room for a rise), so the rule is shown on the founder with the most room in its means
        java.time.LocalDate today = game.getGameDate().toLocalDate();
        int season = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(today);
        Club derby = null;
        BigDecimal room = BigDecimal.ZERO;
        for (String id : List.of("aston-villa", "wolverhampton-wanderers", "blackburn-rovers", "bolton-wanderers",
                "west-bromwich-albion", "accrington", "everton", "burnley", "derby-county", "notts-county", "stoke")) {
            Club c = aiClub(id);
            BigDecimal r = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.engagingMeans(game, c, season, today)
                    .subtract(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(c, false));
            if (r.compareTo(room) > 0) {
                room = r;
                derby = c;
            }
        }
        assertTrue(derby != null && room.compareTo(new BigDecimal("2")) > 0, "a founder has room in its means: " + room);
        derby.getCommittee().setConfidence(75);
        assertTrue(CommitteeReaction.aiCounters(game, derby, man, SMALL), "trusted: it matches and he stays");
        derby.getCommittee().setConfidence(45);
        assertFalse(CommitteeReaction.aiCounters(game, derby, man, SMALL), "a grumbling committee does not");
        derby.getCommittee().setConfidence(75);
        assertFalse(CommitteeReaction.aiCounters(game, derby, man, HUGE), "it cannot pay");
        assertNull(CommitteeReaction.stateOf(game, null, man, SMALL));
    }

    private Club aiClub(String dataId) {
        Club club = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getClubByDataId(dataId);
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(game, club,
                com.rndmodgames.futtoboru.game.Futtoboru.randomOf(application));
        return club;
    }
}
