package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FILLER-FLAG: a generated club is known by its record's {@code generated: true} (set by the builder that made it), not by
 * the text of its note. A synthetic flag on a real record makes it a filler; the same record without it is not.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FillerFlagTests {

    private static final String ANCHOR = "\"id\": \"preston-north-end\",";

    private static GameData withFlag() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String clubs = base.read("core/clubs.json");
        assertTrue(clubs.contains(ANCHOR), "anchor in core/clubs.json");
        String patched = clubs.replace(ANCHOR, ANCHOR + " \"generated\": true,");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/clubs.json") ? patched : base.read(path);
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
    void theFlagMakesAFillerAndItsAbsenceDoesNot() {
        GameData data = withFlag();
        assertEquals("", data.getReport().errorsText());
        assertTrue(FriendlyReach.isFiller(data.get(GameData.CLUB, "preston-north-end")));
        assertFalse(FriendlyReach.isFiller(data.get(GameData.CLUB, "everton")));
        assertFalse(FriendlyReach.isFiller((com.rndmodgames.futtoboru.system.data.DataRecord) null));
    }

    @Test
    void theShippedQualifyingEntrantsCarryTheFlag() {
        GameData data = GameData.loadDefault();
        assertTrue(FriendlyReach.isFiller(data.get(GameData.CLUB, "nl65-alnwick")), "FA-QUAL65 generated entrant");
        assertFalse(FriendlyReach.isFiller(data.get(GameData.CLUB, "kilmarnock")));
    }
}
