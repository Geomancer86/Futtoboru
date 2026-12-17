package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.internationals.Tournament;
import com.rndmodgames.futtoboru.engine.internationals.TournamentState;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.competitions.WorldCupScreenTable;

/**
 * NAT-10, headless at 1280x720 and 2560x1440: the 1965-66 Home Championship table on the international screen, with
 * the played results, and a shared title shown as "shared".
 */
@Tag("slow")
class RoundRobinScreenLayoutTest extends SaveScreenHarness {

    private static final String HC = "british-home-championship";
    private static final int[][] SIZES_NAT10 = { { 1280, 720 }, { 2560, 1440 } };

    /** the six matches in day order; level England and Ireland on 4 points (shared) or England alone on top */
    private void play(int[][] scores) {
        List<Tournament.Fixture> fixtures = Tournament.fixtures(DatabaseLoader.getInstance().getGameData(), HC);
        assertEquals(6, fixtures.size());
        TournamentState state = TournamentState.ensure(game, HC, false);
        state.getPlayed().clear();
        for (int i = 0; i < scores.length; i++) {
            Tournament.Fixture f = fixtures.get(i);
            int h = scores[i][0];
            int a = scores[i][1];
            state.getPlayed().add(new TournamentState.Match(f.id(), f.home(), f.away(), h, a, h, a, false, false, false,
                    h > a ? f.home() : a > h ? f.away() : null, "strength"));
        }
    }

    @Test
    void theHomeChampionshipTableFitsWithItsResults() {
        play(new int[][] { { 1, 0 }, { 0, 2 }, { 2, 1 }, { 4, 1 }, { 1, 4 }, { 3, 4 } });
        for (int[] size : SIZES_NAT10) {
            game.setGameDate(LocalDateTime.of(1966, 5, 1, 9, 0));
            openScreen(size[0], size[1]);
            open(GameScreenId.WORLD_CUP);
            String at = " at " + size[0] + "x" + size[1];
            assertNotNull(find(WorldCupScreenTable.RR_NAME + HC), "the table" + at);
            assertNotNull(find(WorldCupScreenTable.RR_CHAMPIONS_NAME + HC), "the champions" + at);
            assertNull(find(WorldCupScreenTable.RR_SHARED_NAME + HC + "-england"), "not shared" + at);
            assertNotNull(find(WorldCupScreenTable.LINE_NAME + "hc-1966-04-02-scotland-v-england"), "a result line" + at);
            assertSound("Home Championship" + at);
        }
    }

    @Test
    void aGroupsPlayOffIsOnItsCardBeforeAndAfterItIsPlayed() {
        String group = "world-cup-1966-qualifying-conmebol-2";
        int[][] scores = { { 0, 1 }, { 2, 0 }, { 7, 2 }, { 2, 0 }, { 2, 2 }, { 3, 1 } };
        TournamentState state = TournamentState.ensure(game, group, false);
        state.getPlayed().clear();
        List<Tournament.Fixture> fixtures = Tournament.fixtures(DatabaseLoader.getInstance().getGameData(), group);
        for (int i = 0; i < scores.length; i++) {
            Tournament.Fixture f = fixtures.get(i);
            int h = scores[i][0];
            int a = scores[i][1];
            state.getPlayed().add(new TournamentState.Match(f.id(), f.home(), f.away(), h, a, h, a, false, false, false,
                    h > a ? f.home() : a > h ? f.away() : null, "strength"));
        }
        for (boolean played : new boolean[] { false, true }) {
            if (played) {
                state.getPlayed().add(new TournamentState.Match(group + "-playoff", "chile", "ecuador", 2, 1, 2, 1, false,
                        false, false, "chile", "strength"));
            }
            for (int[] size : SIZES_NAT10) {
                game.setGameDate(LocalDateTime.of(1965, 10, played ? 13 : 10, 9, 0));
                openScreen(size[0], size[1]);
                open(GameScreenId.WORLD_CUP);
                String at = " at " + size[0] + "x" + size[1] + (played ? " played" : " to play");
                assertNotNull(find(WorldCupScreenTable.LINE_NAME + group + "-playoff"), "the play-off" + at);
                assertEquals(played, find(WorldCupScreenTable.RR_CHAMPIONS_NAME + group) != null, "the winner" + at);
                assertSound("group play-off" + at);
            }
        }
    }

    @Test
    void aSharedTitleShowsAsShared() {
        play(new int[][] { { 1, 0 }, { 0, 3 }, { 0, 0 }, { 0, 0 }, { 0, 0 }, { 0, 0 } });
        for (int[] size : SIZES_NAT10) {
            game.setGameDate(LocalDateTime.of(1966, 5, 1, 9, 0));
            openScreen(size[0], size[1]);
            open(GameScreenId.WORLD_CUP);
            String at = " at " + size[0] + "x" + size[1];
            assertNotNull(find(WorldCupScreenTable.RR_SHARED_NAME + HC + "-england"), "England shares" + at);
            assertNotNull(find(WorldCupScreenTable.RR_SHARED_NAME + HC + "-ireland"), "Ireland shares" + at);
            assertSound("shared Home Championship" + at);
        }
    }
}
