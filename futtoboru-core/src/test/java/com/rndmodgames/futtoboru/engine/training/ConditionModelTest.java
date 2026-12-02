package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.GameInvariants;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CON-01: the condition model of the data (rules.json, activities.json), run as a pure day-by-day simulation of one
 * fit man on the era plan (Mon rest, Tue walking, Wed sprints, Thu ball, Fri skipping, Sat match, Sun rest), the same
 * steps as {@code Training#train}: decay, session drain, then the session's gain on what he lacks of 100.
 */
class ConditionModelTest extends BaseTest {

    private static final String[] WEEK = { "rest", "walking", "sprints", "ball-practice", "skipping", null, "rest" };

    /** One week of one man: returns {end-of-week condition, lowest condition of the week}. */
    private static double[] week(double c, String intensity, double trainer, TrainingRules r) {
        TrainingRules.Intensity in = r.intensity(intensity);
        double low = c;
        for (String session : WEEK) {
            if (session == null) {
                c -= r.value("condition-match");
            }
            c -= r.value("condition-decay");
            if (session != null) {
                TrainingRules.Activity a = r.activity(session);
                boolean rest = TrainingRules.REST.equals(a.group());
                if (!rest) {
                    c -= r.value("condition-session-drain") * in.injury();
                }
                c += a.condition() / 100.0 * (rest ? 1.0 : in.condition() * trainer) * Math.max(0, 100 - c);
            }
            c = Math.max(0, Math.min(100, c));
            low = Math.min(low, c); // the day's end (the drain and the gain of a session are one day)
        }
        return new double[] { c, low };
    }

    @Test
    void eraPlanSettlesBetween70And90ForEveryTrainer() {
        TrainingRules r = trainingRules();
        for (double trainer : new double[] { 0.75, 1.0, 1.25 }) {
            double c = r.value("condition-start");
            for (int w = 0; w < 40; w++) {
                double[] res = week(c, "normal", trainer, r);
                c = res[0];
                assertTrue(res[1] >= 68 && c <= 90, "week " + w + " trainer " + trainer + " low " + res[1] + " end " + c);
            }
            assertTrue(c >= 72 && c <= 88, "settles at " + c);
        }
    }

    @Test
    void aMatchCostsAFewPointsAndOneOrTwoRestDaysWinThemBack() {
        TrainingRules r = trainingRules();
        double match = r.value("condition-match");
        assertTrue(match >= 2 && match <= 6, "a few points: " + match);
        double c = 75 - match - r.value("condition-decay");
        double afterRest = c + r.activity(TrainingRules.REST_DAY).condition() / 100.0 * (100 - c)
                - r.value("condition-decay");
        assertTrue(afterRest >= 75 - 0.5, "one rest day gives back the match: " + afterRest);
        assertTrue(r.activity(TrainingRules.REST_DAY).condition() / 100.0 > r.value("condition-decay") / 20,
                "rest restores more than a day drains");
    }

    @Test
    void hardWeeksDipIntoTheFiftiesAndSixtiesAndRecoverWithinAWeek() {
        TrainingRules r = trainingRules();
        for (double trainer : new double[] { 0.75, 1.0, 1.25 }) {
            double c = r.value("condition-start");
            for (int w = 0; w < 6; w++) {
                c = week(c, "normal", trainer, r)[0];
            }
            double settled = c;
            double lowest = 100;
            for (int w = 0; w < 3; w++) {
                double[] res = week(c, "hard", trainer, r);
                c = res[0];
                lowest = Math.min(lowest, res[1]);
            }
            assertTrue(lowest >= 50 && lowest <= 66, "hard weeks dip to " + lowest + " (trainer " + trainer + ")");
            double afterHard = c;
            assertTrue(afterHard < settled - 5, "hard weeks leave him tired: " + afterHard + " vs " + settled);
            for (String easy : new String[] { "normal", "light" }) {
                double[] res = week(afterHard, easy, trainer, r);
                assertTrue(res[0] >= settled - 6, easy + " week recovers " + res[0] + " vs " + settled
                        + " (trainer " + trainer + ")");
            }
        }
    }

    @Test
    void resultEffectIsSmallAndOnlyBelowThePivot() {
        TrainingRules r = trainingRules();
        double pivot = r.value("condition-pivot");
        assertTrue(pivot >= 60 && pivot <= 75, "pivot " + pivot);
        List<Player> men = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            Player p = new Player();
            p.setCondition(100.0);
            men.add(p);
        }
        assertEquals(1.0, Training.sideFactor(men, trainingRules()), 1e-9, "fitter than the pivot changes nothing");
        assertFalse(Training.isJaded(men, trainingRules()));
        for (Player p : men) {
            p.setCondition(pivot - 20);
        }
        double f = Training.sideFactor(men, trainingRules());
        assertTrue(f < 1.0 && f >= 0.97, "small below the pivot: " + f);
        assertTrue(Training.isJaded(men, trainingRules()));
    }

    @Test
    void previewWarnsOnlyWhenTheElevenAverageIsBelowThePivot() {
        double pivot = trainingRules().value("condition-pivot");
        List<MatchPreviewData.Line> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            Player p = new Player();
            p.setCondition(pivot + 10);
            eleven.add(new MatchPreviewData.Line(null, p, 10));
        }
        assertFalse(MatchPreviewData.jaded(eleven, trainingRules()));
        eleven.get(0).player().setCondition(0.0);
        assertFalse(MatchPreviewData.jaded(eleven, trainingRules()), "one tired man is not a jaded eleven");
        for (MatchPreviewData.Line l : eleven) {
            l.player().setCondition(pivot - 1);
        }
        assertTrue(MatchPreviewData.jaded(eleven, trainingRules()));
        assertFalse(MatchPreviewData.jaded(new ArrayList<>(), trainingRules()));
    }

    @Test
    void leagueConditionInvariantWarnsOutsideTheBandAfterTheFirstMonth() {
        SaveGame game = new SaveGame();
        Club c = new Club();
        List<Player> squad = new ArrayList<>();
        Player p = new Player();
        p.setCondition(25.0);
        squad.add(p);
        c.setPlayers(squad);
        game.setAllClubs(new ArrayList<>(List.of(c)));
        assertNull(GameInvariants.leagueCondition("t", game, 20), "the first month is exempt");
        assertNotNull(GameInvariants.leagueCondition("t", game, 40));
        p.setCondition(80.0);
        assertNull(GameInvariants.leagueCondition("t", game, 40));
    }

    /** RF-02: the loaded data's training rules (tests may look the database up; engine/training may not). */
    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }
}
