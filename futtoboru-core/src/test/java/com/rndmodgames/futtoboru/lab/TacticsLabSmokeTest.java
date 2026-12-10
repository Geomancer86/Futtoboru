package com.rndmodgames.futtoboru.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticFiles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** TAC-LAB-01: a tiny lab (2 candidates, 1 round on a field of 2, instant engine) is the same bytes twice. */
@Tag("slow")
class TacticsLabSmokeTest extends BaseTest {

    @AfterAll
    static void reloadDatabase() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void candidatesAreSeededAndAllowedByTheSeason() {
        TacticCatalogue cat = TacticCatalogue.loadDefault();
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        List<Tactic> a = TacticCandidates.generate(cat, roles, 1888, "england", 6, RandomSource.seeded(5));
        List<Tactic> b = TacticCandidates.generate(cat, roles, 1888, "england", 6, RandomSource.seeded(5));
        assertEquals(6, a.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(TacticFiles.toJson(a.get(i), "x", cat), TacticFiles.toJson(b.get(i), "x", cat));
            assertTrue(TacticCandidates.STYLES.contains(TacticCandidates.styleOf(a.get(i), cat)));
        }
    }

    @Test
    void sameSeedTwiceGivesTheSameBytes(@TempDir Path tmp) throws Exception {
        TacticsLab.Config cfg = new TacticsLab.Config("1888-89", "", 2, 1, 2, "instant", 86L);
        File one = tmp.resolve("one").toFile();
        File two = tmp.resolve("two").toFile();
        new TacticsLab(cfg).run(one);
        new TacticsLab(cfg).run(two);
        List<String> names = names(one);
        assertEquals(names, names(two));
        assertTrue(names.contains("dominant.txt") && names.contains("summary.csv"), names.toString());
        assertTrue(names.stream().anyMatch(n -> n.endsWith(TacticFiles.EXTENSION)), names.toString());
        assertTrue(names.stream().anyMatch(n -> n.endsWith(".readme.txt")), names.toString());
        for (String n : names) {
            assertEquals(Files.readString(one.toPath().resolve(n)), Files.readString(two.toPath().resolve(n)), n);
        }
        assertFalse(Files.readString(one.toPath().resolve("dominant.txt")).isBlank());
    }

    private static List<String> names(File dir) throws Exception {
        try (Stream<Path> s = Files.list(dir.toPath())) {
            return s.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }
}
