package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/**
 * FIX-APPLICANTS (D31): who applies to the League and whose case is stronger. Amateur clubs (of the data's amateur
 * band, with no professional on their books) never apply; at an equal record the club with the bigger gates and ground
 * stands higher and polls more votes.
 */
class ApplicantRulesTests extends BaseTest {

    private static final LocalDateTime LAST_DAY = LocalDateTime.of(1889, 4, 21, 12, 0);

    private EngineTestWorld world;
    private CompetitionEdition season;

    /** 12 League clubs and 4 keen outsiders (12..15); outsider 12 is Old Carthusians, all amateurs, when {@code amateurs}. */
    private void build(long seed, boolean amateurs) {
        world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(seed), 16);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, 16));
        world.authorityManager.getReElectionManager().setRules(l -> new ReElectionRule(4, 1888, 1891, 7));
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Test League 1888-89");
        season.setStartDate(LocalDateTime.of(1888, 9, 8, 0, 0));
        season.setEndDate(LocalDateTime.of(1889, 4, 20, 0, 0));
        for (int i = 0; i < 12; i++) {
            season.getParticipantClubsIds().add(world.club(i).getId());
            Club c = world.club(i);
            int points = 34 - 3 * i;
            c.setMatchesPlayed(22);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(22 - points / 2 - points % 2);
            c.setPoints(points);
        }
        world.league.getEditions().add(season);
        for (int i = 12; i < 16; i++) {
            world.club(i).getStadium().setCapacity(20000);
            world.club(i).setClubBalance(new BigDecimal("1500"));
            contracts(world.club(i), amateurs && i == 12 ? 11 : 6);
        }
        if (amateurs) {
            world.club(12).setDataId("old-carthusians");
        }
        world.game.setGameDate(LAST_DAY);
    }

    /** Active contracts for the squad: the first {@code amateurs} men amateurs, the rest professionals. */
    private void contracts(Club club, int amateurs) {
        int k = 0;
        for (Player p : club.getPlayers()) {
            p.setId(world.game.getIdAllocator().nextId());
            PlayerContract c = new PlayerContract();
            c.setPlayerId(p.getId());
            c.setContractType(k++ < amateurs ? ContractType.AMATEUR : ContractType.PROFESSIONAL);
            c.setIsActive(true);
            club.getPlayerContracts().add(c);
        }
    }

    @Test
    void aClubOfAmateursNeverApplies() {
        int others = 0;
        for (long seed = 1; seed <= 12; seed++) {
            build(seed, true);
            Club amateurs = world.club(12);
            assertTrue(ReElectionManager.amateurClub(amateurs, 1888));
            assertFalse(ReElectionManager.amateurClub(world.club(13), 1888), "not of the amateur band");
            world.authorityManager.checkCompetitionsSchedule();
            ReElection vote = season.getReElection();
            assertNotNull(vote);
            assertFalse(vote.getApplicantIds().contains(amateurs.getId()), "seed " + seed + ": the amateurs applied");
            assertFalse(world.authorityManager.getReElectionManager().eligibleApplicants(world.league)
                    .contains(amateurs), "seed " + seed);
            others += vote.getApplicantIds().size();
        }
        assertTrue(others > 0, "the professional outsiders still apply");
    }

    @Test
    void theAmateurBandDecidesAndTurningProfessionalOpensTheDoor() {
        build(3, false);
        Club c = world.club(12);
        c.setDataId("swifts");
        c.getPlayerContracts().clear();
        contracts(c, 11);
        assertTrue(ReElectionManager.amateurClub(c, 1888), "the data's amateur band, amateurs only");
        c.getPlayerContracts().get(0).setContractType(ContractType.PROFESSIONAL);
        assertFalse(ReElectionManager.amateurClub(c, 1888), "it turned professional: it may apply");
        Club grimsby = world.club(13);
        grimsby.setDataId("grimsby-town");
        grimsby.getPlayerContracts().forEach(k -> k.setContractType(ContractType.AMATEUR));
        assertFalse(ReElectionManager.amateurClub(grimsby, 1888), "amateurs for want of money is not a stance");
    }

    @Test
    void theBigGateBeatsTheSmallOneAtAnEqualRecord() {
        build(7, false);
        Club big = world.club(13);
        Club small = world.club(14);
        big.getStadium().setCapacity(15000);
        small.getStadium().setCapacity(2000);
        small.setClubBalance(big.getClubBalance());
        ReElectionManager rm = world.authorityManager.getReElectionManager();
        double sBig = rm.standing(big, world.league, season, LAST_DAY, false);
        double sSmall = rm.standing(small, world.league, season, LAST_DAY, false);
        assertTrue(sBig - sSmall > 0.15, "the ground is worth more than a sliver: " + sBig + " vs " + sSmall);
        List<Club> voters = world.league.getLeagueClubs();
        int bigVotes = 0;
        int smallVotes = 0;
        for (int seed = 0; seed < 20; seed++) {
            int[] v = rm.tally(List.of(big.getId(), small.getId()), new double[] { sBig, sSmall }, voters, 1,
                    "fix-applicants:" + seed);
            bigVotes += v[0];
            smallVotes += v[1];
        }
        assertTrue(bigVotes > 2 * smallVotes, "the big gate polls more: " + bigVotes + " v " + smallVotes);
    }
}
