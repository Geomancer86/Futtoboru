package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;

/** GBH-05 (D46), headless at 1280x720 and 2560x1440: the bodies tree fits, labels have a width, a node opens to club links. */
class BodiesTreeTableLayoutTest extends ScreenHarness {

    private static List<Club> clubs() {
        List<Club> out = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            Club c = new Club();
            c.setId((long) i);
            c.setName("Test Rovers " + i);
            out.add(c);
        }
        return out;
    }

    private static BodiesTreeTable table(LocalDate date) {
        return new BodiesTreeTable(LivingHistoryData.loadDefault(), date,
                body -> "football-league".equals(body.id()) ? clubs() : List.of(),
                (club, text) -> new EntityLink(text, () -> { }));
    }

    private static Button find(Stage stage, String name) {
        return (Button) stage.getRoot().findActor(name);
    }

    @Test
    void anAppointedAfaHeadSaysWhyThereIsNoVoteAndWhenTheClubsFirstVote() {
        LocalDate day = LocalDate.of(1967, 3, 5);
        com.rndmodgames.futtoboru.system.SaveGame save = new com.rndmodgames.futtoboru.system.SaveGame();
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                BodiesTreeTable tree = new BodiesTreeTable(LivingHistoryData.loadDefault(), day, body -> List.of(),
                        (club, text) -> new EntityLink(text, () -> { }),
                        (body, office) -> com.rndmodgames.futtoboru.engine.era.OfficeHolders.holderOf(save,
                                LivingHistoryData.loadDefault(), body, office, day,
                                com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(1)));
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(UiScroll.vertical(tree)).grow();
                place(stage, size, screen);
                String w = where("bodies tree 1967", size);
                Label holder = stage.getRoot().findActor(BodiesTreeTable.HOLDER_LINE + "aafl/president");
                assertNotNull(holder, w);
                assertTrue(holder.getText().toString().contains("Valent\u00edn Su\u00e1rez"), w + holder.getText());
                Label why = stage.getRoot().findActor(BodiesTreeTable.SOURCED_LINE + "aafl/president");
                assertNotNull(why, w + ": the why line under a holder history names");
                assertTrue(why.getText().toString().contains("1973"), w + why.getText());
                assertFits(stage, screen, w);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theTreeFitsAtEverySizeAndANodeOpensToClubLinks() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                BodiesTreeTable tree = table(LocalDate.of(1888, 9, 8));
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(UiScroll.vertical(tree)).grow();
                place(stage, size, screen);
                String w = where("bodies tree", size);
                String page = text(stage.getRoot());
                assertTrue(page.contains("The Football Association") && page.contains("Football League"), w + page);
                assertTrue(page.contains("the laws") && page.contains("Majority needed: 75%"), w + page);
                assertTrue(page.contains("Next meeting"), w);
                assertFalse(page.contains("Scottish Football League"), w + ": founded 1890, hidden");
                assertFalse(page.contains("Test Rovers"), w + ": members closed");
                assertFits(stage, screen, w);
                assertEveryButtonListens(stage.getRoot(), w);
                for (WrapLabel l : collect(stage.getRoot(), WrapLabel.class)) {
                    if (l.getWrap()) {
                        assertTrue(l.getWidth() >= 150f, w + ": a wrapped label " + l.getWidth() + " wide: " + l.getText());
                    }
                }

                press(find(stage, BodiesTreeTable.MEMBERS_BUTTON + "football-league"));
                settle(stage);
                int links = 0;
                for (EntityLink l : collect(stage.getRoot(), EntityLink.class)) {
                    links += l.getText().toString().startsWith("Test Rovers") ? 1 : 0;
                }
                assertEquals(12, links, w + ": a link for each club");
                assertTrue(text(stage.getRoot()).contains("Hide members (12)"), w);
                assertFits(stage, screen, w + " open");

                press(find(stage, BodiesTreeTable.HIDDEN_TOGGLE));
                settle(stage);
                String all = text(stage.getRoot());
                assertTrue(all.contains("Scottish Football League") && all.contains("Not yet founded"), w + ": " + all);
                assertFits(stage, screen, w + " with hidden");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theTreeChangesWithTheDate() {
        Stage stage = stage();
        try {
            BodiesTreeTable tree = table(LocalDate.of(1891, 9, 1));
            VisTable screen = new VisTable();
            screen.top().left();
            screen.add(UiScroll.vertical(tree)).grow();
            place(stage, SIZES[0], screen);
            Label l = null;
            for (Label x : collect(stage.getRoot(), Label.class)) {
                if ("gbh-body-scottish-league".equals(x.getName())) {
                    l = x;
                }
            }
            assertNotNull(l, "founded 1890: shown in 1891");
            assertTrue(text(stage.getRoot()).contains("Answers to Scottish Football Association."));
        } finally {
            stage.dispose();
        }
    }
}
