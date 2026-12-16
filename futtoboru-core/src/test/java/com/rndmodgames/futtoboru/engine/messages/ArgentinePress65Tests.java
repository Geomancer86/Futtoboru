package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** ARGD-06: the paper is picked by country and date from data ({@code from}/{@code until}); no year in Java. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ArgentinePress65Tests {

    static Press press;
    static SaveGame before;

    @BeforeAll
    static void load() {
        press = Press.from(GameData.loadDefault());
        before = EraRules.currentGame();
    }

    @AfterAll
    static void restore() {
        EraRules.useGame(before);
    }

    private static Club club(String country) {
        Club c = new Club("Club");
        c.setId(1L);
        Country k = new Country();
        k.setDataId(country);
        c.setCountry(k);
        return c;
    }

    private static void playing(int year) {
        SaveGame g = new SaveGame();
        g.setGameDate(LocalDateTime.of(year, 8, 14, 12, 0));
        EraRules.useGame(g);
    }

    private static List<String> ids(Press p) {
        List<String> out = new ArrayList<>();
        p.all().forEach(x -> out.add(x.id()));
        return out;
    }

    @Test
    void a1965ArgentineCareerReadsSpanishPapers() {
        playing(1965);
        Press read = WeeklyPaper.pressOf(club("argentina"), press);
        List<String> got = ids(read);
        assertTrue(got.containsAll(List.of("el-grafico", "clarin", "la-nacion", "cronica", "la-razon", "la-prensa")), "" + got);
        assertFalse(got.contains("the-standard-buenos-aires"), "The Standard closed in 1959");
        Press.Paper own = WeeklyPaper.paperOf(club("argentina"), press);
        assertEquals("el-grafico", own.id());
        assertTrue(own.phrasesWin().get(0).contains("{0}") && !own.phrasesWin().get(0).contains(" won "));
    }

    @Test
    void an1893ArgentineCareerStillReadsTheStandard() {
        playing(1893);
        List<String> got = ids(WeeklyPaper.pressOf(club("argentina"), press));
        assertTrue(got.contains("the-standard-buenos-aires") && got.contains("buenos-aires-herald"), "" + got);
        assertFalse(got.contains("el-grafico") || got.contains("clarin") || got.contains("cronica"), "" + got);
        assertEquals("the-standard-buenos-aires", WeeklyPaper.paperOf(club("argentina"), press).id());
    }

    @Test
    void anEnglishCareerIsUnchangedInAnyYear() {
        for (int y : new int[] { 1893, 1965 }) {
            playing(y);
            assertFalse(ids(WeeklyPaper.pressOf(club("england"), press)).contains("el-grafico"), "" + y);
            assertEquals("england", WeeklyPaper.paperOf(club("england"), press).country());
        }
    }
}
