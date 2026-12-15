package com.rndmodgames.futtoboru.engine;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.engine.finances.Money;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.Game;
import java.math.BigDecimal;

import com.rndmodgames.futtoboru.data.AttributeTrackingConstants;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.engine.finances.ExpenseCalculator;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.simulation.WatchedMatch;
import com.rndmodgames.futtoboru.engine.temporal.CompetitionScheduler;
import com.rndmodgames.futtoboru.engine.temporal.MatchScheduler;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.Autosave;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Game Engine v1
 *  
 *  - TODO WIP:
 *  
 *      - Get an instance of this running with the Game
 *      - Move the CONTINUE GAME Button functionality to this class
 *      - Implement Script Execution by LocalDateTime
 *      -
 *      -
 *  
 * @author Geomancer86
 */
public class FuttoboruGameEngine {

    // 
    private Futtoboru gameInstance;
    private AuthorityManager authorityManager;
    private ScriptsManager scriptsManager;
    
    // Expense Calculator (v1.0)
    private ExpenseCalculator expenseCalculator;
    /** G-12: season budget and debt of every club */
    private com.rndmodgames.futtoboru.engine.finances.BudgetManager budgetManager;
    
    //
    private MainMenuManager mainMenuManager;
    
    //
    CompetitionScheduler competitionScheduler;
    MatchScheduler scheduler;
    
    // Player Attribute Generator (v1.0)
    private PlayerAttributeGenerator attributeGenerator;
    
    // Message Manager (v2.0)
    private MessageManager messageManager;
    
    // The single match-result path (P2-2)
    private MatchResultRecorder resultRecorder;
    
    //
    public static final int CONTINUE_GAME_ACTION = 1;
    public static final int MATCH_PREVIEW_ACTION = 2;
    public static final int MATCH_RESULT_ACTION = 3;
    public static final int DRAW_ACTION = 4;  // Mandatory draw screen (blocks time advancement)
    /** FIX-SUCCESSION-CHOICE: the player's man is going (73, or dead) or his career ended: the full-screen choice */
    public static final int SUCCESSION_ACTION = 5;
    /** NAT-19: the player's international is today (the national match screen) */
    public static final int NATIONAL_MATCH_ACTION = 6;

    public FuttoboruGameEngine(Game parent,
                               ScriptsManager scriptsManager,
                               AuthorityManager authorityManager) {
        
        // keep track for easier access
        this.gameInstance = (Futtoboru) parent;
        this.scriptsManager = scriptsManager;
        this.authorityManager = authorityManager;
        
        //
        this.scheduler = new MatchScheduler(gameInstance);
        this.competitionScheduler = new CompetitionScheduler(gameInstance);
        this.attributeGenerator = new PlayerAttributeGenerator();
        this.messageManager = new MessageManager(gameInstance);
        this.expenseCalculator = new ExpenseCalculator(gameInstance);
        this.budgetManager = new com.rndmodgames.futtoboru.engine.finances.BudgetManager(
                () -> gameInstance.getCurrentGame(), messageManager);
        this.budgetManager.setWeekSampler(expenseCalculator::calculateWeeklyExpenses);
        this.contractManager = new com.rndmodgames.futtoboru.engine.contracts.ContractManager(gameInstance,
                messageManager);
    }

    /** G-04: engagements through the season (retained list, answers, the 1 May rollover), every club */
    private final com.rndmodgames.futtoboru.engine.contracts.ContractManager contractManager;

    public com.rndmodgames.futtoboru.engine.contracts.ContractManager getContractManager() {
        return contractManager;
    }

    /** U-06 / D18: the rotating autosave slot (1st of each month and season rollover) */
    private final Autosave autosave = new Autosave();

    public Autosave getAutosave() {
        return autosave;
    }
    
    /**
     * The single match-result path (P2-2), made on first use
     */
    private MatchResultRecorder resultRecorder() {
        if (resultRecorder == null) {
            resultRecorder = new MatchResultRecorder(gameInstance, messageManager);
        }
        return resultRecorder;
    }
    
    private com.rndmodgames.futtoboru.engine.era.EraEventScheduler eraScheduler;
    /** the profile {@link #eraScheduler} announces from (W-03: rebuilt when the game's schedule changes it) */
    private com.rndmodgames.futtoboru.system.data.EraProfile eraSchedulerProfile;

    private com.rndmodgames.futtoboru.engine.era.EraEventScheduler eraScheduler() {
        com.rndmodgames.futtoboru.system.data.EraProfile era = era();
        if (eraScheduler == null || eraSchedulerProfile != era) {
            eraScheduler = new com.rndmodgames.futtoboru.engine.era.EraEventScheduler(era, messageManager);
            eraSchedulerProfile = era;
        }
        return eraScheduler;
    }

    /**
     * The era events and baseline (H-06) of the loaded game data, core + mods, as the game being played has them
     * ({@code EraRules.profile()}, G-11; W-03: its own schedule, if any).
     */
    public com.rndmodgames.futtoboru.system.data.EraProfile era() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.profile();
    }

    /** The rules, ball, kit and league parameters in force on {@code date} (G-11). */
    public com.rndmodgames.futtoboru.system.data.EraProfile.Resolved currentEra(LocalDate date) {
        return era().at(date);
    }

    /** The era of the game's current date; null when no game is loaded. */
    public com.rndmodgames.futtoboru.system.data.EraProfile.Resolved currentEra() {
        return gameInstance.getCurrentGame() == null || gameInstance.getCurrentGame().getGameDate() == null ? null
                : currentEra(gameInstance.getCurrentGame().getGameDate().toLocalDate());
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }
    
    public AuthorityManager getAuthorityManager() {
        return authorityManager;
    }
    
    public MainMenuManager getMainMenuManager() {
        return mainMenuManager;
    }

    public void setMainMenuManager(MainMenuManager mainMenuManager) {
        this.mainMenuManager = mainMenuManager;
    }
    
    /**
     * Q-02: what "Continue to next event" must not run past: unread, undeleted messages that are mandatory, urgent or
     * a job offer, and answered job applications (anything but pending). Taken when a run starts.
     */
    public java.util.Set<Object> attentionSnapshot() {
        java.util.Set<Object> keys = new java.util.HashSet<>();
        SaveGame save = gameInstance.getCurrentGame();
        if (save == null) {
            return keys;
        }
        if (save.getAllMessages() != null) {
            com.rndmodgames.futtoboru.engine.messages.ReplyMarks.markRecruitmentLetters(save);
            LocalDate today = save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
            for (com.rndmodgames.futtoboru.data.Message m : save.getAllMessages()) {
                if (m == null || Boolean.TRUE.equals(m.getIsRead()) || Boolean.TRUE.equals(m.getIsDeleted())) {
                    continue;
                }
                if (Boolean.TRUE.equals(m.getIsMandatory())
                        || m.getPriority() == com.rndmodgames.futtoboru.data.MessagePriority.URGENT
                        || "JOB_OFFER".equals(m.getMessageType())
                        || (today != null && com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(save, m,
                                today))) { // BUG-01
                    keys.add(m);
                }
            }
        }
        if (gameInstance.getJobManager() != null && save.getOwner() != null) {
            for (com.rndmodgames.futtoboru.data.jobs.JobApplication a : gameInstance.getJobManager().getPlayerApplications(save.getOwner())) {
                if (a.getStatus() != com.rndmodgames.futtoboru.data.jobs.ApplicationStatus.PENDING) {
                    keys.add("application:" + a.getId() + ":" + a.getStatus());
                }
            }
        }
        return keys;
    }

    /**
     * Q-02: why "Continue to next event" must stop now, or null to go on: the next action is no longer Continue (a
     * mandatory draw, or the player's match day) or something in {@link #attentionSnapshot()} is new since {@code baseline}.
     * BUG-01: a new letter that needs an answer comes first among the new items, and the reason names it.
     */
    public AutoAdvanceStop autoAdvanceStopReason(java.util.Set<Object> baseline) {
        int action = getNextGameAction();
        if (action == DRAW_ACTION) {
            return AutoAdvanceStop.of(AutoAdvanceStop.Kind.DRAW);
        }
        if (action == SUCCESSION_ACTION) {
            return AutoAdvanceStop.of(AutoAdvanceStop.Kind.SUCCESSION);
        }
        // playtest 4 Dec (sitting 3, bug 11): on match day a letter that needs an answer today (the ground call of a
        // frozen or flooded morning) comes before the match: the run stops on the letter, not on "match day"
        if (action == NATIONAL_MATCH_ACTION) {
            return AutoAdvanceStop.nationalMatch(gameInstance.getCurrentGame().getGameDate().toLocalDate());
        }
        if (action != CONTINUE_GAME_ACTION) {
            com.rndmodgames.futtoboru.data.Message call = openGroundCall();
            return call != null ? new AutoAdvanceStop(AutoAdvanceStop.Kind.REPLY_NEEDED, call)
                    : AutoAdvanceStop.matchDay(gameInstance.getCurrentGame().getGameDate() != null
                            ? gameInstance.getCurrentGame().getGameDate().toLocalDate() : null);
        }
        com.rndmodgames.futtoboru.data.Message reply = null;
        AutoAdvanceStop important = null;
        for (Object key : attentionSnapshot()) {
            if (baseline.contains(key)) {
                continue;
            }
            com.rndmodgames.futtoboru.data.Message letter = key instanceof com.rndmodgames.futtoboru.data.Message m ? m
                    : null;
            if (letter != null && !com.rndmodgames.futtoboru.system.GameOptions.stops(letter)) {
                continue; // DESK-01d: the player let this kind of letter pass a run
            }
            if (letter != null && Boolean.TRUE.equals(letter.getNeedsReply())) {
                if (reply == null || REPLY_ORDER.compare(letter, reply) < 0) {
                    reply = letter; // the answer due first
                }
            } else if (important == null) {
                important = new AutoAdvanceStop(AutoAdvanceStop.Kind.IMPORTANT, letter);
            }
        }
        if (reply == null && important == null) {
            return unpickedSheetStop();
        }
        return reply != null ? new AutoAdvanceStop(AutoAdvanceStop.Kind.REPLY_NEEDED, reply) : important;
    }

    /**
     * POL-26b: the day before the player's match, when his team sheet for it was neither picked nor confirmed (no
     * orders given for it on the standing sheet), the run stops once for that match, unless the top post picks the
     * side or the player let the sheet pass (the SHEET stop rule off): then the committee's pick plays as before.
     */
    private AutoAdvanceStop unpickedSheetStop() {
        com.rndmodgames.futtoboru.system.SaveGame save = gameInstance.getCurrentGame();
        if (save != null && save.getGameDate() != null && com.rndmodgames.futtoboru.system.GameOptions.stopsFor(
                com.rndmodgames.futtoboru.system.GameOptions.StopRule.SHEET)
                && com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay
                        .unnamedTomorrow(save, save.getGameDate().toLocalDate()) != null) {
            return AutoAdvanceStop.nationalSheet(save.getGameDate().toLocalDate().plusDays(1)); // NAT-19
        }
        Club club = save != null ? save.getCurrentClub() : null;
        if (club == null || club.getScheduledMatches() == null || save.getGameDate() == null
                || !com.rndmodgames.futtoboru.system.GameOptions.stopsFor(
                        com.rndmodgames.futtoboru.system.GameOptions.StopRule.SHEET)) {
            return null;
        }
        LocalDate tomorrow = save.getGameDate().toLocalDate().plusDays(1);
        for (Match m : club.getScheduledMatches()) {
            if (m.getId() == null || m.getMatchDateTime() == null || save.getSheetStoppedMatches().contains(m.getId())
                    || Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeClubId() == null || m.getAwayClubId() == null
                    || !tomorrow.equals(m.getMatchDateTime().toLocalDate())
                    || !(club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                continue;
            }
            if (!com.rndmodgames.futtoboru.engine.team.TeamSheets.playerPicks(club, save, m.getMatchDateTime())) {
                return null; // the top post picks
            }
            com.rndmodgames.futtoboru.data.TeamSheet sheet = club.getTeamSheet();
            if (sheet != null && m.getId().equals(sheet.getOrdersMatchId())) {
                return null; // picked and confirmed
            }
            save.getSheetStoppedMatches().add(m.getId());
            return AutoAdvanceStop.sheetUnpicked(tomorrow);
        }
        return null;
    }

    /**
     * Playtest 4 Dec (sitting 3, bug 11): the ground call still waiting on the secretary's answer today (WEATHER-01:
     * play, ask the referee, call it off), or null. The player's match must not be played past it: unanswered, the
     * match used to be played as "play" and the letter read afterwards.
     */
    public com.rndmodgames.futtoboru.data.Message openGroundCall() {
        return com.rndmodgames.futtoboru.engine.temporal.GroundCalls.openLetterToday(gameInstance.getCurrentGame());
    }

    /** BUG-01: letters by reply-by day (none last), then by id. */
    private static final java.util.Comparator<com.rndmodgames.futtoboru.data.Message> REPLY_ORDER =
            java.util.Comparator.comparing(com.rndmodgames.futtoboru.data.Message::getReplyBy,
                    java.util.Comparator.nullsLast(java.util.Comparator.<LocalDateTime>naturalOrder()))
                    .thenComparing(com.rndmodgames.futtoboru.data.Message::getId,
                            java.util.Comparator.nullsLast(java.util.Comparator.<Long>naturalOrder()));

    private boolean staleDrawWarned;

    /**
     * PT-B01 safety net for the INBOX -> DRAW button: true when a draw is really pending. When none is (the button
     * was stale, e.g. the draw message was read in the inbox), the read draw messages stop being mandatory, a
     * warning is logged once, and the caller refreshes the top bar instead of looping on the inbox.
     */
    public boolean drawStillPending() {
        SaveGame g = gameInstance.getCurrentGame();
        if (g != null) {
            com.rndmodgames.futtoboru.system.save.SaveDefaults.clearReadMandatoryDraws(g.getAllMessages());
        }
        boolean pending = getNextGameAction() == DRAW_ACTION;
        if (!pending && !staleDrawWarned) {
            staleDrawWarned = true;
            Log.warn(Log.ENGINE_GAME, "FuttoboruGameEngine", "Draw button shown but no draw message is pending; button refreshed");
        }
        return pending;
    }

    /**
     * Check if the Game can CONTINUE or MATCH PREVIEW or DRAW
     * 
     * 1: CONTINUE GAME
     * 2: MATCH PREVIEW
     * 4: DRAW (mandatory - blocks time advancement)
     */
    public int getNextGameAction() {
        
        SaveGame currentGame = gameInstance.getCurrentGame();

        // FIX-SUCCESSION-CHOICE: nothing moves on until the player names his successor or ends the career
        if (com.rndmodgames.futtoboru.engine.jobs.Succession.awaitsPlayer(currentGame)) {
            return SUCCESSION_ACTION;
        }
        
        /**
         * Check for mandatory messages that block time advancement
         * (e.g., draw screens that must be viewed)
         */
        if (currentGame != null && currentGame.getAllMessages() != null) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Checking for mandatory messages. Total messages: " + currentGame.getAllMessages().size());
            
            for (com.rndmodgames.futtoboru.data.Message message : currentGame.getAllMessages()) {
                if (message != null) {
                    boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                    boolean isUnread = message.getIsRead() == null || !message.getIsRead();
                    boolean isNotDeleted = message.getIsDeleted() == null || !message.getIsDeleted();
                    String messageType = message.getMessageType();
                    
                    if (isMandatory && isUnread && isNotDeleted) {
                        Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Found mandatory message - Type: " + messageType + 
                                         ", Title: " + message.getTitle() + ", IsMandatory: " + isMandatory + 
                                         ", IsRead: " + message.getIsRead());
                        
                        // Check if it's a draw-related message
                        if (messageType != null && 
                            (messageType.equals("LEAGUE_DRAW") || 
                             messageType.equals("CUP_DRAW") ||
                             messageType.equals("FIXTURE_DRAW"))) {
                            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Mandatory draw message found, blocking time advancement");
                            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: BLOCKING TIME ADVANCEMENT - Mandatory draw message: " + message.getTitle());
                            return DRAW_ACTION;
                        }
                    }
                }
            }
            
            // CRITICAL: Also check scheduledMessages for ANY mandatory draw messages
            // This matches the blocking logic in hasMandatoryUnreadDrawMessages() which blocks on ANY scheduled mandatory draw message
            // The button should show DRAW_ACTION if there's ANY mandatory draw message scheduled, regardless of when it's due
            if (currentGame.getScheduledMessages() != null) {
                LocalDateTime currentDate = currentGame.getGameDate();
                Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Checking scheduled messages for mandatory draws. Total scheduled: " + currentGame.getScheduledMessages().size());
                for (com.rndmodgames.futtoboru.data.Message message : currentGame.getScheduledMessages()) {
                    if (message != null) {
                        boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                        String messageType = message.getMessageType();
                        
                        // Return DRAW_ACTION if it's a mandatory draw message, regardless of scheduled date
                        // This ensures the button shows correctly when hasMandatoryUnreadDrawMessages() blocks continueGame()
                        if (isMandatory) {
                            if (messageType != null && 
                                (messageType.equals("LEAGUE_DRAW") || 
                                 messageType.equals("CUP_DRAW") ||
                                 messageType.equals("FIXTURE_DRAW"))) {
                                Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Found scheduled mandatory draw message: " + message.getTitle() + 
                                             " (scheduled: " + message.getScheduledDate() + ", current: " + currentDate + 
                                             ") - returning DRAW_ACTION");
                                return DRAW_ACTION;
                            }
                        }
                    }
                }
            }
        }

        // Current Club (can be null for unemployed players)
        Club currentClub = currentGame.getCurrentClub();
        
        /**
         * Check if Current Club has a MATCH TODAY
         * NOTE: If player is unemployed (no club), skip match check
         */
        if (currentClub != null) {
            boolean matchDay = scheduler.checkClubMatchDay(currentClub);
            
            if (matchDay) {
                // FIX-ARG-MATCHDAY: "match day" only with a match the preview and the result can open; otherwise
                // Continue (the day goes on) and a warning, never a bar with nothing to press
                Match open = nextPlayerMatch();
                if (open != null && currentGame.getClubById(open.getHomeClubId()) != null
                        && currentGame.getClubById(open.getAwayClubId()) != null
                        && resultRecorder().isPlayable(open)) {
                    return MATCH_PREVIEW_ACTION;
                }
                Log.warn(Log.ENGINE_GAME, "FuttoboruGameEngine", "Match day without a match to open ("
                        + (open == null ? "none" : "match " + open.getId()) + "): Continue instead");
            }
        }

        // NAT-19: the player's international today (beside or without a club): the national match screen
        if (currentGame != null && currentGame.getGameDate() != null
                && com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.today(currentGame,
                        currentGame.getGameDate().toLocalDate()) != null) {
            return NATIONAL_MATCH_ACTION;
        }

        return CONTINUE_GAME_ACTION;
    }
    
    /**
     * E-21f: a match readied to be watched in the viewer: prepared once (sheets frozen, injuries rolled) and played on
     * the ECS world, then recorded through {@link #finishWatch}, so the recorded result is the one watched.
     */
    public static final class WatchSession {
        private final MatchSimulator simulator;
        private final MatchSimulator.Prepared prepared;
        private final WatchedMatch watched;
        private final boolean readOnly;
        /** ER66-09b: the outcome is applied and recorded (at the whistle for a tie that may go to kicks). */
        private boolean recorded;
        /** NAT-19: the player's international being watched (null for a club match) */
        private National national;

        private WatchSession(MatchSimulator simulator, MatchSimulator.Prepared prepared, WatchedMatch watched) {
            this(simulator, prepared, watched, false);
        }

        private WatchSession(MatchSimulator simulator, MatchSimulator.Prepared prepared, WatchedMatch watched,
                boolean readOnly) {
            this.simulator = simulator;
            this.prepared = prepared;
            this.watched = watched;
            this.readOnly = readOnly;
        }

        /** F-07: a played match shown again; it is never applied or recorded. */
        public boolean readOnly() {
            return readOnly;
        }

        public MatchSimulator.Prepared prepared() {
            return prepared;
        }

        /** NAT-19: true when this is the player's international (recorded in the national record, not as a club match). */
        public boolean isNational() {
            return national != null;
        }

        public WatchedMatch watched() {
            return watched;
        }

        /**
         * FIX-VIEW-CROWD: the crowd the watched match is played before: a match shown again its recorded attendance,
         * else the gate the result will record (never the tickets sold so far that sit on the match before kick-off).
         */
        public int gate() {
            if (national != null) {
                com.rndmodgames.futtoboru.data.Stadium ground = prepared.homeClub().getStadium();
                return ground != null && ground.getCapacity() != null ? ground.getCapacity() * 8 / 10 : NATIONAL_GATE;
            }
            Integer recorded = prepared.match().getAttendance();
            if (readOnly && recorded != null && recorded > 0) {
                return recorded;
            }
            return simulator.gate(prepared);
        }

        /** Writes the finished match's outcome on the match, the same step the unwatched result takes. */
        public void apply() {
            if (readOnly) {
                return;
            }
            if (national != null) {
                return; // NAT-19: an international writes nothing on a club match; finishWatch records it
            }
            simulator.apply(prepared, watched.outcome());
        }
    }

    /** NAT-19: the crowd shown at an international whose ground has no capacity (placeholder, D30) */
    static final int NATIONAL_GATE = 20000;

    /** NAT-19: what a watched international keeps to be recorded at the whistle */
    private static final class National {
        private final com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture fixture;
        private final com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.Sides sides;
        private final com.rndmodgames.futtoboru.engine.internationals.InternationalMatch.Staged staged;
        private final String engineId;

        private National(com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture fixture,
                com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.Sides sides,
                com.rndmodgames.futtoboru.engine.internationals.InternationalMatch.Staged staged, String engineId) {
            this.fixture = fixture;
            this.sides = sides;
            this.staged = staged;
            this.engineId = engineId;
        }
    }

    /** NAT-19: the player's international of today, or null. */
    public com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture nationalMatchToday() {
        SaveGame g = gameInstance.getCurrentGame();
        return g == null || g.getGameDate() == null ? null
                : com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.today(g, g.getGameDate().toLocalDate());
    }

    /** NAT-19: true when the player's international can be watched (the ECS engine, a match today). */
    public boolean canWatchNational() {
        return MatchEngines.watchAvailableIn(gameInstance.getCurrentGame()) && nationalMatchToday() != null;
    }

    /**
     * NAT-19: the player's international readied to be watched on the ECS world: its sides as the background would
     * make them, played on the stream the unwatched match uses. Null when there is nothing to watch. Nothing is
     * recorded until {@link #finishWatch}.
     */
    public WatchSession startNationalWatch() {
        if (!canWatchNational()) {
            return null;
        }
        SaveGame g = gameInstance.getCurrentGame();
        com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture f = nationalMatchToday();
        com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.Sides sides =
                com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.sides(g, f);
        com.rndmodgames.futtoboru.engine.random.RandomSource root = com.rndmodgames.futtoboru.game.Futtoboru
                .randomOf(gameInstance);
        com.rndmodgames.futtoboru.engine.internationals.InternationalMatch.Staged staged =
                com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.stage(g, root, f, sides);
        try {
            com.rndmodgames.futtoboru.engine.simulation.MatchEngine engine = MatchEngines.watchEngine();
            MatchSimulator simulator = new MatchSimulator(gameInstance, root, engine);
            Match match = new Match();
            match.setHomeClubId(staged.home().getId());
            match.setAwayClubId(staged.away().getId());
            match.setMatchDateTime(staged.fixture().kickOff());
            match.setIsPlayed(false);
            MatchSimulator.Prepared prepared = MatchSimulator.preparedFor(match, staged.home(), staged.away(),
                    staged.fixture());
            WatchedMatch watched = engine.watch(staged.fixture(), root.fork("match:" + staged.fixture().matchKey()));
            if (watched == null) {
                staged.vanish();
                return null;
            }
            WatchSession session = new WatchSession(simulator, prepared, watched);
            session.national = new National(f, sides, staged, engine.id());
            Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Watching international " + f.id());
            return session;
        } catch (RuntimeException | AssertionError e) {
            Log.warn(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Cannot watch international " + f.id() + " (" + e + ")");
            staged.vanish();
            return null;
        }
    }

    /**
     * NAT-19: plays the player's international unwatched on the game's engine, records it and delivers the paper's
     * report. Null when there is none today.
     */
    public com.rndmodgames.futtoboru.engine.internationals.NationalRecord.Entry playNational() {
        com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture f = nationalMatchToday();
        if (f == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.internationals.NationalRecord.Entry e =
                com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.play(gameInstance.getCurrentGame(),
                        com.rndmodgames.futtoboru.game.Futtoboru.randomOf(gameInstance), messageManager, f, null);
        if (mainMenuManager != null) {
            mainMenuManager.updateDynamicComponents();
        }
        return e;
    }

    /**
     * True when the player has a match to play and the game plays on the ECS engine (its world or Settings). BUG-04: with the
     * instant engine there is nothing to watch, so no Watch at all (a watched match never contradicts the Settings
     * choice; see {@link MatchEngines#watchAvailableIn}).
     */
    public boolean canWatchMatch() {
        if (!MatchEngines.watchAvailableIn(gameInstance.getCurrentGame())) {
            return false;
        }
        Club club = gameInstance.getCurrentGame().getCurrentClub();
        return club != null && club.getScheduledMatches() != null && !club.getScheduledMatches().isEmpty();
    }

    /**
     * Prepares the player's next match to be watched; null when the engine has nothing to watch or there is no
     * playable match. Nothing is recorded until {@link #finishWatch}.
     */
    public WatchSession startWatch() {
        if (!canWatchMatch()) {
            return null;
        }
        Match match = nextPlayerMatch();
        if (match == null || !resultRecorder().isPlayable(match)) {
            return null;
        }
        MatchSimulator simulator = new MatchSimulator(gameInstance,
                com.rndmodgames.futtoboru.game.Futtoboru.randomOf(gameInstance), MatchEngines.watchEngine());
        MatchSimulator.Prepared prepared = simulator.prepare(match);
        WatchedMatch watched;
        try {
            watched = prepared != null ? simulator.watch(prepared) : null;
        } catch (RuntimeException | AssertionError e) {
            // E06-PLUMB: a match the ECS engine cannot build is not offered to watch; it plays as usual (fallback)
            Log.warn(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Cannot watch match " + match.getId() + " (" + e + ")");
            watched = null;
        }
        if (watched == null) {
            return null;
        }
        Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Watching match " + match.getId());
        return new WatchSession(simulator, prepared, watched);
    }

    /** F-07: true when this played match can be rebuilt and watched again (ECS-played, sheets and version saved). */
    public static boolean canWatchAgain(Match match) {
        return MatchSimulator.canWatchAgain(match);
    }

    /**
     * F-07: the played match rebuilt to be watched again, read-only; null when it cannot be rebuilt or the rebuild no
     * longer plays to the saved result (an older engine or changed data): then only the saved report can be shown.
     */
    public WatchSession startRewatch(Match match) {
        MatchSimulator simulator = new MatchSimulator(gameInstance);
        MatchSimulator.Replay replay = simulator.replay(match);
        if (replay == null || !replay.matchesRecord()) {
            return null;
        }
        return new WatchSession(simulator, replay.prepared(), replay.start(), true);
    }

    /** Records the watched (finished) match through the single result path and refreshes the screens. */
    public void finishWatch(WatchSession session) {
        if (session.readOnly()) {
            return; // F-07: a match watched again records nothing
        }
        record(session);
        if (mainMenuManager != null) {
            mainMenuManager.updateDynamicComponents();
        }
    }

    /** Applies and records the watched match once (ER66-09b: it may already be, at the final whistle). */
    private void record(WatchSession session) {
        if (session.recorded) {
            return;
        }
        session.recorded = true;
        session.apply();
        if (session.national != null) { // NAT-19: the international goes to the national record
            National n = session.national;
            try {
                com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.finish(gameInstance.getCurrentGame(),
                        com.rndmodgames.futtoboru.game.Futtoboru.randomOf(gameInstance), messageManager, n.fixture,
                        n.sides, com.rndmodgames.futtoboru.engine.internationals.InternationalMatch.resultOf(
                                n.fixture.id(), n.fixture.home(), n.fixture.away(), session.watched().outcome(),
                                n.engineId));
            } finally {
                n.staged.vanish();
            }
            return;
        }
        resultRecorder().record(session.prepared().match());
    }

    /**
     * ER66-09b: at the final whistle of a watched cup tie the era may settle from the penalty mark (the European
     * cups from 1970-71, {@link com.rndmodgames.futtoboru.engine.cup.PenaltyShootout#mayDecide}), the match is
     * recorded at once, so the tie's resolver plays any extra time and shoot-out now, on their own streams, and the
     * screen can show the recorded kicks ({@code Match#getShootoutKicks}) before its result. FIX-ET-WATCH: every cup
     * tie is recorded at its whistle, so the extra time the resolver plays shows (a.e.t.). {@link #finishWatch} then
     * records nothing again. Any other match waits for {@link #finishWatch} as before.
     *
     * @return true when the match was recorded now
     */
    public boolean recordAtWhistle(WatchSession session) {
        if (session == null || session.readOnly() || session.recorded || session.national != null
                || !session.watched().live().finished()) {
            return false;
        }
        com.rndmodgames.futtoboru.data.Match match = session.prepared().match();
        // FIX-ET-WATCH: any cup tie, so extra time played after the whistle is shown (a.e.t.) before the result
        boolean cup = match != null && match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH;
        if (!cup && !com.rndmodgames.futtoboru.engine.cup.PenaltyShootout.mayDecide(gameInstance.getCurrentGame(),
                match)) {
            return false;
        }
        record(session);
        return true;
    }

    /**
     * The current club's next playable match (both teams determined, not played, today or past), after sorting its
     * schedule; null (and logged) when there is none or the player is unemployed.
     */
    private Match nextPlayerMatch() {
        // Get Current Club
        Club currentClub = gameInstance.getCurrentGame().getCurrentClub();
        
        // Null check: unemployed players don't have a club
        if (currentClub == null || currentClub.getScheduledMatches() == null) {
            Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Cannot process match result: player is unemployed (no club)");
            return null;
        }
        
        // Sort matches chronologically
        Comparator<Match> comparatorChronological = (match1, match2) -> match1.getMatchDateTime()
                                                             .compareTo(match2.getMatchDateTime());
        Collections.sort(currentClub.getScheduledMatches(), comparatorChronological);
        
        // Check we have at least one match
        if (currentClub.getScheduledMatches().isEmpty()) {
            Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "No scheduled matches to simulate");
            return null;
        }
        
        // Find the next playable match (both teams determined, not played, date is today or past)
        Match nextMatch = null;
        LocalDateTime currentDate = gameInstance.getCurrentGame().getGameDate();
        
        for (Match match : currentClub.getScheduledMatches()) {
            // Skip if teams not determined
            if (match.getHomeClubId() == null || match.getAwayClubId() == null) {
                continue;
            }
            
            // Skip if already played
            if (match.getIsPlayed() != null && match.getIsPlayed()) {
                continue;
            }

            // A-01: a later cup round every entrant lists is not the club's match unless it plays in it
            if (!currentClub.getId().equals(match.getHomeClubId())
                    && !currentClub.getId().equals(match.getAwayClubId())) {
                continue;
            }
            
            // Skip if match day is in the future (by date: the game clock stays before the 15:00 kick-off, V-01)
            if (match.getMatchDateTime() != null
                    && match.getMatchDateTime().toLocalDate().isAfter(currentDate.toLocalDate())) {
                continue;
            }
            
            // This match is playable
            nextMatch = match;
            break;
        }
        
        if (nextMatch == null) {
            Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "No playable matches found for club: " + currentClub.getName());
        }
        return nextMatch;
    }

    /**
     * Process match result - simulate match and update game state
     * 
     * v1.0: Uses MatchSimulator to generate actual match results
     */
    public void getMatchResult() {

        Log.info(Log.ENGINE_MATCH, "MATCH RESULT - SIMULATING MATCH");

        PlayerMatch match = startMatchResult();
        if (match != null) {
            finishMatchResult(match, match.compute());
        }
    }

    /**
     * PT1-13: the player's match readied (render thread): sheets frozen, injuries rolled. Its outcome comes from
     * {@link PlayerMatch#compute()} (any thread), then {@link #finishMatchResult}. Null when there is no match to play.
     * The same steps as {@link MatchResultRecorder#play}, so the result is the same split or not.
     */
    public PlayerMatch startMatchResult() {
        settleInterval(); // MATCH-02: never two matches between the halves
        Match nextMatch = nextPlayerMatch();
        if (nextMatch == null) {
            return null;
        }
        MatchSimulator simulator = new MatchSimulator(gameInstance);
        MatchSimulator.Prepared prepared = resultRecorder().isPlayable(nextMatch) ? simulator.prepare(nextMatch) : null;
        if (prepared == null) {
            Log.error(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Match not played: " + nextMatch.getId());
            return null;
        }
        return new PlayerMatch(simulator, prepared);
    }

    /** PT1-13: applies and records the player's match (table, cup, lists, message, draw blocker), render thread. */
    public void finishMatchResult(PlayerMatch match, com.rndmodgames.futtoboru.engine.simulation.MatchOutcome outcome) {
        match.simulator.apply(match.prepared, outcome);
        resultRecorder().record(match.prepared.match());
        if (mainMenuManager != null) {
            mainMenuManager.updateDynamicComponents();
        }
    }

    // ------------------------------------------------------------------ MATCH-02: the interval of the player's match

    /** MATCH-02: the player's match stopped at the change of ends, waiting for his word; null when none. */
    private PlayerMatch atInterval;

    /**
     * MATCH-02: plays the player's match up to the change of ends to be followed minute by minute: the outcome on his
     * standing order is written on the match (so the ticker can tell the first half) but not recorded until
     * {@link #giveIntervalWord} or {@link #settleInterval}. On the ECS engine (no interval to stop at) the match is
     * finished as before.
     *
     * @return true when the match waits at the interval, false when it was finished at once
     */
    public boolean playToInterval(PlayerMatch match) {
        return playToInterval(match, false);
    }

    /**
     * SUB-INSTANT-STOP: as {@link #playToInterval(PlayerMatch)}; with {@code askStops} (the player's "Ask me at 60' and
     * 75'" option) and a rule of the day that lets any man be changed, the second half is played in stages and the
     * clock stops again at 60' and 75' for a tactical substitution ({@link #stopMinute}, {@link #giveStopOrder}).
     */
    public boolean playToInterval(PlayerMatch match, boolean askStops) {
        settleInterval();
        if (match == null || !match.simulator.hasInterval()) {
            if (match != null) {
                finishMatchResult(match, match.compute());
            }
            return false;
        }
        stopAt = 0;
        stopOrders.clear();
        stopSteps = java.util.List.of();
        staged =askStops && stopsOffered(match);
        match.simulator.apply(match.prepared, staged
                ? match.simulator.computeStaged(match.prepared, null, java.util.Map.of(), null, java.util.Map.of())
                : match.compute());
        atInterval = match;
        stopAt = staged ? MinuteStops.HALF : 0;
        Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Match " + match.prepared.match().getId()
                + " waits at the interval");
        return true;
    }

    /** MATCH-02: the player's match waiting at the change of ends, or null. */
    public Match matchAtInterval() {
        return atInterval != null ? atInterval.prepared.match() : null;
    }

    /** MATCH-02: true when the player's match is on the home side (the panel's own side). */
    public boolean intervalHome() {
        Club mine = gameInstance.getCurrentGame().getCurrentClub();
        return atInterval != null && mine != null && mine.getId().equals(atInterval.prepared.match().getHomeClubId());
    }

    /**
     * MATCH-02: the secretary's word at the interval: the second half is played again on it (the first half is the
     * same draw for draw) and the match recorded. A null word leaves it to the standing order.
     */
    public void giveIntervalWord(com.rndmodgames.futtoboru.data.IntervalWord word) {
        giveIntervalOrders(word, java.util.Map.of());
    }

    /**
     * MATCH-03: the word and the calls on the secretary's men hurt in the first half ({@code calls} by person id; a
     * man not named gets the trainer's advice): the second half is played again on them and the match recorded.
     */
    public void giveIntervalOrders(com.rndmodgames.futtoboru.data.IntervalWord word,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls) {
        giveIntervalOrders(word, calls, null);
    }

    /**
     * SUB-07: as {@link #giveIntervalOrders(com.rndmodgames.futtoboru.data.IntervalWord, java.util.Map)} with the
     * secretary's tactical substitution ({@code sub}; null: the trainer's plan; refused unless the rule is ANY).
     */
    public void giveIntervalOrders(com.rndmodgames.futtoboru.data.IntervalWord word,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls,
            com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order sub) {
        giveIntervalOrders(word, calls, sub, java.util.List.of());
    }

    /**
     * TAC66-14 (INST-PAR): as {@link #giveIntervalOrders(com.rndmodgames.futtoboru.data.IntervalWord, java.util.Map,
     * com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order)} with the secretary's step orders for the
     * second half ({@code steps}: catalogue step codes, {@code TacticSteps#code}; empty: none).
     */
    public void giveIntervalOrders(com.rndmodgames.futtoboru.data.IntervalWord word,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls,
            com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order sub, java.util.List<Integer> steps) {
        PlayerMatch match = atInterval;
        if (match == null) {
            return;
        }
        Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Word at the interval: " + word + ", hurt men: " + calls
                + ", substitution: " + sub);
        if (staged) {
            // SUB-INSTANT-STOP: the match goes on to the next stop that has a choice, else it is played out
            stopWord = word;
            stopCalls = calls != null ? calls : java.util.Map.of();
            stopSub = sub;
            stopSteps = steps != null ? java.util.List.copyOf(steps) : java.util.List.of();
            com.rndmodgames.futtoboru.engine.simulation.MatchOutcome outcome = stagedOutcome(match);
            match.simulator.apply(match.prepared, outcome);
            stopAt = nextStop(match, MinuteStops.FIRST_LATER);
            if (stopAt > 0) {
                return;
            }
            atInterval = null;
            finishMatchResult(match, outcome);
            return;
        }
        atInterval = null;
        finishMatchResult(match, match.simulator.computeAtInterval(match.prepared, word, calls, sub,
                steps != null ? steps : java.util.List.of()));
    }

    // ------------------------------------------------------------------ SUB-INSTANT-STOP: 60' and 75'

    /** the minutes of the match the instant result stops at */
    public static final class MinuteStops {
        public static final int HALF = 45;
        public static final int FIRST_LATER = 60;

        private MinuteStops() {
        }
    }

    /** true while the player's match is played in stages (he asked to be consulted at 60' and 75') */
    private boolean staged;
    /** the minute the player's match waits at: 45 (the interval), 60 or 75; 0: none or not staged */
    private int stopAt;
    private com.rndmodgames.futtoboru.data.IntervalWord stopWord;
    private java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> stopCalls = java.util.Map.of();
    private com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order stopSub;
    /** TAC66-14: the step orders given at the interval of a staged match */
    private java.util.List<Integer> stopSteps = java.util.List.of();
    private final java.util.Map<Integer, com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order> stopOrders =
            new java.util.TreeMap<>();

    private boolean homeOf(PlayerMatch match) {
        Club mine = gameInstance.getCurrentGame().getCurrentClub();
        return mine != null && mine.getId().equals(match.prepared.match().getHomeClubId());
    }

    /** true when the rule of the day lets the player's side change any man and a bench is named */
    private boolean stopsOffered(PlayerMatch match) {
        return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.tacticalAtStop(
                match.prepared.fixture(), homeOf(match), java.util.List.of(), MinuteStops.FIRST_LATER)
                != com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt.NONE;
    }

    private com.rndmodgames.futtoboru.engine.simulation.MatchOutcome stagedOutcome(PlayerMatch match) {
        return match.simulator.computeStaged(match.prepared, stopWord, stopCalls, stopSub, stopOrders, stopSteps);
    }

    /** the player's side's substitutions the match as written stands on */
    private java.util.List<com.rndmodgames.futtoboru.data.Substitution> mySubstitutions(PlayerMatch match) {
        Long mine = homeOf(match) ? match.prepared.match().getHomeClubId() : match.prepared.match().getAwayClubId();
        java.util.List<com.rndmodgames.futtoboru.data.Substitution> out = new java.util.ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Substitution s : match.prepared.match().getSubstitutions()) {
            if (mine.equals(s.getClubId())) {
                out.add(s);
            }
        }
        return out;
    }

    /** the first stop from {@code from} on where the player has a choice (a substitute left to send on), 0 if none */
    private int nextStop(PlayerMatch match, int from) {
        for (int minute : com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.STOPS) {
            if (minute >= from && com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.tacticalAtStop(
                    match.prepared.fixture(), homeOf(match), mySubstitutions(match), minute).open()) {
                return minute;
            }
        }
        return 0;
    }

    /** the minute the player's match waits at (45, 60 or 75); 0 when no match waits or it is not played in stages */
    public int stopMinute() {
        return atInterval != null ? stopAt : 0;
    }

    /** true when the match waiting is played in stages (the player asked to be consulted at 60' and 75') */
    public boolean stagedMatch() {
        return atInterval != null && staged;
    }

    /** the player's tactical choice at the stop the match waits at ({@code NONE} at the interval or without one) */
    public com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt stopTactical() {
        if (atInterval == null || !staged || stopAt < MinuteStops.FIRST_LATER) {
            return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt.NONE;
        }
        return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.tacticalAtStop(
                atInterval.prepared.fixture(), homeOf(atInterval), mySubstitutions(atInterval), stopAt);
    }

    /** the player's side's lead (goals up, negative: behind) at the stop, from the match as written */
    public int stopLead() {
        if (atInterval == null) {
            return 0;
        }
        Match m = atInterval.prepared.match();
        long home = m.getHomeGoalMinutes().stream().filter(g -> g <= stopAt).count();
        long away = m.getAwayGoalMinutes().stream().filter(g -> g <= stopAt).count();
        return (int) (homeOf(atInterval) ? home - away : away - home);
    }

    /** the trainer's change still to come for the player's side at this stop (null: none planned) */
    public com.rndmodgames.futtoboru.data.Substitution stopPlanned() {
        if (atInterval == null || !staged) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Substitution s : mySubstitutions(atInterval)) {
            if (s.getReason() == com.rndmodgames.futtoboru.data.Substitution.Reason.TACTICAL
                    && s.getMinute() >= stopAt) {
                return s;
            }
        }
        return null;
    }

    /**
     * SUB-INSTANT-STOP: the secretary's answer at 60' or 75': {@code order} a man off and a bench man on, {@code
     * Order.KEEP} no change from here (the trainer's plan dropped), null the trainer's way. The match goes on to the
     * next stop with a choice, or is played out and recorded.
     *
     * @return false when the referee refused the order (the match still waits at the stop)
     */
    public boolean giveStopOrder(com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order order) {
        PlayerMatch match = atInterval;
        if (match == null || !staged || stopAt < MinuteStops.FIRST_LATER) {
            return false;
        }
        int at = stopAt;
        if (order != null) {
            stopOrders.put(at, order);
        }
        com.rndmodgames.futtoboru.engine.simulation.MatchOutcome outcome = stagedOutcome(match);
        if (order != null && !order.keep() && !carriedOut(outcome, match, at, order)) {
            stopOrders.remove(at);
            match.simulator.apply(match.prepared, stagedOutcome(match));
            Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Substitution refused at " + at + "': " + order);
            return false;
        }
        match.simulator.apply(match.prepared, outcome);
        Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Stop at " + at + "': " + order);
        stopAt = nextStop(match, at + 1);
        if (stopAt == 0) {
            atInterval = null;
            finishMatchResult(match, outcome);
        }
        return true;
    }

    private boolean carriedOut(com.rndmodgames.futtoboru.engine.simulation.MatchOutcome outcome, PlayerMatch match,
            int minute, com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order order) {
        Long mine = homeOf(match) ? match.prepared.match().getHomeClubId() : match.prepared.match().getAwayClubId();
        for (com.rndmodgames.futtoboru.data.Substitution s : outcome.substitutions()) {
            if (mine.equals(s.getClubId()) && s.getMinute() == minute && order.offId().equals(s.getOffId())
                    && order.onId().equals(s.getOnId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * SUB-07: the player's tactical choice at the change of ends, his side {@code lead} goals up; {@code
     * TacticalAt.NONE} when no match waits or the rule of the day is not ANY.
     */
    public com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt intervalTactical(int lead) {
        if (atInterval == null) {
            return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt.NONE;
        }
        return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.tacticalAt(atInterval.prepared.fixture(),
                intervalHome(), lead);
    }

    /**
     * MATCH-03: the player's men hurt in the first half who can still stand, from the match's kick-off record (what
     * the interval panel asks about); empty when none or no match waits.
     */
    public java.util.List<com.rndmodgames.futtoboru.data.MatchInjury> intervalHurt() {
        if (atInterval == null) {
            return java.util.List.of();
        }
        com.rndmodgames.futtoboru.engine.simulation.MatchFixture f = atInterval.prepared.fixture();
        java.util.List<com.rndmodgames.futtoboru.data.MatchInjury> standing = com.rndmodgames.futtoboru.engine.injuries
                .HurtMen.standingAtInterval(intervalHome() ? f.homeInjuries() : f.awayInjuries());
        // SUB-04: a man already replaced by the substitute is not asked about
        java.util.Set<Long> replaced = intervalBench().replaced();
        standing.removeIf(i -> replaced.contains(i.getPersonId()));
        return standing;
    }

    /**
     * SUB-04: the player's bench at the change of ends (whether the substitute may come on for each hurt man, and
     * why not); {@code AtInterval.NONE} when no match waits or the rules allow none.
     */
    public com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.AtInterval intervalBench() {
        if (atInterval == null) {
            return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.AtInterval.NONE;
        }
        com.rndmodgames.futtoboru.engine.simulation.MatchFixture f = atInterval.prepared.fixture();
        com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.AtInterval at =
                com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.atInterval(f, intervalHome());
        if (at.rule().allows()) {
            return at;
        }
        // no bench named: the rule still shows, with nobody to send on (the panel's "why" line)
        com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Rule rule =
                com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.rule(
                        f.kickOff() != null ? f.kickOff().toLocalDate() : null, f.competition(),
                        com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(f.home()));
        return rule.allows() ? new com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.AtInterval(rule, 0,
                java.util.Set.of(), java.util.Set.of(),
                rule.reason() == com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason.GOALKEEPER_INJURY)
                : at;
    }

    /** MATCH-02: a match left at the interval is recorded as it stands (the standing order); nothing when none. */
    public void settleInterval() {
        PlayerMatch match = atInterval;
        if (match == null) {
            return;
        }
        atInterval = null;
        stopAt = 0;
        Log.info(Log.ENGINE_MATCH, "FuttoboruGameEngine", "Interval left to the standing order");
        resultRecorder().record(match.prepared.match());
        if (mainMenuManager != null) {
            mainMenuManager.updateDynamicComponents();
        }
    }

    /** PT1-13: the player's match between {@link #startMatchResult()} and {@link #finishMatchResult}. */
    public static final class PlayerMatch {
        private final MatchSimulator simulator;
        private final MatchSimulator.Prepared prepared;

        PlayerMatch(MatchSimulator simulator, MatchSimulator.Prepared prepared) {
            this.simulator = simulator;
            this.prepared = prepared;
        }

        /** True on the ECS engine (seconds a match): worth computing off the render thread. */
        public boolean slow() {
            return com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS.equals(simulator.engine().id());
        }

        /** The outcome; any thread (reads only the fixture and the match's own random stream). */
        public com.rndmodgames.futtoboru.engine.simulation.MatchOutcome compute() {
            return simulator.compute(prepared);
        }
    }
    
    /**
     * S2-HOLIDAY: "Let the committee run the club until..." from today: the day {@code kind} means (or {@code picked}),
     * a match left at the interval recorded first. Drive the holiday with {@link
     * com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday#step()} and end it with {@code finish()}.
     */
    public com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday startHoliday(
            com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday.Until kind, LocalDate picked) {
        settleInterval();
        LocalDate today = gameInstance.getCurrentGame().getGameDate().toLocalDate();
        return new com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday(gameInstance, kind,
                com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday.dateFor(today, kind, picked));
    }

    /**
     * TODO: Continue Game should be fully automatic, the Engine will take care of how long the game has to move forward
     *  
     *  - Day
     *  - Hours
     *  - Etc
     *  
     *  TODO: add a loading screen or processing indicator
     */
    public void continueGame() {
        DayAdvance day = startDay();
        if (day.blocked()) {
            return;
        }
        List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> outcomes = new ArrayList<>();
        if (day.needsCompute()) {
            step("matches.compute", () -> outcomes.addAll(day.compute()));
        }
        finishDay(day, outcomes);
    }

    /**
     * PT1-13: the first part of a day (render thread): the day's letters, the draw check, the day's matches found and,
     * on the ECS engine, readied (team sheets frozen, injuries rolled) for {@link DayAdvance#compute()}, which may run
     * on another thread; the instant engine plays them here. Then {@link #finishDay}. {@link #continueGame()} is both
     * in a row; split or not, the same seed plays the same day.
     */
    public DayAdvance startDay() {
        return startDay(null);
    }

    /**
     * TAC66-02b: true when the club has another match the day would play beside {@code match} (teams set, not played,
     * dated today or passed by, playable): the day's collection ({@link #collectMatches}) would ready it.
     */
    private boolean playsAgainToday(SaveGame game, Match match, Long clubId, LocalDateTime today) {
        Club club = clubId != null ? game.getClubById(clubId) : null;
        if (club == null || club.getScheduledMatches() == null) {
            return false;
        }
        for (Match other : club.getScheduledMatches()) {
            if (other == null || other == match || (other.getId() != null && other.getId().equals(match.getId()))
                    || Boolean.TRUE.equals(other.getIsPlayed()) || other.getHomeClubId() == null
                    || other.getAwayClubId() == null || other.getMatchDateTime() == null
                    || other.getMatchDateTime().toLocalDate().isAfter(today.toLocalDate())
                    || (!clubId.equals(other.getHomeClubId()) && !clubId.equals(other.getAwayClubId()))) {
                continue; // A-01: a later cup round every entrant lists is not the club's match
            }
            if (resultRecorder().isPlayable(other)) {
                return true;
            }
        }
        return false;
    }

    /**
     * PERF-2: "Play match and continue" in one: the player's match (readied by {@link #startMatchResult()}, not
     * watched, not stopped at the interval) and the day. On a match day it can share ({@link #canShareDay}) the match
     * becomes the day's first task, computed beside the others by {@link DayAdvance#compute()} and applied and recorded
     * by {@link #finishDay} before them; otherwise it is played and recorded here first, as Match Result then Continue
     * did. Same results, letters and order either way.
     */
    public DayAdvance startDay(PlayerMatch player) {
        if (player != null && !canShareDay(player)) {
            finishMatchResult(player, player.compute());
            player = null;
        }
        DayAdvance day = startDayWith(player);
        if (player != null && day.blocked()) {
            finishMatchResult(player, player.compute()); // nothing else plays today; the draw waits as before
        }
        return day;
    }

    /**
     * PERF-2: true when the player's match may be computed with the day's others and recorded after the day's start
     * with nothing changed: the ECS engine (the instant engine plays its day on the render thread), no match at the
     * interval, not a cup tie (recording it may set the next round's clubs, which the day's start would pick up), and
     * no letter due today (its delivery, and its id, must still come after the match's letters), and no other match of
     * either club to play today (TAC66-02b, D31: a fixture passed by and played today must be readied after the
     * player's match is recorded, its injuries and fatigue on the men, as the watched match and Match Result do).
     */
    public boolean canShareDay(PlayerMatch player) {
        if (player == null || !player.slow() || atInterval != null) {
            return false;
        }
        Match m = player.prepared.match();
        if (m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH) {
            return false;
        }
        SaveGame game = gameInstance.getCurrentGame();
        LocalDateTime today = game.getGameDate();
        if (playsAgainToday(game, m, m.getHomeClubId(), today) || playsAgainToday(game, m, m.getAwayClubId(), today)) {
            return false;
        }
        if (game.getScheduledMessages() != null) {
            for (com.rndmodgames.futtoboru.data.Message message : game.getScheduledMessages()) {
                if (message != null && message.getScheduledDate() != null
                        && !message.getScheduledDate().isAfter(today)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * PERF-2: the Match Result button then Continue (the season runs' and "Play match and continue"'s path): the
     * player's match and the day, the match computed beside the day's others ({@link #startDay(PlayerMatch)}).
     */
    public void playMatchAndContinue() {
        Log.info(Log.ENGINE_MATCH, "MATCH RESULT - SIMULATING MATCH");
        DayAdvance day = startDay(startMatchResult());
        if (day.blocked()) {
            return;
        }
        List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> outcomes = new ArrayList<>();
        if (day.needsCompute()) {
            step("matches.compute", () -> outcomes.addAll(day.compute()));
        }
        finishDay(day, outcomes);
    }

    private DayAdvance startDayWith(PlayerMatch player) {

        //
        Log.debug(Log.ENGINE_GAME, "FuttoboruGameEngine", "ADVANCING THE SIMULATION");
        // FIX-SAVE-HANG-a: the world is frozen while a save is written: the day waits for it (the UI polls instead)
        com.rndmodgames.futtoboru.system.save.SaveJob.awaitIdle(
                com.rndmodgames.futtoboru.system.save.SaveJob.DAY_WAIT_MILLIS);
        // MATCH-02: a match left at the interval is recorded on its standing order before the day moves on
        step("matches.settleInterval", this::settleInterval);
        
        // Get Current Day
        LocalDateTime current = gameInstance.getCurrentGame().getGameDate();
        
        /**
         * STEP 4: Deliver scheduled messages FIRST, BEFORE checking for mandatory messages
         * This ensures messages scheduled for the current date are delivered and can be checked
         * CRITICAL: This must happen BEFORE the mandatory message check, otherwise scheduled messages
         * never get delivered because we block before reaching this code
         */
        Log.info(Log.ENGINE_GAME, "STEP 4: Delivering scheduled messages for date: " + current);
        int scheduledCountBefore = (gameInstance.getCurrentGame().getScheduledMessages() != null) ? 
            gameInstance.getCurrentGame().getScheduledMessages().size() : 0;
        Log.info(Log.ENGINE_GAME, "Scheduled messages before delivery: " + scheduledCountBefore);
        
        step("messages.deliver", () -> messageManager.deliverScheduledMessages(current));
        
        int scheduledCountAfter = (gameInstance.getCurrentGame().getScheduledMessages() != null) ? 
            gameInstance.getCurrentGame().getScheduledMessages().size() : 0;
        int allMessagesCount = (gameInstance.getCurrentGame().getAllMessages() != null) ? 
            gameInstance.getCurrentGame().getAllMessages().size() : 0;
        Log.info(Log.ENGINE_GAME, "Scheduled messages after delivery: " + scheduledCountAfter);
        Log.info(Log.ENGINE_GAME, "Total messages in inbox: " + allMessagesCount);
        
        // CRITICAL FIX: Check for mandatory unread draw messages AFTER delivering scheduled messages
        // This ensures messages scheduled for today are delivered first, then we check if they block progression
        // We also check scheduledMessages for future mandatory messages to block early
        if (hasMandatoryUnreadDrawMessages()) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "BLOCKING continueGame() - mandatory unread draw message exists");
            return DayAdvance.blocked(current); // Do not advance game until draw message is read
        }
        // FIX-SUCCESSION-CHOICE: the player's man is never replaced for him; the day waits on his choice
        if (com.rndmodgames.futtoboru.engine.jobs.Succession.awaitsPlayer(gameInstance.getCurrentGame())) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "BLOCKING continueGame() - the succession waits on the player");
            return DayAdvance.blocked(current);
        }
        
        /**
         * STEP 3.5: Simulate all matches scheduled for the current date
         * This must happen BEFORE advancing the date, so matches scheduled for "today" are simulated on "today"
         */
        Log.info(Log.ENGINE_GAME, "STEP 3.5: Simulating matches for current date: " + current);
        DayAdvance day = new DayAdvance(current, new MatchSimulator(gameInstance));
        day.progress = progress;
        progress.dayStarted(current.toLocalDate());
        day.messagesAtStart = messageCount();
        day.injuredAtStart = injuredCount();
        day.registrationsAtStart = progress == ContinueProgress.NONE ? 0 : registrationCount();
        if (player != null) {
            // PERF-2: the player's match is the day's first task; not collected again (recorded first in finishDay)
            day.player = player;
            day.simulatedToday.add(player.prepared.match());
        }
        step("matches.simulate", () -> collectMatches(day));
        return day;
    }

    /**
     * PT1-13: the rest of a day begun by {@link #startDay()} (render thread): the ECS outcomes applied and recorded in
     * the day's order, then the date moves on and every daily system runs.
     *
     * @param outcomes {@link DayAdvance#compute()}'s result, empty when {@link DayAdvance#needsCompute()} is false
     */
    public void finishDay(DayAdvance day, List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> outcomes) {
        if (day.blocked()) {
            return;
        }
        LocalDateTime current = day.current;
        List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> dayOutcomes = outcomes;
        if (day.player != null) {
            // PERF-2: the player's match first, as when it was played before the day began
            PlayerMatch player = day.player;
            day.player = null;
            boolean computed = outcomes.size() == day.prepared.size() + 1;
            finishMatchResult(player, computed ? outcomes.get(0) : player.compute());
            dayOutcomes = computed ? outcomes.subList(1, outcomes.size()) : outcomes;
        }
        List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> applied = dayOutcomes;
        step("matches.apply", () -> finishMatches(day, applied));
        // RES-01: on a Saturday every club's second eleven plays its first eleven's opponent's, the ground reversed
        step("reserves.play", () -> {
            List<com.rndmodgames.futtoboru.engine.team.SecondEleven.Played> played =
                    com.rndmodgames.futtoboru.engine.team.SecondEleven.playDay(gameInstance.getCurrentGame(),
                            current.toLocalDate(), Futtoboru.randomOf(gameInstance),
                            com.rndmodgames.futtoboru.engine.training.TrainingRules.of(
                                    gameInstance.getSession().database()));
            // XI2-FR: then the second-eleven friendlies arranged for today (the secretary's and the AI clubs')
            played = new java.util.ArrayList<>(played);
            played.addAll(com.rndmodgames.futtoboru.engine.team.ReserveFriendlies.playDay(
                    gameInstance.getCurrentGame(), current.toLocalDate(), Futtoboru.randomOf(gameInstance),
                    com.rndmodgames.futtoboru.engine.training.TrainingRules.of(gameInstance.getSession().database())));
            Club mine = gameInstance.getCurrentGame().getCurrentClub();
            for (com.rndmodgames.futtoboru.engine.team.SecondEleven.Played p : played) {
                if (mine != null && (p.home() == mine || p.away() == mine)) {
                    com.rndmodgames.futtoboru.engine.messages.InboxBudget.reservesPlayed(
                            gameInstance.getCurrentGame(), current.toLocalDate());
                }
            }
        });

/**
         * Increment By Required Unit
         * 
         * TODO: make it AM/PM or advance in smaller amount of time depending on time of season/etc as in FM
         */
        LocalDateTime newDate = current.plusDays(1);
        gameInstance.getCurrentGame().setGameDate(newDate);
        com.rndmodgames.futtoboru.engine.finances.BookMoney.useDay(newDate.toLocalDate()); // FIX-ECORATE: the day's rate

        // W-05: Living History bodies meet on their day; a law they carry is announced now (the past year's window:
        // its announcement moved with its date; ids already sent are skipped). Historical and Sandbox return at once.
        step("era.meetings", () -> {
            SaveGame g = gameInstance.getCurrentGame();
            if (!com.rndmodgames.futtoboru.engine.era.Meetings.daily(g, newDate.toLocalDate(),
                    Futtoboru.randomOf(gameInstance)).isEmpty()) {
                eraScheduler().announce(g, newDate.toLocalDate().minusYears(1), current.toLocalDate());
            }
        });
        // W-09: Living History's hazards (crowd collapse, club collapse): the monthly draw and the follow-up letters
        step("era.hazards", () -> com.rndmodgames.futtoboru.engine.era.Hazards.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));
        // W-13: the club's delegate: the letter before a meeting, the ceremonial minutes in Historical
        step("era.delegate", () -> com.rndmodgames.futtoboru.engine.era.Delegate.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // GB-2: the League management committee: the invitation, the AGM election, the committee questions
        step("era.committee", () -> com.rndmodgames.futtoboru.engine.era.Committee.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // GB-3: the FA council: the invitation, the election at the FA's annual meeting, the council questions
        step("era.council", () -> com.rndmodgames.futtoboru.engine.era.Council.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // ASM-09: an executive seat on an authority: the invitation, the bloc vote, the body's questions as letters
        step("era.exec", () -> com.rndmodgames.futtoboru.engine.era.ExecSeat.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));
        // VOTE-91: the spring 1891 penalty-kick letter and the vote's result (a special meeting in April, the Board in June)
        step("era.penaltyVote", () -> {
            SaveGame g = gameInstance.getCurrentGame();
            if (com.rndmodgames.futtoboru.engine.era.PenaltyVote.daily(g, newDate.toLocalDate(),
                    Futtoboru.randomOf(gameInstance), messageManager)) {
                eraScheduler().announce(g, newDate.toLocalDate().minusYears(1), current.toLocalDate());
            }
        });
        // ELECT-92: the League expansion campaign (23 Mar 1892 resolution: canvass letters, AI canvass, ballot letter)
        step("era.expansion", () -> com.rndmodgames.futtoboru.engine.season.ExpansionCampaign.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager,
                () -> authorityManager.getReElectionManager().campaignField(newDate.toLocalDate())));
        // W-06: the minutes of a meeting held today (and a press editorial on a notable result)
        step("era.minutes", () -> com.rndmodgames.futtoboru.engine.era.Minutes.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // G-11: the authorities and the press announce era changes (never twice; ids kept in the save)
        step("era.announce", () -> eraScheduler().announce(gameInstance.getCurrentGame(), current.toLocalDate(),
                newDate.toLocalDate()));
        // ER66-08: a club the era dissolves (rescue letter for the player's own, the fold, the news)
        step("era.clubFolds", () -> com.rndmodgames.futtoboru.engine.era.ClubDissolution.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), era(), messageManager,
                gameInstance.getClubStaffManager()));
        // RULE-91: a levy the League calls from its members (five guineas, 19 Sep 1891) is booked on its day, every club
        step("era.levy", () -> com.rndmodgames.futtoboru.engine.era.LeagueLevy.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate()));
        // ASM-02: an office whose term ends today is voted by its electorate (AI), the news and the new holder
        step("era.offices", () -> com.rndmodgames.futtoboru.engine.era.OfficeHolders.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));
        // ASM-10: the presidency: the invitation to stand, the agenda letter, the executive's questions settled (casting vote)
        step("era.presidency", () -> com.rndmodgames.futtoboru.engine.era.Presidency.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));
        // ASM-19: Historical: a sourced size change goes to the vote the day before the meeting where the player holds a blocking seat
        step("era.histBlock", () -> com.rndmodgames.futtoboru.engine.era.HistBlock.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));
        // ASM-17: an AI president tables a format on his body's meeting day; the vote writes next season's row
        step("era.formats", () -> com.rndmodgames.futtoboru.engine.era.FormatProposal.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));

        // G-02: the day's injury recovery, every club (a man fit again is available for today's matches)
        step("injuries.recover", () -> com.rndmodgames.futtoboru.engine.injuries.InjuryManager.recoverDaily(
                gameInstance.getCurrentGame(), newDate, messageManager));
        // FLU-01: an influenza wave in a club's region lays men abed, every club; the player's club gets the letters
        step("injuries.influenza", () -> com.rndmodgames.futtoboru.engine.injuries.Influenza.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // CALL-UP (D44): a Home Championship day takes the chosen men of every club away; letter a week before
        step("internationals.callups", () -> com.rndmodgames.futtoboru.engine.internationals.CallUps.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));
        // H-14b (D82 Q-10): the 1966 World Cup squads leave their clubs, and come back with a name
        step("internationals.worldcup", () -> com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));
        // NAT-08 (D88): today's tournament fixtures are played and kept in the edition's saved state
        step("internationals.tournament", () -> com.rndmodgames.futtoboru.engine.internationals.TournamentPlay.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance)));
        // NAT-07 (D88): today's internationals are played with the men called up; the result goes to the national record
        step("internationals.play", () -> com.rndmodgames.futtoboru.engine.internationals.InternationalPlay.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // NAT-19 (D88): the player's own international waits for him; the paper's word before it
        step("internationals.matchday", () -> com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.announce(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // NAT-22 (D88): AI clubs ask the selectors to spare their men; a player national manager gets the asks
        step("internationals.clubLevers", () -> com.rndmodgames.futtoboru.engine.internationals.ClubLevers.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // NAT-14b (D88): a national side's post falls vacant, the player is written to or applies, the body picks
        step("internationals.offers", () -> com.rndmodgames.futtoboru.engine.internationals.NationalOffers.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));

        // NAT-20 (D88): aims per edition, judged when it ends; confidence, reputation, dismissal
        step("internationals.aims", () -> com.rndmodgames.futtoboru.engine.internationals.NationalAims.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));

        // Check Game Scripts (may create new scheduled messages)
        step("scripts", scriptsManager::checkGameScripts);

        // Check Competition Schedules
        step("authority.schedule", authorityManager::checkCompetitionsSchedule);

        // CONT-09: a UEFA cup edition made at its season's start (entrants from the qualification graph, round one
        // drawn and dated in its reserved weeks); nothing before 1955
        step("continental.cups", () -> com.rndmodgames.futtoboru.engine.cup.ContinentalCups.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance)));

        // POST-01: the morning of the new day: a frozen or flooded ground puts its match off (every club alike); the
        // League match is rearranged, the cup tie played on the next free day, a friendly cancelled
        step("matches.postpone", () -> com.rndmodgames.futtoboru.engine.temporal.Postponements.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance),
                messageManager != null ? messageManager::deliverMessage : null));

        // ASM-23b: a players' strike (a consequence of exposure) puts the country's League matches off
        step("matches.strike", () -> com.rndmodgames.futtoboru.engine.temporal.Postponements.strikeDaily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(),
                messageManager != null ? messageManager::deliverMessage : null));

        // FIX-LINDEBT3 (D31): an AI club on bare books that cannot meet an away cup tie's fare scratches it (walkover)
        step("cups.scratch", () -> com.rndmodgames.futtoboru.engine.cup.CupScratch.daily(gameInstance.getCurrentGame(),
                newDate.toLocalDate(), com.rndmodgames.futtoboru.engine.travel.TravelRules.of(
                        gameInstance.getDatabase() != null ? gameInstance.getDatabase().getGameData() : null),
                resultRecorder()::recordWalkover, messageManager != null ? messageManager::deliverMessage : null));

        // ALL-01b: the Football Alliance's founding (May 1889 at the earliest, after the League's annual meeting)
        step("alliance.founding", () -> com.rndmodgames.futtoboru.engine.season.AllianceFounding.daily(gameInstance,
                newDate));

        // SCO-1890 (D58): a league founded by its data on its day (the Scottish League, 30 April 1890), AI only
        step("leagues.founding", () -> com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.daily(
                com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.Context.of(gameInstance.getSession(),
                        gameInstance.random(), messageManager), newDate));

        // CLUB-ARRIVALS: a club a later pack lists enters as a non-league club on its founding day (or the handover)
        step("clubs.arrivals", () -> com.rndmodgames.futtoboru.engine.season.ClubArrivals.daily(
                com.rndmodgames.futtoboru.engine.season.ClubArrivals.Context.of(gameInstance.getSession(),
                        gameInstance.random(), messageManager), newDate));

        // LD-11: a background league's detail change applies on the opening day of the season it waits for
        step("detail.pending", () -> com.rndmodgames.futtoboru.engine.foreign.DetailChanges.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance)));

        // G-05: every club's committee (expectations, confidence, letters, dismissal) before the job market's day,
        // so a dismissed secretary's post is advertised at once
        step("committee", () -> com.rndmodgames.futtoboru.engine.committee.CommitteeManager.daily(
                gameInstance.getCurrentGame(), Futtoboru.randomOf(gameInstance), gameInstance.getClubStaffManager(),
                messageManager));

        // FS-01: the presented August (the items of the pre-season month, cleared when done)
        step("preseason", () -> com.rndmodgames.futtoboru.engine.preseason.Preseason.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));

        // ECO-09: a redenomination (new franc 1960, cruzeiro novo 1967, peso ley 1970) divides the books of every club
        // in the old money, the player's and the AI's alike, and switches its money; Decimal Day's news line (1971)
        step("money.redenominate", () -> com.rndmodgames.futtoboru.engine.finances.Redenominations.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(),
                messageManager != null ? messageManager::deliverMessage : null));

        // MONEY-EVENTS: a club's dated real grant or loan reaches its balance, and a loan its yearly repayment
        step("money.events", () -> com.rndmodgames.futtoboru.engine.finances.MoneyEvents.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(),
                messageManager != null ? messageManager::deliverMessage : null));

        // Update Job Openings (v1.0)
        if (gameInstance.getJobManager() != null) {
            step("jobs.openings", gameInstance.getJobManager()::updateJobOpenings);
        }

        // G-04: a new month's money starts from nothing (the Finances screen's "this month"; it never reset)
        if (newDate.getDayOfMonth() == 1) {
            step("money.monthReset", this::resetMonthTotals);
            // ECO-15: member clubs book their socios' dues, board clubs their directors' loans and dividend
            step("money.members", () -> com.rndmodgames.futtoboru.engine.finances.MemberClubs.daily(
                    gameInstance.getCurrentGame(), newDate.toLocalDate(), getMessageManager()));
            // W-04: Living History measures the world's pressures once a month (Historical returns at once)
            step("era.pressures", () -> com.rndmodgames.futtoboru.engine.era.PressureLedger.monthly(
                    gameInstance.getCurrentGame(), newDate.toLocalDate()));
        }

        // TRF-07: loans end at the season's end (before the retained lists open); on Mondays AI clubs lend and borrow
        step("loans", () -> com.rndmodgames.futtoboru.engine.recruitment.Loans.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // G-04: engagements (retained list from 16 April, answers the next day, the 1 May rollover for every club)
        step("contracts", () -> contractManager.afterDay(newDate));

        // R-09 + R-03: trainers and secretaries for every club, the candidate pools (close-season refresh, arrivals)
        step("recruitment", () -> com.rndmodgames.futtoboru.engine.recruitment.Recruitment.afterDay(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // R-05: letters, advert replies, tips, agents, "not retained" lists reach every club's shortlist
        step("recruitment.sources", () -> com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // R-07: registrations due, answers to offers, close-season approaches, AI clubs' offers
        step("recruitment.signings", () -> com.rndmodgames.futtoboru.engine.recruitment.Signings.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // TS-02a: the August trial match: the secretary's offer, the matches due today, the AI clubs' own
        step("recruitment.trialmatch", () -> com.rndmodgames.futtoboru.engine.recruitment.TrialMatches.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // OPP-WATCH: men sent to watch the next opponent come back with what they saw; AI clubs may send one
        step("matchday.watch", () -> com.rndmodgames.futtoboru.engine.matchday.OppositionWatch.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // GP-03a: chief scouts' orders file their reports; AI clubs may order their scout to watch the next opponent
        step("matchday.scout", () -> com.rndmodgames.futtoboru.engine.matchday.ScoutOrders.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // G-09: every club's training day (week plan or week away, condition, training injuries, AI weeks away)
        // RF-02: training takes its context from the session (no static lookups inside engine/training)
        step("training", () -> com.rndmodgames.futtoboru.engine.training.Training.daily(trainingContext(), newDate));
        // CLUB-RENAME-LIVE: a dated rename falling today takes effect (first of the month), news or a letter
        step("clubs.renames", () -> com.rndmodgames.futtoboru.engine.club.ClubRenames.daily(
                gameInstance.getCurrentGame(), gameInstance.getSession().database() != null
                        ? gameInstance.getSession().database().getGameData() : null,
                newDate, messageManager::deliverMessage));
        // TRN-01/02: trainers given notice, applicants arriving, men engaged; an AI club may change its trainer
        step("trainer.hiring", () -> com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.daily(
                gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        // MOR-01a: Mondays, every man's spirits take the week gone (picked, results, wage, long injury)
        step("spirits", () -> com.rndmodgames.futtoboru.engine.morale.Spirits.weekly(gameInstance.getCurrentGame(),
                newDate));
        // MOR-04: promises of a place are settled; on Mondays the AI secretaries have a word with their lowest man
        step("words", () -> com.rndmodgames.futtoboru.engine.morale.Words.daily(gameInstance.getCurrentGame(), newDate,
                messageManager));
        step("words.ai", () -> com.rndmodgames.futtoboru.engine.morale.Words.aiWeekly(gameInstance.getCurrentGame(),
                newDate));
        // RG-8: Mondays, hype claims ("the next X") re-read, grown, faded or settled; every club's voices may raise new ones
        // RG-9: the club's own staff write when they raise "the next X" about one of its young men (same step)
        step("regen.hype", () -> {
            if (gameInstance.getCurrentGame().isCommitteeInCharge()) {
                return; // FIX-START-HOLIDAY (D31): no talk of young men before the desk day (a minute of a 1965 start)
            }
            com.rndmodgames.futtoboru.engine.regen.Hype.weekly(gameInstance.getCurrentGame(), newDate,
                    gameInstance.random());
            com.rndmodgames.futtoboru.engine.regen.HypeLetters.weekly(gameInstance.getCurrentGame(), newDate,
                    messageManager);
        });
        // RG-15: on 1 May the regions and the AI clubs note their boys of 14-16 (era-gated by youth/intake.json)
        if (com.rndmodgames.futtoboru.engine.regen.YouthIntake.intakeDay(newDate.toLocalDate())) {
            step("regen.boys", () -> com.rndmodgames.futtoboru.engine.regen.YouthIntake.daily(
                    gameInstance.getCurrentGame(), newDate, gameInstance.random()));
        }
        // COM-01: on the 8th the AI secretaries may put a motion to their committee
        step("motions.ai", () -> com.rndmodgames.futtoboru.engine.committee.Motions.aiMonthly(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance)));
        // DEPTH-PRESS: on the 15th every committee tables its own motion (support / oppose / amend); lapses voted
        step("motions.tabled", () -> com.rndmodgames.futtoboru.engine.committee.TabledMotions.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // PRESS-01: Mondays, press relations drift to nothing; on the first Monday the AI secretaries make their statement
        step("press.ai", () -> com.rndmodgames.futtoboru.engine.messages.PressRelations.aiWeekly(
                gameInstance.getCurrentGame(),
                com.rndmodgames.futtoboru.engine.messages.PressRules.currentPress(), newDate,
                com.rndmodgames.futtoboru.engine.messages.PressRules.current()));
        // DEPTH-PRESS: the day after a defeat the club's paper writes; unanswered letters lapse to "no comment"
        step("press.letters", () -> com.rndmodgames.futtoboru.engine.messages.PressLetters.daily(
                gameInstance.getCurrentGame(),
                com.rndmodgames.futtoboru.engine.messages.PressRules.currentPress(), newDate,
                com.rndmodgames.futtoboru.engine.messages.PressRules.current(), messageManager));
        // GP-09a: the chairman's ask of his manager (the player's by letter, an AI club's answered by its manager's trait)
        step("board.asks", () -> com.rndmodgames.futtoboru.engine.club.BoardAsks.daily(
                gameInstance.getCurrentGame(), com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(),
                newDate, messageManager));
        // SUCC-05 (D83): the player's man's family: the year's marriage letter (his choice), a child born on the 1st
        step("family", () -> com.rndmodgames.futtoboru.engine.career.FamilyLife.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));
        // GRD-01a: a ground work whose date has come is built; the secretary gets a letter
        step("ground-works", () -> com.rndmodgames.futtoboru.engine.grounds.GroundWorks.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));
        // GP-09c: AI clubs whose gates fill the ground start the chairman's extension works
        step("ground-extension", () -> com.rndmodgames.futtoboru.engine.grounds.GroundExtension.aiWeekly(
                gameInstance.getCurrentGame(), com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(),
                newDate, messageManager));
        // GRD-03a: leases come up for renewal in June; searches end; unanswered notices are paid
        step("ground-lease", () -> com.rndmodgames.futtoboru.engine.grounds.GroundLeases.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // WEAR-01: every ground's turf mends a day (strongly in the close season; the groundsmen speed it)
        step("turf", () -> com.rndmodgames.futtoboru.engine.grounds.Turf.daily(gameInstance.getCurrentGame(), newDate));
        // GRD-02: a watch on the gate is paid on the 1st; AI clubs change or watch their gatemen on the 8th
        step("gatemen", () -> com.rndmodgames.futtoboru.engine.grounds.GateLeakage.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance)));
        // DIS-01: Wednesdays, a man may have offended; suspensions end; unanswered letters lapse (AI clubs answer at once)
        step("discipline", () -> com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // VH-5a: Mondays, every man's drink habit drifts; a pledge runs out or is broken (a letter for the player's club)
        step("drink.habits", () -> com.rndmodgames.futtoboru.engine.discipline.DrinkHabits.weekly(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // VH-3a: Mondays, every man's constitution drifts (age, illness, drink, a light training week)
        step("constitution", () -> {
            com.rndmodgames.futtoboru.engine.injuries.Constitution.weekly(gameInstance.getCurrentGame(), newDate);
            // VH-4b: Mondays, the doctor's week for every club with men abed ill (booked tagged, AI clubs the same)
            com.rndmodgames.futtoboru.engine.vices.VicesForm.weekly(gameInstance.getCurrentGame(), newDate);
        });
        // VH-6a: Tuesdays an observer may bring a rumour of a man's drinking; watches end; unanswered rumours lapse (AI clubs answer at once)
        step("drink.rumours", () -> com.rndmodgames.futtoboru.engine.discipline.DrinkRumours.daily(
                gameInstance.getCurrentGame(), newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // DIS-02: the FA commission sits on its day and hands down the suspension by letter; bans end
        step("fa-commission", () -> com.rndmodgames.futtoboru.engine.discipline.FaCommissions.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));

        // MOR-02: Mondays, a man long low in spirits asks for his release or says he will go home; men come back
        step("unrest", () -> com.rndmodgames.futtoboru.engine.morale.UnrestRequests.daily(gameInstance.getCurrentGame(),
                newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // TRF-17: the weeks after the maximum wage is abolished (Jan 1961), men ask for new terms (AI clubs by their means)
        step("wage.rush", () -> com.rndmodgames.futtoboru.engine.contracts.WageRush.daily(gameInstance.getCurrentGame(),
                newDate, Futtoboru.randomOf(gameInstance), messageManager));
        // DEL-01a: Mondays, unhappy supporters petition the committee (AI clubs answer at once); old petitions lapse
        step("supporters.petitions", () -> com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.daily(
                gameInstance.getCurrentGame(), newDate, messageManager));
        // PAR-RESCUE: a player's club in debt over its means gets the AI's two tools as a letter (once a month)
        step("debt.rescue", () -> com.rndmodgames.futtoboru.engine.finances.DebtRescue.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // POL-DARKGATE: a stopped match's gate the secretary left unanswered: the committee's choice is taken
        step("darkgate.lapse", () -> com.rndmodgames.futtoboru.engine.finances.DarkGates.daily(
                gameInstance.getCurrentGame(), newDate));

        /**
         * STEP 5: Deliver scheduled messages AFTER advancing date
         * This catches messages scheduled for the new date (same day events)
         */
        Log.info(Log.ENGINE_GAME, "STEP 5: Delivering scheduled messages for new date: " + newDate);
        step("messages.deliver", () -> messageManager.deliverScheduledMessages(newDate));
        // F-09: Mondays of the season, the newspaper of the week gone (after the day's authority news arrived)
        step("messages.paper", () -> messageManager.deliverWeeklyPaper(newDate));
        // CUP65-05: two competitive matches within two days: a line in the inbox
        step("messages.fixtureClash", () -> com.rndmodgames.futtoboru.engine.messages.FixtureClash.daily(
                gameInstance.getCurrentGame(), messageManager, newDate));
        // BUG-01: the recruitment letters of the day get their "needs a reply" mark
        step("messages.replyMarks", () -> com.rndmodgames.futtoboru.engine.messages.ReplyMarks.markRecruitmentLetters(
                gameInstance.getCurrentGame()));
        // DELEG-01: the player's standing delegation policies answer the matching letters of the day (design §6.3)
        step("inbox.delegation", () -> com.rndmodgames.futtoboru.engine.inbox.InboxDelegate.applyStandingPolicies(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), messageManager));
        // DEL-01d: delegated answers whose outcome is now plain join their delegate's record (trust drift)
        step("inbox.trust", () -> com.rndmodgames.futtoboru.engine.inbox.DelegateTrust.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate()));
        // CAREER-04a: the secretary learns by doing: answered letters, outcomes now plain, matches; Mondays they grow
        step("secretary.craft", () -> com.rndmodgames.futtoboru.engine.career.CraftLearning.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), messageManager));
        // NP-03: the week's informational letters past the cap fold into one digest; a quiet week gets one line
        step("inbox.budget", () -> com.rndmodgames.futtoboru.engine.messages.InboxBudget.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate()));

        int finalScheduledCount = (gameInstance.getCurrentGame().getScheduledMessages() != null) ? 
            gameInstance.getCurrentGame().getScheduledMessages().size() : 0;
        int finalAllMessagesCount = (gameInstance.getCurrentGame().getAllMessages() != null) ? 
            gameInstance.getCurrentGame().getAllMessages().size() : 0;
        Log.info(Log.ENGINE_GAME, "Final scheduled messages: " + finalScheduledCount);
        Log.info(Log.ENGINE_GAME, "Final total messages in inbox: " + finalAllMessagesCount);
        
        // CRITICAL: Check for mandatory messages AFTER delivering messages for new date
        // Scripts may have created scheduled messages that were just delivered
        // We need to check again to ensure we don't proceed if a mandatory message was just delivered
        // Note: This check happens at the end, so if blocking is needed, it will happen on the NEXT continueGame() call
        // But we still check here to be safe
        if (hasMandatoryUnreadDrawMessages()) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Found mandatory unread draw message after STEP 5 - will block on next continueGame() call");
        }
        
        /**
         * Update Player Attributes (v1.0 - Testing)
         * TODO: Replace with proper training system in Phase 3
         */
        step("attributes.daily", this::updatePlayerAttributesDaily);
        
        /**
         * Create Weekly Attribute Snapshots (v1.0)
         * Creates snapshots every 7 days for attribute change tracking
         */
        step("attributes.snapshots", this::createWeeklyAttributeSnapshots);
        
        /**
         * Calculate and Deduct Weekly Expenses (v1.0)
         * Calculates expenses every 7 days and deducts from club balance
         */
        step("expenses.weekly", this::calculateAndDeductWeeklyExpenses);
        
        /**
         * Current Club
         * 
         * NOTE: player might not have a CURRENT_CLUB
         *       
         *       - simulate all clubs, not only player controlled
         *
         * P2-13: the game lists each club once (NewGameClubs for a new game, SaveGame.removeDuplicateClubs on
         * load), so this and every other per-club step runs once per club a day.
         */
        // D31 / G-12a: the AI clubs fix their friendlies (Mondays of the playing season), before the clashes check
        step("friendlies.ai", () -> new com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger(gameInstance)
                .arrangeAiFriendlies());
        // XI2-FR (D31): the AI clubs arrange second-eleven friendlies (Mondays), by the rules of the player's screen
        step("reserves.friendlies.ai", () -> com.rndmodgames.futtoboru.engine.team.ReserveFriendlies.arrangeAi(
                gameInstance.getCurrentGame(), newDate.toLocalDate(), Futtoboru.randomOf(gameInstance)));
        // TOUR-01 (D31): close-season tours abroad: the AI clubs take their invitations, parties sail, play and come home
        step("tours", () -> com.rndmodgames.futtoboru.engine.travel.Tours.daily(gameInstance.getCurrentGame(),
                com.rndmodgames.futtoboru.engine.travel.TravelRules.of(gameInstance.getSession().database() != null
                        ? gameInstance.getSession().database().getGameData() : null),
                newDate.toLocalDate(), Futtoboru.randomOf(gameInstance), m -> {
                    if (gameInstance.getCurrentGame().getCurrentClub() != null) {
                        messageManager.deliverMessage(m);
                    }
                }));
        // GATE-02: the AI clubs review their admission (Mondays), through the same GatePrice step the player uses
        step("gate.ai", () -> com.rndmodgames.futtoboru.engine.finances.AiGatePrices.weekly(gameInstance.getCurrentGame()));
        // PRICE-AI: when the player hands the gate to his committee, it prices his coming home matches for his chosen
        // goal before the day's selling (opt-in only; AI clubs keep their own GATE-02 pricing)
        step("gate.committee", () -> com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate.daily(
                gameInstance.getCurrentGame(), newDate.toLocalDate()));

        step("clubs.matches", () -> {
            for (Club currentClub : gameInstance.getCurrentGame().getAllClubs()) {
                scheduler.checkClubProposedMatches(currentClub); // proposed friendlies
                scheduler.checkClubSheduledMatches(currentClub); // scheduled matches
            }
        });

        /**
         * Update UI
         * NOTE: this will be null on Unit Tests
         */
        if (mainMenuManager != null) {
            step("ui.refresh", mainMenuManager::updateDynamicComponents);
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "UI updated after continueGame()");
        } else {
            Log.warn(Log.ENGINE_GAME, "FuttoboruGameEngine", "WARNING: mainMenuManager is null, UI not updated");
        }

        // U-06 / D18: autosave on the 1st of a month and on a season rollover day (never blocks; errors logged).
        // FIX-SAVE-RACE (D31): the day's last step, after the screens' refresh: the save worker reads the game from
        // here on, so nothing of the day may change it after this (the next press waits, SaveJob.awaitIdle)
        step("autosave", () -> autosave.afterDay(gameInstance.getCurrentGame(),
                authorityManager != null ? authorityManager.getSeasonRollovers() : 0));
        
        postDayEnd(day);
        Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "continueGame() completed. New date: " + gameInstance.getCurrentGame().getGameDate());
    }

    /**
     * PT1-13: told the cost of each step of a day (tests and tools); null in the game, so nothing is measured.
     * ORD-01: the step names, in order, are the contract in {@code src/test/resources/day_order.txt} (DayOrderTest).
     */
    private java.util.function.ObjLongConsumer<String> stepClock;

    /** CT-01: where the day loop posts what a Continue is doing; {@link ContinueProgress#NONE} unless the screen sets one. */
    private ContinueProgress progress = ContinueProgress.NONE;

    public void setProgress(ContinueProgress progress) {
        this.progress = progress == null ? ContinueProgress.NONE : progress;
    }

    public ContinueProgress progress() {
        return progress;
    }

    /** PT1-13: {@code clock} gets each step's name and its cost in nanoseconds; null to stop measuring. */
    public void setStepClock(java.util.function.ObjLongConsumer<String> clock) {
        this.stepClock = clock;
    }

    private void step(String name, Runnable work) {
        if (stepClock == null) {
            work.run();
            return;
        }
        long start = System.nanoTime();
        try {
            work.run();
        } finally {
            stepClock.accept(name, System.nanoTime() - start);
        }
    }

    /** RF-02: what training needs (game, database, root random source, letters), built from the session. */
    public com.rndmodgames.futtoboru.engine.training.TrainingContext trainingContext() {
        return com.rndmodgames.futtoboru.engine.training.TrainingContext.of(gameInstance.getSession(),
                gameInstance.random(), messageManager);
    }

    public CompetitionScheduler getCompetitionScheduler() {
        return competitionScheduler;
    }

    public void setCompetitionScheduler(CompetitionScheduler competitionScheduler) {
        this.competitionScheduler = competitionScheduler;
    }
    
    /**
     * Update player attributes daily (v1.0 - Testing)
     * TODO: Replace with proper training system in Phase 3
     */
    private void updatePlayerAttributesDaily() {
        if (gameInstance == null || gameInstance.getCurrentGame() == null) {
            return;
        }
        
        if (gameInstance.getCurrentGame().isCommitteeInCharge()) {
            return; // FIX-START-HOLIDAY (D31): before the desk day the men keep their start ratings (no daily drift)
        }
        Log.debug(Log.ENGINE_GAME, "FuttoboruGameEngine", "Updating player attributes daily...");
        
        int playersUpdated = 0;
        LocalDateTime currentDate = gameInstance.getCurrentGame().getGameDate();
        com.rndmodgames.futtoboru.engine.training.TrainingRules trainingRules = trainingContext().rules();
        for (Club club : gameInstance.getCurrentGame().getAllClubs()) {
            // TR-3a: the club's training ground today (frost cancels ball work and softens runs)
            com.rndmodgames.futtoboru.engine.training.Fatigue.Ground ground =
                    com.rndmodgames.futtoboru.engine.training.Fatigue.groundOn(gameInstance.random(), club,
                            currentDate.toLocalDate());
            for (Player player : club.getPlayers()) {
                if (player != null && player.getPerson() != null) {
                    // G-09: the day's session shifts part of the random drift toward what was trained
                    com.rndmodgames.futtoboru.engine.training.TrainingDrift drift =
                            com.rndmodgames.futtoboru.engine.training.Training.driftFor(
                                    gameInstance.getCurrentGame(), club, player, currentDate.toLocalDate(),
                                    trainingRules, ground);
                    int trained = attributeGenerator.applyDailyAttributeChanges(player, currentDate,
                            gameInstance.random().fork("training:" + player.getId() + ":" + currentDate.toLocalDate()),
                            drift);
                    com.rndmodgames.futtoboru.engine.training.Training.noteDrift(club, trained);
                    playersUpdated++;
                }
            }
        }
        
        Log.debug(Log.ENGINE_GAME, "FuttoboruGameEngine", "Updated attributes for " + playersUpdated + " players");
    }
    
    /**
     * Create weekly attribute snapshots for all players (v1.0)
     * Snapshots are created every 7 days to track attribute changes over time
     */
    private void createWeeklyAttributeSnapshots() {
        if (gameInstance == null || gameInstance.getCurrentGame() == null) {
            return;
        }
        
        LocalDateTime currentDate = gameInstance.getCurrentGame().getGameDate();
        
        // Check if we need to create snapshots (every 7 days)
        // Get the last snapshot date
        LocalDateTime lastSnapshotDate = getLastSnapshotDate();
        
        if (lastSnapshotDate != null) {
            long daysSinceLastSnapshot = java.time.temporal.ChronoUnit.DAYS.between(lastSnapshotDate, currentDate);
            if (daysSinceLastSnapshot < AttributeTrackingConstants.SNAPSHOT_INTERVAL_DAYS) {
                // Not time for a new snapshot yet
                return;
            }
        }
        
        // Create snapshots for all players
        int snapshotsCreated = 0;
        for (Club club : gameInstance.getCurrentGame().getAllClubs()) {
            for (Player player : club.getPlayers()) {
                if (player != null && player.getPerson() != null && player.getPerson().getId() != null) {
                    PlayerAttributeSnapshot snapshot = PlayerAttributeSnapshot.fromPlayer(
                        player, 
                        currentDate, 
                        "WEEKLY"
                    );
                    if (snapshot != null) {
                        gameInstance.getCurrentGame().getPlayerAttributeSnapshots().add(snapshot);
                        snapshotsCreated++;
                    }
                }
            }
        }
        
        // Cleanup old snapshots (keep only last 365 days)
        cleanupOldSnapshots(currentDate);
        
        if (snapshotsCreated > 0) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Created " + snapshotsCreated + " weekly attribute snapshots");
        }
    }
    
    /**
     * FIX-ARG-MONEY: the week's expense log line. The week and the balance are ledger figures, already in the club's
     * book money ({@link com.rndmodgames.futtoboru.engine.finances.BookMoney}), so they are written with
     * {@code BookMoney.text}; {@link Money#format(BigDecimal)} reads engine pounds and turned an m$n figure into m$n a
     * second time (River Plate's m$n 777,800 week read m$n 353 million, its m$n 12.9 million balance 5.9 billion).
     */
    static String expensesLine(Club club, BigDecimal week) {
        return "Deducted weekly expenses: "
                + com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, week) + " from " + club.getName()
                + " (New balance: " + com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club,
                        club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO) + ")";
    }

    /**
     * Calculate and deduct weekly expenses for all clubs (v1.0)
     * Expenses are calculated every 7 days and deducted from club balance
     */
    private void calculateAndDeductWeeklyExpenses() {
        if (gameInstance == null || gameInstance.getCurrentGame() == null || expenseCalculator == null) {
            return;
        }
        
        LocalDateTime currentDate = gameInstance.getCurrentGame().getGameDate();
        
        // Check if we need to calculate expenses (every 7 days)
        // Get the last expense date
        LocalDateTime lastExpenseDate = getLastExpenseDate();
        
        if (lastExpenseDate != null) {
            long daysSinceLastExpense = java.time.temporal.ChronoUnit.DAYS.between(lastExpenseDate, currentDate);
            if (daysSinceLastExpense < 7) {
                // Not time for weekly expenses yet
                return;
            }
        }
        
        // Calculate and deduct expenses for all clubs
        int expensesCalculated = 0;
        for (Club club : gameInstance.getCurrentGame().getAllClubs()) {
            if (club == null) {
                continue;
            }
            
            // Calculate weekly expenses
            ClubExpenses expenses = expenseCalculator.calculateWeeklyExpenses(club, currentDate);
            if (expenses == null) {
                continue;
            }
            
            // G-12: plan the season's budget, charge the overdraft's interest
            if (budgetManager != null) {
                budgetManager.beforeBooking(club, expenses, currentDate);
            }

            // Add to expense history
            club.addExpense(expenses);
            
            // G-12a: the week's subscriptions come in with the week's books (income, not an expense)
            BigDecimal subscriptions = expenses.getSubscriptions();
            if (subscriptions.signum() > 0) {
                BigDecimal balanceBefore = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
                club.setClubBalance(balanceBefore.add(subscriptions));
                club.setSeasonIncome(club.getSeasonIncome().add(subscriptions));
                club.setMonthIncome(club.getMonthIncome().add(subscriptions));
            }

            // Deduct from club balance
            BigDecimal totalExpenses = expenses.getTotalExpenses();
            if (totalExpenses.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal currentBalance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
                club.setClubBalance(currentBalance.subtract(totalExpenses));
                
                // Update period expenditure tracking
                club.setSeasonExpenditure(club.getSeasonExpenditure().add(totalExpenses));
                club.setMonthExpenditure(club.getMonthExpenditure().add(totalExpenses));
                
                Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", expensesLine(club, totalExpenses));
                expensesCalculated++;
            }
            if (budgetManager != null) {
                budgetManager.afterBooking(club, expenses, currentDate);
            }
            // SCOT-PLAY-2: the men paid expenses feel the club's policy
            com.rndmodgames.futtoboru.engine.era.AmateurExpenses.afterBooking(gameInstance.getCurrentGame(), club,
                    expenses.getMenExpenses());
            // BUG-09: one snapshot a week for every club
            com.rndmodgames.futtoboru.engine.finances.FinancialSnapshots.weekly(club, expenses, currentDate);
        }
        
        if (expensesCalculated > 0) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Calculated and deducted weekly expenses for " + expensesCalculated + " clubs");
        }
    }
    
    public com.rndmodgames.futtoboru.engine.finances.BudgetManager getBudgetManager() {
        return budgetManager;
    }

    /** G-04: the month's income and expenditure of every club start again on the 1st */
    private void resetMonthTotals() {
        for (Club club : gameInstance.getCurrentGame().getAllClubs()) {
            if (club != null) {
                club.setMonthIncome(BigDecimal.ZERO);
                club.setMonthExpenditure(BigDecimal.ZERO);
            }
        }
    }

    /**
     * Get the date of the most recent expense calculation
     */
    private LocalDateTime getLastExpenseDate() {
        if (gameInstance == null || gameInstance.getCurrentGame() == null) {
            return null;
        }
        
        LocalDateTime lastDate = null;
        for (Club club : gameInstance.getCurrentGame().getAllClubs()) {
            if (club == null || club.getExpensesHistory() == null) {
                continue;
            }
            
            for (ClubExpenses expense : club.getExpensesHistory()) {
                // R-05: a one-off cost (an advert, an agent's fee) does not move the weekly books' clock
                if (expense != null && expense.getPeriodStart() != null
                        && !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF.equals(expense.getPeriodType())) {
                    if (lastDate == null || expense.getPeriodStart().isAfter(lastDate)) {
                        lastDate = expense.getPeriodStart();
                    }
                }
            }
        }
        
        return lastDate;
    }
    
    /**
     * Get the date of the most recent snapshot
     */
    private LocalDateTime getLastSnapshotDate() {
        if (gameInstance == null || gameInstance.getCurrentGame() == null) {
            return null;
        }
        
        java.util.List<PlayerAttributeSnapshot> snapshots = gameInstance.getCurrentGame().getPlayerAttributeSnapshots();
        if (snapshots == null || snapshots.isEmpty()) {
            return null;
        }
        
        int size = snapshots.size();
        PlayerAttributeSnapshot first = snapshots.get(0);
        PlayerAttributeSnapshot last = snapshots.get(size - 1);
        if (snapshots == snapshotScanList && size == snapshotScanSize && first == snapshotScanFirst
                && last == snapshotScanLast) {
            return snapshotScanMax; // DAY-PERF: the list is as it was at the last scan (six days in seven)
        }
        LocalDateTime lastDate = null;
        for (PlayerAttributeSnapshot snapshot : snapshots) {
            if (snapshot != null && snapshot.getSnapshotDate() != null) {
                if (lastDate == null || snapshot.getSnapshotDate().isAfter(lastDate)) {
                    lastDate = snapshot.getSnapshotDate();
                }
            }
        }
        snapshotScanList = snapshots;
        snapshotScanSize = size;
        snapshotScanFirst = first;
        snapshotScanLast = last;
        snapshotScanMax = lastDate;
        return lastDate;
    }

    /**
     * DAY-PERF: the last {@link #getLastSnapshotDate} scan (every man of every club, one a week, kept a year): its list,
     * size, first and last snapshot and the answer. Snapshots are only added (weekly) or pruned, both of which change
     * the size, so the same list with the same size and ends gives the same latest date without a scan.
     */
    private java.util.List<PlayerAttributeSnapshot> snapshotScanList;
    private int snapshotScanSize = -1;
    private PlayerAttributeSnapshot snapshotScanFirst;
    private PlayerAttributeSnapshot snapshotScanLast;
    private LocalDateTime snapshotScanMax;
    
    /**
     * Remove snapshots older than MAX_SNAPSHOT_AGE_DAYS
     */
    private void cleanupOldSnapshots(LocalDateTime currentDate) {
        if (gameInstance == null || gameInstance.getCurrentGame() == null) {
            return;
        }
        
        java.util.List<PlayerAttributeSnapshot> snapshots = gameInstance.getCurrentGame().getPlayerAttributeSnapshots();
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }
        
        LocalDateTime cutoffDate = currentDate.minusDays(AttributeTrackingConstants.MAX_SNAPSHOT_AGE_DAYS);
        int removed = 0;
        
        java.util.Iterator<PlayerAttributeSnapshot> iterator = snapshots.iterator();
        while (iterator.hasNext()) {
            PlayerAttributeSnapshot snapshot = iterator.next();
            if (snapshot != null && snapshot.getSnapshotDate() != null) {
                if (snapshot.getSnapshotDate().isBefore(cutoffDate)) {
                    iterator.remove();
                    removed++;
                }
            }
        }
        
        if (removed > 0) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Cleaned up " + removed + " old attribute snapshots");
        }
    }
    
    /**
     * Check if there are mandatory unread draw messages that should block match simulation
     * 
     * CRITICAL: Checks BOTH delivered messages (getAllMessages) AND scheduled messages (scheduledMessages)
     * This ensures that if a draw message is scheduled (even if not yet delivered), league matches
     * are blocked from being simulated. The draw MUST be completed before ANY league matches can be played.
     * 
     * @return true if there are mandatory unread draw messages, false otherwise
     */
    private boolean hasMandatoryUnreadDrawMessages() {
        boolean blocked = MatchResultRecorder.hasMandatoryDrawBlocker(gameInstance.getCurrentGame());
        if (blocked) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Mandatory draw message pending (delivered or scheduled)");
        }
        return blocked;
    }

    /**
     * Simulate all matches scheduled for a specific date
     * 
     * v1.0: Automatically simulates all matches scheduled for the given date
     * CRITICAL: Does NOT simulate LEAGUE matches if there are mandatory unread draw messages
     * 
     * @param date The date to simulate matches for
     */
    /**
     * PT1-13: a day begun but not finished: its matches found, and on the ECS engine readied with their outcomes still
     * to compute. Made by {@link #startDay()}, finished by {@link #finishDay}.
     */
    public static final class DayAdvance {
        final LocalDateTime current;
        final MatchSimulator simulator;
        final List<Match> matchesToSimulate = new ArrayList<>();
        final List<Match> matchesToReschedule = new ArrayList<>();
        final Set<Match> simulatedToday = new HashSet<>();
        final List<MatchSimulator.Prepared> prepared = new ArrayList<>();
        /** LD-04: AI matches of a quick league on an ECS day, played on the instant result in finishDay. */
        final List<Match> quick = new ArrayList<>();
        /** PERF-2: the player's match computed as the day's first task, recorded first; null when none. */
        PlayerMatch player;
        /** CT-01: competition, home and away names of each match of the day, for the progress sink (read-only after collect). */
        final Map<Match, String[]> labels = new java.util.IdentityHashMap<>();
        /** CT-01: the sink the day posts to; set by startDayWith. */
        ContinueProgress progress = ContinueProgress.NONE;
        int messagesAtStart;
        int injuredAtStart;
        int registrationsAtStart;
        int matchesFound;
        int matchesSimulated;

        DayAdvance(LocalDateTime current, MatchSimulator simulator) {
            this.current = current;
            this.simulator = simulator;
        }

        static DayAdvance blocked(LocalDateTime current) {
            return new DayAdvance(current, null);
        }

        /** True when a mandatory draw letter stops the day: nothing was done, finishDay does nothing. */
        public boolean blocked() {
            return simulator == null;
        }

        /** True when matches wait for {@link #compute()} (the ECS engine's day); false: finishDay at once. */
        public boolean needsCompute() {
            return !prepared.isEmpty() || player != null;
        }

        /**
         * The readied matches' outcomes, in order (PERF-2: the player's match first when it shares the day). Any
         * thread (E-19a: reads only each match's fixture and its own random stream); the game state is not touched
         * until finishDay.
         */
        public List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> compute() {
            java.util.function.BiConsumer<MatchSimulator.Prepared, com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> told =
                    (p, o) -> postDone(progress, labels, p.match(), o.homeGoals(), o.awayGoals());
            return player == null ? simulator.computeAll(null, null, prepared, told)
                    : simulator.computeAll(player.simulator, player.prepared, prepared, told);
        }
    }

    private static int scoreOf(Integer goals) {
        return goals == null ? 0 : goals;
    }

    private int messageCount() {
        List<com.rndmodgames.futtoboru.data.Message> all = gameInstance.getCurrentGame().getAllMessages();
        return all == null ? 0 : all.size();
    }

    /** CT-02: registrations filed so far (a signing is one); read without creating the list. */
    private int registrationCount() {
        List<com.rndmodgames.futtoboru.data.recruitment.Registration> all = gameInstance.getCurrentGame().peekRegistrations();
        return all == null ? 0 : all.size();
    }

    /** CT-02: the day's new signings (any club, not refused) to the sink as TRANSFER entries: "Name (Club)". */
    private void postTransfers(DayAdvance day) {
        SaveGame game = gameInstance.getCurrentGame();
        List<com.rndmodgames.futtoboru.data.recruitment.Registration> all = game.peekRegistrations();
        if (all == null) {
            return;
        }
        for (int i = Math.max(0, day.registrationsAtStart); i < all.size(); i++) {
            com.rndmodgames.futtoboru.data.recruitment.Registration r = all.get(i);
            if (r == null || com.rndmodgames.futtoboru.data.recruitment.Registration.REFUSED.equals(r.getStatus())) {
                continue;
            }
            Club club = r.getClub() != null ? game.getClubById(r.getClub()) : null;
            String man = "";
            if (club != null && club.getPlayers() != null) {
                for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
                    if (p != null && p.getId() != null && p.getId().equals(r.getPlayer())) {
                        com.rndmodgames.futtoboru.data.Person who = p.getPerson();
                        man = who == null ? "" : ((who.getName() == null ? "" : who.getName()) + " "
                                + (who.getLastname() == null ? "" : who.getLastname())).trim();
                        break;
                    }
                }
            }
            day.progress.event(ContinueProgress.Kind.TRANSFER, 1,
                    club != null && club.getName() != null ? man + " (" + club.getName() + ")" : man);
        }
    }

    /** The men of the secretary's club out injured now. */
    private int injuredCount() {
        Club mine = gameInstance.getCurrentGame().getCurrentClub();
        int n = 0;
        if (mine != null && mine.getPlayers() != null) {
            for (com.rndmodgames.futtoboru.data.Player p : mine.getPlayers()) {
                if (p != null && p.getInjury() != null) {
                    n++;
                }
            }
        }
        return n;
    }

    /** CT-01: the day's notable events (letters that arrived, men of the club hurt) and the day ended, to the sink. */
    private void postDayEnd(DayAdvance day) {
        if (day.progress == ContinueProgress.NONE) {
            return;
        }
        day.progress.event(ContinueProgress.Kind.MESSAGES, messageCount() - day.messagesAtStart, "");
        day.progress.event(ContinueProgress.Kind.INJURY, injuredCount() - day.injuredAtStart, "");
        postTransfers(day);
        day.progress.dayEnded();
    }

    /** CT-01: a finished fixture to the sink; a match without a label (none planned) is not posted. */
    static void postDone(ContinueProgress progress, Map<Match, String[]> labels, Match match, int homeGoals,
            int awayGoals) {
        String[] l = labels.get(match);
        if (l != null) {
            progress.fixtureDone(l[0], l[1], l[2], homeGoals, awayGoals);
        }
    }

    /** CT-01: labels {@code match} for the sink and counts it as planned; names looked up in {@code names}. */
    private void plan(DayAdvance day, SaveGame game, Map<Long, String> names, Match match, Map<String, Integer> counts) {
        Club home = match.getHomeClubId() != null ? game.getClubById(match.getHomeClubId()) : null;
        Club away = match.getAwayClubId() != null ? game.getClubById(match.getAwayClubId()) : null;
        String comp = match.getCompetitionId() != null ? names.getOrDefault(match.getCompetitionId(), "") : "";
        day.labels.put(match, new String[] { comp, home != null && home.getName() != null ? home.getName() : "?",
                away != null && away.getName() != null ? away.getName() : "?" });
        counts.merge(comp, 1, Integer::sum);
    }

    /** CT-01: the day's fixtures, by competition, to the sink (the player's match too when it shares the day). */
    private void planDay(DayAdvance day, SaveGame game) {
        Map<Long, String> names = new HashMap<>();
        for (List<? extends com.rndmodgames.futtoboru.data.Competition> list : java.util.Arrays
                .asList(game.getAllLeagues(), game.getAllCups())) {
            if (list != null) {
                for (com.rndmodgames.futtoboru.data.Competition c : list) {
                    if (c != null && c.getId() != null && c.getName() != null) {
                        names.put(c.getId(), c.getName());
                    }
                }
            }
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (day.player != null) {
            plan(day, game, names, day.player.prepared.match(), counts);
        }
        for (Match match : day.matchesToSimulate) {
            plan(day, game, names, match, counts);
        }
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            day.progress.fixturesPlanned(e.getKey(), e.getValue());
        }
    }

    /** FIX-L4-CUPS (L4-04): the cup ties already logged as waiting for their clubs on or after their day */
    private final Set<Long> undecidedLogged = new java.util.HashSet<>();

    private void collectMatches(DayAdvance day) {
        LocalDateTime date = day.current;
        if (date == null || gameInstance == null || gameInstance.getCurrentGame() == null) {
            Log.error(Log.ENGINE_GAME, "FuttoboruGameEngine", "Cannot simulate matches: date or game instance is null");
            return;
        }

        // Note: Mandatory message check is already done in continueGame() before calling this method
        // This redundant check is removed since continueGame() already blocks before calling simulateMatchesForDate()
        
        SaveGame game = gameInstance.getCurrentGame();
        MatchSimulator simulator = day.simulator;
        Set<Match> simulatedToday = day.simulatedToday; // Prevent duplicate simulation

        LocalDate targetDate = date.toLocalDate();
        int matchesFound = 0;

        Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Simulating matches for date: " + targetDate);
        
        // First pass: Collect all matches to simulate (avoid ConcurrentModificationException)
        // Also reschedule matches with passed dates that haven't been played
        List<Match> matchesToSimulate = day.matchesToSimulate;
        java.util.Set<Long> matchIdsAdded = new java.util.HashSet<>(); // Use ID-based deduplication
        java.util.List<Match> matchesToReschedule = day.matchesToReschedule; // Matches with passed dates

        // Iterate through all clubs to find matches scheduled for this date
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            
            // Find matches scheduled for this date
            for (Match match : club.getScheduledMatches()) {
                if (match == null || match.getId() == null) {
                    continue;
                }
                
                // Skip if already added (use ID to avoid duplicates)
                if (matchIdsAdded.contains(match.getId())) {
                    continue;
                }
                
                // Skip if already simulated or already played
                if (simulatedToday.contains(match) || (match.getIsPlayed() != null && match.getIsPlayed())) {
                    continue;
                }
                
                // CRITICAL: Skip matches where teams are not yet determined (future round matches)
                // FIX-L4-CUPS (L4-04): a later round's tie sits in every entrant's list until its clubs are known; it
                // was logged here for each list each day (~3.8 million lines a season). A tie whose day has come with
                // a club still undecided is logged once
                if (match.getHomeClubId() == null || match.getAwayClubId() == null) {
                    if (match.getMatchDateTime() != null && !match.getMatchDateTime().toLocalDate().isAfter(targetDate)
                            && undecidedLogged.add(match.getId())) {
                        Log.warn(Log.ENGINE_CUP, "FuttoboruGameEngine", "Cup tie " + match.getBracketPath() + " of "
                                + match.getMatchDateTime().toLocalDate() + " waits for its clubs (home "
                                + match.getHomeClubId() + ", away " + match.getAwayClubId() + ")");
                    }
                    continue; // Match not ready to play yet
                }
                
                // Check if match is scheduled for target date OR has passed (critical for replays)
                if (match.getMatchDateTime() != null) {
                    LocalDate matchDate = match.getMatchDateTime().toLocalDate();
                    
                    // CRITICAL: Simulate matches scheduled for today OR matches that have passed
                    // This ensures replays and rescheduled matches are always picked up
                    boolean shouldSimulate = false;
                    if (matchDate.equals(targetDate)) {
                        // Match scheduled for today
                        shouldSimulate = true;
                    } else if (matchDate.isBefore(targetDate)) {
                        // Match date has passed - simulate it now (prevents matches from being lost)
                        // This is critical for replays and matches that were rescheduled
                        Log.warn(Log.ENGINE_GAME, "FuttoboruGameEngine: *** MATCH DATE PASSED *** " + 
                            (match.getBracketPath() != null ? match.getBracketPath() : "null") + 
                            " scheduled for " + matchDate + " but today is " + targetDate + 
                            " - will simulate now");
                        shouldSimulate = true;
                    }
                    
                    if (shouldSimulate) {
                        // League matches are refused while a mandatory draw is pending (MatchResultRecorder.isPlayable)
                        if (!resultRecorder().isPlayable(match)) {
                            continue;
                        }

                        // Add to list if not already there (prevent duplicates by ID)
                        if (!matchIdsAdded.contains(match.getId())) {
                            matchesToSimulate.add(match);
                            matchIdsAdded.add(match.getId());
                            matchesFound++;
                            
                            // Log cup matches for debugging
                            if (match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH) {
                                Log.info(Log.ENGINE_CUP, "FuttoboruGameEngine: *** FOUND CUP MATCH TO SIMULATE *** " + 
                                    (match.getBracketPath() != null ? match.getBracketPath() : "null") + 
                                    " (Round " + match.getRound() + ", ID: " + match.getId() + 
                                    ", Home: " + match.getHomeClubId() + ", Away: " + match.getAwayClubId() + 
                                    ") scheduled for " + matchDate + ", simulating on " + targetDate);
                            }
                        }
                    } else if (matchDate.isBefore(targetDate)) {
                        // Match date has passed but teams not determined - reschedule for tomorrow
                        // This handles cases where replays or future round matches weren't ready
                        if (match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH &&
                            (match.getHomeClubId() == null || match.getAwayClubId() == null)) {
                            if (!matchIdsAdded.contains(match.getId())) {
                                matchesToReschedule.add(match);
                                matchIdsAdded.add(match.getId());
                                Log.warn(Log.ENGINE_CUP, "FuttoboruGameEngine: *** RESCHEDULING CUP MATCH *** " + 
                                    (match.getBracketPath() != null ? match.getBracketPath() : "null") + 
                                    " from " + matchDate + " to " + targetDate.plusDays(1) + 
                                    " (teams not determined)");
                            }
                        }
                    }
                }
            }
        }
        
        day.matchesFound = matchesFound;
        planDay(day, game);

        // Second pass. On the ECS engine the day's matches are readied here and their outcomes computed by
        // DayAdvance.compute (in parallel, possibly off the render thread: E-19a, PT1-13, pure per match); finishDay
        // applies them one by one in the original order. A match readied alone plays as play() would.
        if (!matchesToSimulate.isEmpty() && com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS
                .equals(simulator.engine().id())) {
            for (Match match : matchesToSimulate) {
                if (game.isCommitteeInCharge() || com.rndmodgames.futtoboru.engine.foreign.QuickLeagues.playsQuick(game, match)) {
                    // LD-04: a quick league's AI match, on the instant result; FIX-START-HOLIDAY (D31): so is every
                    // match of a new career's close season before the desk day (AugustStart: the committee runs the
                    // club, nobody watches; a 1965 April of world friendlies on the ECS engine took minutes)
                    day.quick.add(match);
                    continue;
                }
                MatchSimulator.Prepared p = resultRecorder().isPlayable(match) ? simulator.prepare(match) : null;
                if (p != null) {
                    day.prepared.add(p);
                }
            }
        } else {
            for (Match match : matchesToSimulate) {
                // Simulate and record through the single result path (P2-2)
                if (resultRecorder().play(match, simulator)) {
                    simulatedToday.add(match);
                    day.matchesSimulated++;
                    postDone(day.progress, day.labels, match, scoreOf(match.getHomeGoals()), scoreOf(match.getAwayGoals()));
                    Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Simulated match " + match.getId() + " on " + targetDate);
                } else {
                    Log.error(Log.ENGINE_GAME, "FuttoboruGameEngine", "Failed to simulate match " + match.getId());
                }
            }
        }
    }

    /** PT1-13: the ECS outcomes of the day applied and recorded in order, then the reschedules and the day's summary. */
    private void finishMatches(DayAdvance day, List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> outcomes) {
        if (day.current == null || gameInstance == null || gameInstance.getCurrentGame() == null) {
            return;
        }
        LocalDate targetDate = day.current.toLocalDate();
        MatchSimulator simulator = day.simulator;
        Set<Match> simulatedToday = day.simulatedToday;
        List<Match> matchesToSimulate = day.matchesToSimulate;
        List<Match> matchesToReschedule = day.matchesToReschedule;
        int matchesFound = day.matchesFound;
        if (outcomes.size() != day.prepared.size()) {
            Log.error(Log.ENGINE_GAME, "FuttoboruGameEngine", "Day " + targetDate + ": " + outcomes.size()
                    + " outcomes for " + day.prepared.size() + " readied matches; none applied");
        } else {
            for (int i = 0; i < day.prepared.size(); i++) {
                Match match = day.prepared.get(i).match();
                simulator.apply(day.prepared.get(i), outcomes.get(i));
                resultRecorder().record(match);
                simulatedToday.add(match);
                day.matchesSimulated++;
                Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Simulated match " + match.getId() + " on " + targetDate);
            }
        }
        // LD-04: a quick league's AI matches on the instant result (scores, scorers, table; no event log), same seed
        if (!day.quick.isEmpty()) {
            MatchSimulator quick = new MatchSimulator(gameInstance, Futtoboru.randomOf(gameInstance),
                    com.rndmodgames.futtoboru.engine.simulation.MatchEngines.instantFor(gameInstance.getCurrentGame()));
            for (Match match : day.quick) {
                if (resultRecorder().play(match, quick)) {
                    simulatedToday.add(match);
                    day.matchesSimulated++;
                    postDone(day.progress, day.labels, match, scoreOf(match.getHomeGoals()), scoreOf(match.getAwayGoals()));
                } else {
                    Log.error(Log.ENGINE_GAME, "FuttoboruGameEngine", "Failed to simulate quick match " + match.getId());
                }
            }
        }
        int matchesSimulated = day.matchesSimulated;

        // Reschedulematches with passed dates that aren't ready (teams not determined)
        for (Match match : matchesToReschedule) {
            if (match != null && match.getMatchDateTime() != null) {
                // Reschedule for tomorrow (or next available date)
                java.time.LocalDateTime newDate = targetDate.plusDays(1).atStartOfDay();
                match.setMatchDateTime(newDate);
                Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Rescheduled match " + 
                    (match.getBracketPath() != null ? match.getBracketPath() : "ID: " + match.getId()) + 
                    " to " + newDate);
            }
        }
        
        Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: *** MATCH SIMULATION SUMMARY FOR " + targetDate + " ***");
        Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Found " + matchesFound + " matches, simulated " + matchesSimulated + " matches");
        if (!matchesToReschedule.isEmpty()) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine: Rescheduled " + matchesToReschedule.size() + " matches with passed dates");
        }
        
        // Log breakdown by match type
        int cupMatchesFound = 0;
        int cupMatchesSimulated = 0;
        for (Match m : matchesToSimulate) {
            if (m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH) {
                cupMatchesFound++;
                if (simulatedToday.contains(m)) {
                    cupMatchesSimulated++;
                }
            }
        }
        Log.info(Log.ENGINE_CUP, "FuttoboruGameEngine: Cup matches - Found: " + cupMatchesFound + ", Simulated: " + cupMatchesSimulated);
        
        if (matchesSimulated > 0) {
            Log.info(Log.ENGINE_GAME, "FuttoboruGameEngine", "Simulated " + matchesSimulated + " matches for " + targetDate);
        }
    }
}