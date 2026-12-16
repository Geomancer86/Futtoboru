package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * MOD-01b (D56): data packs in {@code <game>/mods/data/<pack>/} load after core with the same checks; a pack that
 * cannot load as a whole is reported and skipped, a broken record inside a pack is skipped like a core one, and
 * nothing a mod does breaks the core data.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class ModPackLoadTests {

    private static GameData CORE = GameData.load(SeasonPackFixture.coreOnly()); // START-89: core only

    @TempDir
    Path mods;

    @Test
    void theFixturePackLoadsAfterCore() {
        GameData data = ModPacks.load();
        assertEquals(List.of(), data.getReport().getErrors(), "the fixture pack is valid data");
        assertEquals(List.of("core", ModPacks.PACK), data.getPacks());
        assertEquals(List.of(ModPacks.PACK), data.getModPacks());
        assertTrue(data.getPackVersions().containsKey(ModPacks.PACK), "the save header lists it");
        // its club, season and era event, with numbers from its own ids.json range
        assertNotNull(data.get(GameData.CLUB, ModPacks.CLUB));
        assertEquals(100_000L, data.numberOf(GameData.CLUB, ModPacks.CLUB));
        assertNotNull(data.get(GameData.SEASON, ModPacks.SEASON));
        assertEquals("1888-89", data.squadOf(ModPacks.CLUB).season());
        assertTrue(data.era().events().stream().anyMatch(e -> e.id().equals(ModPacks.EVENT)));
        assertEquals(CORE.era().events().size() + 1, data.era().events().size());
        // a pack may add start seasons; the core one stays the default start
        assertEquals(List.of("1888-89", ModPacks.SEASON), data.getStartSeasons());
        assertEquals("1888-89", data.startSeason());
        // the core records keep their numbers
        assertEquals(CORE.numberOf(GameData.CLUB, "preston-north-end"), data.numberOf(GameData.CLUB, "preston-north-end"));
        assertEquals(CORE.all(GameData.CLUB).size() + 1, data.all(GameData.CLUB).size());
    }

    @Test
    void noModsFolderMeansCoreOnly() {
        GameData data = GameData.load(SeasonPackFixture.coreOnly(), mods.resolve("absent").toFile());
        assertEquals(List.of("core"), data.getPacks());
        assertEquals(CORE.getReport().getErrors(), data.getReport().getErrors());
        assertNull(GameData.getModsFolder(), "tests never read the machine's mods folder");
    }

    @Test
    void aFolderWithoutPackJsonIsIgnored() throws IOException {
        Files.createDirectories(mods.resolve("notes"));
        Files.writeString(mods.resolve("notes/readme.json"), "{}");
        GameData data = load();
        assertEquals(List.of("core"), data.getPacks());
        assertEquals(List.of(), data.getReport().getErrors());
        assertTrue(data.getReport().getWarnings().stream().anyMatch(w -> w.contains("no pack.json")));
    }

    /** RG-11: a regen archive is no data: alone in a folder it is no "no pack.json" warning, beside a pack no error */
    @Test
    void aRegenArchiveIsNotReadAsData() throws IOException {
        Files.createDirectories(mods.resolve("old.lancs"));
        Files.writeString(mods.resolve("old.lancs").resolve(GameData.ARCHIVE_FILE), "{\"profiles\":[]}");
        Path pack = ModPacks.copyPack(mods, ModPacks.PACK);
        Files.writeString(pack.resolve(GameData.ARCHIVE_FILE), "{\"profiles\":[]}");
        GameData data = load();
        assertEquals(List.of("core", ModPacks.PACK), data.getPacks());
        assertEquals(List.of(), data.getReport().getErrors(), data.getReport().errorsText());
        assertFalse(data.getReport().getWarnings().stream().anyMatch(w -> w.contains("no pack.json")));
    }

    @Test
    void aPackListingAMissingFileIsSkipped() throws IOException {
        Path pack = ModPacks.copyPack(mods, "fixture.broken");
        edit(pack.resolve("pack.json"), s -> s.replace("\"id\": \"" + ModPacks.PACK + "\"", "\"id\": \"fixture.broken\"")
                .replace("\"clubs.json\",", "\"clubs.json\", \"missing.json\","));
        assertSkipped(load(), "fixture.broken", "`missing.json` is listed but missing");
    }

    @Test
    void aPackWithInvalidJsonIsSkipped() throws IOException {
        ModPacks.copyPack(mods, ModPacks.PACK);
        Files.writeString(mods.resolve(ModPacks.PACK).resolve("clubs.json"), "[ { \"id\": ");
        assertSkipped(load(), ModPacks.PACK, "`clubs.json` is not valid UTF-8 JSON");
    }

    @Test
    void aPackWhoseIdDiffersFromItsFolderIsSkipped() throws IOException {
        ModPacks.copyPack(mods, "fixture.other-name");
        assertSkipped(load(), "fixture.other-name", "differs from its folder");
    }

    @Test
    void aPackWithoutIdsJsonIsSkipped() throws IOException {
        Path pack = ModPacks.copyPack(mods, ModPacks.PACK);
        Files.delete(pack.resolve("ids.json"));
        edit(pack.resolve("pack.json"), s -> s.replace("\"ids.json\",", ""));
        assertSkipped(load(), ModPacks.PACK, "no ids.json");
    }

    @Test
    void aPackWhoseRangeOverlapsALoadedPackIsSkipped() throws IOException {
        ModPacks.copyPack(mods, ModPacks.PACK);
        Path copy = ModPacks.copyPack(mods, "fixture.zz-copy");
        edit(copy.resolve("pack.json"), s -> s.replace("\"id\": \"" + ModPacks.PACK + "\"", "\"id\": \"fixture.zz-copy\""));
        GameData data = load();
        assertEquals(List.of("core", ModPacks.PACK), data.getPacks(), "the first pack (folder order) loads");
        assertEquals(List.of("fixture.zz-copy"), data.getSkippedMods());
        assertEquals(1, data.getReport().getErrors().size(), data.getReport().errorsText());
        assertTrue(data.getReport().errorsText().contains("overlaps pack `" + ModPacks.PACK + "`"));
    }

    @Test
    void aBrokenRecordIsSkippedAndTheRestOfThePackLoads() throws IOException {
        Path pack = ModPacks.copyPack(mods, ModPacks.PACK);
        edit(pack.resolve("clubs.json"), s -> s.replace("\"founded\": 1880,", "\"founded\": 1880, \"colour\": \"red\","));
        GameData data = load();
        assertEquals(List.of("core", ModPacks.PACK), data.getPacks());
        String errors = data.getReport().errorsText();
        assertTrue(errors.contains("unknown field `colour`"), errors);
        assertNull(data.get(GameData.CLUB, ModPacks.CLUB), "the broken club is skipped");
        assertNull(data.squadOf(ModPacks.CLUB), "its squad goes with it");
        assertNotNull(data.get(GameData.SEASON, ModPacks.SEASON), "the rest of the pack loads");
        assertNotNull(data.get(GameData.PERSON, "fixture.ken-kay-1864"));
        assertNotNull(data.get(GameData.CLUB, "preston-north-end"));
    }

    @Test
    void aBrokenEraFileIsSkippedAndTheCoreEraStays() throws IOException {
        Path pack = ModPacks.copyPack(mods, ModPacks.PACK);
        edit(pack.resolve("era/events.json"), s -> s.replace("ball.massMinG", "ball.noSuchParameter"));
        GameData data = load();
        assertTrue(data.getReport().errorsText().contains("era events skipped"), data.getReport().errorsText());
        assertNotNull(data.era(), "the core era still loads");
        assertEquals(CORE.era().events().size(), data.era().events().size());
        assertNotNull(data.get(GameData.CLUB, ModPacks.CLUB), "the pack's other files load");
    }

    @Test
    void aModIdClashingWithCoreIsReportedAndCoreWins() throws IOException {
        Path pack = ModPacks.copyPack(mods, ModPacks.PACK);
        edit(pack.resolve("grounds.json"), s -> s.replace("\"fixture.athletic-ground\"", "\"deepdale\""));
        edit(pack.resolve("seasons/1888-89/squads.json"), s -> s.replace("\"fixture.athletic-ground\"", "\"deepdale\""));
        edit(pack.resolve("ids.json"), s -> s.replace("\"fixture.athletic-ground\"", "\"deepdale\""));
        GameData data = load();
        assertTrue(data.getReport().errorsText().contains("duplicate ground id `deepdale`"), data.getReport().errorsText());
        assertEquals(CORE.numberOf(GameData.GROUND, "deepdale"), data.numberOf(GameData.GROUND, "deepdale"));
        assertEquals("core", data.get(GameData.GROUND, "deepdale").pack);
    }

    private GameData load() {
        return GameData.load(SeasonPackFixture.coreOnly(), mods.toFile());
    }

    private static void assertSkipped(GameData data, String pack, String why) {
        assertEquals(List.of("core"), data.getPacks());
        assertEquals(List.of(pack), data.getSkippedMods());
        assertFalse(data.getPackVersions().containsKey(pack));
        assertNull(data.get(GameData.CLUB, ModPacks.CLUB));
        String errors = data.getReport().errorsText();
        assertTrue(errors.contains(pack + "/pack.json: mod pack skipped") && errors.contains(why), errors);
        assertEquals(CORE.getReport().getErrors().size() + 1, data.getReport().getErrors().size(), errors);
        assertEquals(CORE.era().events().size(), data.era().events().size());
    }

    private static void edit(Path file, UnaryOperator<String> change) throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        String changed = change.apply(text);
        if (changed.equals(text)) {
            throw new IllegalStateException("edit changed nothing in " + file);
        }
        Files.writeString(file, changed, StandardCharsets.UTF_8);
    }
}
