package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.Log;

/**
 * TAC-07: cohesion. Concave growth, slow decay, the out-of-position penalty, a new man at zero, the field's
 * neighbours, the save round trip, the match recorder's hook, and a seeded season: a settled eleven comes to "play by
 * instinct" while a rotated one stays low.
 */
@Tag("slow") // D111: 42 s, over the 2 s of a per-merge test
class CohesionTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 8, 15, 0);

    @Test
    void growthIsConcaveAndReachesTheWordsOnTime() {
        double v = 0;
        double previousGain = Double.MAX_VALUE;
        List<Double> after = new ArrayList<>();
        for (int n = 1; n <= 15; n++) {
            double next = Cohesion.grow(v, 1.0);
            double gain = next - v;
            assertTrue(gain < previousGain, "each match adds less than the one before");
            previousGain = gain;
            v = next;
            after.add(v);
        }
        assertTrue(after.get(0) > 10, "most of the gain comes early: " + after.get(0));
        assertEquals(Cohesion.Word.KNOW, Cohesion.word(after.get(6)), "about 6-7 matches: know each other");
        assertTrue(Cohesion.word(after.get(4)).ordinal() < Cohesion.Word.KNOW.ordinal(), "not after five plain matches");
        assertEquals(Cohesion.Word.INSTINCT, Cohesion.word(after.get(13)), "about 14 matches: by instinct");
        assertTrue(Cohesion.grow(99.9, 50) <= 100, "never above 100");
        assertEquals(40, Cohesion.grow(40, 0), 1e-12, "no time together, no gain");
    }

    @Test
    void itDecaysSlowlyWithAHalfLifeOfTenMatches() {
        assertEquals(80, Cohesion.decayed(80, 0), 1e-12);
        assertEquals(40, Cohesion.decayed(80, 10), 1e-9, "half after ten club matches apart");
        assertEquals(20, Cohesion.decayed(80, 20), 1e-9);
        assertTrue(Cohesion.decayed(80, 1) > 74, "one match apart costs little");
    }

    @Test
    void theNeighboursOfThe235() {
        TeamShape s = TeamShape.TWO_THREE_FIVE; // 0 GK, 1-2 FB, 3-5 HB, 6 RW, 7 IR, 8 CF, 9 IL, 10 LW
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 0, 1), "keeper and back");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 1, 2), "the back pair");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 3, 5), "the half-back line");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 6, 7), "the right wing pair");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 9, 10), "the left wing pair");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 4, 8), "centre half and centre forward");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(s, 4, 7), "centre half and inside right");
        assertEquals(Cohesion.OTHER, Cohesion.weight(s, 3, 8), "a wing half and the centre forward: not neighbours");
        assertEquals(Cohesion.SAME_LINE, Cohesion.weight(s, 6, 10), "the two wings: same line");
        assertEquals(Cohesion.OTHER, Cohesion.weight(s, 0, 8), "keeper and centre forward");
        assertTrue(Cohesion.isCentreHalf(s, 4));
        assertFalse(Cohesion.isCentreHalf(TeamShape.TWO_TWO_SIX, 3), "two half backs: no centre half");
        assertEquals(Cohesion.NEIGHBOUR, Cohesion.weight(TeamShape.TWO_TWO_SIX, 7, 8), "two centres side by side");
    }

    @Test
    void aSettledElevenComesToPlayByInstinctAndARotatedOneStaysLow() {
        SaveGame game = NewGameFixture.newGame(application);
        Club settled = club(game, "preston-north-end");
        Club rotated = club(game, "aston-villa");
        TeamSheet fixed = TeamSheets.standing(settled).copy();
        List<Player> villa = new ArrayList<>(rotated.getPlayers());
        assertTrue(villa.size() >= 15, "Villa has men to rotate");
        for (int n = 0; n < 15; n++) {
            Match m = match(settled, rotated, 960_000L + n, n);
            m.setHomeSheet(fixed.copy());
            m.setAwaySheet(rotation(rotated, villa, n));
            Cohesion.afterMatch(game, m);
        }
        Cohesion.Reading good = Cohesion.reading(game, settled, fixed);
        Cohesion.Reading poor = Cohesion.reading(game, rotated, rotation(rotated, villa, 15));
        Log.info(Log.ENGINE_GAME, "CohesionTests", "settled " + good + " / rotated " + poor);
        assertEquals(Cohesion.Word.INSTINCT, Cohesion.word(good.side()), "15 matches together: " + good.side());
        assertTrue(good.newPairs().isEmpty(), "nobody new to anybody");
        assertTrue(Cohesion.word(poor.side()).ordinal() <= Cohesion.Word.ACQUAINTED.ordinal(),
                "a side changed every week stays low: " + poor.side());
        assertFalse(poor.newPairs().isEmpty(), "the rotated side has pairs new to each other");
        for (Cohesion.Line l : Cohesion.Line.values()) {
            assertNotNull(good.lines().get(l), "the 2-3-5 has every line: " + l);
        }
    }

    @Test
    void theSameMatchesGiveTheSameMatrix() {
        assertEquals(playedText(), playedText(), "deterministic: no draw");
    }

    private String playedText() {
        SaveGame game = NewGameFixture.newGame(application);
        Club a = club(game, "preston-north-end");
        Club b = club(game, "aston-villa");
        List<Player> villa = new ArrayList<>(b.getPlayers());
        for (int n = 0; n < 6; n++) {
            Match m = match(a, b, 961_000L + n, n);
            m.setHomeSheet(TeamSheets.standing(a).copy());
            m.setAwaySheet(rotation(b, villa, n));
            Cohesion.afterMatch(game, m);
        }
        return game.getCohesion().toString();
    }

    @Test
    void outOfPositionCountsLessAndLowersHisLine() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = club(game, "preston-north-end");
        TeamSheet sheet = TeamSheets.standing(club).copy();
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Player keeper = squad.get(sheet.getPlayerId(0));
        assertEquals(1.0, Cohesion.fit(keeper, Position.GOALKEEPER), 1e-12);
        assertEquals(Cohesion.OTHER_LINE_FIT, Cohesion.fit(keeper, Position.CENTRE_FORWARD), 1e-12);
        Player right = new Player();
        right.setPosition(Position.INSIDE_RIGHT);
        assertEquals(Cohesion.SAME_LINE_FIT, Cohesion.fit(right, Position.CENTRE_FORWARD), 1e-12);

        for (int n = 0; n < 8; n++) {
            Cohesion.update(game, club, sheet, full(sheet), 90, false, List.of(), 0, List.of());
        }
        double before = Cohesion.reading(game, club, sheet).lines().get(Cohesion.Line.FORWARDS);
        // the same men, two forwards swapped into each other's places (inside right to the left wing and back)
        TeamSheet moved = sheet.copy();
        Long ir = sheet.getPlayerId(7);
        Long lw = sheet.getPlayerId(10);
        moved.setPlayerId(7, lw);
        moved.setPlayerId(10, ir);
        boolean bothKnown = squad.get(ir).getPosition() == Position.INSIDE_RIGHT
                && squad.get(lw).getPosition() == Position.LEFT_WING;
        double after = Cohesion.reading(game, club, moved).lines().get(Cohesion.Line.FORWARDS);
        if (bothKnown) {
            assertTrue(after < before, "men out of their proper positions lower the forward line: " + after + " < "
                    + before);
        }

        // learning out of position is slower: the pair of a man in another line learns at half weight
        SaveGame other = NewGameFixture.newGame(application);
        Club c2 = club(other, "preston-north-end");
        TeamSheet s2 = TeamSheets.standing(c2).copy();
        TeamSheet wrong = s2.copy();
        wrong.setPlayerId(1, s2.getPlayerId(8)); // the centre forward at back, the back at centre
        Cohesion.update(other, c2, s2, full(s2), 90, false, List.of(), 0, List.of());
        double proper = Cohesion.pair(other, c2, s2.getPlayerId(0), s2.getPlayerId(1));
        SaveGame third = NewGameFixture.newGame(application);
        Club c3 = club(third, "preston-north-end");
        TeamSheet w3 = TeamSheets.standing(c3).copy();
        w3.setPlayerId(1, TeamSheets.standing(c3).getPlayerId(8));
        Cohesion.update(third, c3, w3, full(w3), 90, false, List.of(), 0, List.of());
        double outOf = Cohesion.pair(third, c3, w3.getPlayerId(0), w3.getPlayerId(1));
        assertTrue(outOf < proper, "a forward at back learns his keeper slower: " + outOf + " < " + proper);
    }

    @Test
    void aNewSigningStartsAtZeroAndAManWhoLeftIsForgotten() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = club(game, "preston-north-end");
        TeamSheet sheet = TeamSheets.standing(club).copy();
        for (int n = 0; n < 5; n++) {
            Cohesion.update(game, club, sheet, full(sheet), 90, true, List.of(), 0, List.of());
        }
        Long keeper = sheet.getPlayerId(0);
        Long back = sheet.getPlayerId(1);
        assertTrue(Cohesion.pair(game, club, keeper, back) > 40);
        Player signing = null;
        for (Player p : club.getPlayers()) {
            if (!sheet.isSelected(p.getId())) {
                signing = p;
                break;
            }
        }
        assertNotNull(signing);
        assertEquals(0, Cohesion.pair(game, club, signing.getId(), keeper), 1e-12, "new to everyone");

        // the back leaves the club: his pairs go at the next update
        Player gone = TeamSheets.squadById(club).get(back);
        club.getPlayers().remove(gone);
        TeamSheet next = sheet.copy();
        next.setPlayerId(1, signing.getId());
        Cohesion.update(game, club, next, full(next), 90, false, List.of(), 0, List.of());
        club.getPlayers().add(gone);
        assertEquals(0, Cohesion.pair(game, club, keeper, back), 1e-12, "back again, he starts at zero");
        assertTrue(Cohesion.pair(game, club, keeper, signing.getId()) > 0, "the signing has begun");
        assertTrue(Cohesion.pair(game, club, keeper, signing.getId()) < 20, "one match only");
    }

    @Test
    void sharedMinutesCountAManCarriedOffLessAndSuccessAddsABonus() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        Match m = match(home, away, 962_000L, 0);
        TeamSheet sheet = TeamSheets.standing(home).copy();
        m.setHomeSheet(sheet);
        m.setAwaySheet(TeamSheets.standing(away).copy());
        Player back = TeamSheets.squadById(home).get(sheet.getPlayerId(1));
        MatchInjury off = new MatchInjury(back.getPerson().getId(), InjuryKind.CARRIED_OFF, 30, null, 7);
        m.getHomeInjuries().add(off);
        Map<Long, BitSet> on = Cohesion.onField(m, true, sheet, 90, TeamSheets.squadById(home));
        assertEquals(30, on.get(back.getId()).cardinality(), "carried off at 30, did not come back");
        assertEquals(90, on.get(sheet.getPlayerId(2)).cardinality());
        off.setReturnedMinute(60);
        on = Cohesion.onField(m, true, sheet, 90, TeamSheets.squadById(home));
        assertEquals(60, on.get(back.getId()).cardinality(), "came back on at 60");

        Map<Long, BitSet> full = full(sheet);
        Cohesion.update(game, home, sheet, full, 90, false, List.of(), 0, List.of());
        double plain = Cohesion.pair(game, home, sheet.getPlayerId(6), sheet.getPlayerId(7));
        SaveGame g2 = NewGameFixture.newGame(application);
        Club h2 = club(g2, "preston-north-end");
        Cohesion.update(g2, h2, sheet, full, 90, true, List.of(10, 70), 2,
                List.of(Cohesion.Pair.of(sheet.getPlayerId(6), sheet.getPlayerId(7))));
        double won = Cohesion.pair(g2, h2, sheet.getPlayerId(6), sheet.getPlayerId(7));
        assertTrue(won > plain, "two goals, a win and a goal made together: " + won + " > " + plain);
    }

    @Test
    void theMatrixSurvivesTheSaveAndTheRecorderFillsIt() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888L));
        MatchResultRecorder recorder = new MatchResultRecorder(application, null);
        for (int n = 0; n < 3; n++) {
            Match m = match(home, away, 963_000L + n, n);
            m.setIsPlayed(false);
            home.getScheduledMatches().add(m);
            away.getScheduledMatches().add(m);
            assertTrue(recorder.play(m, sim), "played and recorded");
        }
        assertTrue(Cohesion.pairCount(game, home) > 0, "the recorder taught the home side");
        assertTrue(Cohesion.pairCount(game, away) > 0, "and the AI side (D31)");
        TeamSheet sheet = TeamSheets.standing(home);
        double side = Cohesion.reading(game, home, sheet).side();

        String text = SaveCodec.encode(game, "tac07", LocalDateTime.of(1888, 10, 1, 12, 0));
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.getMessage());
        SaveGame loaded = back.getGame();
        assertEquals(game.getCohesion(), loaded.getCohesion(), "the packed matrices round-trip");
        Club again = loaded.getClubById(home.getId());
        assertEquals(side, Cohesion.reading(loaded, again, TeamSheets.standing(again)).side(), 1e-9);
        LoadResult twice = SaveCodec.decode(SaveCodec.encode(loaded, "tac07", LocalDateTime.of(1888, 10, 1, 12, 0)));
        assertEquals(game.getCohesion(), twice.getGame().getCohesion(), "save, load, save: the same matrices");
    }

    /**
     * Save size: every club of the world plays 40 matches with a new eleven drawn each week from its squad (the worst
     * churn: the most pairs); the packed matrices stay small next to the 30 MB rule (cap {@link Cohesion#MAX_PAIRS}).
     */
    @Test
    void theMatricesStaySmallInTheSave() {
        SaveGame game = NewGameFixture.newGame(application);
        int clubs = 0;
        for (Club c : game.getAllClubs()) {
            List<Player> men = new ArrayList<>(c.getPlayers());
            if (men.size() < TeamShape.SLOTS) {
                continue;
            }
            clubs++;
            for (int n = 0; n < 40; n++) {
                TeamSheet s = rotation(c, men, n);
                Cohesion.update(game, c, s, full(s), 90, n % 3 == 0, List.of(), 0, List.of());
            }
            assertTrue(Cohesion.pairCount(game, c) <= Cohesion.MAX_PAIRS);
        }
        long bytes = 0;
        for (String v : game.getCohesion().values()) {
            bytes += v.getBytes(StandardCharsets.UTF_8).length + 16;
        }
        Log.info(Log.ENGINE_GAME, "CohesionTests", "cohesion in the save: " + bytes + " bytes for " + clubs + " clubs");
        assertTrue(bytes < 2L * 1024 * 1024, "under 2 MB for every club at the worst churn: " + bytes);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Match match(Club home, Club away, long id, int week) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY.plusDays(7L * week));
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        return m;
    }

    /** a different eleven each week: the squad walked round, eleven men from {@code week * 7} */
    private static TeamSheet rotation(Club club, List<Player> men, int week) {
        TeamSheet s = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, null);
        int start = week * 7;
        for (int k = 0; k < TeamShape.SLOTS; k++) {
            s.setPlayerId(k, men.get((start + k) % men.size()).getId());
        }
        return s;
    }

    private static Map<Long, BitSet> full(TeamSheet sheet) {
        Map<Long, BitSet> on = new HashMap<>();
        for (Long id : sheet.selectedIds()) {
            BitSet b = new BitSet();
            b.set(0, 90);
            on.put(id, b);
        }
        return on;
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
