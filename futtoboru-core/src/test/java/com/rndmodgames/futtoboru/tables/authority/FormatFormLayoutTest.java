package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiScroll;

/**
 * ASM-17, headless at 1280x720 and 960x540: the player-president's "Table a format proposal" form on his body's card
 * fits, shows the forecast per group (words + stars) before he tables it, and tabling puts the draft to the vote and
 * shows the result.
 */
class FormatFormLayoutTest extends ScreenHarness {

    private static final LocalDate DATE = LocalDate.of(1967, 10, 18);
    private static final String FORECAST = "The big clubs: likely for the motion (3 to 4 stars); the regions: undecided "
            + "between the motion and no change, with a good deal of doubt about what the smaller clubs will do (2 to 4 stars)";

    private static Body body() {
        for (Body b : LivingHistoryData.loadDefault().bodies()) {
            if (b.alive(DATE) && !b.offices().isEmpty()) {
                return b;
            }
        }
        throw new AssertionError("no body with offices in the default data");
    }

    private static Actor named(Actor root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof Group g) {
            for (Actor c : g.getChildren()) {
                Actor f = named(c, name);
                if (f != null) {
                    return f;
                }
            }
        }
        return null;
    }

    private static void click(Actor a) {
        a.fire(new ChangeListener.ChangeEvent());
    }

    @Test
    void theFormatFormFitsShowsTheForecastAndTablesTheDraft() {
        Body b = body();
        for (float[] size : new float[][] { { 1280, 720, 1 }, { 960, 540, 1 } }) {
            Stage stage = stage();
            try {
                List<int[]> tabled = new ArrayList<>();
                BodiesTreeTable table = new BodiesTreeTable(LivingHistoryData.loadDefault(), DATE, x -> List.of(),
                        (club, text) -> new EntityLink(text, () -> { }));
                table.withFormatting(new BodiesTreeTable.Formatting() {
                    @Override
                    public boolean offered(Body body) {
                        return body.id().equals(b.id());
                    }

                    @Override
                    public int current(Body body) {
                        return 16;
                    }

                    @Override
                    public int fromYear() {
                        return 1968;
                    }

                    @Override
                    public List<String> forecast(Body body, int s, int sections, int up, int down) {
                        return List.of(FORECAST);
                    }

                    @Override
                    public List<String> effects(Body body, int s, int sections, int up, int down) {
                        return List.of("Money per club: worse (2 stars). With 18 clubs each takes 89% of the money it takes now.",
                                "Travel: much as now (3 stars). The journeys stay about as long as they are now.");
                    }

                    @Override
                    public String table(Body body, int s, int sections, int up, int down) {
                        tabled.add(new int[] { s, sections, up, down });
                        return "The assembly carried the format: " + s + " clubs, from the 1968 season.";
                    }
                });
                VisTable content = new VisTable(false);
                content.top().left();
                content.add(table).left().row();
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(UiScroll.vertical(content)).grow();
                place(stage, size, screen);
                String w = where("format form", size);
                assertNotNull(named(stage.getRoot(), BodiesTreeTable.FORMAT_OPEN + b.id()), w);
                assertNull(named(stage.getRoot(), BodiesTreeTable.FORMAT_VOTE + b.id()), "the form starts closed: " + w);

                click(named(stage.getRoot(), BodiesTreeTable.FORMAT_OPEN + b.id()));
                click(named(stage.getRoot(), BodiesTreeTable.FORMAT_STEP + b.id() + "/0+"));
                place(stage, size, screen);
                assertTrue(text(stage.getRoot()).contains("likely for the motion"), "forecast before tabling: " + w);
                assertTrue(text(stage.getRoot()).contains("Clubs in the league: 18"), w);
                assertTrue(text(stage.getRoot()).contains("Money per club: worse"), "effects before tabling: " + w);
                assertFits(stage, screen, w);

                click(named(stage.getRoot(), BodiesTreeTable.FORMAT_VOTE + b.id()));
                place(stage, size, screen);
                assertEquals(1, tabled.size(), "tabling puts the draft to the vote once");
                assertEquals(18, tabled.get(0)[0]);
                assertTrue(text(stage.getRoot()).contains("The assembly carried the format"), w);
                assertFits(stage, screen, w);
            } finally {
                stage.dispose();
            }
        }
    }
}
