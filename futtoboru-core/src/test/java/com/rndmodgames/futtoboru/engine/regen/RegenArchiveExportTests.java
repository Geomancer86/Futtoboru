package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RG-12 (D75, REGENS.md P4): "Export this world's archive" writes the career's retired men (source B, every club) with
 * their fame as an {@code archive.json} that {@link RegenArchives} reads back profile for profile; the record (A) and
 * imported archives (C) stay out, unloadable profiles are left out, bounds are kept, the same save writes the same file.
 */
class RegenArchiveExportTests {

    @TempDir
    Path mods;

    private static RegenProfile profile(String id, String source, String label) {
        RegenProfile r = new RegenProfile();
        r.setId(id);
        r.setSource(source);
        r.setLabel(label);
        r.setEra(1895);
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setPosition(Position.CENTRE_FORWARD.name());
        r.setRoles(new ArrayList<>(List.of("dribbler", "a \"quoted\" note")));
        TreeMap<String, Double> shape = new TreeMap<>();
        shape.put("speed", 3.4);
        shape.put("heading", -2.1);
        shape.put("passing", 0.5);
        shape.put("kicking", -1.8);
        r.setShape(shape);
        r.setPeakR(0.7346);
        r.setPeakAge(27);
        r.setArc(RegenProfiles.ARC_PRIME);
        r.setTemperament(64.25);
        r.setConstitution(41.0);
        r.setFame(72);
        r.setRetiredSeason(1899);
        return r;
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameDate(LocalDateTime.of(1900, 6, 1, 0, 0));
        g.setSeed(123456789L);
        Club club = new Club();
        club.setId(7L);
        club.setName("Preston North End");
        g.setAllClubs(new ArrayList<>(List.of(club)));
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setCurrentClubId(7L);
        g.setOwner(owner);
        List<RegenProfile> pool = new ArrayList<>();
        pool.add(profile("A:some-man-1860", RegenProfile.RECORD, "Record Man"));
        RegenProfile sourced = profile("B:jimmy-ross-1866", RegenProfile.CAREER, "Jimmy Ross");
        sourced.setPersonDataId("jimmy-ross-1866");
        pool.add(sourced);
        RegenProfile invented = profile("B:p4711", RegenProfile.CAREER, "Bert O'Hara");
        invented.setPosition(Position.FULL_BACK.name());
        invented.setPeakAge(47); // outside the schema: dropped
        invented.setFame(130); // clamped
        pool.add(invented);
        RegenProfile thin = profile("B:p9", RegenProfile.CAREER, "Thin Man");
        thin.setShape(new TreeMap<>(java.util.Map.of("speed", 1.0)));
        pool.add(thin); // the loader would refuse it
        pool.add(profile("C:old.lancs:one", RegenProfile.ARCHIVE, "Archie"));
        g.setRegenProfiles(pool);
        return g;
    }

    @Test
    void onlyLoadableRetireesGoOut() {
        List<RegenProfile> out = RegenArchiveExport.retirees(game());
        assertEquals(List.of("B:jimmy-ross-1866", "B:p4711"), out.stream().map(RegenProfile::getId).toList());
        assertTrue(RegenArchiveExport.retirees(new SaveGame()).isEmpty(), "a game with no pool exports nobody");
    }

    @Test
    void theWrittenArchiveReadsBackProfileForProfile() throws IOException {
        SaveGame g = game();
        RegenArchiveExport.Result r = RegenArchiveExport.export(g, mods.toFile(), "Retired men", "a test");
        assertNotNull(r);
        assertEquals(2, r.men());
        assertEquals("world-preston-north-end-"
                + com.rndmodgames.futtoboru.engine.committee.CommitteeManager.seasonOf(g, g.getGameDate()) + "-6789",
                r.id());
        assertTrue(r.file().isFile());

        List<RegenArchives.Archive> installed = RegenArchives.load(mods.toFile());
        assertEquals(1, installed.size());
        RegenArchives.Archive a = installed.get(0);
        assertEquals(r.id(), a.id());
        assertTrue(a.problems().isEmpty(), a.problems().toString());
        assertEquals("Retired men", a.title());
        assertEquals("a test", a.source());
        assertEquals(2, a.profiles().size());

        RegenProfile ross = a.profiles().get(0);
        RegenProfile original = g.getRegenProfiles().get(1);
        assertEquals("C:" + r.id() + ":jimmy-ross-1866", ross.getId());
        assertEquals(RegenProfile.ARCHIVE, ross.getSource());
        assertEquals(original.getLabel(), ross.getLabel());
        assertEquals(original.getEra(), ross.getEra());
        assertEquals(original.getCountry(), ross.getCountry());
        assertEquals(original.getBirthArea(), ross.getBirthArea());
        assertEquals(original.getPosition(), ross.getPosition());
        assertEquals(original.getRoles(), ross.getRoles(), "roles with quotes survive");
        assertEquals(original.getShape(), ross.getShape());
        assertEquals(0.735, ross.getPeakR(), 1e-9);
        assertEquals(27, ross.getPeakAge());
        assertEquals(RegenProfiles.ARC_PRIME, ross.getArc());
        assertEquals(64.3, ross.getTemperament(), 1e-9);
        assertEquals(41.0, ross.getConstitution(), 1e-9);
        assertEquals(72, ross.getFame(), "his fame goes with him");
        assertEquals("jimmy-ross-1866", ross.getPersonDataId(), "a sourced man keeps his data id (shared cooldown)");

        RegenProfile bert = a.profiles().get(1);
        assertEquals("C:" + r.id() + ":p4711", bert.getId());
        assertEquals("Bert O'Hara", bert.getLabel());
        assertEquals(Position.FULL_BACK.name(), bert.getPosition());
        assertNull(bert.getPeakAge(), "a peak age outside 15-45 is dropped");
        assertEquals(RegenProfiles.ARC_PRIME, bert.getArc(), "the arc stays");
        assertEquals(100, bert.getFame(), "fame clamped to 0-100");
        assertNull(bert.getPersonDataId(), "an invented man carries no data id");
    }

    @Test
    void theSameSaveWritesTheSameFileAndAnExportReplacesTheLast() throws IOException {
        String one = RegenArchiveExport.toJson(game(), "T", "S");
        assertEquals(one, RegenArchiveExport.toJson(game(), "T", "S"));
        RegenArchiveExport.Result first = RegenArchiveExport.export(game(), mods.toFile(), "T", "S");
        RegenArchiveExport.Result again = RegenArchiveExport.export(game(), mods.toFile(), "T", "S");
        assertEquals(first.file(), again.file());
        assertEquals(one, new String(Files.readAllBytes(again.file().toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void nothingIsWrittenWithoutRetireesOrAModFolder() {
        SaveGame g = game();
        assertNull(RegenArchiveExport.export(g, null, "T", "S"));
        g.getRegenProfiles().removeIf(r -> RegenProfile.CAREER.equals(r.getSource()));
        assertNull(RegenArchiveExport.export(g, mods.toFile(), "T", "S"));
        assertFalse(mods.resolve(RegenArchiveExport.archiveId(g)).toFile().exists());
        String empty = RegenArchiveExport.toJson(g, "T", "S");
        assertTrue(RegenArchives.parse("x", empty).problems().isEmpty(), empty);
    }

    @Test
    void idsAreValidAndUniqueInTheFile() {
        Set<String> used = new HashSet<>();
        RegenProfile odd = profile("B:Ödd Man!", RegenProfile.CAREER, "X");
        assertEquals("dd-man", RegenArchiveExport.uniqueId(odd, used));
        assertEquals("dd-man-2", RegenArchiveExport.uniqueId(odd, used));
        assertEquals("man", RegenArchiveExport.uniqueId(profile("B:!!", RegenProfile.CAREER, "X"), used));
        assertEquals("world", RegenArchiveExport.archiveId(new SaveGame()), "an empty game still gives an id");
        assertEquals("\"a\\\"b\\\\c\\n\"", RegenArchiveExport.quote("a\"b\\c\n"));
    }
}
