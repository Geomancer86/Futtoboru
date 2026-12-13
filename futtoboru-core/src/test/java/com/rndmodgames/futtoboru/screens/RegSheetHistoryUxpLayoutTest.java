package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsScreenTable;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-22, headless: Registrations, the team sheet and Match history in a 1965 English career (Liverpool), a 1965
 * Argentine one (Boca Juniors) and the 1888 autumn save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the
 * smoke. Registrations: the most urgent man as the primary action with why, the rules of the day, links, an empty
 * state. Team sheet: "Name the eleven for ..." with why, the opponent link and the list of men who cannot play with
 * their reasons. Match history: the primary opens the last match, season filter and record per competition.
 */
@Tag("slow")
class RegSheetHistoryUxpLayoutTest extends SaveScreenHarness {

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
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use + "% gaps" + gaps + " width " + stage().getWidth() + " why " + (find("regs-primary-why") == null ? "none" : ((Actor) find("regs-primary-why")).getWidth() + "@" + ((Actor) find("regs-primary-why")).localToStageCoordinates(new Vector2(0, 0)).x + " pw " + ((com.badlogic.gdx.scenes.scene2d.ui.Label) find("regs-primary-why")).getParent().getWidth()));
        } else if (width == 2560) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use + "% gaps" + gaps + " width " + stage().getWidth() + " why " + (find("regs-primary-why") == null ? "none" : ((Actor) find("regs-primary-why")).getWidth() + "@" + ((Actor) find("regs-primary-why")).localToStageCoordinates(new Vector2(0, 0)).x + " pw " + ((com.badlogic.gdx.scenes.scene2d.ui.Label) find("regs-primary-why")).getParent().getWidth()));
        }
    }

    private void fresh(int[] size, GameScreenId id) {
        application.getSession().navigation().reset();
        openScreen(size[0], size[1]);
        open(id);
    }

    private void noRawKeys(String where) {
        String page = text(stage().getRoot());
        assertFalse(page.contains("uxp22_"), where + ": a raw key\n" + page);
    }

    // ------------------------------------------------------------------------------------------ registrations

    private void registrationsPass(String who) {
        Club own = game.getCurrentClub();
        for (int[] size : WINDOWS) {
            String where = who + " registrations (empty) " + size[0] + "x" + size[1];
            fresh(size, GameScreenId.REGISTRATIONS);
            if (find(RegistrationsScreenTable.PRIMARY_NAME) == null) {
                assertNotNull(find(EmptyState.NAME), where + ": the empty state");
            }
            assertNotNull(find(RegistrationsScreenTable.RULES_NAME), where + ": the rules of the day");
            // FIX-1211a: signing today and who may play fill the empty screen with the day's rules, not padding
            assertNotNull(find(RegistrationsScreenTable.SIGNING_NAME), where + ": signing a man today");
            assertNotNull(find(RegistrationsScreenTable.ELIGIBLE_NAME), where + ": who may play");
            assertFalse(text(stage().getRoot()).contains("fix1211a_"), where + ": a raw key");
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
        }
        // a signing waiting for the Association: it is the primary action
        Player man = null;
        for (Player p : own.getPlayers()) {
            if (p != null && p.getPerson() != null && p.getRegistrationDue() == null) {
                man = p;
                break;
            }
        }
        assertNotNull(man);
        LocalDateTime now = game.getGameDate();
        Registrations.register(game, own, man, true, null, now);
        for (int[] size : WINDOWS) {
            String where = who + " registrations " + size[0] + "x" + size[1];
            fresh(size, GameScreenId.REGISTRATIONS);
            com.badlogic.gdx.scenes.scene2d.ui.Button primary = find(RegistrationsScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary action");
            assertTrue(text(primary).contains(man.getPerson().getName()) || text(primary).length() > 10, where);
            assertNotNull(find(RegistrationsScreenTable.PRIMARY_WHY_NAME), where + ": its why line");
            assertNotNull(find(RegistrationsScreenTable.RULES_NAME), where + ": the rules");
            assertNull(find(EmptyState.NAME), where + ": a registration is waiting");
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
            press(primary);
            frame();
            assertEquals(GameScreenId.PLAYER_DETAIL, current(), where + ": the primary opens the man");
        }
    }

    // ----------------------------------------------------------------------------------------------- team sheet

    private void sheetPass(String who) {
        Club own = game.getCurrentClub();
        Player out = null;
        for (Player p : own.getPlayers()) {
            if (p != null && p.getPerson() != null && p.getSuspendedUntil() == null && p.getInjury() == null && p.getRegistrationDue() == null) {
                out = p;
                break;
            }
        }
        assertNotNull(out);
        out.setSuspendedUntil(game.getGameDate().plusDays(9));
        String outName = out.getPerson().getName();
        for (int[] size : WINDOWS) {
            String where = who + " team sheet " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.openTeamSheet();
            frame();
            assertEquals(GameScreenId.MAIN_SQUAD, current(), where);
            assertNotNull(find(TeamSheetEditor.PRIMARY_WHY_NAME), where + ": the why line");
            Actor list = find(TeamSheetEditor.OUT_LIST_NAME);
            assertNotNull(list, where + ": who cannot play");
            String outText = text(list);
            assertTrue(outText.contains(LanguageModLoader.getValue(Availability.Reason.SUSPENDED.labelKey())),
                    where + ": his reason\n" + outText);
            Actor primary = find(TeamSheetEditor.PRIMARY_NAME);
            if (primary != null) { // a next match is fixed
                assertNotNull(find(TeamSheetEditor.OPPONENT_LINK_NAME), where + ": the opponent link");
                press(primary);
                frame();
                assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("team_sheet_best_title")),
                        where + ": the committee's best eleven is offered");
            }
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
        }
        assertTrue(outName.length() > 0);
        out.setSuspendedUntil(null);
    }

    // ---------------------------------------------------------------------------------------- match history

    private Match played(long id, Club home, Club away, LocalDateTime when, int hg, int ag) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        m.setIsPlayed(true);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        return m;
    }

    private void historyPass(String who) {
        Club own = game.getCurrentClub();
        boolean empty = own.getPlayedMatches() == null || own.getPlayedMatches().isEmpty();
        if (empty) {
            for (int[] size : WINDOWS) {
                String where = who + " history (empty) " + size[0] + "x" + size[1];
                fresh(size, GameScreenId.MATCH_HISTORY);
                assertNotNull(find(EmptyState.NAME), where + ": the empty state");
                assertNull(find(MatchHistoryScreenTable.PRIMARY_NAME), where);
                noRawKeys(where);
                noErrors(where);
            }
        }
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c != own && c.getId() != null && c.getName() != null) {
                other = c;
                break;
            }
        }
        LocalDateTime now = game.getGameDate();
        Match older = played(9_910_001L, own, other, now.minusDays(400), 3, 1);
        Match last = played(9_910_002L, other, own, now.minusDays(3), 2, 2);
        own.getPlayedMatches().add(older);
        own.getPlayedMatches().add(last);
        for (int[] size : WINDOWS) {
            String where = who + " history " + size[0] + "x" + size[1];
            fresh(size, GameScreenId.MATCH_HISTORY);
            com.badlogic.gdx.scenes.scene2d.ui.Button primary = find(MatchHistoryScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary action");
            assertTrue(text(primary).contains(other.getName()), where + ": names the opponent: " + text(primary));
            assertNotNull(find(MatchHistoryScreenTable.PRIMARY_WHY_NAME), where + ": its why line");
            assertNotNull(find(MatchHistoryScreenTable.COMPETITION_RECORDS_NAME), where + ": record per competition");
            String page = text(stage().getRoot());
            assertTrue(page.contains(LanguageModLoader.getValue("uxp22_history_season")), where + ": the season filter");
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
            press(primary);
            frame();
            assertEquals(GameScreenId.MATCH_RESULT, current(), where + ": the primary opens the last match");
        }
        own.getPlayedMatches().remove(older);
        own.getPlayedMatches().remove(last);
    }

    private void all(String who) {
        registrationsPass(who);
        sheetPass(who);
        historyPass(who);
    }

    /** FIX-1211a (D80): the rules of the day on Registrations are the club's own country's */
    private String rulesText() {
        fresh(WINDOWS[0], GameScreenId.REGISTRATIONS);
        Actor rules = find(RegistrationsScreenTable.RULES_NAME);
        assertNotNull(rules);
        return text(rules);
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        String rules = rulesText();
        assertTrue(rules.contains(com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.bodyWord("fa-council",
                game.getGameDate().toLocalDate())), "the FA Council's consent: " + rules);
        all("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        java.time.LocalDate day = game.getGameDate().toLocalDate();
        String rules = rulesText();
        assertFalse(rules.contains(com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.bodyWord("fa-council",
                day)), "no FA Council in Argentina: " + rules);
        assertFalse(rules.contains(com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.bodyWord(
                "football-league", day)), "no Football League wait in Argentina: " + rules);
        assertTrue(rules.contains(com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.bodyWord("aafl", day)),
                "the AFA's rules: " + rules);
        all("1965 Argentina");
    }

    @Test
    void autumn1888() {
        all("1888");
    }
}
