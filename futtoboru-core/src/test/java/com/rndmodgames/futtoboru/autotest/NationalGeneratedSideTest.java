package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalGenerated;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.Tournament;
import com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps;
import com.rndmodgames.futtoboru.engine.internationals.TournamentPlay;
import com.rndmodgames.futtoboru.engine.internationals.TournamentState;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT-21 (Q-NAT-4 A): an England-only career; the player manages the host of the finals against a side with no club
 * in the world. The match still goes through match day, the opponent fielding eleven generated men (the same men every
 * time), and the edition keeps the result.
 */
@Tag("slow")
class NationalGeneratedSideTest extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void aSideWithNoClubsFieldsGeneratedMenOnMatchDay() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        String competition = Tournament.competitions(data).stream().filter(id -> id.startsWith("world-cup")
                && !Tournament.fromState(data, id, null, 0L).roundRobin()) /* the finals, not a qualifying group */.findFirst()
                .orElseThrow();
        long seed = run.game.getSeed();
        Tournament.Result r = Tournament.fromState(data, competition, null, seed);
        Tournament.Fixture first = r.schedule().get(0);
        NationalJob.appoint(run.game, first.home(), r.opens().minusDays(60), false, null);
        RandomSource root = RandomSource.seeded(seed);
        for (LocalDate d = r.opens().minusDays(r.rules().noticeDays() + 1); !d.isAfter(first.date()); d = d.plusDays(1)) {
            LocalDateTime now = d.atStartOfDay();
            run.game.setGameDate(now);
            TournamentCallUps.daily(run.game, now, null);
            TournamentPlay.daily(run.game, now, root);
        }
        CallUps.Fixture today = NationalMatchDay.today(run.game, first.date());
        assertNotNull(today, "the match goes through match day, not the strength model");
        NationalMatchDay.Sides sides = NationalMatchDay.sides(run.game, today);
        assertNotNull(sides);
        assertTrue(sides.away().men().size() >= 11);
        assertTrue(sides.away().men().stream().limit(11).allMatch(c -> NationalGenerated.isGenerated(c.player())),
                "an eleven of generated men");
        assertEquals(sides.away().men().get(3).player().getId(),
                NationalMatchDay.sides(run.game, today).away().men().get(3).player().getId(), "the same men every time");

        assertNotNull(NationalMatchDay.play(run.game, root, null, today, new InstantMatchEngine()));
        TournamentState state = TournamentState.find(run.game, competition);
        assertNotNull(state.match(first.id()), "the edition keeps the result");
    }
}
