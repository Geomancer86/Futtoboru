package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** TAC66-09: roles on the slots of a tactic (data and model; no engine knob is consumed yet). */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class TacticRolesTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static TacticEffect compile(Tactic t, int season) {
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    @Test
    void anOldSaveLoadsWithDefaultRoles() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream("saves/v0.6.1_1888-89_autumn.json.gz");
                InputStream in = new GZIPInputStream(raw)) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame game = result.getGame();
        for (Club club : game.getAllClubs()) {
            for (Tactic t : club.getTactics()) {
                assertTrue(t.getRoles().isEmpty());
                assertTrue(compile(t, 1888).roles().isEmpty());
            }
        }
        assertTrue(SaveCodec.SAVE_VERSION >= 14, "roles arrived in save version 14; later versions still load old saves");
    }

    @Test
    void aRoleCopiesAndCompares() {
        Tactic t = new Tactic("mine", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap");
        assertEquals("overlap", t.copy().getRole(1));
        assertNull(t.getRole(2));
        assertEquals(t, t.copy());
        assertFalse(t.isPlain());
    }

    @Test
    void a1965TacticStoresAndCompilesARolePerSlot() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap"); // right back
        t.setRole(2, "stopper"); // centre half
        t.setRole(3, "cover");
        t.setRole(9, "target-man"); // striker
        t.setRole(5, "sweeper"); // a wing half cannot sweep: dropped
        TacticEffect e = compile(t, 1965);
        assertEquals(4, e.roles().size());
        assertEquals("OVERLAP", e.roleOf(1).duty());
        assertEquals("MARK", e.roleOf(2).duty());
        assertEquals(1.0, e.roleOf(9).knobs().get("targetWeight"));
        assertNull(e.roleOf(4)); // no role: the shape's own duty
        assertEquals(1, e.fallbacks().size());
        assertEquals("role:5", e.fallbacks().get(0).setting());
        // TAC66-10/11: the instant reads the kept roles' multipliers (overlap 1.01/0.99, stopper 0.995/1.01, cover 0.998/1.005 (TAC66-29), target man attack 1.005); team knobs unchanged
        TacticEffect plain = compile(new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null), 1965);
        assertEquals(plain.attack() * 1.01 * 0.995 * 0.998 * 1.005, e.attack(), 1e-12);
        assertEquals(plain.defence() * 0.99 * 1.01 * 1.005, e.defence(), 1e-12);
        assertEquals(plain.ecsKnobs(), e.ecsKnobs());
    }

    @Test
    void aRoleIsDroppedBeforeItsDay() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap");
        TacticEffect early = compile(t, 1950);
        assertTrue(early.roles().isEmpty());
        assertEquals(TacticCompiler.REASON_FROM, early.fallbacks().get(0).reasonKey());
    }

    @Test
    void aShapeChangeDropsTheRolesOfSlotsWhoseLineChanged() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap"); // back in both
        t.setRole(5, "link"); // wing half in the 4-2-4
        t.setShape(TeamShape.FOUR_FOUR_TWO);
        assertEquals("overlap", t.getRole(1));
        assertEquals("link", t.getRole(5)); // still a half
        t.setShape(TeamShape.TWO_THREE_FIVE); // slot 5 is a half back, slot 1 a back
        assertEquals("overlap", t.getRole(1));
        t.setRole(9, "target-man");
        t.setShape(TeamShape.FOUR_TWO_FOUR);
        t.setShape(TeamShape.W_M); // slot 9 stays forward; slot 3 etc unaffected
        assertEquals("target-man", t.getRole(9));
        t.setShape(TeamShape.CATENACCIO); // slot 9 is a striker; slot 5 a back: link dropped
        assertNull(t.getRole(5));
    }

    @Test
    void the1888BookCompilesAndHashesAsBefore() {
        Tactic t = new Tactic("default", null, TeamShape.TWO_THREE_FIVE, null);
        TacticEffect e = compile(t, 1888);
        assertTrue(e.roles().isEmpty());
        assertTrue(e.instantNeutral());
        assertEquals(new Tactic("default", null, TeamShape.TWO_THREE_FIVE, null).hashCode(), t.hashCode());
        assertEquals(TacticLedger.hash(t), TacticLedger.hash(t.copy()));
        t.setRole(1, "overlap");
        assertFalse(TacticLedger.hash(t).equals(TacticLedger.hash(new Tactic("default", null,
                TeamShape.TWO_THREE_FIVE, LocalDateTime.of(1888, 9, 1, 0, 0)))));
        assertTrue(compile(t, 1888).roles().isEmpty()); // 1888: no modern roles
    }

    @Test
    void theCatalogueOffersRolesByPlaceKind() {
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        assertEquals(14, roles.roles().size());
        var atBack = roles.offered(com.rndmodgames.futtoboru.data.Position.FULL_BACK, 1965, null);
        assertTrue(atBack.stream().anyMatch(r -> r.id().equals("overlap")));
        assertFalse(atBack.stream().anyMatch(r -> r.id().equals("target-man")));
        assertTrue(roles.offered(com.rndmodgames.futtoboru.data.Position.FULL_BACK, 1950, null).isEmpty());
    }
}
