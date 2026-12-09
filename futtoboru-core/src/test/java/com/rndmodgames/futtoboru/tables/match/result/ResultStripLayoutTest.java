package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** REV65-09, headless at 1280x720 and 960x540: the "what it means" strip is on the result card and inside the window. */
@Tag("slow")
class ResultStripLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private EngineTestWorld world;
    private Match match;

    @BeforeEach
    void world() {
        GameOptions.reset();
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 3);
        world.game.setSeed(1888L);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setName("Preston North End");
        away.setName("Everton");
        for (int i = 0; i < 3; i++) {
            world.club(i).setMatchesPlayed(4);
            world.club(i).setPoints(6 - 2 * i);
        }
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        EngineTestWorld.score(match, 3, 2);
        match.setAttendance(4200);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
        Match next = world.leagueMatch(world.club(2), home);
        next.setMatchDateTime(LocalDateTime.of(1888, 10, 13, 15, 0));
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
    }

    @Test
    void theStripSitsInsideTheWindow() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                MatchResultScreenTable screen = new MatchResultScreenTable(application);
                screen.setSelectedMatch(match);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                assertNotNull(screen.findActor(MatchResultScreenTable.STRIP_NAME), "the strip");
                String all = text(screen);
                assertTrue(all.contains("What it means") && all.contains("Next:"), all);
                assertFits(stage, screen, size[0] + "x" + size[1] + " strip");
            } finally {
                stage.dispose();
            }
        }
    }
}
