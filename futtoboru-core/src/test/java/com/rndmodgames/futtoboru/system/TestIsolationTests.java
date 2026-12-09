package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.engine.TestExecutionResult;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * T-06: a class that saves and loads a hand-built game binds the database to its clubs ({@code SaveLinks} ->
 * {@link DatabaseLoader#bindGame}); {@code FreshDatabaseExtension} must give the next class the shipped clubs back.
 * The two fixture classes run in this fixed order through the JUnit launcher (they are skipped in the normal run).
 */
class TestIsolationTests {

    private static final String FIXTURES = "futtoboru.t06.fixtures";
    private static final String PRESTON = "preston-north-end";

    @AfterEach
    void fixturesOff() {
        System.clearProperty(FIXTURES);
    }

    /** a game of two hand-built clubs (no players, no country) with the shipped clubs' data ids, saved and loaded */
    static SaveGame saveAndLoadHandBuiltGame() {
        SaveGame g = new SaveGame();
        for (String id : new String[] { PRESTON, "everton" }) {
            Club c = new Club();
            c.setId(g.getIdAllocator().nextId());
            c.setDataId(id);
            c.setName(id);
            c.setClubBalance(new BigDecimal("300"));
            g.getAllClubs().add(c);
        }
        Person owner = new Person();
        owner.setName("Will");
        owner.setLastname("Sudell");
        g.assignId(owner);
        owner.setCurrentClubId(g.getAllClubs().get(0).getId());
        g.setOwner(owner);
        g.setGameDate(LocalDateTime.of(1888, 8, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "T-06", LocalDateTime.of(2026, 11, 28, 12, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        return loaded.getGame();
    }

    /** what ScriptManagerTests needs: England's shipped clubs, Preston with his men, in the country lookup */
    static void assertShippedClubs() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club preston = db.getClubByDataId(PRESTON);
        assertNotNull(preston.getCountry(), "Preston is the shipped club, not the hand-built one");
        assertFalse(preston.getPlayers() == null || preston.getPlayers().isEmpty(), "Preston has his men");
        Country england = db.getCountryByDataId("england");
        assertTrue(db.getClubsByCountry(england).contains(preston), "Preston is in England's clubs");
    }

    @Test
    void loadingAHandBuiltGameBindsTheDatabase() {
        DatabaseLoader.rebuild();
        SaveGame copy = saveAndLoadHandBuiltGame();
        assertTrue(DatabaseLoader.isBoundToGame());
        Club bound = DatabaseLoader.getInstance().getClubByDataId(PRESTON);
        assertSame(copy.getAllClubs().get(0), bound, "the lookups hold the game's club: the leak this guards");
        DatabaseLoader.rebuild();
        assertFalse(DatabaseLoader.isBoundToGame());
        assertNotSame(bound, DatabaseLoader.getInstance().getClubByDataId(PRESTON));
        assertShippedClubs();
    }

    @Test
    void theNextClassGetsTheShippedClubs() {
        System.setProperty(FIXTURES, "true");
        List<String> failures = new ArrayList<>();
        List<String> order = new ArrayList<>();
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectClass(SavesAHandBuiltGame.class), selectClass(NeedsTheShippedClubs.class)).build();
        Launcher launcher = LauncherFactory.create();
        launcher.execute(request, new TestExecutionListener() {
            @Override
            public void executionFinished(TestIdentifier id, TestExecutionResult result) {
                if (!id.isTest()) {
                    return;
                }
                order.add(id.getDisplayName());
                if (result.getStatus() != TestExecutionResult.Status.SUCCESSFUL) {
                    failures.add(id.getDisplayName() + ": " + result.getThrowable().map(Throwable::toString).orElse("?"));
                }
            }
        });
        assertEquals(List.of(), failures);
        assertEquals(List.of("savesAndLoads()", "findsEnglandsClubs()"), order, "both ran, the saving class first");
        assertFalse(DatabaseLoader.isBoundToGame());
    }

    /** first class: leaves the database bound to its hand-built game */
    @EnabledIfSystemProperty(named = FIXTURES, matches = "true")
    static class SavesAHandBuiltGame {
        @Test
        void savesAndLoads() {
            saveAndLoadHandBuiltGame();
            assertTrue(DatabaseLoader.isBoundToGame());
        }
    }

    /** second class: failed before T-06 when it ran after a class like the first (ScriptManagerTests' case) */
    @EnabledIfSystemProperty(named = FIXTURES, matches = "true")
    static class NeedsTheShippedClubs {
        @Test
        void findsEnglandsClubs() {
            assertFalse(DatabaseLoader.isBoundToGame());
            assertShippedClubs();
        }
    }
}
