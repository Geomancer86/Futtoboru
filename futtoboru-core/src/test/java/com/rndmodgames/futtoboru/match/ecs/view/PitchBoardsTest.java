package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * VIEW-ADVERTS-2: pitch-side advertising boards from the 1960s: none before the era (and none in 1888), boards in 1965
 * along both touchlines and behind both goals, gaps where the benches stand, the photographers crouch and the players
 * walk out, the same boards for the same ground and season, no brand outside its era window. Placeholder looks (D30).
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class PitchBoardsTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final double HL = 52.5;
    private static final double HW = 34.0;
    private static final Set<String> LEAGUE = Set.of("league");

    private static AtmosphereContext day(LocalDate d) {
        return new AtmosphereContext(d, LocalTime.of(15, 0), "england", LEAGUE, "anfield", null, null);
    }

    private static int boards(AtmosphereContext ctx) {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        GroundStandsTest.HashBatch hb = new GroundStandsTest.HashBatch();
        MatchViewer v = GroundStandsTest.viewer(w, hb.batch, "anfield", 9000, 10000);
        v.view().setSprites(ActorSprites.NONE);
        v.setAtmosphere(ctx, ERA);
        v.frame(1.0 / 60);
        v.frame(1.0 / 60);
        return w.engine().getSystem(PitchBoards.class).pieces() + w.engine().getSystem(PitchBoards.Near.class).pieces();
    }

    private static List<PitchBoards.Bay> allBays(List<PitchBoards.Gap> none) {
        List<PitchBoards.Bay> out = new ArrayList<>();
        for (PitchBoards.Side s : PitchBoards.Side.values()) {
            out.addAll(PitchBoards.bays(s, HL, HW, none));
        }
        return out;
    }

    @Test
    void noBoardsBeforeTheEraAndNoneInVictorianTimes() {
        for (LocalDate d : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1930, 1, 1), LocalDate.of(1959, 12, 31) }) {
            assertFalse(ERA.allow(PitchBoards.EFFECT, d, "england", LEAGUE).allowed(), d.toString());
        }
        assertTrue(ERA.allow(PitchBoards.EFFECT, LocalDate.of(1965, 4, 10), "england", LEAGUE).allowed());
        NoGl.install();
        try {
            assertEquals(0, boards(day(LocalDate.of(1888, 9, 8))), "1888: no boards");
            assertEquals(0, boards(day(LocalDate.of(1955, 10, 5))), "1955: stand signs but no boards");
            assertEquals(0, boards(null), "no context: none");
        } finally {
            NoGl.uninstall();
        }
    }

    @Test
    void boardsStandRoundThePitchIn1965() {
        NoGl.install();
        try {
            int n = boards(day(LocalDate.of(1965, 10, 2)));
            assertTrue(n > 6, "boards in 1965: " + n);
            assertEquals(n, boards(day(LocalDate.of(1965, 10, 2))), "same ground and season, same boards");
        } finally {
            NoGl.uninstall();
        }
    }

    @Test
    void everySideOfThePitchHasBays() {
        for (PitchBoards.Side s : PitchBoards.Side.values()) {
            assertTrue(PitchBoards.bays(s, HL, HW, List.of()).size() >= 4, s.toString());
        }
        // far and near are the two touchlines, west and east are behind the goals
        assertTrue(PitchBoards.line(PitchBoards.Side.FAR, HL, HW) > HW);
        assertTrue(PitchBoards.line(PitchBoards.Side.NEAR, HL, HW) < -HW);
        assertTrue(PitchBoards.line(PitchBoards.Side.WEST, HL, HW) < -HL);
        assertTrue(PitchBoards.line(PitchBoards.Side.EAST, HL, HW) > HL);
    }

    @Test
    void gapsAtTheBenchesThePhotographersAndTheTunnel() {
        double bench0 = SubstitutionLife.benchCentre(0, HL);
        double bench1 = SubstitutionLife.benchCentre(1, HL);
        int[] places = { 5, 5 };
        double[] door = { -0.42 * HL, HW + 1.5 }; // the stock spot on the far touchline
        // benches: the near run has no bay across either bench, the far run keeps its bays
        List<PitchBoards.Gap> near = PitchBoards.gaps(PitchBoards.Side.NEAR, HL, HW, places, door, 4);
        assertEquals(2, near.size());
        for (PitchBoards.Bay b : PitchBoards.bays(PitchBoards.Side.NEAR, HL, HW, near)) {
            assertFalse(b.from() < bench0 + 2 && b.to() > bench0 - 2, "bay over the home bench at " + b.mid());
            assertFalse(b.from() < bench1 + 2 && b.to() > bench1 - 2, "bay over the away bench at " + b.mid());
        }
        assertTrue(PitchBoards.bays(PitchBoards.Side.NEAR, HL, HW, near).size()
                < PitchBoards.bays(PitchBoards.Side.NEAR, HL, HW, List.of()).size(), "the gaps took bays");
        assertTrue(PitchBoards.gaps(PitchBoards.Side.NEAR, HL, HW, new int[] { 0, 0 }, door, 4).isEmpty(),
                "no bench named, no bench gap");
        // tunnel: the far run opens at the door, the near run does not
        List<PitchBoards.Gap> far = PitchBoards.gaps(PitchBoards.Side.FAR, HL, HW, places, door, 4);
        assertEquals(1, far.size());
        for (PitchBoards.Bay b : PitchBoards.bays(PitchBoards.Side.FAR, HL, HW, far)) {
            assertFalse(b.from() < door[0] + 3.5 && b.to() > door[0] - 3.5, "bay in the tunnel mouth at " + b.mid());
        }
        assertTrue(PitchBoards.bays(PitchBoards.Side.FAR, HL, HW, far).size()
                < PitchBoards.bays(PitchBoards.Side.FAR, HL, HW, List.of()).size());
        // photographers: both goal runs open in the middle, wider with more men; no men, no gap
        List<PitchBoards.Gap> west = PitchBoards.gaps(PitchBoards.Side.WEST, HL, HW, places, door, 4);
        assertEquals(1, west.size());
        double half = (4 - 1) / 2.0 * PressPhotographers.STEP_M;
        for (PitchBoards.Bay b : PitchBoards.bays(PitchBoards.Side.WEST, HL, HW, west)) {
            assertFalse(b.from() < half && b.to() > -half, "bay behind the photographers at " + b.mid());
        }
        assertTrue(PitchBoards.gaps(PitchBoards.Side.EAST, HL, HW, places, door, 0).isEmpty());
        assertTrue(PitchBoards.gaps(PitchBoards.Side.EAST, HL, HW, places, door, 6).get(0).to()
                > west.get(0).to(), "more men, a wider gap");
        // a pavilion door behind a goal opens that goal's run
        List<PitchBoards.Gap> end = PitchBoards.gaps(PitchBoards.Side.EAST, HL, HW, places,
                new double[] { HL + 1.5, 5 }, 0);
        assertEquals(1, end.size());
        assertEquals(5, (end.get(0).from() + end.get(0).to()) / 2, 1e-9);
    }

    @Test
    void theSameGroundAndSeasonGiveTheSameBoardsAndAnotherGroundDiffers() {
        List<PitchBoards.Bay> bays = allBays(List.of());
        int differ = 0;
        for (PitchBoards.Bay b : bays) {
            GroundAdverts.Sign a = PitchBoards.sign(77L, 1965, b, 1.0);
            GroundAdverts.Sign again = PitchBoards.sign(77L, 1965, b, 1.0);
            assertNotNull(a);
            assertEquals(a, again);
            GroundAdverts.Sign other = PitchBoards.sign(78L, 1965, b, 1.0);
            if (!a.equals(other)) {
                differ++;
            }
        }
        assertTrue(differ > bays.size() / 4, "grounds differ: " + differ + "/" + bays.size());
        assertNull(PitchBoards.sign(77L, 1965, bays.get(0), 0.0), "a share of 0 hangs nothing");
    }

    @Test
    void gapsDoNotReshuffleTheBrandsOfTheBaysThatRemain() {
        List<PitchBoards.Bay> all = PitchBoards.bays(PitchBoards.Side.NEAR, HL, HW, List.of());
        List<PitchBoards.Gap> gaps = PitchBoards.gaps(PitchBoards.Side.NEAR, HL, HW, new int[] { 6, 6 }, null, 0);
        for (PitchBoards.Bay b : PitchBoards.bays(PitchBoards.Side.NEAR, HL, HW, gaps)) {
            PitchBoards.Bay same = all.stream().filter(x -> x.index() == b.index()).findFirst().orElseThrow();
            assertEquals(PitchBoards.sign(5L, 1970, same, 1.0), PitchBoards.sign(5L, 1970, b, 1.0));
        }
    }

    @Test
    void noAnachronismsOnTheBoards() {
        for (int season = 1960; season <= 2010; season++) {
            for (PitchBoards.Bay b : allBays(List.of())) {
                GroundAdverts.Sign s = PitchBoards.sign(31L, season, b, 1.0);
                assertNotNull(s, season + " " + b);
                assertTrue(s.brand().coversYear(season) && s.brand().coversYear(season + 1), s.brand().id() + " in " + season);
                assertTrue(s.brand().sites().contains(GroundAdverts.Site.HOARDING));
            }
        }
    }

    @Test
    void aBayTooShortForTheNameIsAPlainPanel() {
        int w = PixelFont.width("SILVER ROOK CIGARETTES");
        assertEquals(0, GroundAdverts.fitScale(w, w - 3, 12), "no lettering fits: plain colour panel");
        assertTrue(GroundAdverts.fitScale(PixelFont.width("CORVID LAGER"), 200, 12) >= 1, "lettering fits a long board");
    }
}
