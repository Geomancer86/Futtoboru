package com.rndmodgames.futtoboru.tables.match.result;

import java.time.format.DateTimeFormatter;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.officials.OfficialsText;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.match.watch.MatchStatsTable;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.preview.OfficialsCard;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.ui.GroundArt;
import com.rndmodgames.futtoboru.ui.Scoreboard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Match Result Screen Table v1
 *
 *  - Shown right after the player's match is played (the top bar), or for any played match picked in Match History,
 *    a cup's schedule or a league's latest results (G-03: AI matches too)
 *
 *  - Displays match details: teams, score, date, attendance, venue; the goals with their minutes in order with the
 *    half-time line, and the match report (headline and paragraph, {@link MatchReport})
 *
 * @author Geomancer86
 */
public class MatchResultScreenTable extends VisTable {

    //
    Futtoboru game;

    /** The match to show; null = the current club's latest played match (the one just played). */
    private Match selectedMatch;

    //
    public MatchResultScreenTable(Game parent) {

        //
        super(true);

        this.game = (Futtoboru) parent;
    }

    /** G-03: show this played match (null: the current club's latest). */
    public void setSelectedMatch(Match match) {
        this.selectedMatch = match;
        this.olderEngineNote = false;
        this.tickerFlow.select();
        this.tickerSounds = null;
    }

    // ------------------------------------------------------------------ CMP-01: the minute ticker

    /** When a build shows the ticker (PT1-11: it survives the re-parent into the content scroll pane). */
    private final TickerFlow tickerFlow = new TickerFlow();
    /** MD-01f: the scoreboard strip over the ticker */
    private Scoreboard tickerBoard;
    private VisTable tickerLines;
    private int tickerLinesShown;
    /** MD-01g: the reporter's and the crowd's lines of the match on the ticker */
    private List<MatchVoices.Line> tickerVoices = List.of();
    private Color[] tickerChips;
    /** MD-01g: the newest lines the ticker keeps on screen (older ones roll off the top) */
    static final int TICKER_LINES = 12;

    /** SND-11: the sounds of the running ticker (null: none; "Result only" plays nothing, D77 Q5 A) */
    private TickerSounds tickerSounds;
    /** SND-11: the season start year of the ticker's match (the manifest's era entries) */
    private int tickerSoundYear;
    /** SND-11: the shipped sound manifest, read once */
    private static com.rndmodgames.futtoboru.audio.AudioManifest soundManifest;

    private static synchronized com.rndmodgames.futtoboru.audio.AudioManifest soundManifest() {
        if (soundManifest == null) {
            soundManifest = com.rndmodgames.futtoboru.audio.AudioManifest.loadShipped();
        }
        return soundManifest;
    }

    /** SND-11: plays the ticker's cues through the game's mixer */
    private void playTickerSounds(List<String> cues) {
        if (!cues.isEmpty()) {
            TickerSounds.play(cues, com.rndmodgames.futtoboru.audio.GameAudio.mixer(), soundManifest(),
                    tickerSoundYear);
        }
    }

    /** SND-11: the season start year of a match (August to July; 1888 when the date is unknown) */
    static int seasonYear(Match match) {
        if (match == null || match.getMatchDateTime() == null) {
            return 1888;
        }
        java.time.LocalDateTime d = match.getMatchDateTime();
        return com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.yearOf(d, java.time.Month.JULY);
    }

    /** SND-11: the sounds since the last frame; the full-time whistle ends them */
    private void pollTickerSounds() {
        if (tickerSounds != null) {
            List<String> cues = tickerSounds.poll();
            playTickerSounds(cues);
            if (cues.contains(com.rndmodgames.futtoboru.audio.AudioCues.WHISTLE_FULL)) {
                tickerSounds = null;
            }
        }
    }

    /** CMP-01: the next build (the match just played) starts with the minute ticker. */
    public void playTickerNext() {
        tickerFlow.playNext();
    }

    /** @return true while the ticker runs (tests and the top bar) */
    public boolean tickerRunning() {
        return tickerFlow.running();
    }

    /** CMP-01: one press: the final score and the report (MATCH-02: a match at the interval keeps its standing order). */
    public void skipTicker() {
        TickerSounds sounds = tickerSounds;
        if (tickerFlow.skip()) {
            if (sounds != null) {
                playTickerSounds(sounds.skip()); // SND-11: straight to the full-time whistle
            }
            tickerSounds = null;
            com.rndmodgames.futtoboru.engine.FuttoboruGameEngine engine = game.getGameEngine();
            if (engine != null) {
                engine.settleInterval();
            }
            updateDynamicComponents();
        }
    }

    // ------------------------------------------------------------------ MATCH-02: the interval panel

    /** Name of the interval panel, and prefix of its word buttons' names (the {@code IntervalWord} name follows). */
    /** POL-11: the tie line under the result of a cup match (tests) */
    public static final String TIE_LINE_NAME = "result-tie-line";
    public static final String INTERVAL_PANEL_NAME = "interval-panel";
    public static final String INTERVAL_WORD_NAME = "interval-word-";
    /** MATCH-03: prefix of the hurt man's call buttons' names (the {@code HurtCall} name follows). */
    public static final String HURT_CALL_NAME = "hurt-call-";

    /** MATCH-03: the man hurt in the first half the panel asks about, null when none; and the call chosen for him */
    private com.rndmodgames.futtoboru.data.MatchInjury hurtMan;
    private com.rndmodgames.futtoboru.data.HurtCall hurtCall;
    private VisTable hurtButtons;
    /** SUB-04: true when the rules allow the substitute for the hurt man the panel asks about */
    private boolean substituteOffered;
    /** FIX-SUBORDER: the hurt man's surname, for the tactical row's "why" line */
    private String hurtName = "?";

    private VisTable intervalPanel;
    private boolean intervalShown;
    /** MATCH-02: the match the ticker tells */
    private Match tickerMatch;

    /** @return true while the ticker stands at the change of ends waiting for the word (tests) */
    public boolean atInterval() {
        MinuteTicker ticker = tickerFlow.ticker();
        return ticker != null && ticker.held();
    }

    /**
     * MATCH-02: the secretary's word at the interval: the second half is played on it and recorded, and the ticker
     * goes on from the change of ends with the new second half.
     */
    public void chooseIntervalWord(IntervalWord word) {
        MinuteTicker ticker = tickerFlow.ticker();
        FuttoboruGameEngine engine = game.getGameEngine();
        if (ticker == null || !ticker.held() || engine == null) {
            return;
        }
        tickerFlow.resume(ticker.elapsed());
        // MATCH-03: the call on the hurt man goes with the word (none asked: the trainer's advice)
        java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls = hurtMan != null && hurtCall != null
                ? java.util.Map.of(hurtMan.getPersonId(), hurtCall) : java.util.Map.of();
        // SUB-07: the tactical substitution goes with the word (none chosen: the trainer's plan)
        // TAC66-13b: the instruction steps ordered for the second half go with it (STEP orders of the instant result)
        engine.giveIntervalOrders(word, calls, tacticalBlocked() ? null : tacticalOrder,
                stepsPanel != null ? stepsPanel.codes() : java.util.List.of()); // records the match; the menu may rebuild this screen
        if (tickerFlow.pending()) {
            updateDynamicComponents();
        }
    }

    // ------------------------------------------------------------------ SUB-07: the tactical substitute (ANY)

    /** SUB-07: names of the "who goes off" and "who comes on" choices of the interval panel. */
    public static final String TACTICAL_OFF_NAME = "tactical-sub-off";
    public static final String TACTICAL_ON_NAME = "tactical-sub-on";

    /** SUB-07: the player's tactical choice at the change of ends ({@code NONE} when the rules allow none) */
    private com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt tactical =
            com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt.NONE;
    /** SUB-07: the order given (null: the trainer's plan; {@code Order.KEEP}: no change) */
    private com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order tacticalOrder;
    /** FIX-SUBORDER: the tactical row's choices and its "why" line (null when the row is not shown) */
    private com.kotcrab.vis.ui.widget.VisSelectBox<String> tacticalOff;
    private com.kotcrab.vis.ui.widget.VisSelectBox<String> tacticalOn;
    private VisTable tacticalWhy;
    /** FIX-SUBORDER: name of the tactical row's "why" line (the single substitute goes on for the hurt man) */
    public static final String TACTICAL_WHY_NAME = "tactical-sub-why";

    /**
     * FIX-SUBORDER: true while the substitute is sent on for the hurt man and that uses the last one allowed: no
     * tactical change can be made this half, the secretary's or the trainer's.
     */
    public boolean tacticalBlocked() {
        return tactical.open() && tactical.left() <= 1 && hurtMan != null && substituteOffered
                && hurtCall == com.rndmodgames.futtoboru.data.HurtCall.SUBSTITUTE;
    }

    /** FIX-SUBORDER: the tactical row as the hurt man's call leaves it: disabled with its "why" line, or open. */
    private void refreshTacticalBlock() {
        if (tacticalOff == null || tacticalWhy == null) {
            return;
        }
        boolean blocked = tacticalBlocked();
        if (blocked) {
            tacticalOrder = null;
            tacticalOff.setSelectedIndex(0); // the trainer's way, which has nobody left either
        }
        tacticalOff.setDisabled(blocked);
        if (tacticalOn != null) {
            tacticalOn.setDisabled(blocked);
        }
        tacticalWhy.clear();
        if (blocked) {
            VisLabel why = CompetitionUi.dim(LanguageModLoader.format("interval_sub_used_line", hurtName));
            why.setWrap(true);
            why.setName(TACTICAL_WHY_NAME);
            tacticalWhy.add(why).width(tacticalWrap).left();
        }
    }

    private float tacticalWrap;

    /** SUB-07: the tactical choice the panel offers (tests). */
    public com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt tactical() {
        return tactical;
    }

    /** SUB-07: the tactical substitution chosen, null for the trainer's plan. */
    public com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order tacticalOrder() {
        return tacticalOrder;
    }

    /**
     * SUB-07: chooses the tactical substitution (null: the trainer's plan); it acts when the word is given. Refused
     * unless the rules of the day allow any substitution and both men are where the order says.
     */
    public void chooseTacticalSub(com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order order) {
        if (!tactical.open() || order != null && tacticalBlocked()) {
            return; // FIX-SUBORDER: the one substitute goes on for the hurt man
        }
        if (order != null && !order.keep()
                && (!tactical.field().contains(order.offId()) || !tactical.bench().contains(order.onId()))) {
            return;
        }
        tacticalOrder = order;
    }

    /**
     * SUB-07: the tactical row of the interval panel where the rules of the day allow a substitute for any reason:
     * who may come on, the trainer's plan in words (the "why"), and the choice: the trainer's way, keep the eleven, or
     * a man taken off now (and, with more than one man left on the bench, who comes on).
     */
    private void fillTacticalRow(Match match, float wrap, int lead) {
        FuttoboruGameEngine engine = game.getGameEngine();
        tactical = engine != null ? engine.intervalTactical(lead)
                : com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt.NONE;
        tacticalOrder = null;
        tacticalOff = null;
        tacticalOn = null;
        tacticalWhy = null;
        if (!tactical.open()) {
            return;
        }
        Club mine = game.getSession().getGame().getClubById(
                engine.intervalHome() ? match.getHomeClubId() : match.getAwayClubId());
        java.util.Map<Long, Player> squad = com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(mine);
        List<String> benchNames = new ArrayList<>();
        for (Long id : tactical.bench()) {
            benchNames.add(surnameOf(squad.get(id)));
        }
        VisLabel line = new WrapLabel(LanguageModLoader.format("interval_sub_tactical_line",
                String.join(", ", benchNames)));
        line.setWrap(true);
        intervalPanel.add(line).width(wrap).left().padTop(UiTheme.space("xs")).row();
        com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Advice advice = tactical.advice();
        String adviceText = advice.offId() == null || advice.plan() == null
                ? LanguageModLoader.getValue("sub_advice_none")
                : LanguageModLoader.format(switch (advice.plan()) {
                    case FORWARD -> "sub_advice_forward";
                    case DEFENDER -> "sub_advice_defender";
                    case TIRED -> "sub_advice_tired";
                }, surnameOf(squad.get(advice.onId())), surnameOf(squad.get(advice.offId())));
        VisLabel trainer = new WrapLabel(LanguageModLoader.format("interval_voice",
                LanguageModLoader.getValue(MatchVoices.Voice.TRAINER.labelKey), adviceText));
        trainer.setWrap(true);
        intervalPanel.add(trainer).width(wrap).left().padTop(UiTheme.space("xxs")).row();

        List<Long> offIds = new ArrayList<>();
        offIds.add(null); // the trainer's way
        offIds.add(-1L); // keep the eleven
        com.badlogic.gdx.utils.Array<String> offItems = new com.badlogic.gdx.utils.Array<>();
        offItems.add(LanguageModLoader.getValue("sub_choice_trainer"));
        offItems.add(LanguageModLoader.getValue("sub_choice_keep"));
        for (Long id : tactical.field()) {
            offIds.add(id);
            offItems.add(LanguageModLoader.format("sub_choice_off", surnameOf(squad.get(id))));
        }
        com.kotcrab.vis.ui.widget.VisSelectBox<String> off = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
        off.setName(TACTICAL_OFF_NAME);
        off.setItems(offItems);
        com.kotcrab.vis.ui.widget.VisSelectBox<String> on = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
        on.setName(TACTICAL_ON_NAME);
        com.badlogic.gdx.utils.Array<String> onItems = new com.badlogic.gdx.utils.Array<>();
        for (String n : benchNames) {
            onItems.add(LanguageModLoader.format("sub_choice_on", n));
        }
        on.setItems(onItems);
        Runnable apply = () -> {
            Long offId = offIds.get(Math.max(0, off.getSelectedIndex()));
            Long onId = tactical.bench().get(Math.max(0, on.getSelectedIndex()));
            chooseTacticalSub(offId == null ? null
                    : offId == -1L ? com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order.KEEP
                            : new com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order(offId, onId));
        };
        com.badlogic.gdx.scenes.scene2d.utils.ChangeListener listener =
                new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                        apply.run();
                    }
                };
        off.addListener(listener);
        on.addListener(listener);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(off, "tip_sub_tactical");
        VisTable row = new VisTable(true);
        row.add(off).pad(UiTheme.space("xxs"));
        if (tactical.bench().size() > 1) {
            row.add(on).pad(UiTheme.space("xxs")); // with one man on the bench the line names him
        }
        intervalPanel.add(row).center().padTop(UiTheme.space("xxs")).row();
        // FIX-SUBORDER: with the one substitute sent on for the hurt man the row is disabled and says why
        tacticalOff = off;
        tacticalOn = on;
        tacticalWrap = wrap;
        tacticalWhy = new VisTable();
        intervalPanel.add(tacticalWhy).width(wrap).left().row();
        refreshTacticalBlock();
    }

    private static String surnameOf(Player p) {
        return p != null && MatchVoices.surname(p) != null ? MatchVoices.surname(p) : "?";
    }

    // ------------------------------------------------------------------ SUB-INSTANT-STOP: the pause at 60' and 75'

    /** names of the stop row's choices, buttons and "why" line (tests) */
    public static final String STOP_OFF_NAME = "stop-sub-off";
    public static final String STOP_ON_NAME = "stop-sub-on";
    public static final String STOP_CARRY_NAME = "stop-sub-carry";
    public static final String STOP_KEEP_NAME = "stop-sub-keep";
    public static final String STOP_MAKE_NAME = "stop-sub-make";
    public static final String STOP_WHY_NAME = "stop-sub-why";

    /** the men the stop row offers (null when no stop is shown) */
    private com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt stopChoice;
    private com.kotcrab.vis.ui.widget.VisSelectBox<String> stopOff;
    private com.kotcrab.vis.ui.widget.VisSelectBox<String> stopOn;
    private VisTable stopWhy;
    private float stopWrap;

    /** the choice the stop row offers (tests); null when the match is not stopped at 60' or 75' */
    public com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt stopChoice() {
        return stopChoice;
    }

    /**
     * SUB-INSTANT-STOP: the secretary's answer at the stop: an order (a man off, a bench man on), {@code Order.KEEP}
     * (no change from here) or null (the trainer's way). The referee's refusal shows as a line under the row and the
     * clock stays; otherwise the match goes on.
     *
     * @return true when the match went on
     */
    public boolean chooseStopOrder(com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order order) {
        MinuteTicker ticker = tickerFlow.ticker();
        FuttoboruGameEngine engine = game.getGameEngine();
        if (ticker == null || !ticker.held() || engine == null || engine.stopMinute() < 60) {
            return false;
        }
        if (order != null && !order.keep() && (stopChoice == null || !stopChoice.field().contains(order.offId())
                || !stopChoice.bench().contains(order.onId()))) {
            showStopWhy("stop_sub_refused_line", "?");
            return false;
        }
        tickerFlow.resume(ticker.elapsed());
        if (!engine.giveStopOrder(order)) {
            tickerFlow.unresume();
            showStopWhy("stop_sub_refused_line", order != null && order.onId() != null ? "" : "?");
            return false;
        }
        if (tickerFlow.pending()) {
            updateDynamicComponents();
        }
        return true;
    }

    private void showStopWhy(String key, String name) {
        if (stopWhy == null) {
            return;
        }
        stopWhy.clear();
        VisLabel why = CompetitionUi.dim(LanguageModLoader.getValue(key));
        why.setWrap(true);
        why.setName(STOP_WHY_NAME);
        stopWhy.add(why).width(stopWrap).left();
    }

    /**
     * SUB-INSTANT-STOP: the pause row at 60' or 75' (only when the secretary asked to be consulted and the rules of
     * the day let any man be changed): the score, the trainer's change still planned, who goes off and on, and three
     * ways on: carry on (the trainer's way), keep the eleven, make this change.
     */
    private void fillStopPanel(Match match, MinuteTicker ticker) {
        FuttoboruGameEngine engine = game.getGameEngine();
        stopChoice = engine.stopTactical();
        intervalPanel.clear();
        intervalPanel.setBackground(CompetitionUi.card());
        intervalPanel.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(LanguageModLoader.format("stop_sub_title", engine.stopMinute()));
        title.setColor(UiTheme.color("text.heading"));
        intervalPanel.add(title).left().row();
        Club homeClub = game.getSession().getGame().getClubById(match.getHomeClubId());
        Club awayClub = game.getSession().getGame().getClubById(match.getAwayClubId());
        intervalPanel.add(new WrapLabel(LanguageModLoader.format("interval_score", homeClub.getName(),
                ticker.homeScore(), ticker.awayScore(), awayClub.getName()))).left().row();
        float wrap = cardInner() - 2 * UiTheme.space("sm");
        stopWrap = wrap;
        Club mine = game.getSession().getGame().getClubById(
                engine.intervalHome() ? match.getHomeClubId() : match.getAwayClubId());
        java.util.Map<Long, Player> squad = com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(mine);
        com.rndmodgames.futtoboru.data.Substitution planned = engine.stopPlanned();
        String trainerText = planned == null
                ? LanguageModLoader.getValue("stop_sub_trainer_none")
                : LanguageModLoader.format("stop_sub_trainer_plan", surnameOf(squad.get(planned.getOnId())),
                        surnameOf(squad.get(planned.getOffId())), planned.getMinute());
        VisLabel trainer = new WrapLabel(LanguageModLoader.format("interval_voice",
                LanguageModLoader.getValue(MatchVoices.Voice.TRAINER.labelKey), trainerText));
        trainer.setWrap(true);
        intervalPanel.add(trainer).width(wrap).left().padTop(UiTheme.space("xxs")).row();

        com.badlogic.gdx.utils.Array<String> offItems = new com.badlogic.gdx.utils.Array<>();
        for (Long id : stopChoice.field()) {
            offItems.add(LanguageModLoader.format("sub_choice_off", surnameOf(squad.get(id))));
        }
        com.badlogic.gdx.utils.Array<String> onItems = new com.badlogic.gdx.utils.Array<>();
        for (Long id : stopChoice.bench()) {
            onItems.add(LanguageModLoader.format("sub_choice_on", surnameOf(squad.get(id))));
        }
        stopOff = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
        stopOff.setName(STOP_OFF_NAME);
        stopOff.setItems(offItems);
        stopOn = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
        stopOn.setName(STOP_ON_NAME);
        stopOn.setItems(onItems);
        VisTable choice = new VisTable(true);
        choice.add(stopOff).pad(UiTheme.space("xxs"));
        if (stopChoice.bench().size() > 1) {
            choice.add(stopOn).pad(UiTheme.space("xxs"));
        }
        intervalPanel.add(choice).center().padTop(UiTheme.space("xxs")).row();

        VisTextButton carry = new VisTextButton(LanguageModLoader.getValue("stop_sub_carry"),
                UiTheme.style("button.primary"));
        carry.setName(STOP_CARRY_NAME);
        VisTextButton keep = new VisTextButton(LanguageModLoader.getValue("sub_choice_keep"));
        keep.setName(STOP_KEEP_NAME);
        VisTextButton make = new VisTextButton(LanguageModLoader.getValue("stop_sub_make"));
        make.setName(STOP_MAKE_NAME);
        carry.addListener(stopListener(() -> null));
        keep.addListener(stopListener(() -> com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order.KEEP));
        make.addListener(stopListener(() -> new com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order(
                stopChoice.field().get(Math.max(0, stopOff.getSelectedIndex())),
                stopChoice.bench().get(Math.max(0, stopOn.getSelectedIndex())))));
        VisTable ways = new VisTable(true);
        ways.add(carry).pad(UiTheme.space("xxs"));
        ways.add(keep).pad(UiTheme.space("xxs"));
        ways.add(make).pad(UiTheme.space("xxs"));
        intervalPanel.add(ways).center().padTop(UiTheme.space("xs")).row();
        stopWhy = new VisTable();
        intervalPanel.add(stopWhy).width(wrap).left().row();
    }

    private com.badlogic.gdx.scenes.scene2d.utils.ChangeListener stopListener(
            java.util.function.Supplier<com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order> order) {
        return new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                chooseStopOrder(order.get());
            }
        };
    }

    /** GP-04: names of the trainer's read of the hurt man and the law line (tests) */
    public static final String HURT_READ_NAME = "hurt-read";
    public static final String HURT_LAW_NAME = "hurt-law";

    /** MATCH-03: the call on the hurt man the panel shows chosen (the trainer's advice until another is pressed). */
    public com.rndmodgames.futtoboru.data.HurtCall hurtCall() {
        return hurtCall;
    }

    /** MATCH-03: chooses what becomes of the hurt man; it acts when the word is given. */
    public void chooseHurtCall(com.rndmodgames.futtoboru.data.HurtCall call) {
        if (hurtMan == null || call == null
                || call == com.rndmodgames.futtoboru.data.HurtCall.SUBSTITUTE && !substituteOffered) {
            return;
        }
        hurtCall = call;
        fillHurtButtons();
        refreshTacticalBlock(); // FIX-SUBORDER
    }

    /**
     * MATCH-03: the hurt man's question on the interval panel: who, when, the trainer's advice in words, and the three
     * calls (the advised one chosen); nothing when none of the secretary's men was hurt in the first half.
     */
    private void fillHurtRow(Match match, float wrap) {
        FuttoboruGameEngine engine = game.getGameEngine();
        List<com.rndmodgames.futtoboru.data.MatchInjury> hurt = engine != null ? engine.intervalHurt() : List.of();
        hurtMan = hurt.isEmpty() ? null : hurt.get(0);
        hurtCall = null;
        substituteOffered = false;
        hurtButtons = null;
        if (hurtMan == null) {
            return;
        }
        Club mine = game.getSession().getGame().getClubById(
                engine.intervalHome() ? match.getHomeClubId() : match.getAwayClubId());
        com.rndmodgames.futtoboru.data.Player man =
                com.rndmodgames.futtoboru.engine.simulation.IntervalWords.playerOf(mine, hurtMan.getPersonId());
        String name = man != null && MatchVoices.surname(man) != null ? MatchVoices.surname(man) : "?";
        hurtName = name;
        // SUB-04: the substitute is a call only where the rules of the day allow him for this man
        com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.AtInterval bench = engine.intervalBench();
        substituteOffered = bench.offers(hurtMan.getPersonId());
        hurtCall = com.rndmodgames.futtoboru.engine.simulation.IntervalWords.trainerCall(mine, hurtMan.getPersonId(),
                substituteOffered);
        VisLabel line = new WrapLabel(LanguageModLoader.format(
                bench.rule().allows() ? "interval_hurt_line_subs" : "interval_hurt_line", name, hurtMan.getMinute()));
        line.setWrap(true);
        intervalPanel.add(line).width(wrap).left().padTop(UiTheme.space("xs")).row();
        VisLabel advice = new WrapLabel(LanguageModLoader.format("interval_voice",
                LanguageModLoader.getValue(MatchVoices.Voice.TRAINER.labelKey),
                LanguageModLoader.format(adviceKey(hurtCall), name)));
        advice.setWrap(true);
        intervalPanel.add(advice).width(wrap).left().padTop(UiTheme.space("xxs")).row();
        // GP-04: "hurt enough?": the trainer's read of the injury in words and stars, and what the law allows
        if (man != null) {
            com.rndmodgames.futtoboru.engine.injuries.HurtRead.Read r = com.rndmodgames.futtoboru.engine.injuries
                    .HurtRead.of(com.rndmodgames.futtoboru.engine.training.Training.conditionOf(man,
                            com.rndmodgames.futtoboru.engine.training.TrainingRules.of(
                                    com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance())));
            VisLabel readLine = new WrapLabel(LanguageModLoader.format("hurt_read_line", name,
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                            LanguageModLoader.getValue(r.key()), r.stars())));
            readLine.setName(HURT_READ_NAME);
            readLine.setWrap(true);
            intervalPanel.add(readLine).width(wrap).left().padTop(UiTheme.space("xxs")).row();
        }
        String lawKey = com.rndmodgames.futtoboru.engine.injuries.HurtRead.lawKey(bench);
        if (lawKey != null) {
            VisLabel law = CompetitionUi.dim(LanguageModLoader.format(lawKey, bench.left()));
            law.setName(HURT_LAW_NAME);
            law.setWrap(true);
            intervalPanel.add(law).width(wrap).left().padTop(UiTheme.space("xxs")).row();
        }
        String whyNot = bench.whyNotKey(hurtMan.getPersonId());
        if (whyNot != null) {
            VisLabel why = CompetitionUi.dim(LanguageModLoader.getValue(whyNot));
            why.setWrap(true);
            intervalPanel.add(why).width(wrap).left().padTop(UiTheme.space("xxs")).row();
        }
        hurtButtons = new VisTable(true);
        fillHurtButtons();
        intervalPanel.add(hurtButtons).center().padTop(UiTheme.space("xxs")).row();
    }

    /** MATCH-03: the trainer's line for his advice */
    private static String adviceKey(com.rndmodgames.futtoboru.data.HurtCall call) {
        return switch (call) {
            case KEEP -> "hurt_advice_keep";
            case WING -> "hurt_advice_wing";
            case SHORT -> "hurt_advice_short";
            case SUBSTITUTE -> "hurt_advice_substitute";
        };
    }

    /** MATCH-03: the three calls, the chosen one in the primary style */
    private void fillHurtButtons() {
        if (hurtButtons == null) {
            return;
        }
        hurtButtons.clear();
        for (com.rndmodgames.futtoboru.data.HurtCall call : com.rndmodgames.futtoboru.data.HurtCall.values()) {
            if (call == com.rndmodgames.futtoboru.data.HurtCall.SUBSTITUTE && !substituteOffered) {
                continue; // SUB-04: no substitute allowed for him
            }
            VisTextButton b = call == hurtCall
                    ? new VisTextButton(LanguageModLoader.getValue(call.labelKey()), UiTheme.style("button.primary"))
                    : new VisTextButton(LanguageModLoader.getValue(call.labelKey()));
            b.setName(HURT_CALL_NAME + call.name());
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, call.tipKey());
            b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    chooseHurtCall(call);
                }
            });
            hurtButtons.add(b).pad(UiTheme.space("xxs"));
        }
    }

    /** TAC66-13b: the step section of the interval panel (null: the era's book has none to order) */
    private IntervalStepsPanel stepsPanel;

    /** TAC66-13b: the modern book's instruction steps for the second half, where the era offers them */
    private void fillStepsRow(Match match, TeamSheet sheet, float wrap) {
        stepsPanel = null;
        if (sheet == null || sheet.getTactic() == null) {
            return;
        }
        Club mine = game.getSession().getGame().getClubById(
                game.getGameEngine().intervalHome() ? match.getHomeClubId() : match.getAwayClubId());
        String country = mine == null || mine.getCountry() == null ? null : mine.getCountry().getDataId();
        int season = com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(match.getMatchDateTime());
        stepsPanel = IntervalStepsPanel.of(sheet.getTactic(), season, country,
                com.rndmodgames.futtoboru.engine.tactics.TacticEra.anachronism(game.getSession().getGame()), wrap);
        if (stepsPanel != null) {
            intervalPanel.add(stepsPanel).left().padTop(UiTheme.space("xs")).row();
        }
    }

    /** TAC66-13b: the step section of the interval panel, null when none (tests) */
    public IntervalStepsPanel stepsPanel() {
        return stepsPanel;
    }

    /** MATCH-02: a ticker for the match, holding at the change of ends when it waits there for the word */
    private MinuteTicker intervalTicker(Match match, List<MinuteTicker.Goal> goals) {
        MinuteTicker ticker = new MinuteTicker(goals);
        if (game.getGameEngine() != null && game.getGameEngine().matchAtInterval() == match) {
            int stop = game.getGameEngine().stopMinute(); // SUB-INSTANT-STOP: 60 or 75 when the secretary asked
            ticker.holdAt(stop >= 60 ? stop : MinuteTicker.HALF);
        }
        return ticker;
    }

    /** MATCH-02: the panel at the change of ends: the score, the captain and the trainer, the standing order, the words */
    private void fillIntervalPanel(Match match, MinuteTicker ticker) {
        intervalPanel.clear();
        intervalPanel.setBackground(CompetitionUi.card());
        intervalPanel.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("interval_title"));
        title.setColor(UiTheme.color("text.heading"));
        intervalPanel.add(title).left().row();
        Club homeClub = game.getSession().getGame().getClubById(match.getHomeClubId());
        Club awayClub = game.getSession().getGame().getClubById(match.getAwayClubId());
        intervalPanel.add(new WrapLabel(LanguageModLoader.format("interval_score", homeClub.getName(),
                ticker.homeScore(), ticker.awayScore(), awayClub.getName()))).left().row();
        float wrap = cardInner() - 2 * UiTheme.space("sm");
        for (MatchVoices.Line line : tickerVoices) {
            if (line.minute() == MinuteTicker.HALF && (line.voice() == MatchVoices.Voice.CAPTAIN
                    || line.voice() == MatchVoices.Voice.TRAINER)) {
                VisLabel l = new WrapLabel(LanguageModLoader.format("interval_voice",
                        LanguageModLoader.getValue(line.voice().labelKey), line.text()));
                l.setWrap(true);
                intervalPanel.add(l).width(wrap).left().padTop(UiTheme.space("xxs")).row();
            }
        }
        FuttoboruGameEngine engine = game.getGameEngine();
        boolean home = engine != null && engine.intervalHome();
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        StandingOrder order = sheet != null ? sheet.getStandingOrder() : StandingOrder.NONE;
        int mine = home ? ticker.homeScore() : ticker.awayScore();
        int theirs = home ? ticker.awayScore() : ticker.homeScore();
        IntervalWord standing = order.resolve(mine, theirs);
        String orderText;
        if (standing != null) {
            orderText = LanguageModLoader.format("interval_standing_applies",
                    LanguageModLoader.getValue(order.labelKey()), LanguageModLoader.getValue(standing.labelKey()));
        } else if (order == StandingOrder.NONE) {
            orderText = LanguageModLoader.getValue("interval_standing_none");
        } else {
            orderText = LanguageModLoader.format("interval_standing_idle", LanguageModLoader.getValue(order.labelKey()));
        }
        VisLabel orderLine = CompetitionUi.dim(orderText);
        orderLine.setWrap(true);
        intervalPanel.add(orderLine).width(wrap).left().padTop(UiTheme.space("xs")).row();
        fillHurtRow(match, wrap);
        fillTacticalRow(match, wrap, mine - theirs);
        fillStepsRow(match, sheet, wrap);
        VisTable words = new VisTable(true);
        IntervalWord suggested = standing != null ? standing : IntervalWord.SILENT;
        for (IntervalWord word : IntervalWord.values()) {
            VisTextButton b = word == suggested
                    ? new VisTextButton(LanguageModLoader.getValue(word.labelKey()), UiTheme.style("button.primary"))
                    : new VisTextButton(LanguageModLoader.getValue(word.labelKey()));
            b.setName(INTERVAL_WORD_NAME + word.name());
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, word.tipKey());
            b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    chooseIntervalWord(word);
                }
            });
            words.add(b).pad(UiTheme.space("xxs"));
        }
        intervalPanel.add(words).center().padTop(UiTheme.space("xs")).row();
        VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue(
                hurtMan != null ? "interval_hurt_note" : "interval_note"));
        note.setWrap(true);
        intervalPanel.add(note).width(wrap).left().row();
    }

    private static List<MinuteTicker.Goal> tickerGoals(MatchReport report) {
        List<MinuteTicker.Goal> out = new ArrayList<>();
        for (MatchReport.GoalLine g : report.getGoals()) {
            out.add(new MinuteTicker.Goal(g.minute(), g.home(), g.scorer()));
        }
        return out;
    }

    /** the width of the result and ticker cards */
    static float cardWidth() {
        // RES-03a: a wider card from 1600 design pixels (the report's paragraphs keep their own readable width)
        // RES-05: from 2000 design pixels the ticker's goals column opens and the card grows with it
        int lgs = com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= GOALS_COLUMN_FROM ? 16
                : com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 10 : 4;
        return CompetitionUi.PARAGRAPH_WIDTH + UiTheme.space("lg") * lgs;
    }

    /** the room inside a card (its padding off) */
    static float cardInner() {
        return cardWidth() - 2 * UiTheme.space("md");
    }

    /** MD-01f: the strip of a match, chips after the clash rule and told apart, names fitted to the card */
    private static Scoreboard scoreboard(Club homeClub, Club awayClub, Color[] chips) {
        return new Scoreboard(homeClub.getName(), chips[0], awayClub.getName(), chips[1],
                Scoreboard.nameWidthFor(cardInner()));
    }

    private static float prefWidthOf(com.badlogic.gdx.scenes.scene2d.Actor actor) {
        return actor instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout
                ? ((com.badlogic.gdx.scenes.scene2d.utils.Layout) actor).getPrefWidth() : actor.getWidth();
    }

    /** MD-01f: both chips of a match: the kit-clash rule of the pitch, then never two alike */
    static Color[] chips(Club homeClub, Club awayClub, Match match) {
        java.time.LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        Color[] kits = MatchPreviewScreenTable.kitColours(homeClub, awayClub, day);
        return Scoreboard.distinctChips(kits[0], kits[1]);
    }

    private void buildTicker(Club homeClub, Club awayClub, Match match) {
        VisTable card = new VisTable();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("md"));
        tickerChips = chips(homeClub, awayClub, match);
        tickerBoard = scoreboard(homeClub, awayClub, tickerChips);
        tickerBoard.setName("ticker-scoreboard");
        card.add(tickerBoard).center().row();
        // MD-01g: the reporter and the crowd, from what the instant result knows (no new draw)
        tickerVoices = MatchVoices.lines(MatchVoices.inputOf(game.getSession().getGame(), match,
                Futtoboru.randomOf(game)));
        // REF-01: the referee takes charge at the kick-off and settles the appeals (the report's disputed goal)
        tickerVoices = OfficialsText.merge(tickerVoices, refereeLines(match));
        tickerLines = new VisTable();
        tickerLines.setName("ticker-lines");
        tickerLinesShown = -1;
        card.add(tickerLines).growX().padTop(UiTheme.space("sm")).row();
        // MATCH-02: the interval panel, filled when the clock stops at the change of ends
        intervalPanel = new VisTable();
        intervalPanel.setName(INTERVAL_PANEL_NAME);
        intervalShown = false;
        tickerMatch = match;
        tickerHome = homeClub;
        tickerAway = awayClub;
        card.add(intervalPanel).growX().padTop(UiTheme.space("sm")).row();
        card.add(tickerControls()).center().padTop(UiTheme.space("md")).row();
        VisTextButton skip = new VisTextButton(LanguageModLoader.getValue("ticker_skip"), UiTheme.style("button.primary"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(skip, "tip_ux_ticker_skip");
        skip.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                skipTicker();
            }
        });
        card.add(skip).center().padTop(UiTheme.space("sm")).row();
        this.row().padTop(UiTheme.space("md"));
        if (com.rndmodgames.futtoboru.ui.UiScale.isWide()) {
            // RES-03a (1600+ design pixels): the ticker's card with the ground's facts and the two elevens beside it
            VisTable beside = new VisTable();
            beside.top().left();
            beside.add(detailsBlock(match, homeClub, awayClub, MatchVoices.inputOf(game.getSession().getGame(), match,
                    Futtoboru.randomOf(game)))).left().top().growX().row();
            VisTable lineups = lineupsCard(match, homeClub, awayClub);
            if (lineups != null) {
                beside.add(lineups).left().top().growX().padTop(UiTheme.space("sm")).row();
            }
            VisTable holder = new VisTable();
            holder.add(card).width(cardWidth());
            com.badlogic.gdx.scenes.scene2d.Actor row = new com.rndmodgames.futtoboru.ui.SideBySide(holder, beside,
                    UiTheme.space("lg"), 0f, false);
            if (com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= GOALS_COLUMN_FROM) {
                // RES-05 (2000+ design pixels): a third column, the goals and the half-time score as the clock reaches them
                tickerGoalsCard = new VisTable();
                tickerGoalsCard.setName("ticker-goals");
                tickerGoalsMinute = -1;
                row = new com.rndmodgames.futtoboru.ui.SideBySide(row, tickerGoalsCard, UiTheme.space("lg"), 0f, false);
            }
            this.add(row).top().left().row();
        } else {
            this.add(card).width(cardWidth()).row();
        }
        refreshTicker();
    }

    /** MD-01i: the mode switch (key events / all voices) and the speed (slow / normal / fast), both remembered */
    private VisTable tickerControls() {
        VisTable controls = new VisTable(true);
        controls.setName("ticker-controls");
        ButtonGroup<VisTextButton> modes = new ButtonGroup<>();
        for (GameOptions.TickerMode mode : GameOptions.TickerMode.values()) {
            VisTextButton b = toggle(LanguageModLoader.getValue(mode.labelKey()), "ticker-mode-" + mode.name(),
                    () -> setTickerMode(mode));
            modes.add(b);
            controls.add(b);
        }
        modes.getButtons().get(GameOptions.tickerMode().ordinal()).setChecked(true);
        controls.add().width(UiTheme.space("md"));
        ButtonGroup<VisTextButton> speeds = new ButtonGroup<>();
        for (GameOptions.TickerSpeed speed : GameOptions.TickerSpeed.values()) {
            VisTextButton b = toggle(LanguageModLoader.getValue(speed.labelKey()), "ticker-speed-" + speed.name(),
                    () -> setTickerSpeed(speed));
            speeds.add(b);
            controls.add(b);
        }
        speeds.getButtons().get(GameOptions.tickerSpeed().ordinal()).setChecked(true);
        return controls;
    }

    private static VisTextButton toggle(String text, String name, Runnable onCheck) {
        VisTextButton b = new VisTextButton(text, UiTheme.style("button.toggle"));
        b.setName(name);
        b.setProgrammaticChangeEvents(false);
        b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (b.isChecked()) {
                    onCheck.run();
                }
            }
        });
        return b;
    }

    /** MD-01i: the ticker prints this mode from now on (the lines so far reprinted); saved for the next match */
    void setTickerMode(GameOptions.TickerMode mode) {
        if (game.preferences != null) {
            game.preferences.updateTickerMode(mode);
        } else {
            GameOptions.setTickerMode(mode);
        }
        tickerLinesShown = -1;
        refreshTicker();
    }

    /** MD-01i: the ticker runs at this speed from now on; saved for the next match */
    void setTickerSpeed(GameOptions.TickerSpeed speed) {
        if (game.preferences != null) {
            game.preferences.updateTickerSpeed(speed);
        } else {
            GameOptions.setTickerSpeed(speed);
        }
    }

    /** MD-01i: the lines of the chosen mode */
    private List<MatchVoices.Line> tickerFeed() {
        return TickerFeed.filter(tickerVoices, GameOptions.tickerMode());
    }

    /** MD-01f: the strip's clock line: the half and minute, "Half time" at the interval, "Full time" at the end */
    static String clockLine(int minute, int length) {
        if (minute >= length) {
            return Scoreboard.clockText(minute, true, true);
        }
        if (minute == MinuteTicker.HALF) {
            return LanguageModLoader.getValue("ticker_half_time");
        }
        return Scoreboard.clockText(minute, minute > MinuteTicker.HALF, false);
    }

    /** MD-01g: how many of the lines the ticker has reached by {@code minute} */
    static int linesBy(List<MatchVoices.Line> lines, int minute) {
        int n = 0;
        while (n < lines.size() && lines.get(n).minute() <= minute) {
            n++;
        }
        return n;
    }

    /** RES-05: the ticker's goals column opens from this many design pixels (1440p at 1x and wider) */
    static final int GOALS_COLUMN_FROM = (int) com.rndmodgames.futtoboru.ui.CardFlow.WIDE_FROM;
    private VisTable tickerGoalsCard;
    private int tickerGoalsMinute = -1;
    private Club tickerHome;
    private Club tickerAway;

    /** RES-05: the goals so far (no spoiler: only what the clock has reached) and the half-time score once it has passed */
    private void refreshTickerGoals(MinuteTicker ticker) {
        if (tickerGoalsCard == null || tickerMatch == null || tickerGoalsMinute == ticker.minute()) {
            return;
        }
        tickerGoalsMinute = ticker.minute();
        MatchReport report = MatchReport.of(game.getSession().getGame(), tickerMatch);
        tickerGoalsCard.clear();
        tickerGoalsCard.setBackground(CompetitionUi.card());
        tickerGoalsCard.pad(UiTheme.space("md"));
        tickerGoalsCard.top().left();
        tickerGoalsCard.add(CompetitionUi.heading(LanguageModLoader.getValue("match_goals_heading"))).left()
                .padBottom(UiTheme.space("xs")).row();
        int shown = 0;
        for (MatchReport.GoalLine goal : report.getGoals()) {
            if (goal.minute() > ticker.minute()) {
                break;
            }
            String scorer = goal.scorer() != null ? goal.scorer() : LanguageModLoader.getValue("match_scorer_unknown");
            String minute = LanguageModLoader.format("match_goal_minute", goal.minute());
            String text = goal.home() ? scorer + "  " + minute : minute + "  " + scorer;
            VisTable line = new VisTable(true);
            line.add(goalCell(goal.home() ? text : "", goal.home() ? tickerHome : null, goal)).width(UiTheme.size("col.club")).right();
            line.add(new WrapLabel(goal.homeScore() + " - " + goal.awayScore())).width(UiTheme.size("col.value")).center();
            line.add(goalCell(goal.home() ? "" : text, goal.home() ? null : tickerAway, goal)).width(UiTheme.size("col.club")).left();
            tickerGoalsCard.add(line).left().padTop(UiTheme.space("xxs")).row();
            shown++;
        }
        if (shown == 0) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("match_no_goals"));
            none.setColor(UiTheme.color("text.muted"));
            tickerGoalsCard.add(none).left().row();
        }
        if (ticker.minute() >= MinuteTicker.HALF) {
            VisTable half = new VisTable();
            addHalfTime(half, report);
            tickerGoalsCard.add(half).left().padTop(UiTheme.space("xs")).row();
        }
    }

    private void refreshTicker() {
        MinuteTicker ticker = tickerFlow.ticker();
        if (ticker == null || tickerBoard == null) {
            return;
        }
        refreshTickerGoals(ticker);
        if (ticker.held() && !intervalShown && intervalPanel != null && tickerMatch != null) {
            intervalShown = true;
            if (game.getGameEngine() != null && game.getGameEngine().stopMinute() >= 60) {
                fillStopPanel(tickerMatch, ticker);
            } else {
                fillIntervalPanel(tickerMatch, ticker);
            }
        }
        int minute = ticker.minute();
        tickerBoard.set(ticker.homeScore(), ticker.awayScore(), clockLine(minute, ticker.length()));
        List<MatchVoices.Line> feed = tickerFeed();
        int reached = linesBy(feed, minute);
        if (reached == tickerLinesShown) {
            return;
        }
        tickerLines.clear();
        float minuteW = UiTheme.size("col.short");
        float chip = UiTheme.size("scoreboard.chip");
        float voiceW = UiTheme.size("col.number");
        float gap = UiTheme.space("xs");
        float textW = Math.max(minuteW, cardInner() - minuteW - chip - voiceW - 3 * gap);
        for (int i = Math.max(0, reached - TICKER_LINES); i < reached; i++) {
            MatchVoices.Line line = feed.get(i);
            VisTable row = new VisTable();
            row.setName(line.voice() == MatchVoices.Voice.INTERVAL ? "ticker-ends" : "voice-line");
            row.add(CompetitionUi.dim(LanguageModLoader.format("ticker_minute", line.minute()))).width(minuteW)
                    .left().top();
            if (line.side() == MatchVoices.Side.NONE || tickerChips == null) {
                row.add().size(chip).padLeft(gap);
            } else {
                row.add(swatch(tickerChips[line.side() == MatchVoices.Side.HOME ? 0 : 1])).size(chip).padLeft(gap)
                        .top();
            }
            VisLabel voice = CompetitionUi.dim(LanguageModLoader.getValue(line.voice().labelKey));
            voice.setEllipsis(true);
            row.add(voice).width(voiceW).padLeft(gap).left().top();
            VisLabel text = new WrapLabel(line.text());
            text.setWrap(true);
            if ((line.voice() == MatchVoices.Voice.REPORTER && line.side() != MatchVoices.Side.NONE)
                    || line.voice() == MatchVoices.Voice.INTERVAL) {
                text.setColor(UiTheme.color("text.heading")); // a goal and the change of ends stand out
            }
            row.add(text).width(textW).padLeft(gap).left().top();
            tickerLines.add(row).left().padTop(UiTheme.space("xxs")).row();
        }
        tickerLinesShown = reached;
    }

    /** MD-01g: the lines on the ticker now (tests) */
    List<MatchVoices.Line> tickerLinesNow() {
        MinuteTicker ticker = tickerFlow.ticker();
        if (ticker == null) {
            return List.of();
        }
        List<MatchVoices.Line> feed = tickerFeed();
        int reached = linesBy(feed, ticker.minute());
        return feed.subList(Math.max(0, reached - TICKER_LINES), reached);
    }

    /** MD-01g: lets the running ticker's clock move on (tests) */
    void advanceTicker(float seconds) {
        act(seconds);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        boolean ended = tickerFlow.advance(TickerFeed.scaled(delta, GameOptions.tickerSpeed()));
        pollTickerSounds(); // SND-11: goals, half time, full time
        if (ended) {
            updateDynamicComponents(); // the final score is the report's header
        } else if (tickerFlow.running()) {
            refreshTicker();
        }
    }

    /** F-07: show "played with an older engine" over the report; cleared by the next {@link #setSelectedMatch}. */
    public void setOlderEngineNote(boolean note) {
        this.olderEngineNote = note;
    }

    private boolean olderEngineNote;

    public Match getSelectedMatch() {
        return selectedMatch;
    }

    /** The match this screen shows now. */
    Match matchToShow() {
        if (selectedMatch != null) {
            return selectedMatch;
        }
        // MATCH-02: the player's match waiting at the interval (written, not yet recorded among the played)
        Match atInterval = game.getGameEngine() != null ? game.getGameEngine().matchAtInterval() : null;
        if (atInterval != null) {
            return atInterval;
        }
        Club currentClub = game.getSession().getGame().getCurrentClub();
        if (currentClub == null || currentClub.getPlayedMatches() == null || currentClub.getPlayedMatches().isEmpty()) {
            return null;
        }
        // the most recently played match (last in chronological order)
        return currentClub.getPlayedMatches().get(currentClub.getPlayedMatches().size() - 1);
    }

    //
    public void updateDynamicComponents() {

        //
        this.clear();
        this.top();

        Match match = matchToShow();
        if (match == null) {
            this.add(LanguageModLoader.getValue("match_no_results"));
            return;
        }

        // Get clubs
        Club homeClub = game.getSession().getGame().getClubById(match.getHomeClubId());
        Club awayClub = game.getSession().getGame().getClubById(match.getAwayClubId());

        if (homeClub == null || awayClub == null) {
            this.add(LanguageModLoader.getValue("match_load_error"));
            Log.error(Log.UI_MATCH, "MatchResultScreenTable", "Home or away club not found for match");
            return;
        }

        MatchReport report = MatchReport.of(game.getSession().getGame(), match);
        MatchVoices.Input voicesIn = MatchVoices.inputOf(game.getSession().getGame(), match, Futtoboru.randomOf(game));

        // CMP-01: right after Play match the score builds minute by minute first (stored goal minutes only)
        // PT1-11: the ticker no longer ends when the screen is re-parented (the content scroll pane wraps it right
        // after this build, which took the stage away and dropped the ticker: Skip and Space found nothing to skip)
        if (tickerFlow.build(() -> report.isMinutesKnown() ? intervalTicker(match, tickerGoals(report)) : null)) {
            buildTicker(homeClub, awayClub, match);
            // SND-11: the ticker's sounds, the kick-off whistle at once
            tickerSoundYear = seasonYear(match);
            tickerSounds = new TickerSounds(tickerFlow.ticker());
            pollTickerSounds();
            return;
        }
        tickerSounds = null;

        // Format date
        DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language, not the machine's
        DateTimeFormatter timeFormatter = GameFormat.formatter(GameFormat.TIME);
        String matchDate = match.getMatchDateTime() != null ? match.getMatchDateTime().format(dateFormatter) : LanguageModLoader.getValue("unknown");
        String matchTime = match.getMatchDateTime() != null ? match.getMatchDateTime().format(timeFormatter) : LanguageModLoader.getValue("unknown");

        // U-20 lane C: a header card: both clubs (kit swatch, name) either side of the score in the display role,
        // the result line and the date under it
        float column = cardWidth();
        int homeGoals = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
        int awayGoals = match.getAwayGoals() != null ? match.getAwayGoals() : 0;
        VisTable card = new VisTable();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("md"));
        // MD-01f: the scoreboard strip at full time, both chips after the kit-clash rule (MD-02b) and told apart
        // DESK-ART: each club's crest either side of the scoreboard
        java.time.LocalDate crestDay = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        int crestScale = (int) UiTheme.size("crest.fixture.scale");
        com.badlogic.gdx.scenes.scene2d.Actor homeCrest = MatchPreviewScreenTable.crest(homeClub, crestDay, crestScale);
        com.badlogic.gdx.scenes.scene2d.Actor awayCrest = MatchPreviewScreenTable.crest(awayClub, crestDay, crestScale);
        // FIX-SPILL: the strip's names are fitted to the room the crests leave (they were fitted to the whole card, so
        // the row of crests and strip spilled ~85 px past the card)
        float crestRoom = prefWidthOf(homeCrest) + prefWidthOf(awayCrest) + 2 * UiTheme.space("sm");
        Color[] boardChips = chips(homeClub, awayClub, match);
        Scoreboard board = new Scoreboard(homeClub.getName(), boardChips[0], awayClub.getName(), boardChips[1],
                Scoreboard.nameWidthFor(cardInner() - crestRoom));
        board.setName("result-scoreboard");
        board.set(homeGoals, awayGoals, Scoreboard.clockText(MinuteTicker.MINUTES, true, true));
        VisTable boardRow = new VisTable();
        boardRow.add(homeCrest).padRight(UiTheme.space("sm"));
        boardRow.add(board).center();
        boardRow.add(awayCrest).padLeft(UiTheme.space("sm"));
        card.add(boardRow).center().row();

        // Result (POL-27: "after extra time" where the score came after it, with the small a.e.t. tag under the board)
        boolean extraTime = Boolean.TRUE.equals(match.getExtraTime());
        String result = com.rndmodgames.futtoboru.engine.cup.FullTimeWords.resultLine(homeClub.getName(),
                awayClub.getName(), match.getHomeGoals(), match.getAwayGoals(), extraTime);
        if (extraTime) {
            VisLabel aetTag = CompetitionUi.dim(com.rndmodgames.futtoboru.engine.cup.FullTimeWords.scoreTag(true));
            aetTag.setName(AET_TAG_NAME);
            card.add(aetTag).center().padTop(UiTheme.space("xxs")).row();
        }
        VisLabel resultLabel = new WrapLabel(result);
        resultLabel.setColor(UiTheme.color("text.heading"));
        card.add(resultLabel).center().padTop(UiTheme.space("xs")).row();
        // POL-11: the tie's state after this match: the aggregate, and how a level tie was settled
        String tieLine = com.rndmodgames.futtoboru.engine.cup.FullTimeWords.lineOf(game.getSession().getGame(), match,
                Futtoboru.randomOf(game));
        if (tieLine != null) {
            VisLabel tieLabel = new WrapLabel(tieLine, Align.center);
            tieLabel.setName(TIE_LINE_NAME);
            tieLabel.setColor(UiTheme.color("text.heading"));
            tieLabel.setWrap(true);
            card.add(tieLabel).width(cardInner()).center().padTop(UiTheme.space("xxs")).row();
        }
        card.add(CompetitionUi.dim(LanguageModLoader.format("match_date_time", matchDate, matchTime))).center()
            .padTop(UiTheme.space("xxs")).row();
        // UX-D9b: both clubs as links (their pages), the ground / weather / gate in one line under the date
        MainMenuManager menu = game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager();
        VisTable clubLinks = new VisTable();
        clubLinks.setName("result-club-links");
        VisLabel homeLink = EntityLink.toClub(menu, homeClub, homeClub.getName());
        homeLink.setName("result-club-home");
        VisLabel awayLink = EntityLink.toClub(menu, awayClub, awayClub.getName());
        awayLink.setName("result-club-away");
        float linkW = (cardInner() - UiTheme.space("md")) / 2f;
        homeLink.setEllipsis(true);
        awayLink.setEllipsis(true);
        clubLinks.add(homeLink).width(linkW).right();
        clubLinks.add(CompetitionUi.dim("·")).padLeft(UiTheme.space("xs")).padRight(UiTheme.space("xs"));
        clubLinks.add(awayLink).width(linkW).left();
        card.add(clubLinks).center().padTop(UiTheme.space("xs")).row();
        Stadium playedAt = NeutralVenues.stadiumOf(match, game.getSession().getGame());
        VisLabel groundLine = CompetitionUi.dim(groundLine(GroundArt.venueName(playedAt, homeClub),
                weatherText(voicesIn), match.getAttendance() != null ? GameFormat.integer(match.getAttendance()) : null));
        groundLine.setName("result-ground-line");
        groundLine.setWrap(true);
        groundLine.setAlignment(Align.center);
        card.add(groundLine).width(cardInner()).center().padTop(UiTheme.space("xxs")).row();
        addStrip(card, match);
        this.row().padTop(UiTheme.space("md"));
        this.add(card).width(column).row();
        this.add(nextButton()).width(column).padTop(UiTheme.space("sm")).row(); // POL-27: the one primary click

        VisTable details = detailsBlock(match, homeClub, awayClub, voicesIn);
        this.add(details).width(column).padTop(UiTheme.space("sm")).row();

        // RES-03c: from 1600 design pixels the report column has the line-ups and the full-time count beside it
        boolean wide = com.rndmodgames.futtoboru.ui.UiScale.isWide();
        VisTable body = wide ? new VisTable() : this;
        VisTable rail = wide ? new VisTable() : this;
        if (wide) {
            body.top().left();
            rail.top().left();
            VisTable lineups = lineupsCard(match, homeClub, awayClub);
            if (lineups != null) {
                rail.add(lineups).left().top().row();
            }
        }
        // MD-01h: the captain's and the trainer's last word at the whistle (the secretary's own matches)
        VisTable whistle = whistleTable(voicesIn);
        if (whistle != null) {
            body.add(CompetitionUi.heading(LanguageModLoader.getValue("voices_whistle_heading"))).width(column).padTop(UiTheme.space("md")).row();
            body.add(whistle).width(column).padTop(UiTheme.space("xs")).row();
        }

        // PT-C02b: why it went so (both sides, when the match stored its causes) and the men hurt
        VisTable why = whyTable(match, homeClub, awayClub);
        if (why != null) {
            body.add(CompetitionUi.heading(LanguageModLoader.getValue("match_why_heading"))).width(column).padTop(UiTheme.space("md")).row();
            body.add(why).width(column).padTop(UiTheme.space("xs")).row();
        }

        // Goals (G-03): both sides in minute order, the half-time line between the halves
        body.add(CompetitionUi.heading(LanguageModLoader.getValue("match_goals_heading"))).width(column).padTop(UiTheme.space("md")).row();
        body.add(goalsTable(report, homeClub, awayClub)).padTop(UiTheme.space("xs")).row();

        // F-06: the ratings of both XIs, the man of the match highlighted. STAT-01: a match with stored events shows
        // each man's count from its log beside his mark instead; an instant match keeps the ratings alone
        com.rndmodgames.futtoboru.engine.report.PlayerMatchStats men =
                com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.of(match);
        if (men == null) {
            body.add(CompetitionUi.heading(LanguageModLoader.getValue("match_ratings_heading"))).width(column).padTop(UiTheme.space("md")).row();
            body.add(ratingsTable(match)).padTop(UiTheme.space("xs")).row();
        } else {
            body.add(CompetitionUi.heading(LanguageModLoader.getValue("match_men_heading"))).width(column).padTop(UiTheme.space("md")).row();
            body.add(MenCountTable.of(game, match, homeClub, awayClub, men)).width(column).padTop(UiTheme.space("xs")).row();
        }

        // SUB-06: the substitutes of both sides (who came on, for whom, the minute; a named man who did not), only
        // when either side named one (1965-66 on)
        if (com.rndmodgames.futtoboru.engine.report.SubstituteWords.hasBench(match)) {
            body.add(CompetitionUi.heading(LanguageModLoader.getValue("match_sub_heading"))).width(column).padTop(UiTheme.space("md")).row();
            body.add(substitutesTable(match)).width(column).padTop(UiTheme.space("xs")).row();
        }

        // F-12 / MD-01i: the full-time panel: what the match has a count of (an instant match: the goals and the men
        // hurt; an ECS match: its stored stats), and the rows it has none of named with "the reporter kept no count"
        rail.add(CompetitionUi.heading(LanguageModLoader.getValue("match_stats_heading"))).left().padTop(UiTheme.space("md")).row();
        int year = match.getMatchDateTime() != null ? match.getMatchDateTime().getYear() : 0;
        MatchStats fullTime = MatchStats.of(match);
        MatchStatsTable stats = new MatchStatsTable(fullTime, homeClub.getName(), awayClub.getName(), year,
            "text.primary", "text.secondary");
        stats.setName("result-full-time");
        rail.add(stats).padTop(UiTheme.space("xs")).row();
        // VIEW-ENGRAVE (D-14): the shot map, the share of the ball and the tallies as a small printed card
        com.rndmodgames.futtoboru.match.watch.StatEngravings engravings = com.rndmodgames.futtoboru.match.watch.StatEngravings
            .of(com.rndmodgames.futtoboru.engine.report.MatchEvents.of(match), fullTime, homeClub.getName(),
                awayClub.getName());
        if (engravings != null) {
            rail.add(engravings).padTop(UiTheme.space("sm")).row();
        }

        // Report (G-03): the headline and the paragraph left-aligned at a readable width
        body.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(CompetitionUi.heading(LanguageModLoader.getValue("match_report_heading")), "match_report_heading")).width(column).padTop(UiTheme.space("md")).row();
        VisTable reportTable = new VisTable();
        reportTable.top().left();
        if (olderEngineNote) {
            reportTable.add(CompetitionUi.dim(LanguageModLoader.getValue("match_older_engine"))).left().padTop(UiTheme.space("xs")).row();
        }
        VisLabel headline = new WrapLabel(report.getHeadline());
        headline.setFontScale(UiTheme.fontScale("subheading"));
        headline.setWrap(true);
        headline.setAlignment(Align.left);
        reportTable.add(headline).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("xs")).row();
        VisLabel paragraph = new WrapLabel(report.getParagraph());
        paragraph.setWrap(true);
        paragraph.setAlignment(Align.left);
        reportTable.add(paragraph).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("sm")).row();
        // STAT-01: the reporter's count of the men (most shots, the busiest keeper, balls won, passes found)
        String count = men == null ? null : MenCountTable.reportLine(game.getSession().getGame(), match, men);
        if (count != null) {
            VisLabel countLine = new WrapLabel(count);
            countLine.setName(MenCountTable.REPORT_NAME);
            countLine.setWrap(true);
            countLine.setAlignment(Align.left);
            reportTable.add(countLine).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("sm")).row();
        }
        // REF-01: who refereed and stood as umpires, and how the referee ruled on the disputed goal the report tells
        VisLabel officials = new WrapLabel(OfficialsText.reportSentence(
                MatchOfficials.of(game.getSession().getGame(), match), homeClub.getName(), awayClub.getName(),
                OfficialsText.ruling(MatchFacts.of(game.getSession().getGame(), match), report.hasDisputedGoal()),
                LanguageModLoader::getValue));
        officials.setName(OFFICIALS_REPORT_NAME);
        officials.setWrap(true);
        officials.setAlignment(Align.left);
        reportTable.add(officials).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("sm")).row();
        body.add(reportTable).width(column).padBottom(UiTheme.space("lg")).row();
        if (wide) {
            this.add(new com.rndmodgames.futtoboru.ui.SideBySide(body, rail, UiTheme.space("lg"), 0f, false))
                    .top().left().padTop(UiTheme.space("sm")).row();
        }
    }

    /**
     * Details: ground, type, attendance, capacity. P2-14: the ground played at is the match's neutral venue (a cup
     * semi-final or final), else the home club's, shown with its picture. RES-03a: also the ticker's side column.
     */
    private VisTable detailsBlock(Match match, Club homeClub, Club awayClub, MatchVoices.Input voicesIn) {
        Stadium ground = NeutralVenues.stadiumOf(match, game.getSession().getGame());
        VisTable details = new VisTable();
        details.defaults().padTop(UiTheme.space("xxs"));
        String venueName = GroundArt.venueName(ground, homeClub); // PT1-14: never blank, no colour square
        if (NeutralVenues.isNeutral(match)) {
            venueName += " " + LanguageModLoader.getValue("ground_neutral_suffix");
        }
        String matchType = match.getMatchType() != null && match.getMatchType() == Match.FRIENDLY_MATCH
            ? LanguageModLoader.getValue("match_type_friendly")
            : LanguageModLoader.getValue("match_type_competition");
        String attendance = match.getAttendance() != null ? GameFormat.integer(match.getAttendance()) : LanguageModLoader.getValue("unknown");
        VisTable facts = new VisTable();
        facts.top().left();
        addFact(facts, LanguageModLoader.getValue("match_venue"), venueName);
        addFact(facts, LanguageModLoader.getValue("match_type_label"), matchType);
        addFact(facts, LanguageModLoader.getValue("match_attendance"), attendance);
        addGateFacts(facts, match, homeClub, ground); // POST-MATCH-GATE-2: the secretary's own matches, home and away
        if (ground != null && ground.getCapacity() != null) {
            // STARS-04 (D46): the ground's size as a word (and its stars), the figure only with "Show figures"
            addFact(facts, LanguageModLoader.getValue("match_capacity"), com.rndmodgames.futtoboru.tables.club.GroundRating
                    .capacityText(ground, game.getSession().getGame().getCurrentClub()));
        }
        // P2-14: who took the gate at a neutral ground (1888-89: the Football Association)
        // MD-01i: the weather the match was played in (what the instant result knows: its weather stream)
        String weather = weatherText(voicesIn);
        if (weather != null) {
            addFact(facts, LanguageModLoader.getValue("match_weather"), weather);
        }
        if (NeutralVenues.isNeutral(match)) {
            NeutralVenues.Gate gate = NeutralVenues.gateOf(match, game.getSession().getGame());
            addFact(facts, LanguageModLoader.getValue("match_gate"), LanguageModLoader.getValue(gate == NeutralVenues.Gate.ASSOCIATION ? "match_gate_association"
                    : gate == NeutralVenues.Gate.SHARED ? "match_gate_shared" : "match_gate_home"));
        }
        // REF-01 (D46): the referee and each club's umpire, in words and stars as the secretary knows them
        addOfficials(facts, match, homeClub, awayClub);
        details.add(game.getGroundArt().picture(GroundArt.groundId(ground), true, UiTheme.size("art.thumb.w"),
                UiTheme.size("art.thumb.h"))).top().padRight(UiTheme.space("md"));
        details.add(facts).top().left().growX();
        return details;
    }

    /**
     * RES-03a: the two elevens as the match named them (the sheets it stored), home and away side by side, each man
     * a link to his page; null when the match kept no sheets. The ticker's side column at 1080p and up.
     */
    private VisTable lineupsCard(Match match, Club homeClub, Club awayClub) {
        MainMenuManager menu = game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager();
        VisTable home = lineupColumn(match.getHomeSheet(), homeClub, menu);
        VisTable away = lineupColumn(match.getAwaySheet(), awayClub, menu);
        if (home == null && away == null) {
            return null;
        }
        VisTable card = new VisTable();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("md"));
        card.top().left();
        card.add(CompetitionUi.heading(LanguageModLoader.getValue("res03a_lineups_heading"))).colspan(2).left()
                .padBottom(UiTheme.space("xs")).row();
        card.add(EntityLink.toClub(menu, homeClub, homeClub.getName())).left().fillX().width(UiTheme.size("col.club")).padRight(UiTheme.space("md"));
        card.add(EntityLink.toClub(menu, awayClub, awayClub.getName())).left().fillX().width(UiTheme.size("col.club")).row();
        card.add(home).top().left().padRight(UiTheme.space("md"));
        card.add(away).top().left();
        card.setName("result-lineups");
        return card;
    }

    private VisTable lineupColumn(com.rndmodgames.futtoboru.data.TeamSheet sheet, Club club, MainMenuManager menu) {
        if (sheet == null || club == null) {
            return null;
        }
        VisTable column = new VisTable();
        column.top().left();
        for (Long id : sheet.selectedIds()) {
            Player man = null;
            if (club.getPlayers() != null) {
                for (Player p : club.getPlayers()) {
                    if (p != null && id.equals(p.getId())) {
                        man = p;
                        break;
                    }
                }
            }
            if (man == null) {
                continue;
            }
            column.add(com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu, man, fullName(man))).left().fillX()
                    .width(UiTheme.size("col.club")).padTop(UiTheme.space("xxs")).row();
        }
        return column.getRows() == 0 ? null : column;
    }

    /** REV65-09: the name of the "what it means" strip (tests) */
    public static final String STRIP_NAME = "result-strip";

    /** REV65-09: where the result leaves the secretary's club and what comes next, under the card's ground line */
    private void addStrip(VisTable card, Match match) {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        ResultStrip.Lines lines = ResultStrip.of(save, save == null ? null : save.getCurrentClub(), match,
                Futtoboru.randomOf(game));
        List<String> all = lines.all();
        if (all.isEmpty()) {
            return;
        }
        VisTable strip = new VisTable();
        strip.setName(STRIP_NAME);
        strip.add(CompetitionUi.dim(LanguageModLoader.getValue("result_strip_heading"))).center().row();
        for (String line : all) {
            VisLabel label = new WrapLabel(line, Align.center);
            label.setWrap(true);
            strip.add(label).width(cardInner()).center().padTop(UiTheme.space("xxs")).row();
        }
        card.add(strip).width(cardInner()).center().padTop(UiTheme.space("sm")).row();
    }

    /** POL-27: the name of the a.e.t. tag under the scoreboard (tests) */
    static final String AET_TAG_NAME = "result-aet-tag";
    /** POL-27: the name of the one primary button of the full-time panel (tests) */
    public static final String NEXT_NAME = "result-next";

    /**
     * POL-27: the one primary click of the full-time panel: back to the desk, the screen the match was opened from
     * (Home when there is none). Enter does the same (MainGameScreen); Space stays the bar's Continue.
     */
    private VisTable nextButton() {
        VisTable bar = new VisTable();
        VisTextButton next = new VisTextButton(LanguageModLoader.getValue("pol27_back_desk"),
                UiTheme.style("button.primary"));
        next.setName(NEXT_NAME);
        next.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                MainMenuManager menu = game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager();
                if (menu != null) {
                    menu.leaveMatchResult();
                }
            }
        });
        bar.add(next).center();
        bar.row();
        bar.add(CompetitionUi.dim(LanguageModLoader.getValue("pol27_back_hint"))).center().padTop(UiTheme.space("xxs"));
        return bar;
    }

    /** REF-01: the report's sentence on the officials */
    static final String OFFICIALS_REPORT_NAME = "result-officials-report";

    /** REF-01: the referee's lines of a played match's feed (his charge at the kick-off, the appeals) */
    private List<MatchVoices.Line> refereeLines(Match match) {
        SaveGame save = game.getSession().getGame();
        MatchReport report = MatchReport.of(save, match);
        return OfficialsText.feed(MatchOfficials.of(save, match), MatchFacts.of(save, match),
                report.hasDisputedGoal(), LanguageModLoader::getValue);
    }

    /** REF-01: the referee's and the umpires' rows in the match facts */
    private void addOfficials(VisTable facts, Match match, Club homeClub, Club awayClub) {
        SaveGame save = game.getSession().getGame();
        MatchOfficials.Crew crew = MatchOfficials.of(save, match);
        java.util.Map<String, Integer> seen = MatchOfficials.exposure(save, save.getCurrentClub());
        java.util.Map<String, Integer> season = MatchOfficials.exposureInSeasonOf(save, save.getCurrentClub(), match);
        OfficialsCard.addRow(facts, LanguageModLoader.getValue("official_referee"), crew.referee(), save.getCurrentClub(), seen,
                season);
        OfficialsCard.addRow(facts, OfficialsCard.umpireLabel(homeClub, crew, 1), crew.homeUmpire(),
                save.getCurrentClub(), seen, season);
        OfficialsCard.addRow(facts, OfficialsCard.umpireLabel(awayClub, crew, 2), crew.awayUmpire(),
                save.getCurrentClub(), seen, season);
    }

    /** MD-01h: the full-time lines of the captain and the trainer; empty when the match is not the secretary's */
    static List<MatchVoices.Line> whistleLines(List<MatchVoices.Line> lines) {
        List<MatchVoices.Line> out = new ArrayList<>();
        int end = lines.isEmpty() ? 0 : lines.get(lines.size() - 1).minute();
        for (MatchVoices.Line l : lines) {
            if (l.minute() == end && (l.voice() == MatchVoices.Voice.CAPTAIN || l.voice() == MatchVoices.Voice.TRAINER)) {
                out.add(l);
            }
        }
        return out;
    }

    private VisTable whistleTable(MatchVoices.Input voicesIn) {
        List<MatchVoices.Line> lines = whistleLines(MatchVoices.lines(voicesIn));
        if (lines.isEmpty()) {
            return null;
        }
        VisTable table = new VisTable();
        table.setName("result-whistle");
        table.top().left();
        float voiceW = UiTheme.size("col.number");
        float gap = UiTheme.space("xs");
        for (MatchVoices.Line l : lines) {
            VisTable row = new VisTable();
            row.setName("whistle-line");
            VisLabel voice = CompetitionUi.dim(LanguageModLoader.getValue(l.voice().labelKey));
            voice.setEllipsis(true);
            row.add(voice).width(voiceW).left().top();
            VisLabel text = new WrapLabel(l.text());
            text.setWrap(true);
            row.add(text).width(Math.max(voiceW, CompetitionUi.PARAGRAPH_WIDTH - voiceW - gap)).padLeft(gap).left().top();
            table.add(row).left().padTop(UiTheme.space("xxs")).row();
        }
        return table;
    }

    /** PT-C02b: "Preston North End: three men out of their places; a tired eleven" per side, then the men hurt. */
    private VisTable whyTable(Match match, Club homeClub, Club awayClub) {
        VisTable table = new VisTable();
        table.setName("result-why");
        table.top().left();
        boolean any = false;
        any |= addWhy(table, homeClub, match.getHomeWhy());
        any |= addWhy(table, awayClub, match.getAwayWhy());
        any |= addHurt(table, homeClub, match.getHomeInjuries());
        any |= addHurt(table, awayClub, match.getAwayInjuries());
        return any ? table : null;
    }

    private boolean addWhy(VisTable table, Club club, java.util.List<String> codes) {
        String line = MatchWhy.line(codes, id -> playerName(club, id));
        if (line == null) {
            return false;
        }
        // UXP-17: the club is a link
        com.badlogic.gdx.scenes.scene2d.Actor label = com.rndmodgames.futtoboru.tables.widgets.MarkedText.line(
                game.getSession().getGame(), LanguageModLoader.format("match_why_line",
                        com.rndmodgames.futtoboru.engine.messages.LetterTokens.club(club), line), "text.primary",
                "match-why-line", com.rndmodgames.futtoboru.tables.widgets.MarkedText.via(
                        game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager()));
        table.add(label).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("xxs")).row();
        return true;
    }

    private boolean addHurt(VisTable table, Club club, java.util.List<com.rndmodgames.futtoboru.data.MatchInjury> hurt) {
        if (hurt == null || hurt.isEmpty()) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.MatchInjury injury : hurt) {
            String name = personName(club, injury.getPersonId());
            String kind = injury.getKindEnum() != null ? LanguageModLoader.getValue(injury.getKindEnum().labelKey()) : "";
            int days = injury.getDaysOut() != null ? injury.getDaysOut() : 0;
            String out = days > 0 ? LanguageModLoader.format("match_hurt_days", GameFormat.integer(days))
                    : LanguageModLoader.getValue("match_hurt_fit");
            com.badlogic.gdx.scenes.scene2d.Actor label = com.rndmodgames.futtoboru.tables.widgets.MarkedText.line(
                    game.getSession().getGame(), LanguageModLoader.format("match_hurt_line",
                            com.rndmodgames.futtoboru.engine.messages.LetterTokens.club(club),
                            name != null ? name : "?", kind, out), "state.warning", "match-hurt-line",
                    com.rndmodgames.futtoboru.tables.widgets.MarkedText.via(
                            game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager()));
            table.add(label).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("xxs")).row();
        }
        return true;
    }

    private static String playerName(Club club, Long playerId) {
        if (club == null || club.getPlayers() == null || playerId == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && playerId.equals(p.getId())) {
                return fullName(p);
            }
        }
        return null;
    }

    private static String personName(Club club, Long personId) {
        if (club == null || club.getPlayers() == null || personId == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                return fullName(p);
            }
        }
        return null;
    }

    private static String fullName(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }

    /** UX-D9b: "Deepdale. Rain, ground soft. Gate 7,000." (weather and gate left out when unknown) */
    static String groundLine(String venue, String weather, String attendance) {
        String where = venue == null || venue.isBlank() ? LanguageModLoader.getValue("unknown") : venue;
        if (weather != null && attendance != null) {
            return LanguageModLoader.format("uxd9b_ground_line_wg", where, weather, attendance);
        }
        if (weather != null) {
            return LanguageModLoader.format("uxd9b_ground_line_w", where, weather);
        }
        if (attendance != null) {
            return LanguageModLoader.format("uxd9b_ground_line_g", where, attendance);
        }
        return where;
    }

    /** UX-D9b: the scorer's player on his club's books by surname (null when unknown or ambiguous) */
    static Player scorerOf(Club club, String surname) {
        if (club == null || club.getPlayers() == null || surname == null) {
            return null;
        }
        Player found = null;
        for (Player p : club.getPlayers()) {
            if (p != null && surname.equals(MatchVoices.surname(p))) {
                if (found != null) {
                    return null;
                }
                found = p;
            }
        }
        return found;
    }

    /** UX-D9b: one side's goal text; the whole entry opens the scorer's page when he is known on the books */
    private VisLabel goalCell(String text, Club club, MatchReport.GoalLine goal) {
        if (club == null || text.isEmpty()) {
            return new WrapLabel(text);
        }
        MainMenuManager menu = game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager();
        VisLabel cell = EntityLink.toPlayer(menu, scorerOf(club, goal.scorer()), text);
        cell.setName("result-scorer");
        cell.setEllipsis(true);
        cell.setAlignment(goal.home() ? Align.right : Align.left);
        return cell;
    }

    /** MD-01i: "Rain, ground soft" from the voices' input, null when the weather is unknown */
    static String weatherText(MatchVoices.Input in) {
        Surface[] surfaces = Surface.values();
        if (in == null || in.surface() < 0 || in.surface() >= surfaces.length) {
            return null;
        }
        MatchPreviewData.Forecast f = MatchPreviewData.forecast(new MatchWeather(surfaces[in.surface()], in.wetness()));
        return LanguageModLoader.format("match_weather_value", LanguageModLoader.getValue(f.skyKey()),
                LanguageModLoader.getValue(f.groundKey()));
    }

    /** POST-MATCH-GATE: the name of the gate-money fact value and of the assistant's note (tests) */
    static final String GATE_NAME = "result-gate-money";
    static final String GATE_NOTE_NAME = "result-gate-note";

    /** POST-MATCH-GATE-2: the name of the ground-fill line (tests) */
    static final String GATE_FILL_NAME = "result-gate-fill";

    /**
     * POST-MATCH-GATE / -2: for the secretary's match, home or away: the gross gate, the League levy and visitors'
     * share the books hold, the club's own take, how full the ground was, and (home only) the assistant's crowd note.
     * Display only: every sum is read from the ledger rows the gate rules booked.
     */
    private void addGateFacts(VisTable facts, Match match, Club homeClub, Stadium ground) {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        Club me = save != null ? save.getCurrentClub() : null;
        if (me == null || homeClub == null || NeutralVenues.isNeutral(match)
                || match.getMatchRevenue() == null || match.getAttendance() == null) {
            return;
        }
        boolean home = me == homeClub;
        if (!home && !(match.getAwayClubId() != null && match.getAwayClubId().equals(me.getId()))) {
            return;
        }
        com.rndmodgames.futtoboru.engine.finances.GateFacts.Facts gate =
                com.rndmodgames.futtoboru.engine.finances.GateFacts.of(save, me, homeClub, match, ground,
                        home ? null : me);
        if (gate == null) {
            return;
        }
        boolean deducted = com.rndmodgames.futtoboru.engine.finances.GateFacts.hasDeduction(gate);
        if (deducted) { // FIX-TICKER-GATE: the gross line only when something comes off it
            addFact(facts, LanguageModLoader.getValue("pmg_gross_label"),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.text(me, gate.gross()));
        }
        if (gate.levy().signum() > 0) {
            addFact(facts, LanguageModLoader.getValue("pmg_levy_label"),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.text(me, gate.levy()));
        }
        if (gate.visitorsShare().signum() != 0) {
            addFact(facts, LanguageModLoader.getValue(gate.visitorsShare().signum() < 0 ? "pmg_share_paid_label"
                    : "pmg_share_got_label"), com.rndmodgames.futtoboru.engine.finances.BookMoney.text(me,
                            gate.visitorsShare().abs()));
        }
        WrapLabel money = new WrapLabel(com.rndmodgames.futtoboru.engine.finances.BookMoney.text(me, gate.take()));
        money.setName(GATE_NAME);
        facts.add(CompetitionUi.dim(LanguageModLoader.getValue(!home ? "pmg_take_label" : deducted ? "pmg_take_label" : "pmg_gate_label"))).left()
                .width(UiTheme.size("col.long")).padTop(UiTheme.space("xxs"));
        facts.add(money).left().padTop(UiTheme.space("xxs")).row();
        String noTake = com.rndmodgames.futtoboru.engine.finances.GateFacts.awayNothingWhyKey(gate, home);
        if (noTake != null) { // FIX-FH-ARG: a bare 0.00 says why
            addFact(facts, "", LanguageModLoader.getValue(noTake));
        }
        String fill = com.rndmodgames.futtoboru.engine.finances.GateFacts.fillText(gate);
        if (!fill.isEmpty()) {
            WrapLabel fillLabel = new WrapLabel(fill);
            fillLabel.setName(GATE_FILL_NAME);
            facts.add(CompetitionUi.dim(LanguageModLoader.getValue("pmg_fill_label"))).left()
                    .width(UiTheme.size("col.long")).padTop(UiTheme.space("xxs"));
            facts.add(fillLabel).left().padTop(UiTheme.space("xxs")).row();
        }
        String stepWhy = home ? com.rndmodgames.futtoboru.engine.finances.GateNote.priceWhy(homeClub, match) : "";
        if (!stepWhy.isEmpty()) {
            addFact(facts, LanguageModLoader.getValue("pmg_price_label"), stepWhy); // NAC67-35: the price tier, said
        }
        com.rndmodgames.futtoboru.engine.finances.GateNote.Note note = home
                ? com.rndmodgames.futtoboru.engine.finances.GateNote.of(save, homeClub, match) : null;
        if (note != null) {
            WrapLabel words = WrapLabel.wrapped(com.rndmodgames.futtoboru.engine.finances.GateNote.words(homeClub, note));
            words.setName(GATE_NOTE_NAME);
            facts.add(CompetitionUi.dim(LanguageModLoader.getValue("pmg_note_label"))).left().top()
                    .width(UiTheme.size("col.long")).padTop(UiTheme.space("xxs"));
            // POL-23b: the assistant's crowd note is a sentence: it wraps in what the picture leaves
            facts.add(words).left().growX().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        }
    }

    /** a label/value line of the match facts */
    private static void addFact(VisTable facts, String label, String value) {
        VisLabel name = CompetitionUi.dim(label);
        name.setWrap(true); // REV65-01b: a long label ("Visitors share received") wraps, never cut
        facts.add(name).left().width(UiTheme.size("col.long")).padTop(UiTheme.space("xxs"));
        facts.add(new WrapLabel(value)).left().padTop(UiTheme.space("xxs")).row();
    }

    private static com.badlogic.gdx.scenes.scene2d.ui.Image swatch(com.badlogic.gdx.graphics.Color colour) {
        return new com.badlogic.gdx.scenes.scene2d.ui.Image(com.kotcrab.vis.ui.VisUI.getSkin().newDrawable("white", colour));
    }

    /** Home scorers right of the centre column (running score), away scorers left of it. */
    private VisTable goalsTable(MatchReport report, Club homeClub, Club awayClub) {
        VisTable table = new VisTable(true);

        if (report.getGoals().isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("match_no_goals"));
            none.setColor(UiTheme.color("text.muted"));
            table.add(none).colspan(3).row();
            return table;
        }

        boolean halfTimeShown = false;
        for (MatchReport.GoalLine goal : report.getGoals()) {
            if (report.isMinutesKnown() && !halfTimeShown && goal.minute() > GoalMinutes.HALF) {
                addHalfTime(table, report);
                halfTimeShown = true;
            }
            String scorer = goal.scorer() != null ? goal.scorer() : LanguageModLoader.getValue("match_scorer_unknown");
            String minute = report.isMinutesKnown() ? LanguageModLoader.format("match_goal_minute", goal.minute()) : "";
            String homeText = goal.home() ? (minute.isEmpty() ? scorer : scorer + "  " + minute) : "";
            String awayText = goal.home() ? "" : (minute.isEmpty() ? scorer : minute + "  " + scorer);
            String running = report.isMinutesKnown() ? goal.homeScore() + " - " + goal.awayScore() : "";
            table.add(goalCell(homeText, goal.home() ? homeClub : null, goal)).width(UiTheme.size("col.club")).right();
            table.add(new WrapLabel(running)).width(UiTheme.size("col.value")).center();
            table.add(goalCell(awayText, goal.home() ? null : awayClub, goal)).width(UiTheme.size("col.club")).left().row();
        }
        if (report.isMinutesKnown() && !halfTimeShown) {
            addHalfTime(table, report);
        }
        if (!report.isMinutesKnown()) {
            VisLabel note = new WrapLabel(LanguageModLoader.getValue("match_no_minutes"));
            note.setColor(UiTheme.color("text.muted"));
            table.add(note).colspan(3).padTop(UiTheme.space("xs")).row();
        }
        return table;
    }

    /** SUB-06: the Substitutes block's name (tests) */
    static final String SUBSTITUTES_NAME = "result-substitutes";

    /** SUB-06: the home side's substitutes left, the away side's right ("Peacock for Charlton 43'", "Sub: Bailey (12)"). */
    private VisTable substitutesTable(Match match) {
        VisTable table = new VisTable(true);
        table.setName(SUBSTITUTES_NAME);
        SaveGame save = game.getSession().getGame();
        List<String> home = com.rndmodgames.futtoboru.engine.report.SubstituteWords.lineUp(save, match, true,
                LanguageModLoader::getValue);
        List<String> away = com.rndmodgames.futtoboru.engine.report.SubstituteWords.lineUp(save, match, false,
                LanguageModLoader::getValue);
        float half = (cardInner() - UiTheme.space("md")) / 2f;
        int rows = Math.max(Math.max(home.size(), away.size()), 1);
        for (int i = 0; i < rows; i++) {
            table.add(subCell(home, i)).width(half).left().top();
            table.add(subCell(away, i)).width(half).left().top().row();
        }
        return table;
    }

    private static VisLabel subCell(List<String> lines, int i) {
        if (lines.isEmpty() && i == 0) {
            VisLabel none = CompetitionUi.dim(LanguageModLoader.getValue("match_sub_none"));
            none.setWrap(true);
            return none;
        }
        VisLabel label = new WrapLabel(i < lines.size() ? lines.get(i) : "");
        label.setWrap(true);
        return label;
    }

    /** F-06: one line per place, the home XI left and the away XI right, each "Name (7.4)"; the best man in gold. */
    private VisTable ratingsTable(Match match) {
        VisTable table = new VisTable(true);
        MatchRatings ratings = MatchRatings.of(match);
        if (ratings == null) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("match_ratings_none"));
            none.setColor(UiTheme.color("text.muted"));
            table.add(none).colspan(2).row();
            return table;
        }
        for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
            table.add(ratingLabel(match, ratings, true, slot)).width(UiTheme.size("col.club")).left();
            table.add(ratingLabel(match, ratings, false, slot)).width(UiTheme.size("col.club")).left().row();
        }
        VisLabel legend = new WrapLabel(LanguageModLoader.getValue("match_ratings_motm"));
        legend.setColor(UiTheme.color("state.winner"));
        table.add(legend).colspan(2).padTop(UiTheme.space("xs")).row();
        return table;
    }

    /**
     * STARS-01 (D46): one man's mark as his name, its word and stars (exact: everyone at the ground saw the same
     * match); the figure only with "Show figures" on.
     */
    private com.badlogic.gdx.scenes.scene2d.Actor ratingLabel(Match match, MatchRatings ratings, boolean home,
            int slot) {
        if (ratings.tenths((home ? 0 : TeamShape.SLOTS) + slot) == 0) {
            return new WrapLabel("");
        }
        String name = MatchEvents.surname(game.getSession().getGame(), match,
                MatchEvent.ref(home ? 0 : 1, slot));
        // QOL-PLAYERLINK: his name opens his detail page
        VisLabel label = com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(
                game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager(),
                MatchEvents.player(game.getSession().getGame(), match, MatchEvent.ref(home ? 0 : 1, slot)),
                name != null ? name : "?");
        if (ratings.isMotm(home, slot)) {
            label.setColor(UiTheme.color("state.winner"));
        }
        VisTable row = new VisTable();
        row.add(label).left().width(UiTheme.size("col.long"));
        row.add(com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable.markVerdict(ratings.rating(home, slot)))
                .left();
        return row;
    }

    private static void addHalfTime(VisTable table, MatchReport report) {
        VisLabel halfTime = new WrapLabel(LanguageModLoader.format("match_half_time", report.getHalfTimeHome(),
            report.getHalfTimeAway()));
        halfTime.setColor(UiTheme.color("text.muted"));
        table.add(halfTime).colspan(3).padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("xxs")).row();
    }
}
