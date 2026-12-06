package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * ALL-01f (D46): with the Football Alliance in the save, Competitions lists both leagues and marks the player's, the
 * league page switches between them (each its own table), and a club page names the club's league, at 1280x720:
 * nothing past the window's edge, no error.
 */
@Tag("slow")
class AllianceScreensLayoutTest extends SaveScreenHarness {

    private League alliance;
    private Club member;

    private void withAlliance() {
        alliance = new League();
        alliance.setId(game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId("football-alliance");
        alliance.setRules(CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(alliance);
        List<Club> outside = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (outside.size() == 3) {
                break;
            }
            if (c != null && Leagues.of(game, c) == null) {
                outside.add(c);
            }
        }
        for (Club c : outside) {
            Leagues.join(game, alliance, c);
        }
        member = outside.get(0);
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
    void competitionsListsBothLeaguesAndMarksTheirs() {
        withAlliance();
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        String page = text(stage().getRoot());
        assertTrue(page.contains("Football Alliance"), page);
        assertTrue(page.contains(Leagues.topOf(game, Leagues.ENGLAND_FL).getName()), page);
        assertTrue(page.contains("Your club plays in the " + Leagues.of(game, game.getCurrentClub()).getName()), page);
        assertSound("Competitions, two leagues");
    }

    @Test
    void theLeaguePageSwitchesToTheAlliance() {
        withAlliance();
        openScreen(1280, 720);
        screen.menuManager.setSelectedLeague(Leagues.topOf(game, Leagues.ENGLAND_FL));
        open(GameScreenId.LEAGUE_DETAIL);
        assertTrue(text(stage().getRoot()).contains("Other leagues"), "the switch line");
        LinkLabel to = null;
        for (LinkLabel l : visible(stage().getRoot(), LinkLabel.class)) {
            if ("Football Alliance".contentEquals(l.getText())) {
                to = l;
            }
        }
        assertNotNull(to, "a link to the Alliance");
        click(to);
        frame();
        String page = text(stage().getRoot());
        assertTrue(page.contains(member.getName()), "the Alliance's own table lists its club");
        assertSound("League page, Alliance");
        assertEquals(GameScreenId.LEAGUE_DETAIL, current());
    }

    @Test
    void aClubPageNamesItsLeague() {
        withAlliance();
        openScreen(1280, 720);
        screen.menuManager.setSelectedClubForDetail(member);
        open(GameScreenId.CLUB_DETAIL);
        assertTrue(text(stage().getRoot()).contains("Football Alliance"), "the club's league");
        assertSound("Club page, Alliance club");
    }
}
