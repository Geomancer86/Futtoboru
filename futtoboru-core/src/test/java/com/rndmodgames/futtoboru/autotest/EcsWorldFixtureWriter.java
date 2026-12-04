package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.zip.GZIPOutputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * SAVE-FIX-ECS: writes the save fixture of a world that was ECS from its first day: {@link PlayerBot} at Preston North
 * End, seed 1888, the 1888-89 new game on the ECS engine, played to {@link #STOP} (past the Cup final, League not yet
 * over), saved through {@link SaveCodec} and gzipped into {@code src/test/resources/saves/}. A tool, not a check: it
 * runs only when asked ({@code -Dfixture.write=ecs-world}, docs/BUILD.md) and takes about ten minutes.
 */
@Tag("slow")
@EnabledIfSystemProperty(named = "fixture.write", matches = "ecs-world")
class EcsWorldFixtureWriter extends BaseTest {

    static final long SEED = 1888L;
    static final LocalDate STOP = LocalDate.of(1889, 4, 8);
    static final String FILE = "v0.6.2_1888-89_spring_ecs-world.json.gz";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void writeTheEcsWorldFixture() throws IOException {
        String before = System.getProperty("bot.engine");
        System.setProperty("bot.engine", MatchEngine.ECS);
        try {
            GameplayRun.Plan p = GameplayRun.Plan.of(SEED);
            p.until = STOP;
            p.afterDay = r -> {
                if (r.bot.today().getDayOfMonth() == 1) {
                    System.out.println("SAVE-FIX-ECS " + r.bot.today());
                }
            };
            GameplayRun run = GameplayRun.play(p);
            SaveGame g = run.bot.game();
            assertEquals(STOP, run.bot.today());
            assertEquals(MatchEngine.ECS, MatchEngines.idFor(g), "the world plays on the ECS engine");
            String text = SaveCodec.encode(g, "ECS world (SAVE-FIX-ECS)", LocalDateTime.of(STOP, LocalTime.NOON));
            assertTrue(SaveCodec.decode(text).isLoaded(), "the fixture loads");
            Path out = Paths.get("src", "test", "resources", "saves", FILE);
            try (OutputStream raw = Files.newOutputStream(out); GZIPOutputStream z = new GZIPOutputStream(raw)) {
                z.write(text.getBytes(StandardCharsets.UTF_8));
            }
            int snapshots = 0;
            int played = 0;
            for (Club c : g.getAllClubs()) {
                for (Match m : c.getPlayedMatches()) {
                    played++;
                    if (m.getEngineSnapshot() != null && m.getHomeClubId() != null
                            && m.getHomeClubId().equals(c.getId())) {
                        snapshots++;
                    }
                }
            }
            System.out.println("SAVE-FIX-ECS wrote " + out.toAbsolutePath() + ": " + text.length() + " chars, "
                    + Files.size(out) + " bytes gzipped, " + g.getAllMessages().size() + " letters, " + played
                    + " club match entries, " + snapshots + " matches with an engine snapshot");
        } finally {
            if (before == null) {
                System.clearProperty("bot.engine");
            } else {
                System.setProperty("bot.engine", before);
            }
        }
    }
}
