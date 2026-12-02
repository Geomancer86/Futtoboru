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
        FIXTURES, PLAYERS, CONTRACTS, CANDIDATES, INJURIES;

        /** "fixtures": the preferences key suffix and the bundle key suffix ({@code settings_stop_fixtures}) */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final Set<StopRule> STOPS = EnumSet.allOf(StopRule.class);
    private static boolean showFigures;
    /** MD-02c: what the match feed prints (key / extended / full); extended by default */
    public static final MatchEventLevel DEFAULT_FEED_LEVEL = MatchEventLevel.EXTENDED;
    private static MatchEventLevel feedLevel = DEFAULT_FEED_LEVEL;

    /** MD-02b: which name labels the watched match shows; the ball carrier by default */
    private static LabelPass.Mode labelMode = LabelPass.Mode.BALL;

    private GameOptions() {
    }

    public static LabelPass.Mode labelMode() {
        return labelMode;
    }

    /** MD-02b: null keeps the default */
    public static void setLabelMode(LabelPass.Mode mode) {
        labelMode = mode == null ? LabelPass.Mode.BALL : mode;
    }

    public static boolean showFigures() {
        return showFigures;
    }

    public static void setShowFigures(boolean show) {
        showFigures = show;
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
                || TeamSheets.MSG_COMMITTEE_NIGHT.equals(type)) {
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
                || Training.MSG_TRAINING_INJURY.equals(type)) {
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
        showFigures = preferences.getShowFigures();
        feedLevel = preferences.getFeedLevel();
        labelMode = preferences.getLabelMode();
        for (StopRule rule : StopRule.values()) {
            setStop(rule, preferences.getStopRule(rule.id()));
        }
    }

    /** tests */
    public static void reset() {
        showFigures = false;
        feedLevel = DEFAULT_FEED_LEVEL;
        labelMode = LabelPass.Mode.BALL;
        STOPS.addAll(EnumSet.allOf(StopRule.class));
    }
}
