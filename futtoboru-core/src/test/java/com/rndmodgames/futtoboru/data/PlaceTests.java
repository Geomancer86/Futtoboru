package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PLACE-01 (D61 F7): the {@code place} kind. The shipped pack has none (D42) and loads exactly as before; a pack with
 * {@code places.json} gives {@link Place}s, the population of a year (or nothing), and the club link; the club link must
 * resolve; and a club's link changes nothing else (seeded loads equal with and without places).
 */
@Tag("slow") // D111: 27 s, over the 2 s of a per-merge test
class PlaceTests extends BaseTest {

    private static final String PLACES = "[{\"id\": \"preston\", \"name\": \"Preston\", \"kind\": \"town\","
            + " \"area\": \"lancashire\", \"country\": \"england\", \"aliases\": [\"Preston, Lancashire\"],"
            + " \"confidence\": \"high\", \"sources\": [\"https://example.org/preston\"], \"population\": ["
            + "{\"year\": 1881, \"population\": 96500, \"confidence\": \"high\", \"sources\": [\"https://example.org/c\"]},"
            + "{\"year\": 1891, \"population\": 107000, \"confidence\": \"placeholder\"}]},"
            + "{\"id\": \"bootle\", \"name\": \"Bootle\", \"kind\": \"district\", \"country\": \"england\","
            + " \"confidence\": \"placeholder\"}]";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** The shipped pack plus a places.json and, when {@code clubPlace} is given, Preston North End's link to it. */
    private static GameData shippedWithPlaces(String places, String clubPlace) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("core/places.json")) {
                    return places;
                }
                String text = base.read(path);
                if (path.equals("core/pack.json")) {
                    return text.replace("\"grounds.json\",", "\"grounds.json\", \"places.json\",");
                }
                if (path.equals("core/ids.json")) {
                    // The test places take the file's live `next` numbers, so a later real record never collides.
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"next\": (\\d+)").matcher(text);
                    if (!m.find()) {
                        throw new IllegalStateException("core/ids.json has no next");
                    }
                    int next = Integer.parseInt(m.group(1));
                    return text.replace("\"place\": {}",
                            "\"place\": {\"preston\": " + next + ", \"bootle\": " + (next + 1) + "}")
                            .replace(m.group(), "\"next\": " + (next + 2));
                }
                if (path.equals("core/clubs.json") && clubPlace != null) {
                    return text.replaceFirst("\"id\": \"preston-north-end\",",
                            "\"id\": \"preston-north-end\", \"place\": \"" + clubPlace + "\",");
                }
                return text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    /** Everything seeded that a club's town must not move: names, grounds, and the men generated for the squads. */
    private static List<String> fingerprint(GameData data) {
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        List<String> out = new ArrayList<>();
        for (Club club : DatabaseLoader.getInstance().getClubs()) {
            StringBuilder sb = new StringBuilder(club.getDataId()).append('|').append(club.getName());
            if (club.getStadium() != null) {
                sb.append('|').append(club.getStadium().getCapacity());
            }
            for (Player p : club.getPlayers()) {
                sb.append('|').append(p.getPerson().getName()).append(p.getPerson().getBirthDate());
            }
            out.add(sb.toString());
        }
        return out;
    }

    @Test
    void theShippedPackHasNoPlacesAndLoadsAsBefore() {
        GameData shipped = GameData.loadDefault();
        assertEquals("", shipped.getReport().errorsText());
        assertTrue(shipped.all(GameData.PLACE).isEmpty(), "D42: no places in core before 16 Dec");
        DatabaseLoader.load(shipped, RandomSource.seeded(1888));
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertNull(db.getPlaceByDataId("preston"));
        for (Club club : db.getClubs()) {
            assertNull(club.getPlace(), club.getDataId());
        }
    }

    @Test
    void aPackWithPlacesLoadsThemAndAnUnlinkedClubHasNone() {
        GameData data = shippedWithPlaces(PLACES, null);
        assertEquals("", data.getReport().errorsText());
        assertEquals(2, data.all(GameData.PLACE).size());
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        DatabaseLoader db = DatabaseLoader.getInstance();
        Place preston = db.getPlaceByDataId("preston");
        assertNotNull(preston);
        assertEquals("Preston", preston.getName());
        assertEquals("town", preston.getKind());
        assertEquals("lancashire", preston.getAreaId());
        assertEquals("england", preston.getCountryId());
        assertEquals(List.of("Preston, Lancashire"), preston.getAliases());
        assertNull(db.getClubByDataId("preston-north-end").getPlace());
        assertNull(db.getPlaceByDataId("bootle").getAreaId());
    }

    @Test
    void populationForAYearIsTheLatestFigureOnOrBeforeItOrNothing() {
        DatabaseLoader.load(shippedWithPlaces(PLACES, null), RandomSource.seeded(1888));
        Place preston = DatabaseLoader.getInstance().getPlaceByDataId("preston");
        assertFalse(preston.populationFor(1880).isPresent(), "before the first figure: nothing is guessed");
        assertEquals(96500, preston.populationFor(1881).getAsInt());
        assertEquals(96500, preston.populationFor(1888).getAsInt());
        assertEquals(107000, preston.populationFor(1891).getAsInt());
        assertEquals(107000, preston.populationFor(1950).getAsInt());
        assertFalse(DatabaseLoader.getInstance().getPlaceByDataId("bootle").populationFor(1888).isPresent(),
                "a place with no list has no population");
    }

    @Test
    void aClubLinkResolvesAndChangesNothingElse() {
        List<String> without = fingerprint(GameData.loadDefault());
        GameData linked = shippedWithPlaces(PLACES, "preston");
        assertEquals("", linked.getReport().errorsText());
        List<String> with = fingerprint(linked);
        assertEquals(without, with, "a town link must not move the seeded world");
        Club pne = DatabaseLoader.getInstance().getClubByDataId("preston-north-end");
        assertNotNull(pne.getPlace());
        assertEquals("preston", pne.getPlace().getDataId());
        assertEquals(96500, pne.getPlace().populationFor(1888).getAsInt());
    }

    @Test
    void aClubLinkToAnUnknownPlaceIsAnError() {
        GameData data = shippedWithPlaces(PLACES, "atlantis");
        assertTrue(data.getReport().errorsText().contains("unknown place `atlantis`"), data.getReport().errorsText());
    }

    @Test
    void aBadPlaceIsRejected() {
        String bad = PLACES.replace("96500", "0").replace("\"year\": 1891", "\"year\": 1881")
                .replace("\"kind\": \"town\"", "\"kind\": \"metropolis\", \"towm\": 1");
        String errors = shippedWithPlaces(bad, null).getReport().errorsText();
        assertTrue(errors.contains("must be more than 0"), errors);
        assertTrue(errors.contains("years must be strictly rising"), errors);
        assertTrue(errors.contains("towm"), errors);
        assertTrue(errors.contains("metropolis"), errors);
        String unsourced = shippedWithPlaces(PLACES.replace("\"confidence\": \"placeholder\"}]},",
                "\"confidence\": \"high\"}]},"), null).getReport().errorsText();
        assertTrue(unsourced.contains("needs a source, or confidence `placeholder`"), unsourced);
    }
}
