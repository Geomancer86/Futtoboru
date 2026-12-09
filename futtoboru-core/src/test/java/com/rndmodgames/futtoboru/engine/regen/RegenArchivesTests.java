package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePoolsAccess;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-11 (D75, REGENS.md §3 source C, P4): {@code archive.json} in a mod folder loads as source C profiles (bad
 * profiles skipped with a reason), a career opts into archives by id, their profiles join the pool once and every door
 * draws them (same seed, same regens), and the choice and the profiles survive save and load.
 */
class RegenArchivesTests extends BaseTest {

    private static final LocalDateTime START = LocalDateTime.of(1889, 5, 1, 0, 0);
    private static final int SEASON = 1889;

    @TempDir
    Path mods;

    private static String shape() {
        StringBuilder s = new StringBuilder("{");
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            s.append(i == 0 ? "" : ",").append('"').append(attrs[i]).append("\":").append((i * 7) % 11 - 5);
        }
        return s.append("}").toString();
    }

    private static String profile(String id, String extra) {
        // the overrides come first: a JSON object read by libGDX keeps the first of a repeated key
        return "{\"id\":\"" + id + "\"" + extra + ",\"label\":\"Archie " + id + "\",\"era\":1885,"
                + "\"country\":\"england\",\"birthArea\":\"lancashire\",\"position\":\"right-wing\",\"peakR\":0.8123,"
                + "\"peakAge\":23,\"temperament\":70,\"constitution\":30,\"fame\":60,\"roles\":[\"dribbler\"],"
                + "\"shape\":" + shape() + "}";
    }

    private static String archive(String... profiles) {
        return "{\"format\":1,\"title\":\"Old Lancashire\",\"source\":\"a test\",\"profiles\":["
                + String.join(",", profiles) + "]}";
    }

    @Test
    void aGoodArchiveLoadsAsSourceCProfiles() {
        RegenArchives.Archive a = RegenArchives.parse("old.lancs", archive(profile("one", ""), profile("two",
                ",\"position\":\"FULL_BACK\",\"peakAge\":31,\"dataId\":\"some-man-1860\"")));
        assertTrue(a.problems().isEmpty(), a.problems().toString());
        assertEquals("Old Lancashire", a.title());
        assertEquals("a test", a.source());
        assertEquals(2, a.profiles().size());
        RegenProfile one = a.profiles().get(0);
        assertEquals("C:old.lancs:one", one.getId());
        assertEquals(RegenProfile.ARCHIVE, one.getSource());
        assertEquals("Archie one", one.getLabel());
        assertEquals(1885, one.getEra());
        assertEquals(Position.RIGHT_WING.name(), one.getPosition(), "a position by its data id");
        assertEquals(0.812, one.getPeakR(), 1e-9);
        assertEquals(RegenProfiles.ARC_EARLY, one.getArc(), "the arc from the peak age when not given");
        assertEquals(RegenProfiles.SHAPE_ATTRIBUTES.length, one.getShape().size());
        assertEquals(List.of("dribbler"), one.getRoles());
        assertNull(one.getPersonDataId());
        RegenProfile two = a.profiles().get(1);
        assertEquals(Position.FULL_BACK.name(), two.getPosition(), "a position by its enum name");
        assertEquals(RegenProfiles.ARC_LATE, two.getArc());
        assertEquals("some-man-1860", two.getPersonDataId());
    }

    @Test
    void badProfilesAreSkippedWithAReasonAndTheRestLoad() {
        RegenArchives.Archive a = RegenArchives.parse("bad", archive(profile("ok", ""),
                profile("ok", ""), // repeated id
                profile("high", ",\"peakR\":1.5"),
                profile("odd", ",\"position\":\"goalhanger\""),
                "{\"id\":\"noera\",\"label\":\"X\",\"country\":\"england\",\"peakR\":0.5,\"shape\":" + shape() + "}",
                "{\"id\":\"thin\",\"label\":\"X\",\"era\":1890,\"country\":\"england\",\"peakR\":0.5,"
                        + "\"shape\":{\"speed\":1}}",
                "{\"id\":\"alien\",\"label\":\"X\",\"era\":1890,\"country\":\"england\",\"peakR\":0.5,"
                        + "\"shape\":{\"speed\":1,\"magic\":3,\"heading\":2}}",
                "{\"id\":\"Upper\",\"label\":\"X\"}"));
        assertEquals(1, a.profiles().size(), a.profiles().toString());
        assertEquals(7, a.problems().size(), a.problems().toString());
        String all = a.problems().toString();
        assertTrue(all.contains("repeated") && all.contains("peakR") && all.contains("goalhanger")
                && all.contains("era") && all.contains("at least") && all.contains("magic") && all.contains("id"), all);

        RegenArchives.Archive broken = RegenArchives.parse("broken", "[1, 2");
        assertTrue(broken.profiles().isEmpty());
        assertEquals(1, broken.problems().size());
        RegenArchives.Archive newer = RegenArchives.parse("newer", "{\"format\":9,\"profiles\":[]}");
        assertTrue(newer.problems().get(0).contains("newer"), newer.problems().toString());
        RegenArchives.Archive none = RegenArchives.parse("none", "{\"title\":\"T\"}");
        assertTrue(none.problems().get(0).contains("profiles"));
    }

    @Test
    void theModFolderIsReadInFolderOrderAndOnlyFoldersWithAnArchive() throws IOException {
        write("zz.later", archive(profile("z", "")));
        write("aa.first", "﻿" + archive(profile("a", ""), profile("b", "")));
        Files.createDirectories(mods.resolve("plain.pack")); // no archive.json: not an archive
        write("Bad Name", archive(profile("x", "")));
        List<RegenArchives.Archive> all = RegenArchives.load(mods.toFile());
        assertEquals(List.of("aa.first", "zz.later"), all.stream().map(RegenArchives.Archive::id).toList());
        assertEquals(2, all.get(0).profiles().size(), "a byte-order mark is read past");
        assertTrue(RegenArchives.load(null).isEmpty());
        assertTrue(RegenArchives.load(mods.resolve("missing").toFile()).isEmpty());
    }

    @Test
    void theCareerChoiceIsKeptSortedAndLeavesNoMarkWhenEmpty() {
        SaveGame g = new SaveGame();
        assertTrue(WorldOptions.regenArchives(g).isEmpty());
        WorldOptions.recordRegenArchives(g, List.of("zz.later", "aa.first", " ", "a,b"));
        assertEquals(List.of("aa.first", "zz.later"), WorldOptions.regenArchives(g));
        assertEquals("aa.first,zz.later", WorldOptions.nonDefault(g).get(WorldOptions.REGEN_ARCHIVES));
        WorldOptions.recordRegenArchives(g, List.of());
        assertNull(g.getWorld().get(WorldOptions.REGEN_ARCHIVES));
        assertFalse(WorldOptions.nonDefault(g).containsKey(WorldOptions.REGEN_ARCHIVES));
    }

    @Test
    void chosenArchivesJoinThePoolOnceAsCopies() {
        RegenArchives.Archive a = RegenArchives.parse("aa.first", archive(profile("a", ""), profile("b", "")));
        RegenArchives.Archive z = RegenArchives.parse("zz.later", archive(profile("z", "")));
        SaveGame g = new SaveGame();
        assertEquals(0, RegenArchives.addTo(g, List.of(a)), "no pool yet: nothing");
        g.setRegenProfiles(new ArrayList<>());
        WorldOptions.recordRegenArchives(g, List.of("zz.later"));
        List<RegenArchives.Archive> chosen = RegenArchives.chosen(g, List.of(a, z));
        assertEquals(List.of(z), chosen);
        assertEquals(1, RegenArchives.addTo(g, chosen));
        assertEquals(0, RegenArchives.addTo(g, chosen), "a second add is a no-op");
        assertEquals(1, RegenArchives.inPool(g));
        RegenProfile inPool = g.getRegenProfiles().get(0);
        assertEquals(z.profiles().get(0), inPool);
        assertNotSame(z.profiles().get(0), inPool, "the loaded archive is never the pool's");

        SaveGame off = new SaveGame();
        off.setRegenProfiles(new ArrayList<>());
        WorldOptions.recordRegens(off, false, null);
        assertEquals(0, RegenArchives.addTo(off, List.of(a)), "regens off: no archive joins");
    }

    // ------------------------------------------------------------------------------------------- the doors

    private static SaveGame gameWithArchive(String extra) {
        SaveGame g = new SaveGame();
        g.setRegenProfiles(new ArrayList<>());
        RegenArchives.addTo(g, List.of(RegenArchives.parse("old.lancs", archive(profile("archie", extra)))));
        return g;
    }

    private static List<String> regens(SaveGame g, long seed) {
        List<String> out = new ArrayList<>();
        RandomSource root = RandomSource.seeded(seed);
        for (int n = 0; n < 120; n++) {
            for (RegenProfile r : g.getRegenProfiles()) {
                r.setLastRegenSeason(null); // one template only: let every man try it
            }
            Candidate c = CandidatePoolsAccess.generated(g, "lancashire", SEASON, START,
                    root.fork("recruit:cand:" + SEASON + ":lancashire:" + n), Regens.Door.of(g));
            String of = c.getPlayer().getPerson().getRegenOf();
            out.add(of == null ? "-" : of + " " + c.getPlayer().getPerson().getName() + " "
                    + c.getPlayer().getPerson().getLastname());
        }
        return out;
    }

    @Test
    void theDoorsDrawArchiveTemplatesAndTheSameSeedGivesTheSameRegens() {
        SaveGame g = gameWithArchive("");
        List<String> first = regens(g, 11L);
        long made = first.stream().filter(s -> s.startsWith("C:old.lancs:archie")).count();
        assertTrue(made >= 15, "about a third of the young men take after the archived man: " + made);
        assertEquals(first, regens(gameWithArchive(""), 11L), "same seed, same regens");
        assertTrue(first.stream().noneMatch(s -> s.contains("Archie archie")), "never the archived man's own name");
    }

    @Test
    void anArchivedManThisWorldKnowsIsDrawnThroughItsOwnProfile() {
        SaveGame g = gameWithArchive(",\"dataId\":\"old-man-1860\"");
        Regens.Door door = new Regens.Door(g.getRegenProfiles(), new HashSet<>(), WorldMode.HISTORICAL);
        assertEquals(1, door.eligible("england", SEASON).size(), "alone, the archived man is a template");

        RegenProfile record = RegenArchives.copy(g.getRegenProfiles().get(0));
        record.setId("A:old-man-1860");
        record.setSource(RegenProfile.RECORD);
        g.getRegenProfiles().add(record);
        door = new Regens.Door(g.getRegenProfiles(), new HashSet<>(), WorldMode.HISTORICAL);
        List<RegenProfile> fit = door.eligible("england", SEASON);
        assertEquals(List.of("A:old-man-1860"), fit.stream().map(RegenProfile::getId).toList());
        door = new Regens.Door(g.getRegenProfiles(), new HashSet<>(Set.of("d:old-man-1860")), WorldMode.HISTORICAL);
        assertTrue(door.eligible("england", SEASON).isEmpty(), "never while he still plays");
        assertTrue(new Regens.Door(gameWithArchive("").getRegenProfiles(), new HashSet<>(), WorldMode.HISTORICAL)
                .eligible("scotland", SEASON).isEmpty(), "same country only outside Sandbox");
    }

    @Test
    void theChoiceAndTheArchiveProfilesSurviveASaveRoundTrip() {
        SaveGame g = gameWithArchive("");
        WorldOptions.recordRegenArchives(g, List.of("old.lancs"));
        g.getRegenProfiles().get(0).setLastRegenSeason(1890);
        LocalDateTime at = LocalDateTime.of(2000, 1, 1, 0, 0);
        String saved = SaveCodec.encode(g, "RG-11", at);
        LoadResult back = SaveCodec.decode(saved);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(List.of("old.lancs"), WorldOptions.regenArchives(back.getGame()));
        assertEquals(g.getRegenProfiles(), back.getGame().getRegenProfiles());
        assertEquals(new TreeMap<>(g.getRegenProfiles().get(0).getShape()),
                back.getGame().getRegenProfiles().get(0).getShape());
        assertEquals(saved, SaveCodec.encode(back.getGame(), "RG-11", at), "save, load, save is the same text");
    }

    private void write(String folder, String text) throws IOException {
        Path dir = Files.createDirectories(mods.resolve(folder));
        Files.write(dir.resolve(RegenArchives.FILE), text.getBytes(StandardCharsets.UTF_8));
    }
}
