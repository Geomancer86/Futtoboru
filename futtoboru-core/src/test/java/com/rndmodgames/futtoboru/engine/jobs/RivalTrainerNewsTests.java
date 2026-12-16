package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ENGREV-07: only a rival in the player's own league writes a letter; the others go to the news digest alone. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class RivalTrainerNewsTests extends BaseTest {

    @Test
    void onlySameLeagueRivalsWriteLettersOverNinetyOneDays() {
        application.setSeed(1965L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        LocalDateTime day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
        League other = new League();
        other.setId(game.getIdAllocator().nextId());
        other.setLeagueClubs(new ArrayList<>());
        List<Club> away = new ArrayList<>();
        int i = 0;
        for (Club c : ContractManager.uniqueClubs(game)) {
            c.setClubBalance(new BigDecimal("500"));
            if (c != mine && i++ % 2 == 0) {
                away.add(c);
            }
        }
        League home = new League();
        home.setId(game.getIdAllocator().nextId());
        home.setLeagueClubs(new ArrayList<>());
        for (Club c : ContractManager.uniqueClubs(game)) {
            (away.contains(c) ? other : home).getLeagueClubs().add(c);
            c.setCurrentLeague(away.contains(c) ? other : home);
        }
        Authority body = new Authority();
        body.setLeagues(new ArrayList<>(List.of(home, other)));
        game.getBodies().add(body);
        assertFalse(away.isEmpty());
        for (int d = 0; d < 91; d++) {
            day = day.plusDays(1);
            StaffRoles.ensure(game, day, application.random());
            if (d % 7 == 0) { // every AI club's committee changes its trainer in turn, across the quarter
                for (Club c : ContractManager.uniqueClubs(game)) {
                    if (c != mine && TrainerHiring.canDismiss(game, c)) {
                        TrainerHiring.dismiss(game, c, day);
                        TrainerHiring.advertise(game, c, day);
                    }
                }
            }
            TrainerHiring.daily(game, day, application.random());
            com.rndmodgames.futtoboru.engine.messages.InboxBudget.daily(game, day.toLocalDate());
        }
        int letters = 0;
        int news = 0;
        for (Message m : game.getAllMessages()) {
            if (TrainerHiring.MSG_RIVAL.equals(m.getMessageType())) {
                news++;
                if (m.getFoldedInto() == null) {
                    letters++;
                }
            }
        }
        assertTrue(news > 20, "the clubs did change trainers: " + news);
        assertTrue(letters > 0 && letters < news, "some letters, far fewer than changes: " + letters + " of " + news);
        assertTrue(TrainerHiring.inPlayersLeague(game, ContractManager.uniqueClubs(game).stream()
                .filter(c -> c != mine && !away.contains(c)).findFirst().orElseThrow()));
        assertTrue(letters <= 13 * 4 + 4, "a sane bound on letters: " + letters);
        for (Club c : away) {
            assertFalse(TrainerHiring.inPlayersLeague(game, c));
        }
    }
}
