package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.engine.cup.CupEntry;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.StagedPackFixture;

/**
 * ROLL-TESTS (GD-PACK2): the rollover's cup staging builds the next cup entry with the pack's edition {@code format}
 * when the new season's cup edition has one (qualifying rounds, clubs of the first round proper, exempt count as
 * given), and exactly the old placeholder entry when it has none.
 */
@Tag("slow") // D111: 2.3 s, over the 2 s of a per-merge test
class CupFormatRolloverTests extends BaseTest {

    private static final int CLUBS = 20;

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** the shipped data + the staged 1894-95 cup edition: format 1 qualifying round, 8 clubs proper, 0 exempt */
    private static void loadStaged() {
        GameData data = StagedPackFixture.load("1894-95");
        assertTrue(data.getReport().getErrors().isEmpty(), String.valueOf(data.getReport().getErrors()));
        DatabaseLoader.load(data, RandomSource.seeded(1888));
    }

    /** a world whose "fa-cup" edition of {@code lastYear} is won and over; the edition the 5 Oct rollover opens */
    private EngineTestWorld.Cup lastCup;

    private CompetitionEdition rollOver(EngineTestWorld world, int lastYear, int nextYear) {
        world.game.setGameDate(LocalDateTime.of(lastYear, 5, 1, 12, 0));
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        lastCup = cup;
        cup.competition.setDataId("fa-cup");
        cup.edition.setName(lastYear + "-" + String.format("%02d", (lastYear + 1) % 100) + " Test Cup");
        cup.edition.setChampionsId(world.club(0).getId());
        world.game.setGameDate(SeasonCalendar.forSeason(nextYear).withCup("fa-cup").cupOpens().atTime(4, 0));
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(2, cup.competition.getEditions().size(), "the next cup edition opened at the rollover");
        return cup.competition.getEditions().get(1);
    }

    @Test
    void theNextEditionIsEnteredByThePacksFormat() {
        loadStaged();
        EngineTestWorld world = new EngineTestWorld(application, CLUBS);
        CompetitionEdition next = rollOver(world, 1893, 1894);
        assertTrue(next.getName().contains("1894-95"), next.getName());
        // 20 clubs, 8 in the first round proper, 0 exempt, 1 qualifying round: 8 places x 2 = 16 of the 20 enter
        assertEquals(1, next.getQualifyingRounds(), "the format's one qualifying round, not the placeholder's");
        assertEquals(0, next.getExemptClubsIds().size(), "the format's exempt count");
        assertEquals(16, next.getParticipantClubsIds().size(), "entry sized to the format's first round proper");
        assertEquals(16, next.getParticipantClubs());
    }

    @Test
    void noFormatKeepsExactlyTheOldEntry() {
        loadStaged(); // 1893-94 has no staged edition: no format
        EngineTestWorld world = new EngineTestWorld(application, CLUBS);
        CompetitionEdition next = rollOver(world, 1892, 1893);
        CompetitionEdition last = world.game.getAllCups().get(0).getEditions().get(0);
        CupEntry.Entry old = CupEntry.next(world.game, last, lastCup.matches,
                SeasonCalendar.forSeason(1893).withCup("fa-cup").earlyRoundsAfterFirstDraw());
        assertEquals(old.entrants(), next.getParticipantClubsIds());
        assertEquals(old.exempt(), next.getExemptClubsIds());
        assertEquals(old.qualifyingRounds(), next.getQualifyingRounds());
        assertEquals(CLUBS, next.getParticipantClubsIds().size(), "all fit the placeholder's 32: no qualifying round");
        assertEquals(0, next.getQualifyingRounds());
    }
}
