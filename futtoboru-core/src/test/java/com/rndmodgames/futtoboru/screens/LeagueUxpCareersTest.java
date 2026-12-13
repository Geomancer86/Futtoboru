package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.tables.competitions.LeagueDetailScreenTable;

/**
 * UXP-06, the 1965 careers (Liverpool, Boca Juniors): the table at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as
 * the smoke; at the opening Saturday the empty state says what is awaited; England's top flight marks relegation places
 * with a why; Argentina's sections read as headings.
 */
@Tag("slow")
class LeagueUxpCareersTest extends LeagueUxpBase {

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        League mine = Leagues.of(game, game.getCurrentClub());
        for (int[] size : WINDOWS) {
            Seen seen = check(mine, "1965 England", size, true);
            String where = "1965 England " + size[0] + "x" + size[1];
            wideLayoutHolds(seen, where, size);
            assertFalse(collectNamed(LeagueDetailScreenTable.ZONE_MARK_NAME).isEmpty(), where + ": relegation marks");
        }
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        League mine = Leagues.of(game, game.getCurrentClub());
        for (int[] size : WINDOWS) {
            Seen seen = check(mine, "1965 Argentina", size, true);
            String where = "1965 Argentina " + size[0] + "x" + size[1];
            wideLayoutHolds(seen, where, size);
            assertTrue(seen.page().length() > 0, where);
        }
    }

    private List<com.badlogic.gdx.scenes.scene2d.Actor> collectNamed(String name) {
        List<com.badlogic.gdx.scenes.scene2d.Actor> out = new java.util.ArrayList<>();
        collect(stage().getRoot(), name, out);
        return out;
    }
}
