package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;

/**
 * GP-04: the trainer's bench advice on the 16-man squad of {@link TeamSheetTests#squad} (ids 100..110 the eleven, 111 a
 * reserve keeper, 112 a back, 113 a half back, 114 a centre forward, 115 a winger, all rated 9 everywhere).
 */
class BenchAdviceTests {

    private static TeamSheet eleven(Club club) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            sheet.setPlayerId(i, 100L + i);
        }
        return sheet;
    }

    private static Player man(Club club, long id) {
        return TeamSheets.squadById(club).get(id);
    }

    private static void uniform(Player p, float v, float forward, float half) {
        p.setTackling(v); p.setMarking(v); p.setHeading(v); p.setStrength(v); p.setPositioning(v); p.setKicking(v);
        p.setPassing(half); p.setTeamwork(half); p.setEndurance(half); p.setStamina(half);
        p.setDribbling(forward); p.setSpeed(forward); p.setAcceleration(forward); p.setTrickShots(forward);
        p.setOneTwos(forward);
    }

    @Test
    void withNoTiredLineTheBestReserveIsNamedForBeingVersatile() {
        Club club = TeamSheetTests.squad(1);
        uniform(man(club, 112), 10f, 11f, 10f);
        uniform(man(club, 114), 10f, 10f, 10.9f);
        TeamSheet sheet = eleven(club);
        assertNull(BenchAdvice.needLine(sheet, club), "everyone equally fresh: no line needs cover");
        BenchAdvice.Advice a = BenchAdvice.advise(sheet, club, SubstituteReason.INJURY);
        assertEquals(112L, a.playerId());
        assertEquals(BenchAdvice.Why.UTILITY, a.why());
    }

    @Test
    void theTiredLineDecidesWhoCoversIt() {
        Club club = TeamSheetTests.squad(1);
        uniform(man(club, 112), 10f, 11f, 10f);
        uniform(man(club, 114), 10f, 10f, 10.9f);
        for (long id : new long[] { 103, 104, 105 }) {
            man(club, id).setCondition(40.0); // the half backs are spent
        }
        for (long id : new long[] { 100, 101, 102, 106, 107, 108, 109, 110 }) {
            man(club, id).setCondition(90.0);
        }
        TeamSheet sheet = eleven(club);
        assertEquals(Position.Line.HALF, BenchAdvice.needLine(sheet, club));
        BenchAdvice.Advice a = BenchAdvice.advise(sheet, club, SubstituteReason.INJURY);
        assertEquals(114L, a.playerId(), "the better half back of the reserves");
        assertEquals(BenchAdvice.Why.COVER, a.why());
        assertEquals(Position.Line.HALF, a.line());
    }

    @Test
    void underTheKeeperRuleOnlyTheReserveKeeperIsAdvised() {
        Club club = TeamSheetTests.squad(1);
        BenchAdvice.Advice a = BenchAdvice.advise(eleven(club), club, SubstituteReason.GOALKEEPER_INJURY);
        assertEquals(111L, a.playerId());
        assertEquals(BenchAdvice.Why.KEEPER, a.why());
    }

    @Test
    void theAiBenchIsTheAdvicesOrder() {
        Club club = TeamSheetTests.squad(1);
        uniform(man(club, 112), 10f, 11f, 10f);
        for (long id : new long[] { 103, 104, 105 }) {
            man(club, id).setCondition(40.0);
        }
        TeamSheet sheet = eleven(club);
        List<Long> ranked = BenchAdvice.rank(sheet, club, SubstituteReason.INJURY).stream().map(Player::getId).toList();
        assertEquals(ranked.subList(0, 2), Bench.pick(sheet, club, 2, SubstituteReason.INJURY),
                "the AI names the men the trainer would name");
        assertEquals(111L, ranked.get(ranked.size() - 1), "the reserve keeper last");
    }
}
