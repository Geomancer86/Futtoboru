package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;

/**
 * GameData (P2-4): the same rules as tools/data/validate.py, on the shipped data and on small fixture packs
 * under src/test/resources/gamedata-fixtures. No libGDX application is needed.
 */
@Tag("slow") // D111: 39 s, over the 2 s of a per-merge test
class GameDataTests {

    private static GameData fixture(String name) {
        return GameData.load(new GameData.ClasspathSource("gamedata-fixtures/" + name));
    }

    private static void assertError(GameData data, String fragment) {
        String errors = data.getReport().errorsText();
        assertTrue(errors.contains(fragment), "expected an error with `" + fragment + "`, got:\n" + errors);
    }

    @Test
    void shippedDataLoadsWithZeroErrors() {
        GameData data = GameData.loadDefault();

        assertEquals("", data.getReport().errorsText());
        // CONT-01/03: the continental files load as history and their organisers resolve to confederation bodies
        assertEquals(List.of("copa-libertadores", "cup-winners-cup", "european-cup", "fairs-cup", "mitropa-cup"), // CONT-05/06
                data.continental().all().stream().map(ContinentalCompetitions.Competition::id).toList());
        assertEquals(10, data.continental().get("european-cup").editions().size());
        assertEquals("uefa", data.continentalOrganiser("european-cup").id());
        assertEquals("conmebol", data.continentalOrganiser("copa-libertadores").id());
        assertEquals(List.of("core", "season-1889-90", "season-1890-91", "season-1891-92", "season-1892-93", "season-1893-94", "season-1894-95", "season-1895-96", "season-1896-97", "season-1897-98", "season-1898-99", "season-1899-1900", "season-1900-01", "season-1901-02", "season-1905-06", "season-1919-20", "season-1925-26", "season-1965-66", "season-1893", "season-1891", "season-1965", "season-1890", "season-1967"),
                data.getPacks()); // START-89, PACK-90, PACK-91 (follow-on), PACK-92, PACK-98, PACK-05, PACK-19, C2-18a, PACK-96, PACK-97, ARG-PLAY-8
        // the 35 clubs of the 1888-89 world + SCO-1890's 11 Scottish League founders (they enter on 30 April 1890)
        // + PACK-89: the 19 league-less Scottish clubs of 1890-91 (11 moved in from the season packs, numbers kept)
        assertEquals(65, data.all(GameData.CLUB).stream().filter(r -> "core".equals(r.pack)).count()); // START-89: core only
        assertEquals(java.util.Set.of("abercorn", "cambuslang", "celtic", "cowlairs", "dumbarton", "heart-of-midlothian",
                "rangers", "renton", "st-mirren", "third-lanark", "vale-of-leven",
                // PACK-90: the Irish League's founders (14 March 1890) outside the 1888-89 world (Linfield is in it)
                "clarence", "cliftonville", "distillery", "glentoran", "milford", "oldpark", "ulster",
                // PACK-89: the league-less Scottish clubs enter that day too
                "leith-athletic", "hibernian", "kilmarnock", "mossend-swifts", "queens-park", "partick-thistle",
                "east-stirlingshire", "kilbirnie", "montrose", "hurlford", "greenock-morton", "motherwell", "raith-rovers",
                "ayr", "alloa-athletic", "linthouse", "royal-albert", "moffat", "dykebar"), data.laterClubs("1888-89"));
        // + REF-02: Marindin, Clegg and Hughes, men of the match-officials list;
        // H-01b data fixes (539 after slice 4, see REVIEW_1888-89_FINDINGS) + 3 R-03 pool men outside every squad,
        // + SCO-1890's staged Scots and generated fillers (206)
        // + PACK-89: 24 staged Scots, 38 men moved in from the season packs, 148 generated fillers (964)
        // + NAT-ARG67: 684 own records of the sourced Argentina capped men (people of the data only, no squad names one) (1648)
        assertEquals(1648, data.all(GameData.PERSON).stream().filter(r -> "core".equals(r.pack)).count()); // START-89: core only
        assertEquals(36, data.all(GameData.POOL_REGION).size()); // 13 core + ARG-POOL buenos-aires, rosario (season-1893) + FIX-ARG65-POOLS 5 (season-1965) + ENG65-POOLS 16 (season-1965-66)
        assertEquals(65, data.records("squad", "1888-89").size()); // PACK-89: + the 19 league-less Scottish squads
        assertEquals(2, data.get(GameData.SEASON, "1888-89").children().size());
        // the same warnings validate.py gives (copied rosters, short squad, placeholders...)
        assertFalse(data.getReport().getWarnings().isEmpty());
    }

    @Test
    void validFixtureLoadsAndResolvesReferences() {
        GameData data = fixture("valid");

        assertEquals("", data.getReport().errorsText());
        DataRecord preston = data.get(GameData.CLUB, "preston-north-end");
        assertNotNull(preston);
        assertEquals("england", preston.ref("country"));
        assertEquals(Integer.valueOf(1880), preston.integer("founded"));
        // ids are compared ignoring case
        assertNotNull(data.get(GameData.CLUB, "Preston-North-End"));
        assertNull(data.get(GameData.CLUB, "everton"));
    }

    @Test
    void unknownFieldIsAnErrorAndTheRecordIsSkipped() {
        GameData data = fixture("unknown-field");

        assertError(data, "unknown field `fundation`");
        assertNull(data.get(GameData.CLUB, "preston-north-end"));
        assertNotNull(data.get(GameData.CLUB, "queens-park"));
    }

    @Test
    void danglingReferenceIsAnErrorAndTheRecordIsSkipped() {
        GameData data = fixture("dangling");

        assertError(data, "unknown country `atlantis`");
        assertNull(data.get(GameData.CLUB, "preston-north-end"));
        assertEquals(1, data.all(GameData.CLUB).size());
    }

    @Test
    void duplicateIdIgnoringCaseIsAnError() {
        GameData data = fixture("duplicate");

        assertError(data, "duplicate club id `PRESTON-NORTH-END`");
        // the first record keeps the id
        assertEquals("preston-north-end", data.get(GameData.CLUB, "preston-north-end").id());
        assertEquals(2, data.all(GameData.CLUB).size());
    }

    @Test
    void aliasesResolveRenamedIds() {
        GameData data = fixture("alias");

        assertEquals("", data.getReport().errorsText());
        // a club refers to `england`, renamed to `england-and-wales`
        DataRecord club = data.get(GameData.CLUB, "preston-north-end-fc");
        assertEquals("england-and-wales", club.ref("country"));
        // a lookup by the old id finds the renamed record
        assertEquals(club, data.get(GameData.CLUB, "preston-north-end"));
        assertEquals("preston-north-end-fc", data.resolve(GameData.CLUB, "PRESTON-NORTH-END"));
    }

    @Test
    void unlistedFileIsAnError() {
        assertError(fixture("unlisted"), "`extra.json` exists but is not listed in `files`");
    }

    @Test
    void listedButMissingFileIsAnError() {
        GameData.ClasspathSource valid = new GameData.ClasspathSource("gamedata-fixtures/valid");
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/clubs.json") ? null : valid.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return null;
            }

            @Override
            public List<String> listFolders() {
                return null;
            }
        });

        assertError(data, "core/clubs.json: file listed but missing");
        assertTrue(data.all(GameData.CLUB).isEmpty());
        assertEquals(2, data.all(GameData.COUNTRY).size());
    }

    @Test
    void badIdNumberAndDateAreErrors() {
        GameData data = fixture("bad-values");

        assertError(data, "bad id `Preston North End`");
        assertError(data, "founded: expected a whole number");
        assertError(data, "born: expected a date yyyy, yyyy-mm or yyyy-mm-dd");
        assertTrue(data.all(GameData.CLUB).isEmpty());
        assertTrue(data.all(GameData.PERSON).isEmpty());
    }

    @Test
    void missingIndexIsReportedNotThrown() {
        GameData data = GameData.load(new GameData.ClasspathSource("no-such-folder"));

        assertError(data, "index.txt: missing");
        assertTrue(data.all(GameData.CLUB).isEmpty());
    }

    @Test
    void dataRuntimeIdsAreUniqueDeterministicAndBelowGameIds() {
        GameData first = GameData.loadDefault();
        GameData second = GameData.loadDefault();

        Set<Long> seen = new HashSet<>();
        for (String kind : GameData.KINDS) {
            for (DataRecord r : first.all(kind)) {
                assertTrue(r.runtimeId() >= IdAllocator.DATA_START && r.runtimeId() < IdAllocator.GAME_START, r.where());
                assertTrue(seen.add(r.runtimeId()), "runtime id used twice: " + r.where());
                assertEquals(r.runtimeId(), second.get(kind, r.id()).runtimeId(), "same id on every load: " + r.where());
            }
        }
        assertTrue(first.getDataIdAllocator().peek() > seen.size());
    }

    @Test
    void shippedRuntimeIdsComeFromTheRegistry() {
        GameData data = GameData.loadDefault();

        for (String warning : data.getReport().getWarnings()) {
            assertFalse(warning.contains("ids.json"), warning);
        }
        // the registry kept the ids the load order gave before it existed (P2-5)
        assertEquals(1L, data.get(GameData.CLUB, "preston-north-end").runtimeId());
        assertEquals(40L, data.get(GameData.CONTINENT, "europe").runtimeId());
        assertEquals(914L, data.get(GameData.EDITION, "fa-cup-1888-89").runtimeId());
        for (String kind : GameData.KINDS) {
            for (DataRecord r : data.all(kind)) {
                assertTrue(r.runtimeId() <= IdAllocator.REGISTRY_MAX, r.where());
                assertEquals(Long.valueOf(r.runtimeId()), data.numberOf(kind, r.id()));
            }
        }
        assertEquals(IdAllocator.DERIVED_START, data.getDataIdAllocator().peek());
        assertEquals(1, data.getDataVersion());
    }

    @Test
    void removedAddedOrRenamedRecordsDoNotShiftOtherRuntimeIds() {
        GameData before = fixture("registry");
        GameData after = fixture("registry-changed");

        assertEquals("", before.getReport().errorsText());
        assertEquals("", after.getReport().errorsText());
        assertTrue(after.getReport().getWarnings().isEmpty(), after.getReport().getWarnings().toString());

        // queens-park removed (retired), vale-of-leven added first in the file, preston renamed with an alias
        assertEquals(before.get(GameData.CLUB, "renton").runtimeId(), after.get(GameData.CLUB, "renton").runtimeId());
        assertEquals(before.get(GameData.COUNTRY, "scotland").runtimeId(),
                after.get(GameData.COUNTRY, "scotland").runtimeId());
        assertEquals(before.get(GameData.CLUB, "preston-north-end").runtimeId(),
                after.get(GameData.CLUB, "preston-north-end-fc").runtimeId());
        assertEquals(Long.valueOf(1), after.numberOf(GameData.CLUB, "preston-north-end"));
        assertEquals(7L, after.get(GameData.CLUB, "vale-of-leven").runtimeId());
        assertNull(after.numberOf(GameData.CLUB, "queens-park"));
    }

    @Test
    void aPackWithoutRegistryGetsTemporaryIdsAndAWarning() {
        GameData data = fixture("valid");

        assertTrue(data.getReport().getWarnings().toString().contains("core/ids.json: missing"));
        assertTrue(data.get(GameData.CLUB, "preston-north-end").runtimeId() >= IdAllocator.DERIVED_START);
    }

    @Test
    void partialBirthDatesKeepWhatIsKnown() {
        Random rng = new Random(42);
        for (int i = 0; i < 200; i++) {
            LocalDateTime yearOnly = BirthDates.complete("1865", rng);
            assertEquals(1865, yearOnly.getYear());

            LocalDateTime yearMonth = BirthDates.complete("1866-02", rng);
            assertEquals(1866, yearMonth.getYear());
            assertEquals(2, yearMonth.getMonthValue());
            assertTrue(yearMonth.getDayOfMonth() <= 28);
        }
        assertEquals(LocalDateTime.of(1863, 12, 16, 0, 0), BirthDates.complete("1863-12-16", rng));
        // the same seed gives the same dates
        assertEquals(BirthDates.complete("1865", new Random(7)), BirthDates.complete("1865", new Random(7)));
    }

    @Test
    void everyShippedSquadPlayerHasAPositionAndSourcedDribblingIsRead() {
        GameData data = GameData.loadDefault();
        for (DataRecord sq : data.records("squad", "1888-89")) {
            Map<String, Position> positions = data.squadPositions(sq);
            assertEquals(new HashSet<>(sq.refs("players")), positions.keySet(), sq.where());
        }
        assertFalse(data.getReport().getWarnings().toString().contains("no position"));
        DataRecord blackburn = data.squadOf("blackburn-rovers");
        assertEquals(Position.CENTRE_FORWARD, data.squadPositions(blackburn).get("jack-southworth-1866"));
        assertEquals(Integer.valueOf(18), data.squadDribbling(blackburn).get("jack-southworth-1866"));
        assertNull(data.squadDribbling(blackburn).get("herby-arthur-1863")); // no source: derived in the game
    }

    /** P2-14: the season calendar and the cup's neutral grounds are checked as strictly as validate.py does */
    @Test
    void theCalendarAndNeutralGroundsAreReadAndTyposAreErrors() {
        GameData shipped = GameData.loadDefault();
        DataRecord season = shipped.get(GameData.SEASON, "1888-89");
        assertNotNull(season.raw("calendar"), "1888-89 has a calendar");
        assertEquals(List.of("fa-cup"), season.refs("calendar.cups[0].competition"));
        DataRecord cup = shipped.get(GameData.EDITION, "fa-cup-1888-89");
        assertEquals(List.of("kennington-oval"), cup.refs("neutralVenues.rounds[1].grounds"));

        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String seasonJson = base.read("core/seasons/1888-89/season.json");
        GameData data = withSeason(base, seasonJson
                .replace("\"midweek\": \"wednesday\"", "\"midweek\": \"caturday\"")
                .replace("\"onOrAfter\": \"10-01\",", "") // the cup's opening rule without an anchor
                .replace("\"properFrom\": \"02-01\"", "\"properFrom\": \"02-30\"")
                .replace("\"laterDraws\": \"open-draw\"", "\"laterDraws\": \"open-draw\", \"kickOff\": \"15:00\""));
        assertError(data, "caturday");
        assertError(data, "exactly one of `onOrAfter` / `onOrBefore`");
        assertError(data, "a month-day MM-DD");
        assertError(data, "unknown field `kickOff`");

        // an unknown neutral ground is reported and left out of the round's list (the edition stays)
        GameData ground = withSeason(base, seasonJson.replace("\"kennington-oval\"", "\"no-such-ground\""));
        assertError(ground, "unknown ground `no-such-ground`");
        assertTrue(ground.get(GameData.EDITION, "fa-cup-1888-89").refs("neutralVenues.rounds[1].grounds").isEmpty());
    }

    /** The shipped data with another 1888-89 season.json */
    private static GameData withSeason(GameData.Source base, String seasonJson) {
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/seasons/1888-89/season.json") ? seasonJson : base.read(path);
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

    @Test
    void badPositionOrDribblingIsAnErrorAndTheSquadIsSkipped() {
        GameData.Source base = SeasonPackFixture.coreOnly(); // START-89: core only
        String squads = base.read("core/seasons/1888-89/squads.json")
                .replace("\"fred-dewhurst-1863\": { \"position\": \"inside-right\"",
                        "\"fred-dewhurst-1863\": { \"position\": \"wizard\"")
                .replace("\"jack-edwards-1867\": {", "\"someone-else-1860\": {")
                .replaceAll("(?<k>\"archie-hunter-1859\": \\{\\s*\"value\": )18,", "${k}30,"); // the dribbling entry only, not footballIq values
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/seasons/1888-89/squads.json") ? squads : base.read(path);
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

        assertError(data, "expected one of");
        assertError(data, "`someone-else-1860` is not a player of this squad");
        assertError(data, "value 30 is outside 3-23");
        assertTrue(data.getReport().getWarnings().toString().contains("`jack-edwards-1867`: no position"));
        assertNull(data.squadOf("preston-north-end")); // a broken record is skipped, like any other
        assertNotNull(data.squadOf("everton"));
    }

    /** The shipped pack with some files replaced by a function of their text (tests of broken data). */
    private static GameData shippedWith(Map<String, java.util.function.UnaryOperator<String>> edits) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                java.util.function.UnaryOperator<String> edit = edits.get(path);
                return text == null || edit == null ? text : edit.apply(text);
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

    @Test
    void historyFactsAndTextsAreLoadedAndExposed() {
        GameData data = GameData.loadDefault();

        DataRecord preston = data.get(GameData.CLUB, "preston-north-end");
        assertEquals("cricket", preston.str("origin"));
        assertTrue(preston.refs("rivals").contains("blackburn-rovers"));
        // symmetric: Blackburn lists Preston back
        assertTrue(data.get(GameData.CLUB, "blackburn-rovers").refs("rivals").contains("preston-north-end"));
        List<HistoryName> nicknames = data.nicknames(preston);
        assertEquals("The Invincibles", nicknames.get(0).getName());
        assertTrue(nicknames.get(0).isPeriod() && nicknames.get(0).usedIn(1889) && !nicknames.get(0).usedIn(1880));
        assertFalse(nicknames.get(1).isPeriod());
        assertEquals("St Luke's", data.nameHistory(data.get(GameData.CLUB, "wolverhampton-wanderers")).get(0).getName());
        assertEquals("The Old Warhorse",
                data.nicknames(data.get(GameData.PERSON, "archie-hunter-1859")).get(0).getName());

        DataRecord villa = data.squadOf("aston-villa");
        assertEquals(5, data.squadFanTiers(villa).get("archie-hunter-1859").intValue());

        HistoryText text = data.historyText(GameData.CLUB, "preston-north-end", "es"); // falls back to English
        assertNotNull(text.getHook());
        assertFalse(text.getHistory().isEmpty());
        assertNotNull(text.getSeason("1888-89"));
        assertTrue(text.getSources().get(0).startsWith("http"));
        assertNotNull(data.historyText(GameData.PERSON, "john-goodall-1863", "en").getBio());
        assertNull(data.historyText(GameData.CLUB, "nobody", "en"));
    }

    @Test
    void brokenHistoryDataIsReported() {
        GameData data = shippedWith(Map.of(
                "core/text/en/history.json", t -> t.replace("\"preston-north-end\": {", "\"atlantis-fc\": {"),
                "core/seasons/1888-89/squads.json", t -> t.replace("\"archie-hunter-1859\": 5", "\"archie-hunter-1859\": 7")));

        assertError(data, "unknown club `atlantis-fc`");
        assertError(data, "tier must be a whole number 0-5");
        assertNull(data.historyText(GameData.CLUB, "atlantis-fc", "en"));
    }

    @Test
    void brokenNicknameAndOriginAreReported() {
        GameData data = shippedWith(Map.of("core/clubs.json",
                t -> t.replace("\"name\": \"The Lilywhites\",", "\"name\": \"The Lilywhites\", \"to\": 1800, \"from\": 1900,")
                        .replace("\"origin\": \"cricket\"", "\"origin\": \"pub\"")));

        assertError(data, "`from` 1900 is after `to` 1800");
        assertError(data, "expected one of");
    }

    @Test
    void idAllocatorNeverRepeats() {
        IdAllocator ids = new IdAllocator();
        assertEquals(IdAllocator.GAME_START, ids.nextId());
        assertEquals(IdAllocator.GAME_START + 1, ids.nextId());
        ids.reserveUpTo(IdAllocator.GAME_START + 10);
        assertEquals(IdAllocator.GAME_START + 11, ids.nextId());
    }
}
