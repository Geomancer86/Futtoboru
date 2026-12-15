package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.HistoricalAnchors.Anchor;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ENG65SQ: the real 1965-66 mid-season moves of RB3-ENG65-SQGAP are dated transfer anchors of the pack. A man
 * starts at his earlier club and is at the new one on the move's day (the AI buyer's anchor path, the same for every
 * club but the player's); David Roberts is in Villa's squad.
 */
@Tag("slow")
class Eng65MidSeasonMovesTests {

    /** man, from, to, the day the move is made */
    private static final Map<String, String[]> MOVES = Map.of(
            "mike-trebilcock-1944", new String[] { "plymouth-argyle", "everton", "1965-12-31" },
            "george-hudson-1937", new String[] { "coventry-city", "northampton-town", "1966-03-01" },
            "allan-clarke-1946", new String[] { "walsall", "fulham", "1966-03-01" },
            "joe-baker-1940", new String[] { "royal-arsenal", "nottingham-forest", "1966-03-01" },
            "joe-kirkup-1939", new String[] { "west-ham-united", "chelsea", "1966-03-01" },
            "jim-mccalliog-1946", new String[] { "chelsea", "sheffield-wednesday", "1965-10-01" },
            "keith-kettleborough-1935", new String[] { "sheffield-united", "newcastle-united", "1966-01-01" },
            "neil-martin-1940", new String[] { "hibernian", "sunderland", "1965-10-01" });

    private static Career1965 run;
    private static List<Anchor> anchors;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965-66", "england", "lincoln-city", List.of("england", "scotland"), false);
        anchors = HistoricalAnchors.read(DatabaseLoader.getInstance().getGameData());
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static Club club(SaveGame g, String dataId) {
        return g.getAllClubs().stream().filter(c -> dataId.equals(c.getDataId())).findFirst().orElseThrow();
    }

    private static boolean has(Club c, String person) {
        for (Player p : c.getPlayers()) {
            if (p.getPerson() != null && person.equals(p.getPerson().getDataId())) {
                return true;
            }
        }
        return false;
    }

    @Test
    void trebilcockIsAtPlymouthInDecemberAndAtEvertonOnNewYearsEve() {
        SaveGame g = run.game;
        Club plymouth = club(g, "plymouth-argyle");
        Club everton = club(g, "everton");
        String man = "mike-trebilcock-1944";
        assertTrue(has(plymouth, man) && !has(everton, man), "start: Plymouth");
        HistoricalAnchors.apply(g, anchors, LocalDate.of(1965, 12, 1).atTime(4, 0));
        assertTrue(has(plymouth, man) && !has(everton, man), "1 Dec 1965: still Plymouth");
        HistoricalAnchors.apply(g, anchors, LocalDate.of(1965, 12, 31).atTime(4, 0));
        assertTrue(has(everton, man) && !has(plymouth, man), "31 Dec 1965: Everton");
    }

    @Test
    void everyMoveIsDatedInThePackAndMadeOnItsDay() {
        SaveGame g = run.game;
        for (Map.Entry<String, String[]> e : MOVES.entrySet()) {
            String[] m = e.getValue();
            assertTrue(anchors.stream().anyMatch(a -> a.person().equals(e.getKey()) && a.from().equals(m[0])
                    && a.to().equals(m[1]) && a.date().equals(LocalDate.parse(m[2]))), "anchor for " + e.getKey());
            assertTrue(has(club(g, m[0]), e.getKey()) || has(club(g, m[1]), e.getKey()), e.getKey() + " is at his start club (or already moved by the test above)");
        }
        // the day before each move nothing happens; on the day each man is at the buying club
        for (String day : List.of("1965-10-01", "1965-12-31", "1966-01-01", "1966-03-01")) {
            HistoricalAnchors.apply(g, anchors, LocalDate.parse(day).atTime(4, 0));
        }
        for (Map.Entry<String, String[]> e : MOVES.entrySet()) {
            String[] m = e.getValue();
            assertTrue(has(club(g, m[1]), e.getKey()), e.getKey() + " is at " + m[1]);
            assertFalse(has(club(g, m[0]), e.getKey()), e.getKey() + " has left " + m[0]);
        }
    }

    @Test
    void davidRobertsIsInVillasSquad() {
        Club villa = club(run.game, "aston-villa");
        assertNotNull(villa);
        assertTrue(has(villa, "david-roberts-u") || villa.getPlayers().stream().anyMatch(
                p -> p.getPerson() != null && "Roberts".equals(p.getPerson().getLastname())), "Roberts at Villa");
        assertEquals(1, villa.getPlayers().stream().filter(p -> p.getPerson() != null
                && "Roberts".equals(p.getPerson().getLastname())).count());
    }
}
