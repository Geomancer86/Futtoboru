package com.rndmodgames.futtoboru.system;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.view.LabelPass;

/**
 * DESK-01d: the player's gameplay options, global (not per save, like the other settings): which kinds of letter stop
 * a "Continue to next event" run, and "Show figures" (off: words only, R-FUT-D19). Read once from the preferences in
 * {@code Futtoboru.create()}; pure logic otherwise (tests set it directly).
 */
public final class GameOptions {

    /** The kinds of letter the player can let pass during a run. Every kind stops by default. */
    public enum StopRule {
        FIXTURES, PLAYERS, CONTRACTS, CANDIDATES, INJURIES,
        /** POL-26b: Continue stops the day before a match whose team sheet is not picked (off: the committee picks) */
        SHEET;

        /** "fixtures": the preferences key suffix and the bundle key suffix ({@code settings_stop_fixtures}) */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final Set<StopRule> STOPS = EnumSet.allOf(StopRule.class);
    /**
     * CRAM-FIGURES (D46): how the game shows what it judges: words only, words and 1-5 stars (default), or the
     * figures too. The spread of the stars is the observer's ({@code PerceptionStars}); this only decides what shows.
     */
    public enum FiguresMode {
        WORDS, WORDS_STARS, FIGURES;

        /** {@code figures_mode_words}, {@code figures_mode_words_stars}, {@code figures_mode_figures} */
        public String labelKey() {
            return "figures_mode_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved mode; the default when null or unknown */
        public static FiguresMode parse(String saved) {
            if (saved != null) {
                for (FiguresMode mode : values()) {
                    if (mode.name().equalsIgnoreCase(saved.trim())) {
                        return mode;
                    }
                }
            }
            return DEFAULT_FIGURES_MODE;
        }
    }

    public static final FiguresMode DEFAULT_FIGURES_MODE = FiguresMode.WORDS_STARS;

    /**
     * CRAM-MONEY: how sums of money are written. Display only: every amount stays a decimal {@code BigDecimal}
     * inside; the period default is pounds, shillings and pence (12d = 1s, 20s = 1 pound).
     */
    public enum MoneyFormat {
        SD, DECIMAL;

        /** {@code money_format_sd}, {@code money_format_decimal} */
        public String labelKey() {
            return "money_format_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved format; the default when null or unknown */
        public static MoneyFormat parse(String saved) {
            if (saved != null) {
                for (MoneyFormat format : values()) {
                    if (format.name().equalsIgnoreCase(saved.trim())) {
                        return format;
                    }
                }
            }
            return DEFAULT_MONEY_FORMAT;
        }
    }

    public static final MoneyFormat DEFAULT_MONEY_FORMAT = MoneyFormat.SD;

    /**
     * SET-QOL: how often the game saves itself to the rotating autosave slots (the last two kept), at the start of
     * the chosen period and on a season rollover. Monthly by default; the player's named saves are never touched.
     */
    public enum AutosaveMode {
        OFF, MONTHLY, WEEKLY;

        /** {@code autosave_mode_off}, {@code autosave_mode_monthly}, {@code autosave_mode_weekly} */
        public String labelKey() {
            return "autosave_mode_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved mode; the default when null or unknown */
        public static AutosaveMode parse(String saved) {
            if (saved != null) {
                for (AutosaveMode mode : values()) {
                    if (mode.name().equalsIgnoreCase(saved.trim())) {
                        return mode;
                    }
                }
            }
            return DEFAULT_AUTOSAVE_MODE;
        }
    }

    public static final AutosaveMode DEFAULT_AUTOSAVE_MODE = AutosaveMode.MONTHLY;

    /**
     * VH-2a: the content setting "Vices": shown (the period's plain words, default) or softened (drink wording in
     * letters and notes becomes "a matter of conduct" and the drink rumour letters pause for the player's club). The
     * engine runs unchanged for every club either way; only what the player is told differs.
     */
    public enum ViceMode {
        SHOWN, SOFTENED;

        /** {@code vice_mode_shown}, {@code vice_mode_softened} */
        public String labelKey() {
            return "vice_mode_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved mode; the default when null or unknown */
        public static ViceMode parse(String saved) {
            if (saved != null) {
                for (ViceMode mode : values()) {
                    if (mode.name().equalsIgnoreCase(saved.trim())) {
                        return mode;
                    }
                }
            }
            return DEFAULT_VICE_MODE;
        }
    }

    public static final ViceMode DEFAULT_VICE_MODE = ViceMode.SHOWN;
    private static volatile ViceMode viceMode = DEFAULT_VICE_MODE;

    public static ViceMode viceMode() {
        return viceMode;
    }

    /** VH-2a: null keeps the default */
    public static void setViceMode(ViceMode mode) {
        viceMode = mode != null ? mode : DEFAULT_VICE_MODE;
    }
    private static volatile AutosaveMode autosaveMode = DEFAULT_AUTOSAVE_MODE;

    /** SET-QOL: the speeds of the watched match; the last one picked is used for the next match */
    private static final double[] WATCH_SPEEDS = { 1, 2, 4 };
    public static final double DEFAULT_WATCH_SPEED = 1;

    /** @return the speeds of the watched match (1x, 2x, 4x) */
    public static double[] watchSpeeds() {
        return WATCH_SPEEDS.clone();
    }

    /** a saved watch speed ("1", "2", "4"); 1x when null or unknown */
    public static double parseWatchSpeed(String saved) {
        if (saved == null) {
            return DEFAULT_WATCH_SPEED;
        }
        double v;
        try {
            v = Double.parseDouble(saved.trim());
        } catch (NumberFormatException e) {
            return DEFAULT_WATCH_SPEED; // a damaged value: the default
        }
        for (double speed : WATCH_SPEEDS) {
            if (speed == v) {
                return speed;
            }
        }
        return DEFAULT_WATCH_SPEED;
    }

    /** the stored form of a watch speed ("1", "2", "4"; an unknown speed is stored as 1) */
    public static String watchSpeedValue(double speed) {
        return Integer.toString((int) parseWatchSpeed(Double.toString(speed)));
    }

    public static AutosaveMode autosaveMode() {
        return autosaveMode;
    }

    public static void setAutosaveMode(AutosaveMode mode) {
        autosaveMode = mode != null ? mode : DEFAULT_AUTOSAVE_MODE;
    }
    private static volatile MoneyFormat moneyFormat = DEFAULT_MONEY_FORMAT;

    /**
     * FIN-WORDS: how pounds, shillings and pence are written (ERA_ECONOMY_MONEY 1.2): the ledger "£3 4s 6d" or the
     * short "£3/4/6" that saves room in tables. Both are period styles; display only.
     */
    public enum LsdStyle {
        LEDGER, SHORT;

        /** {@code settings_money_lsd_style_ledger}, {@code settings_money_lsd_style_short} */
        public String labelKey() {
            return "settings_money_lsd_style_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved style; the default when null or unknown */
        public static LsdStyle parse(String saved) {
            if (saved != null) {
                for (LsdStyle style : values()) {
                    if (style.name().equalsIgnoreCase(saved.trim())) {
                        return style;
                    }
                }
            }
            return DEFAULT_LSD_STYLE;
        }
    }

    public static final LsdStyle DEFAULT_LSD_STYLE = LsdStyle.LEDGER;
    private static volatile LsdStyle lsdStyle = DEFAULT_LSD_STYLE;
    /** FIN-WORDS: "Today's value" on hover over money, marked as an anachronism; off by default */
    public static final boolean DEFAULT_TODAY_VALUE = false;
    private static volatile boolean todayValue = DEFAULT_TODAY_VALUE;
    /** ARG-PLAY-4 (D71 Q3): a faint "(about £X)" under sums that matter in a non-£ career; on by default */
    public static final boolean DEFAULT_POUND_LINE = true;
    private static volatile boolean poundLine = DEFAULT_POUND_LINE;
    /** QM-01 (D82 Q-7): the quiet record marks ("estimated", "N of M men from the record" ...); on by default */
    public static final boolean DEFAULT_RECORD_MARKS = true;
    private static volatile boolean recordMarks = DEFAULT_RECORD_MARKS;
    /** QOL-INBOX: other clubs' results go into one weekly "Back numbers" digest (on) or arrive one letter each (off) */
    /** CT-02: the Continue ticker's live feed (the target line and the bar always show) */
    public static final boolean DEFAULT_CONTINUE_FEED = true;
    private static volatile boolean continueFeed = DEFAULT_CONTINUE_FEED;

    public static final boolean DEFAULT_RESULTS_DIGEST = true;
    private static volatile boolean resultsDigest = DEFAULT_RESULTS_DIGEST;
    private static FiguresMode figuresMode = DEFAULT_FIGURES_MODE;
    /** MD-02c: what the match feed prints (key / extended / full); extended by default */
    public static final MatchEventLevel DEFAULT_FEED_LEVEL = MatchEventLevel.EXTENDED;
    private static MatchEventLevel feedLevel = DEFAULT_FEED_LEVEL;

    /** MD-02b: which name labels the watched match shows; the ball carrier by default */
    private static LabelPass.Mode labelMode = LabelPass.Mode.BALL;

    /**
     * MD-01e: how the player follows his match at kick-off: the result only (straight to the report), minute by
     * minute (the ticker), or watched on the new engine (only with "New (beta)" in Settings).
     */
    public enum FollowMode {
        RESULT, TICKER, WATCH;

        /** the bundle key of its button and Settings choice ({@code follow_result}...) */
        public String labelKey() {
            return "follow_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved mode ("RESULT", "TICKER", "WATCH"); the default when null or unknown */
        public static FollowMode parse(String saved) {
            if (saved != null) {
                for (FollowMode mode : values()) {
                    if (mode.name().equalsIgnoreCase(saved.trim())) {
                        return mode;
                    }
                }
            }
            return DEFAULT_FOLLOW_MODE;
        }
    }

    /** MD-01e: minute by minute, what Play match did before the choice */
    public static final FollowMode DEFAULT_FOLLOW_MODE = FollowMode.TICKER;
    private static FollowMode followMode = DEFAULT_FOLLOW_MODE;

    /** MD-01i: what the minute ticker prints: the key events only, or every voice (the default). */
    public enum TickerMode {
        KEY, ALL;

        /** {@code ticker_mode_key}, {@code ticker_mode_all} */
        public String labelKey() {
            return "ticker_mode_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved mode; the default when null or unknown */
        public static TickerMode parse(String saved) {
            if (saved != null) {
                for (TickerMode mode : values()) {
                    if (mode.name().equalsIgnoreCase(saved.trim())) {
                        return mode;
                    }
                }
            }
            return DEFAULT_TICKER_MODE;
        }
    }

    /** MD-01i: how fast the minute ticker runs; normal is the whole match in {@code MinuteTicker.SECONDS}. */
    public enum TickerSpeed {
        /** placeholder (D30) factors: half, once and twice the normal pace */
        SLOW(0.5f), NORMAL(1f), FAST(2f);

        /** match time per real second, against normal */
        public final float factor;

        TickerSpeed(float factor) {
            this.factor = factor;
        }

        /** {@code ticker_speed_slow}... */
        public String labelKey() {
            return "ticker_speed_" + name().toLowerCase(Locale.ROOT);
        }

        /** a saved speed; the default when null or unknown */
        public static TickerSpeed parse(String saved) {
            if (saved != null) {
                for (TickerSpeed speed : values()) {
                    if (speed.name().equalsIgnoreCase(saved.trim())) {
                        return speed;
                    }
                }
            }
            return DEFAULT_TICKER_SPEED;
        }
    }

    public static final TickerMode DEFAULT_TICKER_MODE = TickerMode.ALL;
    public static final TickerSpeed DEFAULT_TICKER_SPEED = TickerSpeed.NORMAL;
    private static TickerMode tickerMode = DEFAULT_TICKER_MODE;
    private static TickerSpeed tickerSpeed = DEFAULT_TICKER_SPEED;

    private GameOptions() {
    }

    public static TickerMode tickerMode() {
        return tickerMode;
    }

    /** MD-01i: null keeps the default */
    public static void setTickerMode(TickerMode mode) {
        tickerMode = mode == null ? DEFAULT_TICKER_MODE : mode;
    }

    public static TickerSpeed tickerSpeed() {
        return tickerSpeed;
    }

    /** MD-01i: null keeps the default */
    public static void setTickerSpeed(TickerSpeed speed) {
        tickerSpeed = speed == null ? DEFAULT_TICKER_SPEED : speed;
    }

    /** MD-01e: the last way the player chose to follow a match */
    public static FollowMode followMode() {
        return followMode;
    }

    /** SUB-INSTANT-STOP: "Ask me at 60' and 75'" (default off): the followed instant result stops for a substitution */
    private static volatile boolean askAtStops;

    public static boolean askAtStops() {
        return askAtStops;
    }

    public static void setAskAtStops(boolean ask) {
        askAtStops = ask;
    }

    /** MD-01e: null keeps the default */
    public static void setFollowMode(FollowMode mode) {
        followMode = mode == null ? DEFAULT_FOLLOW_MODE : mode;
    }

    /**
     * MD-01e: the way a one-press play follows the match: the remembered one, minute by minute when it is Watch and
     * the match cannot be watched (the instant engine is selected).
     */
    public static FollowMode followModeFor(FollowMode remembered, boolean watchable) {
        FollowMode mode = remembered == null ? DEFAULT_FOLLOW_MODE : remembered;
        return mode == FollowMode.WATCH && !watchable ? FollowMode.TICKER : mode;
    }

    /** MD-01e: the hub's choices, the one a press of Play uses first, then the others in their order */
    public static java.util.List<FollowMode> followChoices(FollowMode remembered, boolean watchable) {
        FollowMode first = followModeFor(remembered, watchable);
        java.util.List<FollowMode> out = new java.util.ArrayList<>();
        out.add(first);
        for (FollowMode mode : FollowMode.values()) {
            if (mode != first) {
                out.add(mode);
            }
        }
        return out;
    }

    public static LabelPass.Mode labelMode() {
        return labelMode;
    }

    /** MD-02b: null keeps the default */
    public static void setLabelMode(LabelPass.Mode mode) {
        labelMode = mode == null ? LabelPass.Mode.BALL : mode;
    }

    public static MoneyFormat moneyFormat() {
        return moneyFormat;
    }

    /** null keeps the default */
    public static void setMoneyFormat(MoneyFormat format) {
        moneyFormat = format == null ? DEFAULT_MONEY_FORMAT : format;
    }

    public static LsdStyle lsdStyle() {
        return lsdStyle;
    }

    /** FIN-WORDS: null keeps the default */
    public static void setLsdStyle(LsdStyle style) {
        lsdStyle = style == null ? DEFAULT_LSD_STYLE : style;
    }

    /** FIN-WORDS: true when money shows its present-day value on hover */
    public static boolean todayValue() {
        return todayValue;
    }

    public static void setTodayValue(boolean on) {
        todayValue = on;
    }

    /** ARG-PLAY-4: true when sums in a non-£ career show "(about £X)" at the era rate */
    public static boolean poundLine() {
        return poundLine;
    }

    /** QM-01: true when the quiet record marks show */
    public static boolean recordMarks() {
        return recordMarks;
    }

    public static void setRecordMarks(boolean on) {
        recordMarks = on;
    }

    public static void setPoundLine(boolean on) {
        poundLine = on;
    }

    /** QOL-INBOX: true when other clubs' results are filed into the weekly digest instead of one letter each */
    public static boolean continueFeed() {
        return continueFeed;
    }

    public static void setContinueFeed(boolean on) {
        continueFeed = on;
    }

    public static boolean resultsDigest() {
        return resultsDigest;
    }

    public static void setResultsDigest(boolean on) {
        resultsDigest = on;
    }

    public static FiguresMode figuresMode() {
        return figuresMode;
    }

    /** null keeps the default */
    public static void setFiguresMode(FiguresMode mode) {
        figuresMode = mode == null ? DEFAULT_FIGURES_MODE : mode;
    }

    /** true in the figures mode: the number shows beside the word */
    public static boolean showFigures() {
        return figuresMode == FiguresMode.FIGURES;
    }

    /** true only in words-and-stars: words-only and figures (word + number) show no stars */
    public static boolean showStars() {
        return figuresMode == FiguresMode.WORDS_STARS;
    }

    /** the old on/off: on is the figures mode, off the default (words and stars) */
    public static void setShowFigures(boolean show) {
        figuresMode = show ? FiguresMode.FIGURES : DEFAULT_FIGURES_MODE;
    }

    public static MatchEventLevel feedLevel() {
        return feedLevel;
    }

    /** MD-02c: null keeps the default */
    public static void setFeedLevel(MatchEventLevel level) {
        feedLevel = level == null ? DEFAULT_FEED_LEVEL : level;
    }

    /** MD-02c: a saved feed level ("KEY", "EXTENDED", "FULL"), the default when null or unknown */
    public static MatchEventLevel parseFeedLevel(String saved) {
        if (saved != null) {
            for (MatchEventLevel level : MatchEventLevel.values()) {
                if (level.name().equalsIgnoreCase(saved.trim())) {
                    return level;
                }
            }
        }
        return DEFAULT_FEED_LEVEL;
    }

    public static boolean stopsFor(StopRule rule) {
        return STOPS.contains(rule);
    }

    public static void setStop(StopRule rule, boolean stop) {
        if (stop) {
            STOPS.add(rule);
        } else {
            STOPS.remove(rule);
        }
    }

    /**
     * The kind of {@code m} for the stop rules, null when no rule covers it (a mandatory letter, a job offer, the
     * committee: those always stop).
     */
    public static StopRule kindOf(Message m) {
        if (m == null || Boolean.TRUE.equals(m.getIsMandatory())) {
            return null;
        }
        String type = m.getMessageType() != null ? m.getMessageType() : "";
        if (type.startsWith("FRIENDLY_") || "FIXTURE_RELEASE".equals(type) || "LEAGUE_FIXTURES_RELEASED".equals(type)
                || "CUP_REPLAY".equals(type)) {
            return StopRule.FIXTURES;
        }
        if (Poaching.MSG_APPROACH.equals(type) || Poaching.MSG_OUTCOME.equals(type) || Signings.MSG_OFFER.equals(type)
                || Signings.MSG_VOTE.equals(type) || Registrations.MSG_REGISTERED.equals(type)
                || Registrations.MSG_COUNCIL.equals(type) || TeamSheets.MSG_SWAP.equals(type)
                || TeamSheets.MSG_COMMITTEE_NIGHT.equals(type)
                || com.rndmodgames.futtoboru.engine.internationals.CallUps.MSG_CALL_UP.equals(type)
                || com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps.MSG.equals(type)) {
            return StopRule.PLAYERS;
        }
        if (ContractManager.MESSAGE_RETAINED_LIST.equals(type) || ContractManager.MESSAGE_REPLIES.equals(type)
                || type.startsWith("CONTRACT")) {
            return StopRule.CONTRACTS;
        }
        if (CandidateSources.MSG_LETTER.equals(type) || CandidateSources.MSG_ADVERT.equals(type)
                || CandidateSources.MSG_TIP.equals(type) || CandidateSources.MSG_AGENT.equals(type)
                || CandidateSources.MSG_AGENT_NAMES.equals(type) || CandidateSources.MSG_RELEASED.equals(type)) {
            return StopRule.CANDIDATES;
        }
        if (InjuryManager.MSG_INJURY.equals(type) || InjuryManager.MSG_FIT_AGAIN.equals(type)
                || Training.MSG_TRAINING_INJURY.equals(type)
                || com.rndmodgames.futtoboru.engine.injuries.Influenza.MSG_ARRIVED.equals(type)
                || com.rndmodgames.futtoboru.engine.injuries.Influenza.MSG_CASES.equals(type)) {
            return StopRule.INJURIES;
        }
        return null;
    }

    /** True when a new {@code m} stops a run: no rule covers it, or its rule is on. */
    public static boolean stops(Message m) {
        StopRule kind = kindOf(m);
        return kind == null || stopsFor(kind);
    }

    /** reads the saved options (defaults when none: every rule stops, words only) */
    public static void load(PreferencesManager preferences) {
        if (preferences == null) {
            return;
        }
        figuresMode = preferences.getFiguresMode();
        moneyFormat = preferences.getMoneyFormat();
        lsdStyle = preferences.getLsdStyle();
        todayValue = preferences.getTodayValue();
        poundLine = preferences.getPoundLine();
        recordMarks = preferences.getRecordMarks();
        resultsDigest = preferences.getResultsDigest();
        continueFeed = preferences.getContinueFeed();
        feedLevel = preferences.getFeedLevel();
        labelMode = preferences.getLabelMode();
        followMode = preferences.getFollowMode();
        askAtStops = preferences.getAskAtStops();
        tickerMode = preferences.getTickerMode();
        tickerSpeed = preferences.getTickerSpeed();
        autosaveMode = preferences.getAutosaveMode();
        viceMode = preferences.getViceMode();
        for (StopRule rule : StopRule.values()) {
            setStop(rule, preferences.getStopRule(rule.id()));
        }
    }

    /** tests */
    public static void reset() {
        figuresMode = DEFAULT_FIGURES_MODE;
        moneyFormat = DEFAULT_MONEY_FORMAT;
        lsdStyle = DEFAULT_LSD_STYLE;
        todayValue = DEFAULT_TODAY_VALUE;
        poundLine = DEFAULT_POUND_LINE;
        resultsDigest = DEFAULT_RESULTS_DIGEST;
        continueFeed = DEFAULT_CONTINUE_FEED;
        feedLevel = DEFAULT_FEED_LEVEL;
        labelMode = LabelPass.Mode.BALL;
        followMode = DEFAULT_FOLLOW_MODE;
        askAtStops = false;
        tickerMode = DEFAULT_TICKER_MODE;
        tickerSpeed = DEFAULT_TICKER_SPEED;
        autosaveMode = DEFAULT_AUTOSAVE_MODE;
        viceMode = DEFAULT_VICE_MODE;
        STOPS.addAll(EnumSet.allOf(StopRule.class));
    }
}
