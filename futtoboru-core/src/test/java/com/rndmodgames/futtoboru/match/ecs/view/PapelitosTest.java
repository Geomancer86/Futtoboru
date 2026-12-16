package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-PAPELITOS: the shower of torn paper after a home goal in an Argentine ground: Argentina yes and England no, a
 * home goal yes and an away goal no, none before its era, the particle cap respected, a pure function of the seed
 * and the clock (placeholder numbers, D30).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PapelitosTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final LocalDate DAY = LocalDate.of(1965, 10, 3);
    private static final LocalTime KO = LocalTime.of(15, 0);
    private static final Set<String> LEAGUE = Set.of("league");

    // ---- the era gate ------------------------------------------------------------------------------------------------

    @Test
    void argentinaHasPapelitosAndEnglandDoesNot() {
        assertEquals(1.0, Papelitos.allowance(ERA, DAY, "argentina", LEAGUE), 1e-9);
        assertEquals(0, Papelitos.allowance(ERA, DAY, "england", LEAGUE));
        for (int y = 1888; y <= 1965; y += 7) {
            assertEquals(0, Papelitos.allowance(ERA, LocalDate.of(y, 10, 1), "england", LEAGUE), "england " + y);
        }
    }

    @Test
    void noneBeforeTheEraAndNoneWithoutADate() {
        assertEquals(0, Papelitos.allowance(ERA, LocalDate.of(1949, 12, 31), "argentina", LEAGUE));
        assertEquals(1.0, Papelitos.allowance(ERA, LocalDate.of(1950, 1, 1), "argentina", LEAGUE), 1e-9);
        assertEquals(0, Papelitos.allowance(ERA, null, "argentina", LEAGUE));
        assertEquals(0, Papelitos.allowance(null, DAY, "argentina", LEAGUE));
    }

    // ---- counts and the cap ------------------------------------------------------------------------------------------

    @Test
    void theCountFollowsTheCapAndABigGoalThrowsMore() {
        GraphicsQuality q = GraphicsQuality.load();
        int previous = -1;
        for (String level : GraphicsQuality.QUALITIES) {
            q.select(level);
            double cap = q.knob("particles", "cap");
            int n = Papelitos.pieces(cap, q.knob("particles", "density"), false, 1.0);
            int big = Papelitos.pieces(cap, q.knob("particles", "density"), true, 1.0);
            assertTrue(n <= Papelitos.liveBudget(cap), level);
            assertTrue(big <= Papelitos.liveBudget(cap), level);
            assertTrue(big >= n, level);
            assertTrue(n >= previous, "more scraps at a higher level: " + level);
            previous = n;
        }
        assertTrue(Papelitos.pieces(2000, 1, true, 1) > Papelitos.pieces(2000, 1, false, 1));
        assertEquals(0, Papelitos.pieces(0, 1, true, 1));
        assertEquals(0, Papelitos.pieces(2000, 1, true, 0));
        assertTrue(Papelitos.pieces(2000, 1, false, 0.5) < Papelitos.pieces(2000, 1, false, 1));
    }

    @Test
    void olderShowersGiveWayToTheNewestWithinTheBudget() {
        Papelitos m = Papelitos.create();
        m.add(10, 1, 100);
        m.add(50, 3, 100);
        m.add(90, 5, 100);
        assertEquals(100, m.quota(2, 250));
        assertEquals(100, m.quota(1, 250));
        assertEquals(50, m.quota(0, 250));
        int sum = m.quota(0, 150) + m.quota(1, 150) + m.quota(2, 150);
        assertEquals(150, sum);
        m.add(130, 7, 100);
        m.add(170, 9, 100);
        assertEquals(Papelitos.MAX_GOALS, m.showers().size());
        assertEquals(50, m.showers().get(0).start(), "the oldest shower made room");
    }

    // ---- where and when ----------------------------------------------------------------------------------------------

    @Test
    void everyScrapIsAFunctionOfTheSeedOnly() {
        Papelitos.Scrap a = new Papelitos.Scrap();
        Papelitos.Scrap b = new Papelitos.Scrap();
        for (int i = 0; i < 50; i++) {
            Papelitos.piece(77L, 3, i, 52.5, 34, a);
            Papelitos.piece(77L, 3, i, 52.5, 34, b);
            assertEquals(a.sx, b.sx);
            assertEquals(a.lx, b.lx);
            assertEquals(a.ly, b.ly);
            assertEquals(a.life, b.life);
            assertEquals(a.kind, b.kind);
            Papelitos.at(a, 20);
            Papelitos.at(b, 20);
            assertEquals(a.x, b.x);
            assertEquals(a.alpha, b.alpha);
        }
        Papelitos.piece(78L, 3, 0, 52.5, 34, b);
        Papelitos.piece(77L, 3, 0, 52.5, 34, a);
        assertTrue(a.lx != b.lx || a.ly != b.ly, "another seed throws another shower");
    }

    @Test
    void theShowerStartsAtTheHomeEndAndSettlesAroundIt() {
        Papelitos.Scrap s = new Papelitos.Scrap();
        double hl = 52.5;
        double hw = 34;
        boolean[] kinds = new boolean[3];
        for (int i = 0; i < 600; i++) {
            Papelitos.piece(5L, 1, i, hl, hw, s);
            assertTrue(s.sx < -hl, "thrown from behind the home goal line: " + s.sx);
            assertTrue(s.lx >= -hl - 3.6 && s.lx <= -hl + 28, "lands near the home end: " + s.lx);
            assertTrue(Math.abs(s.ly) <= hw + 3.8 + 1e-9, "lands on the pitch edge or the track: " + s.ly);
            assertTrue(s.delay >= 0 && s.delay <= Papelitos.THROW_SPREAD_S);
            kinds[s.kind] = true;
        }
        assertTrue(kinds[Papelitos.KIND_WHITE] && kinds[Papelitos.KIND_HOME] && kinds[Papelitos.KIND_CELESTE]);
    }

    @Test
    void aScrapFallsThenLiesThenThinsAway() {
        Papelitos.Scrap s = new Papelitos.Scrap();
        Papelitos.piece(9L, 2, 4, 52.5, 34, s);
        Papelitos.at(s, s.delay - 0.01);
        assertEquals(0, s.alpha, "not thrown yet");
        Papelitos.at(s, s.delay + s.fall * 0.5);
        assertTrue(s.alpha > 0 && !s.landed && s.z > 0, "in the air");
        Papelitos.at(s, s.delay + s.fall + 1);
        assertTrue(s.landed && s.z == 0 && s.alpha == 1, "on the ground");
        assertEquals(s.lx, s.x);
        Papelitos.at(s, s.delay + s.fall + s.life + Papelitos.FADE_S / 2);
        assertTrue(s.landed && s.alpha > 0 && s.alpha < 1, "fading");
        Papelitos.at(s, s.delay + s.fall + s.life + Papelitos.FADE_S + 0.1);
        assertEquals(0, s.alpha, "gone");
        assertTrue(Papelitos.lastsS() >= s.delay + s.fall + s.life + Papelitos.FADE_S);
    }

    @Test
    void thePaperStaysAWhileAndThinsOverMinutes() {
        Papelitos.Scrap s = new Papelitos.Scrap();
        int n = 400;
        int[] lying = new int[5];
        double[] ages = { 15, 60, 120, 200, 300 };
        for (int i = 0; i < n; i++) {
            Papelitos.piece(31L, 1, i, 52.5, 34, s);
            for (int k = 0; k < ages.length; k++) {
                Papelitos.at(s, ages[k]);
                if (s.alpha > 0 && s.landed) {
                    lying[k]++;
                }
            }
        }
        assertEquals(n, lying[0], "all down by 15 s... or still falling");
        for (int k = 1; k < lying.length; k++) {
            assertTrue(lying[k] <= lying[k - 1], "never more later: " + k);
        }
        assertTrue(lying[1] > n * 0.9, "a minute on, nearly all still lie");
        assertTrue(lying[3] < lying[1] && lying[3] > 0, "a few minutes on, fewer but some");
        assertEquals(0, lying[4], "five minutes on, gone");
    }

    // ---- the pass: which goals shower ---------------------------------------------------------------------------------

    private static ViewFrame frame(String region, String country, LocalDate day, String quality) {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(quality);
        ViewFrame f = new ViewFrame(q);
        f.setAtmosphere(AtmosphereContext.plain(day, KO, region, "league"), ERA);
        f.setGroundCountry(country);
        return f;
    }

    private static int showers(ViewFrame f, Team side) {
        Papelitos model = Papelitos.create();
        PapelitosPass.Ground g = new PapelitosPass.Ground(f, model);
        f.begin(1.0, 0, 1);
        f.setMatchState(0.4, 1, side == Team.HOME ? 1 : 0, side == Team.HOME ? 0 : 1, false);
        f.moment().onEvent(new MatchEvent(5L, 12, MatchEventType.GOAL, side, MatchEvent.ref(side.ordinal(), 9), -1, 40.0,
                0.0, 0), f.viewSeconds(), null);
        g.draw(null);
        g.draw(null);
        return model.showers().size();
    }

    @Test
    void aHomeGoalInArgentinaShowersAndAnAwayGoalDoesNot() {
        assertEquals(1, showers(frame("england", "argentina", DAY, "high"), Team.HOME), "the watch screen's region stays england");
        assertEquals(1, showers(frame("argentina", null, DAY, "high"), Team.HOME), "or the context's own region");
        assertEquals(0, showers(frame("england", "argentina", DAY, "high"), Team.AWAY));
    }

    @Test
    void englandAndTheYearsBeforeTheEraGetNone() {
        assertEquals(0, showers(frame("england", "england", DAY, "high"), Team.HOME));
        assertEquals(0, showers(frame("england", null, DAY, "high"), Team.HOME));
        assertEquals(0, showers(frame("england", "argentina", LocalDate.of(1930, 5, 1), "high"), Team.HOME));
        ViewFrame noContext = new ViewFrame(GraphicsQuality.load());
        assertEquals(0, showers(noContext, Team.HOME));
    }

    @Test
    void lowQualityThrowsNoPaperAndNeutralGroundsHaveNoHomeEnd() {
        assertEquals(0, showers(frame("england", "argentina", DAY, "low"), Team.HOME));
        ViewFrame neutral = frame("england", "argentina", DAY, "high");
        neutral.setCrowdNeutral(true);
        assertEquals(0, showers(neutral, Team.HOME));
    }

    @Test
    void theShowerSizeRespectsTheLevelsCap() {
        for (String level : new String[] { "medium", "high", "ultra" }) {
            ViewFrame f = frame("england", "argentina", DAY, level);
            Papelitos model = Papelitos.create();
            PapelitosPass.Ground g = new PapelitosPass.Ground(f, model);
            f.begin(1.0, 0, 1);
            f.moment().onEvent(new MatchEvent(5L, 12, MatchEventType.GOAL, Team.HOME, MatchEvent.ref(0, 9), -1, 40.0, 0.0, 0),
                    f.viewSeconds(), null);
            g.draw(null);
            double cap = f.quality().knob("particles", "cap");
            assertEquals(1, model.showers().size(), level);
            int n = model.showers().get(0).count();
            assertTrue(n > 0 && n <= Papelitos.liveBudget(cap), level + " " + n);
            assertTrue(n <= cap * 0.25, level);
        }
    }

    @Test
    void theSameGoalLogsTheSameShowerTwice() {
        Papelitos[] m = new Papelitos[2];
        for (int r = 0; r < 2; r++) {
            ViewFrame f = frame("england", "argentina", DAY, "high");
            m[r] = Papelitos.create();
            PapelitosPass.Ground g = new PapelitosPass.Ground(f, m[r]);
            f.begin(1.0, 0, 1);
            f.setMatchState(0.9, 2, 1, 1, false);
            f.moment().onEvent(new MatchEvent(5L, 80, MatchEventType.GOAL, Team.HOME, MatchEvent.ref(0, 9), -1, 40.0, 0.0, 0),
                    f.viewSeconds(), null);
            g.draw(null);
        }
        assertEquals(m[0].showers(), m[1].showers());
        assertTrue(m[0].showers().get(0).count() > Papelitos.pieces(2000, 1, false, 1) * 0.5, "a late equaliser is a big goal");
    }

    @Test
    void theCountryComesFromNothingWithNoData() {
        assertNull(MatchViewer.countryOf(null));
        assertFalse(AtmosphereContext.plain(DAY, KO, "england", "league").eventKinds().isEmpty());
    }
}
