package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticFiles;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * TAC-UI-AUDIT-2: every catalogue setting the era shows has its drop-down with a why line and effect stars on the
 * modern sheet (cornerDefence, freeKicks, throwIns, interchange included), the 1888 book shows none of the 1958+
 * items, and a tactic file carries the board's dragged discs.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class TacticUiAudit2Test extends ScreenHarness {

    private static final float[] FULL_HD = { 1920, 1080, 1.5f };

    private TacticSheetScreenTable open(Stage stage, SaveGame game, Path dir) {
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, game.getCurrentClub(), null);
        place(stage, FULL_HD, sheet);
        return sheet;
    }

    private static boolean shown(Actor a) {
        for (Actor p = a; p != null; p = p.getParent()) {
            if (!p.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static boolean on(TacticSheetScreenTable sheet, String name) {
        Actor a = sheet.findActor(name);
        return a != null && shown(a);
    }

    @Test
    void theModernSheetHasADropDownWithWhyAndStarsForEverySettingOfTheEra(@TempDir Path dir) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        for (LocalDate day : new LocalDate[] { LocalDate.of(1959, 9, 5), LocalDate.of(1965, 9, 4),
                LocalDate.of(1967, 9, 2) }) {
            SaveGame game = NewGameFixture.newGame(application);
            TeamSheets.standing(game.getCurrentClub());
            game.setGameDate(day.atTime(8, 0));
            int season = TacticContext.seasonOf(game.getGameDate());
            Stage stage = stage();
            try {
                TacticSheetScreenTable sheet = open(stage, game, dir);
                List<String> missing = new ArrayList<>();
                for (Setting s : catalogue.settings()) {
                    String country = game.getCurrentClub().getCountry() == null ? null
                            : game.getCurrentClub().getCountry().getDataId();
                    if (!TacticWords.shown(s, season, false, false)
                            || ModernInstructionsPanel.listed(s, null, country, false).size() < 2) {
                        continue;
                    }
                    for (String prefix : new String[] { ModernInstructionsPanel.PICK, ModernInstructionsPanel.WHY,
                            ModernInstructionsPanel.EFFECT }) {
                        if (!on(sheet, prefix + s.id())) {
                            missing.add(prefix + s.id());
                        }
                    }
                }
                assertTrue(missing.isEmpty(), day + ": no control for " + missing);
                assertTrue(on(sheet, SetPieceTakersPanel.NAME) && on(sheet, SetPieceTakersPanel.CORNER),
                        day + ": the named takers");
                List<String> offered = new ArrayList<>();
                com.rndmodgames.futtoboru.engine.tactics.TacticSteps.offered(catalogue, season, null, false)
                        .forEach(o -> offered.add(o.setting().id()));
                assertTrue(offered.contains("cornerDefence") && offered.contains("freeKicks"),
                        day + ": the half-time orders list the set-piece settings " + offered);
                for (String id : new String[] { "cornerDefence", "freeKicks", "throwIns", "interchange", "fullBacks" }) {
                    assertTrue(on(sheet, ModernInstructionsPanel.PICK + id), day + ": " + id);
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void the1888BookShowsNothingFromTheModernBook(@TempDir Path dir) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        Stage stage = stage();
        try {
            TacticSheetScreenTable sheet = open(stage, game, dir);
            List<String> leaked = new ArrayList<>();
            for (Setting s : catalogue.settings()) {
                if (on(sheet, ModernInstructionsPanel.PICK + s.id())) {
                    leaked.add(ModernInstructionsPanel.PICK + s.id());
                }
                if (s.fromSeason() != null && s.fromSeason() >= TacticWords.modernFrom()) {
                    for (TacticCatalogue.Step st : s.steps()) {
                        if (on(sheet, TacticSheetScreenTable.STEP + s.id() + "-" + st.id())) {
                            leaked.add(s.id() + "-" + st.id());
                        }
                    }
                }
                for (TacticCatalogue.Step st : s.steps()) {
                    Integer from = st.fromSeason(null);
                    if (from != null && from >= TacticWords.modernFrom()
                            && on(sheet, TacticSheetScreenTable.STEP + s.id() + "-" + st.id())) {
                        leaked.add(s.id() + "-" + st.id());
                    }
                }
            }
            assertTrue(leaked.isEmpty(), "1888 shows modern items: " + leaked);
        } finally {
            stage.dispose();
        }
    }

    @Test
    void the1888MatchOrdersListNoModernSetting() {
        for (var o : com.rndmodgames.futtoboru.engine.tactics.TacticSteps.offered(TacticCatalogue.loadDefault(), 1888,
                null, false)) {
            assertTrue(o.setting().fromSeason() == null || o.setting().fromSeason() < TacticWords.modernFrom(),
                    "1888 orders: " + o.setting().id());
        }
    }

    @Test
    void aTacticFileCarriesTheBoardsDraggedDiscs() {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        Tactic t = new Tactic(null, "Dragged", null, java.time.LocalDateTime.of(1965, 9, 4, 8, 0));
        t.setOffset(3, 0.04, -0.10);
        t.setOffset(9, -0.2, 0.15);
        TacticFiles.Imported in = TacticFiles.fromJson(TacticFiles.toJson(t, "Dragged", catalogue), catalogue, 1965,
                java.time.LocalDateTime.of(1965, 9, 4, 8, 0));
        assertTrue(!in.refused());
        assertEquals(t.getOffsets(), in.tactic().getOffsets(), "the file round-trips the board's discs");
        // an older file without offsets and a damaged entry still load
        String damaged = TacticFiles.toJson(t, "x", catalogue).replace("\"4,-10\"", "\"oops\"");
        assertTrue(!TacticFiles.fromJson(damaged, catalogue, 1965, java.time.LocalDateTime.of(1965, 9, 4, 8, 0))
                .refused());
    }
}
