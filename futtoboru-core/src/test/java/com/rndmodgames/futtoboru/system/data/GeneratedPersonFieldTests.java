package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** PREP-FILL: a person may carry the optional boolean {@code generated} (a filler man); one without it loads as before. */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class GeneratedPersonFieldTests {

    private static GameData withPeople(String from, String to) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String people = base.read("core/people.json");
        assertTrue(people.contains(from), "anchor in people.json");
        String patched = people.replace(from, to);
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/people.json") ? patched : base.read(path);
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

    private static final String ANCHOR = "\"id\": \"fred-dewhurst-1863\",";

    @Test
    void generatedTrueLoads() {
        GameData data = withPeople(ANCHOR, ANCHOR + " \"generated\": true,");
        assertEquals("", data.getReport().errorsText());
        assertNotNull(data.get(GameData.PERSON, "fred-dewhurst-1863"));
    }

    @Test
    void personWithoutItStillLoads() {
        GameData data = GameData.loadDefault();
        assertEquals("", data.getReport().errorsText());
        assertNotNull(data.get(GameData.PERSON, "fred-dewhurst-1863"));
    }

    @Test
    void generatedMustBeABoolean() {
        GameData data = withPeople(ANCHOR, ANCHOR + " \"generated\": \"yes\",");
        assertTrue(data.getReport().errorsText().contains("generated"), data.getReport().errorsText());
    }
}
