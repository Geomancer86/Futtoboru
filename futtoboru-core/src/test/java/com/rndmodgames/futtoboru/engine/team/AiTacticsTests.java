package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TAC-11: AI clubs' identities. The data loads (sourced and derived), every AI club gets its identity at the new game
 * (the player's club keeps its own), the AI keeps it match after match, counters change one small setting and only
 * with football sense, a poor run changes the passing game slowly and holds it (hysteresis), a side a man short
 * reshapes, choices are deterministic, a club without an identity keeps the committee's old rule, and the save keeps it.
 */
@Tag("slow") // new games: over 2 s cold
class AiTacticsTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 6, 15, 0);

    @Test
    void identitiesLoadSourcedAndDerived() {
        ClubIdentities ids = ClubIdentities.loadDefault();
        ClubIdentities.Identity preston = ids.of("preston-north-end");
        assertTrue(preston.sourced());
        assertEquals("combination", preston.settings().get("passing"));
        assertNotNull(preston.sourceRef());
        assertEquals("longShort", ids.of("everton").settings().get("passing"));
        assertFalse(ids.of("stoke").sourced(), "no evidence: derived from the eleven");
        assertNull(ids.of("no-such-club"));
    }

    @Test
    void everyAiClubGetsItsIdentityAndThePlayersClubKeepsItsOwn() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = club(game, "preston-north-end"); // the player's
        assertNull(preston.getIdentityTacticId(), "the player's club keeps its own tactic");
        Club everton = club(game, "everton");
        Tactic identity = AiTactics.identity(everton);
        assertNotNull(identity);
        assertEquals(ClubIdentities.SOURCED, everton.getIdentityBasis());
        assertEquals("longShort", identity.getStep(Tactic.PASSING));
        assertEquals("hustle", identity.getStep("forwards"));
        assertEquals(AiTactics.IDENTITY_ID, everton.getActiveTacticId());
        for (TeamShape shape : TeamShape.values()) {
            Tactic v = TacticLibrary.find(everton, AiTactics.variantId(shape, identity));
            if (shape == TeamShape.W_M) {
                assertNull(v, "ERA-25: no W-M variant before 1926-27");
                continue;
            }
            if (shape.modern()) {
                assertNull(v, "TAC65-03: no committee variant in a 1958-70 shape (TAC65-04/07)");
                continue;
            }
            assertNotNull(v, "a variant in " + shape);
            assertEquals("longShort", v.getStep(Tactic.PASSING));
        }
        Club stoke = club(game, "stoke");
        assertEquals(ClubIdentities.DERIVED, stoke.getIdentityBasis());
        assertNotNull(AiTactics.identity(stoke));
        Club bootle = club(game, "bootle");
        assertNull(AiTactics.identity(bootle).getStep(Tactic.PASSING), "combination is the default: stored sparse");
        assertEquals("ground", AiTactics.identity(bootle).getStep("height"));
    }

    @Test
    void theAiKeepsItsIdentityMatchAfterMatch() {
        SaveGame game = NewGameFixture.newGame(application);
        Club everton = club(game, "everton");
        Club stoke = club(game, "stoke");
        RandomSource root = RandomSource.seeded(41);
        for (int n = 0; n < 6; n++) {
            Match m = match(everton, stoke, 911_000L + n, DAY.plusWeeks(n));
            TeamSheet sheet = TeamSheets.aiPick(m, everton, game, root);
            assertEquals("longShort", sheet.getTactic().getStep(Tactic.PASSING), "match " + n);
            assertTrue(sheet.getTactic().getId().startsWith(AiTactics.IDENTITY_ID));
        }
    }

    @Test
    void countersPickOneSmallSensibleChange() {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        Tactic dribblers = new Tactic("x", null, TeamShape.TWO_THREE_FIVE, null);
        dribblers.setStep(Tactic.PASSING, "dribbling");
        Tactic mine = new Tactic(AiTactics.IDENTITY_ID, null, TeamShape.TWO_THREE_FIVE, null);
        assertEquals("closing:goToMan", AiTactics.counter(mine, dribblers, 1888, catalogue), "go to the dribbler");
        assertEquals("goToMan", mine.getStep("closing"));
        assertNull(mine.getStep(Tactic.PASSING), "never the passing game");

        Tactic passers = new Tactic("y", null, TeamShape.TWO_THREE_FIVE, null);
        Tactic second = new Tactic(AiTactics.IDENTITY_ID, null, TeamShape.TWO_THREE_FIVE, null);
        assertEquals("defence:combined", AiTactics.counter(second, passers, 1888, catalogue));

        Tactic settled = new Tactic(AiTactics.IDENTITY_ID, null, TeamShape.TWO_THREE_FIVE, null);
        settled.setStep("closing", "wait"); // the identity chose to wait: kept
        assertNull(AiTactics.counter(settled, dribblers, 1888, catalogue), "a setting the identity chose stays");
    }

    @Test
    void onlyASideWithFootballSenseCounters() {
        assertEquals(0, AiTactics.counterChance(0.2), 1e-12);
        assertEquals(1, AiTactics.counterChance(0.9), 1e-12);
        double mid = AiTactics.counterChance(0.55);
        assertTrue(mid > 0 && mid < 1);
    }

    @Test
    void aPoorRunChangesThePassingGameSlowlyWithHysteresis() {
        SaveGame game = NewGameFixture.newGame(application);
        Club bootle = club(game, "bootle"); // not in the League: the run alone decides
        Club other = club(game, "stoke");
        List<Player> fit = TeamSheets.available(bootle);
        Map<Long, Player> squad = TeamSheets.squadById(bootle);
        Tactic identity = AiTactics.identity(bootle);

        addResults(bootle, other, DAY, 4, 0, 2); // four matches: too few to judge
        assertNull(AiTactics.adaptation(game, bootle, identity, DAY.plusWeeks(10), fit, squad, 1888));
        addResults(bootle, other, DAY.plusWeeks(1), 2, 3, 1); // two wins: two in six
        assertNull(AiTactics.adaptation(game, bootle, identity, DAY.plusWeeks(10), fit, squad, 1888),
                "two wins in six is not a poor run");
        addResults(bootle, other, DAY.plusWeeks(2), 5, 0, 1); // now one win in the last six
        LocalDateTime when = DAY.plusWeeks(10);
        String next = AiTactics.adaptation(game, bootle, identity, when, fit, squad, 1888);
        assertNotNull(next, "one win in six: the club tries another passing game");
        assertNotEquals("combination", next);

        Club opponent = other;
        AiTactics.Choice choice = AiTactics.choose(game, bootle, opponent, when, fit, null, null);
        assertEquals(next, choice.newPassing());
        assertEquals(next, choice.sheet().getTactic().getStep(Tactic.PASSING));
        AiTactics.commit(bootle, choice, when);
        assertEquals(when, bootle.getIdentityChanged());
        assertEquals("combination", bootle.getIdentityGivenUp());
        assertEquals(next, AiTactics.identity(bootle).getStep(Tactic.PASSING), "the identity itself changed");

        // hysteresis: more defeats, but the new game is held for HOLD_MATCHES matches
        addResults(bootle, other, when.plusDays(1), AiTactics.HOLD_MATCHES - 1, 0, 2);
        LocalDateTime later = when.plusWeeks(AiTactics.HOLD_MATCHES + 2);
        assertNull(AiTactics.adaptation(game, bootle, AiTactics.identity(bootle), later, fit, squad, 1888),
                "held after a change");
        addResults(bootle, other, when.plusWeeks(AiTactics.HOLD_MATCHES), 1, 0, 2);
        assertNotNull(AiTactics.adaptation(game, bootle, AiTactics.identity(bootle), later, fit, squad, 1888),
                "after the hold a poor run counts again");
    }

    @Test
    void aSideAManShortReshapesAndKeepsItsBacksHome() {
        SaveGame game = NewGameFixture.newGame(application);
        Club everton = club(game, "everton");
        Club stoke = club(game, "stoke");
        List<Player> all = TeamSheets.available(everton);
        AiTactics.Choice full = AiTactics.choose(game, everton, stoke, DAY, all, null, null);
        assertNull(full.sheet().getTactic().getStep("backs"));
        List<Player> nine = new ArrayList<>(all.subList(0, 9));
        AiTactics.Choice shortSide = AiTactics.choose(game, everton, stoke, DAY, nine, null, null);
        assertEquals("stayHome", shortSide.sheet().getTactic().getStep("backs"), "a man short: backs at home");
        assertEquals("longShort", shortSide.sheet().getTactic().getStep(Tactic.PASSING), "the identity's game stays");
        assertEquals(AiTactics.variantId(shortSide.sheet().getShape(), AiTactics.identity(everton)),
                shortSide.libraryId());
        int men = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (shortSide.sheet().getPlayerId(s) != null) {
                men++;
            }
        }
        assertEquals(9, men);
    }

    /** FIX-SCRATCHPRO-M (D31): every shape of the day losing (GP-05a) still gives a full eleven, never an empty sheet */
    @Test
    void aClubLosingInEveryShapeStillPicksItsEleven() {
        SaveGame game = NewGameFixture.newGame(application);
        Club everton = club(game, "everton");
        Club stoke = club(game, "stoke");
        StringBuilder rec = new StringBuilder("SR1;cs=;cb=-;ss=0.0.0.0.0;sb=0.0.0.0.0");
        for (TeamShape shape : TeamShape.values()) {
            rec.append(";h:").append(shape.label()).append("=0.0.10.2.60");
        }
        game.getShapeRecords().put(String.valueOf(everton.getId()), rec.toString());
        for (TeamShape shape : TeamShape.values()) {
            assertTrue(com.rndmodgames.futtoboru.engine.report.ShapeRecords.losing(game, everton, shape), shape.label());
        }
        AiTactics.Choice choice = AiTactics.choose(game, everton, stoke, DAY, TeamSheets.available(everton), null, null);
        assertEquals(TeamShape.SLOTS, choice.sheet().selectedCount(), "a full eleven though every shape loses");
    }

    @Test
    void choicesAreDeterministicInAnyOrder() {
        SaveGame game = NewGameFixture.newGame(application);
        Club everton = club(game, "everton");
        Club villa = club(game, "aston-villa");
        Match m = match(everton, villa, 912_001L, DAY);
        RandomSource root = RandomSource.seeded(7);
        TeamSheet a = TeamSheets.aiPick(m, everton, game, root);
        TeamSheets.aiPick(m, villa, game, root);
        TeamSheet b = TeamSheets.aiPick(m, everton, game, RandomSource.seeded(7));
        assertEquals(a.getTactic(), b.getTactic());
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            assertEquals(a.getPlayerId(s), b.getPlayerId(s));
        }
        assertEquals(a.getCaptainId(), b.getCaptainId());
        TeamSheet preview = TeamSheets.preview(m, everton, false, game, RandomSource.seeded(7));
        assertEquals(a.getTactic(), preview.getTactic(), "the preview shows what kick-off plays");
    }

    @Test
    void aClubWithoutAnIdentityKeepsTheCommitteesOldRule() {
        SaveGame game = NewGameFixture.newGame(application);
        Club stoke = club(game, "stoke");
        stoke.setIdentityTacticId(null);
        Match m = match(stoke, club(game, "everton"), 912_002L, DAY);
        RandomSource root = RandomSource.seeded(9);
        TeamSheet pick = TeamSheets.aiPick(m, stoke, game, root);
        List<Player> fit = TeamSheets.available(stoke);
        TeamSheet old = TeamSelector.bestSheet(stoke.getId(), fit, TeamSelector.form(fit,
                root.fork("teamsheet:" + TeamSheets.matchKey(m) + ":" + stoke.getId())));
        assertEquals(old.getShape(), pick.getShape());
        assertEquals(old.getStyle(), pick.getStyle());
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            assertEquals(old.getPlayerId(s), pick.getPlayerId(s));
        }
    }

    @Test
    void theIdentityAndItsChangeSurviveTheSave() {
        SaveGame game = NewGameFixture.newGame(application);
        Club everton = club(game, "everton");
        everton.setIdentityChanged(DAY);
        everton.setIdentityGivenUp("longRushes");
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "tac11", DAY));
        assertTrue(back.isLoaded(), back.getMessage());
        Club loaded = back.getGame().getClubById(everton.getId());
        assertEquals(AiTactics.IDENTITY_ID, loaded.getIdentityTacticId());
        assertEquals(ClubIdentities.SOURCED, loaded.getIdentityBasis());
        assertEquals(DAY, loaded.getIdentityChanged());
        assertEquals("longRushes", loaded.getIdentityGivenUp());
        assertEquals(AiTactics.identity(everton), AiTactics.identity(loaded));
    }

    /** FIX-SCOT88 (D31): a side that has lost in every shape of the day still fields eleven (GP-05a drops none then). */
    @Test
    void aSideLosingInEveryShapeStillFieldsEleven() {
        SaveGame game = NewGameFixture.newGame(application);
        Club everton = club(game, "everton");
        Club stoke = club(game, "stoke");
        for (TeamShape shape : TeamShape.values()) {
            for (int i = 0; i < com.rndmodgames.futtoboru.engine.report.ShapeRecords.MIN_JUDGED; i++) {
                Match m = match(everton, stoke, 914_000L + shape.ordinal() * 10 + i, DAY.minusWeeks(1));
                m.setHomeSheet(new TeamSheet(everton.getId(), shape, null));
                m.setAwaySheet(new TeamSheet(stoke.getId(), TeamShape.TWO_THREE_FIVE, null));
                m.setHomeGoals(0);
                m.setAwayGoals(5);
                m.setIsPlayed(true);
                com.rndmodgames.futtoboru.engine.report.ShapeRecords.afterMatch(game, m);
            }
            assertTrue(com.rndmodgames.futtoboru.engine.report.ShapeRecords.losing(game, everton, shape), shape.label());
        }
        assertTrue(TeamSheets.available(everton).size() >= 11);
        TeamSheet sheet = TeamSheets.aiPick(match(everton, stoke, 915_000L, DAY), everton, game, RandomSource.seeded(7));
        assertEquals(11, sheet.selectedCount(), "eleven men, not an empty sheet");
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private static void addResults(Club club, Club other, LocalDateTime from, int n, int goalsFor, int goalsAgainst) {
        for (int i = 0; i < n; i++) {
            Match m = match(club, other, 913_000L + club.getPlayedMatches().size(), from.plusDays(i));
            m.setMatchType(Match.CUP_MATCH);
            m.setHomeGoals(goalsFor);
            m.setAwayGoals(goalsAgainst);
            club.getPlayedMatches().add(m);
        }
    }

    private static Match match(Club home, Club away, long id, LocalDateTime when) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        m.setMatchType(Match.LEAGUE_MATCH);
        return m;
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }
}
