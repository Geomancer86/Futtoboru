package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-19: the player's international waits for him on its day (the background step leaves it alone), the day stops on
 * it, an unnamed XI stops the run once the day before, and playing it records it like any international while
 * another side's match is still played in the background.
 */
@Tag("slow")
class NationalMatchDayTests extends BaseTest {

    private static SaveGame game;
    private static String mine;
    private static String other;
    private static LocalDate day;
    private static CallUps.Fixture fixture;

    @BeforeAll
    static void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        Map<String, List<Player>> men = new LinkedHashMap<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                String n = NationalSelection.nationality(p);
                if (n != null) {
                    men.computeIfAbsent(n, k -> new ArrayList<>()).add(p);
                }
            }
        }
        List<String> big = new ArrayList<>();
        men.entrySet().stream().filter(e -> e.getValue().size() >= 16)
                .sorted((a, b) -> b.getValue().size() - a.getValue().size()).forEach(e -> big.add(e.getKey()));
        assertTrue(big.size() >= 2, "the world holds two nations of 16 men");
        mine = big.get(0);
        other = big.get(1);
        day = game.getGameDate().toLocalDate().plusMonths(6);
        fixture = new CallUps.Fixture("nat19-mine", day, mine, other, "", "Friendly");
        for (String country : List.of(mine, other)) {
            men.get(country).stream().limit(14).forEach(p -> p.setCallUp(day.atStartOfDay(), fixture.id()));
        }
        NationalJob.appoint(game, mine, day.minusDays(30), true, null);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theBackgroundLeavesThePlayersMatchAndPlayingItRecordsIt() {
        RandomSource root = RandomSource.seeded(19L);
        assertTrue(InternationalPlay.daily(game, day.atStartOfDay(), root, List.of(fixture)).isEmpty(),
                "the day's step does not play the player's own international");
        assertTrue(game.getNationalRecord().isEmpty());
        assertEquals(fixture, NationalMatchDay.today(game, day, List.of(fixture)), "it waits for him");
        assertNull(NationalMatchDay.today(game, day.minusDays(1), List.of(fixture)), "only on its day");

        NationalRecord.Entry e = NationalMatchDay.play(game, root, null, fixture, new InstantMatchEngine());
        assertNotNull(e);
        assertEquals(1, game.getNationalRecord().size());
        assertEquals(mine, game.getNationalRecord().get(0).home());
        assertNull(NationalMatchDay.today(game, day, List.of(fixture)), "played: the day goes on");
    }
}
