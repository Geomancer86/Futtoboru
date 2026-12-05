package com.rndmodgames.futtoboru.system.newgame;

import java.io.File;
import java.net.URISyntaxException;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * START-1892 test fixture: the shipped data plus the test-only mod pack {@code fixture.start-1892}
 * ({@code src/test/resources/start-1892-fixture/data/}): a copy of the staged 1892-93 season (docs/data/staging) with
 * its two League divisions, the nine clubs core lacks (Sunderland, Newton Heath, Sheffield United, Darwen, Ardwick,
 * Burton Swifts, Northwich Victoria, Lincoln City, Burslem Port Vale), their grounds, the 28 squads and the staged men
 * they name, declared as a start season. Never shipped: gamedata/core is untouched (D42).
 */
public final class StartSeasonFixture {

    /** the start season the pack adds */
    public static final String SEASON = "1892-93";

    private StartSeasonFixture() {
    }

    /** the shipped data plus the fixture pack (read as a mods folder) */
    public static GameData data() {
        try {
            File mods = new File(StartSeasonFixture.class.getClassLoader().getResource("start-1892-fixture/data")
                    .toURI());
            return GameData.load(new GameData.ClasspathSource("gamedata"), mods);
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
