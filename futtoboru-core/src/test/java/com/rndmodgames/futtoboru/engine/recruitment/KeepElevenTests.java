package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-SCOTREG (D31): a club left under eleven registered men between rollovers (Alloa Athletic and Montrose on 1
 * September 1890, men gone to England or another club) engages local men at once, up to eleven: the best free agent of
 * the line it lacks, else a local man. Every club alike; the player's club is told in its committee's letter.
 */
class KeepElevenTests extends BaseTest {

    private static final LocalDateTime SEPT = LocalDateTime.of(1890, 9, 1, 0, 0);
    private static final Position[] ELEVEN = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    /** a club outside the League with the men of {@code slots} (indexes into the eleven) engaged for 1890-91 */
    private static SaveGame world(int... slots) {
        SaveGame g = new SaveGame();
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId("alloa-test");
        c.setName("Alloa");
        c.setClubBalance(new BigDecimal("20"));
        g.getAllClubs().add(c);
        g.setGameDate(SEPT);
        g.setContractsSeason(1890);
        CommitteeManager.ensure(g, c, RandomSource.seeded(3L));
        for (int i = 0; i < slots.length; i++) {
            Player p = man(g, "Man" + i, ELEVEN[slots[i]]);
            p.getPerson().setCurrentClubId(c.getId());
            c.getPlayers().add(p);
            PlayerContract k = new PlayerContract(p.getId(), c.getId(), ContractType.AMATEUR);
            k.setId(g.getIdAllocator().nextId());
            k.setSeason(1890);
            k.setStartDate(LocalDateTime.of(1890, 5, 1, 0, 0));
            k.setEndDate(ContractCalendar.seasonEnd(1890));
            k.setWeeklyExpenses(ContractBand.ofShillings(2));
            k.setIsActive(true);
            c.addPlayerContract(k);
        }
        return g;
    }

    private static Player man(SaveGame g, String last, Position pos) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Jock");
        person.setLastname(last);
        person.setBirthDate(LocalDateTime.of(1866, 3, 1, 0, 0));
        p.setPerson(person);
        p.setPosition(pos);
        return p;
    }

    private static int[] first(int n) {
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = i;
        }
        return out;
    }

    @Test
    void aClubLeftWithNineSignsTwoUpToEleven() {
        SaveGame g = world(first(9)); // the inside-left and left-wing gone
        Club c = g.getAllClubs().get(0);
        List<Player> men = ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L));
        assertEquals(2, men.size());
        assertEquals(11, c.getPlayers().size());
        assertEquals(11, c.getPlayerContracts().size(), "one engagement per man");
        for (Player p : men) {
            PlayerContract k = c.getContractForPlayer(p.getId());
            assertEquals(Integer.valueOf(1890), k.getSeason());
            assertEquals(ContractCalendar.seasonEnd(1890), k.getEndDate(), "engaged to the season's end");
            assertEquals(c.getId(), p.getPerson().getCurrentClubId());
        }
        assertTrue(ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L)).isEmpty(),
                "eleven men: no one more");
    }

    @Test
    void theBestFreeAgentOfTheLineItLacksComesFirst() {
        SaveGame g = world(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 0); // eleven, but the goalkeeper...
        Club c = g.getAllClubs().get(0);
        Player keeper = c.getPlayers().get(10);
        c.getPlayers().remove(keeper); // ...lured south
        c.getPlayerContracts().remove(c.getContractForPlayer(keeper.getId()));
        Player free = man(g, "Freeman", Position.GOALKEEPER);
        g.getFreeAgents().add(free);
        // FIX-LINDEBT3 (D31): another club had him on its list (a tip): engaged here, he leaves it at once
        g.getShortlist().add(new com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry(999L, free.getId(), "tip",
                "listed", SEPT));
        List<Player> men = ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L));
        assertEquals(List.of(free), men);
        assertTrue(g.getFreeAgents().isEmpty(), "off the free agents");
        assertTrue(g.getShortlist().isEmpty(), "off every club's shortlist the day he is engaged");
    }

    @Test
    void aFreeAgentItEngagesLeavesEveryShortlist() {
        // FIX-SHORTLIST-ELEVEN (D31): keepEleven runs after the day's prune; the man it takes left a stale entry
        SaveGame g = world(1, 2, 3, 4, 5, 6, 7, 8, 9, 10); // no goalkeeper
        Club c = g.getAllClubs().get(0);
        Player free = man(g, "Freeman", Position.GOALKEEPER);
        g.getFreeAgents().add(free);
        Long rival = g.getIdAllocator().nextId();
        g.getShortlist().add(new com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry(rival, free.getId(),
                com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry.RELEASED,
                com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry.LISTED, SEPT));
        assertEquals(List.of(free), ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L)));
        assertTrue(g.getShortlist().isEmpty(), "the not-retained man listed by another club is off its list");
    }

    @Test
    void aFreeAgentRegisteredWithAnotherClubThisSeasonIsPassedBy() {
        // FIX-REG-GAP (D31): Derby's man of May 1892, released, was engaged by Stoke's keep-eleven with no
        // registration; Liverpool's approach then took Stoke's consent while Derby's registration stood
        SaveGame g = world(1, 2, 3, 4, 5, 6, 7, 8, 9, 10); // no goalkeeper
        Club c = g.getAllClubs().get(0);
        Club derby = new Club();
        derby.setId(g.getIdAllocator().nextId());
        derby.setName("Derby");
        g.getAllClubs().add(derby);
        Player held = man(g, "Heldman", Position.GOALKEEPER);
        g.getFreeAgents().add(held);
        int season = CandidatePools.poolSeason(g, SEPT.toLocalDate());
        com.rndmodgames.futtoboru.data.recruitment.Registration r =
                new com.rndmodgames.futtoboru.data.recruitment.Registration(held.getId(), derby.getId(), season,
                        SEPT.minusMonths(3));
        r.setStatus(com.rndmodgames.futtoboru.data.recruitment.Registration.APPROVED);
        r.setProfessional(true);
        g.getRegistrations().add(r);
        assertTrue(Registrations.heldByRegistration(g, held, c, SEPT.toLocalDate()));
        List<Player> men = ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L));
        assertEquals(1, men.size(), "a local man keeps the eleven");
        assertTrue(!men.contains(held) && !c.getPlayers().contains(held), "Derby's registered man is not engaged");
        assertTrue(g.getFreeAgents().contains(held), "he waits for a consented registration");
        assertTrue(!Registrations.heldByRegistration(g, held, derby, SEPT.toLocalDate()), "his own club holds him");
    }

    @Test
    void elevenMenWhoCannotFieldASideSignTheMissingLine() {
        SaveGame g = world(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 10); // eleven, no goalkeeper
        Club c = g.getAllClubs().get(0);
        List<Player> men = ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L));
        assertEquals(1, men.size(), "one man for the side it cannot field");
        assertEquals(12, c.getPlayers().size());
    }

    @Test
    void notWhileTheRolloverIsDueNorAClubWithoutEngagements() {
        SaveGame g = world(first(9));
        Club c = g.getAllClubs().get(0);
        g.setContractsSeason(1889); // 1889-90 ended on 30 April; the rollover fills by the new band
        assertTrue(ContractManager.keepEleven(g, c, LocalDate.of(1890, 5, 3), RandomSource.seeded(7L)).isEmpty());
        assertEquals(9, c.getPlayers().size());
        SaveGame empty = world();
        assertTrue(ContractManager.keepEleven(empty, empty.getAllClubs().get(0), SEPT.toLocalDate(),
                RandomSource.seeded(7L)).isEmpty(), "a hand-built club without engagements is left alone");
    }

    @Test
    void notWhileTheCommitteesProposalWaitsForTheSecretary() {
        SaveGame g = world(first(9));
        Club c = g.getAllClubs().get(0);
        com.rndmodgames.futtoboru.data.SigningProposal proposal = new com.rndmodgames.futtoboru.data.SigningProposal();
        proposal.setClub(c.getId());
        proposal.setSeason(1890);
        g.setProposedSignings(proposal); // BUG-12: the men it proposes stand in the free agents until he answers
        assertTrue(ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L)).isEmpty());
        g.setProposedSignings(null);
        assertEquals(2, ContractManager.keepEleven(g, c, SEPT.toLocalDate(), RandomSource.seeded(7L)).size(),
                "answered: the club keeps its eleven");
    }

    @Test
    void theSameSeedSignsTheSameMen() {
        SaveGame a = world(first(8));
        SaveGame b = world(first(8));
        List<Player> x = ContractManager.keepEleven(a, a.getAllClubs().get(0), SEPT.toLocalDate(), RandomSource.seeded(7L));
        List<Player> y = ContractManager.keepEleven(b, b.getAllClubs().get(0), SEPT.toLocalDate(), RandomSource.seeded(7L));
        assertEquals(names(x), names(y));
    }

    @Test
    void thePlayersClubIsToldByItsCommitteeAndAnAiClubIsNot() {
        SaveGame g = world(first(10));
        Club mine = g.getAllClubs().get(0);
        Person owner = new Person();
        owner.setName("Sam");
        owner.setLastname("Secretary");
        g.assignId(owner);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        Signings.keepEleven(g, SEPT, RandomSource.seeded(7L));
        assertEquals(11, mine.getPlayers().size());
        Message letter = null;
        for (Message m : g.getAllMessages()) {
            letter = Signings.MSG_KEPT_ELEVEN.equals(m.getMessageType()) ? m : letter;
        }
        assertTrue(letter != null, "the committee's letter");
        assertTrue(letter.getPlainTextMessage().contains("10"), "the men it had: " + letter.getPlainTextMessage());

        SaveGame ai = world(first(10));
        Signings.keepEleven(ai, SEPT, RandomSource.seeded(7L));
        assertEquals(11, ai.getAllClubs().get(0).getPlayers().size(), "an AI club alike");
        for (Message m : ai.getAllMessages()) {
            assertTrue(!Signings.MSG_KEPT_ELEVEN.equals(m.getMessageType()), "no letter to an AI club");
        }
    }

    private static String names(List<Player> men) {
        StringBuilder s = new StringBuilder();
        for (Player p : men) {
            s.append(p.getPerson().getName()).append(' ').append(p.getPerson().getLastname()).append(';');
        }
        return s.toString();
    }
}
