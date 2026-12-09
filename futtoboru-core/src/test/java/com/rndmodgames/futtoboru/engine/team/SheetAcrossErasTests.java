package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;

/**
 * TAC65-04 (START_1965.md §5, "the sheet across eras"): a man's season position fits the nearest v2 place, AI
 * committees pick only the shapes their era offers (producer Q3), careers before 1958 pick exactly as before, and the
 * match compile reads the club's country gates.
 */
class SheetAcrossErasTests {

    private static final Set<TeamShape> OLD = Set.of(TeamShape.TWO_THREE_FIVE, TeamShape.TWO_TWO_SIX,
            TeamShape.ONE_TWO_SEVEN, TeamShape.ONE_THREE_SIX);

    /** A 1925 club: a 2-3-5 first eleven rated 12, reserves a little weaker (a full back at 11). */
    private static Club club1925(long id, String country) {
        Club club = new Club("Club " + id);
        club.setId(id);
        if (country != null) {
            Country c = new Country();
            c.setDataId(country);
            club.setCountry(c);
        }
        Position[] first = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
        for (int i = 0; i < first.length; i++) {
            club.getPlayers().add(TeamSheetTests.player(id * 100 + i, first[i], 12f));
        }
        club.getPlayers().add(TeamSheetTests.player(id * 100 + 11, Position.GOALKEEPER, 9f));
        club.getPlayers().add(TeamSheetTests.player(id * 100 + 12, Position.FULL_BACK, 11f));
        club.getPlayers().add(TeamSheetTests.player(id * 100 + 13, Position.CENTRE_FORWARD, 9f));
        return club;
    }

    @Test
    void aManFitsTheNearestNewPlaceAndAFullBackAtCentreHalfIsOutOfPosition() {
        assertTrue(Position.HALF_BACK.fits(Position.WING_HALF));
        assertTrue(Position.WING_HALF.fits(Position.HALF_BACK));
        assertTrue(Position.CENTRE_FORWARD.fits(Position.STRIKER));
        assertFalse(Position.FULL_BACK.fits(Position.CENTRE_HALF));
        assertFalse(Position.INSIDE_RIGHT.fits(Position.STRIKER));
        assertFalse(Position.HALF_BACK.fits(Position.CENTRE_HALF));
        assertEquals(1.0, TeamRatings.fit(Position.HALF_BACK, Position.WING_HALF));
        assertEquals(1.0, TeamRatings.fit(Position.CENTRE_FORWARD, Position.STRIKER));
        assertEquals(0.93, TeamRatings.fit(Position.FULL_BACK, Position.CENTRE_HALF), 1e-9, "the same-line penalty");
        Player back = TeamSheetTests.player(1, Position.FULL_BACK, 12f);
        Player half = TeamSheetTests.player(2, Position.HALF_BACK, 12f);
        assertTrue(TeamRatings.outOfPosition(back, Position.CENTRE_HALF));
        assertFalse(TeamRatings.outOfPosition(half, Position.WING_HALF));
        assertEquals(Cohesion.SAME_LINE_FIT, Cohesion.fit(back, Position.CENTRE_HALF), 1e-9);
        assertEquals(1.0, Cohesion.fit(half, Position.WING_HALF), 1e-9);
        // the 1888 places alone: plain equality, as before
        for (Position a : Position.values()) {
            for (Position b : Position.values()) {
                if (!a.isV2() && !b.isV2()) {
                    assertEquals(a == b, a.fits(b), a + " in " + b);
                }
            }
        }
    }

    @Test
    void a1925SquadFillsAFourTwoFourSensibly() {
        Club club = club1925(1, "england");
        TeamSheet sheet = TeamSelector.pick(club.getId(), TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION,
                TeamSheets.available(club), null);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        assertEquals(TeamShape.SLOTS, sheet.selectedCount());
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = squad.get(sheet.getPlayerId(s));
            Position place = sheet.position(s);
            assertNotNull(p, "place " + s);
            switch (place) {
            case GOALKEEPER, FULL_BACK, RIGHT_WING, LEFT_WING -> assertEquals(place, p.getPosition(), "place " + s);
            case WING_HALF -> assertEquals(Position.HALF_BACK, p.getPosition(), "a half-back is a wing-half");
            case CENTRE_HALF -> assertTrue(p.getPosition().getLine() == Position.Line.BACK
                    || p.getPosition().getLine() == Position.Line.HALF, "a back or a half at centre-half: " + p.getPosition());
            case STRIKER -> assertEquals(Position.Line.FORWARD, p.getPosition().getLine(), "a forward up front");
            default -> throw new AssertionError(place);
            }
        }
        assertTrue(sheet.isSelected(108L), "the centre-forward leads the line as a striker");
        TeamSheets.Check check = TeamSheets.check(sheet, club);
        for (int s : check.outOfPosition()) {
            assertNotEquals(Position.WING_HALF, sheet.position(s), "no wing-half out of position");
        }
        // the reserve full back at centre-half carries the TAC-07 penalty: out of position, not in his own place
        int ch = sheet.slotOf(112L);
        assertTrue(ch >= 0 && sheet.position(ch) == Position.CENTRE_HALF, "the spare full back plays centre-half");
        assertTrue(check.outOfPosition().contains(ch));
    }

    @Test
    void aCommitteeOf1965PicksOnlyTheEraShapesNeverATwoThreeFive() {
        for (long id = 1; id <= 6; id++) {
            Club club = club1925(id, "england");
            List<Player> fit = TeamSheets.available(club);
            Map<Long, Double> form = TeamSelector.form(fit, RandomSource.seeded(1965L + id));
            TeamSheet s65 = TeamSelector.bestSheet(club.getId(), fit, form, 1965, "england");
            assertTrue(Set.of(TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE).contains(s65.getShape()),
                    "1965 England: " + s65.getShape().label());
            TeamSheet s66 = TeamSelector.bestSheet(club.getId(), fit, form, 1966, "england");
            assertTrue(s66.getShape().modern() && s66.getShape() != TeamShape.CATENACCIO, s66.getShape().label());
        }
        assertEquals(List.of(TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE),
                TacticEra.committeeShapes(1965, "england"));
        assertEquals(List.of(TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE, TeamShape.FOUR_FOUR_TWO),
                TacticEra.committeeShapes(1966, "england"));
        assertTrue(TacticEra.committeeShapes(1960, "italy").contains(TeamShape.CATENACCIO));
    }

    @Test
    void anAiClubOf1965HasAnEraIdentityAndReshapesAwayFromATwoThreeFive() {
        LocalDateTime day = LocalDateTime.of(1965, 9, 4, 15, 0);
        Club club = club1925(7, "england");
        Tactic identity = AiTactics.ensure(club, day, null);
        assertTrue(identity.getShape().modern(), "derived identity " + identity.getShape().label());
        AiTactics.Choice choice = AiTactics.choose(null, club, null, day, TeamSheets.available(club), null, null);
        assertFalse(OLD.contains(choice.sheet().getShape()), choice.sheet().getShape().label());

        // a 2-3-5 identity (a sourced one, an old save) is not played on a 1965 sheet
        Club old = club1925(8, "england");
        AiTactics.ensure(old, LocalDateTime.of(1888, 9, 8, 15, 0), null);
        assertEquals(TeamShape.TWO_THREE_FIVE, AiTactics.identity(old).getShape());
        for (int week = 0; week < 10; week++) {
            AiTactics.Choice c = AiTactics.choose(null, old, null, day.plusWeeks(week), TeamSheets.available(old),
                    TeamSelector.form(TeamSheets.available(old), RandomSource.seeded(week)), null);
            assertTrue(TacticEra.committeeShapes(1965, "england").contains(c.sheet().getShape()),
                    c.sheet().getShape().label());
        }
        // a W-M identity is a holdover: kept
        Club wm = club1925(9, "england");
        AiTactics.ensure(wm, LocalDateTime.of(1930, 9, 8, 15, 0), null);
        AiTactics.identity(wm).setShape(TeamShape.W_M);
        AiTactics.Choice w = AiTactics.choose(null, wm, null, day, TeamSheets.available(wm), null, null);
        assertTrue(w.sheet().getShape() == TeamShape.W_M || w.sheet().getShape().modern(), w.sheet().getShape().label());
        assertTrue(AiTactics.baseKept(TeamShape.W_M, 1965, "england"));
        assertFalse(AiTactics.baseKept(TeamShape.TWO_THREE_FIVE, 1965, "england"));
    }

    /** The committee's pick as it was before TAC65-04 (usualPick shapes, the 2-3-5 with the margin). */
    private static TeamSheet oldBestSheet(Long clubId, List<Player> available, Map<Long, Double> form) {
        Map<Long, Player> squad = new HashMap<>();
        for (Player p : available) {
            squad.put(p.getId(), p);
        }
        TeamSheet best = null;
        double bestOverall = -1;
        for (TeamShape shape : TeamShape.values()) {
            if (!shape.usualPick()) {
                continue;
            }
            TeamSheet sheet = TeamSelector.pick(clubId, shape, ClubStyle.COMBINATION, available, form);
            sheet.setStyle(TeamStrength.bestStyle(sheet, squad));
            double overall = TeamStrength.of(sheet, squad).overall();
            if (shape == TeamShape.TWO_THREE_FIVE) {
                overall *= 1 + TeamSelector.USUAL_SHAPE_MARGIN;
            }
            if (overall > bestOverall + 1e-9) {
                best = sheet;
                bestOverall = overall;
            }
        }
        return best;
    }

    @Test
    void picksBefore1958AreIdenticalOnASeededSample() {
        RandomSource root = RandomSource.seeded(1888L);
        for (long id = 1; id <= 40; id++) {
            // random squads: positions and ratings from the seed, so the shapes compete
            Club club = new Club("Seeded " + id);
            club.setId(id);
            RandomSource r = root.fork("club:" + id);
            List<Position> old = new ArrayList<>();
            for (Position p : Position.values()) {
                if (!p.isV2()) {
                    old.add(p);
                }
            }
            for (int i = 0; i < 16; i++) {
                Position pos = i == 0 ? Position.GOALKEEPER : old.get(1 + r.nextInt(old.size() - 1));
                club.getPlayers().add(TeamSheetTests.player(id * 100 + i, pos, 8f + r.nextInt(9)));
            }
            List<Player> fit = TeamSheets.available(club);
            Map<Long, Double> form = TeamSelector.form(fit, r.fork("form"));
            TeamSheet before = oldBestSheet(club.getId(), fit, form);
            for (int season : new int[] { 1888, 1900, 1925, 1926, 1950, 1957 }) {
                for (String country : new String[] { null, "england", "italy" }) {
                    TeamSheet now = TeamSelector.bestSheet(club.getId(), fit, form, season, country);
                    assertEquals(before.getShape(), now.getShape(), id + " " + season + " " + country);
                    assertEquals(before.getStyle(), now.getStyle());
                    assertEquals(before.selectedIds(), now.selectedIds());
                    assertEquals(before.getCaptainId(), now.getCaptainId());
                }
            }
            assertEquals(before.selectedIds(), TeamSelector.bestSheet(club.getId(), fit, form).selectedIds());
        }
        // the reshape rule of an old-era committee: every shape the laws allow (as ERA-25 had it), no 1958-70 shape
        for (int season = 1888; season <= 1957; season++) {
            for (TeamShape shape : TeamShape.values()) {
                boolean was = !shape.modern() && TacticEra.shapePlayed(shape, season, false) == shape;
                assertEquals(was, AiTactics.reshapeCandidate(shape, season, "england"), season + " " + shape);
                assertTrue(AiTactics.baseKept(shape, season, "england"));
            }
        }
    }

    @Test
    void theMatchCompileReadsTheClubsCountryGates() {
        Tactic bolt = new Tactic("t", "Bolt", TeamShape.CATENACCIO, null);
        TacticEffect general = TacticCompiler.compile(bolt, TacticContext.neutral(1962));
        TacticEffect italy = TacticCompiler.compile(bolt, TacticContext.neutral(1962).withCountry("italy"));
        assertFalse(general.fallbacks().isEmpty(), "catenaccio is not offered in 1962 in general");
        assertTrue(italy.fallbacks().isEmpty(), "Italy has it from 1960");
        Club inter = club1925(10, "italy");
        assertEquals("italy", TacticContext.neutral(1962).withCountryOf(inter).country());
        assertEquals("italy", TacticContext.neutral(1962).withCountryOf(inter).withAnachronism(false).country(),
                "the country survives the other hooks");
    }
}
