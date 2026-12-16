package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-1892b: the 1892 annual meeting with a stubbed era (the League grows 14 to 16 and forms a Second Division of 12;
 * the Cup holder is excused). Ballot one fills the First as every year; ballot two fills the Second from ballot-one
 * losers who kept the clause (failed members first). D17: the candidates are the save's own clubs, nothing real is read.
 * Hand-built world: a 14-club League (clubs 0-13, best first), keen outsiders after it.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class SecondDivisionBallotTests extends BaseTest {

    private static final int MEMBERS = 14;

    private EngineTestWorld world;
    private CompetitionEdition season;

    /** The 1891-92 season over, {@code outsiders} keen clubs outside; {@code split} the era's word on 1892-93. */
    private void build(long seed, int outsiders, Divisions split, Long cupHolder) {
        world = new EngineTestWorld(new Futtoboru(seed), MEMBERS + outsiders);
        world.league.setName("Football League");
        world.league.setDataId("football-league");
        world.league.getLeagueClubs().removeAll(world.clubs.subList(MEMBERS, MEMBERS + outsiders));
        rm().setRules(l -> new ReElectionRule(4, 1888, 1900, 7));
        if (split != null) {
            rm().setSizes((l, d) -> 16);
            rm().setDivisions((l, d) -> split);
            rm().setCupHolder(year -> cupHolder);
        }
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Football League 1891-92");
        season.setStartDate(LocalDateTime.of(1891, 9, 5, 0, 0));
        season.setEndDate(LocalDateTime.of(1892, 4, 23, 0, 0));
        for (int i = 0; i < MEMBERS; i++) {
            season.getParticipantClubsIds().add(world.club(i).getId());
            Club c = world.club(i);
            int points = 40 - 3 * i;
            c.setMatchesPlayed(26);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(26 - points / 2 - points % 2);
            c.setGoalsScored(50 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        world.league.getEditions().add(season);
        for (int i = MEMBERS; i < MEMBERS + outsiders; i++) {
            Club c = world.club(i);
            c.getStadium().setCapacity(20000);
            c.setClubBalance(new BigDecimal("1500"));
        }
        for (Club c : world.clubs) {
            ClubCommittee committee = new ClubCommittee();
            committee.setConfidence(50);
            c.setCommittee(committee);
        }
        world.game.setGameDate(LocalDateTime.of(1892, 4, 24, 12, 0));
    }

    private ReElectionManager rm() {
        return world.authorityManager.getReElectionManager();
    }

    private ReElection open() {
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote, "opened at the end of the season");
        return vote;
    }

    private void meet(ReElection vote) {
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(vote.isHeld(), "the meeting was held");
    }

    private void owner(Club club) {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }

    private List<Message> letters(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).toList();
    }

    private Message applyLetter() {
        List<Message> l = letters(ReElectionManager.MSG_APPLY);
        assertEquals(1, l.size(), "one Apply? letter");
        return l.get(0);
    }

    /** The weakest outsiders: no money, a small ground (their case is poor, they mostly lose ballot one). */
    private void weaken(Club c) {
        c.getStadium().setCapacity(2000);
        c.setClubBalance(BigDecimal.ZERO);
    }

    // ----------------------------------------------------------------------------------------------- ballots

    @Test
    void twoBallotsFillSixteenThenTwelveFromTheSavesOwnClubs() {
        int sixteen = 0;
        for (long seed = 1; seed <= 4; seed++) {
            build(seed, 20, new Divisions(12, false), null);
            ReElection vote = open();
            assertEquals(Integer.valueOf(12), vote.getSecondPlaces());
            assertEquals(4, vote.getRetiringIds().size(), "the bottom four retire");
            assertEquals(6, vote.getPlaces(), "16 less the 10 who sit on");
            // a few applicants strike out the clause (seeded AI choice) and the test adds two more weak ones
            List<Long> firstOnly = new ArrayList<>();
            for (int i = vote.getApplicantIds().size() - 1; i >= 0 && firstOnly.size() < 2; i--) {
                Long id = vote.getApplicantIds().get(i);
                weaken(world.game.getClubById(id));
                vote.setFirstOnly(id, true);
                firstOnly.add(id);
            }
            meet(vote);

            List<Long> elected = vote.getElectedIds();
            assertEquals(Math.min(6, vote.candidates().size()), elected.size(), "seed " + seed);
            int members = world.league.getLeagueClubs().size();
            assertEquals(10 + elected.size(), members, "seed " + seed);
            if (members == 16) {
                sixteen++;
            }

            // ballot two: every ballot-one loser who kept the clause, failed members first; First-only losers out
            List<Long> second = vote.getSecondCandidateIds();
            boolean applicantsStarted = false;
            for (Long id : second) {
                boolean member = vote.getRetiringIds().contains(id);
                assertFalse(member && applicantsStarted, "failed members stand first: " + second);
                applicantsStarted |= !member;
                assertFalse(elected.contains(id), "a club elected to the First is not on the second ballot");
                assertFalse(vote.getFirstOnlyIds().contains(id), "a First-only club is not on the second ballot");
            }
            for (Long id : vote.candidates()) {
                if (!elected.contains(id)) {
                    boolean member = vote.getRetiringIds().contains(id);
                    assertEquals(member || !vote.getFirstOnlyIds().contains(id), second.contains(id),
                            "loser " + id + " flows to ballot two only with the clause (seed " + seed + ")");
                }
            }
            assertTrue(firstOnly.stream().anyMatch(id -> !elected.contains(id)), "a First-only club lost (seed " + seed + ")");
            assertEquals(Math.min(12, second.size()), vote.getSecondElectedIds().size(), "seed " + seed);
            assertTrue(second.containsAll(vote.getSecondElectedIds()));
            assertEquals(second.size(), vote.getSecondVotes().size());
            assertEquals(members * Math.min(12, second.size()),
                    vote.getSecondVotes().stream().mapToInt(Integer::intValue).sum(),
                    "the new First Division votes, each names as many as there are chairs (seed " + seed + ")");
            assertEquals(vote.getSecondElectedIds(), ReElectionManager.secondDivisionElected(world.league, 1891));

            // D17: every club in either division is one of the save's own (members or applicants)
            Set<Long> save = new HashSet<>();
            world.clubs.forEach(c -> save.add(c.getId()));
            assertTrue(save.containsAll(vote.getSecondElectedIds()));

            // the AGM record says what ballot two made of a failed member; the paper prints both ballots
            for (Long id : vote.getRetiringIds()) {
                if (!elected.contains(id)) {
                    AnnualMeetingRecord r = AnnualMeeting.find(world.game, id, 1891);
                    assertNotNull(r);
                    assertEquals(Integer.valueOf(12), r.getSecondDivisionClubs());
                    boolean in = vote.getSecondElectedIds().contains(id);
                    assertEquals(in ? AnnualMeetingRecord.VOTE_ELECTED : AnnualMeetingRecord.VOTE_OUT, r.getSecondBallot());
                    assertEquals(in ? Integer.valueOf(2) : null, r.nextDivision());
                    assertNotNull(r.getSecondVotesFor());
                }
            }
            String report = letters(ReElectionManager.MSG_MEETING).get(0).getPlainTextMessage();
            assertTrue(report.contains("Second Division ballot (12 chairs)"), report);
            assertTrue(letters(ReElectionManager.MSG_CALL).get(0).getPlainTextMessage()
                    .contains(LanguageModLoader.format("msg_reelection_second_places", 12)));

            // saved additively and read back
            String text = SaveCodec.encode(world.game, "lg1892b", world.game.getGameDate());
            ReElection back = SaveCodec.decode(text).getGame().getMainAuthority().getLeagues().get(0).getEditions().get(0)
                    .getReElection();
            assertEquals(vote.getSecondElectedIds(), back.getSecondElectedIds());
            assertEquals(vote.getFirstOnlyIds(), back.getFirstOnlyIds());
        }
        assertTrue(sixteen > 0, "with twenty keen outsiders the First reaches sixteen on some seed");
    }

    @Test
    void theCupHolderInTheBottomFourIsExcusedAndNotReplaced() {
        build(2, 10, new Divisions(12, true), null);
        Long holder = world.club(12).getId(); // 13th of 14
        rm().setCupHolder(year -> year == 1891 ? holder : null);
        ReElection vote = open();
        assertEquals(holder, vote.getCupHolderExcusedId());
        assertEquals(List.of(world.club(10).getId(), world.club(11).getId(), world.club(13).getId()),
                vote.getRetiringIds(), "the other three retire; the 10th does not take its turn");
        assertEquals(5, vote.getPlaces(), "1892: 3 retiring + 2 new");
        assertTrue(letters(ReElectionManager.MSG_CALL).get(0).getPlainTextMessage()
                .contains(LanguageModLoader.format("msg_reelection_cup_holder_excused", world.club(12).getName())));
        meet(vote);
        assertTrue(world.league.getLeagueClubs().contains(world.club(12)), "the holder sits on");

        // the holder outside the bottom four: nobody is excused
        build(2, 10, new Divisions(12, true), null);
        Long top = world.club(0).getId();
        rm().setCupHolder(year -> top);
        assertNull(open().getCupHolderExcusedId());
        assertEquals(4, season.getReElection().getRetiringIds().size());
    }

    @Test
    void aFinalPlayedAfterTheLeagueClosesStillExcusesTheTrueHolderAtTheMeeting() {
        // FIX-SOAK3: the vote opens before the Cup final; the holder is known only by the meeting
        build(2, 10, new Divisions(12, true), null);
        Long[] holder = { null };
        rm().setCupHolder(year -> year == 1891 ? holder[0] : null);
        ReElection vote = open();
        assertNull(vote.getCupHolderExcusedId(), "no holder yet when the League closes");
        assertEquals(4, vote.getRetiringIds().size());
        assertEquals(6, vote.getPlaces());
        holder[0] = world.club(12).getId(); // 13th of 14 wins the final (or its replay) after the League closed
        meet(vote);
        assertEquals(holder[0], vote.getCupHolderExcusedId());
        assertEquals(List.of(world.club(10).getId(), world.club(11).getId(), world.club(13).getId()),
                vote.getRetiringIds(), "the other three retire; the 10th does not take its turn");
        assertTrue(world.league.getLeagueClubs().contains(world.club(12)), "the holder sits on");
    }

    @Test
    void theCupHolderIsTheFaCupEditionsChampions() {
        build(1, 0, null, null);
        Competition cup = new Competition();
        cup.setId(world.game.getIdAllocator().nextId());
        cup.setDataId("fa-cup");
        cup.setName("FA Cup");
        for (int year = 1890; year <= 1891; year++) {
            CompetitionEdition e = new CompetitionEdition();
            e.setId(world.game.getIdAllocator().nextId());
            e.setStartDate(LocalDateTime.of(year, 10, 1, 0, 0));
            e.setChampionsId(world.club(year - 1880).getId());
            cup.getEditions().add(e);
        }
        world.game.getAllCups().add(cup);
        assertEquals(world.club(11).getId(), ReElectionManager.cupHolderOf(world.game, 1891));
        assertEquals(world.club(10).getId(), ReElectionManager.cupHolderOf(world.game, 1890));
        assertNull(ReElectionManager.cupHolderOf(world.game, 1889));
    }

    // --------------------------------------------------------------------------------------- the player's letter

    @Test
    void thePlayersThreeAnswersAndTheCommitteesDefault() {
        String[] answers = { ReElection.APPLY, ReElection.FIRST_ONLY, ReElection.DECLINE, null };
        int lostApply = 0;
        int lostFirstOnly = 0;
        for (long seed = 1; seed <= 4; seed++) {
            for (String answer : answers) {
                build(seed, 14, new Divisions(12, false), null);
                Club own = world.club(MEMBERS); // a good case: the committee would apply
                owner(own);
                ReElection vote = open();
                Message letter = applyLetter();
                String text = letter.getPlainTextMessage();
                assertTrue(text.contains(LanguageModLoader.getValue("msg_reelection_apply_first_only_why")),
                        "the Liverpool gamble is explained: " + text);
                assertTrue(text.contains("Second Division ballot"), "chances for the Second in words and stars: " + text);
                assertEquals(ReElection.APPLY, vote.getOwnDefault(), "no reply: First, else Second");
                assertTrue(text.contains(LanguageModLoader.getValue("msg_reelection_apply_default_two")));
                if (answer != null) {
                    assertTrue(ReElectionManager.answer(world.game, letter, answer), answer);
                }
                weaken(own); // a poor spring after the letter: the club may now lose ballot one
                meet(vote);
                Long id = own.getId();
                boolean standing = vote.candidates().contains(id);
                assertEquals(!ReElection.DECLINE.equals(answer), standing, "answer " + answer);
                assertEquals(ReElection.FIRST_ONLY.equals(answer), vote.getFirstOnlyIds().contains(id), "answer " + answer);
                if (standing && !vote.getElectedIds().contains(id)) {
                    boolean second = vote.getSecondCandidateIds().contains(id);
                    assertEquals(!ReElection.FIRST_ONLY.equals(answer), second, "answer " + answer);
                    String result = letters(ReElectionManager.MSG_RESULT).get(0).getPlainTextMessage();
                    if (ReElection.FIRST_ONLY.equals(answer)) {
                        lostFirstOnly++;
                        assertTrue(result.contains(LanguageModLoader.format("msg_reelection_result_first_only_out",
                                own.getName())), result);
                        assertEquals(AnnualMeetingRecord.VOTE_FIRST_ONLY,
                                AnnualMeeting.find(world.game, id, 1891).getSecondBallot());
                    } else {
                        lostApply++;
                        assertTrue(result.contains("Second Division"), result);
                    }
                }
            }
        }
        assertTrue(lostApply > 0 && lostFirstOnly > 0, "the letter's club lost ballot one on some seed: "
                + lostApply + " / " + lostFirstOnly);
    }

    @Test
    void firstOnlyIsNotAnAnswerWithoutASecondDivision() {
        build(1, 4, new Divisions(0, false), null);
        owner(world.club(MEMBERS));
        ReElection vote = open();
        assertFalse(vote.hasSecondBallot());
        Message letter = applyLetter();
        assertFalse(ReElectionManager.answer(world.game, letter, ReElection.FIRST_ONLY));
        assertTrue(ReElectionManager.answer(world.game, letter, ReElection.APPLY));
        assertTrue(vote.getFirstOnlyIds().isEmpty());
        assertFalse(letter.getPlainTextMessage().contains("Liverpool"), "one division: the letter as before");
    }

    // ------------------------------------------------------------------------------------------------ AI parity

    @Test
    void theAiAppliesByTheCommitteesWeightsAndRarelyStrikesTheClause() {
        // the committee's default and an AI club's dice read the same case plus the same reach
        double s = ReElectionManager.COMMITTEE_APPLY_STANDING - ReElectionManager.SECOND_REACH / 2;
        assertEquals(ReElection.DECLINE, ReElectionManager.committeeDefault(s, false));
        assertEquals(ReElection.APPLY, ReElectionManager.committeeDefault(s, true));

        for (long seed = 1; seed <= 3; seed++) {
            build(seed, 16, null, null);
            rm().setSizes((l, d) -> 16);
            rm().setDivisions((l, d) -> Divisions.NONE);
            List<Long> one = new ArrayList<>(open().getApplicantIds());
            build(seed, 16, new Divisions(12, false), null);
            ReElection two = open();
            assertTrue(two.getApplicantIds().containsAll(one),
                    "the Second within reach: every club that applied for one division applies for two (seed " + seed + ")");
            for (Long id : two.getFirstOnlyIds()) {
                assertTrue(rm().standing(world.game.getClubById(id), world.league, season, world.game.getGameDate(), false)
                        >= ReElectionManager.FIRST_ONLY_STANDING, "only a very strong case gambles");
            }
        }
    }

    /** LG-1892h: the last six outsiders form an Alliance with poor cases (small grounds, no money). */
    private List<Club> weakAlliance() {
        com.rndmodgames.futtoboru.data.League alliance = new com.rndmodgames.futtoboru.data.League();
        alliance.setId(world.game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId(FoundingRule.ALLIANCE);
        alliance.setLevel(2);
        alliance.setRules(com.rndmodgames.futtoboru.data.CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(alliance);
        List<Club> out = new ArrayList<>(world.clubs.subList(world.clubs.size() - 6, world.clubs.size()));
        for (Club c : out) {
            weaken(c);
            Leagues.join(world.game, alliance, c);
        }
        return out;
    }

    @Test
    void everySolventAllianceClubAppliesWhenTheMeetingFormsTheSecondDivision() {
        // LG-1892h bug: on the dice alone a weak Alliance gave too few candidates and no Second Division formed
        boolean someStayedOut = false;
        for (long seed = 1; seed <= 3; seed++) {
            build(seed, 10, new Divisions(12, false), null);
            List<Club> alliance = weakAlliance();
            Club insolvent = alliance.get(0);
            insolvent.setClubBalance(new BigDecimal("-500"));
            ReElection vote = open();
            for (Club c : alliance.subList(1, alliance.size())) {
                assertTrue(vote.getApplicantIds().contains(c.getId()), c.getName() + " applies (seed " + seed + ")");
            }
            assertFalse(ReElectionManager.solvent(insolvent), "£500 in debt is insolvent");

            build(seed, 10, null, null);
            rm().setSizes((l, d) -> 16);
            rm().setDivisions((l, d) -> Divisions.NONE);
            List<Club> again = weakAlliance();
            ReElection one = open();
            for (Club c : again) {
                someStayedOut |= !one.getApplicantIds().contains(c.getId());
            }
        }
        assertTrue(someStayedOut, "one division: the Alliance's clubs still apply by the dice");
    }

    // -------------------------------------------------------------------------------------- no era params: as today

    @Test
    void withoutTheEraParamsTheMeetingIsUnchanged() {
        // RULE-DIV: the shipped era gives 1892-93 two divisions (league-1892-second-division), so the 1892 meeting fills
        // twelve Second Division chairs; one division before it. Without that word: one ballot, nothing new saved.
        assertEquals(new Divisions(ReElectionManager.DEFAULT_SECOND_DIVISION_CLUBS, false), ReElectionManager
                .divisionsOf(EraRules.at(LocalDateTime.of(1892, 9, 3, 0, 0).toLocalDate(), "football-league")));
        assertEquals(Divisions.NONE, ReElectionManager
                .divisionsOf(EraRules.at(LocalDateTime.of(1891, 9, 5, 0, 0).toLocalDate(), "football-league")));
        build(5, 8, Divisions.NONE, null);
        rm().setSizes((l, d) -> 16);
        ReElection vote = open();
        meet(vote);
        assertFalse(vote.hasSecondBallot());
        assertNull(vote.getCupHolderExcusedId());
        assertTrue(vote.getSecondCandidateIds().isEmpty() && vote.getSecondElectedIds().isEmpty());
        assertNull(AnnualMeeting.find(world.game, world.club(0).getId(), 1891).getSecondDivisionClubs());
        String text = SaveCodec.encode(world.game, "lg1892b", world.game.getGameDate());
        for (String field : new String[] { "secondPlaces", "firstOnlyIds", "cupHolderExcusedId", "secondCandidateIds",
                "secondElectedIds", "secondDivisionClubs", "secondBallot" }) {
            assertFalse(text.contains(field), "nothing new in the save: " + field);
        }

        // the same seed gives the same vote
        List<Long> elected = new ArrayList<>(vote.getElectedIds());
        List<Integer> votes = new ArrayList<>(vote.getVotes());
        build(5, 8, Divisions.NONE, null);
        ReElection again = open();
        meet(again);
        assertEquals(elected, again.getElectedIds());
        assertEquals(votes, again.getVotes());
    }
}
