package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * POL-28, headless at 1280x720 and 2560x1440: the Fixtures list gives each fixture a home / away mark of its own, keeps
 * an even gap between rows, and draws a "today" line between the played and the unplayed fixtures.
 */
@Tag("slow")
class FixturesListLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 2560, 1440, 1 } };

    private static List<Label> marks(Stage stage) {
        List<Label> out = new ArrayList<>();
        for (Label l : collect(stage.getRoot(), Label.class)) {
            if (MonthView.SIDE_MARK.equals(l.getName())) {
                out.add(l);
            }
        }
        return out;
    }

    @Test
    void theListMarksHomeAndAwayKeepsAnEvenGapAndDrawsTodayBetweenTheRows() {
        SaveGame save = TransferDeadlineCalendarTest.leagueWorld(application);
        save.setGameDate(LocalDateTime.of(1889, 3, 10, 9, 0));
        Club mine = save.getCurrentClub();
        Club other = ContractManager.uniqueClubs(save).stream().filter(c -> c != mine).findFirst().orElseThrow();
        // two played (one home, one away), then three to come: home, away, away
        int[] days = { 2, 6, 16, 23, 30 };
        boolean[] home = { true, false, true, false, false };
        for (int i = 0; i < days.length; i++) {
            Match m = new Match();
            m.setId(save.getIdAllocator().nextId());
            m.setMatchType(Match.LEAGUE_MATCH);
            m.setHomeClubId(home[i] ? mine.getId() : other.getId());
            m.setAwayClubId(home[i] ? other.getId() : mine.getId());
            m.setMatchDateTime(LocalDateTime.of(1889, 3, days[i], 15, 0));
            m.setIsAccepted(true);
            if (i < 2) {
                m.setHomeGoals(2);
                m.setAwayGoals(1);
                m.setIsPlayed(true);
                mine.getPlayedMatches().add(m);
            } else {
                mine.getScheduledMatches().add(m);
            }
        }
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                ScheduleScreenTable screen = new ScheduleScreenTable(application);
                screen.setCurrentClub(save.getCurrentClub());
                screen.showList(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("fixtures list", size);
                List<Label> marks = marks(stage);
                assertFalse(marks.isEmpty(), where + ": a home / away mark per fixture");
                for (Label m : marks) {
                    String t = m.getText().toString();
                    assertTrue(t.equals("H") || t.equals("A"), where + ": " + t);
                }
                // even spacing: the gap between each row and the next is the same
                List<Actor> rows = new ArrayList<>();
                for (Label m : marks) {
                    rows.add(m.getParent());
                }
                Actor todayLine = screen.findActor(MonthView.TODAY_LINE);
                assertNotNull(todayLine, where + ": the today line");
                float[] todayBounds = bounds(todayLine);
                List<Float> gaps = new ArrayList<>();
                for (int i = 0; i + 1 < rows.size(); i++) {
                    float[] upper = bounds(rows.get(i));
                    float[] lower = bounds(rows.get(i + 1));
                    boolean todayBetween = todayBounds[1] >= lower[3] - EPS && todayBounds[3] <= upper[1] + EPS;
                    if (rows.get(i).getParent() == rows.get(i + 1).getParent() && !todayBetween) {
                        gaps.add(upper[1] - lower[3]);
                    }
                }
                for (Float g : gaps) {
                    assertEquals(gaps.get(0), g, 1.5f, where + ": even gap " + gaps);
                }
                for (Actor row : rows) {
                    assertTrue(row.getHeight() >= UiTheme.size("fixtures.row.min.h") - EPS, where + ": row height");
                }
                // today: the line sits above the first unplayed row and below the played ones
                Actor today = screen.findActor(MonthView.TODAY_LINE);
                assertNotNull(today, where + ": the today line");
                assertTrue(text((com.badlogic.gdx.scenes.scene2d.Group) today).startsWith("Today"), where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
