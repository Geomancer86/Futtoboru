package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.report.SubstituteWordsTests;

/**
 * SUB-06 (D73, ERA_RULES_1946_1966 6.1): a man's record counts the matches he came on in as a substitute apart from
 * those he started, in the season block, the career table and the match log; the named man who did not come on gets
 * no appearance.
 */
class SubstituteAppearancesTests {

    private static final LocalDate TODAY = LocalDate.of(1965, 10, 1);

    @Test
    void subAppearancesCountApart() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);
        m.getAwayScorerIds().add(1012L); // Peacock scored after coming on
        charlton.getPlayedMatches().add(m);
        bolton.getPlayedMatches().add(m);
        Player peacock = charlton.getPlayers().get(11);
        Player rose = charlton.getPlayers().get(0);
        Player hill = bolton.getPlayers().get(11);

        PlayerDetailData.Season p = PlayerDetailData.season(charlton, peacock, TODAY);
        assertEquals(0, p.apps, "not a start");
        assertEquals(1, p.subApps, "one game as substitute");
        assertEquals(1, p.goals, "his goal counts");
        PlayerDetailData.Season r = PlayerDetailData.season(charlton, rose, TODAY);
        assertEquals(1, r.apps);
        assertEquals(0, r.subApps);
        PlayerDetailData.Season h = PlayerDetailData.season(bolton, hill, TODAY);
        assertEquals(0, h.apps + h.subApps, "named, not used: no appearance");

        List<PlayerDetailData.CareerRow> career = PlayerDetailData.career(List.of(bolton, charlton), peacock, charlton,
                TODAY, id -> "club " + id);
        assertEquals(1, career.size());
        assertEquals(0, career.get(0).apps);
        assertEquals(1, career.get(0).subApps);
        assertEquals(1, PlayerDetailData.log(charlton, peacock, id -> "c", id -> "x", 10).size(),
                "the match he came on in is in his log");
    }

    @Test
    void appsTextShowsSubsOnlyWhenThereAreAny() {
        java.util.function.Function<String, String> text = k -> k.equals("player_sub_apps") ? "{0} (+{1} as sub)"
                : "{0}+{1}";
        assertEquals("12", PlayerDetailData.appsText(12, 0, text));
        assertEquals("12 (+3 as sub)", PlayerDetailData.appsText(12, 3, text));
        assertEquals("12+3", PlayerDetailData.appsShort(12, 3, text));
    }
}
