package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.era.RulesOfGame.How;
import com.rndmodgames.futtoboru.engine.era.RulesOfGame.Row;
import com.rndmodgames.futtoboru.engine.era.RulesOfGame.State;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/** W-12: the "Rules of the game: when and how" rows in Historical, Living History (a vote, pressure) and Sandbox. */
class RulesOfGameTests {

    private static final String PENALTY = "ifab-1891-penalty-kick";
    private static final String KEEPER = "ifab-1892-keeper-charge";

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();

    private static SaveGame game(WorldMode mode, LocalDate today) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(today.atTime(4, 0));
        WorldOptions.recordWorldMode(g, mode);
        Meetings.ensureSeeded(g, ERA, DATA);
        return g;
    }

    private static Row row(List<Row> rows, String id) {
        return rows.stream().filter(r -> r.eventId().equals(id)).findFirst().orElse(null);
    }

    @Test
    void historicalShowsEveryRuleOnItsHistoricalDateAndHidesTheUnannounced() {
        SaveGame g = game(WorldMode.HISTORICAL, LocalDate.of(1892, 1, 10));
        List<Row> rows = RulesOfGame.of(g, ERA, DATA);
        Row penalty = row(rows, PENALTY);
        assertNotNull(penalty, "in force by 1892");
        assertEquals(State.FORCE, penalty.state());
        assertEquals(How.HISTORICAL, penalty.how());
        assertTrue(penalty.howText().contains("historical date"), penalty.howText());
        assertTrue(rows.stream().allMatch(r -> r.how() == How.HISTORICAL || r.how() == How.TECHNOLOGY),
                rows.toString());
        assertTrue(rows.stream().noneMatch(r -> r.state() == State.PENDING || r.vote() != null));
        assertNull(row(RulesOfGame.of(game(WorldMode.HISTORICAL, LocalDate.of(1888, 5, 1)), ERA, DATA), KEEPER),
                "a rule not yet announced stays out of the book");
    }

    @Test
    void aVotedRuleShowsItsHowAndTheVoteWithTheBody() {
        SaveGame g = game(WorldMode.LIVING_HISTORY, LocalDate.of(1890, 1, 10));
        g.getPressureLedger().put(PressureLedger.SCORING, "90,90,90,90,90,90");
        Meetings.meet(g, DATA.body("ifab"), DATA.body("ifab").meeting(1889), RandomSource.seeded(1888),
                DATA.constants(), ERA);
        Row r = row(RulesOfGame.of(g, ERA, DATA), PENALTY);
        assertNotNull(r);
        assertEquals(How.VOTE, r.how());
        assertEquals(State.FORCE, r.state());
        assertNotNull(r.vote());
        assertEquals("ifab", r.vote().bodyId());
        assertEquals(LocalDate.of(1889, 6, 2), r.vote().meeting());
        assertTrue(r.vote().forWeight() > r.vote().against(), r.vote().toString());
        String how = r.howText();
        assertTrue(how.contains(r.vote().bodyName()) && how.contains(" for, ") && how.contains(" against"), how);
    }

    @Test
    void aPendingLivingLawShowsPressureInWords() {
        SaveGame g = game(WorldMode.LIVING_HISTORY, LocalDate.of(1889, 1, 10));
        g.getPressureLedger().put(PressureLedger.INJURIES, "70,70");
        Row r = row(RulesOfGame.of(g, ERA, DATA), KEEPER);
        assertNotNull(r);
        assertEquals(State.PENDING, r.state());
        assertEquals(How.NONE, r.how());
        assertNotNull(r.pressure());
        assertTrue(r.pressureText().startsWith("Pressure toward it: Injuries, "), r.pressureText());
        assertFalse(r.formed());
        g.getPressureLedger().put(PressureLedger.INJURIES, "90,90,90,90,90,90");
        Row formed = row(RulesOfGame.of(g, ERA, DATA), KEEPER);
        assertTrue(formed.formed());
        assertTrue(formed.pressureText().contains("forming"), formed.pressureText());
    }

    @Test
    void aSandboxPickShowsAsYourPickAndANeverAsNotAdopted() {
        SaveGame g = game(WorldMode.SANDBOX, LocalDate.of(1889, 1, 10));
        SandboxRules.Picks picks = new SandboxRules.Picks()
                .put(PENALTY, SandboxRules.Pick.on(LocalDate.of(1889, 9, 1)))
                .put(KEEPER, SandboxRules.Pick.of(SandboxRules.Mode.NEVER));
        SandboxRules.seed(g, picks);
        List<Row> rows = RulesOfGame.of(g, ERA, DATA);
        Row penalty = row(rows, PENALTY);
        assertEquals(How.SANDBOX, penalty.how());
        assertEquals(State.EXPECTED, penalty.state());
        assertEquals(LocalDate.of(1889, 9, 1), penalty.date());
        assertTrue(penalty.howText().contains("Sandbox"), penalty.howText());
        assertEquals(State.NEVER, row(rows, KEEPER).state());
    }
}
