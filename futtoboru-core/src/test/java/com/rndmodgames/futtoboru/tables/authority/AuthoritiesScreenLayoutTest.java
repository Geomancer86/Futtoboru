package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiScroll;

/**
 * FIX-AUTHWIDTH, headless at 1280x720 and 2560x1440: the Authorities screen (bodies tree on the date, then the bodies
 * and the competitions each runs) fits the content width when one body runs many competitions with long names, in
 * a 1888 and a 1965 year. The competitions used to sit in one row (1381 wide).
 */
class AuthoritiesScreenLayoutTest extends ScreenHarness {

    private static VisTable screen(LocalDate date) {
        Authority league = new Authority();
        league.setId(1L);
        league.setName("The Football League");
        List<Competition> competitions = new ArrayList<>();
        String[] names = { "Football League First Division", "Football League Second Division",
                "Football League Third Division North", "Football League Third Division South",
                "Football League Fourth Division", "Football League Cup", "Football League Super Cup",
                "Football League Group Cup", "Football League Centenary Trophy" };
        long id = 1;
        for (String n : names) {
            Competition c = new Competition();
            c.setId(id++);
            c.setName(n);
            c.setAuthorityId(1L);
            competitions.add(c);
        }
        VisTable content = new VisTable(false);
        content.top().left();
        content.defaults().left();
        content.add(new BodiesTreeTable(LivingHistoryData.loadDefault(), date, body -> List.of(),
                (club, text) -> new EntityLink(text, () -> { }))).left().row();
        content.add(AuthoritiesScreenTable.page(List.of(league), competitions, null, null,
                (competition, text) -> new EntityLink(text, () -> { }))).grow().left();
        VisTable screen = new VisTable();
        screen.top().left();
        screen.add(UiScroll.vertical(content)).grow();
        return screen;
    }

    @Test
    void aBodyWithManyCompetitionsFitsInEveryYear() {
        for (LocalDate date : new LocalDate[] { LocalDate.of(1888, 10, 18), LocalDate.of(1965, 10, 18) }) {
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    VisTable screen = screen(date);
                    place(stage, size, screen);
                    String w = where("authorities " + date, size);
                    assertTrue(text(stage.getRoot()).contains("Football League Third Division South"), w);
                    assertFits(stage, screen, w);
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    /** ASM-05: the forecast and the result lines of a bloc vote (long, with the why) wrap inside the body's box. */
    @Test
    void theBlocVoteForecastAndResultLinesFit() {
        LocalDate date = LocalDate.of(1967, 10, 18);
        String why = "The smaller top-flight clubs: 27 of 30 votes to Horacio Fernandez Villanueva; needs safety, and "
                + "Horacio Fernandez Villanueva offers it; good trust (4 stars) in the chair; owes the chair favours";
        String forecast = "The regions: undecided between Horacio Fernandez Villanueva and Ernesto Gutierrez Ocampo (2 to 4 stars)";
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable content = new VisTable(false);
                content.top().left();
                content.add(new BodiesTreeTable(LivingHistoryData.loadDefault(), date, body -> List.of(),
                        (club, text) -> new EntityLink(text, () -> { }), null,
                        body -> body.offices().isEmpty() ? List.<String>of()
                                : List.of("forecast-president-regions|" + forecast, "vote-president-small-top|" + why)))
                        .left().row();
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(UiScroll.vertical(content)).grow();
                place(stage, size, screen);
                String w = where("bloc vote lines", size);
                assertTrue(text(stage.getRoot()).contains("owes the chair favours"), w);
                assertFits(stage, screen, w);
            } finally {
                stage.dispose();
            }
        }
    }

    /** ASM-06: the lobby buttons under a bloc wrap inside the body's box, with the why line of the last action below. */
    @Test
    void theLobbyButtonsFitAndShowTheWhyLine() {
        LocalDate date = LocalDate.of(1967, 10, 18);
        String why = "You spent a day with the delegates of The smaller top-flight clubs and heard them out: you know "
                + "their needs better.  Their trust in you: little trust (2 stars), now fair trust (3 stars).";
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable content = new VisTable(false);
                content.top().left();
                BodiesTreeTable table = new BodiesTreeTable(LivingHistoryData.loadDefault(), date, body -> List.of(),
                        (club, text) -> new EntityLink(text, () -> { }), null,
                        body -> body.offices().isEmpty() ? List.<String>of()
                                : List.of("small-top|The smaller top-flight clubs: 5 clubs"));
                table.withLobbying(new BodiesTreeTable.Lobbying() {
                    @Override
                    public List<String> actions() {
                        return List.of("meeting", "letter", "poll", "leak", "promise", "coalition");
                    }

                    @Override
                    public boolean can(LivingHistoryData.Body body, String bloc, String action) {
                        return true;
                    }

                    @Override
                    public String take(LivingHistoryData.Body body, String bloc, String action) {
                        return why;
                    }
                });
                content.add(table).left().row();
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(UiScroll.vertical(content)).grow();
                place(stage, size, screen);
                String w = where("lobby buttons", size);
                assertFits(stage, screen, w);
                for (com.badlogic.gdx.scenes.scene2d.Actor a : allActors(stage.getRoot())) {
                    if (a.getName() != null && a.getName().endsWith("/meeting")
                            && a.getName().startsWith(BodiesTreeTable.LOBBY_BUTTON)) {
                        a.fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
                        break;
                    }
                }
                place(stage, size, screen);
                assertTrue(text(stage.getRoot()).contains("their needs better"), w);
                assertFits(stage, screen, w);
            } finally {
                stage.dispose();
            }
        }
    }

    private static List<com.badlogic.gdx.scenes.scene2d.Actor> allActors(com.badlogic.gdx.scenes.scene2d.Actor root) {
        List<com.badlogic.gdx.scenes.scene2d.Actor> out = new ArrayList<>();
        out.add(root);
        if (root instanceof com.badlogic.gdx.scenes.scene2d.Group) {
            for (com.badlogic.gdx.scenes.scene2d.Actor c : ((com.badlogic.gdx.scenes.scene2d.Group) root).getChildren()) {
                out.addAll(allActors(c));
            }
        }
        return out;
    }
}
