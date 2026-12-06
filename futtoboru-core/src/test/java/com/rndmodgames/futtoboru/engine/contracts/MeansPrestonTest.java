package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * MEANS-01, the playtest's dead end: champions Preston on 7 September 1889 with eleven men, a wage bill beyond their
 * means and the bank owed. The committee now lets them sign up to the League band's minimum of 16: each man's terms
 * pass without a vote and a proposal of six is signed but for the one beyond the minimum.
 */
@Tag("slow")
class MeansPrestonTest extends BaseTest {

    private static final LocalDateTime SEPT = LocalDateTime.of(1889, 9, 7, 12, 0);
    private static final int[] NEED = { 1, 2, 3, 5 };

    @Test
    void anElevenManPrestonProposesAndSignsMenToSixteenInSeptember1889() {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        Club preston = g.getCurrentClub();
        assertNotNull(preston);
        assertEquals("preston-north-end", preston.getDataId());
        g.setGameDate(SEPT);
        LocalDate day = SEPT.toLocalDate();
        formLeague(g);
        downToEleven(preston);
        ContractBand band = ContractManager.bandOf(g, preston, ContractCalendar.seasonOf(day));
        assertEquals(16, band.getMinimumSquad());
        for (PlayerContract c : preston.getPlayerContracts()) { // the champions' bill: every man at the band's top
            c.setContractType(ContractType.PROFESSIONAL);
            c.setWeeklyWage(band.getSeasonWageMax());
        }
        preston.setClubBalance(new BigDecimal("-20"));
        BigDecimal means = StartingTerms.engagingMeans(g, preston, ContractCalendar.seasonOf(day), day);
        assertNotNull(means);
        assertTrue(means.subtract(ContractTerms.wageBill(preston, false)).compareTo(band.getSeasonWageMin()) < 0,
                "no room in the means for even the least wage: " + means);

        List<Player> men = freeMen(g, day, 6);
        Player first = men.get(0);
        Committee.WageDecision d = Committee.approveSigning(g, preston, ContractTerms.askingWage(first, band, day));
        assertTrue(d.approved() && d.letShort(), "short of men, the committee lets the terms go: " + d);
        assertEquals(5, d.shortOfMen());

        SigningProposal proposal = new SigningProposal();
        proposal.setClub(preston.getId());
        proposal.setSeason(ContractCalendar.seasonOf(day));
        for (Player p : men) {
            proposal.getPlayers().add(p.getId());
            proposal.getLines().add(ContractManager.nameOf(p));
        }
        g.setProposedSignings(proposal);
        Set<Long> struck = ContractManager.unaffordable(g, preston, proposal, day);
        assertEquals(1, struck.size(), "five kept to the minimum, the sixth struck: " + struck);
        List<String> signed = ContractManager.signProposed(g, struck, RandomSource.seeded(1889L));
        assertEquals(5, signed.size());
        assertEquals(16, preston.getPlayers().size(), "Preston field a side again, with men to spare");
        assertEquals(0, WageRelief.menShort(g, preston, band));
    }

    /** the Football League with its twelve clubs, as the game has it once the League is formed */
    private static void formLeague(SaveGame g) {
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(g, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL);
        if (league == null) { // a new game founds it in its first days: here it is made at once
            league = new com.rndmodgames.futtoboru.data.League();
            league.setLevel(1);
            league.setLeagueClubs(new ArrayList<>());
            if (g.getMainAuthority().getLeagues() == null) {
                g.getMainAuthority().setLeagues(new ArrayList<>());
            }
            g.getMainAuthority().getLeagues().add(0, league);
        }
        assertNotNull(com.rndmodgames.futtoboru.engine.season.Leagues.topOf(g, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL), "the game's Football League");
        java.util.Collection<String> ids = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance()
                .getSeasonLeagueClubs(1888);
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (ids.contains(c.getDataId()) && !league.getLeagueClubs().contains(c)) {
                league.getLeagueClubs().add(c);
            }
        }
        assertEquals(12, league.getLeagueClubs().size());
    }

    /** keeps one 2-3-5 (the first men of each line), the rest leave */
    private static void downToEleven(Club club) {
        Map<Position.Line, Integer> kept = new EnumMap<>(Position.Line.class);
        List<Player> leave = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            Position.Line line = p.getPosition() != null ? p.getPosition().getLine() : null;
            int have = line != null ? kept.getOrDefault(line, 0) : Integer.MAX_VALUE;
            if (line != null && have < NEED[line.ordinal()]) {
                kept.put(line, have + 1);
            } else {
                leave.add(p);
            }
        }
        for (Player p : leave) {
            club.getPlayerContracts().remove(club.getContractForPlayer(p.getId()));
            club.getPlayers().remove(p);
            if (p.getPerson() != null) {
                p.getPerson().setCurrentClubId(null);
            }
        }
        assertEquals(11, club.getPlayers().size(), "eleven men, one side");
    }

    private static List<Player> freeMen(SaveGame g, LocalDate day, int n) {
        Position[] slots = { Position.HALF_BACK, Position.FULL_BACK, Position.CENTRE_FORWARD, Position.GOALKEEPER,
                Position.LEFT_WING, Position.INSIDE_RIGHT };
        List<Player> men = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Person person = new Person();
            person.setId(g.getIdAllocator().nextId());
            person.setName("Free");
            person.setLastname("Man" + i);
            person.setBirthDate(LocalDateTime.of(1866, 4, 1, 0, 0));
            Player p = new Player();
            p.setId(person.getId());
            p.setPerson(person);
            new PlayerAttributeGenerator().generatePlayerAttributes(p, person, day.atStartOfDay(),
                    RandomSource.seeded(100 + i));
            p.setPosition(slots[i % slots.length]);
            g.getFreeAgents().add(p);
            men.add(p);
        }
        return men;
    }
}
