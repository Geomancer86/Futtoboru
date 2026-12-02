package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.SigningForecast;

/**
 * FIX-RED6: the vote previews (the signing form's forecast, the better-terms question) make, store and draw nothing:
 * a club without a committee keeps none, and no random stream moves. The preview counts the members the club's
 * setup would seat from the game's seed; with no game, a neutral forecast with no one made up.
 */
class CommitteePreviewTests extends BaseTest {

    private static final long SEED = 1888L;
    private static final long PROBE = 77L;

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setSeed(SEED);
        g.setGameDate(LocalDateTime.of(1888, 10, 8, 4, 0));
        return g;
    }

    private static Club club(SaveGame g) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId("preston-north-end");
        c.setName("preston-north-end");
        c.setClubBalance(new BigDecimal("1000"));
        g.getAllClubs().add(c);
        return c;
    }

    private static Player pro(SaveGame g, Club club, int shillings) {
        Person person = new Person();
        g.assignId(person);
        person.setName("Man");
        person.setLastname("Preview");
        person.setBirthDate(LocalDateTime.of(1864, 1, 1, 0, 0));
        person.setCurrentClubId(club.getId());
        Player p = new Player();
        p.setPerson(person);
        p.setId(person.getId());
        club.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(g.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(club.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setSeason(1888);
        c.setStartDate(LocalDateTime.of(1888, 5, 1, 4, 0));
        c.setEndDate(ContractCalendar.seasonEnd(1889));
        c.setWeeklyWage(ContractBand.ofShillings(shillings));
        c.setSummerWage(ContractBand.ofShillings(0));
        club.addPlayerContract(c);
        return p;
    }

    @Test
    void thePreviewsStoreNoCommitteeAndMoveNoStream() {
        SaveGame g = game();
        Club club = club(g);
        Player p = pro(g, club, 200); // far over the band: the standard raise goes to the vote
        int over = Committee.bandWeekly(club).multiply(BigDecimal.valueOf(240 * 3)).intValue();

        RandomSource before = DatabaseLoader.getRandom();
        DatabaseLoader.setRandom(RandomSource.seeded(PROBE));
        application.setSeed(PROBE);
        try {
            SigningForecast.Forecast f = SigningForecast.of(g, club, p, over, g.getGameDate().toLocalDate());
            Committee.WageDecision raise = BetterTerms.forecast(g, club, p);
            Committee.WageDecision preview = Committee.previewWage(g, club, Shortlists.pounds(over), true);

            assertNull(club.getCommittee(), "no committee made or stored by a preview");
            assertEquals(RandomSource.seeded(PROBE).nextLong(), DatabaseLoader.getRandom().nextLong(),
                    "the database's stream did not move");
            assertEquals(RandomSource.seeded(PROBE).nextLong(), application.random().nextLong(),
                    "the game's stream did not move");

            // the preview counts the members the setup would seat from the game's seed
            int members = CommitteeManager.previewMembers(g, club).size();
            assertTrue(members >= 4);
            assertTrue(preview.voted());
            assertEquals(members, preview.yes() + preview.no(), preview.toString());
            assertEquals(members, f.yes() + f.no(), f.toString());
            assertTrue(raise.voted());
            assertEquals(members, raise.yes() + raise.no(), raise.toString());

            // the real vote then seats exactly those members
            Committee.WageDecision real = Committee.approveWage(g, club, Shortlists.pounds(over));
            assertEquals(preview, real, "the preview is the vote");
        } finally {
            DatabaseLoader.setRandom(before);
        }
    }

    @Test
    void withNoGameANeutralForecastMakesNoOneUp() {
        SaveGame g = game();
        Club club = club(g);
        Committee.WageDecision vote = Committee.previewWage(null, club,
                Committee.bandWeekly(club).multiply(BigDecimal.valueOf(3)), false);
        assertTrue(vote.voted());
        assertEquals(0, vote.yes() + vote.no(), "no members made up");
        assertNull(club.getCommittee());
        assertEquals(vote, Committee.approveWage(club, Committee.bandWeekly(club).multiply(BigDecimal.valueOf(3))),
                "the game-less vote is the same preview");
        assertNull(club.getCommittee());
    }
}
