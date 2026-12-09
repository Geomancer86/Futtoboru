package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/** GBH-05: the governing-body tree on a date: parents, powers and hidden bodies by date, the next meeting. */
class BodyTreeTest {

    private static final LivingHistoryData CORE = LivingHistoryData.loadDefault();

    private static List<String> ids(List<BodyTree.Node> nodes) {
        List<String> out = new ArrayList<>();
        for (BodyTree.Node n : nodes) {
            out.add(n.body().id());
        }
        return out;
    }

    private static BodyTree.Node node(List<BodyTree.Node> nodes, String id) {
        for (BodyTree.Node n : nodes) {
            if (n.body().id().equals(id)) {
                return n;
            }
        }
        return null;
    }

    @Test
    void theCoreTreeOf1888HasTheLeagueUnderTheFaUnderTheBoard() {
        List<BodyTree.Node> tree = BodyTree.build(CORE, LocalDate.of(1888, 9, 8), false);
        assertEquals(0, node(tree, "ifab").depth());
        assertEquals(1, node(tree, "fa").depth());
        assertEquals(2, node(tree, "football-league").depth());
        assertEquals("fa", node(tree, "football-league").parentId());
        assertEquals(1, node(tree, "sfa").depth());
        assertEquals(1, node(tree, "faw").depth());
        assertEquals(1, node(tree, "ifa").depth());
        // parents come before their children
        assertTrue(ids(tree).indexOf("ifab") < ids(tree).indexOf("fa"));
        assertTrue(ids(tree).indexOf("fa") < ids(tree).indexOf("football-league"));
    }

    @Test
    void aBodyNotYetFoundedIsHiddenUntilItIsAskedFor() {
        LocalDate d = LocalDate.of(1888, 9, 8);
        assertNull(node(BodyTree.build(CORE, d, false), "scottish-league"), "founded 1890");
        BodyTree.Node shown = node(BodyTree.build(CORE, d, true), "scottish-league");
        assertFalse(shown.alive());
        assertTrue(shown.notYetFounded(d));
        // and before the Board and the League exist, the FA is a root
        List<BodyTree.Node> early = BodyTree.build(CORE, LocalDate.of(1880, 1, 1), false);
        assertNull(node(early, "ifab"));
        assertNull(node(early, "football-league"));
        assertEquals(0, node(early, "fa").depth());
        // from 1890 the Scottish League sits under the Scottish FA
        BodyTree.Node sl = node(BodyTree.build(CORE, LocalDate.of(1891, 1, 1), false), "scottish-league");
        assertEquals("sfa", sl.parentId());
        assertEquals(2, sl.depth());
    }

    @Test
    void powersFollowTheDate() {
        assertFalse(node(BodyTree.build(CORE, LocalDate.of(1888, 9, 8), false), "fa").powers()
                .contains("wages-transfers"));
        assertTrue(node(BodyTree.build(CORE, LocalDate.of(1901, 6, 1), false), "fa").powers()
                .contains("wages-transfers"));
        assertEquals(List.of("laws"), node(BodyTree.build(CORE, LocalDate.of(1888, 9, 8), false), "ifab").powers());
    }

    private static final String DATED = """
            {"bodies": [
              {"id": "a", "name": "A", "from": "1880-01-01", "majority": 0.5, "seats": 3},
              {"id": "b", "name": "B", "from": "1880-01-01", "majority": 0.5, "seats": 3, "meets": "03-10",
               "dissolved": "1900-01-01"},
              {"id": "c", "name": "C", "from": "1880-01-01", "seats": 3, "meets": "09-01",
               "parents": [{"id": "a", "until": "1890-01-01"}, {"id": "b", "from": "1890-01-01"}],
               "powers": [{"power": "laws", "from": "1880-01-01", "until": "1895-01-01"},
                          {"power": "grounds", "from": "1895-01-01"}],
               "majority": {"default": 0.5, "grounds": 0.75}}
            ]}""";

    @Test
    void aParentChangesOnItsDateAndAPowerMovesOn() {
        LivingHistoryData d = LivingHistoryData.parse(List.of(DATED), null);
        assertEquals("a", node(BodyTree.build(d, LocalDate.of(1889, 6, 1), false), "c").parentId());
        BodyTree.Node late = node(BodyTree.build(d, LocalDate.of(1896, 6, 1), false), "c");
        assertEquals("b", late.parentId());
        assertEquals(1, late.depth());
        assertEquals(List.of("grounds"), late.powers());
        assertEquals(List.of("grounds"), BodyTree.overriddenPowers(late.body(), late.powers()));
        assertEquals(List.of("laws"), node(BodyTree.build(d, LocalDate.of(1889, 6, 1), false), "c").powers());
        // a dissolved parent is gone: its child becomes a root
        assertEquals(0, node(BodyTree.build(d, LocalDate.of(1900, 6, 1), false), "c").depth());
        assertNull(node(BodyTree.build(d, LocalDate.of(1900, 6, 1), false), "b"));
        assertNull(node(BodyTree.build(d, LocalDate.of(1900, 6, 1), true), "b").nextMeeting());
    }

    @Test
    void theNextMeetingIsThisYearsOrNextYears() {
        LivingHistoryData.Body fa = CORE.body("fa");
        assertEquals(LocalDate.of(1889, 6, 1), BodyTree.nextMeeting(fa, LocalDate.of(1888, 9, 8)));
        assertEquals(LocalDate.of(1889, 6, 1), BodyTree.nextMeeting(fa, LocalDate.of(1889, 6, 1)));
        assertEquals(LocalDate.of(1890, 6, 1), BodyTree.nextMeeting(fa, LocalDate.of(1889, 6, 2)));
        assertNull(BodyTree.nextMeeting(CORE.body("sfa"), LocalDate.of(1889, 6, 2)), "no yearly meeting");
        // the first meeting of a body founded later is after its founding
        assertEquals(LocalDate.of(1889, 5, 25), BodyTree.nextMeeting(CORE.body("football-league"),
                LocalDate.of(1888, 6, 1)));
        assertEquals(LocalDate.of(1888, 5, 25), BodyTree.nextMeeting(CORE.body("football-league"),
                LocalDate.of(1888, 1, 1)));
        LivingHistoryData d = LivingHistoryData.parse(List.of(DATED), null);
        assertNull(BodyTree.nextMeeting(d.body("b"), LocalDate.of(1899, 6, 1)), "dissolved before it meets again");
    }
}
