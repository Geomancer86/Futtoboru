package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-FULLSEASON (D31): Darwen entered at the 1 April 1889 handover (CLUB-ARRIVALS) with twelve men engaged for
 * 1889-90, was voted into the League on 28 April and kept them: the rollover filled only clubs with men ending. Now
 * it fills every engaged club, and a club that joins a league in the close season after the rollover signs the men
 * its band needs then; before the rollover it signs nothing (the rollover fills the squad by the new band).
 */
class JoiningClubTopUpTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1889, 5, 20, 0, 0);
    private static final Position[] ELEVEN = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    /** a club outside the League (band "other": minimum 12) with {@code men} engaged for {@code season} */
    private static SaveGame world(int men, int season) {
        SaveGame g = new SaveGame();
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId("witton");
        c.setName("Witton");
        c.setClubBalance(new BigDecimal("50"));
        g.getAllClubs().add(c);
        g.setGameDate(MAY);
        g.setContractsSeason(season);
        CommitteeManager.ensure(g, c, RandomSource.seeded(3L));
        for (int i = 0; i < men; i++) {
            Player p = new Player();
            p.setId(g.getIdAllocator().nextId());
            Person person = new Person();
            person.setId(p.getId());
            person.setName("Jack");
            person.setLastname("Man" + i);
            person.setBirthDate(LocalDateTime.of(1864, 3, 1, 0, 0));
            p.setPerson(person);
            p.setPosition(ELEVEN[i % ELEVEN.length]);
            person.setCurrentClubId(c.getId());
            c.getPlayers().add(p);
            PlayerContract k = new PlayerContract(p.getId(), c.getId(), ContractType.AMATEUR);
            k.setId(g.getIdAllocator().nextId());
            k.setSeason(season);
            k.setStartDate(MAY);
            k.setEndDate(ContractCalendar.seasonEnd(season));
            k.setWeeklyExpenses(ContractBand.ofShillings(2));
            k.setIsActive(true);
            c.addPlayerContract(k);
        }
        return g;
    }

    @Test
    void aClubJoiningAfterTheRolloverSignsUpToItsBandsMinimum() {
        SaveGame g = world(8, 1889);
        Club c = g.getAllClubs().get(0);
        int min = ContractManager.bandOf(g, c, 1889).getMinimumSquad();
        int signed = ContractManager.topUpJoiningClub(g, c, MAY.toLocalDate(), RandomSource.seeded(7L));
        assertEquals(min - 8, signed);
        assertEquals(min, c.getPlayers().size());
        assertEquals(c.getPlayers().size(), c.getPlayerContracts().size(), "one engagement per man");
        for (Player p : c.getPlayers()) {
            PlayerContract k = c.getContractForPlayer(p.getId());
            assertEquals(Integer.valueOf(1889), k.getSeason());
            assertEquals(LocalDateTime.of(1890, 4, 30, 23, 59, 59), k.getEndDate());
        }
        assertEquals(0, ContractManager.topUpJoiningClub(g, c, MAY.toLocalDate(), RandomSource.seeded(7L)),
                "a full squad signs no one");
    }

    @Test
    void theSameSeedSignsTheSameMen() {
        SaveGame a = world(8, 1889);
        SaveGame b = world(8, 1889);
        ContractManager.topUpJoiningClub(a, a.getAllClubs().get(0), MAY.toLocalDate(), RandomSource.seeded(7L));
        ContractManager.topUpJoiningClub(b, b.getAllClubs().get(0), MAY.toLocalDate(), RandomSource.seeded(7L));
        StringBuilder x = new StringBuilder();
        StringBuilder y = new StringBuilder();
        for (Player p : a.getAllClubs().get(0).getPlayers()) {
            x.append(p.getPerson().getName()).append(' ').append(p.getPerson().getLastname()).append(';');
        }
        for (Player p : b.getAllClubs().get(0).getPlayers()) {
            y.append(p.getPerson().getName()).append(' ').append(p.getPerson().getLastname()).append(';');
        }
        assertEquals(x.toString(), y.toString());
    }

    @Test
    void whileTheRolloverWaitsForTheVoteNothingIsSigned() {
        SaveGame g = world(8, 1888); // 1888-89 engagements ended on 30 April; the rollover waits for the meeting
        Club c = g.getAllClubs().get(0);
        assertEquals(0, ContractManager.topUpJoiningClub(g, c, LocalDate.of(1889, 5, 3), RandomSource.seeded(7L)));
        assertEquals(8, c.getPlayers().size());
    }

    @Test
    void theRolloverFillsAClubWhoseMenWereEngagedForTheComingSeasonAlready() {
        // Darwen: entered at the 1 April 1889 handover with men engaged for 1889-90, nothing ending on 30 April
        SaveGame g = world(8, 1889);
        Club arrived = g.getAllClubs().get(0);
        Club handBuilt = new Club();
        handBuilt.setId(g.getIdAllocator().nextId());
        Club settled = new Club();
        settled.setId(g.getIdAllocator().nextId());
        java.util.List<Club> fill = ContractManager.toFill(java.util.List.of(handBuilt, arrived, settled),
                java.util.List.of(settled));
        assertEquals(java.util.List.of(settled, arrived), fill, "the settled first, then the engaged; not the hand-built");
    }

    @Test
    void aClubWithoutEngagementsIsLeftAlone() {
        SaveGame g = world(0, 1889);
        Club c = g.getAllClubs().get(0);
        assertEquals(0, ContractManager.topUpJoiningClub(g, c, MAY.toLocalDate(), RandomSource.seeded(7L)));
    }
}
