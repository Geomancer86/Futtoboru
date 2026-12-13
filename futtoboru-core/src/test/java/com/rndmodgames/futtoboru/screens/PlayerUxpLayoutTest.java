package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.SigningView;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-03, headless on the real game screen: the Player page of an own man, another club's man and a free man at
 * 1920x1080, 2560x1440 and 3840x2160 (1280x720 as the no-clip smoke), in the 1888-89 save and in the 1965 England and
 * Argentina careers. One primary action each ("Pick the side" opens the team sheet; "Sign him" shows the signing view),
 * the columns sit side by side from 1920 up, and nothing clips.
 */
@Tag("slow")
class PlayerUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void show(Player man) {
        EntityLink.openPlayer(screen.menuManager, man);
        frame();
        assertEquals(GameScreenId.PLAYER_DETAIL, current());
    }

    private VisTextButton primary(String where, String key) {
        VisTextButton b = find(PlayerDetailScreenTable.PRIMARY);
        assertNotNull(b, where + ": the primary action");
        assertTrue(b.isVisible(), where);
        assertEquals(LanguageModLoader.getValue(key), b.getText().toString(), where);
        return b;
    }

    private boolean anySideBySide() {
        for (SideBySide s : visible(stage().getRoot(), SideBySide.class)) {
            if (!s.isStacked()) {
                return true;
            }
        }
        return false;
    }

    private Player freeMan() {
        Club club = game.getCurrentClub();
        String region = CandidatePools.homeRegionOf(game, club).dataId();
        for (Candidate c : CandidatePools.inRegion(game, region)) {
            Player p = c.getPlayer();
            if (p != null && p.getPerson() != null && p.getPerson().getCurrentClubId() == null) {
                return p;
            }
        }
        return null;
    }

    private Player theirs() {
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                return c.getPlayers().get(0);
            }
        }
        throw new AssertionError("another club's man");
    }

    private void threeCases(String who) {
        Player own = game.getCurrentClub().getPlayers().get(0);
        Player other = theirs();
        Player free = freeMan();
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset(); // the new screen does not open on the last page of the old one
            openScreen(size[0], size[1]);

            show(own);
            primary(where + " own", "uxp_player_pick_side");
            assertNull(find(SigningView.NAME), where + ": no signing view on our own man");
            if (size[0] >= 1920) {
                assertTrue(anySideBySide(), where + ": columns side by side");
            }
            assertFits(where + " own");
            noErrors(where + " own");

            show(other);
            VisTextButton sign = primary(where + " other", "uxp_player_sign");
            assertNotNull(find(PlayerDetailScreenTable.SIGNING_CARD), where + ": the signing card");
            assertNotNull(find(SigningView.NAME), where + ": the signing view");
            press(sign);
            frame();
            if (size[0] >= 1920) {
                assertTrue(anySideBySide(), where + ": opinion beside the talks");
            }
            assertFits(where + " other");
            noErrors(where + " other");

            if (free != null) {
                show(free);
                primary(where + " free", "uxp_player_sign");
                assertFits(where + " free");
                noErrors(where + " free");
            }
        }
        // the own man's primary action goes to the team sheet
        show(own);
        press(find(PlayerDetailScreenTable.PRIMARY));
        frame();
        assertEquals(GameScreenId.MAIN_SQUAD, current(), "Pick the side opens the squad on its team sheet");
    }

    private static void assertNull(Object o, String message) {
        assertFalse(o != null, message);
    }

    @Test
    void england1888() {
        loadTheSave();
        threeCases("1888");
    }

    @Test
    void liverpool1965() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        threeCases("1965 England");
    }

    /** FIX-SV-1280: the SigningView Target (era gates, steps) of another club's man fits at 1280, 1920 and 2560 */
    @Test
    void signingTargetFits() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        Player other = theirs();
        for (int[] size : new int[][] { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 } }) {
            String where = "target " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            show(other);
            assertNotNull(find(SigningView.NAME), where + ": the signing view");
            assertNotNull(find(SigningView.GATES), where + ": the Target step's gates");
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void boca1965() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        threeCases("1965 Argentina");
    }
}
