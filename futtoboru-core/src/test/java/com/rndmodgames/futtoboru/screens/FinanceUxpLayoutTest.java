package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * UXP-08, headless: the Finances screen of a 1965 English career (Liverpool), a 1965 Argentine one (Boca Juniors, pesos)
 * and the 1888 autumn save (pounds, shillings and pence), at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the
 * smoke. One primary action with its why line, the summary strip with the trend in words, the empty state before a week is
 * closed, the ledger beside the charts from 1600 design pixels, and nothing clips.
 */
@Tag("slow")
class FinanceUxpLayoutTest extends SaveScreenHarness {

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

    private static String textOf(Actor a) {
        return a instanceof Label ? ((Label) a).getText().toString() : text(a);
    }

    private static float left(Actor a) {
        return a.localToStageCoordinates(new Vector2(0, 0)).x;
    }

    private static float top(Actor a) {
        return a.localToStageCoordinates(new Vector2(0, a.getHeight())).y;
    }

    private void pass(String who, String money) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.FINANCES);
            Button primary = find("uxp08.primary");
            assertNotNull(primary, where + ": the primary action");
            assertTrue(primary.isVisible() && !primary.isDisabled(), where);
            Label why = find("uxp08.why");
            assertNotNull(why, where + ": the why line");
            assertTrue(why.getText().length() > 20, where + ": " + why.getText());
            assertNotNull(find("uxp08.strip"), where + ": the summary strip");
            assertNotNull(find("uxp08.balance.trend"), where + ": the balance trend word");
            assertNotNull(find("uxp08.wages"), where + ": the wage bill");
            assertNotNull(find("uxp08.wages.line"), where + ": against the budget");
            assertNotNull(find("uxp08.empty"), where + ": early in the season it says the books are blank");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp08_"), where + ": a raw key\n" + page);
            assertTrue(page.contains(money), where + ": money in the country's form (" + money + ")");
            Actor body = find("uxp08.body");
            if (size[0] >= 1920) {
                assertNotNull(body, where + ": the ledger sits beside the charts");
                assertNotNull(find("finance-chart"), where);
                assertTrue(top(find("finance-chart")) <= top(body) + 1, where);
                Label ledgerHead = null;
                for (Label l : visible(stage().getRoot(), Label.class)) {
                    if (l.getText().toString().equals(
                            com.rndmodgames.localization.LanguageModLoader.getValue("finances_income_season"))) {
                        ledgerHead = l;
                    }
                }
                assertNotNull(ledgerHead, where + ": the ledger heading");
                assertTrue(left(ledgerHead) > left(find("finance-chart")) + 100, where + ": beside, not under");
                assertTrue(Math.abs(top(ledgerHead) - top(find("finance-readout"))) < 200,
                        where + ": at the top of the body");
            } else {
                assertNull(body, where + ": one column at the smoke size");
            }
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        pass("1965 England", "£");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        pass("1965 Argentina", "m$n");
    }

    @Test
    void autumn1888() {
        // the 1888 save has weeks booked: the strip tells the last full week instead of the empty state
        Club club = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        for (int w = 3; w >= 2; w--) {
            LocalDateTime at = now.minusWeeks(w);
            ClubExpenses e = new ClubExpenses(club.getId(), at, at.plusWeeks(1), "WEEKLY");
            e.setPlayerWages(new BigDecimal("20").multiply(BigDecimal.valueOf(5 - w)));
            club.getExpensesHistory().add(e);
            MatchIncome in = new MatchIncome();
            in.setMatchId(9000L + w);
            in.setMatchType(com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH);
            in.setMatchDate(at.plusDays(2));
            in.setTicketRevenue(new BigDecimal("40").multiply(BigDecimal.valueOf(5 - w)));
            in.setAttendance(1000);
            club.getMatchIncomes().add(in);
        }
        for (int[] size : WINDOWS) {
            String where = "1888 " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.FINANCES);
            assertNotNull(find("uxp08.primary"), where);
            assertNotNull(find("uxp08.strip"), where);
            Actor income = find("uxp08.income");
            assertNotNull(income, where + ": last week's income");
            Actor outgo = find("uxp08.outgo");
            assertNotNull(outgo, where);
            String all = text(stage().getRoot());
            assertTrue(all.contains("£"), where + ": pounds, shillings and pence");
            assertFalse(all.contains("uxp08_"), where);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void theGatePricesAreThePrimaryWhenTheBooksAreSoundAndAskingIsThePrimaryWhenTheyAreNot() {
        bind(Career1965.start());
        Club club = game.getCurrentClub();
        club.setClubBalance(new BigDecimal("500000"));
        openScreen(1920, 1080);
        open(GameScreenId.FINANCES);
        Button gate = find("uxp08.primary");
        assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("uxp08_gate"),
                ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) gate).getText().toString());
        press(gate);
        frame();
        assertEquals(GameScreenId.SCHEDULE, current(), "the gate prices are on the fixtures page");
        // the books run out: asking the committee or board is the one to press
        club.setClubBalance(new BigDecimal("-100"));
        club.getBoard().setMoneyAskedSeason(0);
        openScreen(1920, 1080);
        open(GameScreenId.FINANCES);
        Button ask = find("uxp08.primary");
        assertTrue(((com.badlogic.gdx.scenes.scene2d.ui.TextButton) ask).getText().toString().startsWith("Ask "),
                ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) ask).getText().toString());
        press(ask);
        frame();
        assertTrue(club.getBoard().getMoneyAskedSeason() != 0, "the question was put once");
        Button after = find("uxp08.primary");
        assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("uxp08_gate"),
                ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) after).getText().toString(),
                "asked this season: the gate prices again");
        noErrors("ask");
    }
}
