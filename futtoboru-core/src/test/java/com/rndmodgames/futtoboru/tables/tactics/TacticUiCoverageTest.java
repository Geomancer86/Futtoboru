package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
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
 * scroll pane lies on the stage.
 */
class TacticUiCoverageTest extends ScreenHarness {

    private static final float[][] SIZES = { { 1920, 1080, 1.5f }, { 2560, 1440, 1.5f } };

    private void check(boolean modern, Path dir) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        for (float[] size : SIZES) {
            SaveGame game = NewGameFixture.newGame(application);
            TeamSheets.standing(game.getCurrentClub());
            if (modern) {
                game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
            }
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
}
