package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.tactics.TacticBoardInspector;

/**
 * REV65-11: a disc moved off its spot on the tactics board: the offset is clamped and kept in hundredths on the tactic,
 * survives a save (an old save loads with none), and reaches the ECS anchors as per-slot knobs; no offset changes
 * nothing.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class DiscOffsetTest {

    private static TacticEffect compile(Tactic t) {
        return TacticCompiler.compile(t, TacticContext.neutral(1965), TacticCatalogue.loadDefault());
    }

    @Test
    void theOffsetIsClampedToTheDataBoundsAndStoredInHundredths() {
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        assertEquals(0.10, roles.offsetDepthBound(), 1e-9, "roles.json discOffset.depth");
        assertEquals(0.20, roles.offsetLateralBound(), 1e-9, "roles.json discOffset.lateral");
        assertEquals(0.20, TacticBoardInspector.clampOffset(0.7, roles.offsetLateralBound()), 1e-12);
        assertEquals(-0.10, TacticBoardInspector.clampOffset(-0.3, roles.offsetDepthBound()), 1e-12);
        assertEquals(0.03, TacticBoardInspector.clampOffset(0.0312, 0.1), 1e-12);

        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        assertFalse(t.hasOffsets());
        t.setOffset(7, 0.04, -0.12);
        assertEquals(0.04, t.offsetDepth(7), 1e-12);
        assertEquals(-0.12, t.offsetLateral(7), 1e-12);
        assertEquals(t, t.copy());
        assertEquals(t.hashCode(), t.copy().hashCode());
        assertFalse(t.isPlain());
        Tactic plain = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        assertNotEquals(plain, t);
        assertNotEquals(TacticLedger.hash(plain), TacticLedger.hash(t), "a moved disc is another tactic in the ledger");
        t.setOffset(7, 0, 0);
        assertEquals(plain, t, "back on his spot: nothing stored");
        assertEquals(TacticLedger.hash(plain), TacticLedger.hash(t));
        t.setOffset(7, 0.04, 0);
        t.setShape(TeamShape.FOUR_THREE_THREE);
        assertFalse(t.hasOffsets(), "a new shape has new spots: the discs go back to them");
    }

    @Test
    void anOldSaveLoadsWithZeroOffsetsAndAnOffsetRoundTrips() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream("saves/v0.6.1_1888-89_autumn.json.gz");
                InputStream in = new GZIPInputStream(raw)) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame game = result.getGame();
        Club club = game.getCurrentClub();
        assertNotNull(club);
        for (Club c : game.getAllClubs()) {
            for (Tactic t : c.getTactics()) {
                assertFalse(t.hasOffsets(), "an old save: every man on his spot");
            }
            if (c.getTeamSheet() != null) {
                assertFalse(c.getTeamSheet().getTactic().hasOffsets());
            }
        }
        Tactic mine = club.getTactics().get(0);
        mine.setOffset(3, -0.05, 0.15);
        club.getTeamSheet().applyTactic(mine);
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "REV65-11", LocalDateTime.of(1888, 10, 1, 8, 0)));
        assertTrue(back.isLoaded(), back.toString());
        Club again = back.getGame().getCurrentClub();
        Tactic loaded = again.getTactics().get(0);
        assertEquals(-0.05, loaded.offsetDepth(3), 1e-12);
        assertEquals(0.15, loaded.offsetLateral(3), 1e-12);
        assertEquals(0.15, again.getTeamSheet().getTactic().offsetLateral(3), 1e-12, "the sheet's copy too");
    }

    @Test
    void theOffsetShiftsTheEcsAnchorAndNoOffsetChangesNothing() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        TacticKnobs before = TacticKnobs.NEUTRAL;
        assertSame(before, EcsMatchEngineAdapter.withRoles(before, t, compile(t)), "no offset: the knobs as they were");

        t.setOffset(1, 0.06, -0.10);
        TacticKnobs k = EcsMatchEngineAdapter.withRoles(before, t, compile(t));
        assertTrue(k.hasSlotRoles());
        assertEquals(Shape.FOUR_TWO_FOUR, k.rolesShape());
        assertEquals(0.06, k.ofSlot(TacticKnobs.Knob.SLOT_DEPTH, 1), 1e-12);
        assertEquals(-0.10, k.ofSlot(TacticKnobs.Knob.SLOT_LATERAL, 1), 1e-12);
        assertEquals(0, k.ofSlot(TacticKnobs.Knob.SLOT_DEPTH, 2), 1e-12);

        // with a role on the same slot both reach the engine
        t.setRole(1, "overlap");
        TacticKnobs both = EcsMatchEngineAdapter.withRoles(before, t, compile(t));
        assertEquals(Shape.Duty.OVERLAP.code(), both.slotDuty(1));
        assertEquals(0.06, both.ofSlot(TacticKnobs.Knob.SLOT_DEPTH, 1), 1e-12);

        // the anchor shifts by the offset, kept on the pitch; none leaves it untouched
        Shape.Slot rb = Shape.FOUR_TWO_FOUR.slot(1);
        assertEquals(rb.depth() + 0.06, Shape.offsetDepth(rb.depth(), 0.06), 1e-12);
        assertEquals(rb.lateral() - 0.10, Shape.offsetLateral(rb.lateral(), -0.10), 1e-12);
        assertEquals(rb.depth(), Shape.offsetDepth(rb.depth(), 0));
        assertEquals(1.0, Shape.offsetDepth(0.98, 0.10), 1e-12);
        assertEquals(Shape.OFFSET_LATERAL_MAX, Shape.offsetLateral(0.90, 0.20), 1e-12);
    }
}
