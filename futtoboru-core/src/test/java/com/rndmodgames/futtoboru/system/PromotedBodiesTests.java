package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/** PROMO-BODIES (D64, D68): the researched governing bodies (R-730, R-734, R-761) are in core and the hierarchy resolves. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PromotedBodiesTests {

    @BeforeAll
    static void load() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(), config);
        com.rndmodgames.futtoboru.BaseTest.awaitHeadlessCreate();
    }

    private static Authority a(String id) {
        Authority a = DatabaseLoader.getInstance().getAuthorityByDataId(id);
        assertNotNull(a, id);
        return a;
    }

    @Test
    void theBritishHierarchyResolvesIn1892() {
        Authority league = a("football-league");
        assertSame(a("football-association"), league.getParent());
        assertSame(a("ifab"), league.getParent().getParent());
        assertNull(a("ifab").getParent());
        assertSame(a("scottish-fa"), a("scottish-football-league").getParent());
        assertSame(a("football-association"), a("lancashire-fa").getParent());
        assertSame(a("scottish-fa"), a("glasgow-fa").getParent());
        // the FA is not over the Scottish bodies
        for (Authority x = a("glasgow-fa"); x != null; x = x.getParent()) {
            assertFalse(x == a("football-association"), "Scottish body under the FA: " + x.getDataId());
        }
        assertEquals("scotland", a("glasgow-fa").getCountry().getDataId());
        assertEquals("england", a("durham-fa").getCountry().getDataId());
    }

    @Test
    void fifaExistsFrom1904AndSeatsTheNationalAssociations() {
        Authority fifa = a("fifa");
        assertEquals(LocalDateTime.of(1904, 5, 21, 0, 0), fifa.getFoundingDate());
        assertNull(fifa.getParent());
        for (String id : new String[] { "dfb", "knvb", "figc", "belgian-football-association", "usfsa" }) {
            assertSame(fifa, a(id).getParent(), id);
        }
        assertEquals("germany", a("dfb").getCountry().getDataId());
        assertEquals(LocalDateTime.of(1900, 1, 28, 0, 0), a("dfb").getFoundingDate());
    }

    @Test
    void southernLeagueIsOneRecord() {
        long n = DatabaseLoader.getInstance().getAuthorities().stream()
                .filter(x -> "southern-league".equals(x.getDataId())).count();
        assertEquals(1, n);
        assertEquals(LocalDateTime.of(1894, 1, 1, 0, 0), a("southern-league").getFoundingDate());
    }

    @Test
    void everyAuthorityHasAUniqueIdAndASource() {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        java.util.Set<String> dataIds = new java.util.HashSet<>();
        for (Authority x : DatabaseLoader.getInstance().getAuthorities()) {
            assertTrue(ids.add(x.getId()), x.getDataId());
            assertTrue(dataIds.add(x.getDataId()), x.getDataId());
            assertNotNull(x.getSourceUrl(), x.getDataId());
        }
        // 54 in core (D88 national sides and the Argentine bodies 1912-34 among them) + 11 Argentine regional leagues in season-1965 (ARG67-07, ARG68-04r, ARG68-04s)
        assertEquals(65, ids.size());
    }

    @Test
    void theIfabAndFaCharterIsInTheBodiesWithItsConfidence() {
        LivingHistoryData data = LivingHistoryData.loadDefault();
        assertEquals(0.75, data.body("ifab").majority(), 1e-9);
        JsonValue root = new JsonReader()
                .parse(new com.badlogic.gdx.files.FileHandle("src/main/resources/" + LivingHistoryData.BODIES));
        int rows = 0;
        boolean wagePlaceholder = false;
        for (JsonValue b = root.get("bodies").child; b != null; b = b.next) {
            if (!b.has("charter")) {
                continue;
            }
            for (JsonValue c = b.get("charter").child; c != null; c = c.next) {
                rows++;
                assertTrue(c.has("confidence") && c.has("sources"), b.getString("id") + " " + c.getString("field"));
                if ("wages".equals(c.getString("power", ""))) {
                    wagePlaceholder = "placeholder".equals(c.getString("confidence"));
                }
            }
        }
        assertEquals(21, rows);
        assertTrue(wagePlaceholder, "the 1906 wage row stays a placeholder (D30)");
    }
}
