package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-RED2: every club has its committee from the new game's setup, before the first Continue (a vote on day one
 * used to fall on no committee, an automatic 0-1), and the raise and counter-offer votes are its members' votes.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CommitteeFromDayOneTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aFreshGameHasEveryCommitteeAndItsVotesUseTheMembers() {
        PlayerBot bot = PlayerBot.newGame(1888L, new PlayerBot.Strategy());
        SaveGame g = bot.game();
        for (Club club : g.getAllClubs()) {
            assertNotNull(club.getCommittee(), "a committee at " + club.getName() + " before the first Continue");
            assertTrue(club.getCommittee().getMembers().size() >= 4, club.getName());
        }

        // the same seeded members the club's first day would have made
        Club club = g.getCurrentClub();
        ClubCommittee made = club.getCommittee();
        club.setCommittee(null);
        ClubCommittee firstDay = CommitteeManager.ensure(g, club, bot.app.random());
        assertEquals(made.getMembers().size(), firstDay.getMembers().size());
        for (int i = 0; i < made.getMembers().size(); i++) {
            assertEquals(made.getMembers().get(i).getFullName(), firstDay.getMembers().get(i).getFullName());
            assertEquals(made.getMembers().get(i).getGenerosity(), firstDay.getMembers().get(i).getGenerosity());
        }
        int members = firstDay.getMembers().size();

        Player pro = null;
        for (Player p : club.getPlayers()) {
            PlayerContract c = club.getContractForPlayer(p.getId());
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null) {
                pro = p;
                break;
            }
        }
        assertNotNull(pro, "a professional at " + club.getName());
        int wage = Committee.bandWeekly(club).multiply(BigDecimal.valueOf(240 * 3)).intValue(); // three times the band
        Committee.WageDecision vote = Committee.approveWage(g, club, Shortlists.pounds(wage));
        assertTrue(vote.voted());
        assertEquals(members, vote.yes() + vote.no(), "every member votes: " + vote);

        String raised = BetterTerms.raise(g, club, pro, wage, g.getGameDate());
        assertEquals(vote.approved() ? BetterTerms.RAISED : BetterTerms.VOTED_DOWN, raised);

        Club other = g.getAllClubs().stream().filter(c -> c != club).findFirst().orElseThrow();
        Player man = club.getPlayers().stream().filter(p -> p != null && p.getId() != null).findFirst().orElseThrow();
        Approach a = new Approach(other.getId(), club.getId(), man.getId(), 12, g.getGameDate(),
                g.getGameDate().plusDays(7));
        a.setStatus(Approach.OPEN);
        int counter = wage * 2;
        Committee.WageDecision counterVote = Committee.approveWage(g, club, Shortlists.pounds(counter));
        assertEquals(members, counterVote.yes() + counterVote.no(), "every member votes: " + counterVote);
        // PT-FIX-RECRUIT: a voted-down counter still goes, at the band, when the band beats what the man earns
        PlayerContract held = club.getContractForPlayer(man.getId());
        boolean atBand = Signings.pence(counterVote.bandWeekly())
                > (held != null ? Signings.pence(held.getWeeklyWage()) : 0);
        assertEquals(counterVote.approved() ? Signings.SENT : atBand ? Signings.SENT_BAND : Signings.VOTED_DOWN,
                Poaching.counter(g, a, counter, g.getGameDate()));
    }
}
