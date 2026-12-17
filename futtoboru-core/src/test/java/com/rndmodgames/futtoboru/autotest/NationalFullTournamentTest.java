package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.engine.internationals.Tournament;
import com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps;
import com.rndmodgames.futtoboru.engine.internationals.TournamentPlay;
import com.rndmodgames.futtoboru.engine.internationals.TournamentState;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT-21: a player national manager whose side is in the finals plays its matches on match day (the background step
 * leaves them), the rest of the edition resolves in the background, and the table and the knock-out advance.
 */
@Tag("slow")
class NationalFullTournamentTest extends BaseTest {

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
    void thePlayersSidePlaysItsMatchesOnMatchDayAndTheRestIsBackground() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        String competition = Tournament.competitions(data).stream().filter(id -> id.startsWith("world-cup")
                && !Tournament.fromState(data, id, null, 0L).roundRobin()) /* the finals, not a qualifying group */.findFirst()
                .orElseThrow();
        long seed = run.game.getSeed();
        Tournament.Result r = Tournament.fromState(data, competition, null, seed);
        Tournament.Fixture first = r.schedule().get(0);
        Country c = DatabaseLoader.getInstance().getCountryByDataId(first.away());
        assertNotNull(c, first.away());
        int moved = 0;
        for (com.rndmodgames.futtoboru.data.Club club : run.game.getAllClubs()) {
            for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
                if (moved < 16 && p.getPerson() != null && p.getPerson().getCountry() != null
                        && "scotland".equals(p.getPerson().getCountry().getDataId())) {
                    p.getPerson().setCountry(c);
                    moved++;
                }
            }
        }
        assertEquals(16, moved);
        String mine = first.home();
        NationalJob.appoint(run.game, mine, r.opens().minusDays(60), false, null);
        RandomSource root = RandomSource.seeded(seed);
        for (LocalDate d = r.opens().minusDays(r.rules().noticeDays() + 1); d.isBefore(first.date()); d = d.plusDays(1)) {
            step(d, root);
        }
        step(first.date(), root);
        TournamentState state = TournamentState.find(run.game, competition);
        assertNotNull(state);
        assertNull(state.match(first.id()), "the player's own match waits for match day");
        CallUps.Fixture today = NationalMatchDay.today(run.game, first.date());
        assertNotNull(today, "it is on his match day");
        assertEquals(first.id(), today.id());
        assertNotNull(NationalMatchDay.sides(run.game, today));

        NationalRecord.Entry e = NationalMatchDay.play(run.game, root, null, today, new InstantMatchEngine());
        assertNotNull(e);
        assertNotNull(state.match(first.id()), "the edition keeps the match: the table advances");
        assertTrue(Tournament.fromState(data, competition, state, seed).tables().values().stream()
                .anyMatch(rows -> rows.stream().anyMatch(row -> row.country().equals(mine) && row.played() == 1)));
        assertNull(NationalMatchDay.today(run.game, first.date()), "played: the day goes on");

        // the rest of the edition: background days, his later matches on match day
        for (LocalDate d = first.date().plusDays(1); !d.isAfter(r.closes().plusDays(2)); d = d.plusDays(1)) {
            step(d, root);
            CallUps.Fixture f = NationalMatchDay.today(run.game, d);
            while (f != null) {
                assertNotNull(NationalMatchDay.play(run.game, root, null, f, new InstantMatchEngine()), f.id());
                f = NationalMatchDay.today(run.game, d);
            }
        }
        Tournament.Result done = Tournament.fromState(data, competition, state, seed);
        assertTrue(done.complete(), "every match played, his and the background's");
        assertNotNull(done.winner());
        // NAT66B-08: the final's closing line names the champions or the beaten finalists, never "the next round"
        Tournament.Fixture fin = done.schedule().stream().filter(x -> "final".equals(x.stage())).findFirst().orElseThrow();
        CallUps.Fixture finalCall = new CallUps.Fixture(fin.id(), fin.date(), done.winner(), done.runnerUp(), fin.venue(),
                fin.competition());
        assertEquals("final", TournamentPlay.stageOf(run.game, finalCall));
        String key = NationalMatchDay.koKey(run.game, finalCall, state.match(fin.id()));
        assertTrue(key.equals("nat66b_ko_champions") || key.equals("nat66b_ko_runnersup"), key);
    }

    private static void step(LocalDate d, RandomSource root) {
        LocalDateTime now = d.atStartOfDay();
        run.game.setGameDate(now);
        TournamentCallUps.daily(run.game, now, null);
        TournamentPlay.daily(run.game, now, root);
    }
}
