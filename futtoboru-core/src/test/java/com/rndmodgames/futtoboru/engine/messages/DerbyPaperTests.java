package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** RIV-01b: a derby the player's club played in the week is the paper's headline, with how the terraces took it. */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class DerbyPaperTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 10, 8);

    private String paper(int ownGoals, int rivalGoals, String rivalDataId) {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = DatabaseLoader.getInstance().getClubByDataId(rivalDataId);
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
        m.setHomeGoals(ownGoals);
        m.setAwayGoals(rivalGoals);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        mine.getPlayedMatches().clear();
        mine.getPlayedMatches().add(m);
        other.getPlayedMatches().clear();
        other.getPlayedMatches().add(m);
        Supporters.of(mine).setMood(85);
        Message paper = WeeklyPaper.build(game, MONDAY, LanguageModLoader::getValue);
        assertNotNull(paper);
        return paper.getPlainTextMessage();
    }

    @Test
    void aDerbyIsTheHeadlineWithTheTerracesMood() {
        String win = paper(2, 0, "burnley");
        assertTrue(win.contains(WeeklyPaper.HEADING + "The Derby"), win);
        assertTrue(win.contains("beat their old rivals Burnley by 2 goals to 0"), win);
        assertTrue(win.contains("devoted"), win);
        String loss = paper(0, 1, "burnley");
        assertTrue(loss.contains("have the better of Preston North End in the derby"), loss);
        assertFalse(loss.contains("{") || loss.contains("paper_"), loss);
    }

    @Test
    void noDerbyNoHeadline() {
        assertFalse(paper(2, 0, "stoke").contains(WeeklyPaper.HEADING + "The Derby"));
    }
}
