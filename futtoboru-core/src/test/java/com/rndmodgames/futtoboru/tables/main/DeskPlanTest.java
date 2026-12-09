package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;

/** QOL2-U7: Today's business ordered by urgency, calm letters grouped by kind, capped to fit above the fold. */
class DeskPlanTest {

    private static final LocalDate TODAY = LocalDate.of(1889, 4, 20);

    private static DeskData.Item letter(String type, int dueIn) {
        Message m = new Message();
        m.setMessageType(type);
        return new DeskData.Item(DeskData.Kind.LETTER, TODAY.plusDays(dueIn), "L " + type, null, m);
    }

    private static DeskData.Item hurt() {
        return new DeskData.Item(DeskData.Kind.SHEET_UNAVAILABLE, TODAY.plusDays(3), "Jimmy Ross", "x", null);
    }

    @Test
    void urgencyOrdersRedBeforeAmberBeforeCalm() {
        assertEquals(DeskData.Urgency.RED, DeskData.urgencyOf(hurt(), TODAY));
        assertEquals(DeskData.Urgency.AMBER, DeskData.urgencyOf(letter("X", 1), TODAY));
        assertEquals(DeskData.Urgency.AMBER, DeskData.urgencyOf(letter("X", -2), TODAY));
        assertEquals(DeskData.Urgency.NORMAL, DeskData.urgencyOf(letter("X", 5), TODAY));
    }

    @Test
    void calmLettersFoldIntoOneLineByKindWithTheEarliestDeadline() {
        List<DeskData.Item> items = List.of(letter("RECRUIT_TRIAL_DAY", 9), letter("RECRUIT_TRIAL_DAY", 4),
                letter("RECRUIT_NOT_RETAINED", 6), letter("FRIENDLY_INVITATION", 7));
        DeskData.Plan plan = DeskData.plan(items, TODAY, 3);
        assertEquals(1, plan.lines().size());
        DeskData.Line group = plan.lines().get(0);
        assertTrue(group.isGroup());
        assertEquals(4, group.count());
        assertEquals(TODAY.plusDays(4), group.due());
        assertEquals(2, group.kinds().get("trial"));
        assertEquals(1, group.kinds().get("release"));
        assertEquals(1, group.kinds().get("invitation"));
        assertEquals(DeskData.Urgency.NORMAL, group.urgency());
    }

    @Test
    void theUrgentSheetLineComesFirstEvenBuriedUnderManyLetters() {
        List<DeskData.Item> items = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            items.add(letter("RECRUIT_TRIAL_DAY", 3 + i));
        }
        items.add(hurt());
        DeskData.Plan plan = DeskData.plan(items, TODAY, 3);
        assertEquals(2, plan.lines().size());
        assertFalse(plan.lines().get(0).isGroup());
        assertEquals("Jimmy Ross", plan.lines().get(0).item().subject());
        assertEquals(DeskData.Urgency.RED, plan.lines().get(0).urgency());
        assertEquals(8, plan.lines().get(1).count());
    }

    @Test
    void theCapFoldsExtraUrgentLettersIntoTheGroupAndCountsWhatIsLeftOut() {
        List<DeskData.Item> items = new ArrayList<>();
        items.add(hurt());
        items.add(letter("A", 0));
        items.add(letter("B", 1));
        items.add(letter("C", 1));
        DeskData.Plan plan = DeskData.plan(items, TODAY, 3);
        assertEquals(3, plan.lines().size());
        assertEquals(0, plan.hidden());
        assertTrue(plan.lines().get(2).isGroup());
        assertEquals(2, plan.lines().get(2).count());

        List<DeskData.Item> sheets = List.of(hurt(), hurt(), hurt(), hurt(), hurt());
        DeskData.Plan capped = DeskData.plan(sheets, TODAY, 3);
        assertEquals(3, capped.lines().size());
        assertEquals(2, capped.hidden());
    }

    @Test
    void quietItemsComeAfterTheLetterGroup() {
        DeskData.Item retained = new DeskData.Item(DeskData.Kind.RETAINED_LIST, TODAY.plusDays(20), "3", null, null);
        DeskData.Plan plan = DeskData.plan(List.of(letter("X", 5), retained), TODAY, 3);
        assertTrue(plan.lines().get(0).isGroup());
        assertEquals(DeskData.Kind.RETAINED_LIST, plan.lines().get(1).item().kind());
    }

    @Test
    void kindsAreFromAClosedSet() {
        assertEquals("other", DeskData.kindOf(null));
        assertEquals("other", DeskData.kindOf(new Message()));
        assertEquals("trial", DeskData.kindOf(letter("RECRUIT_TRIAL_DAY", 0).letter()));
        assertTrue(DeskData.plan(List.of(), TODAY, 3).lines().isEmpty());
    }

    /**
     * Layout budget at 1280x720 and 2560x1440: the heading, the desk card and the two rows of widgets fit the window.
     * The widgets are VisUI (GL needed), so the budget is checked on the line cap that drives the desk's height.
     */
    @Test
    void theDeskCapKeepsEveryWidgetAboveTheFold() {
        final int chrome = 90 + 60; // top bar and the club heading
        final int widgetRows = 190 + 130; // fixture-league-result row (the slice is the tall one) and messages-balance row
        final int deskBase = 60; // the card's title and padding
        final int line = 34;
        for (int h : new int[] { 720, 1440 }) {
            int lines = DeskData.maxLinesFor(h);
            int used = chrome + widgetRows + deskBase + lines * line;
            assertTrue(used <= h, "height " + h + " needs " + used);
        }
        assertEquals(3, DeskData.maxLinesFor(720));
        assertTrue(DeskData.maxLinesFor(1440) <= 8);
        assertTrue(DeskData.maxLinesFor(100) >= 1);
    }
}
