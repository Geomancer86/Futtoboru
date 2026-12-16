package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARGD-05b: a derby of a named rivalry reads its name in the preview letter and the paper's headline; an unnamed derby
 * keeps "Derby". The rivalry is a synthetic {@code rivalryNames} row on a 1888 derby (Preston-Burnley).
 */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class RivalryTextTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 10, 8);
    private static final String NAME = "Lancashire Derby";
    private JsonValue json;

    @AfterEach
    void removeRow() {
        if (json != null) {
            json.remove("rivalryNames");
        }
    }

    private void nameTheRivalry() throws Exception {
        DataRecord rec = DatabaseLoader.getInstance().getGameData().get(GameData.CLUB, "preston-north-end");
        Field f = DataRecord.class.getDeclaredField("json");
        f.setAccessible(true);
        json = (JsonValue) f.get(rec);
        json.addChild("rivalryNames", new JsonReader().parse("[{\"club\":\"burnley\",\"name\":\"" + NAME + "\"}]"));
    }

    private String paper(int own, int rival, boolean named) throws Exception {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        if (named) {
            nameTheRivalry();
        }
        Club mine = game.getCurrentClub();
        Club other = DatabaseLoader.getInstance().getClubByDataId("burnley");
        League league = new League();
        league.setId(game.getIdAllocator().nextId());
        league.setName("The Football League");
        league.setLeagueClubs(new ArrayList<>(List.of(mine, other)));
        Authority authority = new Authority();
        authority.getLeagues().add(league);
        game.setMainAuthority(authority);
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(other.getId());
        m.setHomeGoals(own);
        m.setAwayGoals(rival);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        mine.getPlayedMatches().clear();
        mine.getPlayedMatches().add(m);
        other.getPlayedMatches().clear();
        other.getPlayedMatches().add(m);
        Message paper = WeeklyPaper.build(game, MONDAY, LanguageModLoader::getValue);
        assertNotNull(paper);
        return paper.getPlainTextMessage();
    }

    @Test
    void aNamedRivalryIsNamedInTheLetterAndThePaper() throws Exception {
        assertTrue(MatchPreviewScreenTable.derbyLine(NAME).contains(NAME));
        assertFalse(MatchPreviewScreenTable.derbyLine(NAME).contains("{"));
        assertTrue(paper(2, 0, true).contains("The " + NAME + " goes to us."));
        assertTrue(paper(1, 1, true).contains("The " + NAME + " ends level"));
        assertTrue(paper(0, 2, true).contains("The " + NAME + " goes to the rivals"));
    }

    @Test
    void anUnnamedDerbyKeepsTheWordDerby() throws Exception {
        assertEquals(LanguageModLoader.getValue("preview_derby"), MatchPreviewScreenTable.derbyLine(null));
        String win = paper(2, 0, false);
        assertTrue(win.contains("The Derby"), win);
        assertFalse(win.contains(NAME) || win.contains("goes to us"), win);
        Club a = DatabaseLoader.getInstance().getClubByDataId("preston-north-end");
        Club b = DatabaseLoader.getInstance().getClubByDataId("burnley");
        assertEquals(null, Derbies.rivalryName(a, b));
    }
}
