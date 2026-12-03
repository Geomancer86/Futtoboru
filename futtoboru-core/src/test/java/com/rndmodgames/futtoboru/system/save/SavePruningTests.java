package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.system.SaveGame;

/** SAVE-02: what {@link SavePruning} sheds and, above all, what it keeps. */
class SavePruningTests {

    static final LocalDateTime TODAY = LocalDateTime.of(1891, 4, 20, 4, 0);
    static final LocalDateTime OLD = TODAY.minusDays(SavePruning.LETTER_KEEP_DAYS + 30);
    static final LocalDateTime RECENT = TODAY.minusDays(30);

    private long ids = 100;

    private Message letter(SaveGame game, String kind, LocalDateTime when, boolean read) {
        Message m = new Message();
        m.setId(ids++);
        m.setMessageType(kind);
        m.setTitle(kind + " " + m.getId());
        m.setMessageTime(when);
        m.setIsRead(read);
        game.getAllMessages().add(m);
        return m;
    }

    private static SaveGame game() {
        SaveGame game = new SaveGame();
        game.setGameDate(TODAY);
        game.setAllClubs(new ArrayList<>());
        return game;
    }

    @Test
    void anOldReadReportGoesAndEverythingElseStays() {
        SaveGame game = game();
        Message oldResult = letter(game, "MATCH_RESULT", OLD, true);
        Message oldInjury = letter(game, "INJURY_FIT", OLD, true);
        Message recent = letter(game, "MATCH_RESULT", RECENT, true);
        Message unread = letter(game, "MATCH_RESULT", OLD, false);
        Message filed = letter(game, "MATCH_RESULT", OLD, true);
        filed.setIsFiled(true);
        Message delegated = letter(game, "FRIENDLY_LAPSED", OLD, true);
        delegated.setHandledByRole("committee");
        Message weighed = letter(game, "FRIENDLY_LAPSED", OLD, true);
        weighed.setHandledWeighed(List.of("accept"));
        Message men = letter(game, "FRIENDLY_LAPSED", OLD, true);
        men.setHandledMen(List.of(7L));
        Message asked = letter(game, "MATCH_RESULT", OLD, true);
        asked.setNeedsReply(false);
        Message paper = letter(game, "NEWSPAPER", OLD, true);
        Message otherKind = letter(game, "RECRUIT_LETTER", OLD, true);
        Message welcome = letter(game, "LEAGUE_WELCOME", OLD, true);
        Message noKind = letter(game, null, OLD, true);
        Message named = letter(game, "MATCH_RESULT", OLD, true);
        ShortlistEntry e = new ShortlistEntry();
        e.setLetter(named.getId());
        game.getShortlist().add(e);

        SavePruning.Result r = SavePruning.prune(game, TODAY);

        assertEquals(2, r.letters());
        assertFalse(game.getAllMessages().contains(oldResult));
        assertFalse(game.getAllMessages().contains(oldInjury));
        for (Message kept : List.of(recent, unread, filed, delegated, weighed, men, asked, paper, otherKind, welcome,
                noKind, named)) {
            assertTrue(game.getAllMessages().contains(kept), kept.getTitle() + " stays");
        }
    }

    @Test
    void aDigestStaysWhileOneOfItsFoldedLettersStays() {
        SaveGame game = game();
        Message digest = letter(game, InboxBudget.MSG_DIGEST, OLD, true);
        Message folded = letter(game, "INJURY", OLD, true);
        folded.setFoldedInto(digest.getId());
        Message filedFolded = letter(game, "INJURY", OLD, true);
        filedFolded.setFoldedInto(digest.getId());
        filedFolded.setIsFiled(true);
        Message digest2 = letter(game, InboxBudget.MSG_DIGEST, OLD, true);
        Message folded2 = letter(game, "INJURY", OLD, true);
        folded2.setFoldedInto(digest2.getId());

        SavePruning.prune(game, TODAY);

        assertTrue(game.getAllMessages().contains(digest), "its filed letter keeps the digest");
        assertTrue(game.getAllMessages().contains(folded), "a letter stays with its digest");
        assertTrue(game.getAllMessages().contains(filedFolded));
        assertFalse(game.getAllMessages().contains(digest2), "a digest goes with all its letters");
        assertFalse(game.getAllMessages().contains(folded2));
    }

    private static Match played(Club home, LocalDateTime when) {
        Match m = new Match();
        m.setIsPlayed(true);
        m.setMatchDateTime(when);
        m.setHomeGoals(1);
        m.setAwayGoals(0);
        m.getHomeScorerIds().add(9L);
        m.getHomeGoalMinutes().add(30);
        m.setHomeSheet(new TeamSheet());
        m.setAwaySheet(new TeamSheet());
        m.setRatings("60,61;0");
        m.setStats("1:0");
        m.setEventLog("E1:abc");
        m.setEngineSnapshot("S1:abc");
        m.setOrders("o");
        m.setTickProfile("15:4:2");
        m.setEngineVersion("ecs-1");
        home.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void anOldMatchKeepsItsFactsAndLosesItsReplay() {
        SaveGame game = game();
        Club club = new Club();
        game.getAllClubs().add(club);
        Match old = played(club, TODAY.minusDays(SavePruning.REPLAY_KEEP_DAYS + 1));
        Match noMinutes = played(club, TODAY.minusDays(SavePruning.REPLAY_KEEP_DAYS + 1));
        noMinutes.getHomeGoalMinutes().clear();
        Match recent = played(club, RECENT);

        SavePruning.Result r = SavePruning.prune(game, TODAY);

        assertEquals(2, r.replays());
        assertEquals(1, r.eventLogs());
        assertNull(old.getEngineSnapshot());
        assertNull(old.getOrders());
        assertNull(old.getTickProfile());
        assertNull(old.getEngineVersion());
        assertNull(old.getEventLog());
        assertEquals(1, old.getHomeGoals());
        assertEquals(List.of(9L), old.getHomeScorerIds());
        assertNotNull(old.getHomeSheet(), "HIST-01 reads the line-ups");
        assertEquals("60,61;0", old.getRatings());
        assertEquals("1:0", old.getStats());
        assertEquals("E1:abc", noMinutes.getEventLog(), "the events are the only goal minutes it has");
        assertEquals("E1:abc", recent.getEventLog());
        assertEquals("S1:abc", recent.getEngineSnapshot(), "a recent match can still be watched again");
    }

    private static PlayerAttributeSnapshot snapshot(SaveGame game, long player, LocalDateTime when, String type) {
        PlayerAttributeSnapshot s = new PlayerAttributeSnapshot();
        s.setPlayerId(player);
        s.setSnapshotDate(when);
        s.setSnapshotType(type);
        game.getPlayerAttributeSnapshots().add(s);
        return s;
    }

    @Test
    void oldSnapshotsThinToOneInFourAndTheOldestStays() {
        SaveGame game = game();
        PlayerAttributeSnapshot initial = snapshot(game, 1L, TODAY.minusDays(364), "INITIAL");
        List<PlayerAttributeSnapshot> weekly = new ArrayList<>();
        for (int week = 51; week >= 0; week--) {
            weekly.add(snapshot(game, 1L, TODAY.minusDays(week * 7L), "WEEKLY"));
        }
        PlayerAttributeSnapshot lonely = snapshot(game, 2L, TODAY.minusDays(200), "WEEKLY");

        SavePruning.Result r = SavePruning.prune(game, TODAY);

        List<PlayerAttributeSnapshot> left = game.getPlayerAttributeSnapshots();
        assertTrue(left.contains(initial));
        assertTrue(left.contains(lonely), "a man's oldest snapshot stays");
        for (PlayerAttributeSnapshot s : weekly) {
            if (!s.getSnapshotDate().isBefore(TODAY.minusDays(SavePruning.SNAPSHOT_FULL_DAYS))) {
                assertTrue(left.contains(s), "the recent weeks stay");
            }
        }
        // 5 recent weeks (0..4) stay; of the 47 older ones about one in four
        long olderLeft = weekly.stream().filter(left::contains)
                .filter(s -> s.getSnapshotDate().isBefore(TODAY.minusDays(SavePruning.SNAPSHOT_FULL_DAYS))).count();
        assertTrue(olderLeft >= 11 && olderLeft <= 13, "older weeks kept: " + olderLeft);
        assertEquals(53 + 1 - left.size(), r.snapshots());
        // a second pass sheds nothing more: save -> load -> save writes the same snapshots
        assertEquals(0, SavePruning.prune(game, TODAY).snapshots());
    }

    @Test
    void withoutPruningTheSaveKeepsEverything() {
        SaveGame game = game();
        letter(game, "MATCH_RESULT", OLD, true);
        SavePruning.withoutPruning(() -> {
            SavePruning.beforeSave(game);
            return null;
        });
        assertEquals(1, game.getAllMessages().size());
        SavePruning.beforeSave(game);
        assertEquals(0, game.getAllMessages().size());
    }
}
