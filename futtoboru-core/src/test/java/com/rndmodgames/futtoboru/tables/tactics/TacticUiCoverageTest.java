package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/**
 * REV-TACUI: every setting of the catalogue that the era shows has its control on the tactics screen (a notched step
 * in the 1888 book, a drop-down with a why line on the 1965 sheet), at 1920x1080 and 2560x1440, and what is outside a
 * scroll pane lies on the stage. TACUI-01 (TAC-NE): with a known next opponent the named man-marker rows (their man,
 * our marker) are on the 1965 sheet too, and their man's box lists the opponent's men.
 */
@Tag("slow") // D111: 22 s, over the 2 s of a per-merge test
class TacticUiCoverageTest extends ScreenHarness {

    private static final float[][] SIZES = { { 1920, 1080, 1.5f }, { 2560, 1440, 1.5f } };

    private void check(boolean modern, Path dir) {
        check(modern, false, dir);
    }

    /** a fixture a week on against another club of the save: the sheet's next opponent */
    private static Club nextOpponent(SaveGame game) {
        Club club = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(club.getId()) && c.getPlayers() != null
                    && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        assertNotNull(other, "another club with men");
        Match m = new Match();
        m.setHomeClubId(club.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(game.getGameDate().plusDays(7));
        List<Match> scheduled = club.getScheduledMatches() == null ? new ArrayList<>()
                : new ArrayList<>(club.getScheduledMatches());
        scheduled.add(m);
        club.setScheduledMatches(scheduled);
        return other;
    }

    private void check(boolean modern, boolean opponent, Path dir) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        for (float[] size : SIZES) {
            SaveGame game = NewGameFixture.newGame(application);
            TeamSheets.standing(game.getCurrentClub());
            if (modern) {
                game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
            }
            Club them = opponent ? nextOpponent(game) : null;
            Stage stage = stage();
            try {
                TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                sheet.setFilesDir(dir.toFile());
                sheet.show(game, game.getCurrentClub(), null);
                place(stage, size, com.rndmodgames.futtoboru.ui.UiScroll.vertical(sheet)); // as MainMenuManager hosts it
                int season = modern ? 1965 : 1888;
                String country = game.getCurrentClub().getCountry() == null ? null
                        : game.getCurrentClub().getCountry().getDataId();
                List<String> missing = new ArrayList<>();
                List<String> extra = new ArrayList<>(List.of(TacticBoardPanel.NAME, TacticBoardPanel.INSPECT_PLACE,
                        TacticGaugesBar.NAME, TacticSheetScreenTable.LIBRARY, TacticSheetScreenTable.LEDGER));
                if (modern) {
                    extra.addAll(List.of(SetPieceTakersPanel.PENALTY, PlayLikePanel.PICK,
                            SlotRolePanel.PICK, TacticBoardPanel.INSPECT_ROLE));
                }
                if (them != null) {
                    extra.addAll(List.of(SetPieceTakersPanel.MARKER, SetPieceTakersPanel.TARGET));
                    VisSelectBox<?> target = sheet.findActor(SetPieceTakersPanel.TARGET);
                    assertNotNull(target, where("their man's box", size));
                    // "nobody" first, then every man of the next opponent
                    assertTrue(target.getItems().size == them.getPlayers().size() + 1,
                            where("their man's box lists " + them.getName() + "'s men: " + target.getItems().size,
                                    size));
                    VisSelectBox<?> marker = sheet.findActor(SetPieceTakersPanel.MARKER);
                    assertNotNull(marker, where("our marker's box", size));
                    assertTrue(marker.getItems().size > 1, where("our marker's box lists our men", size));
                    for (String n : List.of(SetPieceTakersPanel.MARKER, SetPieceTakersPanel.TARGET)) {
                        float[] b = bounds(sheet.findActor(n));
                        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS,
                                where(n + " off the stage " + java.util.Arrays.toString(b), size));
                    }
                }
                for (String n : extra) {
                    Actor a = sheet.findActor(n);
                    assertTrue(a != null && a.isVisible(), where(n + " missing", size));
                }
                for (Setting s : catalogue.settings()) {
                    if (!TacticWords.shown(s, season, false, false)) {
                        continue;
                    }
                    List<String> names = new ArrayList<>();
                    if (modern) {
                        long listed = s.steps().stream().filter(st -> !st.needsEngine()
                                && TacticWords.shown(st, true, country, false, false)).count();
                        if (listed < 2) {
                            continue;
                        }
                        names.add(ModernInstructionsPanel.PICK + s.id());
                        names.add(ModernInstructionsPanel.WHY + s.id());
                        names.add(ModernInstructionsPanel.EFFECT + s.id());
                    } else {
                        names.add(TacticSheetScreenTable.STEP + s.id() + "-" + s.defaultId());
                    }
                    for (String n : names) {
                        Actor a = sheet.findActor(n);
                        if (a == null || !a.isVisible()) {
                            missing.add(n);
                        } else {
                            // the screen screen scrolls vertically (as the game hosts it): sideways every control is on the stage
                            float[] b = bounds(a);
                            assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where(n + " off the stage " + java.util.Arrays.toString(b) + " of " + stage.getWidth() + "x" + stage.getHeight(), size));
                        }
                    }
                }
                assertTrue(missing.isEmpty(), where((modern ? "1965" : "1888") + " controls missing " + missing, size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void every1888SettingHasItsNotchedStep(@TempDir Path dir) {
        check(false, dir);
    }

    @Test
    void every1965SettingHasDropDownWhyAndEffect(@TempDir Path dir) {
        check(true, dir);
    }

    @Test
    void theNamedManMarkerRowsShowWithAKnownNextOpponent(@TempDir Path dir) {
        check(true, true, dir);
    }
}
