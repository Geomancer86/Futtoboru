package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;

/** TAC66-30: "Play like..." entries are gated by date and country, and a picked side lands on the tactic. */
class PlayLikeTest {

    private static final String RACING = "racing-club-avellaneda";
    private static final String INTER = "internazionale-milano";

    private static PlayLike.ClubInfo info(String id) {
        return switch (id) {
            case RACING -> new PlayLike.ClubInfo("Racing Club", "argentina");
            case INTER -> new PlayLike.ClubInfo("Internazionale", "italy");
            default -> null;
        };
    }

    private static PlayLike.Entry entry(List<PlayLike.Entry> all, String club) {
        return all.stream().filter(e -> e.clubId().equals(club)).findFirst().orElseThrow();
    }

    @Test
    void entriesAreGatedByDateAndCountry() {
        AiLeanings data = AiLeanings.loadDefault();
        List<PlayLike.Entry> in1966 = PlayLike.entries(data, LocalDate.of(1966, 6, 1), "argentina", PlayLikeTest::info);
        assertEquals(PlayLike.State.AVAILABLE, entry(in1966, RACING).state());
        assertNotNull(entry(in1966, RACING).identity());
        assertEquals(PlayLike.State.OTHER_COUNTRY, entry(in1966, INTER).state());
        assertNull(entry(in1966, INTER).identity());
        assertEquals(PlayLike.State.NOT_IN_GAME, entry(in1966, "leeds-united").state());
        assertTrue(in1966.get(0).available(), "the open sides come first");
        assertEquals(PlayLike.State.FUTURE, entry(PlayLike.entries(data, LocalDate.of(1960, 1, 1), "argentina",
                PlayLikeTest::info), RACING).state());
        assertEquals(PlayLike.State.ENDED, entry(PlayLike.entries(data, LocalDate.of(1975, 1, 1), "argentina",
                PlayLikeTest::info), RACING).state());
        // one club's overlapping rows are one entry
        assertEquals(1, in1966.stream().filter(e -> e.clubId().equals(INTER)).count());
    }

    @Test
    void aPickedSideSetsItsShapeInstructionsAndRolesAndNothingElseSurvives() {
        AiLeanings data = AiLeanings.loadDefault();
        PlayLike.Entry racing = entry(PlayLike.entries(data, LocalDate.of(1966, 6, 1), "argentina",
                PlayLikeTest::info), RACING);
        AiLeanings.Identity id = racing.identity();
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        Tactic t = new Tactic(null, "x", null, LocalDate.of(1966, 6, 1).atStartOfDay());
        t.setStep("tempo", "patient"); // left over: the side does not name it
        t.setRole(1, "sweeper");
        int season = TacticContext.seasonOf(LocalDate.of(1966, 6, 1).atStartOfDay());
        PlayLike.Applied done = PlayLike.apply(t, id, null, null, season, "argentina", catalogue);
        assertEquals(id.shape(), t.getShape());
        assertEquals(TeamShape.FOUR_TWO_FOUR, t.getShape());
        for (Map.Entry<String, String> s : id.settings().entrySet()) {
            assertEquals(s.getValue(), t.getStep(s.getKey()), s.getKey());
        }
        assertTrue(done.steps() >= 2);
        assertNull(t.getStep("tempo"), "the old instructions are cleared");
        assertNull(t.getRole(1), "the old roles are cleared");
        assertEquals(done.roleSlots().size(), (int) java.util.stream.IntStream.range(0, TeamShape.SLOTS)
                .filter(s -> t.getRole(s) != null).count());
        for (int slot : done.roleSlots()) {
            Position p = t.getShape().slot(slot);
            assertTrue(RoleCatalogue.loadDefault().role(t.getRole(slot)).fits(p), "a role sits where it fits");
            assertTrue(id.roles().contains(t.getRole(slot)));
        }
    }

    @Test
    void aClubTheGameDoesNotHoldReadsAsAName() { // REV65-R3
        assertEquals("Derby County", PlayLike.readable("derby-county"));
        assertEquals("Celtic", PlayLike.readable("celtic"));
    }
}
