package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.ModPacks;

/**
 * MOD-01b (D56): a mod data pack's club is in a new world, a save made with the pack lists it and loads again with
 * it installed; without it the load gives a clear "missing pack" result, never a crash.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class ModPackSaveTests extends BaseTest {

    private static final long SEED = 1888L;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance(); // the next class loads the shipped data again
    }

    @Test
    void aSaveWithThePackReloadsAndWithoutItReportsTheMissingPack() {
        DatabaseLoader.load(ModPacks.load(), RandomSource.seeded(SEED));
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club modClub = db.getClubByDataId(ModPacks.CLUB);
        assertNotNull(modClub, "the mod's club is in the database");
        assertEquals(11, modClub.getPlayers().size());
        assertEquals("Fixture Lane", modClub.getStadium().getName());
        assertTrue(CalendarRules.declares(1930), "the mod season's calendar applies"); // PACK-19: fixture on 1930-31

        SaveGame game = NewGameFixture.newGameInSession(application);
        assertTrue(game.getAllClubs().stream().anyMatch(c -> ModPacks.CLUB.equals(c.getDataId())),
                "the mod's club is in the new 1888-89 world");
        String text = SaveCodec.encode(game, "With a mod", LocalDateTime.of(2026, 12, 3, 12, 0));
        assertEquals(List.of(), SaveCodec.missingPacks(new JsonReader().parse(text), List.of("core", ModPacks.PACK)));
        assertEquals(List.of(ModPacks.PACK), SaveCodec.missingPacks(new JsonReader().parse(text), List.of("core")),
                "the header lists the pack");

        // installed: loads, the club and its men with it
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club again = loaded.getGame().getAllClubs().stream().filter(c -> ModPacks.CLUB.equals(c.getDataId()))
                .findFirst().orElse(null);
        assertNotNull(again);
        assertEquals(11, again.getPlayers().size());

        // not installed: a clear result naming the pack
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(SEED));
        LoadResult missing = SaveCodec.decode(text);
        assertFalse(missing.isLoaded());
        assertEquals(LoadResult.Status.MISSING_PACK, missing.getStatus());
        assertEquals(List.of(ModPacks.PACK), missing.getMissingPacks());
        assertTrue(missing.getMessage().contains(ModPacks.PACK), missing.getMessage());
    }

    @Test
    void aSaveWithoutAPackListMissesNothing() {
        assertEquals(List.of(), SaveCodec.missingPacks(new JsonReader().parse("{\"saveVersion\": 5}"), List.of("core")));
        assertEquals(List.of("a.b"), SaveCodec.missingPacks(new JsonReader().parse(
                "{\"packs\": [{\"id\": \"CORE\"}, {\"id\": \"a.b\"}, {\"id\": \"a.b\"}, 3]}"), List.of("core")));
    }
}
