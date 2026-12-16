package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** POST-MATCH-GATE: the assistant's crowd note against the forecast, and the shown gate is the recorded one. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
public class GateNoteTests extends BaseTest {

    private static Map<String, Double> neutral() {
        Map<String, Double> f = new LinkedHashMap<>();
        for (String id : new String[] { GateNote.DERBY, GateNote.GROUND, GateNote.PRICE, GateNote.FORM, GateNote.RIVAL,
                GateNote.STATURE }) {
            f.put(id, 1.0);
        }
        return f;
    }

    @Test
    void theNoteNamesEveryReasonThatLeanedStrongestFirst() {
        Map<String, Double> f = neutral();
        f.put(GateNote.DERBY, GatePrice.DERBY_CROWD);
        f.put(GateNote.PRICE, 1.1);
        f.put(GateNote.FORM, 1.001); // noise: not named
        GateNote.Note note = GateNote.judge(forecast(), new BigDecimal("60.00"), f);
        assertEquals(2, note.reasons().size());
        assertEquals(GateNote.DERBY, note.reasons().get(0));
        assertEquals(GateNote.PRICE, note.reasons().get(1));
        String words = GateNote.words(new Club(), note);
        assertTrue(words.contains(LanguageModLoader.getValue("pmg_more_derby")), words);
        assertTrue(words.contains(LanguageModLoader.getValue("pmg_more_price")), words);
    }

    private static ExpectedGate forecast() {
        return new ExpectedGate(new BigDecimal("30.00"), new BigDecimal("45.00"));
    }

    @Test
    void aDerbyCrowdAboveTheForecastReadsMoreThanExpectedBecauseOfTheDerby() {
        Map<String, Double> f = neutral();
        f.put(GateNote.DERBY, GatePrice.DERBY_CROWD);
        GateNote.Note note = GateNote.judge(forecast(), new BigDecimal("60.00"), f);
        assertEquals(GateNote.Verdict.MORE, note.verdict());
        assertEquals(new BigDecimal("15.00"), note.pounds());
        assertEquals(GateNote.DERBY, note.reason());
        String words = GateNote.words(new Club(), note);
        assertTrue(words.contains("More than expected"), words);
        assertTrue(words.contains("The derby drew them."), words);
    }

    @Test
    void aSmallCrowdBlamesTheGroundAndAnOrdinaryOneGivesNoReasonItDoesNotHave() {
        Map<String, Double> f = neutral();
        f.put(GateNote.GROUND, 0.7);
        GateNote.Note less = GateNote.judge(forecast(), new BigDecimal("20.00"), f);
        assertEquals(GateNote.Verdict.LESS, less.verdict());
        assertEquals(GateNote.GROUND, less.reason());
        GateNote.Note bare = GateNote.judge(forecast(), new BigDecimal("20.00"), neutral());
        assertNull(bare.reason(), "no factor leans: no reason is invented");
        assertEquals(GateNote.Verdict.ABOUT, GateNote.judge(forecast(), new BigDecimal("40.00"), neutral()).verdict());
        assertNull(GateNote.judge(null, BigDecimal.ONE, neutral()));
    }

    @Test
    void theShownGateIsTheRecordedGate() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = game.getCurrentClub();
        Match match = new Match();
        match.setId(987654L);
        match.setHomeClubId(home.getId());
        match.setMatchRevenue(new BigDecimal("52.00"));
        MatchIncome income = new MatchIncome();
        income.setMatchId(987654L);
        income.setClubId(home.getId());
        income.setTicketRevenue(new BigDecimal("48.50"));
        home.addMatchIncome(income);
        assertEquals(new BigDecimal("48.50"), GateNote.recordedBooks(home, match));
        assertEquals(BookMoney.text(home, income.getTicketRevenue()), GateNote.gateText(home, match));
        assertNotNull(GateNote.gateText(home, match));
    }
}
