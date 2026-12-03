package com.rndmodgames.futtoboru.system.save;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SAVE-02: what a save sheds before it is written, so a career stays small across the seasons. It works on the live
 * game (as {@link SaveDefaults#fillCurrentCountry} does), so the game played on and the game loaded are the same. No
 * format change: every field it clears was already optional.
 * <ul>
 * <li><b>Old letters</b>: a read letter older than {@link #LETTER_KEEP_DAYS} of a kind that only reports (a result, an
 * injury, a lapsed friendly, the quiet line, a week's digest with all its folded letters) goes. Kept whatever its age:
 * a filed letter, one that asked for an answer, a mandatory one, a delegate's answer (DEL-01c/d read
 * {@code handledWeighed}, {@code handledMen} and the delegate's record from it), the papers (back numbers, paper
 * reliability), every other kind, and any letter another record names by id (shortlist, approach, trainer search,
 * discipline, unrest, the Alliance founding, a supporters' petition).</li>
 * <li><b>Replays of past matches</b>: a match played more than {@link #REPLAY_KEEP_DAYS} ago keeps its result, scorers,
 * goal minutes, line-ups (HIST-01 reads them), ratings and stats; its "watch again" inputs (engine snapshot, orders,
 * clock, engine version) go, and its ECS event log too once the stored stats, ratings, scorers and minutes tell the
 * same match.</li>
 * <li><b>Attribute snapshots</b> (most of a save's bytes): the weekly ones of the last {@link #SNAPSHOT_FULL_DAYS}
 * stay; older ones are thinned to one every {@link #SNAPSHOT_THIN_WEEKS} weeks. Each man's oldest snapshot (the one
 * the squad's change arrows compare with) always stays.</li>
 * </ul>
 * All numbers are {@code placeholder} (D30).
 */
public final class SavePruning {

    /** {@code placeholder} (D30): a read report letter older than this goes (one season and more). */
    public static final int LETTER_KEEP_DAYS = 365;
    /** {@code placeholder} (D30): a match played longer ago than this can no longer be watched again. */
    public static final int REPLAY_KEEP_DAYS = 365;
    /** {@code placeholder} (D30): every weekly attribute snapshot this recent stays. */
    public static final int SNAPSHOT_FULL_DAYS = 35;
    /** {@code placeholder} (D30): older weekly snapshots keep one week in this many. */
    public static final int SNAPSHOT_THIN_WEEKS = 4;

    /** The kinds of letter that only report something already kept elsewhere (the match, the man's injury). */
    static final Set<String> REPORT_KINDS = Set.of("MATCH_RESULT", "MATCH_PREVIEW", "CUP_DRAW_RESULT",
            InjuryManager.MSG_INJURY, InjuryManager.MSG_FIT_AGAIN, Training.MSG_TRAINING_INJURY,
            FriendlyArranger.MESSAGE_LAPSED, InboxBudget.MSG_QUIET, InboxBudget.MSG_DIGEST);

    private static final ThreadLocal<Boolean> OFF = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private SavePruning() {
    }

    /** What one pass removed. */
    public record Result(int letters, int replays, int eventLogs, int snapshots) {
        boolean any() {
            return letters + replays + eventLogs + snapshots > 0;
        }
    }

    /** For the size probe: runs {@code body} (an encode) with the pruning off on this thread. */
    public static <T> T withoutPruning(Supplier<T> body) {
        OFF.set(Boolean.TRUE);
        try {
            return body.get();
        } finally {
            OFF.set(Boolean.FALSE);
        }
    }

    /** The save's pass (off inside {@link #withoutPruning}). */
    static void beforeSave(SaveGame game) {
        if (OFF.get() || game == null || game.getGameDate() == null) {
            return;
        }
        Result r = prune(game, game.getGameDate());
        if (r.any()) {
            Log.info(Log.SYSTEM_INIT, "SavePruning", "pruned " + r.letters() + " old letters, " + r.replays()
                    + " old replays, " + r.eventLogs() + " event logs, " + r.snapshots() + " attribute snapshots");
        }
    }

    /** Prunes {@code game} as of {@code today}. */
    public static Result prune(SaveGame game, LocalDateTime today) {
        int letters = pruneLetters(game, today);
        int[] matches = pruneReplays(game, today);
        int snapshots = thinSnapshots(game, today);
        return new Result(letters, matches[0], matches[1], snapshots);
    }

    // ------------------------------------------------------------------------------------------------ letters

    static int pruneLetters(SaveGame game, LocalDateTime today) {
        List<Message> all = game.getAllMessages();
        if (all == null || all.isEmpty()) {
            return 0;
        }
        LocalDateTime cut = today.minusDays(LETTER_KEEP_DAYS);
        Set<Long> named = lettersNamedElsewhere(game);
        Set<Message> gone = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (Message m : all) {
            if (prunable(m, cut, named)) {
                gone.add(m);
            }
        }
        // a digest stays while a letter folded into it stays, and a folded letter stays with its digest
        Map<Long, Message> digests = new HashMap<>();
        for (Message m : all) {
            if (m != null && InboxBudget.MSG_DIGEST.equals(m.getMessageType()) && m.getId() != null) {
                digests.put(m.getId(), m);
            }
        }
        for (Message m : all) {
            if (m != null && m.getFoldedInto() != null && !gone.contains(m)) {
                gone.remove(digests.get(m.getFoldedInto()));
            }
        }
        for (Message m : all) {
            if (m != null && m.getFoldedInto() != null && gone.contains(m)) {
                Message d = digests.get(m.getFoldedInto());
                if (d != null && !gone.contains(d)) {
                    gone.remove(m);
                }
            }
        }
        if (gone.isEmpty()) {
            return 0;
        }
        int before = all.size();
        all.removeIf(gone::contains);
        return before - all.size();
    }

    static boolean prunable(Message m, LocalDateTime cut, Set<Long> named) {
        return m != null && m.getMessageTime() != null && m.getMessageTime().isBefore(cut)
                && m.getMessageType() != null && REPORT_KINDS.contains(m.getMessageType()) &&Boolean.TRUE.equals(m.getIsRead())
                && !Boolean.TRUE.equals(m.getIsFiled()) && !Boolean.TRUE.equals(m.getIsMandatory())
                && m.getNeedsReply() == null && !m.wasDelegated() && m.getHandledOn() == null
                && m.getHandledWeighed() == null && m.getHandledMen() == null && m.getHandledVerdict() == null
                && m.getHandledMark() == null && !m.isScheduled() && (m.getId() == null || !named.contains(m.getId()));
    }

    /** The ids of letters another record points at. */
    static Set<Long> lettersNamedElsewhere(SaveGame game) {
        Set<Long> ids = new HashSet<>();
        game.getShortlist().forEach(e -> ids.add(e.getLetter()));
        game.getApproaches().forEach(a -> ids.add(a.getLetter()));
        game.getTrainerSearches().forEach(t -> ids.add(t.getLetter()));
        game.getDisciplineCases().forEach(d -> ids.add(d.getLetterId()));
        game.getUnrestRequests().forEach(u -> ids.add(u.getLetterId()));
        if (game.getAllianceFounding() != null) {
            ids.add(game.getAllianceFounding().getLetterId());
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getSupporters() != null) {
                ids.add(c.getSupporters().getPetitionLetter());
            }
        }
        ids.remove(null);
        return ids;
    }

    // ------------------------------------------------------------------------------------------------ matches

    /** @return {matches whose replay inputs went, of which event logs went} */
    static int[] pruneReplays(SaveGame game, LocalDateTime today) {
        LocalDateTime cut = today.minusDays(REPLAY_KEEP_DAYS);
        Map<Match, Boolean> seen = new IdentityHashMap<>();
        int replays = 0;
        int logs = 0;
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m == null || seen.put(m, Boolean.TRUE) != null || !Boolean.TRUE.equals(m.getIsPlayed())
                        || m.getMatchDateTime() == null || !m.getMatchDateTime().isBefore(cut)) {
                    continue;
                }
                if (m.getEngineSnapshot() != null || m.getOrders() != null || m.getTickProfile() != null
                        || m.getEngineVersion() != null) {
                    m.setEngineSnapshot(null);
                    m.setOrders(null);
                    m.setTickProfile(null);
                    m.setEngineVersion(null);
                    replays++;
                }
                if (m.getEventLog() != null && factsKeptWithoutEvents(m)) {
                    m.setEventLog(null);
                    logs++;
                }
            }
        }
        return new int[] { replays, logs };
    }

    /** True when the stored stats, ratings, scorers and goal minutes tell the match without its event log. */
    static boolean factsKeptWithoutEvents(Match m) {
        int hg = m.getHomeGoals() == null ? 0 : m.getHomeGoals();
        int ag = m.getAwayGoals() == null ? 0 : m.getAwayGoals();
        return m.getStats() != null && m.getRatings() != null && GoalMinutes.hasMinutes(m)
                && m.getHomeScorerIds() != null && m.getHomeScorerIds().size() == hg
                && m.getAwayScorerIds() != null && m.getAwayScorerIds().size() == ag;
    }

    // ------------------------------------------------------------------------------------------------ snapshots

    static int thinSnapshots(SaveGame game, LocalDateTime today) {
        List<PlayerAttributeSnapshot> all = game.getPlayerAttributeSnapshots();
        if (all.isEmpty()) {
            return 0;
        }
        LocalDateTime full = today.minusDays(SNAPSHOT_FULL_DAYS);
        Map<Long, PlayerAttributeSnapshot> oldest = new HashMap<>();
        for (PlayerAttributeSnapshot s : all) {
            if (s != null && s.getPlayerId() != null && s.getSnapshotDate() != null) {
                oldest.merge(s.getPlayerId(), s, (a, b) -> b.getSnapshotDate().isBefore(a.getSnapshotDate()) ? b : a);
            }
        }
        int before = all.size();
        all.removeIf(s -> s != null && s.getSnapshotDate() != null && s.getSnapshotDate().isBefore(full)
                && "WEEKLY".equals(s.getSnapshotType()) && oldest.get(s.getPlayerId()) != s
                && Math.floorMod(Math.floorDiv(s.getSnapshotDate().toLocalDate().toEpochDay(), 7L),
                        (long) SNAPSHOT_THIN_WEEKS) != 0);
        return before - all.size();
    }
}
