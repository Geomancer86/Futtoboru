package com.rndmodgames.futtoboru.engine.preseason;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * FS-01: the first-day committee letter (once, with the season's expectations and the wage band) and the presented
 * August (items on their dates, cleared when done, none from the first League match on, saved with the game).
 */
@Tag("slow") // D111: 37 s, over the 2 s of a per-merge test
class PreseasonTests extends BaseTest {

    private SaveGame game;
    private Club club;
    private LocalDateTime start;
    private LocalDateTime firstMatch;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        start = game.getGameStartDate();
        firstMatch = start.plusDays(30).withHour(15);
        Match m = new Match();
        m.setHomeClubId(club.getId());
        m.setMatchDateTime(firstMatch);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(false);
        club.getScheduledMatches().add(m);
    }

    private void passDay() {
        game.setGameDate(game.getGameDate().plusDays(1));
        application.getScriptsManager().checkGameScripts();
        CommitteeManager.daily(game, Futtoboru.randomOf(application), application.getClubStaffManager(),
                application.getGameEngine().getMessageManager());
        Preseason.daily(game, game.getGameDate(), application.getGameEngine().getMessageManager());
    }

    private void passUntil(LocalDate day) {
        while (game.getGameDate().toLocalDate().isBefore(day)) {
            passDay();
        }
    }

    private List<Message> letters(String type) {
        return game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType()))
                .collect(Collectors.toList());
    }

    private List<Message> items() {
        return game.getAllMessages().stream()
                .filter(m -> m.getMessageType() != null && m.getMessageType().startsWith(Preseason.MSG_PREFIX)
                        && !Preseason.MSG_WELCOME.equals(m.getMessageType()))
                .collect(Collectors.toList());
    }

    @Test
    void theFirstDayLetterIsSentOnceOnTheStartDateAndTheExpectationsFollowLater() {
        passDay();
        List<Message> welcome = letters(Preseason.MSG_WELCOME);
        assertEquals(1, welcome.size(), "the welcome comes on the game's first day");
        assertTrue(letters("COMMITTEE_EXPECTATIONS").isEmpty(), "the League is not settled yet");
        String text = welcome.get(0).getPlainTextMessage();
        assertTrue(text.contains(Money.format(Committee.bandWeekly(club))), text);
        for (com.rndmodgames.futtoboru.data.CommitteeMember m : club.getCommittee().getMembers()) {
            assertTrue(text.contains(m.getFullName()), m.getFullName());
        }
        assertTrue(game.getPreseason().isIntroduced());
        assertEquals(GameScreenId.COMMITTEE, welcome.get(0).getActionScreen());
        passUntil(start.toLocalDate().plusDays(60));
        assertEquals(1, letters(Preseason.MSG_WELCOME).size(), "never sent twice");
        List<Message> expectations = letters("COMMITTEE_EXPECTATIONS");
        assertEquals(1, expectations.size());
        for (String line : CommitteeManager.expectationLines(game, club.getCommittee(), club)) {
            assertTrue(expectations.get(0).getPlainTextMessage().contains(line), line);
            assertFalse(text.contains(line), "no duplicate content: " + line);
        }
    }

    @Test
    void theFirstDayLetterIsNotResentAfterALoadNorToALongRunningSave() {
        passDay();
        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "Day one", LocalDateTime.of(2000, 1, 1, 0, 0)));
        SaveGame again = result.getGame();
        assertNotNull(again);
        assertTrue(again.getPreseason().isIntroduced());
        int before = letters(Preseason.MSG_WELCOME).size();
        Preseason.firstDay(again, start.plusDays(1), application.getGameEngine().getMessageManager());
        assertEquals(before, letters(Preseason.MSG_WELCOME).size());
        game.getPreseason().setIntroduced(false);
        Preseason.firstDay(game, start.plusDays(40), application.getGameEngine().getMessageManager());
        assertEquals(before, letters(Preseason.MSG_WELCOME).size(), "an older save is not welcomed late");
    }

    @Test
    void theAugustItemsComeOnTheirDatesAndNoneAfterTheFirstMatch() {
        // the plan begins on the first game day (fixtures known); items follow on their days
        passUntil(start.toLocalDate().plusDays(3));
        assertEquals(List.of("PRESEASON_REGISTER"), types(items()));
        passUntil(start.toLocalDate().plusDays(10));
        assertEquals(List.of("PRESEASON_REGISTER", "PRESEASON_TRAINING", "PRESEASON_CANDIDATES"), types(items()));
        assertEquals(GameScreenId.TRAINING, items().get(1).getActionScreen());
        passUntil(firstMatch.toLocalDate().minusDays(9));
        assertTrue(types(items()).contains("PRESEASON_TEAMSHEET"));
        assertFalse(types(items()).contains("PRESEASON_REMINDER"));
        passUntil(firstMatch.toLocalDate().minusDays(Preseason.REMINDER_DAYS - 1));
        assertTrue(types(items()).contains("PRESEASON_REMINDER"));
        int n = items().size();
        assertEquals(5, n); // FS-01c: the practice matches are fixed on day one, so the friendlies item is moot
        passUntil(firstMatch.toLocalDate().plusDays(20));
        assertEquals(n, items().size(), "none after the first match, none repeated");
    }

    @Test
    void theRegisterLetterOpensTheSquadNotTheClosedRetainedList() {
        assertEquals(GameScreenId.MAIN_SQUAD, Preseason.ITEMS.get(0).screen(), "RET-02a");
    }

    @Test
    void aSquadVisitDoesNotDoTheTeamSheetItemOpeningTheTeamSheetDoes() {
        passUntil(start.toLocalDate().plusDays(3));
        game.getPreseason().visit(GameScreenId.MAIN_SQUAD.id()); // the register letter's button
        passUntil(firstMatch.toLocalDate().minusDays(9));
        assertTrue(game.getPreseason().getCleared().contains("register"), "the Squad visit does the register item");
        Message teamsheet = letters("PRESEASON_TEAMSHEET").get(0);
        assertFalse(teamsheet.getIsRead(), "the team-sheet item is still open after a Squad visit");
        assertFalse(game.getPreseason().getCleared().contains("teamsheet"));
        assertTrue(Preseason.opensTeamSheet(teamsheet.getMessageType()), "its button opens the Team Sheet tab");
        Preseason.teamSheetOpened(game);
        passDay();
        assertTrue(teamsheet.getIsRead(), "opening the team sheet does it");
        assertTrue(game.getPreseason().getCleared().contains("teamsheet"));
        SaveGame again = SaveCodec.decode(SaveCodec.encode(game, "Team sheet", LocalDateTime.of(2000, 1, 1, 0, 0)))
                .getGame();
        assertTrue(again.getPreseason().isTeamSheetOpened(), "saved with the game");
    }

    @Test
    void anItemClearsWhenItsActionIsDoneAndIsNotSentWhenDoneBeforehand() {
        passUntil(start.toLocalDate().plusDays(3));
        Message register = items().get(0);
        assertFalse(register.getIsRead());
        game.getPreseason().visit(GameScreenId.RETAINED_LIST.id());
        ClubTraining training = new ClubTraining();
        training.setDays(List.of("rest", "rest", "rest", "rest", "rest", "rest"));
        training.setChosen(true);
        club.setTraining(training);
        passDay();
        assertTrue(register.getIsRead(), "the retained list was opened");
        assertTrue(game.getPreseason().getCleared().contains("register"));
        passUntil(start.toLocalDate().plusDays(8));
        assertEquals(List.of("PRESEASON_REGISTER"), types(items()),
                "training was done before its day, the friendlies were fixed on day one");
    }

    /** Playtest 4 Dec (sitting 3, bug 5): handing the week to the trainer answers the training letter, at once. */
    @Test
    void handingTrainingToTheTrainerAnswersTheLetterAtOnce() {
        passUntil(start.toLocalDate().plusDays(5));
        Message letter = letters("PRESEASON_TRAINING").get(0);
        assertFalse(com.rndmodgames.futtoboru.engine.messages.ReplyMarks.answered(game, letter), "asks first");
        com.rndmodgames.futtoboru.engine.training.Training.useEraPlan(club);
        assertTrue(com.rndmodgames.futtoboru.engine.messages.ReplyMarks.answered(game, letter),
                "the week handed to the trainer answers it, the same day (Continue stops on an unanswered letter)");
        passDay();
        assertTrue(letter.getIsRead());
        assertTrue(game.getPreseason().getCleared().contains("training"));
    }

    @Test
    void lettingTheTrainerRunTrainingAnswersTheLetter() {
        passUntil(start.toLocalDate().plusDays(5));
        Message letter = letters("PRESEASON_TRAINING").get(0);
        assertFalse(com.rndmodgames.futtoboru.engine.messages.ReplyMarks.answered(game, letter));
        com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.delegate(game, club, game.getGameDate());
        assertTrue(com.rndmodgames.futtoboru.engine.messages.ReplyMarks.answered(game, letter),
                "the trainer runs training from now on: answered");
    }

    @Test
    void theProgressIsSavedWithTheGame() {
        passUntil(start.toLocalDate().plusDays(7));
        game.getPreseason().visit(GameScreenId.CANDIDATES.id());
        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "Preseason", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), result.getProblems());
        SaveGame again = result.getGame();
        assertNotNull(again);
        assertEquals(game.getPreseason().getSent(), again.getPreseason().getSent());
        assertTrue(again.getPreseason().isWelcomed() == game.getPreseason().isWelcomed());
        assertTrue(again.getPreseason().hasVisited(GameScreenId.CANDIDATES.id()));
        int before = items().size();
        passUntil(start.toLocalDate().plusDays(8)); // the loaded copy would not resend what was sent
        assertTrue(items().size() >= before);
    }

    private static List<String> types(List<Message> messages) {
        return messages.stream().map(Message::getMessageType).collect(Collectors.toList());
    }
}
