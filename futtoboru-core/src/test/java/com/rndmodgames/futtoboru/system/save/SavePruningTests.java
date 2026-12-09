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
import com.rndmodgames.futtoboru.engine.report.MatchManCounts;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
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
        assertEquals(0, r.eventLogs(), "the running season's logs stay whole (ECS-SAVE)");
        assertNull(old.getEngineSnapshot());
        assertNull(old.getOrders());
        assertNull(old.getTickProfile());
        assertNull(old.getEngineVersion());
        assertEquals("E1:abc", old.getEventLog());
        assertEquals(1, old.getHomeGoals());
        assertEquals(List.of(9L), old.getHomeScorerIds());
        assertNotNull(old.getHomeSheet(), "HIST-01 reads the line-ups");
        assertEquals("60,61;0", old.getRatings());
        assertEquals("1:0", old.getStats());
        assertEquals("E1:abc", noMinutes.getEventLog());
        assertEquals("E1:abc", recent.getEventLog());
        assertEquals("S1:abc", recent.getEngineSnapshot(), "a recent match can still be watched again");
    }

    /** ECS-SAVE: a log of every kind of event, one each (two passes), on 30 Hz halves of 45 minutes. */
    private static MatchEventLog wholeLog() {
        MatchEventLog log = new MatchEventLog(30, 45, 1, 250);
        long tick = 0;
        for (MatchEventType t : MatchEventType.values()) {
            log.add(tick += 90, t, 0, MatchEvent.ref(0, 3), MatchEvent.ref(1, 2), 12.3, -4.5, 7);
        }
        log.add(tick += 90, MatchEventType.PASS, 1, MatchEvent.ref(1, 4), -1, 30.0, 10.0, 1);
        return log;
    }

    @Test
    void anOldEcsLogKeepsTheReportsEventsExactAndShedsTheCountedOnes() {
        MatchEventLog whole = wholeLog();
        MatchEventLog compact = MatchEventLog.decode(SavePruning.compactLog(whole.encode()));
        assertNotNull(compact);
        assertEquals(whole.tickHz(), compact.tickHz());
        assertEquals(whole.halfMinutes(), compact.halfMinutes());
        assertEquals(whole.surface(), compact.surface());
        assertEquals(whole.wetness(), compact.wetness());
        List<MatchEvent> kept = new ArrayList<>();
        for (MatchEvent e : whole.events()) {
            if (SavePruning.KEPT_EVENTS.contains(e.type())) {
                kept.add(e);
            }
        }
        assertEquals(kept, compact.events(), "the kept events, exact (tick, minute, side, men, place, data)");
        for (MatchEventType t : List.of(MatchEventType.PASS, MatchEventType.CHARGE, MatchEventType.CORNER,
                MatchEventType.FREE_KICK, MatchEventType.BALL_CONTROL)) {
            assertEquals(0, compact.count(t), t.name());
        }
        assertNull(SavePruning.compactLog("E1:abc"), "an unreadable log is left as it is");
        assertNull(SavePruning.compactLog(null));
    }

    @Test
    void anEarlierSeasonsMatchIsCompactedOnlyOnceItsStatsAndRatingsAreStored() {
        SaveGame game = game(); // today 20 Apr 1891: season 1890 keeps its whole logs
        Club club = new Club();
        game.getAllClubs().add(club);
        String whole = wholeLog().encode();
        Match old = played(club, LocalDateTime.of(1889, 3, 2, 15, 0)); // season 1888
        old.setEventLog(whole);
        Match noStats = played(club, LocalDateTime.of(1889, 3, 2, 15, 0));
        noStats.setEventLog(whole);
        noStats.setStats(null);
        Match lastSeason = played(club, LocalDateTime.of(1890, 4, 2, 15, 0)); // season 1889
        lastSeason.setEventLog(whole);
        Match running = played(club, LocalDateTime.of(1890, 5, 3, 15, 0)); // season 1890, past the replay window
        running.setEventLog(whole);
        MatchManCounts counts = MatchManCounts.fromLog(wholeLog());

        SavePruning.Result r = SavePruning.prune(game, TODAY);

        assertEquals(2, r.eventLogs());
        for (Match m : List.of(old, lastSeason)) {
            assertTrue(m.getEventLog().length() < whole.length());
            assertEquals(1, MatchEventLog.decode(m.getEventLog()).count(MatchEventType.GOAL));
            assertEquals(counts, MatchManCounts.of(m), "every man's counts stored before the log is cut");
            assertEquals(List.of(9L), m.getHomeScorerIds());
            assertEquals(List.of(30), m.getHomeGoalMinutes());
            assertEquals("60,61;0", m.getRatings());
            assertEquals("1:0", m.getStats());
        }
        assertEquals(whole, noStats.getEventLog(), "its log is all that counts its stats");
        assertNull(noStats.getManCounts());
        assertEquals(whole, running.getEventLog(), "the running season's whole log stays");
        assertNull(running.getManCounts());
        assertEquals(counts, MatchManCounts.of(running), "read from the whole log");
    }

    @Test
    void manCountsRoundTripAndCountEveryMan() {
        MatchManCounts c = MatchManCounts.fromLog(wholeLog());
        assertEquals(c, MatchManCounts.decode(c.encode()));
        int passer = MatchEvent.ref(1, 4);
        assertEquals(1, c.count(passer, MatchEventType.PASS, false, 1), "the found pass");
        assertEquals(1, c.count(passer, MatchEventType.PASS, false));
        int actor = MatchEvent.ref(0, 3);
        assertEquals(1, c.count(actor, MatchEventType.SHOT, false));
        assertEquals(1, c.count(MatchEvent.ref(1, 2), MatchEventType.CHARGE, true), "the man charged");
        assertEquals(0, c.count(actor, MatchEventType.SHOT, true));
        assertNull(MatchManCounts.decode("M1:!!"));
        assertNull(MatchManCounts.decode(null));
        assertNull(MatchManCounts.of(new Match()), "an instant match has none");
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

    private static com.rndmodgames.futtoboru.data.Player man(Club club, long id, float speed) {
        com.rndmodgames.futtoboru.data.Person person = new com.rndmodgames.futtoboru.data.Person();
        person.setId(id);
        com.rndmodgames.futtoboru.data.Player p = new com.rndmodgames.futtoboru.data.Player();
        p.setPerson(person);
        p.setSpeed(speed);
        if (club.getPlayers() == null) {
            club.setPlayers(new ArrayList<>());
        }
        club.getPlayers().add(p);
        return p;
    }

    /**
     * FIX-SAVESIZE: the player page and squad list arrows (current value against the man's oldest snapshot) read the
     * same after a save as before it, every week of a year, while the men who left the world and the history past the
     * engine's year go.
     */
    @Test
    void theChangeArrowsReadTheSameAfterTheSaveAndTheGoneMenAndOldYearsGo() {
        SaveGame game = game();
        Club club = new Club();
        game.getAllClubs().add(club);
        com.rndmodgames.futtoboru.data.Player kept = man(club, 1L, 14.0f);
        PlayerAttributeSnapshot tooOld = snapshot(game, 1L, TODAY.minusDays(
                com.rndmodgames.futtoboru.data.AttributeTrackingConstants.MAX_SNAPSHOT_AGE_DAYS + 20), "WEEKLY");
        tooOld.setSpeed(5.0f);
        for (int week = 52; week >= 0; week--) {
            snapshot(game, 1L, TODAY.minusDays(week * 7L), "WEEKLY").setSpeed(9.0f + week * 0.1f);
        }
        for (int week = 30; week >= 10; week--) {
            snapshot(game, 2L, TODAY.minusDays(week * 7L), "WEEKLY").setSpeed(10.0f); // man 2 has left the world
        }
        game.getPlayerAttributeSnapshots().remove(tooOld); // as the engine's weekly step keeps it: a year at most
        com.rndmodgames.futtoboru.system.AttributeChangeCalculator calc =
                new com.rndmodgames.futtoboru.system.AttributeChangeCalculator(game);
        String shown = calc.calculateAttributeChange(kept, "Speed").getDisplayText();
        game.getPlayerAttributeSnapshots().add(0, tooOld); // an older save's history, longer than the engine keeps

        SavePruning.prune(game, TODAY);

        assertEquals(shown, calc.calculateAttributeChange(kept, "Speed").getDisplayText(), "the arrow reads the same");
        assertFalse(game.getPlayerAttributeSnapshots().contains(tooOld), "past the engine's year");
        assertTrue(game.getPlayerAttributeSnapshots().stream().noneMatch(s -> s.getPlayerId() == 2L), "a man gone");
        assertTrue(game.getPlayerSnapshots(1L).size() <= 20, "kept for man 1: " + game.getPlayerSnapshots(1L).size());
        // a week on, the oldest kept is still a year-old one: the arrow keeps measuring about a year
        LocalDateTime later = TODAY.plusDays(7);
        game.setGameDate(later);
        SavePruning.prune(game, later);
        long oldestDays = java.time.temporal.ChronoUnit.DAYS.between(game.getPlayerSnapshots(1L).stream()
                .map(PlayerAttributeSnapshot::getSnapshotDate).min(LocalDateTime::compareTo).orElseThrow(), later);
        assertTrue(oldestDays > 300 && oldestDays <= 365, "oldest kept " + oldestDays + " days");
        // a free agent or a man in the players' list keeps his
        snapshot(game, 3L, later.minusDays(14), "WEEKLY");
        com.rndmodgames.futtoboru.data.Player free = man(new Club(), 3L, 10f);
        game.getFreeAgents().add(free);
        assertEquals(0, SavePruning.prune(game, later).snapshots());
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
