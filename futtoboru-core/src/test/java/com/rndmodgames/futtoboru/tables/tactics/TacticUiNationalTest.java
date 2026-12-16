package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.NationalStandIn;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticFiles;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable;

/**
 * TACUI-01: the national side's tactic sheet (on its {@link NationalStandIn}) carries the same controls the club sheet
 * does (TacticUiAudit2Test): era settings with why lines and stars, no 1958+ steps in 1888, the half-time orders, the
 * set-piece takers, roles, "Play like"; a tactic file with board offsets imports onto it; and it opens on the side's
 * dated identity (FIX-NATREV-A).
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class TacticUiNationalTest extends ScreenHarness {

    private static final float[] FULL_HD = { 1920, 1080, 1.5f };

    @AfterAll
    static void restore() {
        Career1965.finish();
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

    /** the stand-in of {@code country} for a friendly on {@code day}, with the tactic the national desk opens on */
    private static Club standIn(SaveGame game, String country, String opponent, LocalDate day) {
        game.setGameDate(day.atTime(8, 0));
        CallUps.Fixture f = new CallUps.Fixture("tacui01-" + country, day, country, opponent, null, "friendly");
        NationalMatchDay.Sides sides = NationalMatchDay.sides(game, f);
        assertNotNull(sides, country + " can field a side on " + day);
        Tactic start = NationalMatchScreenTable.startTactic(null, country, day);
        Club side = NationalStandIn.of(country, null, CallUps.countryName(country), sides.home(), start, null,
                day.atTime(15, 0));
        TacticLibrary.ensure(side, game.getGameDate());
        return side;
    }

    private static TacticSheetScreenTable open(Stage stage, SaveGame game, Club side, Path dir) {
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, side, null);
        place(stage, FULL_HD, sheet);
        return sheet;
    }

    private void modernSheet(SaveGame game, String country, String opponent, LocalDate day, Path dir) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        Club side = standIn(game, country, opponent, day);
        int season = TacticContext.seasonOf(game.getGameDate());
        Stage stage = stage();
        try {
            TacticSheetScreenTable sheet = open(stage, game, side, dir);
            List<String> missing = new ArrayList<>();
            for (Setting s : catalogue.settings()) {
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
            assertTrue(missing.isEmpty(), country + " " + day + ": no control for " + missing);
            for (String id : new String[] { "cornerDefence", "freeKicks", "throwIns", "interchange", "fullBacks" }) {
                assertTrue(on(sheet, ModernInstructionsPanel.PICK + id), country + ": " + id);
            }
            List<String> offered = new ArrayList<>();
            TacticSteps.offered(catalogue, season, country, false).forEach(o -> offered.add(o.setting().id()));
            assertTrue(offered.contains("cornerDefence") && offered.contains("freeKicks"),
                    country + ": the half-time orders list the set-piece settings " + offered);
            for (String name : new String[] { SetPieceTakersPanel.NAME, SetPieceTakersPanel.CORNER,
                    SlotRolePanel.NAME, SlotRolePanel.PICK, PlayLikePanel.NAME, PlayLikePanel.WHY }) {
                assertTrue(on(sheet, name), country + ": " + name);
            }
            // a side with a dated famous identity offers it (England); one without says so (no row yet, not a blank)
            boolean offers = on(sheet, PlayLikePanel.PICK);
            assertEquals(offers, on(sheet, PlayLikePanel.APPLY), country + ": Play like picks and applies together");
            assertEquals("england".equals(country), offers, country + ": Play like offers its national identities");
            importCarriesOffsets(sheet, side, catalogue, season, day, dir);
        } finally {
            stage.dispose();
        }
    }

    /** a {@code *.tactic.json} with board offsets imports onto the national sheet and keeps them */
    private static void importCarriesOffsets(TacticSheetScreenTable sheet, Club side, TacticCatalogue catalogue,
            int season, LocalDate day, Path dir) {
        Tactic t = new Tactic(null, "Dragged", null, day.atTime(8, 0));
        t.setOffset(3, 0.04, -0.10);
        t.setOffset(9, -0.2, 0.15);
        File f = dir.resolve("dragged" + TacticFiles.EXTENSION).toFile();
        try {
            Files.writeString(f.toPath(), TacticFiles.toJson(t, "Dragged", catalogue));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        String before = sheet.selectedId();
        sheet.importFrom(f);
        assertTrue(sheet.status() != null && !sheet.status().isEmpty(), "the import says what it did");
        assertFalse(before.equals(sheet.selectedId()), "the import is the tactic on the sheet: " + sheet.status());
        Tactic kept = TacticLibrary.find(side, sheet.selectedId());
        assertNotNull(kept);
        assertEquals(t.getOffsets(), kept.getOffsets(), "the board's discs came onto the national sheet");
    }

    @Test
    void englandOf1965OpensOnItsDatedIdentityWithEveryControl(@TempDir Path dir) {
        Career1965 run = Career1965.start();
        // 1966: the NAT-IDENT row of England (Ramsey's narrow, wingless side) is in force
        LocalDate day = LocalDate.of(1966, 3, 2);
        Tactic identity = NationalMatchScreenTable.startTactic(null, "england", day);
        assertNotNull(identity, "England has a dated identity in 1966");
        modernSheet(run.game, "england", "scotland", day, dir);
        Club side = standIn(run.game, "england", "scotland", day);
        assertEquals(identity.getName(), TacticLibrary.active(side).getName(), "the sheet opens on the identity");
        assertEquals(identity.getShape(), TacticLibrary.active(side).getShape(), "in the identity's shape");
    }

    @Test
    void argentinaOf1965HasTheSameControlsOnAnotherCountryEra(@TempDir Path dir) {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        modernSheet(run.game, "argentina", "uruguay", LocalDate.of(1966, 3, 2), dir);
    }

    @Test
    void the1888SideShowsNothingFromTheModernBook(@TempDir Path dir) {
        DatabaseLoader.chooseStartSeason(null);
        SaveGame game = NewGameFixture.newGame(application);
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        LocalDate day = LocalDate.of(1889, 3, 2);
        Club side = standIn(game, "england", "scotland", day);
        Stage stage = stage();
        try {
            TacticSheetScreenTable sheet = open(stage, game, side, dir);
            List<String> leaked = new ArrayList<>();
            for (Setting s : catalogue.settings()) {
                if (on(sheet, ModernInstructionsPanel.PICK + s.id())) {
                    leaked.add(ModernInstructionsPanel.PICK + s.id());
                }
                for (TacticCatalogue.Step st : s.steps()) {
                    Integer from = st.fromSeason(null);
                    if (((s.fromSeason() != null && s.fromSeason() >= TacticWords.modernFrom())
                            || (from != null && from >= TacticWords.modernFrom()))
                            && on(sheet, TacticSheetScreenTable.STEP + s.id() + "-" + st.id())) {
                        leaked.add(s.id() + "-" + st.id());
                    }
                }
            }
            assertTrue(leaked.isEmpty(), "1888 national sheet shows modern items: " + leaked);
            assertTrue(on(sheet, TacticSheetScreenTable.STEP + "shape-wm"), "the 1888 book's WM... shape step is there");
            assertFalse(on(sheet, PlayLikePanel.NAME), "no Play like in 1888");
            assertFalse(on(sheet, SetPieceTakersPanel.NAME), "no named takers in 1888");
            for (var o : TacticSteps.offered(catalogue, TacticContext.seasonOf(game.getGameDate()), "england", false)) {
                assertTrue(o.setting().fromSeason() == null || o.setting().fromSeason() < TacticWords.modernFrom(),
                        "1888 orders: " + o.setting().id());
            }
            importCarriesOffsets(sheet, side, catalogue, 1888, day, dir);
        } finally {
            stage.dispose();
        }
    }
}
