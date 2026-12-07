package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.season.Ageing;
import com.rndmodgames.futtoboru.engine.season.Ceiling;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-4 (D75, REGENS.md P2): the regen profile pool. Source A is read off the sourced men of a real 1888-89 save (an old
 * save, v5, so its pool is built on load), field by field, and the same world gives the same pool twice; source B
 * takes the profile of a man of the player's club and of an AI club when they leave for good (the W-10 exit and the
 * 1 May rollover); the pool survives save and load unchanged and the load is idempotent.
 */
@Tag("slow")
class RegenProfilesTests {

    private static final String OLD_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(1888L), config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static String oldSave() throws IOException {
        try (InputStream in = new GZIPInputStream(
                RegenProfilesTests.class.getClassLoader().getResourceAsStream(OLD_SAVE))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static SaveGame load() throws IOException {
        LoadResult loaded = SaveCodec.decode(oldSave());
        assertTrue(loaded.isLoaded(), loaded.toString());
        return loaded.getGame();
    }

    private static GameData data() {
        return DatabaseLoader.getInstance().getGameData();
    }

    @Test
    void anOldSaveLoadsWithAPoolReadFromTheRecord() throws IOException {
        assertFalse(oldSave().contains("regenProfiles"), "written before RG-4");
        SaveGame g = load();
        List<RegenProfile> pool = g.getRegenProfiles();
        assertNotNull(pool);
        assertTrue(pool.size() > 100, "sourced men in an 1888 world: " + pool.size());
        for (RegenProfile r : pool) {
            assertEquals(RegenProfile.RECORD, r.getSource(), r.toString());
            assertNotNull(r.getPersonDataId());
            assertEquals("A:" + r.getPersonDataId(), r.getId());
        }
    }

    @Test
    void recordProfilesMatchTheMenTheyAreReadFrom() throws IOException {
        SaveGame g = load();
        LocalDate day = g.getGameDate().toLocalDate();
        int season = CommitteeManager.seasonOf(g, g.getGameDate());
        int checked = 0;
        int withRoles = 0;
        for (Club club : g.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (p.getPerson() == null || p.getPerson().getDataId() == null || checked >= 40) {
                    continue;
                }
                RegenProfile r = find(g.getRegenProfiles(), "A:" + p.getPerson().getDataId());
                assertNotNull(r, p.getPerson().getDataId());
                if (!p.getPerson().getId().equals(r.getPersonId())) {
                    // a real man two squads list (e.g. pat-gallocher-1865, clubs 7 and 9): one profile, read at the
                    // club of lower id; this copy is not the one read
                    continue;
                }
                assertEquals(p.getPosition() == null ? null : p.getPosition().name(), r.getPosition());
                assertEquals(p.getPerson().getCountry() == null ? null : p.getPerson().getCountry().getDataId(),
                        r.getCountry());
                assertEquals(p.getPerson().getBirthArea(), r.getBirthArea());
                assertEquals(p.getPerson().getReputation(), r.getFame());
                assertEquals(season, r.getEra());
                assertTrue(r.getLabel().endsWith(p.getPerson().getLastname()), r.getLabel());
                assertEquals(RegenProfiles.shape(p), r.getShape());
                assertTrue(r.getShape().size() >= 20, r.getShape().toString());
                assertEquals(p.getKicking() - mean(p), r.getShape().get("kicking"), 0.051, "kicking relative to his mean");
                double peak = Math.max(Ceiling.currentR(p),
                        p.getRatingBasis() != null && p.getRatingBasis().r() != null ? p.getRatingBasis().r() : 0);
                assertEquals(peak, r.getPeakR(), 0.0006);
                if (p.getPerson().getBirthDate() != null) {
                    assertEquals(ContractTerms.age(p, day), r.getPeakAge());
                    assertEquals(RegenProfiles.arcOf(r.getPeakAge()), r.getArc());
                }
                assertNotNull(r.getTemperament());
                assertNotNull(r.getConstitution());
                withRoles += r.getRoles().isEmpty() ? 0 : 1;
                checked++;
            }
        }
        assertEquals(40, checked);
        assertTrue(withRoles > 0, "1888-89 squads carry sourced role notes");
    }

    @Test
    void theSameWorldGivesTheSamePoolTwice() throws IOException {
        SaveGame g = load();
        List<RegenProfile> once = RegenProfiles.record(g, data());
        List<RegenProfile> twice = RegenProfiles.record(g, data());
        assertEquals(once, twice);
        assertEquals(g.getRegenProfiles(), once, "the pool the load built is the record of the world it holds");
        assertFalse(RegenProfiles.ensure(g, data()), "a game with a pool keeps it");
    }

    @Test
    void aManOfThePlayersClubLeavesHisProfileWhenLostForGood() throws IOException {
        SaveGame g = load();
        Club mine = g.getCurrentClub();
        assertNotNull(mine);
        Player p = mine.getPlayers().get(0);
        int season = CommitteeManager.seasonOf(g, g.getGameDate());
        double r = Ceiling.currentR(p);
        int before = g.getRegenProfiles().size();
        Ageing.leaveForGood(g, mine, p, season);
        assertEquals(before + 1, g.getRegenProfiles().size());
        RegenProfile b = g.getRegenProfiles().get(before);
        assertEquals(RegenProfile.CAREER, b.getSource());
        assertEquals(season, b.getRetiredSeason());
        assertEquals(p.getPerson().getId(), b.getPersonId());
        assertEquals(p.getPosition() == null ? null : p.getPosition().name(), b.getPosition());
        assertTrue(b.getPeakR() >= Math.round(r * 1000) / 1000.0 - 1e-9);
        Ageing.leaveForGood(g, mine, p, season);
        assertEquals(before + 1, g.getRegenProfiles().size(), "captured once");
    }

    @Test
    void anAiClubsVeteranLeavesHisProfileAtTheRollover() throws IOException {
        SaveGame g = load();
        Club mine = g.getCurrentClub();
        Club ai = null;
        for (Club c : g.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        Player old = ai.getPlayers().get(0);
        LocalDate day = LocalDate.of(1889, 5, 1);
        old.getPerson().setBirthDate(LocalDateTime.of(1840, 1, 1, 0, 0)); // 49: nobody plays on past 45
        List<Ageing.Retirement> gone = Ageing.run(g, 1888, day);
        assertTrue(gone.stream().anyMatch(x -> x.player() == old));
        List<RegenProfile> career = new ArrayList<>();
        for (RegenProfile r : g.getRegenProfiles()) {
            if (RegenProfile.CAREER.equals(r.getSource())) {
                career.add(r);
            }
        }
        assertEquals(gone.size(), career.size(), "every retiree leaves one profile");
        RegenProfile b = career.stream().filter(r -> old.getPerson().getId().equals(r.getPersonId())).findFirst()
                .orElse(null);
        assertNotNull(b);
        assertEquals(1888, b.getRetiredSeason());
        RegenProfile a = find(g.getRegenProfiles(), "A:" + old.getPerson().getDataId());
        if (a != null && a.getPeakR() != null && a.getPeakR() > Math.round(Ceiling.currentR(old) * 1000) / 1000.0) {
            assertEquals(a.getPeakR(), b.getPeakR(), "his best is his record, not his last decline");
            assertEquals(a.getPeakAge(), b.getPeakAge());
        }
    }

    @Test
    void thePoolSurvivesSaveAndLoad() throws IOException {
        SaveGame g = load();
        Club mine = g.getCurrentClub();
        Ageing.leaveForGood(g, mine, mine.getPlayers().get(0), CommitteeManager.seasonOf(g, g.getGameDate()));
        Player free = null;
        for (Player p : g.getAllPlayers()) {
            if (p.getPerson() != null && p.getPerson().getDataId() == null && p.getPerson().getCurrentClubId() != null) {
                free = p;
                break;
            }
        }
        if (free != null) {
            Club his = g.getClubById(free.getPerson().getCurrentClubId());
            Ageing.leaveForGood(g, his, free, 1888);
        }
        List<RegenProfile> pool = new ArrayList<>(g.getRegenProfiles());
        String saved = SaveCodec.encode(g, "RG-4", AT);
        assertTrue(saved.contains("\"regenProfiles\""));
        LoadResult again = SaveCodec.decode(saved);
        assertTrue(again.isLoaded(), again.toString());
        assertEquals(pool, again.getGame().getRegenProfiles());
        assertEquals(saved, SaveCodec.encode(again.getGame(), "RG-4", AT), "save, load, save is the same text");
    }

    @Test
    void anEmptyPoolIsKeptAndAMissingOneBuilt() {
        SaveGame g = new SaveGame();
        g.setRegenProfiles(new ArrayList<>());
        assertFalse(RegenProfiles.ensure(g, null));
        assertTrue(g.getRegenProfiles().isEmpty());
        SaveGame none = new SaveGame();
        assertNull(none.getRegenProfiles());
        assertTrue(RegenProfiles.ensure(none, null));
        assertNotNull(none.getRegenProfiles());
        assertEquals("early", RegenProfiles.arcOf(22));
        assertEquals("prime", RegenProfiles.arcOf(27));
        assertEquals("late", RegenProfiles.arcOf(31));
        assertNull(RegenProfiles.arcOf(null));
    }

    private static RegenProfile find(List<RegenProfile> pool, String id) {
        for (RegenProfile r : pool) {
            if (id.equals(r.getId())) {
                return r;
            }
        }
        return null;
    }

    private static double mean(Player p) {
        double sum = 0;
        int n = 0;
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            Float v = RegenProfiles.attribute(p, a);
            if (v != null) {
                sum += v;
                n++;
            }
        }
        return sum / n;
    }
}
