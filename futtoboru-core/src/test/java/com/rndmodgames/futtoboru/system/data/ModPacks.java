package com.rndmodgames.futtoboru.system.data;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * MOD-01b test fixture: the mods folder of {@code src/test/resources/mods-fixtures/data/} with one data pack,
 * {@code fixture.season-pack}: a later season (1930-31, moved off 1893-94 by PACK-92, off 1894-95 by PACK-98, off 1899-1900 by PACK-05 and off 1910-11 by PACK-19, rules only: its calendar, and a start season the loader
 * accepts), one club with a ground and eleven men (a squad in the core 1888-89 season, so it is in a new world) and
 * one era event (1893, ball weight). Never shipped: {@code gamedata/core} is untouched.
 */
public final class ModPacks {

    public static final String PACK = "fixture.season-pack";
    public static final String CLUB = "fixture.athletic";
    public static final String SEASON = "1930-31";
    public static final String EVENT = "fixture.1893-ball";

    private ModPacks() {
    }

    /** The fixture mods folder (holding {@link #PACK}) */
    public static File folder() {
        try {
            return new File(ModPacks.class.getClassLoader().getResource("mods-fixtures/data").toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The shipped data plus the fixture mods folder. */
    public static GameData load() {
        return GameData.load(SeasonPackFixture.coreOnly(), folder());
    }

    /** Copies the fixture pack folder to {@code mods/<name>} (a new mods folder under {@code dir}) */
    public static Path copyPack(Path mods, String name) {
        Path from = folder().toPath().resolve(PACK);
        Path to = mods.resolve(name);
        try (Stream<Path> files = Files.walk(from)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                Path target = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(p, target);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return to;
    }
}
