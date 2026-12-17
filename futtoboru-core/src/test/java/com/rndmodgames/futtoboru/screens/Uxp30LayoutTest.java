package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalPool;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.engine.internationals.NationalSelection;
import com.rndmodgames.futtoboru.engine.internationals.NationalSideState;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.WorldCupScreenTable;
import com.rndmodgames.futtoboru.tables.national.NationalHistoryScreenTable;
import com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable;
import com.rndmodgames.futtoboru.tables.national.NationalPoolScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-30, headless: the World Cup screen (a headline card with where the followed side stands, the next tie and the one
 * button; sides and men as links), the national pool (the primary names the best free men, the cost to the clubs, men
 * and clubs as links, an empty state), the national history (the next opponent and the last meeting with it, the
 * primary opens that side's record) and the national match (the team sheet is the primary until a squad is named, the
 * result and the way back after) in the 1888 save, England 1965 and Argentina 1965 at 1920x1080, 2560x1440, 3840x2160
 * and 1280x720.
 */
@Tag("slow")
class Uxp30LayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private void use(String where, int width) {
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        StringBuilder gaps = new StringBuilder();
        int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
        if (width == 1920 || width == 3840) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use + "% gaps" + gaps);
        } else if (width == 2560) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use + "% gaps" + gaps);
        }
    }

    private void common(String where, int[] size) {
        assertFalse(text(stage().getRoot()).contains("uxp30_"), where + ": a raw key");
        assertFits(where);
        noErrors(where);
        use(where, size[0]);
    }

    private int links() {
        return visible(stage().getRoot(), EntityLink.class).size();
    }

    // ------------------------------------------------------------------------------------------ World cup

    private void worldCupPass(String who, String country) {
        game.setGameDate(LocalDate.of(1966, 7, 1).atTime(9, 0));
        for (int[] size : WINDOWS) {
            String where = who + " world cup " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.WORLD_CUP);
            assertNotNull(find(WorldCupScreenTable.HEAD_NAME), where + ": the headline");
            assertNotNull(find(WorldCupScreenTable.PRIMARY_NAME), where + ": the primary");
            assertNotNull(find(WorldCupScreenTable.WHY_NAME), where + ": the why line");
            assertNotNull(find(WorldCupScreenTable.NEXT_NAME), where + ": the next tie");
            assertTrue(links() >= 6, where + ": the sides are links: " + links());
            common(where, size);
            if (size[0] == 1920) {
                pressAndFrame(find(WorldCupScreenTable.PRIMARY_NAME));
                assertEquals(GameScreenId.NATIONAL_DESK, current(), where);
            }
        }
        // with a post the why line speaks of the desk's squad
        NationalJob.appoint(game, country, LocalDate.of(1966, 6, 1), true, null);
        openScreen(1920, 1080);
        open(GameScreenId.WORLD_CUP);
        assertTrue(text(find(WorldCupScreenTable.WHY_NAME)).startsWith(
                LanguageModLoader.getValue("uxp30_wc_why_post").substring(0, 20)), who + ": the post's why line");
        NationalJob.relinquish(game);
    }

    // ------------------------------------------------------------------------------------------ pool

    private void poolPass(String who, String country, LocalDate day) {
        game.setGameDate(day.atTime(9, 0));
        NationalJob.appoint(game, country, day.minusDays(30), true, null);
        for (int[] size : WINDOWS) {
            String where = who + " pool " + size[0] + "x" + size[1];
            NationalSideState state = NationalSideState.of(game, country);
            state.squad().clear();
            state.xi().clear();
            state.watch().clear();
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.NATIONAL_POOL);
            assertNotNull(find(NationalPoolScreenTable.PRIMARY_NAME), where + ": the primary");
            assertNotNull(find(NationalPoolScreenTable.COST_NAME), where + ": the cost line");
            assertTrue(links() >= 6, where + ": men and clubs are links: " + links());
            common(where, size);
            if (size[0] == 1920) {
                int need = NationalPool.squadSize(country, null, day);
                pressAndFrame(find(NationalPoolScreenTable.PRIMARY_NAME));
                assertEquals(Math.min(need, NationalPool.pool(game, country, day, NationalPool.Filter.NONE).size()),
                        NationalSideState.peek(game, country).squad().size(), where + ": the best men are named");
                assertNotNull(find(NationalPoolScreenTable.PRIMARY_NAME), where + ": then the primary goes back");
                assertEquals(null, find(NationalPoolScreenTable.BACK_NAME), where);
            }
        }
        // a filter that leaves nobody gives the empty state with a way out
        openScreen(1920, 1080);
        open(GameScreenId.NATIONAL_POOL);
        pressAndFrame(find(NationalPoolScreenTable.FILTER_WATCH));
        assertNotNull(find(EmptyState.NAME), who + ": the empty state");
        pressAndFrame(find(EmptyState.ACTION_NAME));
        assertEquals(null, find(EmptyState.NAME), who + ": filters cleared");
        NationalJob.relinquish(game);
    }

    // ------------------------------------------------------------------------------------------ history

    private void historyPass(String who, String country, LocalDate from) {
        CallUps.Fixture next = null;
        for (CallUps.Fixture f : CallUps.current()) {
            if ((country.equals(f.home()) || country.equals(f.away())) && !f.date().isBefore(from)
                    && (next == null || f.date().isBefore(next.date()))) {
                next = f;
            }
        }
        if (next == null) { // 1965: the sourced fixtures are tournaments, so the friendly the secretary arranged is the next
            next = arranged(country, from.plusDays(20));
        }
        String opponent = country.equals(next.home()) ? next.away() : next.home();
        LocalDate day = next.date().minusDays(10);
        game.setGameDate(day.atTime(9, 0));
        game.getNationalRecord().add(new NationalRecord.Entry("uxp30-past", day.minusDays(100).toString(), "", "", country,
                opponent, 2, 1, List.of("Smith"), List.of("Jones"), List.of(20), List.of(70), "instant"));
        for (int[] size : WINDOWS) {
            String where = who + " history " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedNationalSide(country);
            open(GameScreenId.NATIONAL_HISTORY);
            assertNotNull(find(NationalHistoryScreenTable.NEXT_NAME), where + ": the next opponent");
            assertTrue(text(find(NationalHistoryScreenTable.MEETING_NAME)).contains("2-1"), where + ": the last meeting: "
                    + text(find(NationalHistoryScreenTable.MEETING_NAME)));
            assertNotNull(find(NationalHistoryScreenTable.PRIMARY_NAME), where + ": the primary");
            assertTrue(links() >= 3, where + ": sides are links");
            common(where, size);
        }
        openScreen(1920, 1080);
        screen.menuManager.setSelectedNationalSide(country);
        open(GameScreenId.NATIONAL_HISTORY);
        pressAndFrame(find(NationalHistoryScreenTable.PRIMARY_NAME));
        assertEquals(GameScreenId.NATIONAL_HISTORY, current(), who);
        assertTrue(text(stage().getRoot()).contains(CallUps.countryName(opponent)), who + ": the opponent's record opens");
        game.getNationalRecord().removeIf(e -> "uxp30-past".equals(e.fixtureId()));
        // a side that has never played shows the empty state with a way on
        game.getNationalRecord().clear();
        openScreen(1920, 1080);
        screen.menuManager.setSelectedNationalSide(country);
        open(GameScreenId.NATIONAL_HISTORY);
        assertNotNull(find(EmptyState.NAME), who + ": the empty state");
    }

    // ------------------------------------------------------------------------------------------ match

    /** a friendly the player's side arranged (NAT-18), against a side the data names */
    private CallUps.Fixture arranged(String country, LocalDate day) {
        java.util.Map<String, Integer> men = new java.util.HashMap<>();
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (Player p : club.getPlayers()) {
                String n = NationalSelection.nationality(p);
                if (n != null && !n.equals(country)) {
                    men.merge(n, 1, Integer::sum);
                }
            }
        }
        String other = men.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey)
                .orElse("scotland");
        LocalDate free = day; // neither side has a real match within the week (England v Scotland is on 10 April 1965)
        for (boolean clash = true; clash;) {
            LocalDate d = free;
            clash = CallUps.current().stream().anyMatch(x -> (List.of(x.home(), x.away()).contains(country)
                    || List.of(x.home(), x.away()).contains(other)) && Math.abs(java.time.temporal.ChronoUnit.DAYS.between(x.date(), d)) < 7);
            free = clash ? free.plusDays(1) : free;
        }
        CallUps.Fixture f = new CallUps.Fixture("uxp30-friendly", free, country, other, "the ground", "friendly");
        game.getArrangedFriendlies().clear();
        game.getArrangedFriendlies().add(f);
        return f;
    }

    private void matchPass(String who, String country, boolean sourced) {
        CallUps.Fixture f = null;
        for (CallUps.Fixture c : sourced ? CallUps.current() : List.<CallUps.Fixture>of()) {
            if (c.id() != null && (country.equals(c.home()) || country.equals(c.away()))
                    && c.date().isAfter(game.getGameDate().toLocalDate())) {
                f = c;
                break;
            }
        }
        if (f == null) {
            f = arranged(country, game.getGameDate().toLocalDate().plusDays(10));
        }
        LocalDate day = f.date();
        game.setGameDate(day.atTime(9, 0));
        for (String side : List.of(f.home(), f.away())) {
            int n = 0;
            for (Club club : ContractManager.uniqueClubs(game)) {
                for (Player p : club.getPlayers()) {
                    if (n < 14 && side.equals(NationalSelection.nationality(p))) {
                        p.setCallUp(day.atStartOfDay(), f.id());
                        n++;
                    }
                }
            }
            assumeTrue(n >= 11, who + ": " + side + " can field a side");
        }
        NationalJob.appoint(game, country, day.minusDays(30), true, null);
        for (int[] size : WINDOWS) {
            String where = who + " match " + size[0] + "x" + size[1];
            String id = f.id();
            game.getNationalRecord().removeIf(e -> e.fixtureId().equals(id));
            NationalSideState state = NationalSideState.of(game, country);
            state.squad().clear();
            state.xi().clear();
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.openNationalMatch();
            frame();
            assertNotNull(find(NationalMatchScreenTable.SIDES_NAME), where + ": the sides");
            assertNotNull(find(NationalMatchScreenTable.WHY_NAME), where + ": why");
            assertEquals(LanguageModLoader.getValue("uxp30_match_why_sheet"), text(find(NationalMatchScreenTable.WHY_NAME)).trim(), where);
            assertTrue(links() >= 2, where + ": the sides are links");
            common(where, size);
            if (size[0] == 1920) {
                // a named squad makes the match the primary
                NationalPool.toggleSquad(game, country, NationalPool.pool(game, country, day, NationalPool.Filter.NONE)
                        .get(0).player().getId(), 20);
                screen.menuManager.openNationalMatch();
                frame();
                assertEquals(LanguageModLoader.getValue("uxp30_match_why_play"), text(find(NationalMatchScreenTable.WHY_NAME)).trim(), where);
                pressAndFrame(find(NationalMatchScreenTable.PLAY_NAME));
                assertNotNull(find(NationalMatchScreenTable.RESULT_NAME), where + ": the result");
                assertNotNull(find(NationalMatchScreenTable.DESK_NAME), where + ": the way back");
                assertTrue(links() >= 2, where + ": the result's sides are links");
                common(where + " result", size);
            }
        }
        NationalJob.relinquish(game);
        game.getNationalRecord().clear();
    }

    @Test
    void noMatchToday() {
        game.setGameDate(LocalDate.of(1889, 3, 4).atTime(9, 0));
        NationalJob.appoint(game, "scotland", LocalDate.of(1889, 2, 1), true, null);
        openScreen(1920, 1080);
        screen.menuManager.openNationalMatch();
        frame();
        assertNotNull(find(NationalMatchScreenTable.NONE_NAME), "the empty state");
        assertNotNull(find(EmptyState.ACTION_NAME), "with a way on");
    }

    @Test
    void autumn1888() {
        LocalDate day = LocalDate.of(1889, 3, 4);
        poolPass("1888", "scotland", day);
        historyPass("1888", "scotland", day);
        matchPass("1888", "scotland", true);
    }

    @Test
    void england1965() {
        bind(Career1965.start());
        LocalDate day = game.getGameDate().toLocalDate();
        worldCupPass("1965 England", "england");
        poolPass("1965 England", "england", day);
        historyPass("1965 England", "england", day);
        matchPass("1965 England", "england", false);
    }

    @Test
    void argentina1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        LocalDate day = game.getGameDate().toLocalDate();
        worldCupPass("1965 Argentina", "argentina");
        poolPass("1965 Argentina", "argentina", day);
        historyPass("1965 Argentina", "argentina", day);
        matchPass("1965 Argentina", "argentina", false);
    }
}
