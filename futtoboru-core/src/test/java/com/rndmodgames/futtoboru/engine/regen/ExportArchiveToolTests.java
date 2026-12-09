package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.RegenProfile;

/**
 * RG-13 (D75, REGENS.md §8 P4): what {@code tools/data/export_archive.py} writes is what the game's loader reads. The
 * sample file is the tool's output for {@code tools/data/testdata/export_archive_sample.csv} (the tool's pytest keeps it
 * current), so a change to either side of the schema breaks one of the two tests.
 */
class ExportArchiveToolTests {

    private static String sample() throws IOException {
        Path p = Paths.get("..", "tools", "data", "testdata", "export_archive_sample.json");
        if (!Files.isRegularFile(p)) {
            p = Paths.get("tools", "data", "testdata", "export_archive_sample.json"); // run from the repo root
        }
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    @Test
    void theToolsArchiveLoadsWholeAsSourceC() throws IOException {
        RegenArchives.Archive a = RegenArchives.parse("rg13.sample", sample());
        assertTrue(a.problems().isEmpty(), "problems: " + a.problems());
        assertEquals("RG-13 sample", a.title());
        assertEquals(3, a.profiles().size());

        RegenProfile back = a.profiles().get(0);
        assertEquals("C:rg13.sample:sample.one", back.getId());
        assertEquals(RegenProfile.ARCHIVE, back.getSource());
        assertEquals("Arthur Inventa", back.getLabel());
        assertEquals(1925, back.getEra());
        assertEquals("FULL_BACK", back.getPosition());
        assertEquals(0.7, back.getPeakR(), 1e-9);
        assertEquals(26, back.getPeakAge());
        assertEquals(RegenProfiles.ARC_PRIME, back.getArc());
        assertEquals(60, back.getFame());
        assertEquals(5, back.getShape().size());
        assertTrue(back.getShape().get("tackling") > 0 && back.getShape().get("speed") < 0);
        assertNull(back.getPersonDataId());

        // a man with no attribute columns takes the shape of his position and rating: every attribute
        RegenProfile derived = a.profiles().get(1);
        assertEquals("INSIDE_LEFT", derived.getPosition());
        assertEquals(RegenProfiles.SHAPE_ATTRIBUTES.length, derived.getShape().size());
        assertEquals(java.util.List.of("clever-passer", "skilful-dribbler"), derived.getRoles());

        RegenProfile keeper = a.profiles().get(2);
        assertEquals("GOALKEEPER", keeper.getPosition());
        assertEquals("argentina", keeper.getCountry());
        assertTrue(keeper.getShape().get("shotStopping") > keeper.getShape().get("speed"));
    }
}
