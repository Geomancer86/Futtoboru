package com.rndmodgames.futtoboru.tables.widgets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.jobs.ClubBrowserScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UX-02, headless: the reusable {@link SortableList} on its own, and on the two screens it is wired into (the club
 * list and Registrations-and-approaches). A heading click changes the row order and moves the arrow; a filter text
 * narrows the rows and, when nothing is left, a words line shows instead of a blank. (The squad, Candidates, Shortlist,
 * job board, match history and gate book keep their {@code ListControls}; their tests are unchanged.)
 */
@Tag("slow")
class SortableTablesScreensTest extends ScreenHarness {

    private record Row(String name, int figure) {
    }

    @Test
    void sortsByTheInternalValueTogglesAndFilters() {
        SortableList<Row> list = new SortableList<>(List.of(
                SortableList.Column.<Row>of("name", "jobs_club_name", Comparator.comparing(Row::name)),
                SortableList.Column.<Row>high("figure", "jobs_standing", Comparator.comparingInt(Row::figure))),
                Row::name);
        List<Row> rows = List.of(new Row("Bury", 40), new Row("Aston", 10), new Row("Derby", 90));
        assertEquals("Aston", list.view(rows).get(0).name());
        list.click("figure"); // a "high" column opens high to low
        assertEquals("Derby", list.view(rows).get(0).name());
        list.click("figure"); // a second click reverses
        assertEquals("Aston", list.view(rows).get(0).name());
        list.setFilterText("  ur ");
        assertEquals(List.of("Bury"), list.view(rows).stream().map(Row::name).toList());
        list.setFilterText("zzz");
        assertTrue(list.view(rows).isEmpty());
    }

    @Test
    void clubListSortsFiltersAndSaysSoWhenNothingFits() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ClubBrowserScreenTable screen = new ClubBrowserScreenTable(application);
                place(stage, size, screen);
                String where = where("club list", size);
                assertFits(stage, screen, where);
                List<String> opening = names(screen, "club-row");
                assertTrue(opening.size() > 3, where + ": clubs listed");
                List<String> byName = new ArrayList<>(opening);
                byName.sort(String.CASE_INSENSITIVE_ORDER);
                assertEquals(byName, opening, where + ": opens by name");
                click(screen, "sort-name"); // the same column: reverses
                settle(stage);
                List<String> reversed = names(screen, "club-row");
                assertEquals(byName.get(byName.size() - 1), reversed.get(0), where + ": name descending");
                assertTrue(((Label) screen.findActor("sort-name")).getText().toString().endsWith(" v"), where);
                click(screen, "sort-country");
                settle(stage);
                assertEquals(opening.size(), names(screen, "club-row").size(), where + ": same rows, new order");
                click(screen, "sort-standing"); // the figure behind the stars sorts, and is not shown
                settle(stage);
                assertEquals(opening.size(), names(screen, "club-row").size(), where);
                VisTextField field = screen.findActor("filter-text");
                assertNotNull(field, where);
                String needle = opening.get(0).substring(0, 3).toLowerCase();
                type(field, needle);
                settle(stage);
                List<String> narrowed = names(screen, "club-row");
                assertFalse(narrowed.isEmpty(), where);
                assertTrue(narrowed.size() <= opening.size(), where);
                assertTrue(narrowed.contains(opening.get(0)), where); // name or country matches the words
                type(field, "qqqqzzzz");
                settle(stage);
                assertTrue(names(screen, "club-row").isEmpty(), where);
                assertNotNull(screen.findActor("filter-none"), where + ": a words line, not a blank");
                assertFits(stage, screen, where + " filtered");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void registrationsSortByManAndFilterByWords() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        LocalDateTime today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
        List<String> men = new ArrayList<>();
        for (Candidate c : CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId())) {
            if (men.size() == 2) {
                break;
            }
            Player man = c.getPlayer();
            Shortlists.add(save, mine, man, today);
            if (Signings.SENT.equals(Signings.send(save, mine, Signings.draft(save, mine, man, today), today,
                    Futtoboru.randomOf(application)))) {
                men.add(man.getPerson().getName());
            }
        }
        Stage stage = stage();
        try {
            RegistrationsScreenTable screen = new RegistrationsScreenTable(application);
            screen.setCurrentClub(mine);
            screen.updateDynamicComponents();
            place(stage, SIZES[0], screen);
            assertFits(stage, screen, "registrations sortable");
            assertNotNull(screen.findActor("sort-man"));
            assertNotNull(screen.findActor("sort-other"));
            assertNotNull(screen.findActor("sort-date"));
            click(screen, "sort-date");
            settle(stage);
            assertTrue(((Label) screen.findActor("sort-date")).getText().toString().endsWith(" ^"));
            VisTextField field = screen.findActor("filter-text");
            type(field, "qqqqzzzz");
            settle(stage);
            String shown = text(screen);
            assertTrue(shown.contains(LanguageModLoader.getValue("list_filter_none")),
                    "an offer is there but the filter hides it, and says so in words");
            if (!men.isEmpty()) {
                type(field, "");
                settle(stage);
                assertFalse(text(screen).contains(LanguageModLoader.getValue("regs_none_offers")),
                        "cleared: the offer is back");
            }
        } finally {
            stage.dispose();
        }
    }

    /** typing: sets the text and fires the change, as a key press does */
    private static void type(VisTextField field, String text) {
        field.setText(text);
        field.fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
    }

    private static void click(Group root, String name) {
        Actor a = root.findActor(name);
        assertNotNull(a, name);
        for (var l : a.getListeners()) {
            if (l instanceof ClickListener) {
                ((ClickListener) l).clicked(null, 0, 0);
                return;
            }
        }
        throw new AssertionError(name + " has no click listener");
    }

    private static List<String> names(Group root, String name) {
        List<String> out = new ArrayList<>();
        for (Label l : collect(root, Label.class)) {
            if (name.equals(l.getName())) {
                out.add(l.getText().toString());
            }
        }
        return out;
    }
}
