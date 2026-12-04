package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;

/**
 * W-06 (D46): headless on the v0.6.1 autumn save. The Authorities page carries the Meeting card (the last result, in
 * words) in Living History and Historical, none in Sandbox; everything fits the 1280x720 window.
 */
@Tag("slow")
class AuthorityMeetingCardLayoutTest extends SaveScreenHarness {

    private void lastMeeting() {
        LocalDate day = game.getGameDate().toLocalDate().minusDays(30);
        game.getMeetingLog().put(day + " ifab", "ifab-1891-penalty-kick=passed 3/4 narrowly urgent");
    }

    private Actor card() {
        return stage().getRoot().findActor(AuthorityScreenTable.MEETING_CARD_NAME);
    }

    @Test
    void aLivingCareerShowsTheMeetingCard() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        lastMeeting();
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNotNull(card(), "the Meeting card");
        String page = text(stage().getRoot());
        assertTrue(page.contains("The last meeting"), page);
        assertSound("Authorities, Living History meeting card");
    }

    @Test
    void historicalShowsItToo() {
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        game.getDelegateBook().put("minutes " + game.getGameDate().toLocalDate().minusDays(30) + " ifab",
                "ifab-1891-penalty-kick=for");
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNotNull(card(), "the Meeting card");
        assertSound("Authorities, Historical meeting card");
    }

    @Test
    void sandboxHasNoMeetingCard() {
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNull(card(), "Sandbox never meets");
        assertSound("Authorities, Sandbox");
    }
}
