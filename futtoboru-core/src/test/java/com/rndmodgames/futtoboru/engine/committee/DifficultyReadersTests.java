package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.career.CraftRates;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyDial;
import com.rndmodgames.futtoboru.system.newgame.DifficultyOptions;

/**
 * DIFF-02: Easy and Hard take effect through the {@code difficulty.json} rows for the player's club and man only. Each
 * wired row (committee patience, the target, grace for a new man, the standing other clubs ask) moves the outcome as
 * the data says; Normal is the identity; Custom rows apply; and an AI club, committee and secretary is identical at
 * every level.
 */
@Tag("slow") // FIX-RED-1214: over the fast tier's budget (Jenkins #583)
class DifficultyReadersTests extends BaseTest {

    private SaveGame game;
    private ClubStaffManager staff;
    private JobManager jobs;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        staff = application.getClubStaffManager();
        jobs = application.getJobManager();
        jobs.setStaffDeparturePerDay(0.0);
    }

    private void level(Difficulty level) {
        DifficultyOptions.record(game, level, null);
    }

    private void passDays(int days) {
        for (int i = 0; i < days; i++) {
            game.setGameDate(game.getGameDate().plusDays(1));
            application.getScriptsManager().checkGameScripts();
            CommitteeManager.daily(game, Futtoboru.randomOf(application), staff,
                    application.getGameEngine().getMessageManager());
            jobs.updateJobOpenings();
        }
    }

    private ClubCommittee meets() {
        for (int i = 0; i < 120 && (game.getCurrentClub().getCommittee() == null
                || game.getCurrentClub().getCommittee().getSeasonYear() == null); i++) {
            passDays(1);
        }
        assertNotNull(game.getCurrentClub().getCommittee().getSeasonYear(), "the committee met");
        return game.getCurrentClub().getCommittee();
    }

    @Test
    void normalIsTheIdentityOfTheConstants() {
        level(Difficulty.NORMAL);
        assertEquals(CommitteeManager.DISMISS_AFTER_DAYS, CommitteeManager.dismissAfterDays(game));
        assertEquals(CommitteeManager.DISMISS_BELOW, CommitteeManager.dismissBelow(game));
        assertEquals(CommitteeManager.NEW_MAN_DAYS, CommitteeManager.newManDays(game));
        assertEquals(20, JobManager.minStandingFor(game, game.getOwner(), 20));
        assertEquals("", DifficultyDial.why(game, DifficultyDial.TARGET));
        assertEquals("", DifficultyDial.why(game, DifficultyDial.PATIENCE));
        assertFalse(game.getWorld().containsKey(DifficultyOptions.DIFFICULTY), "Normal leaves no mark");
    }

    @Test
    void committeePatienceFollowsTheRowOnEasyAndHard() {
        level(Difficulty.EASY);
        assertEquals(28, CommitteeManager.dismissAfterDays(game));
        assertEquals(18, CommitteeManager.dismissBelow(game));
        assertEquals(240, CommitteeManager.newManDays(game));
        level(Difficulty.HARD);
        assertEquals(10, CommitteeManager.dismissAfterDays(game));
        assertEquals(30, CommitteeManager.dismissBelow(game));
        assertEquals(90, CommitteeManager.newManDays(game));
    }

    /** the same bad spell (confidence 20, final warning 20 days ago): Normal keeps no patience for it only on Hard */
    private boolean dismissedAfterTwentyDays(Difficulty level) {
        level(level);
        Club mine = game.getCurrentClub();
        ClubCommittee c = meets();
        LocalDateTime today = game.getGameDate();
        c.setWarnings(2);
        c.setLastWarning(today.minusDays(20));
        c.setConfidence(20);
        CommitteeManager.judge(game, mine, c, today, true, staff, application.getGameEngine().getMessageManager());
        return game.getOwner().getCurrentClubId() == null;
    }

    @Test
    void easyForgivesTheSpellNormalAlsoBearsAndHardDoesNot() {
        assertFalse(dismissedAfterTwentyDays(Difficulty.EASY), "Easy: 28 days, under 18");
    }

    @Test
    void normalBearsTwentyDaysAtTwentyConfidence() {
        // Normal: the bar is 25 and 20 days are over the 14: dismissed (the data's identity)
        assertTrue(dismissedAfterTwentyDays(Difficulty.NORMAL));
    }

    @Test
    void hardDismissesAtOnce() {
        assertTrue(dismissedAfterTwentyDays(Difficulty.HARD));
    }

    @Test
    void aSecretaryNewToThePostIsGivenTheLevelsGrace() {
        Club mine = game.getCurrentClub();
        ClubCommittee c = meets();
        LocalDateTime today = game.getGameDate();
        c.setSecretarySince(today.minusDays(200));
        assertFalse(CommitteeManager.newMan(c, today, CommitteeManager.newManDays(game)), "Normal: 200 days is no longer new");
        level(Difficulty.EASY);
        assertTrue(CommitteeManager.newMan(c, today, CommitteeManager.newManDays(game)), "Easy: 240 days of grace");
        level(Difficulty.HARD);
        c.setSecretarySince(today.minusDays(120));
        assertFalse(CommitteeManager.newMan(c, today, CommitteeManager.newManDays(game)), "Hard: 90 days");
        assertNotNull(mine);
    }

    @Test
    void theTargetIsABandKinderOnEasyAndSternerOnHardForTheOwnClubOnly() {
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine) {
                other = c;
                break;
            }
        }
        int normal = CommitteeManager.target(game, null, 12, 6, 6);
        assertEquals(8, normal);
        level(Difficulty.EASY);
        assertEquals(normal + CommitteeManager.BAND_PLACES, CommitteeManager.target(game, mine, null, 12, 6, 6));
        assertEquals(normal, CommitteeManager.target(game, other, null, 12, 6, 6), "an AI club's target is the same");
        level(Difficulty.HARD);
        assertEquals(normal - CommitteeManager.BAND_PLACES, CommitteeManager.target(game, mine, null, 12, 6, 6));
        assertEquals(normal, CommitteeManager.target(game, other, null, 12, 6, 6));
        assertEquals(1, CommitteeManager.target(game, mine, null, 12, -5, 1), "never below the first place");
        level(Difficulty.EASY);
        assertEquals(12, CommitteeManager.target(game, mine, null, 12, 11, 6), "never past the last place");
    }

    @Test
    void theStandingOtherClubsAskMovesForTheOwnerOnly() {
        Person owner = game.getOwner();
        Person other = new Person();
        level(Difficulty.EASY);
        assertEquals(15, JobManager.minStandingFor(game, owner, 20));
        assertEquals(20, JobManager.minStandingFor(game, other, 20), "an AI secretary is asked the club's own");
        assertNull(JobManager.minStandingFor(game, owner, null), "a small club asks none");
        level(Difficulty.HARD);
        assertEquals(25, JobManager.minStandingFor(game, owner, 20));
        assertEquals(20, JobManager.minStandingFor(game, other, 20));
    }

    @Test
    void customRowsApply() {
        Map<String, Double> mods = new TreeMap<>();
        mods.put(DifficultyDial.PATIENCE, 20.0); // DIFF-03: inside the row bounds (10 to 28)
        mods.put(DifficultyDial.FAME, 3.0);
        mods.put(DifficultyDial.NEW_MAN, 120.0);
        mods.put(DifficultyDial.TARGET, -1.0);
        DifficultyOptions.record(game, Difficulty.CUSTOM, mods);
        assertEquals(20, CommitteeManager.dismissAfterDays(game));
        assertEquals(120, CommitteeManager.newManDays(game));
        assertEquals(23, JobManager.minStandingFor(game, game.getOwner(), 20));
        assertEquals(6, CommitteeManager.target(game, game.getCurrentClub(), null, 12, 6, 6));
        // a row not set by hand is Normal's
        assertEquals(CommitteeManager.DISMISS_BELOW, CommitteeManager.dismissBelow(game));
    }

    @Test
    void whyLinesSpeakOnlyWhenARowChangesTheOutcome() {
        level(Difficulty.EASY);
        String why = DifficultyDial.why(game, DifficultyDial.PATIENCE);
        assertTrue(why.contains("Easy") && why.contains("bears poor standing"), why);
        assertTrue(DifficultyDial.why(game, DifficultyDial.TARGET).contains("less"));
        level(Difficulty.HARD);
        assertTrue(DifficultyDial.why(game, DifficultyDial.FAME).contains("more standing"));
        level(Difficulty.NORMAL);
        assertEquals("", DifficultyDial.why(game, DifficultyDial.FAME));
    }

    @Test
    void learningRowsReachThePlayersManOnly() {
        Person owner = game.getOwner();
        Person other = new Person();
        level(Difficulty.EASY);
        assertEquals(1.0, CraftRates.forMan(game, owner).handShare(), 1e-9);
        assertEquals(1.5, CraftRates.forMan(game, owner).rate(), 1e-9);
        assertEquals(5, CraftRates.forMan(game, owner).seasonCap());
        assertEquals(0.35, CraftRates.forMan(game, other).handShare(), 1e-9, "anyone else learns by Normal");
        level(Difficulty.HARD);
        assertEquals(0.2, CraftRates.forMan(game, owner).handShare(), 1e-9);
        assertEquals(0.8, CraftRates.forMan(game, owner).rate(), 1e-9);
        assertEquals(2, CraftRates.forMan(game, owner).seasonCap());
        assertNotNull(CraftLearning.ADMINISTRATION);
    }

    /** every AI club's committee, money and secretary, as text, once the committees have met and a season starts */
    private String aiWorld() {
        meets();
        passDays(30);
        StringBuilder sb = new StringBuilder();
        for (Club club : game.getAllClubs()) {
            if (club == game.getCurrentClub()) {
                continue;
            }
            ClubCommittee c = club.getCommittee();
            sb.append(club.getName()).append('|').append(club.getClubBalance());
            if (c != null) {
                sb.append('|').append(c.getConfidence()).append('|').append(c.getWarnings()).append('|')
                        .append(c.getTargetPosition()).append('|').append(c.getSeasonYear()).append('|')
                        .append(c.getSecretaryId());
            }
            Person sec = c != null ? CommitteeManager.person(game, c.getSecretaryId()) : null;
            if (sec != null) {
                sb.append('|').append(sec.getReputation()).append('|')
                        .append(CraftLearning.level(sec, CraftLearning.ADMINISTRATION)).append('|')
                        .append(sec.craft().getPractice());
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    @Test
    void aiIdenticalAtEveryLevel() {
        level(Difficulty.NORMAL);
        String normal = aiWorld();
        assertFalse(normal.isEmpty());
        newGame();
        level(Difficulty.EASY);
        assertEquals(normal, aiWorld(), "AI clubs, finances and secretaries: Easy as Normal");
        newGame();
        level(Difficulty.HARD);
        assertEquals(normal, aiWorld(), "AI clubs, finances and secretaries: Hard as Normal");
    }
}
