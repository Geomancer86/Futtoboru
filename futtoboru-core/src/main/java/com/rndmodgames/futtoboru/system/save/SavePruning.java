package com.rndmodgames.futtoboru.system.save;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.AttributeTrackingConstants;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.report.MatchManCounts;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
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
 * clock, engine version) go.</li>
 * <li><b>Event logs of old matches</b> (ECS-SAVE): an ECS match keeps its whole event log through the season it was
 * played in ({@link #FULL_LOG_SEASONS}) and while it can be watched again. After that, once its team stats and ratings
 * are stored, every man's event counts are stored on it in compact form ({@code MatchManCounts}: the per-man stats of
 * STAT-01 read them from there, any season) and its log keeps only the events its report and ticker tell
 * ({@link #compactLog}): goals, shots, saves, penalties, the men hurt or sent off, the disputed goals, the woodwork
 * and the decisions the umpires' lean swayed; the passes, charges, corners, free kicks and touches go. Its facts
 * ({@code MatchFacts}), team stats, ratings, injuries, penalties, scorers and per-man counts read the same before and
 * after.</li>
 * <li><b>Attribute snapshots</b> (most of a save's bytes): the weekly ones of the last {@link #SNAPSHOT_FULL_DAYS}
 * stay; older ones are thinned to one every {@link #SNAPSHOT_THIN_WEEKS} weeks. Each man's oldest snapshot (the one
 * the squad's change arrows compare with) always stays. FIX-SAVESIZE: none older than the engine's year
 * ({@link AttributeTrackingConstants#MAX_SNAPSHOT_AGE_DAYS}) and none of a man no page can show any more; a loaded save
 * is trimmed the same way ({@link #trimSnapshotsOnLoad}).</li>
 * <li><b>Old books</b> (SAVE-03): each club's expense records (the weekly books, and the one-off costs and takings)
 * dated more than {@link #BOOKS_DETAIL_DAYS} ago are rolled into one record per calendar month and kind, every
 * category (and the subscriptions and other income) summed exactly. No reader of the books looks back that far: the
 * running season (Finances page, finance words), the season just ended (the annual meeting's accounts), the last
 * {@value com.rndmodgames.futtoboru.engine.finances.ClubBooks#YEAR_DAYS} days of one-off takings (the committee's
 * budget) and the last weekly books (running costs, the week's snapshot, the books' clock), so each shows the same
 * figures. A club's last {@link #BOOKS_KEEP_WEEKS} weekly books, and every record after them, always keep their
 * lines. A rolled-up month of weekly books is marked {@link #MONTHLY}; a rolled-up month of one-offs stays a
 * one-off.</li>
 * </ul>
 * All numbers are {@code placeholder} (D30).
 */
public final class SavePruning {

    /** {@code placeholder} (D30): a read report letter older than this goes (one season and more). */
    public static final int LETTER_KEEP_DAYS = 365;
    /**
     * {@code placeholder} (D30): a match played longer ago than this can no longer be watched again (ECS-SAVE: half a
     * season; it keeps its whole event log as long).
     */
    public static final int REPLAY_KEEP_DAYS = 180;
    /** {@code placeholder} (D30), ECS-SAVE: the seasons whose matches keep their whole event log (the running one). */
    public static final int FULL_LOG_SEASONS = 1;
    /** {@code placeholder} (D30): every weekly attribute snapshot this recent stays. */
    public static final int SNAPSHOT_FULL_DAYS = 35;
    /** {@code placeholder} (D30): older weekly snapshots keep one week in this many. */
    public static final int SNAPSHOT_THIN_WEEKS = 4;
    /**
     * {@code placeholder} (D30): expense records older than this are rolled into months. Longer than every reader's
     * window: a season (at most a year), the annual meeting's season, and the books' year of 364 days.
     */
    public static final int BOOKS_DETAIL_DAYS = 400;
    /** A club's last weekly books always keep their lines (the running costs average the last eight). */
    public static final int BOOKS_KEEP_WEEKS = 8;
    /** The kind of a rolled-up month of weekly books. */
    public static final String MONTHLY = "MONTHLY";
    static final String WEEKLY = "WEEKLY";

    /** The kinds of letter that only report something already kept elsewhere (the match, the man's injury). */
    static final Set<String> REPORT_KINDS = Set.of("MATCH_RESULT", "MATCH_PREVIEW", "CUP_DRAW_RESULT",
            InjuryManager.MSG_INJURY, InjuryManager.MSG_FIT_AGAIN, Training.MSG_TRAINING_INJURY,
            FriendlyArranger.MESSAGE_LAPSED, InboxBudget.MSG_QUIET, InboxBudget.MSG_DIGEST,
            com.rndmodgames.futtoboru.engine.messages.ResultsDigest.MSG_TYPE);

    private static final ThreadLocal<Boolean> OFF = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private SavePruning() {
    }

    /** What one pass removed. */
    public record Result(int letters, int replays, int eventLogs, int snapshots, int books) {
        boolean any() {
            return letters + replays + eventLogs + snapshots + books > 0;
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
                    + " old replays, " + r.eventLogs() + " event logs, " + r.snapshots() + " attribute snapshots, " + r.books()
                    + " expense records rolled into months");
        }
    }

    /** Prunes {@code game} as of {@code today}. */
    public static Result prune(SaveGame game, LocalDateTime today) {
        int letters = pruneLetters(game, today);
        int[] matches = pruneReplays(game, today);
        int snapshots = thinSnapshots(game, today);
        int books = rollUpBooks(game, today);
        return new Result(letters, matches[0], matches[1], snapshots, books);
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
        game.getDrinkRumours().forEach(d -> ids.add(d.getLetterId()));
        game.getGroundCalls().forEach(g -> ids.add(g.getLetterId()));
        game.getUnrestRequests().forEach(u -> ids.add(u.getLetterId()));
        game.getWageClaims().forEach(w -> ids.add(w.getLetterId())); // TRF-17
        game.getTreatments().forEach(t -> ids.add(t.getLetterId()));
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

    /** @return {matches whose replay inputs went, event logs compacted} */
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
                        || m.getEngineVersion() != null || m.getUnderstanding() != null) {
                    m.setEngineSnapshot(null);
                    m.setUnderstanding(null); // TAC-08: the readings go with the replay inputs
                    m.setOrders(null);
                    m.setTickProfile(null);
                    m.setEngineVersion(null);
                    replays++;
                }
            }
        }
        int fullFrom = ContractCalendar.seasonOf(today.toLocalDate()) - (FULL_LOG_SEASONS - 1);
        seen.clear();
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m == null || seen.put(m, Boolean.TRUE) != null || !Boolean.TRUE.equals(m.getIsPlayed())
                        || m.getMatchDateTime() == null || m.getEventLog() == null
                        || ContractCalendar.seasonOf(m.getMatchDateTime().toLocalDate()) >= fullFrom
                        || !factsKeptWithoutEvents(m)) {
                    continue;
                }
                MatchEventLog whole = MatchEventLog.decode(m.getEventLog());
                String compact = compactLog(m.getEventLog());
                if (whole == null || compact == null || compact.length() >= m.getEventLog().length()) {
                    continue;
                }
                if (m.getManCounts() == null) {
                    m.setManCounts(MatchManCounts.fromLog(whole).encode());
                }
                m.setEventLog(compact);
                logs++;
            }
        }
        return new int[] { replays, logs };
    }

    /**
     * ECS-SAVE: true when the match's own fields tell what its whole log was kept for: its team stats and ratings are
     * stored (so the stats page and the marks no longer count the events), and it can no longer be watched again.
     */
    static boolean factsKeptWithoutEvents(Match m) {
        return m.getStats() != null && m.getRatings() != null && m.getEngineVersion() == null
                && m.getEngineSnapshot() == null;
    }

    /**
     * ECS-SAVE: the event types an old match's log keeps: what its report ({@code MatchFacts}: goals, shots, saves,
     * incidents) and its ticker tell. The rest (passes, charges, corners, free kicks, touches) is counted in the stored
     * team stats.
     */
    static final Set<MatchEventType> KEPT_EVENTS = java.util.Collections.unmodifiableSet(java.util.EnumSet.of(
            MatchEventType.KICK_OFF, MatchEventType.SHOT, MatchEventType.SAVE, MatchEventType.GOAL,
            MatchEventType.DISPUTED_GOAL, MatchEventType.INJURY, MatchEventType.LACE_CUT, MatchEventType.HEAVY_BALL,
            MatchEventType.HALF_TIME, MatchEventType.FULL_TIME, MatchEventType.SENDING_OFF, MatchEventType.TOSS,
            MatchEventType.WOODWORK, MatchEventType.NEAR_MISS, MatchEventType.PENALTY));

    /**
     * ECS-SAVE: {@code saved} with only the {@link #KEPT_EVENTS} (and the appeals the umpires' lean or the crowd
     * decided, which the report tells), in the same saved form; null when it cannot be read (left as it is).
     */
    static String compactLog(String saved) {
        MatchEventLog log = MatchEventLog.decode(saved);
        if (log == null) {
            return null;
        }
        MatchEventLog out = new MatchEventLog(log.tickHz(), log.halfMinutes(), log.surface(),
                (int) Math.round(log.wetness() * 1000));
        for (int i = 0; i < log.size(); i++) {
            MatchEvent e = log.get(i);
            boolean appeal = (e.type() == MatchEventType.FOUL || e.type() == MatchEventType.OFFSIDE_APPEAL)
                    && e.leanDecided();
            if (e.type() != null && (KEPT_EVENTS.contains(e.type()) || appeal)) {
                out.add(e.tick(), e.type(), e.side() == null ? -1 : e.side().ordinal(), e.actor(), e.other(), e.x(),
                        e.y(), e.data());
            }
        }
        return out.encode();
    }

    // ------------------------------------------------------------------------------------------------ snapshots

    /**
     * FIX-SAVESIZE: the history the change arrows read is bounded twice: by age (the engine's own window,
     * {@link AttributeTrackingConstants#MAX_SNAPSHOT_AGE_DAYS}, applied here too so a save loaded or saved between two
     * weekly steps, or written before, holds no more) and by the men a page can show (in a squad, the free-agent pool
     * or the find box's list of players); a man gone from all three keeps none. In between, the weekly thinning.
     */
    static int thinSnapshots(SaveGame game, LocalDateTime today) {
        List<PlayerAttributeSnapshot> all = game.getPlayerAttributeSnapshots();
        if (all.isEmpty()) {
            return 0;
        }
        int dropped = 0;
        LocalDateTime window = today.minusDays(AttributeTrackingConstants.MAX_SNAPSHOT_AGE_DAYS);
        Set<Long> shown = menShown(game);
        int start = all.size();
        all.removeIf(s -> s == null || s.getSnapshotDate() != null && s.getSnapshotDate().isBefore(window)
                || !shown.isEmpty() && s.getPlayerId() != null && !shown.contains(s.getPlayerId()));
        dropped += start - all.size();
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
        return dropped + before - all.size();
    }

    /**
     * FIX-SAVESIZE: a loaded save's attribute history trimmed as a save's would be (an older save may hold more), so a
     * game loaded from an oversized save plays on with the bounded history. Off inside {@link #withoutPruning}.
     *
     * @return the snapshots dropped
     */
    static int trimSnapshotsOnLoad(SaveGame game) {
        if (OFF.get() || game == null || game.getGameDate() == null) {
            return 0;
        }
        return thinSnapshots(game, game.getGameDate());
    }

    /** FIX-SAVESIZE: the person ids of every man a page can show (squads, free agents, the players' list). */
    static Set<Long> menShown(SaveGame game) {
        Set<Long> ids = new HashSet<>();
        if (game.getAllClubs() != null) {
            for (Club c : game.getAllClubs()) {
                if (c != null && c.getPlayers() != null) {
                    c.getPlayers().forEach(p -> addMan(ids, p));
                }
            }
        }
        game.getFreeAgents().forEach(p -> addMan(ids, p));
        if (game.getAllPlayers() != null) {
            game.getAllPlayers().forEach(p -> addMan(ids, p));
        }
        return ids;
    }

    private static void addMan(Set<Long> ids, Player p) {
        if (p != null && p.getPerson() != null && p.getPerson().getId() != null) {
            ids.add(p.getPerson().getId());
        }
    }

    // ------------------------------------------------------------------------------------------------ books

    /** @return the expense records folded away, over all clubs */
    static int rollUpBooks(SaveGame game, LocalDateTime today) {
        LocalDateTime cut = today.minusDays(BOOKS_DETAIL_DAYS);
        int folded = 0;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getExpensesHistory() != null) {
                folded += rollUp(c.getExpensesHistory(), cut);
            }
        }
        return folded;
    }

    /**
     * Rolls the records of {@code books} dated before {@code cut} (and before the club's last
     * {@link #BOOKS_KEEP_WEEKS} weekly books) into one per calendar month and kind, in place, keeping the order.
     *
     * @return the records folded away
     */
    static int rollUp(List<ClubExpenses> books, LocalDateTime cut) {
        int keepFrom = books.size();
        int weeks = 0;
        for (int i = books.size() - 1; i >= 0 && weeks < BOOKS_KEEP_WEEKS; i--) {
            keepFrom = i;
            ClubExpenses e = books.get(i);
            if (e != null && WEEKLY.equals(e.getPeriodType())) {
                weeks++;
            }
        }
        if (weeks < BOOKS_KEEP_WEEKS) {
            return 0; // fewer weekly books than the running costs read: all keep their lines
        }
        Map<String, ClubExpenses> months = new HashMap<>();
        Map<ClubExpenses, BigDecimal> totals = new IdentityHashMap<>();
        List<ClubExpenses> out = new ArrayList<>(books.size());
        int folded = 0;
        for (int i = 0; i < books.size(); i++) {
            ClubExpenses e = books.get(i);
            if (i >= keepFrom || !rollable(e, cut)) {
                out.add(e);
                continue;
            }
            String kind = Shortlists.ONE_OFF.equals(e.getPeriodType()) ? Shortlists.ONE_OFF : MONTHLY;
            String key = kind + "|" + e.getPeriodStart().getYear() + "-" + e.getPeriodStart().getMonthValue();
            ClubExpenses month = months.get(key);
            if (month == null) {
                month = new ClubExpenses(e.getClubId(), e.getPeriodStart(), e.getPeriodEnd(), kind);
                month.setId(e.getId());
                months.put(key, month);
                totals.put(month, BigDecimal.ZERO);
                out.add(month);
            } else {
                folded++;
            }
            add(month, e);
            totals.put(month, totals.get(month).add(e.getTotalExpenses()));
        }
        if (months.isEmpty()) {
            return 0;
        }
        for (ClubExpenses m : months.values()) {
            m.setTotalExpenses(totals.get(m));
            compact(m);
        }
        books.clear();
        books.addAll(out);
        return folded;
    }

    /** True when {@code e} is dated before {@code cut} and of a kind the rollup knows (weekly, monthly, one-off). */
    static boolean rollable(ClubExpenses e, LocalDateTime cut) {
        return e != null && e.getPeriodStart() != null && e.getPeriodStart().isBefore(cut)
                && (WEEKLY.equals(e.getPeriodType()) || MONTHLY.equals(e.getPeriodType())
                        || Shortlists.ONE_OFF.equals(e.getPeriodType()));
    }

    /** Adds every category of {@code e} into {@code month}, and widens its period (the total is summed apart). */
    private static void add(ClubExpenses month, ClubExpenses e) {
        month.setPlayerWages(month.getPlayerWages().add(e.getPlayerWages()));
        month.setStaffWages(month.getStaffWages().add(e.getStaffWages()));
        month.setSecretaryWage(month.getSecretaryWage().add(e.getSecretaryWage()));
        month.setStadiumMaintenance(month.getStadiumMaintenance().add(e.getStadiumMaintenance()));
        month.setPitchMaintenance(month.getPitchMaintenance().add(e.getPitchMaintenance()));
        month.setMaterialsEquipment(month.getMaterialsEquipment().add(e.getMaterialsEquipment()));
        month.setTravelExpenses(month.getTravelExpenses().add(e.getTravelExpenses()));
        month.setMatchdayExpenses(month.getMatchdayExpenses().add(e.getMatchdayExpenses()));
        month.setAdministrativeExpenses(month.getAdministrativeExpenses().add(e.getAdministrativeExpenses()));
        month.setStadiumRent(month.getStadiumRent().add(e.getStadiumRent()));
        month.setOtherExpenses(month.getOtherExpenses().add(e.getOtherExpenses()));
        month.setInterestExpenses(month.getInterestExpenses().add(e.getInterestExpenses()));
        month.setMenExpenses(month.getMenExpenses().add(e.getMenExpenses())); // SCOT-PLAY-2
        month.setSubscriptions(month.getSubscriptions().add(e.getSubscriptions()));
        month.setOtherIncome(month.getOtherIncome().add(e.getOtherIncome()));
        if (e.getPeriodStart().isBefore(month.getPeriodStart())) {
            month.setPeriodStart(e.getPeriodStart());
        }
        if (e.getPeriodEnd() != null && (month.getPeriodEnd() == null || e.getPeriodEnd().isAfter(month.getPeriodEnd()))) {
            month.setPeriodEnd(e.getPeriodEnd());
        }
    }

    /** Zero amounts back to the class default, so the save skips them. */
    private static void compact(ClubExpenses m) {
        m.setPlayerWages(zeroed(m.getPlayerWages()));
        m.setStaffWages(zeroed(m.getStaffWages()));
        m.setSecretaryWage(zeroed(m.getSecretaryWage()));
        m.setStadiumMaintenance(zeroed(m.getStadiumMaintenance()));
        m.setPitchMaintenance(zeroed(m.getPitchMaintenance()));
        m.setMaterialsEquipment(zeroed(m.getMaterialsEquipment()));
        m.setTravelExpenses(zeroed(m.getTravelExpenses()));
        m.setMatchdayExpenses(zeroed(m.getMatchdayExpenses()));
        m.setAdministrativeExpenses(zeroed(m.getAdministrativeExpenses()));
        m.setStadiumRent(zeroed(m.getStadiumRent()));
        m.setOtherExpenses(zeroed(m.getOtherExpenses()));
        m.setInterestExpenses(zeroed(m.getInterestExpenses()));
        m.setMenExpenses(zeroed(m.getMenExpenses()));
        m.setSubscriptions(zeroed(m.getSubscriptions()));
        m.setOtherIncome(zeroed(m.getOtherIncome()));
        m.setTotalExpenses(zeroed(m.getTotalExpenses()));
    }

    private static BigDecimal zeroed(BigDecimal v) {
        return v == null || v.signum() == 0 ? BigDecimal.ZERO : v;
    }
}
