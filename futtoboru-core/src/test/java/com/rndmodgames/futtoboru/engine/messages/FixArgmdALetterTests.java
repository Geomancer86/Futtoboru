package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.localization.LanguageModLoader;

/** ARGMD-05: the result letter names the scorers with their minutes and carries one line of the paper's verdict. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FixArgmdALetterTests extends BaseTest {

    private static MatchReport report(List<MatchFacts.Goal> goals, int h, int a) {
        LocalDateTime day = LocalDateTime.of(1965, 6, 6, 15, 0);
        return MatchReport.write(new MatchFacts("k", 7L, "Boca Juniors", "River Plate", h, a, goals, true, 0, null, 0, 0,
                false, false, null, 0, day.toLocalDate(), null, null), LanguageModLoader::getValue);
    }

    @Test
    void theScorersLineHoldsNamesAndMinutesForBothSides() {
        MatchReport r = report(List.of(new MatchFacts.Goal(12, true, "Rojas"), new MatchFacts.Goal(40, false, "Onega"),
                new MatchFacts.Goal(67, true, "Mas")), 2, 1);
        assertEquals("Boca Juniors: Rojas 12', Mas 67'; River Plate: Onega 40'",
                MessageManager.scorersLine(r, "Boca Juniors", "River Plate"));
        assertNull(MessageManager.scorersLine(report(List.of(), 0, 0), "Boca Juniors", "River Plate"));
        assertTrue(r.getVerdict() != null && !r.getVerdict().isBlank());
        assertTrue(r.getParagraph().contains(r.getVerdict()));
    }

    @Test
    void theResultLetterCarriesTheVerdictLine() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        match.setHomeGoals(1);
        match.setAwayGoals(0);
        String text = new MessageManager(application).createMatchResultMessage(match, home, away).getPlainTextMessage();
        assertTrue(text.contains(LanguageModLoader.getValue("msg_match_verdict").replace("{0}", "")), text);
    }

    @Test
    void theSuperclasicoIsNamedForBocaAndRiver() {
        assertEquals("Superclásico", Derbies.rivalryName(GameData.loadDefault(), "boca-juniors",
                "river-plate-buenos-aires"));
    }
}
