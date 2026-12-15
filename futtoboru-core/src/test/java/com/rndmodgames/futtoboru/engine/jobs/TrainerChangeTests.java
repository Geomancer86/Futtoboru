package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRN-02: the AI clubs' committees review their trainers after the season (a poor season, a weak man), a capable man
 * leaves a smaller club for a bigger one, the dismissed men are on the market with a reason, and the player reads a
 * line when a rival changes trainer. Every change goes through TRN-01's calls.
 */
@Tag("slow")
class TrainerChangeTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private Club ai;
    private LocalDateTime day;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
        for (Club c : ContractManager.uniqueClubs(game)) {
            c.setClubBalance(new BigDecimal("500"));
            if (ai == null && c != mine && StaffRoles.trainerOf(game, c) != null) {
                ai = c;
            }
        }
        assertNotNull(ai);
    }

    private void passDays(int n) {
        for (int i = 0; i < n; i++) {
            day = day.plusDays(1);
            StaffRoles.ensure(game, day, application.random());
            TrainerHiring.daily(game, day, application.random());
        }
    }

    private static void skill(Person man, int physical) {
        man.setJudgement(new StaffJudgement(physical, physical, physical, physical, null, new ArrayList<>()));
    }

    private static void band(Club club, int pence) {
        if (club.getCommittee() == null) {
            club.setCommittee(new ClubCommittee());
        }
        club.getCommittee().setWageBandPence(pence);
    }

    private List<Message> messages(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------ the AI's rule

    @Test
    void theCommitteeJudgesAManOfOneOrTwoStarsWeak() {
        Person man = StaffRoles.trainerOf(game, ai);
        skill(man, 5);
        assertTrue(TrainerHiring.judgedWeak(man), "a raw hand");
        skill(man, 15);
        assertFalse(TrainerHiring.judgedWeak(man), "a capable man");
    }

    @Test
    void aClubInTheBottomThirdOfItsTableHadAPoorSeason() {
        assertFalse(TrainerHiring.poorSeason(game, ai), "no season played yet");
        List<Club> clubs = new ArrayList<>(ContractManager.uniqueClubs(game));
        com.rndmodgames.futtoboru.data.League league = new com.rndmodgames.futtoboru.data.League();
        league.setLeagueClubs(new ArrayList<>(clubs));
        ai.setCurrentLeague(league);
        for (Club c : clubs) {
            c.setMatchesPlayed(22);
            c.setPoints(30);
        }
        ai.setPoints(0);
        assertTrue(TrainerHiring.poorSeason(game, ai), "last in the table");
        // FIX-ARG68-E: after two rounds the table says nothing: 15 clubs gave notice on the first motion day
        for (Club c : clubs) {
            c.setMatchesPlayed(2);
        }
        assertFalse(TrainerHiring.poorSeason(game, ai), "last after two matches is not a poor season");
        for (Club c : clubs) {
            c.setMatchesPlayed(22);
        }
        ai.setPoints(60);
        assertFalse(TrainerHiring.poorSeason(game, ai), "top of the table");
    }

    @Test
    void theReviewDismissesOnlyForAReasonAndDrawsTheSameEachTime() {
        Person man = StaffRoles.trainerOf(game, ai);
        skill(man, 20);
        for (int year = 1889; year < 1990; year++) {
            assertNull(TrainerHiring.review(game, ai, LocalDateTime.of(year, 5, 1, 9, 0), application.random()),
                    "a first-rate man after an ordinary season keeps his post");
        }
        skill(man, 5);
        int dismissed = 0;
        for (int year = 1889; year < 1990; year++) {
            LocalDateTime may = LocalDateTime.of(year, 5, 1, 9, 0);
            String reason = TrainerHiring.review(game, ai, may, application.random());
            assertEquals(reason, TrainerHiring.review(game, ai, may, application.random()), "deterministic");
            if (reason != null) {
                assertEquals(TrainerSearch.REASON_WEAK, reason);
                dismissed++;
            }
        }
        assertTrue(dismissed > 0 && dismissed < 101, "a weak man is sometimes let go, not always: " + dismissed);
    }

    @Test
    void onTheReviewDayAnAiClubAdvertisesReadsTheApplicantsAndEngagesByThePlayersPath() {
        Person old = StaffRoles.trainerOf(game, ai);
        skill(old, 4);
        int year = 1889;
        while (TrainerHiring.review(game, ai, LocalDateTime.of(year, 5, 1, 9, 0), application.random()) == null) {
            year++;
        }
        day = LocalDateTime.of(year, 4, 30, 9, 0).plusDays(TrainerHiring.reviewOffset(ai)); // NAC67-36: the club's own day
        game.setGameDate(day);
        passDays(1);
        TrainerSearch s = TrainerHiring.searchOf(game, ai);
        assertNotNull(s, "the committee gave notice on the review day");
        assertEquals(TrainerSearch.REASON_WEAK, s.getReason());
        assertNotNull(s.getAdvertised(), "and advertised the post as the player does");
        assertTrue(messages(TrainerHiring.MSG_RIVAL).stream().anyMatch(m -> m.getPlainTextMessage()
                .contains(ai.getName()) && m.getPlainTextMessage().contains(old.getLastname())),
                "the player reads that a rival gave its trainer notice");
        passDays(TrainerHiring.NOTICE_DAYS + 1);
        Person now = StaffRoles.trainerOf(game, ai);
        assertNotNull(now, "the post is filled");
        assertNotEquals(old, now, "by another man");
        assertEquals(TrainerSearch.FILLED, s.getStatus(), "by the committee's vote on an applicant");
        assertTrue(messages(TrainerHiring.MSG_RIVAL).stream().anyMatch(m -> m.getPlainTextMessage()
                .contains(now.getLastname())), "and that it engaged a new man");
        assertNull(old.getCurrentClubId(), "the old man is out of work");
    }

    @Test
    void thePlayersCommitteeIsNeverReviewedByTheAi() {
        skill(StaffRoles.trainerOf(game, mine), 3);
        Person old = StaffRoles.trainerOf(game, mine);
        day = LocalDateTime.of(1889, 4, 30, 9, 0);
        passDays(1);
        assertNull(TrainerHiring.searchOf(game, mine));
        assertEquals(old, StaffRoles.trainerOf(game, mine));
    }

    // ------------------------------------------------------------------------------------------ the market

    @Test
    void aDismissedManIsOnTheMarketWithTheReasonAndAnyClubMayHaveHim() {
        Person old = StaffRoles.trainerOf(game, ai);
        TrainerHiring.dismiss(game, ai, day, TrainerSearch.REASON_POOR_SEASON);
        assertTrue(TrainerHiring.market(game, 6).isEmpty(), "he serves his notice first");
        passDays(TrainerHiring.NOTICE_DAYS + 1);
        List<TrainerHiring.MarketMan> market = TrainerHiring.market(game, 6);
        TrainerHiring.MarketMan entry = market.stream().filter(m -> m.man() == old).findFirst().orElse(null);
        assertNotNull(entry, "on the market");
        assertEquals(ai, entry.club());
        assertEquals(LanguageModLoader.getValue("trainer_reason_poor_season"), entry.why());
        String line = TrainerHiring.marketLine(entry);
        assertTrue(line.contains(old.getLastname()) && line.contains(ai.getName()) && line.contains(entry.why()), line);
        assertFalse(TrainerHiring.hasDismissed(game, mine, old.getId()), "the player's club may engage him");
        assertTrue(TrainerHiring.hasDismissed(game, ai, old.getId()), "his old club does not take him back");
    }

    @Test
    void aManEngagedElsewhereLeavesTheMarket() {
        Person old = StaffRoles.trainerOf(game, ai);
        TrainerHiring.dismiss(game, ai, day);
        passDays(TrainerHiring.NOTICE_DAYS + 1);
        assertTrue(TrainerHiring.market(game, 6).stream().anyMatch(m -> m.man() == old));
        old.setCurrentClubId(mine.getId());
        assertFalse(TrainerHiring.market(game, 6).stream().anyMatch(m -> m.man() == old));
    }

    // ------------------------------------------------------------------------------------- the bigger club

    @Test
    void aCapableManAtASmallerClubIsTheOneABiggerClubCanDraw() {
        Person theirs = StaffRoles.trainerOf(game, ai);
        skill(theirs, 20);
        band(mine, 600);
        band(ai, 300);
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine && c != ai) {
                band(c, 900);
            }
        }
        TrainerSearch s = new TrainerSearch(mine.getId(), day, day.plusDays(21));
        assertEquals(ai, TrainerHiring.poachTarget(game, mine, s));
        assertNull(TrainerHiring.poachTarget(game, ai, new TrainerSearch(ai.getId(), day, day.plusDays(21))),
                "nobody leaves a bigger club for a smaller one");
        skill(theirs, 10);
        assertNull(TrainerHiring.poachTarget(game, mine, s), "an ordinary man is not worth drawing");
    }

    /** an open search of {@code club} whose applicants are in, with {@code man} drawn from {@code from} */
    private TrainerSearch drawn(Club club, Person man, Club from) {
        TrainerHiring.dismiss(game, club, day);
        TrainerHiring.advertise(game, club, day);
        passDays(TrainerHiring.APPLICANTS_AFTER_DAYS);
        TrainerSearch s = TrainerHiring.searchOf(game, club);
        s.getApplicants().add(man.getId());
        s.getAsks().add(TrainerHiring.ASK_MIN_PENCE);
        s.setPoached(man.getId(), from.getId());
        return s;
    }

    @Test
    void thePlayerEngagesAnotherClubsTrainerWhoLeavesItAndItChangesByTheSamePath() {
        Person theirs = StaffRoles.trainerOf(game, ai);
        TrainerSearch s = drawn(mine, theirs, ai);
        assertNotNull(TrainerHiring.poachNote(game, s, theirs.getId()), "the applicant's line says where he is");
        TrainerHiring.Outcome o = TrainerHiring.engage(game, mine, theirs.getId(), day);
        assertEquals(TrainerHiring.Result.ENGAGED, o.result());
        TrainerSearch left = TrainerHiring.searchOf(game, ai);
        assertNotNull(left, "his old club changes its trainer");
        assertEquals(TrainerSearch.REASON_LEFT, left.getReason());
        assertEquals(mine.getId(), left.getLeftFor());
        assertNotNull(left.getAdvertised(), "the AI club advertises at once");
        assertTrue(messages(TrainerHiring.MSG_RIVAL).stream().anyMatch(m -> m.getPlainTextMessage()
                .contains(theirs.getLastname())), "the player reads that he leaves them");
        assertEquals(theirs, StaffRoles.trainerOf(game, ai), "he serves his week");
        passDays(TrainerHiring.NOTICE_DAYS);
        assertEquals(theirs, StaffRoles.trainerOf(game, mine), "then he is the player's trainer");
        assertEquals(mine.getId(), theirs.getCurrentClubId());
        assertNotEquals(theirs, StaffRoles.trainerOf(game, ai));
        assertFalse(TrainerHiring.market(game, 6).stream().anyMatch(m -> m.man() == theirs), "never on the market");
    }

    @Test
    void anAiClubDrawsThePlayersTrainerAndThePlayerGetsALetter() {
        Person ours = StaffRoles.trainerOf(game, mine);
        TrainerSearch s = drawn(ai, ours, mine);
        // the AI committee chose on the day; engage him as it would have
        s.engage(null, 0, null);
        TrainerHiring.Outcome o = TrainerHiring.engage(game, ai, ours.getId(), day);
        assertEquals(TrainerHiring.Result.ENGAGED, o.result());
        TrainerSearch left = TrainerHiring.searchOf(game, mine);
        assertNotNull(left);
        assertEquals(TrainerSearch.REASON_LEFT, left.getReason());
        assertNull(left.getAdvertised(), "the player advertises himself");
        assertEquals(1, messages(TrainerHiring.MSG_LEFT).size(), "the player is told");
        passDays(TrainerHiring.NOTICE_DAYS);
        assertEquals(ours, StaffRoles.trainerOf(game, ai));
        assertNull(StaffRoles.trainerOf(game, mine), "the post is open for the player's own advert");
    }

    @Test
    void aManWhoseClubOpenedItsOwnSearchCannotBeDrawn() {
        Person theirs = StaffRoles.trainerOf(game, ai);
        drawn(mine, theirs, ai);
        TrainerHiring.dismiss(game, ai, day);
        assertEquals(TrainerHiring.Result.NOT_AVAILABLE, TrainerHiring.engage(game, mine, theirs.getId(), day).result());
    }

    @Test
    void theReasonAndTheDrawnManSurviveASave() {
        Person theirs = StaffRoles.trainerOf(game, ai);
        drawn(mine, theirs, ai);
        TrainerHiring.engage(game, mine, theirs.getId(), day);
        SaveGame back = SaveCodec.decode(SaveCodec.encode(game, "TRN-02", day)).getGame();
        TrainerSearch was = TrainerHiring.searchOf(game, ai);
        TrainerSearch s = TrainerHiring.searchOf(back, back.getClubById(ai.getId()));
        assertEquals(was.getReason(), s.getReason());
        assertEquals(was.getLeftFor(), s.getLeftFor());
        TrainerSearch ours = TrainerHiring.searchOf(back, back.getClubById(mine.getId()));
        assertEquals(theirs.getId(), ours.getPoached());
        assertEquals(ai.getId(), ours.getPoachedFrom());
    }
}
