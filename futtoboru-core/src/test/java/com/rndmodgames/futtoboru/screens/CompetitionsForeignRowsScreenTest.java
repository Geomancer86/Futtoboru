package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.ForeignLeagueCard;

/**
 * W65-06, headless on the autumn save moved to June 1900 at 1280x720: with a two-league foreign manifest the
 * Competitions screen shows one row per league played abroad, each row opens its own card, and both fit the window.
 */
@Tag("slow")
class CompetitionsForeignRowsScreenTest extends SaveScreenHarness {

    private static final String DUMMY = "dummy-primera";

    @AfterEach
    void gameManifest() {
        ForeignLeagues.useManifest(null);
    }

    private void click(String name) {
        LinkLabel link = find(name);
        assertNotNull(link, name);
        link.getListener().clicked(link.getUrl().toString());
        frame();
    }

    private static void inWindow(Actor a) {
        com.badlogic.gdx.math.Vector2 p = a.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0));
        assertTrue(a.getWidth() <= 1280 + EPS, a.getName() + " " + a.getWidth() + " wide");
        assertTrue(p.x >= -EPS && p.x + a.getWidth() <= 1280 + EPS, a.getName() + " at x " + p.x);
    }

    @Test
    void eachManifestLeagueHasItsRowAndCard() {
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/leagues.json"));
        game.setGameDate(LocalDateTime.of(1900, 6, 20, 9, 0));
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        Actor argentina = find(CompetitionsScreenTable.FOREIGN_ROW_PREFIX + ForeignLeagues.ARGENTINA);
        Actor dummy = find(CompetitionsScreenTable.FOREIGN_ROW_PREFIX + DUMMY);
        assertNotNull(argentina, "Argentina's row");
        assertNotNull(dummy, "the second league's row");
        inWindow(argentina);
        inWindow(dummy);
        assertNotNull(find(CompetitionsScreenTable.GROUP_PREFIX + "uruguay"), "its country heading");
        assertNull(find(ForeignLeagueCard.name(DUMMY)), "cards closed at first");

        click(CompetitionsScreenTable.FOREIGN_ROW_PREFIX + DUMMY);
        Actor card = find(ForeignLeagueCard.name(DUMMY));
        assertNotNull(card, "its own card");
        assertNull(find(ForeignLeagueCard.name(ForeignLeagues.ARGENTINA)), "the other card stays closed");
        assertTrue(text(stage().getRoot()).contains("Dummy Alpha"), "the second league's clubs");
        inWindow(card);

        click(CompetitionsScreenTable.FOREIGN_ROW_PREFIX + ForeignLeagues.ARGENTINA);
        assertNotNull(find(ForeignLeagueCard.name(ForeignLeagues.ARGENTINA)), "both open");
        assertNotNull(find(ForeignLeagueCard.name(DUMMY)));

        click(CompetitionsScreenTable.FOREIGN_ROW_PREFIX + DUMMY);
        assertNull(find(ForeignLeagueCard.name(DUMMY)), "its row closes it again");
    }
}
