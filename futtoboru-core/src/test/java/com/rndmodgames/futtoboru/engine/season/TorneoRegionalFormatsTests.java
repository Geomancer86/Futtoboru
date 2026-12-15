package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.engine.cup.Qualification;

/**
 * ARG67-05b (D85): the Torneo Regional's dated stages blocks 1968-72, one test per format shape, and the rows that put
 * its winners into that year's Nacional. Reads the shipped data directly (no world).
 */
class TorneoRegionalFormatsTests {

    private static final String REGIONAL = "argentine-torneo-regional";

    /** the Regional's stage blocks of {@code year}, in file order, as "kind[:rounds] groups x size q legs" */
    private static List<String> shapes(int year) {
        List<String> out = new ArrayList<>();
        try (InputStream in = TorneoRegionalFormatsTests.class
                .getResourceAsStream("/gamedata/season-1893/competitions.json")) {
            for (JsonValue c = new JsonReader().parse(in).child; c != null; c = c.next) {
                if (!REGIONAL.equals(c.getString("id", null))) {
                    continue;
                }
                for (JsonValue b = c.get("stages").child; b != null; b = b.next) {
                    if (Integer.parseInt(b.getString("from").substring(0, 4)) != year) {
                        continue;
                    }
                    String kind = b.getString("kind");
                    out.add("groups".equals(kind)
                            ? "groups " + b.getInt("groups", 0) + "x" + b.getInt("groupSize") + " q" + b.getInt("qualify") + " legs"
                                    + b.getInt("legs", 0)
                            : kind + ":" + b.getString("rounds") + " legs" + b.getInt("legs", 0));
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return out;
    }

    private static Qualification.Rule row(String to, int year) {
        try (InputStream in = TorneoRegionalFormatsTests.class.getResourceAsStream("/gamedata/season-1965/qualification.json")) {
            Qualification.Rule found = null;
            for (JsonValue v = new JsonReader().parse(in).child; v != null; v = v.next) {
                Qualification.Rule r = Qualification.parse(v);
                if (to.equals(r.to()) && r.from() <= year && year <= r.until()) {
                    found = r;
                }
            }
            assertNotNull(found, to + " " + year);
            return found;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> groupLetters(int year) {
        List<String> out = new ArrayList<>();
        for (Qualification.Edge e : row(REGIONAL, year).edges(Qualification.INVITATION)) {
            out.add(e.stage());
        }
        return out;
    }

    private static Qualification.Edge groupWinners(int year) {
        for (Qualification.Edge e : row("argentine-nacional", year).edges(Qualification.STAGE)) {
            if (Qualification.GROUP_WINNERS.equals(e.stage())) {
                return e;
            }
        }
        throw new AssertionError("no group-winners edge in " + year);
    }

    /** 1968: a preliminary and a first two-legged round, four groups of four, then four final groups of two */
    @Test
    void shape1968PreliminaryRoundThenGroupsThenFinalGroupsOfTwo() {
        assertEquals(List.of("knockout:Q1 legs2", "knockout:1 legs2", "groups 4x4 q2 legs2", "groups 4x5 q1 legs2"), shapes(1968));
        assertEquals(List.of("GA", "GB", "GC", "GD"), groupLetters(1968));
        assertEquals(4, groupWinners(1968).count());
    }

    /** 1969: four groups, and a fifth place played among the losing finalists (a PLAYOFF edge of the Nacional row) */
    @Test
    void shape1969GroupsAndAFifthPlacePlayOff() {
        assertEquals(List.of("groups 4x6 q1 legs2", "knockout:F legs1"), shapes(1969));
        assertEquals(List.of("GA", "GB", "GC", "GD"), groupLetters(1969));
        assertEquals(4, groupWinners(1969).count());
        Qualification.Edge fifth = row("argentine-nacional", 1969).edges(Qualification.PLAYOFF).get(0);
        assertEquals(List.of("club-sportivo-desamparados"), fifth.clubs());
        assertEquals(4, fifth.count(), "four losing finalists");
    }

    /**
     * 1970 (ARG67-28, RB3-ARG-REGALL): no groups: a four-stage two-legged bracket, clubs joining at stages 1, 2 and 3,
     * the final stage's two winners to the Nacional
     */
    @Test
    void shape1970IsAFourStageBracketWithEntryStages() {
        assertEquals(List.of("bracket:1-F legs2"), shapes(1970));
        assertEquals(List.of("K1", "K2", "K3"), groupLetters(1970));
        assertEquals(2, groupWinners(1970).count());
    }

    /** 1971: seven groups, two of four and five of three, home and away; seven winners plus four plazas fijas */
    @Test
    void shape1971SevenGroupsAndFourPlazasFijas() {
        assertEquals(List.of("groups 7x4 q1 legs2"), shapes(1971));
        assertEquals(List.of("GA", "GB", "GC", "GD", "GE", "GF", "GG"), groupLetters(1971));
        assertEquals(7, groupWinners(1971).count());
        assertEquals(4, row("argentine-nacional", 1971).edges(Qualification.FIXED).stream().mapToInt(x -> x.clubs().size()).sum());
    }

    /** 1972: three groups of eight with quarter-finals, then the repechaje as a PLAYOFF edge (Gimnasia Mendoza's place) */
    @Test
    void shape1972ThreeGroupsAndTheRepechaje() {
        assertEquals(List.of("knockout:QF legs2", "groups 3x8 q1 legs2", "knockout:F legs1"), shapes(1972));
        assertEquals(List.of("GA", "GB", "GC"), groupLetters(1972));
        assertEquals(3, groupWinners(1972).count());
        // ARG67-23: San Martin (Mendoza)'s plaza is now a PLAYOFF edge read from the 1971 second Torneo de los 4
        Qualification.Edge repechaje = row("argentine-nacional", 1972).edges(Qualification.PLAYOFF).stream()
                .filter(e -> !Qualification.miniPlayoff(e)).findFirst().orElseThrow();
        assertEquals(List.of("gimnasia-y-esgrima-de-mendoza"), repechaje.clubs());
        assertEquals(3, row("argentine-nacional", 1972).edges(Qualification.FIXED).stream().mapToInt(x -> x.clubs().size()).sum()); // ARG67-25: San Martin (Tucuman) has an edge of its own
    }

    /** every Regional row's groups hold only clubs of the shipped 1965 world, each once, and no Nacional row invites */
    @Test
    void rowsNameTheWorldsClubsOnceAndNoInterimInvitationIsLeft() {
        List<String> seen = new ArrayList<>();
        for (int year = 1968; year <= 1972; year++) {
            seen.clear();
            for (Qualification.Edge e : row(REGIONAL, year).edges(Qualification.INVITATION)) {
                for (String club : e.clubs()) {
                    assertTrue(!seen.contains(club), year + ": " + club + " once");
                    seen.add(club);
                }
            }
            assertTrue(row("argentine-nacional", year).edges(Qualification.INVITATION).isEmpty(), "" + year);
        }
    }
}
