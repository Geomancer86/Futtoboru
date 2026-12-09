package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.AutoAdvanceStop;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.engine.internationals.NationalSelection;
import com.rndmodgames.futtoboru.engine.internationals.NationalSideState;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable;

/**
 * NAT-19, headless at 1280x720 and 2560x1440 on the 1888-89 save: a Scotland manager's first sourced international.
 * The day before it Continue stops on an unnamed XI (once), on the day it stops on the match, the national screen
 * shows the paper's word, the squad and tactic cards and Play, and after the whistle the result and the report and the
 * way back to the national desk, where Continue goes on.
 */
@Tag("slow")
class NationalMatchLayoutTest extends SaveScreenHarness {

    private static final int[][] SIZES_NAT = { { 1280, 720 }, { 2560, 1440 } };

    /** the first sourced international of Scotland, its men called up (both sides), the player its manager */
    private CallUps.Fixture ready() {
        CallUps.Fixture f = null;
        for (CallUps.Fixture c : CallUps.current()) {
            if (c.id() != null && ("scotland".equals(c.home()) || "scotland".equals(c.away()))) {
                f = c;
                break;
            }
        }
        assertNotNull(f, "Scotland has a sourced international");
        LocalDate day = f.date();
        game.setGameDate(day.atTime(9, 0));
        for (String country : List.of(f.home(), f.away())) {
            int n = 0;
            for (Club club : ContractManager.uniqueClubs(game)) {
                for (Player p : club.getPlayers()) {
                    if (n < 14 && country.equals(NationalSelection.nationality(p))) {
                        p.setCallUp(day.atStartOfDay(), f.id());
                        n++;
                    }
                }
            }
            assertTrue(n >= 11, country + " can field a side");
        }
        NationalJob.appoint(game, "scotland", day.minusDays(30), true, null);
        return f;
    }

    @Test
    void theMatchDayStopsTheRunAndIsPlayedAndEndsOnTheDesk() {
        CallUps.Fixture f = ready();
        for (int[] size : SIZES_NAT) {
            String at = " at " + size[0] + "x" + size[1];
            game.getNationalRecord().removeIf(e -> e.fixtureId().equals(f.id()));
            NationalSideState state = NationalSideState.of(game, "scotland");
            state.xi().clear();
            state.stopped().clear();
            state.setTactic(null);

            game.setGameDate(f.date().minusDays(1).atTime(9, 0));
            openScreen(size[0], size[1]);
            AutoAdvanceStop eve = engine().autoAdvanceStopReason(engine().attentionSnapshot());
            assertNotNull(eve, "the unnamed XI stops the run" + at);
            assertEquals(AutoAdvanceStop.Kind.NATIONAL_SHEET, eve.kind(), at);
            assertTrue(engine().autoAdvanceStopReason(engine().attentionSnapshot()) == null
                    || engine().autoAdvanceStopReason(engine().attentionSnapshot()).kind() != AutoAdvanceStop.Kind.NATIONAL_SHEET,
                    "once, not again" + at);

            game.setGameDate(f.date().atTime(9, 0));
            assertEquals(FuttoboruGameEngine.NATIONAL_MATCH_ACTION, engine().getNextGameAction(),
                    "the day stops on the match" + at);
            assertEquals(AutoAdvanceStop.Kind.NATIONAL_MATCH,
                    engine().autoAdvanceStopReason(engine().attentionSnapshot()).kind(), at);
            screen.menuManager.openNationalMatch();
            frame();
            assertEquals(GameScreenId.NATIONAL_MATCH, current(), at);
            for (String piece : new String[] { NationalMatchScreenTable.TITLE_NAME, NationalMatchScreenTable.PRESS_NAME,
                    NationalMatchScreenTable.SHEET_NAME, NationalMatchScreenTable.SHEET_BUTTON_NAME,
                    NationalMatchScreenTable.TACTICS_BUTTON_NAME, NationalMatchScreenTable.PLAY_NAME }) {
                assertNotNull(find(piece), piece + at);
            }
            assertEquals(engine().canWatchNational(), find(NationalMatchScreenTable.WATCH_NAME) != null,
                    "Watch is offered when the ECS world can show it" + at);
            if (engine().canWatchNational()) {
                FuttoboruGameEngine.WatchSession session = engine().startNationalWatch();
                assertNotNull(session, "the international is readied for the watch screen" + at);
                assertTrue(session.isNational(), at);
                assertTrue(game.getNationalRecord().isEmpty(), "nothing is recorded before the whistle" + at);
            }
            assertSound("national match day" + at);

            // the sheet goes to the pool and back to the match
            pressAndFrame(find(NationalMatchScreenTable.SHEET_BUTTON_NAME));
            assertEquals(GameScreenId.NATIONAL_POOL, current(), at);
            pressAndFrame(find(com.rndmodgames.futtoboru.tables.national.NationalPoolScreenTable.BACK_NAME));
            assertEquals(GameScreenId.NATIONAL_MATCH, current(), "the pool returns to the match" + at);

            // the tactics open on the national side's own sheet and settle on its state
            pressAndFrame(find(NationalMatchScreenTable.TACTICS_BUTTON_NAME));
            assertEquals(GameScreenId.TACTICS, current(), at);
            screen.menuManager.openNationalMatch();
            frame();
            assertNotNull(NationalSideState.peek(game, "scotland").tactic(), "the side's tactic is kept" + at);

            pressAndFrame(find(NationalMatchScreenTable.PLAY_NAME));
            List<NationalRecord.Entry> played = new ArrayList<>(game.getNationalRecord());
            assertTrue(played.stream().anyMatch(e -> e.fixtureId().equals(f.id())), "recorded" + at);
            assertNotNull(find(NationalMatchScreenTable.RESULT_NAME), "the result" + at);
            assertNotNull(find(NationalMatchScreenTable.REPORT_NAME), "the paper's report" + at);
            assertEquals(FuttoboruGameEngine.CONTINUE_GAME_ACTION, engine().getNextGameAction(),
                    "Continue goes on after the match" + at);
            assertSound("national result" + at);

            pressAndFrame(find(NationalMatchScreenTable.DESK_NAME));
            assertEquals(GameScreenId.NATIONAL_DESK, current(), "back on the desk" + at);
        }
    }

    @Test
    void withoutAMatchTheScreenSaysSo() {
        game.setGameDate(LocalDate.of(1889, 3, 4).atTime(9, 0));
        NationalJob.appoint(game, "scotland", LocalDate.of(1889, 2, 1), true, null);
        openScreen(1280, 720);
        screen.menuManager.openNationalMatch();
        frame();
        assertNotNull(find(NationalMatchScreenTable.NONE_NAME));
    }
}
