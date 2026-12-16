package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.data.GameData;

/** CLUB-RENAME-LIVE: a dated rename takes effect on its day during play; no chain, no change; the past keeps the old name. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class ClubRenamesTests extends BaseTest {

    @Test
    void aClubCrossingItsRenameDayTakesTheNewNameWithNewsAndKeepsTheOldForThePast() {
        GameData data = GameData.loadDefault();
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club united = world.club(0);
        united.setDataId("newton-heath");
        united.setName("Newton Heath");
        Club villa = world.club(1);
        villa.setDataId("aston-villa");
        villa.setName("Aston Villa");
        own(world, villa);
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        united.setCountry(england);
        villa.setCountry(england);
        List<Message> out = new ArrayList<>();

        assertTrue(ClubRenames.daily(world.game, data, LocalDateTime.of(1901, 12, 1, 9, 0), out::add).isEmpty());
        assertEquals("Newton Heath", united.getName());

        List<Club> renamed = ClubRenames.daily(world.game, data, LocalDateTime.of(1902, 4, 1, 9, 0), out::add);
        assertEquals(List.of(united), renamed);
        assertEquals("Manchester United", united.getName());
        assertEquals("Aston Villa", villa.getName(), "no chain: never changes");
        assertEquals(1, out.size());
        assertTrue(out.get(0).getPlainTextMessage().contains("Newton Heath"), out.get(0).getPlainTextMessage());
        assertTrue(out.get(0).getPlainTextMessage().contains("Manchester United"));
        assertFalse(out.get(0).getPlainTextMessage().contains("{"));

        assertEquals("Newton Heath", united.nameInYear(1901), "history keeps the old name");
        assertEquals("Manchester United", united.nameInYear(1902));

        assertTrue(ClubRenames.daily(world.game, data, LocalDateTime.of(1902, 5, 1, 9, 0), out::add).isEmpty(),
                "applied once");
        assertEquals(1, out.size());
    }

    @Test
    void theOwnClubGetsALetter() {
        GameData data = GameData.loadDefault();
        EngineTestWorld world = new EngineTestWorld(application, 1);
        Club united = world.club(0);
        united.setDataId("newton-heath");
        united.setName("Newton Heath");
        own(world, united);
        List<Message> out = new ArrayList<>();
        ClubRenames.daily(world.game, data, LocalDateTime.of(1903, 1, 1, 9, 0), out::add);
        assertEquals(1, out.size());
        assertEquals(ClubRenames.MSG_TYPE, out.get(0).getMessageType());
        assertTrue(out.get(0).getPlainTextMessage().contains("The committee"), out.get(0).getPlainTextMessage());
    }

    private static void own(EngineTestWorld world, Club club) {
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }
}
