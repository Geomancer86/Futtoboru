package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-TAC66AI-B (D86/D31, REV-TAC66-AI cards 02, 03, 06, 09): an AI side reshapes by the match's situation (seeded,
 * modern sheet only); roles follow the manager trait; era shapes come from the data (a sweeper only where it is
 * offered); an AI club names its 1965-66 injury substitute in a career's League match; the AI book tightens when a man
 * is off with no substitute left.
 */
class FixTac66AiBTests {

    private static final LocalDateTime D1965 = LocalDateTime.of(1965, 10, 2, 15, 0);
    private static final LocalDateTime D1966 = LocalDateTime.of(1966, 10, 1, 15, 0);
    private static final LocalDateTime D1890 = LocalDateTime.of(1890, 10, 4, 15, 0);

    // ------------------------------------------------------------------------------------------ TAC66AI-02

    @Test
    void aCautiousSideAwayAtAStrongerSideDropsAForwardAndNotOnTheOldSheet() {
        int moved = 0;
        for (int i = 0; i < 12; i++) {
            String id = "reshape-" + i;
            TeamShape plain = choose(club(100 + i, id, "england", "cautious", 11f), null, null, D1966, null);
            Club strong = club(500 + i, "strong-" + i, "england", null, 20f);
            TeamShape wary = choose(club(200 + i, id, "england", "cautious", 11f), strong, false, D1966, null);
            assertTrue(AiTactics.defensiveness(wary) >= AiTactics.defensiveness(plain), plain + " -> " + wary);
            moved += AiTactics.defensiveness(wary) > AiTactics.defensiveness(plain) ? 1 : 0;
            // the same club, the same match: the same shape (seeded)
            RandomSource rng = RandomSource.seeded(66L + i);
            assertEquals(choose(club(300 + i, id, "england", "cautious", 11f), strong, false, D1966, rng),
                    choose(club(301 + i, id, "england", "cautious", 11f), strong, false, D1966,
                            RandomSource.seeded(66L + i)));
        }
        assertTrue(moved >= 6, "most cautious sides away at a much stronger side go more defensive: " + moved);

        // at home against a much weaker side an attacking manager never goes more defensive
        for (int i = 0; i < 6; i++) {
            String id = "bold-" + i;
            TeamShape plain = choose(club(700 + i, id, "england", "attacking", 16f), null, null, D1966, null);
            TeamShape bold = choose(club(800 + i, id, "england", "attacking", 16f),
                    club(900 + i, "weak-" + i, "england", null, 8f), true, D1966, null);
            assertTrue(AiTactics.defensiveness(bold) <= AiTactics.defensiveness(plain), plain + " -> " + bold);
        }

        // the old sheet never reshapes by situation
        Map<TeamShape, Double> strengths = new EnumMap<>(TeamShape.class);
        strengths.put(TeamShape.TWO_THREE_FIVE, 10.0);
        strengths.put(TeamShape.TWO_TWO_SIX, 10.0);
        Club wary = club(1000, "old", "england", "cautious", 11f);
        assertEquals(TeamShape.TWO_THREE_FIVE, AiTactics.situationalShape(null, wary,
                club(1001, "old-strong", "england", null, 20f), false, D1890, TeamShape.TWO_THREE_FIVE, strengths,
                1890, "england", "cautious", null));
    }

    @Test
    void theCautionReadsStrengthVenueFormAndTrait() {
        AiLeanings.Reshape r = AiLeanings.loadDefault().reshape();
        assertNotNull(r, "leanings.json carries the reshape weights");
        assertEquals(0, AiTactics.caution(r, 10, 10, null, null, null), 1e-9);
        assertEquals(r.away(), AiTactics.caution(r, 10, 10, false, null, null), 1e-9);
        assertEquals(-r.away(), AiTactics.caution(r, 10, 10, true, null, null), 1e-9);
        assertTrue(AiTactics.caution(r, 10, 12, null, null, null) > 0, "a stronger opponent");
        assertTrue(AiTactics.caution(r, 10, 10, null, 0.0, null) > 0, "a poor run");
        assertTrue(AiTactics.caution(r, 10, 10, null, 1.0, null) < 0, "a good run");
        assertTrue(AiTactics.caution(r, 10, 10, null, null, "cautious") > 0);
        assertTrue(AiTactics.caution(r, 10, 10, null, null, "attacking") < 0);
        assertEquals(0, AiTactics.defensiveness(TeamShape.FOUR_TWO_FOUR));
        assertEquals(1, AiTactics.defensiveness(TeamShape.FOUR_THREE_THREE));
        assertEquals(2, AiTactics.defensiveness(TeamShape.FOUR_FOUR_TWO));
        assertEquals(3, AiTactics.defensiveness(TeamShape.CATENACCIO));
    }

    // ------------------------------------------------------------------------------------------ TAC66AI-03

    @Test
    void aSweeperOnlyWhereTheEraDataOffersOne() {
        boolean italySweeper = false;
        for (int i = 0; i < 16; i++) {
            Club strong = club(1500 + i, "strong-it-" + i, "england", null, 20f);
            TeamShape en = choose(withSweeper(club(1100 + i, "en-" + i, "england", "cautious", 11f)), strong, false,
                    D1965, null);
            assertFalse(en == TeamShape.CATENACCIO || en == TeamShape.ONE_THREE_THREE_THREE
                    || en == TeamShape.FOUR_FOUR_TWO, "England 1965-66 offers neither a sweeper nor the 4-4-2: " + en);
            TeamShape it = choose(withSweeper(club(1200 + i, "it-" + i, "italy", "cautious", 11f)), strong, false,
                    D1965, null);
            italySweeper |= it == TeamShape.CATENACCIO || it == TeamShape.ONE_THREE_THREE_THREE;
        }
        assertTrue(italySweeper, "Italy's data offers catenaccio from 1960: a wary side may play a sweeper");
    }

    @Test
    void aRoleNeedsTheSkillAndAManagerWhoAsksForIt() {
        // a fair ball-winner (15) is named by a cautious manager, not by one who does not ask for him
        Club cautious = club(1300, "roles-c", "england", "cautious", 12f);
        ballWinner(cautious, 15f);
        assertTrue(roles(cautious).contains("ball-winner"), roles(cautious).toString());
        Club attacking = club(1301, "roles-a", "england", "attacking", 12f);
        ballWinner(attacking, 15f);
        assertFalse(roles(attacking).contains("ball-winner"), roles(attacking).toString());
        // a man who plainly is one (19) is named by any manager
        Club plain = club(1302, "roles-p", "england", "attacking", 12f);
        ballWinner(plain, 19f);
        assertTrue(roles(plain).contains("ball-winner"), roles(plain).toString());
        AiLeanings.RoleRule rule = AiLeanings.loadDefault().roleRules().stream()
                .filter(r -> r.role().equals("ball-winner")).findFirst().orElseThrow();
        assertTrue(rule.minFor(null) > rule.minFor("cautious"), "no trait known: the higher bar");
    }

    // ------------------------------------------------------------------------------------------ TAC66AI-06

    @Test
    void anAiClubNamesItsInjurySubstituteForALeagueMatchOf1965() {
        Club home = club(1400, "sub-home", "england", null, 12f);
        Club away = club(1401, "sub-away", "england", null, 12f);
        SaveGame game = new SaveGame();
        game.setAllClubs(new ArrayList<>(List.of(home, away)));
        Competition league = new Competition();
        league.setId(77L);
        league.setDataId("football-league");
        game.setAllLeagues(new ArrayList<>(List.of(league)));
        AiTactics.ensure(home, D1965, ClubIdentities.loadDefault());
        Match m = new Match();
        m.setId(9L);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(D1965);
        m.setCompetitionId(77L);
        TeamSheet frozen = TeamSheets.kickOff(m, home, true, game, RandomSource.seeded(1965L));
        assertEquals(1, frozen.benchCount(), "the 1965-66 League names one substitute, the AI's too");
        assertFalse(frozen.isSelected(frozen.getBench().get(0)));
        var rules = EraRules.matchAt(LocalDate.of(1965, 10, 2), "football-league", "england");
        assertEquals(1, PostwarRules.substitutesNamed(rules));
        assertEquals(PostwarRules.SubstituteReason.INJURY, PostwarRules.substituteReason(rules),
                "an injured man only, as the ECS engine's trainer reads it");
    }

    // ------------------------------------------------------------------------------------------ TAC66AI-09

    @Test
    void theAiBookTightensWhenAManIsOffWithNoSubstituteLeft() {
        TeamSheet sheet = choose(club(1600, "ten", "england", null, 12f), null, null, D1966, null, true);
        assertTrue(sheet.hasCaptainsBook(), "a modern AI side writes a book");
        boolean shortHanded = false;
        for (BookTrigger t : sheet.getCaptainsBook().getTriggers()) {
            shortHanded |= t.getWhen() == BookTrigger.When.MAN_HURT && t.getThen() == BookTrigger.Then.STEP;
        }
        assertTrue(shortHanded, "a man-down step order: " + sheet.getCaptainsBook().getTriggers());
        TeamSheet old = choose(club(1601, "ten-old", "england", null, 12f), null, null, D1890, null, true);
        assertFalse(old.hasCaptainsBook() && !old.getCaptainsBook().isEmpty(), "nothing on the old sheet");
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private static TeamShape choose(Club club, Club opponent, Boolean home, LocalDateTime day, RandomSource rng) {
        return choose(club, opponent, home, day, rng, true).getShape();
    }

    private static TeamSheet choose(Club club, Club opponent, Boolean home, LocalDateTime day, RandomSource rng,
            boolean sheet) {
        AiTactics.ensure(club, day, ClubIdentities.loadDefault());
        if (opponent != null) {
            AiTactics.ensure(opponent, day, ClubIdentities.loadDefault());
        }
        AiTactics.Choice c = AiTactics.choose(null, club, opponent, home, day, TeamSheets.available(club), null, rng);
        assertNotNull(c);
        return c.sheet();
    }

    private static java.util.Collection<String> roles(Club club) {
        TeamSheet s = choose(club, null, null, D1966, null, true);
        return s.getTactic().getRoles().values();
    }

    private static void ballWinner(Club club, float v) {
        Player p = club.getPlayers().get(5); // a wing-half
        p.setTackling(v);
        p.setStamina(v);
    }

    private static Club withSweeper(Club club) {
        club.getPlayers().add(TeamSheetTests.player(club.getId() * 100 + 50, Position.SWEEPER, 11f));
        club.getPlayers().add(TeamSheetTests.player(club.getId() * 100 + 51, Position.CENTRE_HALF, 11f));
        return club;
    }

    private static Club club(long id, String dataId, String country, String trait, float rating) {
        Club club = new Club("Club " + id);
        club.setId(id);
        club.setDataId(dataId);
        Country c = new Country();
        c.setDataId(country);
        club.setCountry(c);
        if (trait != null) {
            BoardBook board = new BoardBook();
            board.setManagerTrait(trait);
            club.setBoard(board);
        }
        Position[] squad = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.CENTRE_HALF,
                Position.CENTRE_HALF, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF,
                Position.RIGHT_WING, Position.LEFT_WING, Position.STRIKER, Position.STRIKER, Position.GOALKEEPER,
                Position.FULL_BACK, Position.CENTRE_HALF, Position.WING_HALF };
        for (Position p : squad) {
            club.getPlayers().add(TeamSheetTests.player(id * 100 + club.getPlayers().size(), p, rating));
        }
        return club;
    }
}
