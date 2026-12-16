package com.rndmodgames.futtoboru.engine.preseason;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.AutoAdvanceStop;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FS-01c: every club gets two to four dated practice matches before its first League match, none clashing. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class PreseasonPracticeTests extends BaseTest {

    private SaveGame game;
    private Club club;
    private LocalDateTime firstMatch;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        firstMatch = game.getGameStartDate().plusDays(40).withHour(15);
        Match m = new Match();
        m.setHomeClubId(club.getId());
        m.setMatchDateTime(firstMatch);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(false);
        club.getScheduledMatches().add(m);
        game.setGameDate(game.getGameDate().plusDays(1));
        application.getScriptsManager().checkGameScripts();
        CommitteeManager.daily(game, Futtoboru.randomOf(application), application.getClubStaffManager(),
                application.getGameEngine().getMessageManager());
        Preseason.daily(game, game.getGameDate(), application.getGameEngine().getMessageManager());
    }

    private static List<Match> practice(Club c, LocalDateTime before) {
        return c.getScheduledMatches().stream()
                .filter(m -> FriendlyArranger.isFriendly(m) && m.getMatchDateTime().isBefore(before)).toList();
    }

    @Test
    void everyClubHasTwoToFourDatedPracticeMatchesBeforeItsFirstLeagueMatchAndNoneClash() {
        int clubs = 0;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getStadium() == null || c.getPlayers() == null || c.getPlayers().size() < 11) {
                continue;
            }
            clubs++;
            List<Match> list = practice(c, firstMatch);
            assertTrue(list.size() >= FriendlyArranger.PRACTICE_MIN && list.size() <= FriendlyArranger.PRACTICE_MAX,
                    c.getName() + " has " + list.size());
            Set<LocalDate> days = new HashSet<>();
            for (Match m : list) {
                assertTrue(days.add(m.getMatchDateTime().toLocalDate()), c.getName() + " twice on one day");
                assertTrue(m.getMatchDateTime().toLocalDate().isAfter(game.getGameStartDate().toLocalDate().plusDays(1)));
                assertFalse(m.getMatchDateTime().isAfter(firstMatch));
                assertEquals(Boolean.TRUE, m.getIsAccepted());
            }
            assertFalse(days.contains(firstMatch.toLocalDate()));
        }
        assertTrue(clubs > 2);
    }

    @Test
    void theWelcomeLetterNamesThePracticeMatchesWithTheirDates() {
        Message welcome = game.getAllMessages().stream().filter(m -> Preseason.MSG_WELCOME.equals(m.getMessageType()))
                .findFirst().orElseThrow();
        List<Match> mine = practice(club, firstMatch);
        assertTrue(mine.size() >= 2);
        for (Match m : mine) {
            Club other = game.getClubById(club.getId().equals(m.getHomeClubId()) ? m.getAwayClubId()
                    : m.getHomeClubId());
            assertTrue(welcome.getPlainTextMessage().contains(other.getName()), other.getName());
        }
    }

    /** FS-01c-2: "Continue to next event" stops on the day of the player's first practice match, not before. */
    @Test
    void continueStopsOnTheFirstPracticeMatchDay() {
        LocalDate first = practice(club, firstMatch).stream().map(m -> m.getMatchDateTime().toLocalDate())
                .min(LocalDate::compareTo).orElseThrow();
        var engine = application.getGameEngine();
        Set<Object> baseline = engine.attentionSnapshot();
        AutoAdvanceStop stop = null;
        for (int i = 0; i < 60; i++) {
            engine.continueGame();
            stop = engine.autoAdvanceStopReason(baseline);
            if (stop != null && stop.kind() == AutoAdvanceStop.Kind.MATCH_DAY) {
                break;
            }
            if (stop != null && stop.kind() == AutoAdvanceStop.Kind.SHEET_UNPICKED) { // POL-26b: the day before
                assertEquals(first.minusDays(1), game.getGameDate().toLocalDate());
                baseline = engine.attentionSnapshot();
                continue;
            }
            if (stop != null) { // BUG-01: a pre-season letter stops the run; the player reads it and goes on
                assertTrue(stop.kind() == AutoAdvanceStop.Kind.REPLY_NEEDED
                        || stop.kind() == AutoAdvanceStop.Kind.IMPORTANT, stop.toString());
                if (stop.letter() != null) {
                    stop.letter().setIsRead(true);
                }
                baseline = engine.attentionSnapshot();
            }
        }
        assertEquals(AutoAdvanceStop.Kind.MATCH_DAY, stop.kind());
        assertEquals(first, game.getGameDate().toLocalDate());
    }
}
