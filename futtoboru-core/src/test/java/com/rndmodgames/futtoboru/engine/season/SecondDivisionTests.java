package com.rndmodgames.futtoboru.engine.season;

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
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * LG-1892d/e: the Second Division formed at the 1892 meeting by the game's own vote (stubbed era: the League grows 14
 * to 16, a Second Division of 12), the Alliance lapsing or going on, the 1892-93 seasons of every league, the player's
 * club in the Second; without the era nothing changes. Hand-built world: a 14-club League (clubs 0-13, best first), an
 * Alliance (its clubs next), keen outsiders after it.
 */
class SecondDivisionTests extends BaseTest {

    private static final int MEMBERS = 14;
    private static final LocalDateTime LAST_DAY = LocalDateTime.of(1892, 4, 24, 12, 0);

    private EngineTestWorld world;
    private League alliance;
    private CompetitionEdition flSeason;

    /**
     * The 1891-92 seasons over. {@code allianceClubs} in the Alliance ({@code strongAlliance}: big grounds and money,
     * else poor), {@code outsiders} keen clubs outside; {@code split} the era's word on 1892-93 (null: none).
     */
    private void build(long seed, int allianceClubs, boolean strongAlliance, int outsiders, Divisions split) {
        int n = MEMBERS + allianceClubs + outsiders;
        world = new EngineTestWorld(new Futtoboru(seed), n);
        world.league.setName("Football League");
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(MEMBERS, n));
        for (Club c : world.clubs) {
            c.setCommittee(AnnualMeetingTests.committee(60, 4));
        }
        rm().setRules(l -> FoundingRule.ALLIANCE.equals(l.getDataId()) || SecondDivision.DATA_ID.equals(l.getDataId())
                ? ReElectionRule.of(null, l.getDataId()) : new ReElectionRule(4, 1888, 1900, 7));
        rm().setSizes((l, d) -> split != null ? 16 : null);
        rm().setDivisions((l, d) -> split != null ? split : Divisions.NONE);
        rm().setCupHolder(year -> null);
        flSeason = season(world.league, "Football League 1891-92", 0, MEMBERS);
        if (allianceClubs > 0) {
            alliance = new League();
            alliance.setId(world.game.getIdAllocator().nextId());
            alliance.setName("Football Alliance");
            alliance.setDataId(FoundingRule.ALLIANCE);
            alliance.setLevel(2);
            alliance.setRules(CompetitionRules.createHistoricalRules());
            alliance.setLeagueClubs(new ArrayList<>());
            world.game.getMainAuthority().getLeagues().add(alliance);
            for (int i = MEMBERS; i < MEMBERS + allianceClubs; i++) {
                Leagues.join(world.game, alliance, world.club(i));
                world.club(i).getStadium().setCapacity(strongAlliance ? 25000 : 1500);
                world.club(i).setClubBalance(new BigDecimal(strongAlliance ? "3000" : "0"));
            }
            season(alliance, "Football Alliance 1891-92", MEMBERS, allianceClubs);
        }
        for (int i = MEMBERS + allianceClubs; i < n; i++) {
            world.club(i).getStadium().setCapacity(12000);
            world.club(i).setClubBalance(new BigDecimal("800"));
        }
        world.game.setGameDate(LAST_DAY);
    }

    private CompetitionEdition season(League league, String name, int from, int size) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(name);
        e.setStartDate(LocalDateTime.of(1891, 9, 5, 0, 0));
        e.setEndDate(LocalDateTime.of(1892, 4, 23, 0, 0));
        int games = (size - 1) * 2;
        for (int i = 0; i < size; i++) {
            Club c = world.club(from + i);
            e.getParticipantClubsIds().add(c.getId());
            int points = Math.max(0, 2 * games - 4 - 3 * i);
            c.setMatchesPlayed(games);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(games - points / 2 - points % 2);
            c.setGoalsScored(50 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        league.getEditions().add(e);
        return e;
    }

    private ReElectionManager rm() {
        return world.authorityManager.getReElectionManager();
    }

    /** Day by day from the last day until {@code until}, the one-league rule and the season lists checked daily. */
    private void runTo(LocalDate until) {
        world.authorityManager.checkCompetitionsSchedule();
        dailyInvariants();
        while (world.game.getGameDate().toLocalDate().isBefore(until)) {
            world.game.setGameDate(world.game.getGameDate().plusDays(1));
            world.authorityManager.checkCompetitionsSchedule();
            dailyInvariants();
        }
    }

    private void dailyInvariants() {
        String day = world.game.getGameDate().toLocalDate().toString();
        assertTrue(Leagues.inTwoLeagues(world.game).isEmpty(), day + ": a club in two leagues");
        for (League l : Leagues.all(world.game)) {
            CompetitionEdition next = edition(l, 1892);
            if (next != null && !l.isLapsed()) {
                assertEquals(l.getLeagueClubs().size(), next.getParticipantClubsIds().size(), day + " " + l.getName());
            }
        }
        // no club has two league fixtures on one day
        for (Club c : world.clubs) {
            Set<LocalDate> days = new HashSet<>();
            for (Match m : c.getScheduledMatches()) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && m.getMatchDateTime() != null) {
                    assertTrue(days.add(m.getMatchDateTime().toLocalDate()), day + ": " + c.getName()
                            + " has two league fixtures on " + m.getMatchDateTime().toLocalDate());
                }
            }
        }
    }

    private static CompetitionEdition edition(League league, int year) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                return e;
            }
        }
        return null;
    }

    /** The league's distinct scheduled fixtures of its 1892-93 season (within the edition's dates). */
    private int fixtures(League league) {
        Long competitionId = Leagues.competitionIdOf(world.game, league);
        CompetitionEdition e = edition(league, 1892);
        Set<Long> ids = new HashSet<>();
        for (Club c : league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(e.getStartDate())
                        && !m.getMatchDateTime().isAfter(e.getEndDate().plusDays(1))
                        && (competitionId == null || competitionId.equals(m.getCompetitionId()))) {
                    ids.add(m.getId());
                }
            }
        }
        return ids.size();
    }

    private List<Message> letters(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).toList();
    }

    private void owner(Club club) {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }

    // ------------------------------------------------------------------------------------------------ the meeting

    @Test
    void theSecondDivisionFormsWithTwelveFromTheBallotAndBothSeasonsAreDrawn() {
        build(7, 8, false, 20, new Divisions(12, false));
        runTo(LocalDate.of(1892, 6, 30));

        ReElection vote = flSeason.getReElection();
        assertTrue(vote.isHeld());
        League second = SecondDivision.of(world.game);
        assertNotNull(second, "the Second Division is formed");
        assertEquals(2, Leagues.levelOf(world.game, second));
        assertEquals(12, second.getLeagueClubs().size(), "twelve chairs filled");
        for (Long id : vote.getSecondElectedIds()) {
            assertTrue(Leagues.lists(second, world.game.getClubById(id)), "ballot two's winner sits in the Second");
        }
        assertEquals(16, world.league.getLeagueClubs().size(), "the First Division of 16");
        for (Club c : second.getLeagueClubs()) {
            assertFalse(Leagues.lists(world.league, c));
            assertFalse(alliance != null && Leagues.lists(alliance, c), "left the Alliance");
            assertEquals(second, c.getCurrentLeague());
        }

        CompetitionEdition fl92 = edition(world.league, 1892);
        CompetitionEdition sd92 = edition(second, 1892);
        assertNotNull(fl92, "the First Division's 1892-93");
        assertNotNull(sd92, "the Second Division's 1892-93");
        assertEquals("Football League Second Division 1892-93", sd92.getName());
        assertEquals(16 * 15, fixtures(world.league), "the First plays n(n-1)");
        assertEquals(12 * 11, fixtures(second), "the Second plays n(n-1): 22 rounds");
        assertEquals(1, letters(SecondDivision.MSG_FORMED).size(), "one news letter");
        assertNotNull(Leagues.competitionOf(world.game, second), "its competition record");
    }

    @Test
    void theAllianceLapsesWhenTooFewClubsAreLeft() {
        int lapses = 0;
        for (long seed = 1; seed <= 3; seed++) {
            build(seed, 6, true, 20, new Divisions(12, false));
            List<Club> before = new ArrayList<>(alliance.getLeagueClubs());
            runTo(LocalDate.of(1892, 6, 30));
            League second = SecondDivision.of(world.game);
            assertNotNull(second);
            int moved = 0;
            for (Club c : before) {
                if (Leagues.of(world.game, c) != null) {
                    moved++;
                }
            }
            assertEquals(moved > 0, alliance.isLapsed(), "seed " + seed + ": lapses iff fewer than 6 are left");
            if (alliance.isLapsed()) {
                lapses++;
                assertTrue(alliance.getLeagueClubs().isEmpty(), "its leftovers leave it");
                assertNull(edition(alliance, 1892), "no 1892-93 Alliance season");
                assertEquals(1, letters(SecondDivision.MSG_ALLIANCE_LAPSED).size(), "the lapse letter");
                assertEquals(Integer.valueOf(1892), alliance.getLapsedYear());
                for (Club c : before) {
                    assertTrue(Leagues.of(world.game, c) == null || Leagues.lists(second, c)
                            || Leagues.lists(world.league, c), "a leftover is in no league or went up");
                }
            }
        }
        assertTrue(lapses > 0, "strong Alliance clubs go up and the Alliance lapses");
    }

    @Test
    void theAllianceGoesOnAsTheThirdLevelWithEnoughClubs() {
        build(3, 12, false, 24, new Divisions(12, false));
        runTo(LocalDate.of(1892, 7, 31));
        League second = SecondDivision.of(world.game);
        assertNotNull(second);
        assertFalse(alliance.isLapsed(), alliance.getLeagueClubs().size() + " left");
        assertTrue(alliance.getLeagueClubs().size() >= 6);
        assertEquals(3, Leagues.levelOf(world.game, alliance), "the third level");
        CompetitionEdition a91 = edition(alliance, 1891);
        assertTrue(a91.getReElection() == null || a91.getReElection().isHeld(), "its own meeting held");
        CompetitionEdition a92 = edition(alliance, 1892);
        assertNotNull(a92, "the Alliance's 1892-93 season");
        int n = alliance.getLeagueClubs().size();
        assertEquals(n * (n - 1), fixtures(alliance));
        assertTrue(letters(SecondDivision.MSG_ALLIANCE_LAPSED).isEmpty());
    }

    @Test
    void withoutTheEraNothingChanges() {
        build(7, 8, false, 20, null);
        int leagues = Leagues.all(world.game).size();
        runTo(LocalDate.of(1892, 6, 30));
        assertTrue(flSeason.getReElection().isHeld());
        assertFalse(flSeason.getReElection().hasSecondBallot());
        assertNull(SecondDivision.of(world.game), "no Second Division");
        assertEquals(leagues, Leagues.all(world.game).size());
        assertEquals(2, Leagues.levelOf(world.game, alliance), "the Alliance stays the second level");
        assertFalse(alliance.isLapsed());
        assertEquals(14, world.league.getLeagueClubs().size());
        assertTrue(letters(SecondDivision.MSG_FORMED).isEmpty());
        assertNull(world.game.getAllLeagues().stream().filter(c -> SecondDivision.DATA_ID.equals(c.getDataId()))
                .findFirst().orElse(null));
    }

    // ------------------------------------------------------------------------------------------------ members, rule

    /** A held meeting's vote: {@code second} elected to the Second of 12, members 10-13 retiring, none re-elected. */
    private ReElection heldVote(List<Long> second) {
        ReElection vote = new ReElection();
        vote.setPlaces(6);
        vote.setSecondPlaces(12);
        for (int i = 10; i < MEMBERS; i++) {
            vote.getRetiringIds().add(world.club(i).getId());
        }
        vote.setSecondElectedIds(new ArrayList<>(second));
        vote.setHeld(true);
        flSeason.setReElection(vote);
        for (int i = 10; i < MEMBERS; i++) {
            Leagues.leave(world.league, world.club(i));
        }
        return vote;
    }

    @Test
    void emptyChairsGoToFailedMembersNoBallotTook() {
        build(1, 0, false, 20, new Divisions(12, false));
        List<Long> second = new ArrayList<>();
        for (int i = MEMBERS; i < MEMBERS + 10; i++) {
            second.add(world.club(i).getId());
        }
        heldVote(second);
        List<Long> members = SecondDivision.members(world.game, world.league, flSeason);
        assertEquals(12, members.size());
        assertEquals(second, members.subList(0, 10), "ballot two's winners first");
        assertTrue(members.contains(world.club(10).getId()) && members.contains(world.club(11).getId()),
                "then the failed members in table order, up to the chairs");
        assertFalse(members.contains(world.club(13).getId()));
    }

    @Test
    void tooFewClubsAndTheSecondDivisionWaitsAYear() {
        build(1, 0, false, 20, new Divisions(12, false));
        heldVote(List.of(world.club(MEMBERS).getId()));
        assertNull(SecondDivision.form(world.app, world.league, flSeason, LAST_DAY));
        assertNull(SecondDivision.of(world.game));
        assertEquals(1, letters(SecondDivision.MSG_WAITS).size(), "the letter says why");
    }

    @Test
    void thePlayersClubElectedToTheSecondPlaysThereAndHearsSo() {
        build(1, 0, false, 20, new Divisions(12, false));
        Club own = world.club(MEMBERS + 2);
        owner(own);
        List<Long> second = new ArrayList<>();
        for (int i = MEMBERS; i < MEMBERS + 12; i++) {
            second.add(world.club(i).getId());
        }
        heldVote(second);
        League league = SecondDivision.form(world.app, world.league, flSeason, LAST_DAY);
        assertNotNull(league);
        assertEquals(league, Leagues.of(world.game, own));
        assertTrue(Leagues.isPlayersLeague(world.game, league), "its season letters go to the player");
        assertFalse(Leagues.isPlayersLeague(world.game, world.league));
        Message letter = letters(SecondDivision.MSG_FORMED).get(0);
        assertEquals(MessagePriority.URGENT, letter.getPriority());
        assertTrue(letter.getPlainTextMessage().contains(own.getName() + " plays in the Football League Second Division"),
                letter.getPlainTextMessage());
        long own92 = own.getScheduledMatches().stream().filter(m -> m.getMatchType() == Match.LEAGUE_MATCH).count();
        assertEquals(22, own92, "22 Second Division fixtures");
        assertEquals(league, Leagues.otherLeagueOf(world.game, own, Leagues.ENGLAND_FL),
                "below the League: the Alliance's wage band and gate factor (placeholder)");
    }

    @Test
    void theSecondDivisionsRuleReadsItsFileAndTheEra() {
        ReElectionRule rule = ReElectionRule.of(null, SecondDivision.DATA_ID);
        assertNotNull(rule);
        assertEquals(4, rule.getPlaces(), "the bottom four (placeholder)");
        assertTrue(rule.appliesTo(1892));
        assertFalse(rule.appliesTo(1891));
        assertEquals(Leagues.FOOTBALL_LEAGUE, rule.getAfterCompetition());
        assertEquals(2, rule.withPlaces(2).getPlaces());
        assertEquals(8, SecondDivision.minimumClubs());
        assertEquals(6, SecondDivision.allianceMinimumClubs());
        // FIX-DIV3: the baseline's 4 (the rule file's) until 1920-21, then none (its bottom clubs go down)
        assertEquals(4, SecondDivision.reElectionPlaces(LocalDate.of(1893, 4, 30)));
        assertEquals(4, SecondDivision.reElectionPlaces(LocalDate.of(1920, 8, 27)));
        assertEquals(0, SecondDivision.reElectionPlaces(LocalDate.of(1920, 8, 28)));
    }

    @Test
    void levelsDecideWhoMayApply() {
        build(1, 6, false, 0, null);
        League second = new League();
        second.setDataId(SecondDivision.DATA_ID);
        second.setLevel(2);
        assertTrue(Leagues.mayApplyFrom(world.game, null, world.league));
        assertTrue(Leagues.mayApplyFrom(world.game, alliance, world.league), "an Alliance club to the League");
        assertFalse(Leagues.mayApplyFrom(world.game, world.league, alliance));
        alliance.setLevel(3);
        assertTrue(Leagues.mayApplyFrom(world.game, alliance, second), "an Alliance club to the Second");
        assertFalse(Leagues.mayApplyFrom(world.game, second, alliance), "a Second Division club to the Alliance");
        assertFalse(Leagues.mayApplyFrom(world.game, world.league, second));
    }

    @Test
    void aLapsedLeagueSurvivesTheSave() throws Exception {
        build(1, 6, false, 0, null);
        SecondDivision.lapse(world.game, alliance, 1892);
        String text = SaveCodec.encode(world.game, "lg1892d", LAST_DAY);
        assertTrue(java.util.regex.Pattern.compile("\"lapsedYear\"\\s*:\\s*1892").matcher(text).find(),
                "additive save field");
    }
}
