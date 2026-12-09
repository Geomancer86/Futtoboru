package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-06: a lobby action costs something and moves a bloc's stance, so the forecast moves; seeded; AI seeks by the same table. */
class LobbyTests {

    private static final LocalDate DAY = LocalDate.of(1967, 8, 1);

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        Club own = new Club();
        own.setId(1L);
        own.setClubBalance(BigDecimal.valueOf(5000));
        g.setAllClubs(List.of(own));
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        g.setGameDate(DAY.atTime(10, 0));
        return g;
    }

    private static double shareFor(SaveGame g) {
        BlocVote.Group grp = new BlocVote.Group("a", "bloc", 5, true, Map.of("safety", 0.9), BlocVote.trust(g, "t", "a"),
                BlocVote.favours(g, "t", "a"), 0);
        return BlocVote.stances(List.of(grp), BlocVote.motion("m", Map.of("safety", 1.0))).get(0).share()[0];
    }

    @Test
    void aMeetingMovesTheBlocsStanceAndKnowledgeOncePerWeek() {
        SaveGame g = game();
        double before = shareFor(g);
        double known = Needs.knowledge(g, "a", DAY);
        RandomSource rng = RandomSource.seeded(7);
        Lobby.Outcome o = Lobby.take(g, Lobby.Action.MEETING, "t", "a", "bloc", DAY, rng, DAY.atTime(10, 0));
        assertTrue(o.done());
        assertFalse(o.why().isEmpty());
        assertTrue(shareFor(g) > before, "the forecast for the next vote moves");
        assertTrue(Needs.knowledge(g, "a", DAY) > known, "the spread narrows");
        assertFalse(Lobby.can(g, Lobby.Action.MEETING, "t", "a", DAY.plusDays(3)), "one meeting a week");
        assertTrue(Lobby.can(g, Lobby.Action.MEETING, "t", "a", DAY.plusDays(7)));
    }

    @Test
    void costsAreBookedAndAPromiseOrCoalitionIsRecorded() {
        SaveGame g = game();
        LocalDateTime now = DAY.atTime(10, 0);
        RandomSource rng = RandomSource.seeded(7);
        int standing = Delegate.standing(g).points();
        assertTrue(Lobby.take(g, Lobby.Action.LETTER, "t", "a", "bloc", DAY, rng, now).done());
        assertTrue(Lobby.take(g, Lobby.Action.PROMISE, "t", "a", "bloc", DAY, rng, now).done());
        assertEquals(standing - Lobby.spec(Lobby.Action.PROMISE).standing(), Delegate.standing(g).points());
        assertTrue(g.getBlocs().containsKey("promise/t/a"), "recorded for the ledger");
        assertFalse(Lobby.can(g, Lobby.Action.COALITION, "t", "b", DAY), "a coalition needs trust");
        BlocVote.setTrust(g, "t", "b", 0.8);
        assertTrue(Lobby.take(g, Lobby.Action.COALITION, "t", "b", "bloc", DAY, rng, now).done());
        assertTrue(BlocVote.favours(g, "t", "b") > 0);
    }

    @Test
    void sameSeedSameResultAndALeakCanBeTraced() {
        double trust1 = leakTrust(5);
        assertEquals(trust1, leakTrust(5), 1e-12);
        boolean up = false;
        boolean down = false;
        for (int seed = 0; seed < 40; seed++) {
            double t = leakTrust(seed);
            up |= t > BlocVote.TRUST_DEFAULT;
            down |= t < BlocVote.TRUST_DEFAULT;
        }
        assertTrue(up && down, "a leak helps, or is traced and costs trust");
    }

    private static double leakTrust(int seed) {
        SaveGame g = game();
        Lobby.take(g, Lobby.Action.LEAK, "t", "a", "bloc", DAY, RandomSource.seeded(seed), DAY.atTime(10, 0));
        return BlocVote.trust(g, "t", "a");
    }

    @Test
    void anAiSeekerUsesTheSameTableWithTheSameSeed() {
        SaveGame g1 = game();
        SaveGame g2 = game();
        Lobby.seekReelection(g1, "t", List.of("a", "b", "c", "d"), DAY, RandomSource.seeded(11));
        Lobby.seekReelection(g2, "t", List.of("a", "b", "c", "d"), DAY, RandomSource.seeded(11));
        assertEquals(g1.getBlocs(), g2.getBlocs());
        assertFalse(g1.getBlocs().isEmpty(), "some group was lobbied");
    }
}
