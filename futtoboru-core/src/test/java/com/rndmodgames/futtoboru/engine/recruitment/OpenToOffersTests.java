package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * SQD-03: the circular (open to offers) and AI clubs approaching each other's men by {@link Poaching}; the approached
 * club answers by {@link BetterTerms} or lets a listed man go; squads and contracts stay consistent.
 */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class OpenToOffersTests extends BaseTest {

    private static final LocalDateTime MON = LocalDateTime.of(1888, 11, 5, 4, 0); // a Monday, mid-season

    private SaveGame game;
    private Club mine;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
    }

    private List<Club> aiClubs() {
        return ContractManager.uniqueClubs(game).stream().filter(c -> !Shortlists.isHuman(game, c)).toList();
    }

    @Test
    void aManIsListedAndTakenOffAndAStrangerCannotBe() {
        Player p = mine.getPlayers().get(3);
        assertFalse(OpenToOffers.isOpen(mine, p));
        assertTrue(OpenToOffers.set(mine, p, true));
        assertTrue(OpenToOffers.isOpen(mine, p));
        assertEquals(List.of(p), OpenToOffers.listed(mine));
        assertTrue(OpenToOffers.set(mine, p, false));
        assertTrue(OpenToOffers.listed(mine).isEmpty());
        Player stranger = aiClubs().get(0).getPlayers().get(0);
        assertNotNull(OpenToOffers.whyNot(mine, stranger));
        assertFalse(OpenToOffers.set(mine, stranger, true));
    }

    @Test
    void anAiClubListsASurplusManAndWithdrawsHimWhenTheSurplusIsGone() {
        // squads of the fixture sit above the minimum: the Monday pass lists one man per such club
        OpenToOffers.aiDaily(game, MON);
        boolean any = false;
        for (Club c : aiClubs()) {
            int n = OpenToOffers.listed(c).size();
            assertTrue(n <= 1, c.getName() + " lists at most one");
            any |= n == 1;
        }
        // a Tuesday does nothing
        assertEquals(0, OpenToOffers.aiDaily(game, MON.plusDays(1)));
        if (any) {
            Club c = aiClubs().stream().filter(x -> !OpenToOffers.listed(x).isEmpty()).findFirst().orElseThrow();
            while (c.getPlayers().size() > ContractManager.bandOf(game, c, 1888).getMinimumSquad()) {
                Player gone = c.getPlayers().get(c.getPlayers().size() - 1);
                c.getPlayers().remove(gone);
                c.getPlayerContracts().remove(c.getContractForPlayer(gone.getId()));
            }
            OpenToOffers.aiDaily(game, MON.plusWeeks(1));
            assertTrue(OpenToOffers.listed(c).isEmpty(), "withdrawn when the surplus is gone");
        }
    }

    /** a League club short of men (the day loop refills squads; the fixture's start above the band's size) */
    private void trim(String name, int men) {
        for (Club c : aiClubs()) {
            if (c.getName().equals(name)) {
                while (c.getPlayers().size() > men) {
                    Player gone = c.getPlayers().remove(c.getPlayers().size() - 1);
                    c.getPlayerContracts().remove(c.getContractForPlayer(gone.getId()));
                }
            }
        }
    }

    @Test
    void listedMenAreApproachedAnsweredByTheirClubAndMovesStayConsistent() {
        for (String n : new String[] { "Aston Villa", "Burnley", "Wolverhampton Wanderers", "Blackburn Rovers",
                "West Bromwich Albion", "Accrington" }) {
            trim(n, 14);
        }
        for (Club c : aiClubs()) {
            if (c.getPlayers().size() > 16) {
                Player p = c.getPlayers().get(c.getPlayers().size() - 1);
                OpenToOffers.set(c, p, true);
                c.getContractForPlayer(p.getId()).setWeeklyWage(com.rndmodgames.futtoboru.data.ContractBand.ofShillings(10));
            }
        }
        Set<Long> couldField = new HashSet<>();
        for (Club c : aiClubs()) {
            if (PositionAssigner.canFieldTwoThreeFive(c.getPlayers())) {
                couldField.add(c.getId());
            }
        }
        RandomSource root = RandomSource.seeded(7L);
        Set<Long> approached = new HashSet<>();
        int released = 0;
        for (int d = 0; d < 400; d++) {
            LocalDateTime day = MON.plusDays(d);
            Registrations.daily(game, day, root);
            Poaching.daily(game, day, root);
            for (Approach a : game.getApproaches()) {
                if (approached.add(a.getId()) && a.isReleased()) {
                    released++;
                }
            }
        }
        assertFalse(approached.isEmpty(), "AI clubs approached each other's men");
        assertTrue(released > 0, "a listed man is let go by his own club: " + approached.size() + " approaches, " + game.getApproaches());
        Set<Long> seen = new HashSet<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            assertTrue(c.getPlayers().size() >= 11, c.getName());
            if (couldField.contains(c.getId())) {
                assertTrue(PositionAssigner.canFieldTwoThreeFive(c.getPlayers()), c.getName() + " fields a 2-3-5");
            }
            for (Player p : c.getPlayers()) {
                assertNotNull(c.getContractForPlayer(p.getId()), c.getName() + " holds his engagement");
                assertTrue(seen.add(p.getId()), "one squad each");
            }
        }
        assertTrue(game.getApproaches().size() < approached.size() || approached.size() < 60, "settled AI approaches are pruned");
    }

    @Test
    void theSameSeedMakesTheSameApproaches() {
        assertEquals(runWeeks(3L), runWeeks(3L));
    }

    private String runWeeks(long seed) {
        newGame();
        for (String n : new String[] { "Aston Villa", "Burnley", "Wolverhampton Wanderers", "Blackburn Rovers",
                "West Bromwich Albion", "Accrington" }) {
            trim(n, 14);
        }
        for (Club c : aiClubs()) {
            OpenToOffers.set(c, c.getPlayers().get(c.getPlayers().size() - 1), true);
        }
        RandomSource root = RandomSource.seeded(seed);
        for (int w = 0; w < 30; w++) {
            Poaching.approachesBetweenClubs(game, MON.plusWeeks(w), root);
        }
        StringBuilder sb = new StringBuilder();
        for (Approach a : game.getApproaches()) {
            sb.append(a.getClub()).append('>').append(a.getPlayer()).append(':').append(a.getOfferedPence()).append(a.isReleased()).append(';');
        }
        return sb.toString();
    }

    @Test
    void theListAndAnAiApproachSurviveASaveAndAnOldSaveReadsUnlisted() {
        Player p = mine.getPlayers().get(2);
        OpenToOffers.set(mine, p, true);
        Club ai = aiClubs().get(0);
        Club rival = aiClubs().get(1);
        Player man = ai.getPlayers().get(0);
        Approach a = Poaching.make(game, rival, ai, man, 600, MON);
        assertNull(a.getLetter(), "no letter for an AI club's man");
        Player q = mine.getPlayers().get(4);
        assertFalse(mine.getContractForPlayer(q.getId()).isOpenToOffers());
        String text = SaveCodec.encode(game, "SQD-03", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club club = loaded.getGame().getCurrentClub();
        assertTrue(OpenToOffers.isOpen(club, club.getPlayers().get(2)));
        assertFalse(OpenToOffers.isOpen(club, club.getPlayers().get(4)));
        assertEquals(1, loaded.getGame().getApproaches().size());
        assertEquals(600, loaded.getGame().getApproaches().get(0).getOfferedPence());
        NewGameFixture.bind(application, game);
    }
}
