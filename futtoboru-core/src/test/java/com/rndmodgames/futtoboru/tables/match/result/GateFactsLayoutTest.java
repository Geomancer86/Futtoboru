package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.GateNote;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POST-MATCH-GATE, headless at 960x540: a home match of the secretary's club shows the gate money and the assistant's
 * note inside the window; an away match shows the attendance only.
 */
@Tag("slow")
class GateFactsLayoutTest extends ScreenHarness {

    private static final float[] SMALL = { 960, 540, 1 };

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

    @BeforeEach
    void world() {
        GameOptions.reset();
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        home = world.club(0);
        away = world.club(1);
        home.setName("Preston North End");
        away.setName("Everton");
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        EngineTestWorld.score(match, 3, 2);
        match.setAttendance(4200);
        match.setMatchRevenue(new BigDecimal("80.00"));
        match.setExpectedGate(new ExpectedGate(new BigDecimal("30.00"), new BigDecimal("45.00")));
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
    }

    private void manage(Club club) {
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }

    private MatchResultScreenTable result(Stage stage) {
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.setSelectedMatch(match);
        screen.updateDynamicComponents();
        place(stage, SMALL, screen);
        return screen;
    }

    @Test
    void aHomeMatchShowsTheGateAndTheNoteInsideTheWindow() {
        manage(home);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = result(stage);
            Label money = screen.findActor(MatchResultScreenTable.GATE_NAME);
            Label note = screen.findActor(MatchResultScreenTable.GATE_NOTE_NAME);
            assertNotNull(money, "the gate money");
            assertNotNull(note, "the assistant's note");
            assertEquals(GateNote.gateText(home, match), money.getText().toString());
            assertTrue(note.getText().toString().contains("More than expected"), note.getText().toString());
            assertTrue(text(screen).contains(LanguageModLoader.getValue("pmg_gate_label")));
            assertFits(stage, screen, "960x540 home gate");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aHomeMatchShowsTheFillWithWordsAndStars() {
        manage(home);
        com.rndmodgames.futtoboru.data.Stadium ground = new com.rndmodgames.futtoboru.data.Stadium();
        ground.setCapacity(4400);
        home.setStadium(ground);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = result(stage);
            Label fill = screen.findActor(MatchResultScreenTable.GATE_FILL_NAME);
            assertNotNull(fill, "the fill line");
            assertTrue(fill.getText().toString().contains("A full house") && fill.getText().toString().contains("95%"),
                    fill.getText().toString());
            assertFalse(text(screen).contains(LanguageModLoader.getValue("pmg_gross_label"))); // FIX-TICKER-GATE: no deduction, one figure
            assertFits(stage, screen, "960x540 home fill");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void anAwayMatchShowsTheGateTakeAndNoAssistantNote() {
        manage(away);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = result(stage);
            assertNotNull(screen.findActor(MatchResultScreenTable.GATE_NAME));
            assertNull(screen.findActor(MatchResultScreenTable.GATE_NOTE_NAME));
            assertTrue(text(screen).contains(LanguageModLoader.getValue("match_attendance")));
            assertFits(stage, screen, "960x540 away");
        } finally {
            stage.dispose();
        }
    }
}
