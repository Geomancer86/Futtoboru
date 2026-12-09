package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.localization.LanguageModLoader;

/** PT-C02b: the causes of a result, per side, and the line in words. */
class MatchWhyTests extends BaseTest {

    private static MatchWhy.Side side(TeamStrength s, boolean jaded, TeamShape shape, List<Long> missing) {
        return new MatchWhy.Side(s, jaded, shape, missing);
    }

    private static final TeamStrength EVEN = new TeamStrength(11, 11, 11, 0);

    @Test
    void threeMenOutOfPosition() {
        MatchWhy.Side mine = side(new TeamStrength(11, 11, 11, 3), false, TeamShape.TWO_THREE_FIVE, List.of());
        MatchWhy.Side theirs = side(EVEN, false, TeamShape.TWO_THREE_FIVE, List.of());
        assertEquals(List.of("out_of_position:3"), MatchWhy.causes(mine, theirs));
        assertTrue(MatchWhy.causes(side(new TeamStrength(11, 11, 11, 1), false, TeamShape.TWO_THREE_FIVE,
                List.of()), theirs).isEmpty(), "one man out of place is not a cause");
    }

    @Test
    void aJadedElevenAndTheStrongerSide() {
        MatchWhy.Side tired = side(new TeamStrength(10, 10, 11, 0), true, TeamShape.TWO_THREE_FIVE, List.of());
        MatchWhy.Side fresh = side(new TeamStrength(13, 13, 11, 0), false, TeamShape.TWO_THREE_FIVE, List.of());
        assertEquals(List.of("jaded", "weaker"), MatchWhy.causes(tired, fresh));
        assertEquals(List.of("stronger"), MatchWhy.causes(fresh, tired));
    }

    @Test
    void shapeAgainstShape() {
        MatchWhy.Side bold = side(EVEN, false, TeamShape.ONE_TWO_SEVEN, List.of());
        MatchWhy.Side usual = side(EVEN, false, TeamShape.TWO_THREE_FIVE, List.of());
        assertEquals(List.of("bold_shape"), MatchWhy.causes(bold, usual));
        assertTrue(MatchWhy.causes(usual, bold).isEmpty());
    }

    @Test
    void aRegularMissing() {
        Club club = new Club();
        club.setId(1L);
        club.setPlayedMatches(new ArrayList<>());
        for (int i = 0; i < 5; i++) {
            Match m = new Match();
            m.setId(100L + i);
            m.setHomeClubId(1L);
            m.setAwayClubId(2L);
            m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusWeeks(i));
            TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, null);
            sheet.setPlayerId(0, 7L); // the keeper every week
            sheet.setPlayerId(1, i < 2 ? 8L : 9L); // 8 twice, 9 three times: neither is a regular
            m.setHomeSheet(sheet);
            club.getPlayedMatches().add(m);
        }
        Match today = new Match();
        today.setId(200L);
        assertEquals(List.of(7L), MatchWhy.regulars(club, today));

        MatchWhy.Side without = side(EVEN, false, TeamShape.TWO_THREE_FIVE, List.of(7L));
        assertEquals(List.of("regular_missing:7"), MatchWhy.causes(without, side(EVEN, false,
                TeamShape.TWO_THREE_FIVE, List.of())));
    }

    @Test
    void atMostThreeCauses() {
        MatchWhy.Side worst = side(new TeamStrength(8, 8, 10, 3), true, TeamShape.ONE_TWO_SEVEN, List.of(5L));
        List<String> causes = MatchWhy.causes(worst, side(EVEN, false, TeamShape.TWO_THREE_FIVE, List.of()));
        assertEquals(List.of("short:1", "out_of_position:3", "jaded"), causes);
    }

    @Test
    void theLineInWords() {
        String line = MatchWhy.line(List.of("out_of_position:3", "jaded", "stronger"), id -> null);
        assertEquals(LanguageModLoader.format("match_why_out_of_position", "3")
                + LanguageModLoader.getValue("match_why_separator") + LanguageModLoader.getValue("match_why_jaded")
                + LanguageModLoader.getValue("match_why_separator") + LanguageModLoader.getValue("match_why_stronger"),
                line);
        assertTrue(MatchWhy.line(List.of("regular_missing:7"), id -> "John Goodall").contains("John Goodall"));
        assertNull(MatchWhy.line(null, id -> null), "a match recorded before PT-C02b has no line");
        assertFalse(MatchWhy.line(List.of("short:1"), id -> null).isBlank());
    }
}
