package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.history.SeasonHistory;

/**
 * PREP-DRY: PACK-89 on a temp copy. {@code python tools/data/staging.py promote --season 1889-90 --dry-run --out DIR}
 * builds a complete gamedata copy (core never touched, D42) with the staged 1889-90 season and the records it needs;
 * this loads that copy with {@link GameData} and checks the edition, members, a squad and the history load with no
 * errors. Skipped when python or the staging pack is not there (a jar-only checkout).
 */
@Tag("slow")
class StagedPackDryRunTests {

    private static final String SEASON = "1889-90";
    private static GameData data;

    @BeforeAll
    static void load() throws Exception {
        Path repo = repoRoot();
        assumeTrue(repo != null, "no tools/data/staging.py above " + System.getProperty("user.dir"));
        assumeTrue(Files.exists(repo.resolve("docs/data/staging/seasons/" + SEASON + "/season.json")), "no staged season");
        Path out = Path.of(System.getProperty("user.dir"), "target", "dryrun", SEASON).toAbsolutePath();
        Process p = null;
        for (String python : new String[] { "python", "python3", "py" }) {
            try {
                p = new ProcessBuilder(python, repo.resolve("tools/data/staging.py").toString(), "promote", "--season",
                        SEASON, "--dry-run", "--out", out.toString()).directory(repo.toFile())
                                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
                break;
            } catch (IOException e) {
                p = null;
            }
        }
        assumeTrue(p != null, "python not found");
        assumeTrue(p.waitFor(120, TimeUnit.SECONDS), "the dry run did not finish");
        assertEquals(0, p.exitValue(), "the dry run promote has blockers or validator errors: run it by hand");
        data = GameData.load(new DirSource(out));
    }

    private static Path repoRoot() {
        for (Path d = Path.of(System.getProperty("user.dir")).toAbsolutePath(); d != null; d = d.getParent()) {
            if (Files.exists(d.resolve("tools/data/staging.py"))) {
                return d;
            }
        }
        return null;
    }

    @Test
    void theCopyLoadsWithoutErrorsAndKeepsTheStartSeason() {
        assertTrue(data.getReport().getErrors().isEmpty(), String.valueOf(data.getReport().getErrors()));
        assertEquals("1888-89", data.startSeason(), "a staged season gives rules and reference only");
        assertNotNull(data.get(GameData.SEASON, SEASON));
    }

    @Test
    void theLeagueEditionHasItsTwelveMembers() {
        DataRecord e = data.get(GameData.EDITION, "football-league-" + SEASON);
        assertNotNull(e);
        assertEquals("football-league", e.ref("competition"));
        List<String> members = e.refs("participants");
        assertEquals(12, members.size());
        assertTrue(members.contains("preston-north-end") && members.contains("stoke"));
        assertNotNull(data.get(GameData.EDITION, "fa-cup-" + SEASON));
    }

    @Test
    void aSquadLoadsWithItsMen() {
        List<DataRecord> squads = data.records("squad", SEASON);
        assertFalse(squads.isEmpty());
        DataRecord preston = squads.stream().filter(s -> "preston-north-end".equals(s.ref("club"))).findFirst()
                .orElse(null);
        assertNotNull(preston, "Preston's 1889-90 squad");
        assertTrue(preston.refs("players").size() >= 11, "a full XI of sourced men");
        for (String person : preston.refs("players")) {
            assertNotNull(data.get(GameData.PERSON, person), person);
        }
    }

    @Test
    void theHistoryLoadsAsReference() {
        List<SeasonHistory> h = SeasonHistory.of(data, SEASON);
        assertFalse(h.isEmpty());
        assertTrue(h.stream().anyMatch(x -> x.id().equals("history-league-table-" + SEASON)));
    }

    /** The data root as a folder on disk (the loader only knows the classpath and test overlays). */
    private static final class DirSource implements GameData.Source {
        private final Path root;

        DirSource(Path root) {
            this.root = root;
        }

        @Override
        public String read(String path) {
            try {
                Path f = root.resolve(path);
                return Files.isRegularFile(f) ? stripBom(Files.readString(f, StandardCharsets.UTF_8)) : null;
            } catch (IOException e) {
                return null;
            }
        }

        private static String stripBom(String s) {
            return s.startsWith("﻿") ? s.substring(1) : s;
        }

        @Override
        public List<String> listJson(String folder) {
            Path dir = folder.isEmpty() ? root : root.resolve(folder);
            if (!Files.isDirectory(dir)) {
                return null;
            }
            try (Stream<Path> s = Files.walk(dir)) {
                List<String> out = new ArrayList<>();
                s.filter(p -> p.toString().endsWith(".json")).forEach(p -> out.add(
                        dir.relativize(p).toString().replace(File.separatorChar, '/')));
                return out;
            } catch (IOException e) {
                return null;
            }
        }

        @Override
        public List<String> listFolders() {
            File[] files = root.toFile().listFiles(File::isDirectory);
            List<String> out = new ArrayList<>();
            if (files != null) {
                for (File f : files) {
                    out.add(f.getName());
                }
            }
            return out;
        }
    }
}
