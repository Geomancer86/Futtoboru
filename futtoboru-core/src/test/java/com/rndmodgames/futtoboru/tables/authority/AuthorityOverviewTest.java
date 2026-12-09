package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** PT-D01, headless: the data the Authorities screen lists. */
class AuthorityOverviewTest {

    private static SaveGame game() {
        SaveGame game = new SaveGame();
        game.setGameStartDate(LocalDateTime.of(1888, 9, 8, 4, 0));
        game.setGameDate(LocalDateTime.of(1888, 12, 1, 4, 0));
        return game;
    }

    @Test
    void circularsAreTheBodiesEventsAnnouncedSinceTheStartNewestFirst() {
        EraProfile era = EraProfile.loadDefault();
        List<AuthorityOverview.Circular> list = AuthorityOverview.circulars(era, game(), LocalDate.of(1889, 6, 30),
                Integer.MAX_VALUE);
        assertFalse(list.isEmpty());
        LocalDate previous = LocalDate.MAX;
        for (AuthorityOverview.Circular c : list) {
            assertTrue(AuthorityOverview.bodies().contains(c.event().authority()), "no press items: " + c.event().id());
            assertFalse(c.event().announced().isBefore(LocalDate.of(1888, 9, 8)), "history before the start is not sent");
            assertFalse(c.event().announced().isAfter(LocalDate.of(1889, 6, 30)));
            assertFalse(c.event().announced().isAfter(previous), "newest first");
            previous = c.event().announced();
        }
        // the cap holds
        assertTrue(AuthorityOverview.circulars(era, game(), LocalDate.of(1889, 6, 30), 3).size() <= 3);
        assertTrue(AuthorityOverview.circulars(null, game(), LocalDate.of(1889, 1, 1), 5).isEmpty());
    }

    @Test
    void aCircularNotYetEffectiveIsNotInForce() {
        EraProfile era = EraProfile.loadDefault();
        LocalDate today = LocalDate.of(1889, 6, 30);
        List<AuthorityOverview.Circular> list = AuthorityOverview.circulars(era, game(), today, 50);
        for (AuthorityOverview.Circular c : list) {
            assertEquals(!c.event().effective().isAfter(today), c.inForce());
        }
        assertEquals(list.stream().filter(c -> "ifab".equals(c.event().authority())).count(),
                AuthorityOverview.circularCount(era, game(), today, "ifab"));
    }

    @Test
    void pendingRegistrationsOfTheClubByApprovalDay() {
        SaveGame game = game();
        Club club = new Club();
        club.setId(7L);
        Registration late = new Registration(1L, 7L, 1888, game.getGameDate());
        late.setApproval(LocalDateTime.of(1888, 12, 9, 0, 0));
        Registration soon = new Registration(2L, 7L, 1888, game.getGameDate());
        soon.setApproval(LocalDateTime.of(1888, 12, 3, 0, 0));
        Registration other = new Registration(3L, 8L, 1888, game.getGameDate());
        other.setApproval(LocalDateTime.of(1888, 12, 2, 0, 0));
        Registration done = new Registration(4L, 7L, 1888, game.getGameDate());
        done.setApproval(LocalDateTime.of(1888, 12, 2, 0, 0));
        done.setStatus(Registration.APPROVED);
        game.getRegistrations().addAll(List.of(late, soon, other, done));

        assertEquals(List.of(soon, late), AuthorityOverview.pendingRegistrations(game, club));
        assertTrue(AuthorityOverview.pendingRegistrations(game, null).isEmpty());
    }

    @Test
    void theAnnualMeetingWaitsUntilHeld() {
        Club club = new Club();
        club.setId(5L);
        League league = new League();
        assertNull(AuthorityOverview.meeting(league, club));
        CompetitionEdition edition = new CompetitionEdition();
        ReElection vote = new ReElection();
        vote.setPlaces(4);
        vote.setMeeting(LocalDateTime.of(1889, 6, 1, 0, 0));
        vote.getRetiringIds().addAll(List.of(5L, 6L, 7L, 8L));
        edition.setReElection(vote);
        league.getEditions().add(edition);

        AuthorityOverview.Meeting m = AuthorityOverview.meeting(league, club);
        assertNotNull(m);
        assertEquals(4, m.places());
        assertEquals(4, m.retiring());
        assertTrue(m.ourClubRetiring());

        vote.setHeld(true);
        assertNull(AuthorityOverview.meeting(league, club));
    }

    @Test
    void lettersAreTheAuthorityCategoryNewestFirstWithTheUnreadCount() {
        SaveGame game = game();
        game.getAllMessages().add(letter("old", MessageCategory.AUTHORITY, 1, true, false));
        game.getAllMessages().add(letter("new", MessageCategory.AUTHORITY, 5, false, false));
        game.getAllMessages().add(letter("deleted", MessageCategory.AUTHORITY, 6, false, true));
        game.getAllMessages().add(letter("other", null, 7, false, false));

        List<Message> letters = AuthorityOverview.letters(game);
        assertEquals(List.of("new", "old"), letters.stream().map(Message::getTitle).toList());
        assertEquals(1, AuthorityOverview.unread(letters));
        assertTrue(AuthorityOverview.letters(null).isEmpty());
    }

    private static Message letter(String title, MessageCategory category, int day, boolean read, boolean deleted) {
        Message m = new Message();
        m.setTitle(title);
        m.setCategory(category);
        m.setMessageTime(LocalDateTime.of(1888, 10, day, 0, 0));
        m.setIsRead(read);
        m.setIsDeleted(deleted);
        return m;
    }
}
