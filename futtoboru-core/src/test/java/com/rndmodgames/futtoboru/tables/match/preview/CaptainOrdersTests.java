package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.localization.LanguageModLoader;

/** MD-01c: the captain's answer per choice, the card's warnings, and confirming the orders on the sheet. */
class CaptainOrdersTests {

    private static Player man(long id, float leadership) {
        Player p = new Player();
        p.setId(id);
        Person person = new Person();
        person.setName("Nick");
        person.setLastname("Ross");
        p.setPerson(person);
        p.setLeadership(leadership);
        return p;
    }

    private static TeamSheet sheet(TeamShape shape, ClubStyle style) {
        TeamSheet sheet = new TeamSheet(1L, shape, style);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            sheet.setPlayerId(s, 100L + s);
        }
        sheet.setCaptainId(105L);
        return sheet;
    }

    private static Match match(long id) {
        Match m = new Match();
        m.setId(id);
        return m;
    }

    @Test
    void oneAnswerPerChoiceInPeriodWords() {
        List<CaptainOrders.Line> lines = CaptainOrders.answers(sheet(TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION),
                man(105, 11));
        assertEquals(List.of("orders_answer_shape_two_three_five", "orders_answer_style_combination",
                "orders_answer_captain_steady"), lines.stream().map(CaptainOrders.Line::key).toList());
        assertEquals(List.of("Nick Ross"), lines.get(2).args());
        assertTrue(LanguageModLoader.getValue("orders_answer_style_combination").contains("on the ground, sir"),
                LanguageModLoader.getValue("orders_answer_style_combination"));
    }

    @Test
    void everyShapeAndStyleHasItsAnswerInEveryBundle() {
        for (TeamShape shape : TeamShape.values()) {
            String key = CaptainOrders.shapeAnswerKey(shape);
            assertFalse(LanguageModLoader.getValue(key).equals(key), key);
        }
        for (ClubStyle style : ClubStyle.values()) {
            String key = CaptainOrders.styleAnswerKey(style);
            assertFalse(LanguageModLoader.getValue(key).equals(key), key);
            String words = MatchPreviewScreenTable.ordersStyleKey(style);
            assertFalse(LanguageModLoader.getValue(words).equals(words), words);
        }
    }

    @Test
    void theCaptainAnswersByHisLeadership() {
        assertEquals("orders_answer_captain_leader", CaptainOrders.captainAnswerKey(man(1, 16)));
        assertEquals("orders_answer_captain_steady", CaptainOrders.captainAnswerKey(man(1, 11)));
        assertEquals("orders_answer_captain_doubtful", CaptainOrders.captainAnswerKey(man(1, 6)));
        assertEquals("orders_answer_no_captain", CaptainOrders.captainAnswerKey(null));
        List<CaptainOrders.Line> nobody = CaptainOrders.answers(sheet(TeamShape.TWO_THREE_FIVE,
                ClubStyle.DRIBBLING), null);
        assertEquals(1, nobody.size(), "no captain: nobody answers the shape and style");
        assertEquals("orders_answer_no_captain", nobody.get(0).key());
    }

    @Test
    void warningsFromTheSheetsCheck() {
        assertEquals(List.of(), CaptainOrders.warnings(new TeamSheets.Check(11, 16, List.of(), false, List.of())));
        List<String> all = CaptainOrders.warnings(new TeamSheets.Check(10, 10, List.of(3), true, List.of())).stream()
                .map(CaptainOrders.Line::key).toList();
        assertEquals(List.of("hub_sheet_no_captain", "hub_sheet_short", "hub_sheet_out_of_position"), all);
        assertEquals("hub_sheet_empty", CaptainOrders.warnings(new TeamSheets.Check(9, 16, List.of(), false,
                List.of())).get(0).key());
        assertEquals("orders_warn_no_eleven", CaptainOrders.warnings(null).get(0).key());
    }

    @Test
    void theCardChangesTheSheetItselfAndAChangeAsksForConfirmingAgain() {
        TeamSheet sheet = sheet(TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        Match match = match(42);
        assertFalse(CaptainOrders.confirmed(sheet, match));
        CaptainOrders.confirm(sheet, match);
        assertTrue(CaptainOrders.confirmed(sheet, match));
        assertFalse(CaptainOrders.confirmed(sheet, match(43)), "confirmed for one match only");
        assertTrue(CaptainOrders.confirmed(sheet.copy(), match), "the frozen copy keeps it");

        CaptainOrders.setStyle(sheet, ClubStyle.COMBINATION);
        assertTrue(CaptainOrders.confirmed(sheet, match), "the same style changes nothing");
        CaptainOrders.setStyle(sheet, ClubStyle.DRIBBLING);
        assertEquals(ClubStyle.DRIBBLING, sheet.getStyle());
        assertFalse(CaptainOrders.confirmed(sheet, match));
        assertTrue(CaptainOrders.changedSince(sheet, match), "the orders changed since they were given");
        CaptainOrders.setStyle(sheet, ClubStyle.COMBINATION);
        assertTrue(CaptainOrders.confirmed(sheet, match), "back to what was ordered: the orders hold again");
        assertFalse(CaptainOrders.changedSince(sheet, match(43)), "no orders given for another match");

        CaptainOrders.confirm(sheet, match);
        CaptainOrders.setShape(sheet, TeamShape.TWO_TWO_SIX);
        assertEquals(TeamShape.TWO_TWO_SIX, sheet.getShape());
        assertEquals(TeamShape.SLOTS, sheet.selectedCount(), "the reshape drops nobody");
        assertFalse(CaptainOrders.confirmed(sheet, match));

        CaptainOrders.confirm(sheet, match);
        CaptainOrders.setCaptain(sheet, 999L);
        assertEquals(105L, sheet.getCaptainId(), "a man not in the eleven is refused");
        assertTrue(CaptainOrders.confirmed(sheet, match));
        CaptainOrders.setCaptain(sheet, 101L);
        assertEquals(101L, sheet.getCaptainId());
        assertFalse(CaptainOrders.confirmed(sheet, match));
        CaptainOrders.setCaptain(sheet, null);
        assertNull(sheet.getCaptainId());
    }

    @Test
    void aChangeMadeInTheTeamSheetEditorUndoesTheOrders() {
        TeamSheet sheet = sheet(TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        Match match = match(42);
        CaptainOrders.confirm(sheet, match);
        sheet.reshape(TeamShape.ONE_TWO_SEVEN); // what the editor's shape box does
        assertFalse(CaptainOrders.confirmed(sheet, match));
        assertTrue(CaptainOrders.changedSince(sheet, match));
        CaptainOrders.confirm(sheet, match);
        sheet.setCaptainId(102L); // the editor's captain box
        assertTrue(CaptainOrders.changedSince(sheet, match));
    }
}
