package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * LG-1892d (D46), headless at 1280x720: with the player's club in the League's Second Division, Competitions lists
 * both divisions and names his, the league page opens on the Second's own table and switches to the First, and a
 * lapsed Alliance is not offered in the switch; nothing past the window's edge, no error.
 */
@Tag("slow")
class SecondDivisionScreensLayoutTest extends SaveScreenHarness {

    private League second;
    private League alliance;

    private void withSecondDivision() {
        second = new League();
        second.setId(game.getIdAllocator().nextId());
        second.setName("Football League Second Division");
        second.setDataId(SecondDivision.DATA_ID);
        second.setLevel(2);
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(second);
        List<Club> outside = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (outside.size() == 3) {
                break;
            }
            if (c != null && Leagues.of(game, c) == null && c != game.getCurrentClub()) {
                outside.add(c);
            }
        }
        outside.add(game.getCurrentClub()); // the player's club plays in the Second
        for (Club c : outside) {
            Leagues.join(game, second, c);
        }
        alliance = new League(); // the Alliance absorbed in 1892: kept for history, out of the switch
        alliance.setId(game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId("football-alliance");
        alliance.setLeagueClubs(new ArrayList<>());
        alliance.setLapsedYear(1892);
        game.getMainAuthority().getLeagues().add(alliance);
    }

    private static void click(LinkLabel link) {
        for (EventListener l : link.getListeners()) {
            if (l instanceof ClickListener) {
                ((ClickListener) l).clicked(null, 0, 0);
                return;
            }
        }
        throw new AssertionError("no click listener on " + link.getText());
    }

    @Test
    void competitionsListsBothDivisionsAndNamesHis() {
        withSecondDivision();
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        String page = text(stage().getRoot());
        assertTrue(page.contains("Football League Second Division"), page);
        assertTrue(page.contains(Leagues.topOf(game, Leagues.ENGLAND_FL).getName()), page);
        assertTrue(page.contains("Your club plays in the Football League Second Division"), page);
        assertSound("Competitions, two divisions");
    }

    @Test
    void theLeaguePageShowsTheSecondsTableAndSwitchesToTheFirst() {
        withSecondDivision();
        openScreen(1280, 720);
        screen.menuManager.setSelectedLeague(second);
        open(GameScreenId.LEAGUE_DETAIL);
        String page = text(stage().getRoot());
        assertTrue(page.contains(game.getCurrentClub().getName()), "the Second's table lists the player's club");
        LinkLabel toFirst = null;
        for (LinkLabel l : visible(stage().getRoot(), LinkLabel.class)) {
            assertFalse("Football Alliance".contentEquals(l.getText()), "a lapsed league is not in the switch");
            if (Leagues.topOf(game, Leagues.ENGLAND_FL).getName().contentEquals(l.getText())) {
                toFirst = l;
            }
        }
        assertNotNull(toFirst, "a link to the First Division");
        assertSound("League page, Second Division");
        click(toFirst);
        frame();
        assertEquals(GameScreenId.LEAGUE_DETAIL, current());
        assertSound("League page, First Division from the Second");
    }
}
