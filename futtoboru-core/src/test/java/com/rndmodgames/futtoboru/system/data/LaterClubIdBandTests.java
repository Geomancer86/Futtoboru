package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * PARITY-IDS: the later clubs (founding-day entrants, their grounds and men) take their derived ids from a band of
 * their own ({@link IdAllocator#LATER_START}), so a record added to the start world (here a dummy authority, as W65-03
 * added six) moves neither their ids nor their seeded men, and the shipped authorities keep their ids (old saves).
 */
@Tag("slow")
class LaterClubIdBandTests {

    private static final String DUMMY = "{\"id\": \"parity-ids-dummy\", \"name\": \"Dummy Association\","
            + " \"country\": \"england\", \"parent\": \"football-association\", \"level\": 3,"
            + " \"founded\": \"1880-01-01T00:00:00\", \"sources\": [\"https://example.org/dummy\"]}";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** The shipped pack, with {@code extra} dummy authorities appended to authorities.json. */
    private static GameData withDummyAuthorities(int extra) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                if (extra > 0 && path.equals("core/authorities.json")) {
                    StringBuilder add = new StringBuilder();
                    for (int i = 0; i < extra; i++) {
                        add.append(",\n").append(DUMMY.replace("parity-ids-dummy", "parity-ids-dummy-" + i));
                    }
                    int end = text.lastIndexOf(']');
                    return text.substring(0, end).stripTrailing() + add + "\n]\n";
                }
                return text;
            }

            @Override
            public java.util.List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public java.util.List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    private record World(Map<String, Long> authorityIds, List<String> laterMen, long startWorldMax) {
    }

    private static World build(int extra) {
        GameData data = withDummyAuthorities(extra);
        assertEquals("", data.getReport().errorsText());
        DatabaseLoader.chooseStartSeason("1888-89");
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        DatabaseLoader db = DatabaseLoader.getInstance();
        Map<String, Long> authorities = new LinkedHashMap<>();
        for (Authority a : db.getAuthorities()) {
            authorities.put(a.getDataId(), a.getId());
        }
        List<String> later = new ArrayList<>();
        long startMax = 0;
        for (Club club : db.getClubs()) {
            if (club.getStadium() != null && club.getStadium().getId() != null
                    && club.getStadium().getId() >= IdAllocator.LATER_START) {
                later.add(club.getDataId() + " ground " + club.getStadium().getId() + " "
                        + club.getStadium().getCapacity());
            }
            for (Player p : club.getPlayers()) {
                Person man = p.getPerson();
                if (man.getId() >= IdAllocator.LATER_START) {
                    later.add(club.getDataId() + " " + man.getId() + " " + man.getName() + " " + man.getBirthDate()
                            + " " + p.getId());
                }
            }
        }
        for (Person man : db.getPersons()) {
            if (man.getId() >= IdAllocator.LATER_START) {
                later.add("person " + man.getId() + " " + man.getName() + " " + man.getBirthDate());
            }
            if (man.getId() < IdAllocator.LATER_START && man.getId() >= IdAllocator.DERIVED_START) {
                startMax = Math.max(startMax, man.getId());
            }
        }
        return new World(authorities, later, startMax);
    }

    @Test
    void anAddedAuthorityMovesNoLaterClubIdOrSeededMan() {
        World before = build(0);
        World after = build(3);

        assertFalse(before.laterMen().isEmpty(), "1888-89 builds the 1889-90 Football Alliance entrants' men");
        assertEquals(before.laterMen(), after.laterMen());
        for (Map.Entry<String, Long> e : before.authorityIds().entrySet()) {
            assertEquals(e.getValue(), after.authorityIds().get(e.getKey()), "authority " + e.getKey() + " keeps its id");
        }
        Long dummy = after.authorityIds().get("parity-ids-dummy-0");
        assertNotNull(dummy);
        assertTrue(dummy < IdAllocator.LATER_START, "a start-world record stays below the later band: " + dummy);
        assertTrue(before.startWorldMax() < IdAllocator.LATER_START);
    }
}
