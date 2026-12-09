package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;

/** TAC65-03 (START_1965.md §5): era gates of the 1958-70 shapes by season and country, and their instant effect. */
class TacticEra65Test {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final List<TeamShape> OLD = List.of(TeamShape.TWO_THREE_FIVE, TeamShape.TWO_TWO_SIX,
            TeamShape.ONE_TWO_SEVEN, TeamShape.ONE_THREE_SIX);
    private static final String[] COUNTRIES = {null, "england", "scotland", "argentina", "italy", "brazil"};

    private static List<TeamShape> offered(int season, String country) {
        return Arrays.asList(TacticEra.shapesOffered(season, country, false, TeamShape.TWO_THREE_FIVE));
    }

    private static List<TeamShape> with(List<TeamShape> base, TeamShape... more) {
        List<TeamShape> out = new ArrayList<>(base);
        out.addAll(List.of(more));
        return out;
    }

    @Test
    void from1888To1957TheOffersAreUnchangedInEveryCountry() {
        for (int season : new int[] {1888, 1891, 1900, 1913, 1925, 1926, 1930, 1946, 1950, 1955, 1957}) {
            List<TeamShape> expected = season >= 1926 ? with(OLD, TeamShape.W_M) : OLD;
            for (String country : COUNTRIES) {
                assertEquals(expected, offered(season, country), season + " " + country);
            }
            assertEquals(expected, Arrays.asList(TacticEra.shapesOffered(season, false, TeamShape.TWO_THREE_FIVE)),
                    season + " (no country)");
        }
    }

    @Test
    void england1965OffersTheFourTwoFourAndFourThreeThreeAndThe1966SeasonAddsTheFourFourTwo() {
        List<TeamShape> old = with(OLD, TeamShape.W_M);
        assertEquals(with(old, TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE), offered(1958, "england"));
        assertEquals(with(old, TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE), offered(1965, "england"));
        assertEquals(with(old, TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE, TeamShape.FOUR_FOUR_TWO),
                offered(1966, "england"));
        assertEquals(with(old, TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE, TeamShape.FOUR_FOUR_TWO,
                TeamShape.CATENACCIO, TeamShape.ONE_THREE_THREE_THREE), offered(1967, "england"));
    }

    @Test
    void catenaccioComesToItalyFirst() {
        assertFalse(offered(1959, "italy").contains(TeamShape.CATENACCIO));
        assertTrue(offered(1960, "italy").contains(TeamShape.CATENACCIO));
        assertFalse(offered(1965, "england").contains(TeamShape.CATENACCIO));
        assertFalse(offered(1965, null).contains(TeamShape.CATENACCIO), "unknown country: the general date");
        assertEquals(TeamShape.CATENACCIO, TacticEra.shapePlayed(TeamShape.CATENACCIO, 1962, "italy", false));
        assertEquals(TeamShape.TWO_THREE_FIVE, TacticEra.shapePlayed(TeamShape.CATENACCIO, 1962, "england", false));
        TacticCatalogue.Step step = CAT.shapeStep(TeamShape.CATENACCIO);
        TacticEra.Check early = TacticEra.checkStep(CAT.setting(TacticCatalogue.SHAPE), step.id(), step, 1959, "italy",
                false);
        assertEquals(TacticEra.Verdict.TOO_EARLY, early.verdict());
        assertEquals(1960, early.gateSeason(), "the reason names Italy's own season");
        assertEquals(1967, TacticEra.checkStep(CAT.setting(TacticCatalogue.SHAPE), step.id(), step, 1965, "england",
                false).gateSeason());
    }

    @Test
    void theAnachronismOptionAndTheSheetsOwnShapeStillWork() {
        assertTrue(Arrays.asList(TacticEra.shapesOffered(1888, "england", true, TeamShape.TWO_THREE_FIVE))
                .containsAll(List.of(TeamShape.FOUR_FOUR_TWO, TeamShape.CATENACCIO)));
        assertTrue(Arrays.asList(TacticEra.shapesOffered(1930, "england", false, TeamShape.FOUR_FOUR_TWO))
                .contains(TeamShape.FOUR_FOUR_TWO), "a sheet never loses the shape it has");
    }

    // ------------------------------------------------------------------------------------------ instant effect

    private static TacticEffect compile(TeamShape shape, int season) {
        Tactic t = new Tactic("t", null, shape, null);
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    private static final int SEASON = 1967; // every modern shape open (no country: the general dates)

    @Test
    void fourTwoFourAttacksMoreAndConcedesMore() {
        TacticEffect base = compile(TeamShape.TWO_THREE_FIVE, SEASON);
        TacticEffect e = compile(TeamShape.FOUR_TWO_FOUR, SEASON);
        assertEquals("fourTwoFour", e.step(TacticCatalogue.SHAPE));
        assertTrue(e.attack() > base.attack() && e.defence() < base.defence(), "4-2-4: sharper, thinner");
        assertEquals("twoThreeFive", compile(TeamShape.FOUR_TWO_FOUR, 1957).step(TacticCatalogue.SHAPE));
    }

    @Test
    void fourThreeThreeIsATouchBetterBothWays() {
        TacticEffect base = compile(TeamShape.TWO_THREE_FIVE, SEASON);
        TacticEffect e = compile(TeamShape.FOUR_THREE_THREE, SEASON);
        assertEquals("fourThreeThree", e.step(TacticCatalogue.SHAPE));
        assertTrue(e.attack() > base.attack() && e.defence() > base.defence(), "4-3-3: balanced");
    }

    @Test
    void fourFourTwoDefendsMoreAndAttacksLess() {
        TacticEffect base = compile(TeamShape.TWO_THREE_FIVE, SEASON);
        TacticEffect e = compile(TeamShape.FOUR_FOUR_TWO, SEASON);
        assertEquals("fourFourTwo", e.step(TacticCatalogue.SHAPE));
        assertTrue(e.defence() > base.defence() && e.attack() < base.attack(), "4-4-2: harder to break down");
        assertEquals("twoThreeFive", compile(TeamShape.FOUR_FOUR_TWO, 1965).step(TacticCatalogue.SHAPE));
    }

    @Test
    void catenaccioDefendsMostAndScoresLeast() {
        TacticEffect base = compile(TeamShape.TWO_THREE_FIVE, SEASON);
        TacticEffect e = compile(TeamShape.CATENACCIO, SEASON);
        TacticEffect fff = compile(TeamShape.FOUR_FOUR_TWO, SEASON);
        assertEquals("catenaccio", e.step(TacticCatalogue.SHAPE));
        assertTrue(e.defence() > fff.defence() && e.attack() < fff.attack(), "the bolt: more than the 4-4-2");
        assertTrue(e.defence() > base.defence() && e.attack() < base.attack());
    }
}
