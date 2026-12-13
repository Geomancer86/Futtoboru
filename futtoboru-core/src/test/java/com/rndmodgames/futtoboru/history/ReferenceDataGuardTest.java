package com.rndmodgames.futtoboru.history;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * D17: the real results ({@code results.json}, {@code result} records) are reference data. In main code only the
 * {@code history} package (the history screens' data) reads them; engine calibration reads them in test code.
 * Fails when anything else in main code reads them, so they can't drift into scheduling or deciding a match.
 *
 * <p>LOAD-02 (docs/design/SEASON_PACKS.md §2, §7): the same for the other reference parts of a season pack: a
 * season's real AGM outcomes ({@code seasons/<season>/history.json}, record kind {@code season_history}) and the
 * real members and entries of its editions ({@code participants}, {@code GameData.EDITION} records). Only the
 * loader's start path (DatabaseLoader reads the start season's participants as start state) and {@code history/}
 * may read them; a running career takes its members from the save (its own vote).
 */
class ReferenceDataGuardTest {

    private static final Path MAIN = Paths.get("src", "main", "java");
    private static final String ALLOWED = "com/rndmodgames/futtoboru/history/";
    /** GameData only declares the file kinds and their field specs. */
    private static final String LOADER = "com/rndmodgames/futtoboru/system/data/GameData.java";
    /** The start path: the start season's editions are the new career's start state (LOAD-02). */
    private static final String START_PATH = "com/rndmodgames/futtoboru/system/DatabaseLoader.java";
    static final Pattern READS = Pattern.compile("records\\s*\\(\\s*\"result\"|\\bReferenceResults\\b|results\\.json");
    /** Season-pack reference beyond the results: AGM history, edition participants, edition records. */
    static final Pattern PACK_READS = Pattern.compile("records\\s*\\(\\s*\"season_history\"|\\bSeasonHistory\\b|seasons/[^\"]*history\\.json"
            + "|\\brefs?\\s*\\(\\s*\"participants\"|GameData\\.EDITION\\b");

    @Test
    void onlyTheHistoryPackageReadsRealResults() throws IOException {
        List<String> hits = scan(READS, Set.of(LOADER));
        assertTrue(hits.isEmpty(), "real results are reference data (D17); read them through history/ only:\n"
                + String.join("\n", hits));
    }

    @Test
    void onlyTheStartPathAndHistoryReadSeasonPackReference() throws IOException {
        // NG-WORLD's ResearchDepth only rates the start season's data on the New Game screen (display, never read by play)
        List<String> hits = scan(PACK_READS, Set.of(LOADER, START_PATH,
                "com/rndmodgames/futtoboru/system/newgame/ResearchDepth.java",
                // New Game's league shape counts the start season's divisions and clubs for display (start path)
                "com/rndmodgames/futtoboru/system/newgame/NewCareerBuilder.java",
                // PROMO-91: AI-only foreign leagues (Scotland, Ireland) have no vote of their own, so their membership
                // follows the season's edition at rollover, as the AI Argentine league follows its real seasons
                // (producer 5 Dec). Membership only, never matches; a league holding the player's club is skipped (D17).
                "com/rndmodgames/futtoboru/engine/season/LeagueRollCall.java",
                // ARG65-07b: the AI Argentine pyramid's new affiliates (clubs the season's sourced edition lists that no league
                // holds) join from the edition's participants: membership only, never matches or results (D17); it reads
                // no results.json / "result" records (the READS guard above still covers this file)
                "com/rndmodgames/futtoboru/engine/season/PyramidRollCall.java",
                // ARG67-04: regional divisions read the edition's participants for names-only tables, route checks and
                // the load-time join of a division no league holds yet: membership only, never matches or results (D17);
                // a division whose league exists (the player's included) is skipped, never re-seeded from history
                "com/rndmodgames/futtoboru/engine/season/RegionalLeagues.java"));
        assertTrue(hits.isEmpty(), "a season's real members, entries and AGM outcomes are start state of the start"
                + " season (DatabaseLoader) or reference (history/), never read by play (D17, LOAD-02):\n"
                + String.join("\n", hits));
    }

    private static List<String> scan(Pattern pattern, Set<String> exempt) throws IOException {
        List<String> hits = new ArrayList<>();
        if (!Files.isDirectory(MAIN)) {
            return hits; // not run from the module directory
        }
        int scanned = 0;
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                scanned++;
                String rel = MAIN.relativize(f).toString().replace('\\', '/');
                if (rel.startsWith(ALLOWED) || exempt.contains(rel)) {
                    continue;
                }
                if (pattern.matcher(Files.readString(f)).find()) {
                    hits.add(rel);
                }
            }
        }
        assertTrue(scanned > 100, "scanned the main sources");
        return hits;
    }

    @Test
    void detectorFindsReads() {
        assertTrue(READS.matcher("data.records(\"result\", season)").find());
        assertTrue(READS.matcher("ReferenceResults.entries(data, s)").find());
        assertTrue(!READS.matcher("data.records(\"squad\", season)").find());
        assertTrue(PACK_READS.matcher("e.refs(\"participants\")").find());
        assertTrue(PACK_READS.matcher("data.get(GameData.EDITION, id)").find());
        assertTrue(PACK_READS.matcher("data.records(\"season_history\", null)").find());
        assertTrue(PACK_READS.matcher("\"core/seasons/1889-90/history.json\"").find());
        assertTrue(PACK_READS.matcher("SeasonHistory.adjustments(data, s, e)").find(), "the typed reader too (GD-PACK)");
        assertTrue(!PACK_READS.matcher("\"text/en/history.json\"").find(), "club history texts are not AGM reference");
        assertTrue(!PACK_READS.matcher("edition.getParticipantClubsIds()").find(), "the save's own lists are play");
    }
}
