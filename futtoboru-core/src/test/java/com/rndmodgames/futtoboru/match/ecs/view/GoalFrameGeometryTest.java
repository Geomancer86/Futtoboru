package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/**
 * TOP-3: the goal frames the actor pass draws stand square on the goal line in the side-on projection, at both ends,
 * for every camera position and both scales: each post's foot on the goal line at its own depth (where the pitch pass
 * draws the line), the posts upright, the crossbar on the goal line's plane from post top to post top, and the two
 * ends mirror images when the camera stands at the halfway line.
 */
class GoalFrameGeometryTest {

    private static final PitchGeometry PITCH = new PitchGeometry(PitchParams.defaults1888());

    private static ViewCamera camera(boolean wide) {
        ViewCamera cam = new ViewCamera(PITCH);
        cam.resize(1280, 720);
        cam.setWide(wide);
        return cam;
    }

    private static boolean onScreen(ViewCamera cam, double sx) {
        return sx >= 0 && sx <= cam.orthoWidth();
    }

    /** Centre column of the goal-line chalk span the pitch pass draws on screen row {@code row} (PitchPass.span). */
    private static double chalk(ViewCamera cam, double lineX, float row) {
        double rowY = cam.groundYAtRow(row + 0.5);
        float lw = (float) Math.max(1, Math.round(0.2 * cam.scale(rowY)));
        return Math.floor(cam.screenX(lineX, rowY) - lw / 2f + 0.5f) + lw / 2.0;
    }

    @Test
    void postsStandOnTheGoalLineAtBothEndsForEveryCameraPosition() {
        for (boolean wide : new boolean[] { false, true }) {
            ViewCamera cam = camera(wide);
            for (double at : new double[] { -cam.maxX(), -20, 0, 20, cam.maxX() }) {
                cam.snapTo(at);
                for (int end = 0; end < 2; end++) {
                    double lineX = (end == 0 ? -1 : 1) * PITCH.halfLength();
                    for (int flank = 0; flank < 2; flank++) {
                        int k = end * 2 + flank;
                        double y = (flank == 0 ? -1 : 1) * PITCH.postCentreY();
                        float[] post = ActorPass.postRect(cam, PITCH, k);
                        String what = "wide=" + wide + " cam=" + at + " post " + k;
                        double centre = post[0] + post[2] / 2.0;
                        if (!onScreen(cam, centre)) {
                            continue;
                        }
                        assertEquals(cam.screenX(lineX, y), centre, 2.0, what + ": foot near the exact goal-line point");
                        assertEquals(Math.floor(cam.screenY(y, 0)), post[1], 0.0, what + ": foot on the row of its depth");
                        // the chalk span the pitch pass draws on the post's foot row (PitchPass.drawLines/span)
                        assertEquals(chalk(cam, lineX, post[1]), centre, 0.5, what + ": on the drawn goal line");
                        assertTrue(post[3] > post[1], what + ": stands up");
                    }
                }
            }
        }
    }

    @Test
    void crossbarLiesOnTheGoalLinePlaneFromPostTopToPostTop() {
        for (boolean wide : new boolean[] { false, true }) {
            ViewCamera cam = camera(wide);
            for (double at : new double[] { -cam.maxX(), 0, cam.maxX() }) {
                cam.snapTo(at);
                for (int end = 0; end < 2; end++) {
                    float[] near = ActorPass.postRect(cam, PITCH, end * 2);
                    float[] far = ActorPass.postRect(cam, PITCH, end * 2 + 1);
                    String what = "wide=" + wide + " cam=" + at + " end " + end;
                    if (!onScreen(cam, near[0]) && !onScreen(cam, far[0])) {
                        continue;
                    }
                    // the bar and the goal line are both world lines along y at the same x: on screen they run
                    // through the same columns at each depth, so the bar's ends sit over the posts' feet
                    double lineX = (end == 0 ? -1 : 1) * PITCH.halfLength();
                    double barTop = PITCH.crossbarUndersideZ() + 2 * PITCH.params().crossbarRadiusM();
                    assertEquals(cam.screenY(-PITCH.postCentreY(), barTop), near[3], 0.5, what + ": near bar end");
                    assertEquals(cam.screenY(PITCH.postCentreY(), barTop), far[3], 0.5, what + ": far bar end");
                    double footRun = chalk(cam, lineX, near[1]) - chalk(cam, lineX, far[1]);
                    double barRun = (near[0] + near[2] / 2.0) - (far[0] + far[2] / 2.0);
                    assertEquals(footRun, barRun, 1.0, what + ": bar parallel to the drawn goal line");
                    double exactRun = cam.screenX(lineX, -PITCH.postCentreY()) - cam.screenX(lineX, PITCH.postCentreY());
                    assertEquals(exactRun, barRun, 2.0, what + ": bar parallel to the exact goal line");
                    // the far post is further away: shorter and no wider than the near one
                    assertTrue(far[3] - far[1] < near[3] - near[1], what + ": far post foreshortened");
                    assertTrue(far[2] <= near[2], what + ": far post no wider");
                }
            }
        }
    }

    @Test
    void theTwoGoalsAreMirrorImagesFromTheHalfwayLine() {
        for (boolean wide : new boolean[] { false, true }) {
            ViewCamera cam = camera(wide);
            cam.snapTo(0);
            double mid = cam.orthoWidth() / 2.0;
            for (int flank = 0; flank < 2; flank++) {
                float[] left = ActorPass.postRect(cam, PITCH, flank);
                float[] right = ActorPass.postRect(cam, PITCH, 2 + flank);
                String what = "wide=" + wide + " flank " + flank;
                assertEquals(left[2], right[2], 0.0, what + ": same width");
                assertEquals(left[1], right[1], 0.0, what + ": same foot row");
                assertEquals(left[3], right[3], 0.0, what + ": same top row");
                double leftCentre = left[0] + left[2] / 2.0;
                double rightCentre = right[0] + right[2] / 2.0;
                assertEquals(mid - leftCentre, rightCentre - mid, 1.0, what + ": mirrored about the halfway line");
            }
        }
    }
}
