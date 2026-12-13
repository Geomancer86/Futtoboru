package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.engine.training.IndividualTraining;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-18, headless: on the Training screen a pick the secretary cannot make is shown greyed with a non-empty why line
 * (never gone), and on the Tactics screen the flank line reads the opponent when one is known and a scout has filed,
 * and says plainly that the club does not know when not. 1888, Liverpool 1965 and Boca 1965 at 1920x1080 and 1280x720.
 */
@Tag("slow")
class LockedPicksLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 1280, 720 } };
    private static final String FLANK = "uxp18.flank";

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private static void collect(Actor a, String prefix, List<Actor> out) {
        if (a.getName() != null && a.getName().startsWith(prefix)) {
            out.add(a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, prefix, out);
            }
        }
    }

    private List<Actor> named(String prefix) {
        List<Actor> out = new ArrayList<>();
        collect(stage().getRoot(), prefix, out);
        return out;
    }

    private void noCupTie() {
        Club club = game.getCurrentClub();
        club.setScheduledMatches(new ArrayList<>());
    }

    private void lockedTraining(String who) {
        noCupTie();
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            List<Actor> locked = named("lock.");
            assertFalse(locked.isEmpty(), where + ": a locked pick is shown, not gone");
            for (Actor a : locked) {
                assertTrue(a instanceof Button && ((Button) a).isDisabled(), where + ": " + a.getName() + " is greyed");
                String id = a.getName().substring("lock.".length());
                Label why = find(id.startsWith("method.") ? "locked_" + id.substring("method.".length()) : "lockwhy." + id);
                assertNotNull(why, where + ": " + a.getName() + " has a why line");
                assertFalse(why.getText().toString().isBlank(), where + ": " + a.getName());
                assertFalse(why.getText().toString().contains("uxp18_"), where + ": a raw key");
            }
            assertFalse(text(stage().getRoot()).contains("uxp18_"), where + ": a raw key");
            noErrors(where);
        }
    }

    @Test
    void trainingLiverpool1965() {
        bind(Career1965.start());
        lockedTraining("1965 England");
    }

    @Test
    void trainingBoca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        lockedTraining("1965 Argentina");
    }

    @Test
    void training1888() {
        lockedTraining("1888");
    }

    @Test
    void goalkeepingPracticeForAManNotInGoalIsGreyedWithItsWhy() {
        bind(Career1965.start());
        Club club = game.getCurrentClub();
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null) {
                men.add(p);
            }
        }
        int outfield = 0;
        while (men.get(outfield).getPosition() == Position.GOALKEEPER) {
            outfield++;
        }
        int keeperKind = 0;
        while (!IndividualTraining.kinds().get(keeperKind).keeper()) {
            keeperKind++;
        }
        assertEquals(IndividualTraining.Outcome.KEEPER_ONLY,
                IndividualTraining.whyNot(club, men.get(outfield), IndividualTraining.kinds().get(keeperKind).id()));
        openScreen(1920, 1080);
        open(GameScreenId.TRAINING);
        SelectBox<String> man = find("indMan");
        man.setSelectedIndex(outfield);
        frame();
        SelectBox<String> kind = find("indKind");
        kind.setSelectedIndex(keeperKind);
        frame();
        Button set = find("indSet");
        assertNotNull(set, "Set is greyed for goalkeeping practice on an outfield man");
        assertTrue(set.isDisabled());
        Label why = find("lockwhy.ind");
        assertNotNull(why);
        assertFalse(why.getText().toString().isBlank());
        noErrors("keeper");
    }

    // ----------------------------------------------------------------------------------------------- the flank read

    private void fileReport() {
        Club club = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        Match next = HomeDashboard.nextMatch(club, now);
        assertNotNull(next, "a next match");
        Club opp = OppositionWatch.opponentOf(game, club, next);
        assertNotNull(opp, "a known opponent");
        ScoutOrder order = new ScoutOrder(club.getId(), ScoutOrder.OPPONENT, null, opp.getId(), next.getId(), "scout",
                "The scout", now, null);
        order.file(new ScoutOrder.Report(now, null, null, "WDL", List.of(), null));
        game.getScoutOrders().add(order);
    }

    private void flank(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TACTICS);
            Label line = find(FLANK);
            assertNotNull(line, where + ": the flank line");
            assertEquals(LanguageModLoader.getValue("uxp18_flank_no_report"), line.getText().toString(),
                    where + ": a known opponent without a report is plainly not known");
            noErrors(where);
        }
        fileReport();
        for (int[] size : WINDOWS) {
            String where = who + " report " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TACTICS);
            Label line = find(FLANK);
            assertNotNull(line, where);
            String text = line.getText().toString();
            assertFalse(text.isBlank() || text.contains("uxp18_"), where + ": " + text);
            assertNotEquals(LanguageModLoader.getValue("uxp18_flank_no_report"), text, where);
            assertNotEquals(LanguageModLoader.getValue("uxp18_flank_no_match"), text, where);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void flankLiverpool1965() {
        bind(Career1965.start());
        flank("1965 England");
    }

    @Test
    void flankBoca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        flank("1965 Argentina");
    }

    @Test
    void flank1888() {
        flank("1888");
    }

    @Test
    void noMatchSaysItDoesNotKnow() {
        game.getCurrentClub().setScheduledMatches(new ArrayList<>());
        game.getCurrentClub().setPlayedMatches(new ArrayList<>());
        game.getCurrentClub().setProposedMatches(new ArrayList<>());
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TACTICS);
            Label line = find(FLANK);
            assertNotNull(line);
            assertEquals(LanguageModLoader.getValue("uxp18_flank_no_match"), line.getText().toString());
            noErrors("no match");
        }
    }
}
