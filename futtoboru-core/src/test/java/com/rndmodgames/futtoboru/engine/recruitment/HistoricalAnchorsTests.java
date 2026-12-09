package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.HistoricalAnchors.Anchor;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * TRF-16: the anchor rule. A dated real move is made by the AI buyer on its day in Historical, ignored in Living and
 * Sandbox, skipped (never forced) when the man is no longer at the selling club or a club is missing, and never done
 * to the player's own club. The men and clubs are the start season's; the moves are fixtures.
 */
class HistoricalAnchorsTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1888, 11, 3);
    private static final LocalDateTime NOW = DAY.atTime(4, 0);

    static SaveGame game;
    static List<Club> ai = new ArrayList<>();

    @BeforeAll
    static void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGameInSession(application);
        Club mine = game.getCurrentClub();
        for (Club c : new LinkedHashSet<>(game.getAllClubs())) {
            if (c != mine && c.getDataId() != null && c.getPlayers().size() > 12) {
                ai.add(c);
            }
        }
        assertTrue(ai.size() >= 6, "the fixture needs AI clubs with squads");
    }

    private static void mode(String m) {
        game.getWorld().put(WorldOptions.WORLD_MODE, m);
    }

    private static String lastMan(Club c) {
        return c.getPlayers().get(c.getPlayers().size() - 1).getPerson().getDataId();
    }

    private static boolean has(Club c, String person) {
        for (Player p : c.getPlayers()) {
            if (p.getPerson() != null && person.equals(p.getPerson().getDataId())) {
                return true;
            }
        }
        return false;
    }

    private static Anchor anchor(String id, Club from, Club to, String person, LocalDate day) {
        return new Anchor(id, day, person, from.getDataId(), to.getDataId(), 100.0, "gbp", "fixture");
    }

    @Test
    void historicalMakesTheMoveOnItsDayOnly() {
        mode("historical");
        Club from = ai.get(0);
        Club to = ai.get(1);
        String man = lastMan(from);
        Anchor a = anchor("a1", from, to, man, DAY);
        HistoricalAnchors.apply(game, List.of(a), NOW.minusDays(1));
        assertTrue(has(from, man), "the day before: not yet");
        HistoricalAnchors.apply(game, List.of(a), NOW);
        assertTrue(!has(from, man) && has(to, man), "on the day: at the buying club");
        Long id = to.getPlayers().stream().filter(p -> man.equals(p.getPerson().getDataId())).findFirst().get().getId();
        assertEquals(1, game.getRegistrations().stream().filter(r -> id.equals(r.getPlayer())).count());
    }

    @Test
    void livingAndSandboxDropAnchorsHistoricalKeepsThem() {
        Club from = ai.get(2);
        Club to = ai.get(3);
        String man = lastMan(from);
        Anchor a = anchor("a2", from, to, man, DAY);
        for (String m : List.of("living", "sandbox")) {
            mode(m);
            HistoricalAnchors.daily(game, NOW, List.of(a));
            assertTrue(has(from, man) && !has(to, man), m + " ignores anchors");
        }
        mode("historical");
        HistoricalAnchors.daily(game, NOW, List.of(a));
        assertTrue(!has(from, man) && has(to, man), "Historical makes the same move");
        HistoricalAnchors.daily(game, NOW); // the shipped file names men this 1888 save lacks: inert, no error
    }

    @Test
    void aManWhoHasMovedIsNotForced() {
        mode("historical");
        Club from = ai.get(0);
        Club other = ai.get(1);
        Club to = ai.get(4);
        String man = lastMan(from);
        HistoricalAnchors.apply(game, List.of(anchor("a3", from, other, man, DAY)), NOW); // he went elsewhere first
        assertTrue(has(other, man));
        HistoricalAnchors.apply(game, List.of(anchor("a4", from, to, man, DAY)), NOW);
        assertTrue(has(other, man) && !has(to, man), "he is not at the selling club: skipped, never forced");
    }

    @Test
    void aMissingClubOrManIsSkipped() {
        mode("historical");
        Club from = ai.get(4);
        String man = lastMan(from);
        HistoricalAnchors.apply(game, List.of(
                new Anchor("a5", DAY, man, from.getDataId(), "no-such-club-1957", null, null, null),
                new Anchor("a6", DAY, "no-such-man-1957", from.getDataId(), ai.get(5).getDataId(), null, null, null)),
                NOW);
        assertTrue(has(from, man));
    }

    @Test
    void thePlayersOwnClubIsNeverForcedButHearsOfIt() {
        mode("historical");
        Club mine = game.getCurrentClub();
        Club other = ai.get(5);
        String mineMan = lastMan(mine);
        String theirMan = lastMan(other);
        int before = mine.getPlayers().size();
        int letters = game.getAllMessages().size();
        HistoricalAnchors.apply(game, List.of(anchor("a7", mine, other, mineMan, DAY),
                anchor("a8", other, mine, theirMan, DAY)), NOW);
        assertEquals(before, mine.getPlayers().size(), "his club's books are untouched");
        assertTrue(has(mine, mineMan) && has(other, theirMan), "nobody moved");
        assertEquals(1, Poaching.open(game, mine).size(), "the buying club's approach for his man is open");
        assertEquals(letters + 2, game.getAllMessages().size(), "an approach letter and a bid-for letter");
        for (Anchor a : List.of(anchor("a9", mine, other, mineMan, DAY))) {
            HistoricalAnchors.apply(game, List.of(a), NOW);
        }
        assertEquals(1, Poaching.open(game, mine).size(), "one approach at a time for the same man");
    }

    @Test
    void livingDoesNotWriteToThePlayer() {
        mode("living");
        Club mine = game.getCurrentClub();
        int letters = game.getAllMessages().size();
        HistoricalAnchors.daily(game, NOW, List.of(anchor("a10", ai.get(5), mine, lastMan(ai.get(5)), DAY)));
        assertEquals(letters, game.getAllMessages().size());
    }

    @Test
    void theShippedFileLoadsAndNamesDifferentClubs() {
        List<Anchor> shipped = HistoricalAnchors.read(
                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData());
        for (Anchor a : shipped) {
            assertTrue(!a.from().equals(a.to()) && a.date() != null, a.id());
        }
    }
}
