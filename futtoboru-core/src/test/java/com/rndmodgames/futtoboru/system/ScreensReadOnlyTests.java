package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.AnnualMeetingPage;
import com.rndmodgames.futtoboru.engine.season.SeasonPage;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;

/**
 * BUG-07a: a screen only reads. The posts, pools and R-04 counts exist when the career is built; the reads the
 * Candidates and Club info screens make leave the save's fingerprint as it was.
 */
@Tag("slow")
class ScreensReadOnlyTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void candidatesAndClubInfo() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        assertNotNull(game.getCandidatePoolSeason(), "the pools are set up with the career");
        assertNotNull(StaffRoles.trainerOf(game, game.getCurrentClub()), "the trainer too");
        assertEquals(true, game.isKnowledgeCounted(), "R-04 counted once, at set-up");
        String before = GameFingerprint.of(game).toString();
        LocalDate day = game.getGameDate().toLocalDate();

        // what Club info reads
        StaffRoles.trainerOf(game, game.getCurrentClub());
        StaffRoles.secretaryOf(game, game.getCurrentClub());
        // what Candidates reads
        var men = CandidatePools.inRegion(game, CandidatePools.regionOf(game.getCurrentClub()).dataId());
        assertFalse(men.isEmpty());
        for (Candidate c : men) {
            Perception.report(game, c.getPlayer(), c, application.random());
            Signings.wantedShillings(game, game.getCurrentClub(), c.getPlayer(), day, application.random());
        }
        assertEquals(before, GameFingerprint.of(game).toString());
    }

    /**
     * BUG-07b: the squad list and player card read an AI club's sheet with {@code TeamSheets.peek}: nothing is stored
     * on the club, and the sheet the engine makes later ({@code standing}) is the same pick. Club detail makes no
     * job opening and the Cup draw screen no draw; the engine does (JobManager.updateJobOpenings, AuthorityManager).
     */
    @Test
    void clubDetailSheetAndDraw() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        String before = GameFingerprint.of(game).toString();
        int checked = 0;
        for (Club club : game.getAllClubs()) {
            if (club == null || TeamSheets.isManaged(club, game) || club.getTeamSheet() != null) {
                continue;
            }
            TeamSheet seen = TeamSheets.peek(club);
            assertNotNull(seen);
            assertEquals(null, club.getTeamSheet(), "peek stores nothing on " + club.getName());
            TeamSheet made = TeamSheets.standing(club);
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                assertEquals(made.getPlayerId(s), seen.getPlayerId(s), club.getName() + " slot " + s);
            }
            checked++;
        }
        assertFalse(checked == 0, "some AI club had no standing sheet yet");
        // jobs, fixtures and editions stay as they were
        assertEquals(before, GameFingerprint.of(game).toString());
    }

    /** UI-REG: the Registrations and approaches screen reads its four blocks and stores nothing. */
    @Test
    void registrationsScreen() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        String before = GameFingerprint.of(game).toString();
        for (var section : com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Section.values()) {
            com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.rows(game, club, section,
                    game.getGameDate());
        }
        assertEquals(before, GameFingerprint.of(game).toString());
    }

    /** FAN-01: the supporters' line on the Committee screen and in the paper reads the mood and stores nothing. */
    @Test
    void supportersLine() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        com.rndmodgames.futtoboru.engine.fans.Supporters.of(club).addCauses(java.util.List.of(
                new com.rndmodgames.futtoboru.data.CommitteeMover(game.getGameDate(), "win", true, 4, null)));
        String before = GameFingerprint.of(game).toString();
        assertNotNull(com.rndmodgames.futtoboru.engine.fans.Supporters.line(club.getSupporters(), 3));
        assertEquals(before, GameFingerprint.of(game).toString());
    }

    /** AGM-01b: the annual meeting screen reads its page (and the committee's view of next season) and stores nothing. */
    @Test
    void annualMeetingPage() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        game.getAnnualMeetings().add(AnnualMeeting.build(club,
                CommitteeManager.ensure(game, club, application.random()), null, 3, 8, 1888,
                game.getGameDate().minusDays(300), game.getGameDate()));
        String before = GameFingerprint.of(game).toString();
        assertNotNull(AnnualMeetingPage.of(game, club));
        assertEquals(before, GameFingerprint.of(game).toString());
    }

    /** AN-01: the season page reads the stored facts (and the list of seasons) and stores nothing. */
    @Test
    void seasonPage() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        AnnualMeetingRecord record = AnnualMeeting.build(club,
                CommitteeManager.ensure(game, club, application.random()), null, 3, 8, 1888,
                game.getGameDate().minusDays(300), game.getGameDate());
        record.setSeasonFacts(SeasonPage.facts(club, null, game.getGameDate().minusDays(300), game.getGameDate(), game));
        game.getAnnualMeetings().add(record);
        String before = GameFingerprint.of(game).toString();
        assertNotNull(SeasonPage.of(game, club, 1888));
        assertEquals(1, SeasonPage.years(game, club).size());
        assertEquals(before, GameFingerprint.of(game).toString());
    }

    /** FC-01c: the gate book on Schedule and the arrange panel's forecast read and store nothing. */
    @Test
    void gateBook() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        String before = GameFingerprint.of(game).toString();
        assertNotNull(com.rndmodgames.futtoboru.engine.finances.GateBook.of(game, club));
        com.rndmodgames.futtoboru.engine.finances.GateBook.forecastFriendly(game, club,
                game.getGameDate().toLocalDate().plusDays(14));
        assertEquals(before, GameFingerprint.of(game).toString());
    }
}
