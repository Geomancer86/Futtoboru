package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * ER66-09b: only the men on the pitch at the final whistle take the kicks: a substitute who came on may kick, a man
 * taken off never does, and the man in goal is whoever kept goal at the end. Read from the match's substitutions, which
 * both engines record.
 */
class PenaltyShootoutOnPitchTests {

    private static final long CLUB = 7L;

    private final TeamSheet sheet = new TeamSheet(CLUB, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
    private final Map<Long, Player> squad = new HashMap<>();

    PenaltyShootoutOnPitchTests() {
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            sheet.setPlayerId(s, man(100L + s, 8 + s).getId()); // slot 10 the best from the spot
        }
        man(200L, 19); // the substitute, the best of all
        man(201L, 12); // a second bench man, never on
        sheet.setBench(List.of(200L, 201L));
    }

    private Player man(long id, float penalties) {
        Player p = new Player();
        p.setId(id);
        p.setPenaltyKicks(penalties);
        squad.put(id, p);
        return p;
    }

    private static List<Long> ids(List<Player> men) {
        List<Long> out = new ArrayList<>();
        men.forEach(p -> out.add(p.getId()));
        return out;
    }

    @Test
    void withoutChangesTheElevenOfTheSheetKick() {
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(sheet, List.of(), CLUB);
        assertEquals(sheet.selectedIds(), on.men());
        assertEquals(100L, on.keeper(), "slot 0 keeps goal in the 2-3-5");
        assertEquals(ids(PenaltyShootout.trainerList(sheet, squad)), ids(PenaltyShootout.trainerList(on, squad)),
                "the old list and the whistle's list agree when nobody changed");
    }

    @Test
    void aSubstituteWhoCameOnKicksAndTheManHeReplacedDoesNot() {
        List<Substitution> subs = List.of(new Substitution(CLUB, 70, 110L, 200L, Substitution.Reason.TACTICAL),
                new Substitution(99L, 75, 105L, 999L, Substitution.Reason.TACTICAL)); // the other club's: not ours
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(sheet, subs, CLUB);
        assertEquals(10, on.slotOf(200L), "he plays his man's place");
        assertEquals(-1, on.slotOf(110L));
        assertEquals(5, on.slotOf(105L), "another club's change moves nobody here");
        List<Long> takers = ids(PenaltyShootout.takers(sheet, on, squad));
        assertEquals(TeamShape.SLOTS, takers.size());
        assertEquals(200L, takers.get(0), "the substitute is the best from the spot");
        assertFalse(takers.contains(110L), "a man taken off never kicks");
        assertFalse(takers.contains(201L), "a bench man who never came on never kicks");
        assertEquals(100L, takers.get(takers.size() - 1), "the keeper last");
    }

    @Test
    void theSecretarysChosenManTakenOffIsPassedOver() {
        sheet.setShootoutTakerIds(List.of(110L, 103L));
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(sheet,
                List.of(new Substitution(CLUB, 60, 110L, 200L, Substitution.Reason.TACTICAL)), CLUB);
        List<Long> takers = ids(PenaltyShootout.takers(sheet, on, squad));
        assertEquals(103L, takers.get(0), "the chosen man still on kicks first");
        assertFalse(takers.contains(110L));
    }

    @Test
    void theManInGoalAtTheWhistleIsTheKeeper() {
        // the keeper hurt: an outfield man takes the gloves, the substitute plays outfield
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(sheet,
                List.of(new Substitution(CLUB, 50, 100L, 200L, Substitution.Reason.KEEPER, 104L)), CLUB);
        assertEquals(104L, on.keeper());
        List<Long> takers = ids(PenaltyShootout.takers(sheet, on, squad));
        assertEquals(104L, takers.get(takers.size() - 1), "the man in goal kicks last");
        assertFalse(takers.contains(100L));
        // a keeper for a keeper
        PenaltyShootout.OnPitch swap = PenaltyShootout.onPitch(sheet,
                List.of(new Substitution(CLUB, 50, 100L, 201L, Substitution.Reason.KEEPER)), CLUB);
        assertEquals(201L, swap.keeper());
        assertTrue(PenaltyShootout.keeperSkill(swap, squad) != PenaltyKicks.NO_KEEPER);
    }

    @Test
    void aSubstituteOfASubstituteReplacesHimInTurn() {
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(sheet,
                List.of(new Substitution(CLUB, 30, 108L, 200L, Substitution.Reason.INJURY),
                        new Substitution(CLUB, 80, 200L, 201L, Substitution.Reason.INJURY)),
                CLUB);
        assertEquals(8, on.slotOf(201L));
        assertEquals(-1, on.slotOf(200L));
        assertEquals(-1, on.slotOf(108L));
    }

    @Test
    void theRecordReadsBackKickForKick() {
        PenaltyShootout.Result r = PenaltyShootout.play(PenaltyShootout.side(PenaltyShootout.takers(sheet, squad), 10),
                PenaltyShootout.even(), RandomSource.seeded(1970L));
        List<PenaltyShootout.Kick> back = PenaltyShootout.decode(r.encode());
        assertEquals(r.kicks(), back);
        assertTrue(PenaltyShootout.decode(null).isEmpty());
        assertEquals(1, PenaltyShootout.decode("H:5:SCORED;bad;A::NOPE").size(), "a damaged part is skipped");
    }
}
