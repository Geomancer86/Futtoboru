package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.club.ClubDetailScreenTable;
import com.rndmodgames.futtoboru.tables.finances.FinancesScreenTable;

/**
 * HON-a + POL-24, headless at 1280x720 and 2560x1440 (UI scale 1 and 2) in a 1888 career: the ground card of a club
 * whose rent and capacity the data calls estimates, and the Finances screen, carry the quiet "estimated" marks with
 * "Show estimate marks" on, none with it off; every mark lies inside the stage.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class EstimateMarksLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };

    private static List<Actor> marks(Actor root) {
        List<Actor> found = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (RecordMarks.ESTIMATED_NAME.equals(a.getName())) {
                found.add(a);
            }
        }
        return found;
    }

    private static Club clubAt(SaveGame game, String groundDataId) {
        for (Club c : game.getAllClubs()) {
            if (c.getStadium() != null && groundDataId.equals(c.getStadium().getDataId())) {
                return c;
            }
        }
        return null;
    }

    @Test
    void theGroundCardMarksItsEstimatedFiguresOnlyWithTheSwitchOn() {
        SaveGame game = NewGameFixture.newGame(application);
        Club villa = clubAt(game, "wellington-road");
        assertNotNull(villa, "a club at Wellington Road in the 1888 data");
        boolean before = GameOptions.recordMarks();
        try {
            for (boolean on : new boolean[] { true, false }) {
                GameOptions.setRecordMarks(on);
                for (float[] size : PAGE_SIZES) {
                    Stage stage = stage();
                    try {
                        ClubDetailScreenTable page = new ClubDetailScreenTable(application);
                        page.updateDynamicComponents(villa);
                        place(stage, size, page);
                        String where = where("ground card marks=" + on, size);
                        List<Actor> found = marks(page);
                        if (on) {
                            assertTrue(found.size() >= 2, where + ": capacity and rent are marked, saw " + found.size());
                            for (Actor mark : found) {
                                assertTrue(bounds(mark)[2] <= stage.getWidth() + EPS, where + ": past the stage");
                            }
                        } else {
                            assertTrue(found.isEmpty(), where + ": no marks");
                        }
                        assertFalse(text(page).contains("record_estimated"), where + ": no raw key");
                    } finally {
                        stage.dispose();
                    }
                }
            }
        } finally {
            GameOptions.setRecordMarks(before);
        }
    }

    /** SEEN-M1: at 1920x1080 the Finances marks (guarantees, board wages) and a band-made man's stars mark stay on the stage */
    @Test
    void theSeenM1MarksFitAt1920x1080AndGoWithTheSwitch() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.Player man = mine.getPlayers().get(0);
        man.setRatingBasis(com.rndmodgames.futtoboru.data.RatingBasis.band(0.4));
        float[] size = { 1920, 1080, 1 };
        boolean before = GameOptions.recordMarks();
        try {
            for (boolean on : new boolean[] { true, false }) {
                GameOptions.setRecordMarks(on);
                Stage stage = stage();
                try {
                    FinancesScreenTable finances = new FinancesScreenTable(application);
                    finances.updateDynamicComponents();
                    place(stage, size, finances);
                    String where = where("finances M1 marks=" + on, size);
                    for (Actor mark : marks(finances)) {
                        assertTrue(on, where + ": no marks with the switch off");
                        assertTrue(bounds(mark)[2] <= stage.getWidth() + EPS, where + ": past the stage");
                    }
                    assertFalse(text(finances).contains("record_estimated"), where + ": no raw key");
                } finally {
                    stage.dispose();
                }
                stage = stage();
                try {
                    com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable page =
                            new com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable(application);
                    page.updateDynamicComponents(man);
                    place(stage, size, page);
                    String where = where("player page band stars marks=" + on, size);
                    assertEquals(on ? 1 : 0, marks(page).size(), where);
                    for (Actor mark : marks(page)) {
                        assertTrue(bounds(mark)[2] <= stage.getWidth() + EPS, where + ": past the stage");
                    }
                    assertTrue(text(page).contains(com.rndmodgames.localization.LanguageModLoader.getValue("rat_basis_band")),
                            where);
                } finally {
                    stage.dispose();
                }
            }
        } finally {
            GameOptions.setRecordMarks(before);
        }
    }

    /** SEEN-M1: the note the offer and counter-reply letters carry follows the economy's confidence and the switch */
    @Test
    void theGuaranteeNoteFollowsTheEconomyAndTheSwitch() {
        SaveGame game = NewGameFixture.newGame(application);
        Club visitor = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.Match match = new com.rndmodgames.futtoboru.data.Match();
        match.setMatchDateTime(game.getGameDate().plusDays(14));
        boolean estimated = com.rndmodgames.futtoboru.engine.finances.FinanceEstimates.friendlyGuarantee(game, visitor,
                match.getMatchDateTime().toLocalDate());
        String note = " " + com.rndmodgames.localization.LanguageModLoader.getValue("fixture_offer_guarantee_estimated");
        boolean before = GameOptions.recordMarks();
        try {
            GameOptions.setRecordMarks(true);
            assertEquals(estimated ? note : "",
                    com.rndmodgames.futtoboru.engine.temporal.FixtureOffers.guaranteeNote(game, match, visitor));
            GameOptions.setRecordMarks(false);
            assertEquals("", com.rndmodgames.futtoboru.engine.temporal.FixtureOffers.guaranteeNote(game, match, visitor));
        } finally {
            GameOptions.setRecordMarks(before);
        }
    }

    @Test
    void theFinancesScreenMarksItsPlaceholderLinesOnlyWithTheSwitchOn() {
        NewGameFixture.newGame(application);
        boolean before = GameOptions.recordMarks();
        try {
            for (boolean on : new boolean[] { true, false }) {
                GameOptions.setRecordMarks(on);
                for (float[] size : PAGE_SIZES) {
                    Stage stage = stage();
                    try {
                        FinancesScreenTable screen = new FinancesScreenTable(application);
                        screen.updateDynamicComponents();
                        place(stage, size, screen);
                        String where = where("finances marks=" + on, size);
                        List<Actor> found = marks(screen);
                        if (on) {
                            assertTrue(found.size() >= 5, where + ": running costs, wages and gates marked, saw "
                                    + found.size());
                            for (Actor mark : found) {
                                assertTrue(bounds(mark)[2] <= stage.getWidth() + EPS, where + ": past the stage");
                            }
                        } else {
                            assertTrue(found.isEmpty(), where + ": no marks");
                        }
                        assertNull(screen.findActor("record-mark-not-confirmed"), where);
                    } finally {
                        stage.dispose();
                    }
                }
            }
        } finally {
            GameOptions.setRecordMarks(before);
        }
    }
}
