package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupDrawGuard;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** PT-B02: a cup edition is drawn once; a second call keeps the first pairs; the drawn state is in the fixtures. */
class CupDrawGuardTests extends BaseTest {

    @Test
    void aSecondDrawKeepsTheFirstPairsAndTheStateIsInTheSavedFixtures() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        EngineTestWorld.Cup cup = world.cup(new ArrayList<>()); // an edition with no ties yet
        for (Club c : world.clubs) {
            cup.edition.getParticipantClubsIds().add(c.getId());
        }
        assertFalse(CupDrawGuard.isDrawn(world.game, cup.edition), "not drawn yet");

        LocalDateTime date = LocalDateTime.of(1889, 2, 1, 15, 0);
        List<Match> first = CupDrawGuard.draw(world.game, cup.competition, cup.edition, date, 2,
                DatabaseLoader.getRandom().fork("t1"));
        assertFalse(first.isEmpty());
        assertTrue(CupDrawGuard.isDrawn(world.game, cup.edition), "drawn after one draw (state is in the fixtures)");
        List<String> pairs = pairs(world, cup);

        CupDrawGuard.draw(world.game, cup.competition, cup.edition, date, 2, DatabaseLoader.getRandom().fork("t2"));
        assertEquals(pairs, pairs(world, cup), "the second draw keeps the first pairs");
    }

    private static List<String> pairs(EngineTestWorld world, EngineTestWorld.Cup cup) {
        List<String> out = new ArrayList<>();
        for (Match m : CupDrawGuard.existingTies(world.game, cup.edition)) {
            out.add(m.getId() + ":" + m.getHomeClubId() + "-" + m.getAwayClubId());
        }
        Collections.sort(out);
        return out;
    }
}
