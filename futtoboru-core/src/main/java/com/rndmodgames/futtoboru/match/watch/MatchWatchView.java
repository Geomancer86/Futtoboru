package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.ui.UiStage;
import com.badlogic.gdx.Gdx;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.simulation.MatchFixture;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTalk;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.view.ActorLabels;
import com.rndmodgames.futtoboru.match.ecs.view.GroundPlaces;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.LabelPass;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.HalfTimeScene;
import com.rndmodgames.futtoboru.match.ecs.view.PostMatchScene;
import com.rndmodgames.futtoboru.match.ecs.view.PreMatchScene;
import com.rndmodgames.futtoboru.match.ecs.view.ReplayBuffer;
import com.rndmodgames.futtoboru.match.ecs.view.ReplayPlate;
import com.rndmodgames.futtoboru.match.ecs.view.ShootoutScene;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.ui.Scoreboard;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.MatchGraphics;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * The match screen (E-21f): the manager's own match, played on the ECS world, watched in the side-on viewer with a
 * newspaper-column ticker (H2, D26) of its events beside it. The match is the one the engine records: the world is
 * the {@link FuttoboruGameEngine.WatchSession}'s, ticked by the engine's own step ({@code Live.tick}); the draw passes
 * only read it. Controls: pause, 1x/2x/4x, "Skip to result" (the rest is played at once over the frozen pitch, with
 * a "playing the rest" line) and, at full time,
 * "Match result"; the feed level (key / extended / full, MD-02c) and the stats at any moment (MD-02e). A scoreboard
 * strip sits over the pitch (MD-02a). The pitch follows the feed level (MD-02d, {@link ClipPlayback}): every minute at
 * full; at key and extended, clips around the events of the level, the world run ahead between them under a
 * "minute N" card (the same ticks either way, so the same match). Keys: {@code SPACE} pause, {@code 1}/{@code 2}/{@code 4} speed, {@code S} stats,
 * {@code ESC} skip. WATCH-QOL: {@code N} jumps to the next incident ({@link NextIncident}), {@code M} swaps the stats
 * panel to each man's count ({@link WatchMenTable}); a key line under the controls, a "why" tooltip on each control and
 * a "match engine" note under the clock.
 *
 * <p>Owned by the game screen, which draws it in place of its own stage while it is {@link #active()}; call every
 * method on the render thread.
 */
public final class MatchWatchView {

    /** Real time one frame may spend playing the rest of the match when skipping, seconds. */
    static final double SKIP_BUDGET_SECONDS = 0.025;
    /** MD-02d: least time the "minute N" card stays up when a jump skipped play, seconds (placeholder, D30) */
    static final double MINUTE_CARD_SECONDS = 1.2;
    /** MD-02d: ticks run ahead per call while jumping between clips (the frame budget still applies) */
    private static final int JUMP_CHUNK_TICKS = 64;
    /** events the reporter has a line for, kept at every level so a switch of the feed level reprints them */
    private static final int MAX_LINES = 400;
    private static final double[] SPEEDS = GameOptions.watchSpeeds();
    /** SET-QOL: the speed buttons (1x 2x 4x), kept in step with the keys; the last speed is saved for the next match */
    private ButtonGroup<VisTextButton> speedButtons;
    private double speed = GameOptions.DEFAULT_WATCH_SPEED;

    private final FuttoboruGameEngine.WatchSession session;
    private final Runnable onDone;
    private final EcsMatchEngine.Live live;
    private final Match match;
    private final Club homeClub;
    private final Club awayClub;
    private final MatchTickerText text;
    private final java.util.function.IntFunction<String> surnameOf;
    /** UX-D9a: the man a ref names (his player page), null when unknown */
    private final java.util.function.IntFunction<com.rndmodgames.futtoboru.data.Player> playerOf;
    /** UX-D9a: the page a clicked name opens once the screen has ended (run with the menu manager), null for none */
    private java.util.function.Consumer<com.rndmodgames.futtoboru.menu.MainMenuManager> pendingLink;
    /** saves the feed level the player picks (null in a game without preferences) */
    private final com.rndmodgames.PreferencesManager preferences;

    private final Stage stage;
    private final SpriteBatch batch;
    private final ViewFrame frame;
    /** CRAM-MATCH-UI: the camera shake switch is on and Reduce motion is off */
    private final boolean shakeAllowed;
    private final MatchViewer viewer;
    /** SND-05: the match's sound (cues to the game mixer); stopped in {@link #dispose()}. */
    private final MatchSounds sounds;

    private final VisLabel scoreLabel = new WrapLabel();
    private final VisLabel minuteLabel = new WrapLabel();
    private final VisLabel orderNote = new WrapLabel();
    private final VisLabel ordersTitle = new WrapLabel(LanguageModLoader.getValue("watch_orders"));
    /** U-20 lane C: the orders and the controls, dressed in the front-end theme ({@link #dressDock}) */
    private final VisTable dock = new VisTable();
    /** MATCH-UX-13: the scroll pane round the dock; the essentials fit it without scrolling */
    private VisScrollPane dockPane;
    /** the theme skin that dresses the dock; taken on the first frame (GL thread), given back in dispose */
    private com.rndmodgames.futtoboru.ui.shell.ShellSkin shellSkin;
    private boolean shellSkinTried;
    private final java.util.List<VisTextButton> ordersButtons = new java.util.ArrayList<>();
    private final java.util.List<MatchCommand.Kind> orderKinds = new java.util.ArrayList<>();
    private final java.util.List<Integer> orderArgs = new java.util.ArrayList<>();
    private final java.util.List<String> orderLabels = new java.util.ArrayList<>();
    /** TAC65-09: the Substitute button (hidden without a bench) and its picker, shown in the place of the orders */
    private final SubstitutePanel subPanel = new SubstitutePanel("ticker.ink", "ticker.ink.soft",
            new SubstitutePanel.Listener() {
                @Override
                public void picking(boolean open) {
                    showSubPicker(open);
                }

                @Override
                public void send(int slot, int benchPlace) {
                    substitute(slot, benchPlace);
                }

                @Override
                public void board() {
                    openSubBoard();
                }
            });
    /** TAC65-09: the dock's cell of the orders, which holds the substitute picker while it is open */
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<Actor> ordersCell;
    private VisTable ordersTable;
    /** MATCH-UX-2: the dock's one Orders button with the one-line summary; the orders themselves are in {@link #ordersPop} */
    private final VisTable ordersBar = new VisTable(true);
    private final VisTextButton ordersOpenButton = new VisTextButton(LanguageModLoader.getValue("watch_orders_button"));
    private final VisLabel ordersSummary = new WrapLabel();
    private final VisTable ordersPop = new VisTable();
    private final VisScrollPane ordersPopPane = new VisScrollPane(null);
    private boolean pausedBeforeOrders;
    /** TAC65-09: the manager's substitute order sent and not yet made or refused (null: none), and the log read */
    private MatchCommand pendingSub;
    private int pendingSubRead;
    private final Team managerSide;
    /** The newspaper "GOAL!" banner over the pitch (a view of the last goal event, never the simulation). */
    private final VisTable banner = new VisTable();
    private final VisLabel bannerTitle = new WrapLabel(LanguageModLoader.getValue("watch_goal_banner"));
    private final VisLabel bannerSub = new WrapLabel();
    /** E-21n: "Playing the rest of the match..." over the frozen pitch while skipping. */
    private final VisTable skipBox = new VisTable();
    /** D-10: the caption of the goal replay ("HOW THE GOAL CAME: Ross, 30 min."), a strip of newsprint at the foot */
    private final VisTable replayCard = new VisTable();
    private final VisLabel replayCaption = new WrapLabel();
    private String goalCaption = "";
    private final VisLabel skipLine = new WrapLabel(LanguageModLoader.getValue("watch_skip_playing"));
    /** F-21: the pre-match scene (card, walk-out, toss), view only; shown again on "Watch again". */
    private final PreMatchScene intro;
    private PreMatchCard introCard;
    /** ANIM-04: the full-time scene; set on the viewer when full time is seen, never before. */
    private PostMatchScene outro;
    private boolean outroStarted;
    /** ANIM-05: the half-time scene, whether it started, and whether the half-time panel waits for it to end. */
    private HalfTimeScene halfTime;
    private boolean halfTimeStarted;
    private boolean halfTimePanelPending;
    private final VisLabel tossLine = new WrapLabel();
    private final VisTable tossBox = new VisTable();
    /** ER66-09b: the shoot-out after a level tie (the recorded kicks), whether it was looked for, and its box. */
    private ShootoutScene shootout;
    private boolean shootoutChecked;
    /** FIX-ET-WATCH: the cup tie was handed to the record at the final whistle (once). */
    private boolean whistleRecorded;
    private java.util.List<String> shootoutNames = java.util.List.of();
    private final VisTable shootoutBox = new VisTable();
    private final VisLabel shootoutTitle = new WrapLabel();
    private final VisLabel shootoutScore = new WrapLabel();
    private final VisLabel shootoutKick = new WrapLabel();
    private final Futtoboru gameRef;
    private final VisTable lines = new VisTable();
    private final VisScrollPane scroll;
    private final VisTextButton pauseButton;
    private final VisTextButton skipButton;
    private final VisTextButton resultButton;
    private final VisTextButton replayButton;
    private final MatchStats.Tally tally;
    /** F-12: the half-time / full-time stats panel over the pitch; MD-02e: also at any moment. */
    private final VisTable statsPanel = new VisTable();
    /** MATCH-UX-1: what the stats panel holds; it sits in a scroll pane so the panel never outgrows the window over the pitch */
    private final VisTable statsContent = new VisTable();
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisScrollPane> statsCell;

    /** what the stats panel shows now: the break, full time, or the match so far (MD-02e) */
    enum StatsMode {
        HALF_TIME, FULL_TIME, LIVE
    }

    private StatsMode statsMode = StatsMode.LIVE;
    /** MD-02e: whether the match was paused before the live stats opened (closing them gives that back) */
    private boolean pausedBeforeStats;
    /** D-11: the menu Esc opens (the match is paused behind it), its page, and the pause state to give back */
    private final VisTable pauseMenu = new VisTable();
    private PauseMenu.Page menuPage = PauseMenu.Page.MAIN;
    private boolean pausedBeforeMenu;
    /** C-14: view seconds of hold left after a goal (the picture stands still; the simulation is not touched) */
    private double holdLeft;
    private final VisTextButton statsButton;
    /** MATCH-UX-4: the live team sheets over the pitch (key T) and the dock's button for them */
    private final TeamSheetsOverlay sheetsOverlay = new TeamSheetsOverlay();
    private final VisTextButton sheetsButton = new VisTextButton("");
    private long sheetsShownAt = -1;
    /** WATCH-QOL: runs on to the next goal, disputed goal, injury, sending-off or penalty (key N) */
    private final VisTextButton nextButton = new VisTextButton("");
    /** WATCH-QOL: the stats panel shows each man's count instead of the sides' (key M) */
    private boolean menView;
    /** WATCH-QOL: the part of the stats panel the swap rebuilds (the team talk under it keeps its choice) */
    private final VisTable statsBody = new VisTable();
    private final VisTextButton menButton = new VisTextButton("");
    /** ECS-CMD: the half-time panel shows the orders for the second half instead of the stats (key O) */
    private boolean ordersView;
    private final VisTextButton ordersButton = new VisTextButton("");
    /** ECS-CMD: the half-time orders panel while it is open, else null */
    private OrdersGrid halfOrders;
    /** ECS-CMD (D46): the judgement of the instruction in force, words and stars, under the dock's orders */
    private final VisTable orderJudgement = new VisTable();
    private int orderJudgementBand = -1;
    /** the open stats panel carries the half-time talk (the men's list gets less room) */
    private boolean statsTalks;
    /** WATCH-QOL: the engine this match is played on, under the clock */
    private final VisLabel engineNote = new WrapLabel();
    /** MATCH-UX-11: the keys overlay ("?" or F1), built from {@link KeysOverlay#BINDINGS} */
    private final VisTable keysOverlay = new VisTable();
    private boolean pausedBeforeKeys;
    /** MD-02b: cycles the name labels (key L) */
    private final VisTextButton labelsButton = new VisTextButton("");
    /** MD-02c: the feed level buttons key / extended / full, in MatchEventLevel order */
    /** MATCH-UX-3: the bar under the pitch */
    private TransportBar transportBar;
    private final VisTextButton highlightsButton = new VisTextButton("", UiTheme.style("button.toggle"));
    /** MD-02a: the scoreboard strip over the pitch */
    private final Scoreboard scoreboard;
    /** FUT-03 D-13: the match timeline under the scoreboard */
    private final MatchTimeline timeline;
    /** STAT-WIDGETS: the movable stat panels over the pitch, their saved layout and the button of their menu (key P) */
    private final StatPanelLayout panelLayout;
    private StatPanels panels;
    /** MATCH-UX-7: the headline over the pitch (the last key event, large, fading) */
    private final MatchHeadline headline = new MatchHeadline();
    private final VisLabel headlineLabel = new WrapLabel();
    /** MATCH-UX-10: the clips of the goals replayed so far, by the tick of the goal (the newest few) */
    private final java.util.LinkedHashMap<Long, ReplayBuffer> incidentClips = new java.util.LinkedHashMap<>();
    /** MATCH-UX-6: the thin stats strip under the timeline */
    private final StatsStrip strip;
    private final VisTextButton panelsButton = new VisTextButton("");
    private float panelsAge = 1f;
    /** the panels' refresh period, real seconds */
    static final float PANELS_REFRESH_SECONDS = 0.5f;
    private boolean halfTimeShown;
    private boolean fullTimeShown;
    /** what the strip holds, newest first: the reporter's events and (MD-02g) the captain's, trainer's, crowd's lines */
    private final java.util.ArrayDeque<Printed> printed = new java.util.ArrayDeque<>();
    /** MD-02g: the captain, the trainer and the crowd on the shown events */
    private final LiveVoices voices;
    /** ECS-REF-NAMES: the fixture's referee and umpires */
    private final MatchOfficials.Crew crew;
    /** MD-02g: the world's crowd, read (never written) for its mood; null without one */
    private final CrowdSystem crowd;
    /** MD-02g: orders of the match already passed to the captain */
    private int commandsRead;

    /** MD-02g: one entry of the strip: a reporter's event, or a voice's line. */
    record Printed(MatchEvent event, LiveVoices.Line voice) {
    }

    /** MD-02g: one row of the strip as drawn: minute, the voice's label key (null: the reporter), words, ink, heavy type. */
    record TickerRow(String minute, String labelKey, String text, String colour, boolean strong,
            long goalTick) {
    }

    /** The last ~20 s up to a goal, copied from the viewer's ring when the replay starts (E-21j). */
    private final ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
    /** Tick from which the automatic replay of the last goal starts (the goal plus 2 s), or -1. */
    private long autoReplayTick = -1;
    private boolean hasClip;
    private int eventsRead;
    /** MD-02d: what the pitch plays at the feed level: every tick at full, clips around the events at key/extended */
    private final ClipPlayback playback;
    private final ClipPlayback.Feed feed;
    /** MD-02d: the lead-in of a clip is playing from the recorded poses */
    private boolean leadInPlaying;
    private final ReplayBuffer leadInClip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
    /** MD-02d: the score before the latest tick (the lead-in up to a goal shows the score before it) */
    private int heldHome;
    private int heldAway;
    /** MD-02d: how long the "minute N" card has been up between clips */
    private double cardSeconds;
    private final VisTable minuteCard = new VisTable();
    private final VisLabel minuteCardLine = new WrapLabel();
    private boolean skipping;
    private boolean done;
    private boolean disposed;
    private double mood;
    private int viewWidth = -1;
    private int viewHeight = -1;
    /** the window size the stage was last laid out for (U-21) */
    private int laidOutWidth = -1;
    private int laidOutHeight = -1;
    /** TAC65-05: the match's season (start year) and anachronism option: which 1958-70 shapes are orders. */
    private final int orderSeason;
    private final boolean orderAnachronism;
    /** TAC65-06: the country (data id) the match is played in, for the shapes' country gates; null unknown. */
    private final String orderCountry;

    public MatchWatchView(Futtoboru game, FuttoboruGameEngine.WatchSession session, Runnable onDone) {
        this.session = session;
        this.onDone = onDone;
        this.gameRef = game;
        this.live = session.watched().live();
        this.tally = live.tally();
        this.match = session.prepared().match();
        this.homeClub = session.prepared().homeClub();
        this.awayClub = session.prepared().awayClub();
        this.managerSide = game.getCurrentGame().getCurrentClub() == awayClub ? Team.AWAY : Team.HOME;
        // CONT-12: the competition's own why when its rules allow no substitute (a UEFA cup tie of 1965-66)
        this.competitionSubWhy = com.rndmodgames.futtoboru.engine.team.Bench.competitionWhy(match,
                game.getCurrentGame());
        MatchFixture fixture = session.prepared().fixture();
        this.orderSeason = com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(
                fixture.kickOff() != null ? fixture.kickOff() : match.getMatchDateTime());
        this.orderAnachronism = fixture.anachronism();
        this.orderCountry = homeClub.getCountry() == null ? null : homeClub.getCountry().getDataId();
        this.surnameOf = ref -> MatchEvents.surname(game.getCurrentGame(), match, ref);
        this.playerOf = ref -> MatchEvents.player(game.getCurrentGame(), match, ref);
        this.text = new MatchTickerText(homeClub.getName(), awayClub.getName(),
                ref -> MatchEvents.surname(game.getCurrentGame(), match, ref));
        this.text.setLevel(GameOptions.feedLevel());
        this.playback = new ClipPlayback(text.level(), live.events().tickHz());
        this.feed = ClipPlayback.of(live);
        this.preferences = game.preferences;
        this.panelLayout = preferences == null || preferences.prefs == null ? new StatPanelLayout()
                : preferences.getStatPanels();
        Club mine = managerSide == Team.HOME ? homeClub : awayClub;
        this.voices = new LiveVoices(fixture.matchKey(), managerSide,
                MatchVoices.captainOf(match, mine, managerSide == Team.HOME), homeClub.getName(), surnameOf,
                live.events()::minuteOf, LanguageModLoader::getValue);
        // ECS-REF-NAMES: the fixture's officials (REF-01, a pure function of the fixture) named in the feed and over
        // the men on the pitch
        this.crew = MatchOfficials.of(match, homeClub, awayClub);
        this.text.officials(crew.referee().surname(), crew.homeUmpire().surname(), crew.awayUmpire().surname());
        this.text.linesmen(crew.linesmen()); // ERA-1891-VIEW: the referee on the field, two linesmen, from 1891-92
        this.text.neutral(crew.neutral());
        this.text.rivalry(com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(homeClub, awayClub)); // ARGMD-05
        this.voices.officials(crew, awayClub.getName());
        this.crowd = live.world().engine().getSystem(CrowdSystem.class);

        // the viewer: the engine's own world, the engine's own tick
        // PITCH-01a: the venue's own pitch is drawn (neutral venue included); PITCH-01b: the engine plays on that same
        // pitch (EcsMatchEngineAdapter.pitchOf), so the sim pitch set below is the drawn one and PitchMap is identity
        com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch groundPitch =
                com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter.pitchOf(fixture);
        PitchGeometry pitch = groundPitch.geometry();
        GraphicsQuality gfx = GraphicsQuality.load();
        frame = new ViewFrame(gfx);
        // CRAM-MATCH-UI: the Match settings (quality level, effect switches); Auto asks the renderer (G-1)
        java.util.function.UnaryOperator<String> saved = key -> preferences == null || preferences.prefs == null ? null
                : preferences.prefs.getString(key, null);
        Log.info(Log.UI_MATCH, "MatchWatchView", "picture quality " + MatchGraphics.apply(gfx, saved, glRenderer()));
        shakeAllowed = MatchGraphics.shakeAllowed(saved, ShellOptions.reducedMotion());
        frame.juice().setStrength(shakeAllowed ? 1.0 : 0.0); // C-14: the one setting that scales the juice to 0
        // FIX-SKYLINE: the ground's art (town behind it, pitch grain) is the ground's, the same on every visit
        frame.setSimPitch(new PitchGeometry(
                com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter.pitchParams(fixture)));
        frame.setPitch(pitch, com.rndmodgames.futtoboru.match.ecs.view.PitchStyles.of(groundPitch), com.rndmodgames.futtoboru.match.ecs.view.GroundSeed.of(
                com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match), match.getVenue(),
                id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGroundByDataId(id),
                homeClub.getStadium(), fixture.matchKey().hashCode()));
        // CROWD-MOMENTS: the same match always draws the same crowd; a cup final or semi-final ends in a pitch invasion
        frame.setCrowdSeed(fixture.matchKey().hashCode());
        // VFX-01: the same match always throws up the same mud, spray and breath
        frame.setVfxSeed(fixture.matchKey().hashCode() * 0x9E3779B97F4A7C15L + 21);
        frame.setCupClimax(com.rndmodgames.futtoboru.match.ecs.view.CrowdMoments.bigCupTie(match.getRound(),
                lastRoundOf(game.getCurrentGame(), match),
                com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match)));
        setTossEra(frame, homeClub, fixture.kickOff() != null ? fixture.kickOff() : match.getMatchDateTime());
        // FUT-03 D-15: goal nets from the era table (League clubs from 1891-92), none before
        java.time.LocalDateTime netDay = fixture.kickOff() != null ? fixture.kickOff() : match.getMatchDateTime();
        frame.setNets(netDay != null && com.rndmodgames.futtoboru.engine.era.EraRules.goalNets(netDay.toLocalDate(),
                fixture.competition(), com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(homeClub))); // POL-01 / ER65-01b: the fixture's competition (scoped read)
        // ERA-KIT: the kits of the match's own season (each club's nearest earlier kit, or the plain neutral kit)
        IndexActorSprites sprites = new IndexActorSprites(kitSeason(netDay), homeClub.getDataId(),
                awayClub.getDataId());
        Log.info(Log.UI_MATCH, "MatchWatchView", "kits " + sprites.kits().describe());
        frame.setSprites(sprites);
        // SPR-01: each man's look follows his player id (and age for grey hair), so he looks the same every match
        sprites.setRoster(new com.rndmodgames.futtoboru.match.ecs.view.ActorSprites.Roster() {
            private com.rndmodgames.futtoboru.data.Player man(int team, int slot) {
                return MatchEvents.player(game.getCurrentGame(), match, MatchEvent.ref(team, slot));
            }

            // DESK-ART: the same look source as the desk portrait (ui/gfx/ManLooks)
            @Override
            public long id(int team, int slot) {
                return com.rndmodgames.futtoboru.ui.gfx.ManLooks.id(man(team, slot));
            }

            @Override
            public int age(int team, int slot) {
                return match.getMatchDateTime() == null ? 0
                        : com.rndmodgames.futtoboru.ui.gfx.ManLooks.age(man(team, slot),
                                match.getMatchDateTime().getYear());
            }
        });
        frame.setLabelMode(GameOptions.labelMode());
        // E-21i / FUT-03 C-02: the daylight and the sun from the kick-off and the home club's town (NaN: northern
        // England); the pitch's compass bearing is not stored, so the view hashes one from the ground seed (placeholder)
        // STANDS-ALL: the ground's own place first (a cup tie on a neutral ground has its own sun), else the club's town
        var groundPlace = com.rndmodgames.futtoboru.match.ecs.view.GroundLocations.shared().forMatch(
                com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match), match.getVenue(),
                id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGroundByDataId(id),
                homeClub.getStadium());
        // VIEW-NIGHT: the pylons stand on a ground with the floodlight works built (ECO-14) once the country allows
        // lights; a neutral ground has none. An evening kick-off without lights is a schedule bug: report, never draw.
        java.time.LocalDateTime when = fixture.kickOff() != null ? fixture.kickOff() : match.getMatchDateTime();
        boolean lit = !com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match)
                && com.rndmodgames.futtoboru.match.ecs.view.NightLight.groundLit(homeClub, when);
        GroundSetting.daylight(frame, homeClub.getDataId(), when,
                groundPlace != null ? groundPlace.lat() : GroundPlaces.latitude(homeClub.getDataId()),
                groundPlace != null ? groundPlace.lon() : GroundPlaces.longitude(homeClub.getDataId()), lit);
        if (com.rndmodgames.futtoboru.match.ecs.view.NightLight.unlitNightMatch(when, frame.latitude(), frame.longitude(), lit)) {
            Log.warn(Log.UI_MATCH, "MatchWatchView", "VIEW-NIGHT: night kick-off " + when + " at " + homeClub.getName()
                    + " with no floodlights: a schedule bug, drawn as plain dusk");
        }
        // WEAR-01: the pitch's wear at kick-off, from the ground's turf state (view only: the sim's patches are unchanged)
        if (!com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match) && homeClub.getStadium() != null
                && homeClub.getStadium().getTurf() != null) {
            frame.setTurf(com.rndmodgames.futtoboru.engine.grounds.Turf.cells(homeClub.getStadium()));
        }
        batch = new SpriteBatch(4000);
        frame.setBatch(batch);
        viewer = new MatchViewer(live.world(), frame, new ViewerClock(live.world().tickSeconds()), this::step);
        viewer.setEventLog(live.events()); // SND-04b: whistles and crowd triggers for the cue tap
        sounds = MatchSounds.forMatch(orderSeason, frame.vfxSeed(), match.getRound() != null); // SND-05
        feedAtmosphere(frame, homeClub, lastRoundOf(game.getCurrentGame(), match));
        // SET-QOL: the match starts at the speed the player left the last one at
        speed = preferences == null || preferences.prefs == null ? GameOptions.DEFAULT_WATCH_SPEED
                : preferences.getWatchSpeed();
        viewer.setSpeed(speed);
        frame.juice().setSpeed(speed);
        frame.viewCamera().setWide(MatchGraphics.WIDE.equals(MatchGraphics.camera(saved.apply(MatchGraphics.prefKey(MatchGraphics.CAMERA)))));
        int magnification = MatchGraphics.magnification(saved.apply(MatchGraphics.prefKey(MatchGraphics.PIXEL_SIZE)));
        if (magnification > 0) {
            frame.viewCamera().setMagnification(magnification);
        }

        // the ticker column and the controls
        stage = new UiStage(UiScale.newViewport());
        pauseButton = new VisTextButton(LanguageModLoader.getValue("watch_pause"), UiTheme.style("button.toggle"));
        skipButton = new VisTextButton(LanguageModLoader.getValue("watch_skip"));
        resultButton = new VisTextButton(LanguageModLoader.getValue("watch_continue"));
        replayButton = new VisTextButton(LanguageModLoader.getValue("watch_replay"));
        replayButton.setDisabled(true);
        statsButton = new VisTextButton(LanguageModLoader.getValue("watch_stats"));
        tip(menButton, "watch_tip_men"); // WATCH-QOL: the stats panel's swap, sides or each man
        menButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggleMenView();
            }
        });
        tip(ordersButton, "watch_tip_orders_half"); // ECS-CMD: the half-time panel's orders for the second half
        ordersButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggleOrdersView();
            }
        });
        scroll = new VisScrollPane(lines);
        stage.addActor(buildLayout());
        // MD-02b: the chips show the shirts the pitch draws, after the kit-clash rule
        scoreboard = new Scoreboard(homeClub.getName(), Scoreboard.chipColour(sprites.shirtColour(0)),
                awayClub.getName(), Scoreboard.chipColour(sprites.shirtColour(1)));
        stage.addActor(scoreboard);
        timeline = new MatchTimeline(live.events()); // FUT-03 D-13: goals, cards, injuries and the interval under it
        stage.addActor(timeline);
        timeline.onPick(m -> replayIncident(m.tick()));
        strip = new StatsStrip();
        stage.addActor(strip);
        panels = new StatPanels(stage.getRoot(), panelLayout, this::savePanels, homeClub.getName(), awayClub.getName(),
                surnameOf);
        buildBanner();
        buildReplayCard();
        buildHeadline();
        buildMinuteCard();
        intro = buildIntro(game);
        statsPanel.setVisible(false);
        pauseMenu.setVisible(false);
        keysOverlay.setVisible(false);
        frame.setVoiceWords(LanguageModLoader::getValue); // B-19 V5: the speech lines' words
        frame.setNames(new ActorLabels.Names() {
            private final String[] surnames = new String[32];
            private final String[] positions = new String[32];
            private final boolean[] known = new boolean[32];

            @Override
            public String surname(int team, int slot) {
                load(team, slot);
                return surnames[team * 16 + slot];
            }

            @Override
            public String position(int team, int slot) {
                load(team, slot);
                return positions[team * 16 + slot];
            }

            private void load(int team, int slot) {
                int i = team * 16 + slot;
                if (known[i]) {
                    return;
                }
                known[i] = true;
                int ref = MatchEvent.ref(team, slot);
                surnames[i] = MatchEvents.surname(game.getCurrentGame(), match, ref);
                var p = MatchEvents.player(game.getCurrentGame(), match, ref);
                positions[i] = p == null || p.getPosition() == null ? null
                        : com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p, team == 0 ? homeClub : awayClub); // POS-c
            }

            @Override
            public String official(int official) { // ECS-REF-NAMES
                return OfficialLabels.name(crew, official, LanguageModLoader::getValue);
            }

            @Override
            public String officialRole(int official) {
                return OfficialLabels.role(crew, official, homeClub.getName(), awayClub.getName(),
                        LanguageModLoader::getValue);
            }
        });
        if (session.readOnly()) { // F-07: a match shown again keeps its saved orders; none can be given
            for (VisTextButton b : ordersButtons) {
                b.setDisabled(true);
            }
        }
        refreshOrders();
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        refreshScore();
        Log.info(Log.UI_MATCH, "MatchWatchView", "watching " + homeClub.getName() + " - " + awayClub.getName());
    }

    /** The GL renderer name for the software-renderer fallback (G-1); null without GL. */
    private static String glRenderer() {
        try {
            return Gdx.gl == null ? null : Gdx.gl.glGetString(com.badlogic.gdx.graphics.GL20.GL_RENDERER);
        } catch (RuntimeException noGl) {
            return null;
        }
    }

    /**
     * MATCH-UX-9, FIX-VIEW-CROWD: the gate the result records (a match shown again: its recorded attendance), never the
     * tickets sold so far that sit on the match before kick-off.
     */
    private int expectedGate(com.rndmodgames.futtoboru.system.SaveGame currentGame) {
        int n = session.gate();
        if (n <= 0) {
            n = com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.expectedGate(currentGame, match, homeClub);
        }
        return n > 0 ? n : CrowdSystem.DEFAULT_ATTENDANCE;
    }

    /** F-21: the pre-match scene from the engine's own decisions (kick-off side, ends, gate, ground). */
    private PreMatchScene buildIntro(Futtoboru game) {
        PreMatchScene scene = new PreMatchScene(frame.pitch(), live.firstHalfEnds(), live.kickingOff(),
                live.tossWinner());
        // E-21-CROWD: the tickets sold for this match over the ground's capacity decide how full the stands are
        int gate = expectedGate(game.getCurrentGame());
        frame.setCrowdSize(gate);
        frame.setCrowdNeutral(com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match));
        frame.setCrowdCapacity(com.rndmodgames.futtoboru.match.ecs.view.CrowdLayout.groundCapacity(
                com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match), match.getVenue(),
                id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGroundByDataId(id),
                homeClub.getStadium()));
        // STANDS-01: the ground's own stands (pavilion, covered stand, banks) from the view-side descriptor
        frame.setStands(com.rndmodgames.futtoboru.match.ecs.view.GroundStands.forMatch(
                com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match), match.getVenue(),
                id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGroundByDataId(id),
                homeClub.getStadium()));
        scene.setStands(frame.stands()); // POLISH-01: walk out from the ground's own pavilion
        outro = new PostMatchScene(frame.pitch());
        outro.setStands(frame.stands()); // ANIM-04: and off through it at full time
        halfTime = new HalfTimeScene(frame.pitch());
        halfTime.setStands(frame.stands()); // ANIM-05: the knots form beside the pavilion at the break
        String[] homeXi = new String[11];
        String[] awayXi = new String[11];
        for (int k = 0; k < 11; k++) {
            homeXi[k] = MatchEvents.surname(game.getCurrentGame(), match, MatchEvent.ref(Team.HOME.ordinal(), k));
            awayXi[k] = MatchEvents.surname(game.getCurrentGame(), match, MatchEvent.ref(Team.AWAY.ordinal(), k));
        }
        String ground = homeClub.getStadium() == null ? null : homeClub.getStadium().getName();
        String competition = HomeDashboard.competitionName(game.getCurrentGame(), match.getCompetitionId());
        introCard = new PreMatchCard(competition, ground, PreMatchText.attendance(gate),
                PreMatchText.ground(live.events().surface()), homeClub.getName(), awayClub.getName(), homeXi, awayXi);
        introCard.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        tossLine.setText(PreMatchText.toss(scene, homeClub.getName(), awayClub.getName()));
        tossLine.setFontScale(UiTheme.fontScale("subheading"));
        tossLine.setColor(UiTheme.color("ticker.ink"));
        tossBox.setBackground(tinted("ticker.paper"));
        tossBox.pad(UiTheme.space("sm"));
        tossBox.add(tossLine);
        tossBox.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        stage.addActor(introCard);
        stage.addActor(tossBox);
        viewer.setIntro(scene);
        return scene;
    }

    /** Ends the pre-match scene now (SPACE, a click, skipping the match). */
    public void skipIntro() {
        if (intro.active()) {
            intro.skip();
            Log.info(Log.UI_MATCH, "MatchWatchView", "pre-match scene skipped");
        }
    }

    /** ANIM-04: starts the full-time scene once, when the match is over and no replay is up; never after a skip. */
    private void startOutroIfDue() {
        if (outro == null || !outroDue(outroStarted, over(), skipping, viewer.replaying(), autoReplayTick >= 0)) {
            return;
        }
        if (!shootoutChecked) {
            shootoutChecked = true;
            startShootout();
        }
        if (shootoutActive()) {
            return; // ER66-09b: the full-time scene follows the kicks
        }
        outroStarted = true;
        viewer.setOutro(outro);
    }

    /**
     * ER66-09b: at the final whistle of a tie that may go to kicks the match is recorded now (the tie's resolver plays
     * any extra time and the shoot-out on their own streams), then the recorded kicks are shown on the pitch before the
     * full-time scene. A match watched again shows the kicks it keeps. Nothing is drawn here.
     */
    private void startShootout() {
        recordAtWhistleIfDue();
        if (!ShootoutPlan.has(match)) {
            return;
        }
        shootout = new ShootoutScene(frame.pitch(), ShootoutPlan.of(match, homeClub, awayClub));
        shootoutNames = ShootoutPlan.takerNames(match, homeClub, awayClub);
        String title = LanguageModLoader.getValue("er66_09b_title");
        if (Boolean.TRUE.equals(match.getExtraTime()) && match.getHomeGoals() != null) {
            title += "\n" + LanguageModLoader.format("er66_09b_extra_time", homeClub.getName(), match.getHomeGoals(),
                    match.getAwayGoals(), awayClub.getName());
        }
        shootoutTitle.setText(title);
        shootoutTitle.setFontScale(UiTheme.fontScale("subheading"));
        shootoutTitle.setColor(UiTheme.color("ticker.ink"));
        shootoutScore.setFontScale(UiTheme.fontScale("heading"));
        shootoutScore.setColor(UiTheme.color("ticker.ink"));
        shootoutKick.setColor(UiTheme.color("ticker.ink"));
        shootoutBox.setBackground(tinted("ticker.paper"));
        shootoutBox.pad(UiTheme.space("sm"));
        shootoutBox.add(shootoutTitle).center().row();
        shootoutBox.add(shootoutScore).center().row();
        shootoutBox.add(shootoutKick).center().row();
        shootoutBox.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        shootoutBox.setVisible(false);
        stage.addActor(shootoutBox);
        viewer.setShootout(shootout);
        Log.info(Log.UI_MATCH, "MatchWatchView", "shoot-out shown: " + match.getShootoutHome() + "-"
                + match.getShootoutAway() + " (" + shootout.kicks().size() + " kicks)");
    }

    /**
     * FIX-ET-WATCH: once at the final whistle (skipped to or played out), a cup tie is recorded now
     * ({@link FuttoboruGameEngine#recordAtWhistle}), so its extra time (and kicks) are on the match before the
     * scoreboard and the full-time panel show the result. A match watched again keeps its record already.
     */
    private void recordAtWhistleIfDue() {
        if (whistleRecorded || !over()) {
            return;
        }
        whistleRecorded = true;
        if (!session.readOnly() && gameRef != null && gameRef.getGameEngine() != null) {
            gameRef.getGameEngine().recordAtWhistle(session);
        }
    }

    /**
     * FIX-ET-WATCH: the score the screen shows: the ninety minutes' {@code home}-{@code away} while the match runs (or a
     * replay or lead-in is up), the recorded score after extra time once it is over and the record holds extra time.
     *
     * @return {home, away, 1 when after extra time else 0}
     */
    static int[] shownScore(Match match, int home, int away, boolean over) {
        int[] aet = over ? ExtraTimeScore.after(match, home, away) : null;
        return aet != null ? new int[] { aet[0], aet[1], 1 } : new int[] { home, away, 0 };
    }

    /** FIX-ET-WATCH: "Home 2 - 1 Away", with " (a.e.t.)" after extra time. */
    static String scoreLine(String homeName, int home, int away, String awayName, boolean aet) {
        String line = homeName + " " + home + " - " + away + " " + awayName;
        return aet ? line + " " + LanguageModLoader.getValue("fix_et_watch_aet_mark") : line;
    }

    /**
     * FIX-ET-WATCH: the full-time panel's extra-time card: the ninety minutes' score, extra time's own goals and the
     * score after extra time (extra time keeps no scorers: it is played after the match on the instant result); null
     * when the match had none.
     */
    static String extraTimeLine(Match match, int home90, int away90) {
        int[] et = ExtraTimeScore.goals(match, home90, away90);
        if (et == null) {
            return null;
        }
        return LanguageModLoader.format("fix_et_watch_summary", home90, away90, et[0], et[1], match.getHomeGoals(),
                match.getAwayGoals());
    }

    /**
     * CUP65-04: the extra time's scorers with their minutes ("Extra time: Smith 97', Jones 112'"), so the goals of
     * extra time add up to the score after it; null when the match had none or no goal is known.
     *
     * @param nameOf a man's surname by person id (null: unknown)
     */
    public static String extraTimeScorersLine(Match match, int home90, int away90,
            java.util.function.Function<Long, String> nameOf) {
        java.util.List<com.rndmodgames.futtoboru.engine.cup.ExtraTimeScorers.Goal> goals =
                com.rndmodgames.futtoboru.engine.cup.ExtraTimeScorers.of(match, home90, away90);
        if (goals.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (com.rndmodgames.futtoboru.engine.cup.ExtraTimeScorers.Goal g : goals) {
            String who = g.scorerId() != null ? nameOf.apply(g.scorerId()) : null;
            sb.append(sb.length() > 0 ? ", " : "")
                    .append(who != null ? who : LanguageModLoader.getValue("fix_cup65_et_own_goal")).append(' ')
                    .append(g.minute()).append('\'');
        }
        return LanguageModLoader.format("fix_cup65_et_scorers", sb.toString());
    }

    /** CUP65-04: a man of either club by person id, his surname */
    private String surnameOfPerson(Long personId) {
        for (com.rndmodgames.futtoboru.data.Club c : new com.rndmodgames.futtoboru.data.Club[] { homeClub, awayClub }) {
            for (com.rndmodgames.futtoboru.data.Player p : c != null && c.getPlayers() != null ? c.getPlayers()
                    : java.util.List.<com.rndmodgames.futtoboru.data.Player>of()) {
                if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                    String last = p.getPerson().getLastname();
                    return last != null && !last.isBlank() ? last.trim() : p.getPerson().getName();
                }
            }
        }
        return null;
    }

    /** ER66-09b: the running score and the last kick over the pitch while the kicks are shown. */
    private void layoutShootout() {
        boolean on = shootoutActive();
        shootoutBox.setVisible(on);
        if (!on) {
            return;
        }
        double t = shootout.time();
        int[] score = shootout.score(t);
        shootoutScore.setText(LanguageModLoader.format("er66_09b_score", homeClub.getName(), score[0], score[1],
                awayClub.getName()));
        shootoutKick.setText(kickLine(shootout.lastShown(t)));
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        float centre = (worldW - UiTheme.size("ticker.w")) / 2f;
        shootoutBox.pack();
        shootoutBox.setPosition(centre - shootoutBox.getWidth() / 2f, worldH * 0.80f - shootoutBox.getHeight() / 2f);
    }

    /** ER66-09b: the line of kick {@code i} ("Smith scores"), the skip hint before the first. */
    String kickLine(int i) {
        if (shootout == null || i < 0 || i >= shootout.kicks().size()) {
            return LanguageModLoader.getValue("er66_09b_skip_hint");
        }
        String who = i < shootoutNames.size() ? shootoutNames.get(i) : null;
        if (who == null) {
            who = LanguageModLoader.getValue("er66_09b_someone");
        }
        return switch (shootout.kicks().get(i).outcome()) {
            case SCORED -> LanguageModLoader.format("er66_09b_scored", who);
            case SAVED -> LanguageModLoader.format("er66_09b_saved", who);
            case MISSED -> LanguageModLoader.format("er66_09b_missed", who);
        };
    }

    /** ER66-09b: the kicks are being shown. */
    public boolean shootoutActive() {
        return shootout != null && shootout.active();
    }

    /** ER66-09b: the shown kicks (null when the match had none to show), for the tests. */
    public ShootoutScene shootout() {
        return shootout;
    }

    /** ER66-09b: ends the kicks now (Esc, SPACE, ENTER, a click); the full-time scene follows. */
    public void skipShootout() {
        if (shootout != null) {
            shootout.skip();
        }
    }

    /** ANIM-04: the scene starts once, at full time only, not over a replay (or one about to start) and never after a skip. */
    static boolean outroDue(boolean started, boolean over, boolean skipping, boolean replaying, boolean replayPending) {
        return !started && over && !skipping && !replaying && !replayPending;
    }

    /** ANIM-05: starts the half-time scene once, the tick the simulation turns the match about; live play only. */
    private void startHalfTimeIfDue() {
        if (halfTime == null || !halfTimeDue(halfTimeStarted, skipping, playback.phase() == ClipPlayback.Phase.LIVE)) {
            return;
        }
        halfTimeStarted = true;
        viewer.setHalfTime(halfTime);
    }

    /** ANIM-05: once, at the break, not while skipping and not while a clip is being run ahead. */
    public static boolean halfTimeDue(boolean started, boolean skipping, boolean live) {
        return !started && !skipping && live;
    }

    /** ANIM-05: ends the half-time scene now (Esc, SPACE, ENTER, a click, Skip). */
    public void skipHalfTime() {
        if (halfTime != null) {
            halfTime.skip();
        }
    }

    public boolean halfTimeActive() {
        return halfTime != null && halfTimeStarted && halfTime.active();
    }

    /** ANIM-04: ends the full-time scene now (Esc, SPACE, ENTER, a click, Skip). */
    public void skipOutro() {
        outroStarted = true;
        if (outro != null) {
            outro.skip();
        }
    }

    public boolean outroActive() {
        return outro != null && outroStarted && outro.active();
    }

    public boolean introActive() {
        return intro.active();
    }

    /** Keeps the card and the toss line over the pitch while the scene plays; hides them after. */
    private void layoutIntro() {
        boolean on = intro.active() && !skipping;
        introCard.setVisible(on && intro.cardAlpha() > 0);
        tossBox.setVisible(on && intro.tossShown());
        if (!on) {
            return;
        }
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        float centre = (worldW - UiTheme.size("ticker.w")) / 2f;
        introCard.getColor().a = (float) intro.cardAlpha();
        introCard.pack();
        introCard.setPosition(centre - introCard.getWidth() / 2f, worldH * 0.5f - introCard.getHeight() / 2f);
        tossBox.pack();
        tossBox.setPosition(centre - tossBox.getWidth() / 2f, worldH * 0.12f);
    }

    /** One simulation tick, the engine's own (events, goals) while the match is on. */
    private void step() {
        if (!live.finished()) {
            heldHome = live.homeGoals();
            heldAway = live.awayGoals();
            boolean wasSecond = live.inSecondHalf();
            live.tick();
            sampleCrowd();
            if (!wasSecond && live.inSecondHalf()) {
                startHalfTimeIfDue();
            }
            if (live.world().tickCount() % live.events().tickHz() == 0) {
                refreshOrders();
            }
        }
    }

    /** MD-02g: once a match second, the crowd's mood as the world has it, for the voices (read only). */
    private void sampleCrowd() {
        long t = live.world().tickCount();
        if (crowd != null && t % live.events().tickHz() == 0) {
            voices.crowd(t, crowd.homeMood(), crowd.maxEncroachment());
        }
    }

    // ---- layout ----------------------------------------------------------------------------------------------------

    private Actor buildLayout() {
        Table root = new Table();
        root.setFillParent(true);
        // MATCH-UX-3: the viewer shows through the top of the left cell, the transport bar sits under the pitch
        Table left = new Table();
        left.add().grow().row();
        left.add(transportBar()).growX().height(TransportBar.height());
        root.add(left).grow();
        root.add(buildColumn()).width(UiTheme.size("ticker.w")).growY();
        return root;
    }

    private VisTable buildColumn() {
        Drawable paper = tinted("ticker.paper");
        VisTable column = new VisTable();
        column.setBackground(paper);
        column.pad(UiTheme.space("sm"));

        VisLabel title = new WrapLabel(LanguageModLoader.getValue("watch_title"));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("ticker.ink"));
        column.add(title).center().padBottom(UiTheme.space("xs")).row();
        column.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        column.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("xs")).row();

        scoreLabel.setColor(UiTheme.color("ticker.ink"));
        scoreLabel.setFontScale(UiTheme.fontScale("subheading"));
        scoreLabel.setAlignment(Align.center);
        scoreLabel.setWrap(true);
        column.add(scoreLabel).growX().row();
        minuteLabel.setColor(UiTheme.color("ticker.ink.soft"));
        column.add(minuteLabel).center().row();
        dressEngineNote(engineNote, "ticker.ink.soft"); // WATCH-QOL
        column.add(engineNote).center().padBottom(UiTheme.space("xs")).row();
        column.add(rule()).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();

        lines.top().left();
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        // MATCH-UX-13: the commentary asks for no height of its own (its lines run to hundreds of px): it takes what the dock leaves
        column.add(scroll).grow().minHeight(UiTheme.size("col.short") * 3)
                .prefHeight(com.badlogic.gdx.scenes.scene2d.ui.Value.zero).row();

        column.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        // U-20 lane C: the orders and the controls sit in a dock; on a front-end theme it takes the theme's panel and
        // the theme's buttons and fonts (dressed every frame in render), the newsprint ticker above stays as it is
        ordersTable = orders();
        buildOrdersPop();
        ordersCell = fit(dock.add((Actor) ordersBar)).growX(); // MATCH-UX-2: one button, the grid pops out
        ordersCell.row();
        fit(dock.add(subPanel)).growX().padTop(UiTheme.space("xs")).row(); // TAC65-09
        boolean themed = themedDock();
        if (themed) {
            dock.add(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.hairline()).growX().height(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.HAIRLINE)
                .padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        } else {
            dock.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        }
        fit(dock.add(controls())).growX();
        if (themed) {
            dock.setBackground(VisUI.getSkin().newDrawable("white",
                    com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.panel()));
            dock.pad(UiTheme.space("xs"));
            ordersTitle.setColor(UiTheme.color("text.secondary"));
            orderNote.setColor(UiTheme.color("text.secondary"));
        }
        // MATCH-UX-1: the dock takes the column's width, never more; a window too short for it scrolls the dock
        dockPane = new VisScrollPane(dock);
        dockPane.setFadeScrollBars(false);
        dockPane.setScrollingDisabled(true, false);
        fit(column.add(dockPane)).growX().maxHeight(stage.getViewport().getWorldHeight() * 0.6f);
        return column;
    }

    /** WATCH-QOL: "Match engine: ECS (beta)" in small soft type, the why on hover */
    static VisLabel dressEngineNote(VisLabel note, String colour) {
        note.setText(LanguageModLoader.getValue("watch_engine_note"));
        note.setFontScale(UiTheme.fontScale("small"));
        note.setColor(UiTheme.color(colour));
        note.setAlignment(Align.center);
        return com.rndmodgames.futtoboru.ui.UiTooltips.tip(note, "watch_engine_tip");
    }

    /** WATCH-QOL: the tooltip key of each speed button (why pick it) */
    static String speedTipKey(double speed) {
        return speed >= 4 ? "watch_tip_speed_4" : speed >= 2 ? "watch_tip_speed_2" : "watch_tip_speed_1";
    }

    /** WATCH-QOL: the tooltip key of each feed level button */
    static String feedTipKey(MatchEventLevel level) {
        return "watch_tip_" + feedKey(level).substring("watch_".length());
    }

    /** WATCH-QOL: the words of the stats panel's swap button: to the men, or back to the sides */
    static String menButtonKey(boolean menView) {
        return menView ? "watch_men_sides" : "watch_men_each";
    }

    /** WATCH-QOL: the most the men's list may take of the window's height before it scrolls (the panel stays in it) */
    static float menPaneHeight(float worldH, float prefH, boolean talks) {
        float room = worldH * (talks ? 0.32f : 0.5f);
        return Math.max(0f, Math.min(prefH, room));
    }

    /** whether the controls dock takes the front-end theme (any theme but the classic one) */
    private static boolean themedDock() {
        try {
            return !com.rndmodgames.futtoboru.ui.shell.ShellTheme.current().isStock();
        } catch (RuntimeException noTheme) {
            return false;
        }
    }

    /** MATCH-UX-3: the transport bar: pause, speeds, highlights/full, next incident, skip (moved out of the dock) */
    private TransportBar transportBar() {
        pauseButton.setProgrammaticChangeEvents(false);
        pauseButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setPaused(pauseButton.isChecked());
            }
        });
        tip(pauseButton, "watch_tip_pause");
        ButtonGroup<VisTextButton> speeds = new ButtonGroup<>();
        for (final double s : SPEEDS) {
            final VisTextButton b = new VisTextButton((int) s + "x", UiTheme.style("button.toggle"));
            tip(b, speedTipKey(s));
            b.setProgrammaticChangeEvents(false);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    setSpeed(s);
                }
            });
            speeds.add(b);
        }
        speedButtons = speeds;
        speeds.getButtons().get(speedIndex(speed)).setChecked(true);
        highlightsButton.setProgrammaticChangeEvents(false);
        highlightsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setFeedLevel(TransportBar.toggled(text.level()));
            }
        });
        tip(highlightsButton, "watch_tip_transport_feed");
        refreshHighlights();
        skipButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                skip();
            }
        });
        nextButton.setText(LanguageModLoader.getValue("watch_next"));
        nextButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                nextIncident();
            }
        });
        tip(nextButton, "watch_tip_next");
        tip(skipButton, "watch_tip_skip");
        transportBar = new TransportBar(pauseButton, speeds.getButtons(), highlightsButton, nextButton, skipButton);
        return transportBar;
    }

    /** MATCH-UX-3: the toggle shows "Highlights" while only key moments print, "Full" for any other level */
    private void refreshHighlights() {
        boolean keyOnly = text.level() == MatchEventLevel.KEY;
        highlightsButton.setText(LanguageModLoader.getValue(TransportBar.highlightsKey(keyOnly)));
        highlightsButton.setChecked(keyOnly);
    }

    /** "watch_feed_key", "watch_feed_extended", "watch_feed_full" */
    static String feedKey(MatchEventLevel level) {
        return "watch_feed_" + level.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** MD-02c: the feed prints this level from now on, the lines already given reprinted; saved for the next match. */
    public void setFeedLevel(MatchEventLevel level) {
        text.setLevel(level);
        if (!skipping) { // MD-02d: the pitch follows from the next event
            playback.setLevel(text.level());
        }
        refreshHighlights();
        if (preferences != null) {
            preferences.updateFeedLevel(text.level());
        } else {
            GameOptions.setFeedLevel(text.level());
        }
        rebuildLines();
        Log.info(Log.UI_MATCH, "MatchWatchView", "feed level " + text.level());
    }

    /** MD-02b: the name labels on the pitch, ball carrier / every man / none (key L); remembered in the game options. */
    void cycleLabels() {
        LabelPass.Mode mode = frame.labelMode().next();
        frame.setLabelMode(mode);
        labelsButton.setText(labelsText(mode));
        if (preferences != null) {
            preferences.updateLabelMode(mode);
        } else {
            GameOptions.setLabelMode(mode);
        }
        Log.info(Log.UI_MATCH, "MatchWatchView", "labels " + mode);
    }

    /** "Names: ball (L)" */
    static String labelsText(LabelPass.Mode mode) {
        return LanguageModLoader.getValue(switch (mode) {
            case ALL -> "watch_labels_all";
            case OFF -> "watch_labels_off";
            default -> "watch_labels_ball";
        });
    }

    /** MATCH-UX-1: a dock cell that shares the column's width however long its words: it may shrink to nothing and grow to fill */
    static <C extends com.badlogic.gdx.scenes.scene2d.ui.Cell<?>> C fit(C cell) {
        cell.minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.zero).prefWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.zero);
        return cell;
    }

    /** MATCH-UX-1: orders per row; the column is 320 wide */
    static final int ORDER_COLUMNS = 3;

    /** F-01: the manager's orders for his side: shape, style and an instruction; they bite at the next dead ball. */
    private VisTable orders() {
        VisTable t = new VisTable(true);
        ordersTitle.setColor(UiTheme.color("ticker.ink"));
        t.add(ordersTitle).colspan(ORDER_COLUMNS).left().row();
        int n = 0;
        for (Shape shape : Shape.values()) {
            if (!OrderMenu.shapeOffered(shape, orderSeason, orderCountry, orderAnachronism)) {
                continue; // ERA-25: the W-M comes from the tactic; TAC65-05: a 1958-70 shape from its season
            }
            fit(t.add(orderButton(shape.label(), MatchCommand.Kind.SHAPE, shape.ordinal()))).growX().uniformX();
            if (++n % ORDER_COLUMNS == 0) {
                t.row();
            }
        }
        if (n % ORDER_COLUMNS != 0) {
            t.row();
        }
        fit(t.add(orderButton(LanguageModLoader.getValue("watch_style_dribbling"), MatchCommand.Kind.STYLE, TeamStyle.DRIBBLING.ordinal()))).colspan(2).growX();
        fit(t.add(orderButton(LanguageModLoader.getValue("watch_style_combination"), MatchCommand.Kind.STYLE, TeamStyle.COMBINATION.ordinal()))).growX().row();
        stepPanel = stepPanel();
        if (stepPanel != null) { // TAC66-14: the modern book orders any step the era offers, not the seven 1888 orders
            fit(t.add(stepPanel)).colspan(ORDER_COLUMNS).growX().row();
            orderNote.setWrap(true);
            orderNote.setColor(UiTheme.color("ticker.ink.soft"));
            fit(t.add(orderNote)).colspan(ORDER_COLUMNS).growX().row();
            fit(t.add(orderJudgement)).colspan(ORDER_COLUMNS).growX().left();
            return t;
        }
        TeamInstruction[] told = { TeamInstruction.PRESS, TeamInstruction.KEEP_TIGHT, TeamInstruction.WINGS,
                TeamInstruction.BACKS_UP, TeamInstruction.STAY_HOME, TeamInstruction.LONG_KICKS };
        String[] keys = { "watch_order_press", "watch_order_tight", "watch_order_wings", "watch_order_backs_up",
                "watch_order_stay_home", "watch_order_long" }; // B-17: the period orders follow the first three
        for (int i = 0; i < told.length; i++) {
            fit(t.add(orderButton(LanguageModLoader.getValue(keys[i]), MatchCommand.Kind.INSTRUCTION, told[i].ordinal()))).growX().uniformX();
            if (i % ORDER_COLUMNS == ORDER_COLUMNS - 1) {
                t.row();
            }
        }
        fit(t.add(orderButton(LanguageModLoader.getValue("watch_order_man"), MatchCommand.Kind.INSTRUCTION, TeamInstruction.MAN_FOR_MAN.ordinal()))).colspan(ORDER_COLUMNS).growX().row();
        orderNote.setWrap(true);
        orderNote.setColor(UiTheme.color("ticker.ink.soft"));
        fit(t.add(orderNote)).colspan(ORDER_COLUMNS).growX().row();
        fit(t.add(orderJudgement)).colspan(ORDER_COLUMNS).growX().left();
        return t;
    }

    /** TAC66-14: the dock's team instructions on the modern book, null on the classic one (the seven orders). */
    private StepOrdersPanel stepPanel;

    /** TAC66-14: the modern book's team instructions for the manager's side, null when the match offers no step. */
    private StepOrdersPanel stepPanel() {
        com.rndmodgames.futtoboru.match.ecs.ai.StepOrders table = live.stepOrders(managerSide);
        if (table.isEmpty()) {
            return null;
        }
        Club mine = managerSide == Team.HOME ? homeClub : awayClub;
        String country = mine.getCountry() == null ? orderCountry : mine.getCountry().getDataId();
        java.util.List<StepMenu.Row> rows = StepMenu.rows(orderSeason, country, orderAnachronism, table);
        return rows.isEmpty() ? null
                : new StepOrdersPanel(rows, "ticker.ink", "ticker.ink.soft",
                        code -> order(MatchCommand.Kind.STEP, code));
    }

    /** TAC66-14: the tactic on the manager's frozen sheet (the steps in force before any order), null when none. */
    private com.rndmodgames.futtoboru.data.Tactic sheetTactic() {
        com.rndmodgames.futtoboru.data.TeamSheet sheet = managerSide == Team.HOME ? match.getHomeSheet()
                : match.getAwaySheet();
        return sheet == null ? null : sheet.getTactic();
    }

    /** B-19 V9: the era's bench rule lets shape and style change only at the interval (1888: no touchline orders). */
    private boolean intervalOnly() {
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams vp = live.world().params().voice;
        return OrderMenu.intervalOnly(vp.enabled, vp.benchOrders);
    }

    /** ECS-CMD: the break, when every order is open: before the kick-off, the half-time scene and the half-time panel. */
    private boolean atBreak() {
        return live.ticksDone() == 0 || halfTimeActive()
                || statsPanel.isVisible() && statsMode == StatsMode.HALF_TIME;
    }

    /** B-19 V9: kept for the layout; the why and the era's interval note are attached by orderButton (ECS-CMD). */
    private static VisTextButton intervalTip(VisTextButton b) {
        return b;
    }

    private VisTextButton orderButton(String label, MatchCommand.Kind kind, int arg) {
        VisTextButton b = orderButton(label, () -> order(kind, arg));
        orderKinds.add(kind);
        orderArgs.add(arg);
        return com.rndmodgames.futtoboru.ui.UiTooltips.tipText(b, whyText(kind, arg, intervalOnly()));
    }

    /**
     * ECS-CMD: an order button's tooltip: what it makes the side do, and (B-19 V9) for a shape or style in an era whose
     * bench gives no orders in play, that it is open only at the interval.
     */
    static String whyText(MatchCommand.Kind kind, int arg, boolean intervalOnly) {
        String why = LanguageModLoader.getValue(OrderAdvice.whyKey(kind, arg));
        if (kind != MatchCommand.Kind.INSTRUCTION && intervalOnly) {
            why = why + "\n\n" + LanguageModLoader.getValue("watch_order_interval_tip");
        }
        return why;
    }

    private VisTextButton orderButton(String label, Runnable action) {
        VisTextButton b = new VisTextButton(label, UiTheme.style("button.toggle"));
        b.setProgrammaticChangeEvents(false);
        ordersButtons.add(b);
        orderLabels.add(label);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return b;
    }

    /** Gives an order to the manager's side now; it is logged on the match and takes effect at the next restart. */
    void order(MatchCommand.Kind kind, int arg) {
        if (live.finished() || skipping || session.readOnly()) {
            return;
        }
        live.order(managerSide, kind, arg);
        refreshOrders();
    }

    /** D-12: the order buttons show what is in force and what waits for the next restart, read from the engine. */
    void refreshOrders() {
        EcsMatchEngine.OrderState st = live.orderState(managerSide);
        boolean interval = intervalOnly();
        boolean atBreak = atBreak();
        for (int i = 0; i < ordersButtons.size() && i < orderKinds.size(); i++) {
            OrdersMarks.Mark m = OrdersMarks.mark(st, orderKinds.get(i), orderArgs.get(i));
            VisTextButton b = ordersButtons.get(i);
            b.setChecked(m != OrdersMarks.Mark.OFF);
            b.setText(m == OrdersMarks.Mark.WAITING ? orderLabels.get(i) + " ..." : orderLabels.get(i));
            // ECS-CMD: only the orders the era allows now (1888: shape and style at the break)
            b.setDisabled(session.readOnly() || !OrderMenu.open(orderKinds.get(i), interval, atBreak));
        }
        orderNote.setText(LanguageModLoader.getValue(OrdersMarks.noteKey(st, interval)));
        ordersSummary.setText(ordersSummaryLine());
        int instruction = st.pendingInstruction() >= 0 ? st.pendingInstruction() : st.instruction();
        int band = instruction < 0 ? OrderAdvice.NONE
                : OrderAdvice.band(MatchCommand.Kind.INSTRUCTION, instruction, goalDiff(), minuteNow());
        if (band != orderJudgementBand) {
            orderJudgementBand = band;
            orderJudgement.clearChildren();
            if (band > OrderAdvice.NONE) {
                VisLabel words = new WrapLabel(LanguageModLoader.format("watch_order_judged",
                        LanguageModLoader.getValue(OrderAdvice.wordKey(band))));
                words.setColor(UiTheme.color("ticker.ink.soft"));
                tip(words, "watch_order_judged_tip");
                orderJudgement.add(words).left().padRight(UiTheme.space("xs"));
                orderJudgement.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(OrderAdvice.stars(band)))
                        .left();
            }
        }
        if (halfOrders != null) {
            halfOrders.refresh(st);
        }
        if (stepPanel != null) {
            stepPanel.refresh(live.stepsOrdered(managerSide), sheetTactic(), session.readOnly() || live.finished());
        }
        refreshSubstitute();
    }

    /** TAC65-09: the Substitute button read again from the live match (the referee's own check). */
    private void refreshSubstitute() {
        if (session.readOnly() || live.finished()) {
            subPanel.refresh(SubstituteMenu.HIDDEN, null);
            return;
        }
        if (pendingSub != null) {
            MatchEventLog log = live.events();
            for (; pendingSubRead < log.size(); pendingSubRead++) {
                MatchEventType type = log.type(pendingSubRead);
                if ((type == MatchEventType.SUBSTITUTION || type == MatchEventType.SUB_REFUSED)
                        && log.get(pendingSubRead).side() == managerSide) {
                    pendingSub = null;
                    break;
                }
            }
        }
        int team = managerSide.ordinal();
        SubstituteMenu.State st = SubstituteMenu.of(live, managerSide,
                slot -> surnameOf.apply(MatchEvent.ref(team, slot)), this::benchName);
        // MATCH-UX-5: "Substitute used/allowed" from the era's laws; no substitute allowed: greyed with the why (1888 too)
        com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem subs = live.substitutes();
        SubCount count = SubCount.of(live.world().params().rules, subs == null ? 0 : subs.used(managerSide),
                competitionSubWhy());
        subPanel.setCount(count);
        st = SubstituteMenu.competition(st, count.any() ? competitionSubWhy() : count.why()); // CONT-12: greyed with the why
        if (pendingSub != null && !st.off().stream().anyMatch(m -> m.index() == pendingSub.subSlot())) {
            pendingSub = null; // the man named has left the field
        }
        subPanel.refresh(st, pendingSub != null ? "watch_sub_waiting" : null);
    }

    /** CONT-12: the competition's why line when its own rules allow no substitute, else null. */
    private String competitionSubWhy() {
        return competitionSubWhy;
    }

    private final String competitionSubWhy;

    /** TAC65-09: the surname of the manager's bench man at {@code place} (the frozen sheet's bench order). */
    private String benchName(int place) {
        return benchSurname(managerSide, place);
    }

    /** MATCH-UX-4: the surname of {@code side}'s bench man at {@code place} */
    private String benchSurname(Team side, int place) {
        com.rndmodgames.futtoboru.data.TeamSheet sheet = side == Team.HOME ? match.getHomeSheet()
                : match.getAwaySheet();
        Club club = side == Team.HOME ? homeClub : awayClub;
        java.util.List<Long> bench = sheet == null ? null : sheet.getBench();
        Long id = bench != null && place >= 0 && place < bench.size() ? bench.get(place) : null;
        if (id == null || club == null || club.getPlayers() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
            if (p != null && id.equals(p.getId())) {
                return MatchVoices.surname(p);
            }
        }
        return null;
    }

    /** TAC65-09: the substitute picker takes the place of the orders while it is open. */
    private void showSubPicker(boolean open) {
        if (ordersCell != null) {
            ordersCell.setActor(open ? subPanel.picker() : ordersBar);
            dock.invalidateHierarchy();
        }
    }

    /** TAC65-09: the manager's substitute order, on the logged path; made at the next dead ball the laws allow. */
    void substitute(int slot, int benchPlace) {
        if (skipping || session.readOnly()) {
            return;
        }
        MatchCommand c = SubstituteMenu.send(live, managerSide, slot, benchPlace);
        if (c != null) {
            pendingSub = c;
            pendingSubRead = live.events().size();
            Log.info(Log.UI_MATCH, "MatchWatchView", "substitute order slot " + slot + " bench " + benchPlace);
        }
        refreshSubstitute();
    }

    /** ECS-CMD: the manager's side's goals less the other side's. */
    private int goalDiff() {
        int diff = live.homeGoals() - live.awayGoals();
        return managerSide == Team.HOME ? diff : -diff;
    }

    /** ECS-CMD: the match minute on 90 (45 at the interval), for the orders' judgement. */
    private double minuteNow() {
        long halfTicks = (long) live.input().halfMinutes() * 60L * live.events().tickHz();
        return com.rndmodgames.futtoboru.match.ecs.ai.Captain.minute(live.ticksDone(), halfTicks);
    }

    /** ECS-CMD: an order from the half-time panel, on the same logged path as the dock's. */
    private void orderChoice(OrderMenu.Choice c) {
        order(c.kind(), c.arg());
        Log.info(Log.UI_MATCH, "MatchWatchView", "half-time order " + c.kind() + " " + c.arg());
    }

    private VisTable controls() {
        VisTable controls = new VisTable(true);
        replayButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggleReplay();
            }
        });
        fit(controls.add(tip(replayButton, "watch_tip_replay"))).growX().uniformX();
        statsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggleStats();
            }
        });
        fit(controls.add(tip(statsButton, "watch_tip_stats"))).growX().uniformX().row();
        sheetsButton.setText(LanguageModLoader.getValue("watch_sheets_button")); // MATCH-UX-4
        sheetsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggleSheets();
            }
        });
        fit(controls.add(tip(sheetsButton, "watch_tip_sheets"))).growX().uniformX();
        labelsButton.setText(labelsText(frame.labelMode()));
        labelsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                cycleLabels();
            }
        });
        fit(controls.add(tip(labelsButton, "watch_tip_labels"))).growX().uniformX().row();
        panelsButton.setText(LanguageModLoader.getValue("watch_panels"));
        panelsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                panels.toggleMenu();
            }
        });
        fit(controls.add(tip(panelsButton, "watch_tip_panels"))).growX().uniformX();
        resultButton.setVisible(false);
        resultButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                finish();
            }
        });
        fit(controls.add(tip(resultButton, "tip_ux_watch_result"))).growX().uniformX().row();
        return controls;
    }

    private static <T extends Actor> T tip(T target, String key) {
        return com.rndmodgames.futtoboru.ui.UiTooltips.tip(target, key);
    }

    private void buildBanner() {
        banner.setBackground(tinted("ticker.paper"));
        banner.pad(UiTheme.space("md"));
        bannerTitle.setFontScale(UiTheme.fontScale("display") * 1.6f);
        bannerTitle.setColor(UiTheme.color("ticker.goal"));
        bannerSub.setColor(UiTheme.color("ticker.ink"));
        bannerSub.setFontScale(UiTheme.fontScale("subheading"));
        banner.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        banner.add(bannerTitle).center().padTop(UiTheme.space("xs")).row();
        banner.add(bannerSub).center().padBottom(UiTheme.space("xs")).row();
        banner.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy"));
        banner.setVisible(false);
        banner.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        stage.addActor(banner);
        // E-21n: the "playing the rest" line over the frozen pitch while skipping
        skipLine.setFontScale(UiTheme.fontScale("subheading"));
        skipLine.setColor(UiTheme.color("ticker.ink"));
        skipBox.setBackground(tinted("ticker.paper"));
        skipBox.pad(UiTheme.space("sm"));
        skipBox.add(skipLine);
        skipBox.setVisible(false);
        skipBox.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        stage.addActor(skipBox);
    }

    private void buildReplayCard() {
        replayCaption.setFontScale(UiTheme.fontScale("subheading"));
        replayCaption.setColor(UiTheme.color("ticker.ink"));
        replayCard.setBackground(tinted("ticker.paper"));
        replayCard.pad(UiTheme.space("xs"));
        replayCard.add(replayCaption);
        replayCard.setVisible(false);
        replayCard.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        stage.addActor(replayCard);
    }

    /** D-10: the caption is up while a goal replay (not a lead-in clip) is on screen. */
    static boolean showsReplayCaption(boolean replaying, boolean leadInPlaying, String caption) {
        return replaying && !leadInPlaying && caption != null && !caption.isEmpty();
    }

    /** D-10: the caption of the goal replay, centred at the foot of the pitch. */
    private void layoutReplayCard() {
        boolean on = showsReplayCaption(viewer.replaying(), leadInPlaying, goalCaption);
        replayCard.setVisible(on);
        if (!on) {
            return;
        }
        replayCaption.setText(goalCaption);
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        replayCard.pack();
        replayCard.setPosition(Math.round((worldW - UiTheme.size("ticker.w")) / 2f - replayCard.getWidth() / 2f),
                Math.round(worldH * 0.09f));
    }

    /** D-10: the caption text of a goal; an own goal names no scorer. */
    static String goalCaptionText(String surname, int minute) {
        return surname == null ? LanguageModLoader.format("watch_replay_caption_own", minute)
                : LanguageModLoader.format("watch_replay_caption", surname, minute);
    }

    /** E-21n: shows the skip line, centred over the pitch, while the rest of the match is being played. */
    private void layoutSkipLine() {
        boolean on = showsSkipLine(skipping, live.finished());
        skipBox.setVisible(on);
        if (!on) {
            return;
        }
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        skipBox.pack();
        skipBox.setPosition((worldW - UiTheme.size("ticker.w")) / 2f - skipBox.getWidth() / 2f,
                worldH * 0.5f - skipBox.getHeight() / 2f);
    }

    /** MD-02d: the "minute N" card shown over the frozen pitch while the clock jumps on between two clips. */
    private void buildMinuteCard() {
        minuteCardLine.setFontScale(UiTheme.fontScale("heading"));
        minuteCardLine.setColor(UiTheme.color("ticker.ink"));
        minuteCard.setBackground(tinted("ticker.paper"));
        minuteCard.pad(UiTheme.space("sm"));
        minuteCard.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        minuteCard.add(minuteCardLine).center().pad(UiTheme.space("xs")).row();
        minuteCard.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy"));
        minuteCard.setVisible(false);
        minuteCard.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        stage.addActor(minuteCard);
    }

    /** MD-02d: shows the card, centred over the pitch, while the clock jumps on between clips. */
    private void layoutMinuteCard() {
        ClipPlayback.Phase phase = playback.phase();
        boolean on = showsMinuteCard(phase, leadInPlaying, skipping, playback.cardDue(live.world().tickCount()));
        minuteCard.setVisible(on);
        if (!on) {
            return;
        }
        long tick = phase == ClipPlayback.Phase.JUMP ? live.world().tickCount() : playback.resumeTick();
        minuteCardLine.setText(minuteCardText(live.events().minuteOf(tick)));
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        minuteCard.pack();
        minuteCard.setPosition(Math.round(minuteCardX(worldW, minuteCard.getWidth())),
                Math.round(worldH * 0.5f - minuteCard.getHeight() / 2f));
    }

    /**
     * MD-02d: the card is up while the world is run ahead past a lead-in's length (play really is skipped) and while
     * it holds before the next lead-in; never while skipping to the result or once the lead-in plays.
     */
    static boolean showsMinuteCard(ClipPlayback.Phase phase, boolean leadInPlaying, boolean skipping, boolean due) {
        if (skipping || !due) {
            return false;
        }
        return phase == ClipPlayback.Phase.JUMP || phase == ClipPlayback.Phase.LEAD_IN && !leadInPlaying;
    }

    /** "Minute 63" */
    static String minuteCardText(int minute) {
        return LanguageModLoader.format("watch_minute_card", minute);
    }

    /** MD-02d: the card's left edge, centred over the pitch like the strip, never off its left side. */
    static float minuteCardX(float worldW, float cardW) {
        return scoreboardX(worldW, cardW);
    }

    /**
     * MD-02d: between clips (key and extended), runs the world ahead within the frame budget until the next event of
     * the level, holds the "minute N" card for its least time, then starts the lead-in from the recorded poses.
     *
     * @return true while the pitch is held frozen (jumping or holding the card)
     */
    private boolean advancePlayback(float delta) {
        ClipPlayback.Phase phase = playback.phase();
        if (phase == ClipPlayback.Phase.LIVE || phase == ClipPlayback.Phase.LEAD_IN && leadInPlaying) {
            cardSeconds = 0;
            return false;
        }
        if (intro.active() || viewer.paused()) {
            return true;
        }
        cardSeconds += delta;
        if (phase == ClipPlayback.Phase.JUMP) {
            autoReplayTick = -1;
            long start = System.nanoTime();
            while (playback.phase() == ClipPlayback.Phase.JUMP
                    && (System.nanoTime() - start) / 1e9 < SKIP_BUDGET_SECONDS) {
                viewer.runAhead(JUMP_CHUNK_TICKS, () -> playback.afterJumpTick(feed));
            }
            phase = playback.phase();
        }
        if (phase == ClipPlayback.Phase.LEAD_IN
                && leadInReady(playback.cardDue(live.world().tickCount()), cardSeconds)) {
            leadInClip.copyLast(viewer.recorder(), playback.leadIn());
            viewer.startReplay(leadInClip, true);
            leadInPlaying = viewer.replaying();
            if (!leadInPlaying) {
                playback.leadInDone();
            }
            cardSeconds = 0;
            return false;
        }
        return phase != ClipPlayback.Phase.LIVE;
    }

    /** MD-02d: the lead-in starts at once, or once the card (shown when play was skipped) has been up long enough. */
    static boolean leadInReady(boolean cardShown, double cardSeconds) {
        return !cardShown || cardSeconds >= MINUTE_CARD_SECONDS;
    }

    /** MD-02d: the match is over for the screen: full time reached and no lead-in up to it still to show. */
    private boolean over() {
        return live.finished() && playback.phase() != ClipPlayback.Phase.LEAD_IN;
    }

    /** E-21n: the skip line shows from "Skip to result" until the match is over (then the result panel comes up). */
    static boolean showsSkipLine(boolean skipping, boolean finished) {
        return skipping && !finished;
    }

    /**
     * E-21n: seconds the viewer advances this frame: none while skipping (the pitch is redrawn frozen, the clock and
     * animations stand still while the rest is played), else the frame time capped at 0.1 s.
     */
    static double viewerFrameSeconds(boolean skipping, float delta) {
        return skipping ? 0.0 : Math.min(0.1f, delta);
    }

    /** Fades the banner with the goal moment and keeps it centred over the pitch, a little crooked like a handbill. */
    private void updateBanner() {
        double alpha = frame.moment().bannerAlpha(frame.viewSeconds());
        banner.setVisible(alpha > 0);
        if (alpha <= 0) {
            return;
        }
        banner.getColor().a = (float) alpha;
        banner.pack();
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        banner.setOrigin(Align.center);
        banner.setRotation(-3f);
        banner.setPosition((worldW - UiTheme.size("ticker.w")) / 2f - banner.getWidth() / 2f,
                worldH * 0.62f - banner.getHeight() / 2f);
    }

    private Drawable tinted(String colorToken) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(colorToken));
    }

    private Image rule() {
        Image rule = new Image(tinted("ticker.ink"));
        return rule;
    }

    // ---- controls --------------------------------------------------------------------------------------------------

    public void setPaused(boolean paused) {
        viewer.setPaused(paused);
        pauseButton.setProgrammaticChangeEvents(false);
        pauseButton.setChecked(paused);
        pauseButton.setText(LanguageModLoader.getValue(paused ? "watch_resume" : "watch_pause"));
    }

    /** a speed of {@link GameOptions#watchSpeeds()}: in use at once, shown on the buttons, saved for the next match */
    public void setSpeed(double speed) {
        this.speed = speed;
        viewer.setSpeed(speed);
        frame.juice().setSpeed(speed);
        if (speedButtons != null) {
            speedButtons.getButtons().get(speedIndex(speed)).setChecked(true);
        }
        if (preferences != null && preferences.prefs != null) {
            preferences.updateWatchSpeed(speed);
        }
    }

    /** @return the speed in use (1, 2 or 4) */
    public double speed() {
        return speed;
    }

    /** the button of a speed; 1x for one not offered */
    static int speedIndex(double speed) {
        for (int i = 0; i < SPEEDS.length; i++) {
            if (SPEEDS[i] == speed) {
                return i;
            }
        }
        return 0;
    }

    /** Plays the rest of the match at once (a few ms of each frame, not drawn) and goes to the result. */
    public void skip() {
        if (done) {
            return;
        }
        skipIntro();
        pauseMenu.setVisible(false);
        keysOverlay.setVisible(false);
        holdLeft = 0;
        skipOutro();
        skipHalfTime();
        halfTimePanelPending = false;
        skipping = true;
        sounds.skipToEnd(); // SND-05: what sounds stops, one full-time whistle
        stopReplay();
        // MD-02d: no more clips; the pitch stays frozen while the rest is played
        playback.setLevel(MatchEventLevel.FULL);
        leadInPlaying = false;
        playback.leadInDone();
        if (statsPanel.isVisible() && statsMode == StatsMode.LIVE) {
            statsPanel.setVisible(false);
        }
        viewer.setPaused(false);
        skipButton.setDisabled(true);
        pauseButton.setDisabled(true);
        statsButton.setDisabled(true);
        nextButton.setDisabled(true);
    }

    /** WATCH-QOL: whether the jump to the next incident may start now */
    private boolean canJumpNow() {
        return NextIncident.canJump(intro.active(), skipping, over(), viewer.replaying(), playback.phase(),
                statsPanel.isVisible() || pauseMenu.isVisible() || keysOverlay.isVisible() || ordersPop.isVisible()
                        || halfTimeActive() || outroActive());
    }

    /**
     * WATCH-QOL: runs the match on, not drawn, to the next goal, disputed goal, injury, sending-off or penalty and
     * shows its lead-up (the button, key N). The match is ticked as always, so it is the same match; play resumes.
     */
    public void nextIncident() {
        if (done || !canJumpNow()) {
            return;
        }
        if (playback.jumpToIncident(feed)) {
            autoReplayTick = -1;
            holdLeft = 0;
            if (viewer.paused()) {
                setPaused(false);
            }
            Log.info(Log.UI_MATCH, "MatchWatchView", "jump to the next incident from tick " + live.world().tickCount());
        }
    }

    /** Shows the clip of the last goal (the button, key R); while it plays, ends it. */
    public void toggleReplay() {
        autoReplayTick = -1;
        if (viewer.replaying()) {
            stopReplay();
        } else if (hasClip && !skipping && !done && playback.phase() == ClipPlayback.Phase.LIVE) {
            startReplay(false);
        }
    }

    public boolean replaying() {
        return viewer.replaying();
    }

    private void startReplay(boolean fresh) {
        if (fresh) {
            clip.copyLast(viewer.recorder(), ReplayPlate.ticks(live.world().tickSeconds()));
            hasClip = true;
        }
        if (fresh && lastGoalTick != Long.MIN_VALUE) {
            ReplayBuffer keep = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
            keep.copyFrom(clip);
            incidentClips.put(lastGoalTick, keep);
            while (incidentClips.size() > MAX_INCIDENT_CLIPS) {
                incidentClips.remove(incidentClips.keySet().iterator().next());
            }
        }
        viewer.startGoalReplay(clip, ReplayPlate.speed(ShellOptions.reducedMotion()));
        refreshReplayButton();
    }

    private static final int MAX_INCIDENT_CLIPS = 8;
    /** MATCH-UX-10: the replay of an incident starts this long (match ticks) before it */
    private static final long INCIDENT_LEAD_TICKS = 3L * 30;

    /**
     * MATCH-UX-10: replays the incident of {@code tick} (a click on a timeline mark): the clip kept for that goal, or
     * the live recorder when the incident is still in its last 20 s. Same gate as the R key; the clock stays.
     * Returns whether a replay started.
     */
    public boolean replayIncident(long tick) {
        if (tick < 0 || skipping || done || intro.active() || playback.phase() != ClipPlayback.Phase.LIVE) {
            return false;
        }
        autoReplayTick = -1;
        if (viewer.replaying()) {
            stopReplay();
        }
        ReplayBuffer source = incidentClips.get(tick);
        if (source != null) {
            clip.copyFrom(source);
        } else {
            ReplayBuffer rec = viewer.recorder();
            if (rec.size() < 2 || rec.tickAt(0) > tick) {
                return false; // gone from the ring and never kept
            }
            clip.copyLast(rec, rec.size());
        }
        hasClip = true;
        viewer.startGoalReplay(clip, ReplayPlate.speed(ShellOptions.reducedMotion()));
        if (!viewer.replaying()) {
            return false;
        }
        viewer.seekReplay(tick, INCIDENT_LEAD_TICKS);
        timeline.select(tick);
        refreshReplayButton();
        return true;
    }

    /** MATCH-UX-7: the large line over the pitch, under the strip; ink on newsprint like the other plates */
    private void buildHeadline() {
        headlineLabel.setFontScale(UiTheme.fontScale("display"));
        headlineLabel.setColor(UiTheme.color("ticker.goal"));
        headlineLabel.setAlignment(com.badlogic.gdx.utils.Align.center);
        headlineLabel.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        headlineLabel.setVisible(false);
        stage.addActor(headlineLabel);
    }

    /** MATCH-UX-7: where the headline is: centred on the pitch, under the stats strip, never over the scoreboard. */
    private void layoutHeadline() {
        double now = shownTickLimit() * live.world().tickSeconds();
        float a = headline.alpha(now);
        boolean on = a > 0f && !skipping && !intro.active() && !statsPanel.isVisible() && !viewer.replaying();
        headlineLabel.setVisible(on);
        if (!on) {
            return;
        }
        float worldW = stage.getViewport().getWorldWidth();
        float maxW = Math.max(40f, Math.min(scoreboard.getWidth(), pitchWidth(worldW)));
        headlineLabel.setText(headline.text());
        headlineLabel.setWidth(maxW);
        headlineLabel.pack();
        headlineLabel.setWidth(maxW);
        headlineLabel.setHeight(headlineLabel.getPrefHeight());
        headlineLabel.getColor().a = a;
        headlineLabel.setPosition(Math.round(scoreboardX(worldW, maxW)),
                Math.round(strip.getY() - headlineLabel.getHeight() - UiTheme.space("sm")));
    }

    private void stopReplay() {
        viewer.stopReplay();
        refreshReplayButton();
    }

    private void refreshReplayButton() {
        replayButton.setDisabled(!hasClip);
        replayButton.setText(LanguageModLoader.getValue(viewer.replaying() ? "watch_replay_skip" : "watch_replay"));
    }

    public boolean skipping() {
        return skipping;
    }

    public boolean finished() {
        return live.finished();
    }

    public boolean active() {
        return !done;
    }

    /** Ends the screen: the match is recorded (the engine's outcome) and the result screen opens. */
    public void finish() {
        if (done || !over()) {
            return;
        }
        done = true;
        onDone.run();
    }

    /** Input of the screen (the stage and its keys); the game screen sets it while the screen is active. */
    public InputProcessor input() {
        InputMultiplexer in = new InputMultiplexer();
        in.addProcessor(stage);
        in.addProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (intro.active()) {
                    skipIntro(); // a click anywhere off the buttons
                    return true;
                }
                if (shootoutActive()) {
                    skipShootout();
                    return true;
                }
                if (outroActive()) {
                    skipOutro();
                    return true;
                }
                if (halfTimeActive()) {
                    skipHalfTime();
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (shootoutActive() && (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER
                        || keycode == Input.Keys.ESCAPE)) {
                    skipShootout();
                    return true;
                }
                if (outroActive() && (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER
                        || keycode == Input.Keys.ESCAPE)) {
                    skipOutro();
                    return true;
                }
                if (halfTimeActive() && (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER
                        || keycode == Input.Keys.ESCAPE)) {
                    skipHalfTime();
                    return true;
                }
                if (ordersPop.isVisible()) { // MATCH-UX-2: Esc or O closes the orders, the other keys wait
                    if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.O) {
                        closeOrders();
                    }
                    return true;
                }
                if (keysOverlay.isVisible()) { // MATCH-UX-11: Esc or F1 closes it, the other keys wait
                    if (keycode == Input.Keys.ESCAPE || KeysOverlay.isToggleKey(keycode)) {
                        closeKeys();
                    }
                    return true;
                }
                if (KeysOverlay.isToggleKey(keycode) && !over()) {
                    openKeys();
                    return true;
                }
                if (over()) {
                    return false;
                }
                if (intro.active() && (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER)) {
                    skipIntro();
                    return true;
                }
                if (pauseMenu.isVisible()) {
                    String id = PauseMenu.idForKey(menuPage, keycode);
                    if (id != null) {
                        pressMenu(id);
                    }
                    return true;
                }
                if (statsPanel.isVisible()) {
                    if (keycode == Input.Keys.M) { // WATCH-QOL: the sides or each man
                        toggleMenView();
                        return true;
                    }
                    if (keycode == Input.Keys.O) { // ECS-CMD: the orders for the second half
                        toggleOrdersView();
                        return true;
                    }
                    if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER
                            || (keycode == Input.Keys.S || keycode == Input.Keys.ESCAPE) && statsMode == StatsMode.LIVE) {
                        closeStats();
                    }
                    return true;
                }
                switch (keycode) {
                case Input.Keys.SPACE:
                    if (!skipping) {
                        setPaused(!viewer.paused());
                    }
                    return true;
                case Input.Keys.NUM_1:
                    setSpeed(1);
                    return true;
                case Input.Keys.NUM_2:
                    setSpeed(2);
                    return true;
                case Input.Keys.NUM_4:
                    setSpeed(4);
                    return true;
                case Input.Keys.O: // MATCH-UX-2
                    openOrders();
                    return true;
                case Input.Keys.R:
                    toggleReplay();
                    return true;
                case Input.Keys.S:
                    toggleStats();
                    return true;
                case Input.Keys.T: // MATCH-UX-4: the live team sheets
                    toggleSheets();
                    return true;
                case Input.Keys.M: // WATCH-QOL: the stats opened on each man's count
                    menView = true;
                    toggleStats();
                    return true;
                case Input.Keys.N: // WATCH-QOL
                    nextIncident();
                    return true;
                case Input.Keys.H: // MATCH-UX-3: highlights or the full feed
                    setFeedLevel(TransportBar.toggled(text.level()));
                    return true;
                case Input.Keys.L:
                    cycleLabels();
                    return true;
                case Input.Keys.P:
                    panels.toggleMenu();
                    return true;
                case Input.Keys.ESCAPE:
                    if (sheetsOverlay.isVisible()) { // MATCH-UX-4
                        toggleSheets();
                        return true;
                    }
                    if (viewer.replaying()) {
                        stopReplay();
                        return true;
                    }
                    if (intro.active()) {
                        skipIntro();
                        return true;
                    }
                    openPauseMenu();
                    return true;
                default:
                    return false;
                }
            }

            @Override
            public boolean keyTyped(char character) {
                if (!KeysOverlay.isToggleChar(character) || over() || shootoutActive() || outroActive()
                        || halfTimeActive()) {
                    return false;
                }
                if (keysOverlay.isVisible()) {
                    closeKeys();
                } else {
                    openKeys();
                }
                return true;
            }
        });
        return in;
    }

    // ---- frame -----------------------------------------------------------------------------------------------------

    public void resize(int width, int height) {
        UiScale.updateStageViewport(stage, width, height);
        laidOutWidth = width;
        laidOutHeight = height;
        viewWidth = -1; // refit the viewer
    }

    /**
     * U-21: true when the window is no longer the size the stage was laid out for (maximized, restored or dragged
     * without the host passing the resize on); a zero size (minimized) never counts.
     */
    static boolean needsRefit(int laidOutWidth, int laidOutHeight, int width, int height) {
        return width > 0 && height > 0 && (width != laidOutWidth || height != laidOutHeight);
    }

    public void render(float delta) {
        if (disposed) {
            return;
        }
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        if (needsRefit(laidOutWidth, laidOutHeight, width, height)) {
            resize(width, height); // the ticker column stays on the right edge, the pitch fills the rest
        }
        UiTheme.clearScreen();
        if (skipping && !live.finished()) {
            long start = System.nanoTime();
            while (!live.finished() && (System.nanoTime() - start) / 1e9 < SKIP_BUDGET_SECONDS) {
                live.tick();
                sampleCrowd();
            }
            if (live.finished()) {
                skipping = false;
                syncTicker(); // F-12: the full-time stats come up, their button goes to the result
            }
            // E-21n: keep the pitch on screen (frozen: paused, no time) instead of a black window
            boolean wasPaused = viewer.paused();
            viewer.setPaused(true);
            drawViewer(viewerFrameSeconds(true, delta));
            viewer.setPaused(wasPaused);
        } else {
            startOutroIfDue();
            boolean frozen = advancePlayback(delta); // MD-02d: between clips the world runs ahead, not drawn
            if (!frozen && holdLeft > 0 && !viewer.paused()) { // C-14: the hold on a goal, view clock only
                holdLeft -= delta;
                frozen = true;
            }
            if (autoReplayTick >= 0 && !viewer.replaying() && playback.phase() == ClipPlayback.Phase.LIVE
                    && (live.world().tickCount() >= autoReplayTick || live.finished())) {
                autoReplayTick = -1;
                startReplay(true);
            }
            boolean was = viewer.replaying();
            if (frozen) {
                boolean wasPaused = viewer.paused();
                viewer.setPaused(true);
                drawViewer(0.0);
                viewer.setPaused(wasPaused);
            } else {
                drawViewer(viewerFrameSeconds(false, delta));
            }
            if (was && !viewer.replaying()) {
                refreshReplayButton();
                if (leadInPlaying) { // the lead-in is over (or cut short): the clip goes on live
                    leadInPlaying = false;
                    playback.leadInDone();
                }
            }
            if (!intro.active() && !viewer.replaying() && playback.phase() == ClipPlayback.Phase.LIVE) {
                playback.afterLive(feed);
            }
        }
        sounds.update(frame, viewer.paused()); // SND-05: this frame's cues to the speakers
        syncTicker();
        nextButton.setDisabled(!canJumpNow()); // WATCH-QOL
        if (halfTimePanelPending && !halfTimeActive()) {
            halfTimePanelPending = false;
            if (!skipping && !over()) {
                showStats(StatsMode.HALF_TIME);
            }
        }
        updateBanner();
        layoutSkipLine();
        layoutReplayCard();
        layoutHeadline();
        layoutMinuteCard();
        layoutIntro();
        layoutShootout();
        layoutStats();
        layoutSheets();
        layoutPauseMenu();
        layoutKeys();
        layoutOrdersPop();
        layoutSubBoard();
        layoutScoreboard();
        layoutPanels(delta);
        dressDock();
        transportBar.fitWords(); // MATCH-UX-13
        stage.getViewport().apply(true);
        stage.act(delta);
        stage.draw();
    }

    /** The viewer fills the window left of the ticker column. */
    private void drawViewer(double dt) {
        int bw = Gdx.graphics.getBackBufferWidth();
        int bh = Gdx.graphics.getBackBufferHeight();
        float worldW = stage.getViewport().getWorldWidth();
        int vw = Math.max(1, Math.round(bw * Math.max(0f, worldW - UiTheme.size("ticker.w")) / worldW));
        // MATCH-UX-3: the pitch sits above the transport bar
        int barPx = Math.min(bh - 1, Math.round(bh * TransportBar.height() / stage.getViewport().getWorldHeight()));
        if (vw != viewWidth || bh - barPx != viewHeight) {
            viewWidth = vw;
            viewHeight = bh - barPx;
            viewer.view().viewCamera().resize(vw, bh - barPx);
        }
        Gdx.gl.glViewport(0, barPx, vw, Math.max(1, bh - barPx));
        updatePointer(vw, bh, barPx);
        mood += ((recentGoal() ? 0.9 : 0.0) - mood) * Math.min(1, dt * 1.5);
        frame.setCrowdMood(mood);
        feedMatchState();
        viewer.frame(dt);
    }

    /** CROWD-MOMENTS: the clock, period and score the screen shows, for the crowd (slump, thinning, pitch invasion). */
    private void feedMatchState() {
        boolean leadIn = playback.phase() == ClipPlayback.Phase.LEAD_IN;
        int home = leadIn ? heldHome : live.homeGoals();
        int away = leadIn ? heldAway : live.awayGoals();
        long tick = !leadIn ? live.world().tickCount() : leadInPlaying ? viewer.shownTick() : playback.resumeTick();
        boolean secondHalf = leadIn ? tick > live.totalTicks() / 2 : live.inSecondHalf();
        frame.setMatchState(tick / (double) Math.max(1, live.totalTicks()), secondHalf ? 2 : 1, home, away, over());
    }

    /** The last round of a cup match's edition (0 for a league match or when unknown). */
    /** C-09: what the crowd may throw on the match's day, from the era table (default deny: no day, no data, no throw). */
    private void setTossEra(com.rndmodgames.futtoboru.match.ecs.view.ViewFrame view, Club homeClub,
            java.time.LocalDateTime kickOff) {
        var data = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData();
        if (data == null || kickOff == null) {
            return;
        }
        var era = data.atmosphere();
        java.time.LocalDate day = kickOff.toLocalDate();
        java.util.Set<String> kinds = java.util.Set.of(match.getRound() != null ? "cup" : "league");
        // DC-06w (D80): the home club's country, else the table's default region (atmosphere.json defaultRegion)
        String region = era.region(com.rndmodgames.futtoboru.engine.country.CountryContext.of(homeClub));
        view.setTossEra(era.share("goal-toss-hats", day, region, kinds),
                era.share("goal-toss-sticks", day, region, kinds),
                era.share("goal-toss-handkerchiefs", day, region, kinds));
    }

    /**
     * ERA-KIT: the season whose kits a match on {@code kickOff} asks for ("1891-92"); the viewer's default season when
     * the day is unknown. The sprite index then falls back per club to the nearest earlier season, then 1888-89.
     */
    public static String kitSeason(java.time.LocalDateTime kickOff) {
        return kickOff == null ? IndexActorSprites.DEFAULT_SEASON
                : com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData.seasonOf(kickOff.toLocalDate());
    }

    /** E-03: the era gate's view of this match (day, kind, ground) for the haze, embers, flares and breath. */
    private void feedAtmosphere(com.rndmodgames.futtoboru.match.ecs.view.ViewFrame view, Club homeClub, int lastRound) {
        var data = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData();
        if (data == null || match.getMatchDateTime() == null) {
            return;
        }
        String region = data.atmosphere().region(com.rndmodgames.futtoboru.engine.country.CountryContext.of(homeClub));
        var ctx = com.rndmodgames.futtoboru.match.ecs.view.AtmosphereContext.of(match, homeClub.getDataId(), region,
                view.crowdCapacity(), lastRound); // DC-06w: the country's region, else the table's default
        viewer.setAtmosphere(ctx, data.atmosphere());
        // VIEW-65: white ball, numbers, kit cut and stands of the match's day
        viewer.setEraLook(com.rndmodgames.futtoboru.match.ecs.view.EraLook.of(ctx.day(), data.era(),
                match.getMatchType() != null && match.getMatchType() == Match.FRIENDLY_MATCH));
    }

    static int lastRoundOf(com.rndmodgames.futtoboru.system.SaveGame game, Match match) {
        if (game == null || match == null || match.getRound() == null || match.getCompetitionEditionId() == null
                || game.getAllClubs() == null) {
            return 0;
        }
        int last = 0;
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getRound() != null && match.getCompetitionEditionId().equals(m.getCompetitionEditionId())) {
                    last = Math.max(last, m.getRound());
                }
            }
        }
        return last;
    }

    /** The mouse over the viewer, in art pixels (the hover label); cleared over the ticker column. */
    private void updatePointer(int vw, int bh, int barPx) {
        int mag = frame.viewCamera().magnification();
        double px = Gdx.input.getX() * (double) Gdx.graphics.getBackBufferWidth() / Math.max(1, Gdx.graphics.getWidth());
        double py = bh - Gdx.input.getY() * (double) bh / Math.max(1, Gdx.graphics.getHeight()) - barPx;
        if (px < 0 || px >= vw || py < 0 || py >= bh - barPx) {
            frame.clearPointer();
        } else {
            frame.setPointer(px / mag, py / mag);
        }
    }

    private long lastGoalTick = Long.MIN_VALUE;

    private boolean recentGoal() {
        return lastGoalTick != Long.MIN_VALUE && live.ticksDone() - lastGoalTick < 12L * 30;
    }

    /**
     * MD-02d: the last tick whose events the screen may give (ticker, banner, half-time): the lead-in frame on screen
     * while a lead-in plays, short of the clip's event while the card holds; every tick otherwise.
     */
    private long shownTickLimit() {
        if (playback.phase() != ClipPlayback.Phase.LEAD_IN) {
            return Long.MAX_VALUE;
        }
        return leadInPlaying ? viewer.shownTick() : playback.target() - 1;
    }

    /** Prints the events the match has made since the last frame and refreshes the score. */
    private void syncTicker() {
        MatchEventLog log = live.events();
        text.ground(log.surface(), log.wetness());
        boolean added = false;
        long shown = shownTickLimit();
        for (; eventsRead < log.size() && log.tick(eventsRead) + 1 <= shown; eventsRead++) {
            MatchEvent e = log.get(eventsRead);
            feedOrders(e.tick());
            added = print(voices.upTo(e.tick())) || added;
            holdLeft = Math.max(holdLeft, frame.juice().onEvent(e, frame.viewSeconds(), frame.shake()));
            if (frame.moment().onEvent(e, frame.viewSeconds(), shakeAllowed ? frame.shake() : null)) {
                String who = e.ownGoal() ? null : surnameOf.apply(e.actor());
                bannerSub.setText(who == null ? e.minute() + "'" : who + "  " + e.minute() + "'");
            }
            if (!skipping) {
                headline.show(MatchHeadline.textOf(e, e.actor() < 0 || e.ownGoal() ? null : surnameOf.apply(e.actor())),
                        e.tick() * live.world().tickSeconds());
            }
            if (e.type() == MatchEventType.GOAL) {
                lastGoalTick = e.tick();
                goalCaption = goalCaptionText(e.ownGoal() ? null : surnameOf.apply(e.actor()), e.minute());
            }
            if (e.type() == MatchEventType.HALF_TIME && !halfTimeShown && !skipping) {
                halfTimeShown = true;
                if (halfTimeActive()) {
                    halfTimePanelPending = true; // ANIM-05: the panel comes up when the scene is over
                } else {
                    showStats(StatsMode.HALF_TIME);
                }
            }
            if (e.type() == MatchEventType.GOAL || e.type() == MatchEventType.DISPUTED_GOAL) {
                autoReplayTick = e.tick() + 2L * 30;
            }
            if (text.speaks(e)) { // kept at every level; rebuildLines prints those of the chosen one
                printed.addFirst(new Printed(e, null));
                added = added || text.shows(e);
            }
            added = print(voices.event(e)) || added; // MD-02g: the captain and the trainer, after the event
        }
        added = print(voices.upTo(Math.min(shown, live.world().tickCount()))) || added; // MD-02g: the crowd
        while (printed.size() > MAX_LINES) {
            printed.removeLast();
        }
        if (added) {
            rebuildLines();
        }
        recordAtWhistleIfDue(); // FIX-ET-WATCH: a cup tie's extra time is known before the score and panel show
        refreshScore();
        if (over() && !resultButton.isVisible()) {
            resultButton.setVisible(true);
            skipButton.setVisible(false);
            pauseButton.setDisabled(true);
            statsButton.setDisabled(true);
        }
        if (over() && !fullTimeShown) {
            fullTimeShown = true;
            showStats(StatsMode.FULL_TIME);
        }
    }

    /** MD-02g: puts the voices' lines in the strip; true when one shows at the chosen level. */
    private boolean print(java.util.List<LiveVoices.Line> said) {
        boolean shows = false;
        for (LiveVoices.Line l : said) {
            printed.addFirst(new Printed(null, l));
            shows = shows || showsVoice(text.level(), l);
        }
        return shows;
    }

    /** MD-02g: passes the secretary's orders given up to {@code tick} to the captain (he speaks at the next dead ball). */
    private void feedOrders(long tick) {
        java.util.List<MatchCommand> given = live.commands();
        for (; commandsRead < given.size() && given.get(commandsRead).tick() <= tick; commandsRead++) {
            MatchCommand c = given.get(commandsRead);
            if (c.side() == managerSide && c.kind() != MatchCommand.Kind.TALK) {
                voices.order(c.tick(), orderLabel(c.kind(), c.arg()));
            }
        }
    }

    /** MD-02g: the words of an order as its button reads, null when it has none. */
    static String orderLabel(MatchCommand.Kind kind, int arg) {
        switch (kind) {
            case SHAPE:
                return arg >= 0 && arg < Shape.values().length ? Shape.values()[arg].label() : null;
            case STYLE:
                return arg == TeamStyle.DRIBBLING.ordinal() ? LanguageModLoader.getValue("watch_style_dribbling")
                        : arg == TeamStyle.COMBINATION.ordinal() ? LanguageModLoader.getValue("watch_style_combination")
                                : null;
            case INSTRUCTION:
                if (arg < 0 || arg >= TeamInstruction.values().length) {
                    return null;
                }
                return switch (TeamInstruction.values()[arg]) {
                    case PRESS -> LanguageModLoader.getValue("watch_order_press");
                    case KEEP_TIGHT -> LanguageModLoader.getValue("watch_order_tight");
                    case WINGS -> LanguageModLoader.getValue("watch_order_wings");
                    case BACKS_UP -> LanguageModLoader.getValue("watch_order_backs_up"); // B-17
                    case STAY_HOME -> LanguageModLoader.getValue("watch_order_stay_home");
                    case LONG_KICKS -> LanguageModLoader.getValue("watch_order_long");
                    case MAN_FOR_MAN -> LanguageModLoader.getValue("watch_order_man");
                    default -> null;
                };
            case TACTIC: // TAC-05: the captain goes over to a plan of his book
                return arg == com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook.CHASING
                        ? LanguageModLoader.getValue("watch_order_book_chasing")
                        : arg == com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook.HOLDING
                                ? LanguageModLoader.getValue("watch_order_book_holding") : null;
            case STEP: // TAC66-14: "Tempo: quick"
                return StepMenu.orderLabel(arg);
            default:
                return null;
        }
    }

    /** MD-02g: a voice's line shows at the feed level when its own level does (key: goals and whistles; extended: all). */
    static boolean showsVoice(MatchEventLevel filter, LiveVoices.Line line) {
        return line != null && (filter == null ? MatchTickerText.DEFAULT_LEVEL : filter).shows(line.level());
    }

    /** MD-02g: the rows of the strip at the feed level, newest first, as {@link #rebuildLines} draws them. */
    static java.util.List<TickerRow> rows(Iterable<Printed> printed, MatchTickerText text) {
        // FIX-FOULS65: oldest first, so each side's fouls are counted as they came; the rows are turned back at the end
        java.util.List<Printed> order = new java.util.ArrayList<>();
        for (Printed p : printed) {
            order.add(0, p);
        }
        int[] fouls = new int[Team.values().length];
        java.util.List<TickerRow> out = new java.util.ArrayList<>();
        for (int k = 0; k < order.size(); k++) {
            Printed p = order.get(k);
            if (p.event() != null && MatchTickerText.foulGiven(p.event()) && p.event().side() != null) {
                MatchEvent e = p.event();
                int n = ++fouls[e.side().ordinal()];
                if (text.foldsFouls() && MatchTickerText.routineFoul(e, sentOffNext(order, k))) {
                    if (n % MatchTickerText.FOUL_TALLY_EVERY == 0 && text.shows(e)) {
                        out.add(0, new TickerRow(e.minute() + "'", null, text.foulTally(e.side(), n), "ticker.ink",
                                false, -1L));
                    }
                    continue;
                }
            }
            if (p.voice() != null) {
                if (showsVoice(text.level(), p.voice())) {
                    out.add(0, new TickerRow(p.voice().minute() + "'", p.voice().voice().labelKey, p.voice().text(),
                            "ticker.ink", false, -1L));
                }
            } else if (text.shows(p.event())) {
                MatchEvent e = p.event();
                out.add(0, new TickerRow(e.minute() + "'", null, text.line(e),
                        e.type() == MatchEventType.GOAL ? "ticker.goal" : "ticker.ink", MatchTickerText.emphasised(e),
                        e.type() == MatchEventType.GOAL ? e.tick() : -1L));
            }
        }
        return out;
    }

    /** FIX-FOULS65: the foul at {@code k} sent its offender off (a sending-off of him on the same tick follows it). */
    private static boolean sentOffNext(java.util.List<Printed> order, int k) {
        MatchEvent foul = order.get(k).event();
        for (int j = k + 1; j < order.size(); j++) {
            MatchEvent e = order.get(j).event();
            if (e == null) {
                continue;
            }
            if (e.tick() != foul.tick()) {
                return false;
            }
            if (e.type() == MatchEventType.SENDING_OFF && e.actor() == foul.actor()) {
                return true;
            }
        }
        return false;
    }

    // ---- F-12: stats at half-time and full time; MD-02e: at any moment ----------------------------------------------

    /**
     * MD-02e: opens the stats of the match so far (the button, key S) and pauses the match; again, closes them and
     * gives back the pause state. Not before kick-off, while skipping, or once the match is over (full time has its own).
     */
    public void toggleStats() {
        if (statsPanel.isVisible()) {
            if (statsMode == StatsMode.LIVE) {
                closeStats();
            }
            return;
        }
        if (!canOpenLiveStats(intro.active(), skipping, over())) {
            return;
        }
        pausedBeforeStats = viewer.paused();
        showStats(StatsMode.LIVE);
    }

    /** MD-02e: the live stats open once the pre-match scene is over, unless skipping or after full time. */
    static boolean canOpenLiveStats(boolean introActive, boolean skipping, boolean finished) {
        return !introActive && !skipping && !finished;
    }

    /** MD-02e: the panel's title key for each mode */
    static String statsTitleKey(StatsMode mode) {
        switch (mode) {
            case HALF_TIME:
                return "watch_half_time";
            case FULL_TIME:
                return "watch_full_time";
            default:
                return "watch_stats_now";
        }
    }

    /** MD-02e: the panel's closing button key for each mode */
    static String statsCloseKey(StatsMode mode) {
        switch (mode) {
            case HALF_TIME:
                return "watch_second_half";
            case FULL_TIME:
                return "uxd9a_next";
            default:
                return "watch_stats_close";
        }
    }

    public boolean statsShown() {
        return statsPanel.isVisible();
    }

    private void showStats(StatsMode mode) {
        statsMode = mode;
        boolean fullTime = mode == StatsMode.FULL_TIME;
        if (!fullTime) {
            setPaused(true);
        }
        statsContent.clear();
        statsPanel.setBackground(tinted("ticker.paper"));
        statsContent.pad(UiTheme.space("md"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue(statsTitleKey(mode)));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("ticker.ink"));
        VisLabel score = new WrapLabel(homeClub.getName() + " " + live.homeGoals() + " - " + live.awayGoals() + " "
                + awayClub.getName());
        score.setColor(UiTheme.color("ticker.ink"));
        score.setFontScale(UiTheme.fontScale("subheading"));
        statsContent.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        statsContent.add(title).center().padTop(UiTheme.space("xs")).row();
        if (mode != StatsMode.LIVE) { // MATCH-UX-8: the score, then the scorers with minutes, then the six key stats
            statsContent.add(breakSummary()).center().padBottom(UiTheme.space("xs")).row();
            String extra = fullTime ? extraTimeLine(match, live.homeGoals(), live.awayGoals()) : null;
            if (extra != null) { // FIX-ET-WATCH: the extra time played after the whistle, as recorded
                VisLabel et = new WrapLabel(extra);
                et.setColor(UiTheme.color("ticker.ink"));
                et.setAlignment(Align.center);
                statsContent.add(et).growX().center().padBottom(UiTheme.space("xs")).row();
                String etScorers = extraTimeScorersLine(match, live.homeGoals(), live.awayGoals(), this::surnameOfPerson);
                if (etScorers != null) { // CUP65-04: who scored in extra time, and when
                    VisLabel ets = new WrapLabel(etScorers);
                    ets.setColor(UiTheme.color("ticker.ink"));
                    ets.setAlignment(Align.center);
                    statsContent.add(ets).growX().center().padBottom(UiTheme.space("xs")).row();
                }
            }
        } else {
            statsContent.add(score).center().padBottom(UiTheme.space("xs")).row();
        }
        statsContent.add(rule()).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();
        boolean talks =mode == StatsMode.HALF_TIME && !session.readOnly();
        statsTalks = talks;
        fillStatsBody();
        statsContent.add(statsBody).row();
        if (talks) { // ECS-CMD: the half-time panel's swap to the orders for the second half
            VisTable swaps = new VisTable(true);
            swaps.add(menButton).growX().uniformX();
            swaps.add(ordersButton).growX().uniformX();
            statsContent.add(swaps).growX().padTop(UiTheme.space("xs")).row();
        } else {
            statsContent.add(menButton).growX().padTop(UiTheme.space("xs")).row();
        }
        statsContent.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).padTop(UiTheme.space("xs"))
                .padBottom(UiTheme.space("xs")).row();
        if (talks) {
            statsContent.add(teamTalks()).growX().padBottom(UiTheme.space("xs")).row();
        }
        VisTextButton go = new VisTextButton(LanguageModLoader.getValue(statsCloseKey(mode)));
        go.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                closeStats();
            }
        });
        statsContent.add(tip(go, "tip_ux_watch_stats_close")).growX();
        if (statsPanel.getStage() == null) {
            stage.addActor(statsPanel);
        }
        if (statsCell == null) {
            VisScrollPane inner = new VisScrollPane(statsContent);
            inner.setFadeScrollBars(false);
            statsPanel.pad(UiTheme.space("xs"));
            statsCell = statsPanel.add(inner);
        }
        statsPanel.setVisible(true);
        capStats(stage.getViewport().getWorldWidth(), stage.getViewport().getWorldHeight());
        statsPanel.pack();
        Log.info(Log.UI_MATCH, "MatchWatchView", mode + " stats shown");
    }

    /** MATCH-UX-8: the break card's head, the score and the scorers with minutes (no gate or referee line) */
    FullTimeSummary breakSummary() {
        return fullTimeSummary(false);
    }

    /** UX-D9a: the full-time panel's head (the score, the scorers, the gate and the referee) */
    FullTimeSummary fullTimeSummary() {
        return fullTimeSummary(true);
    }

    private FullTimeSummary fullTimeSummary(boolean withGate) {
        int[] shown = shownScore(match, live.homeGoals(), live.awayGoals(), true); // FIX-ET-WATCH: after extra time
        return new FullTimeSummary(homeClub.getName(), awayClub.getName(), shown[0], shown[1],
                FullTimeSummary.scorersOf(live.events(), surnameOf), withGate ? gateLine() : null,
                withGate ? crew.referee().name() : null,
                new FullTimeSummary.Links() {
                    @Override
                    public VisLabel club(boolean home, String text) {
                        return clubLink(home ? homeClub : awayClub, text);
                    }

                    @Override
                    public VisLabel scorer(FullTimeSummary.Scorer scorer, String text) {
                        return playerLink(scorer.ref(), text);
                    }
                }, "ticker.ink", "ticker.ink.soft");
    }

    /** UX-D9a: "Gate 7,000, takings £312 10s", or just the gate; null when the match keeps neither */
    String gateLine() {
        int gate = match.getAttendance() != null && match.getAttendance() > 0 ? match.getAttendance()
                : live.input().attendance();
        java.math.BigDecimal takings = match.getMatchRevenue();
        boolean money = takings != null && takings.signum() > 0;
        if (gate > 0 && money) {
            return LanguageModLoader.format("uxd9a_gate_takings", GameFormat.integer(gate), GameFormat.money(takings));
        }
        return gate > 0 ? LanguageModLoader.format("uxd9a_gate", GameFormat.integer(gate)) : null;
    }

    /** UX-D9a: a name that opens the player's page once the match is over; null (plain words) before, or when unknown */
    VisLabel playerLink(int ref, String text) {
        com.rndmodgames.futtoboru.data.Player p = over() ? playerOf.apply(ref) : null;
        if (p == null) {
            return null;
        }
        return link(text, menu -> com.rndmodgames.futtoboru.tables.widgets.EntityLink.openPlayer(menu, p));
    }

    /** UX-D9a: a club name that opens the club's page once the match is over */
    VisLabel clubLink(com.rndmodgames.futtoboru.data.Club club, String text) {
        if (!over() || club == null) {
            return null;
        }
        return link(text, menu -> com.rndmodgames.futtoboru.tables.widgets.EntityLink.openClub(menu, club));
    }

    private VisLabel link(String text, java.util.function.Consumer<com.rndmodgames.futtoboru.menu.MainMenuManager> open) {
        return new com.rndmodgames.futtoboru.tables.widgets.EntityLink(text, () -> {
            pendingLink = open; // the screen ends first (the result is recorded), then the page opens on top
            finish();
        }, "ticker.ink");
    }

    /** UX-D9a: the page a clicked name opens (taken once by the game screen as the watch ends), null for none */
    public java.util.function.Consumer<com.rndmodgames.futtoboru.menu.MainMenuManager> takePendingLink() {
        java.util.function.Consumer<com.rndmodgames.futtoboru.menu.MainMenuManager> link = pendingLink;
        pendingLink = null;
        return link;
    }

    /** F-16: the half-time team talk, one choice (default: say nothing); it bites from the second half. */
    private VisTable teamTalks() {
        VisTable t = new VisTable(true);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("watch_talk"));
        title.setColor(UiTheme.color("ticker.ink"));
        t.add(title).colspan(3).left().row();
        VisLabel note = new WrapLabel(LanguageModLoader.getValue("watch_talk_none_note"));
        note.setWrap(true);
        note.setColor(UiTheme.color("ticker.ink.soft"));
        ButtonGroup<VisTextButton> group = new ButtonGroup<>();
        TeamTalk[] talks = { TeamTalk.PRAISE, TeamTalk.DEMAND_MORE, TeamTalk.CALM, TeamTalk.ROUSE, TeamTalk.NONE };
        int n = 0;
        for (TeamTalk talk : talks) {
            String key = "watch_talk_" + talk.name().toLowerCase();
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key), UiTheme.style("button.toggle"));
            tip(b, "tip_ux_watch_talk_" + talk.name().toLowerCase());
            b.setProgrammaticChangeEvents(false);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isChecked()) {
                        giveTalk(talk);
                        note.setText(LanguageModLoader.getValue(key + "_note"));
                    }
                }
            });
            group.add(b);
            t.add(b).growX();
            if (++n % 3 == 0) {
                t.row();
            }
        }
        group.getButtons().get(talks.length - 1).setChecked(true);
        t.row();
        t.add(note).colspan(3).growX().width(UiTheme.size("ticker.w"));
        return t;
    }

    /** The manager's talk now (the break); logged on the match as a TALK order, effective from the second half. */
    void giveTalk(TeamTalk talk) {
        if (live.finished() || session.readOnly()) {
            return;
        }
        live.order(managerSide, MatchCommand.Kind.TALK, talk.ordinal());
        Log.info(Log.UI_MATCH, "MatchWatchView", "team talk " + talk);
    }

    /** WATCH-QOL: the sides' table or each man's count (scrolled when the list is long), and the swap's words */
    private void fillStatsBody() {
        statsBody.clearChildren();
        halfOrders = null;
        ordersButton.setText(LanguageModLoader.getValue(ordersButtonKey(ordersView)));
        if (ordersView && statsTalks) { // ECS-CMD: the orders for the second half
            halfOrders = new OrdersGrid(goalDiff(), minuteNow(), intervalOnly(), true, "ticker.ink", "ticker.ink.soft",
                    this::orderChoice, orderSeason, orderCountry, orderAnachronism, stepPanel != null);
            halfOrders.refresh(live.orderState(managerSide));
            statsBody.add(halfOrders);
            menButton.setText(LanguageModLoader.getValue(menButtonKey(menView)));
            return;
        }
        if (menView) {
            WatchMenTable men = new WatchMenTable(
                    com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.fromEvents(live.events()),
                    homeClub.getName(), awayClub.getName(), surnameOf, "ticker.ink", "ticker.ink.soft",
                    (ref, surname) -> playerLink(ref, surname));
            men.pack();
            VisScrollPane pane = new VisScrollPane(men);
            pane.setFadeScrollBars(false);
            pane.setScrollingDisabled(true, false);
            statsBody.add(pane).width(men.getPrefWidth() + UiTheme.space("md"))
                    .height(menPaneHeight(stage.getViewport().getWorldHeight(), men.getPrefHeight(), statsTalks));
        } else {
            int year = match.getMatchDateTime() != null ? match.getMatchDateTime().getYear() : 0;
            MatchStats stats = MatchStats.fromEvents(live.events(), tally);
            if (statsMode != StatsMode.LIVE) { // MATCH-UX-8: six key stats; the full table is on the Match Result screen
                statsBody.add(new BreakStats(stats, year, "ticker.ink", "ticker.ink.soft")).top();
                menButton.setText(LanguageModLoader.getValue(menButtonKey(menView)));
                return;
            }
            statsBody.add(new MatchStatsTable(stats, homeClub.getName(), awayClub.getName(), year, "ticker.ink",
                    "ticker.ink.soft")).top();
            // VIEW-ENGRAVE (D-14): the shot map, the share of the ball and the tallies beside the numbers
            StatEngravings engravings = StatEngravings.of(live.events(), stats, homeClub.getName(), awayClub.getName());
            if (engravings != null) {
                statsBody.add(engravings).top().padLeft(UiTheme.space("sm"));
            }
        }
        menButton.setText(LanguageModLoader.getValue(menButtonKey(menView)));
    }

    /** WATCH-QOL: swaps the open stats panel between the sides and each man (its button, key M) */
    public void toggleMenView() {
        menView = !menView;
        ordersView = false; // ECS-CMD: the men's count replaces the orders
        if (statsPanel.isVisible()) {
            fillStatsBody();
            statsPanel.pack();
        }
        Log.info(Log.UI_MATCH, "MatchWatchView", menView ? "stats: each man" : "stats: the sides");
    }

    /** WATCH-QOL: whether the stats panel shows each man's count */
    public boolean menView() {
        return menView;
    }

    /** ECS-CMD: swaps the half-time panel between the stats and the orders for the second half (its button, key O) */
    public void toggleOrdersView() {
        if (!statsPanel.isVisible() || !statsTalks) {
            return;
        }
        ordersView = !ordersView;
        fillStatsBody();
        statsPanel.pack();
        Log.info(Log.UI_MATCH, "MatchWatchView", ordersView ? "half time: the orders" : "half time: the stats");
    }

    /** ECS-CMD: whether the half-time panel shows the orders */
    public boolean ordersView() {
        return ordersView;
    }

    /** ECS-CMD: the half-time panel's swap button key for each view */
    static String ordersButtonKey(boolean ordersView) {
        return ordersView ? "watch_orders_back" : "watch_orders_open";
    }

    private void closeStats() {
        statsPanel.setVisible(false);
        halfOrders = null;
        ordersView = false;
        if (statsMode == StatsMode.FULL_TIME) {
            finish();
        } else {
            setPaused(statsMode == StatsMode.LIVE && pausedBeforeStats);
        }
    }

    /** D-11: Esc pauses the match and opens the menu; not before kick-off, while skipping or after full time. */
    void openPauseMenu() {
        if (pauseMenu.isVisible() || skipping || over() || intro.active() || halfTimeActive()
                || statsPanel.isVisible()) {
            return;
        }
        pausedBeforeMenu = viewer.paused();
        setPaused(true);
        menuPage = PauseMenu.Page.MAIN;
        buildPauseMenu();
        Log.info(Log.UI_MATCH, "MatchWatchView", "pause menu shown");
    }

    public boolean pauseMenuShown() {
        return pauseMenu.isVisible();
    }

    /** a button of the menu (or its key) */
    void pressMenu(String id) {
        switch (id) {
            case PauseMenu.RESUME:
                pauseMenu.setVisible(false);
                setPaused(pausedBeforeMenu);
                return;
            case PauseMenu.SKIP:
                pauseMenu.setVisible(false);
                skip();
                return;
            case PauseMenu.SETTINGS:
                menuPage = PauseMenu.Page.SETTINGS;
                break;
            case PauseMenu.BACK:
                menuPage = PauseMenu.Page.MAIN;
                break;
            case PauseMenu.NAMES:
                cycleLabels();
                break;
            default:
                double picked = PauseMenu.speedOf(id);
                if (picked > 0) {
                    setSpeed(picked);
                }
                break;
        }
        buildPauseMenu();
    }

    private void buildPauseMenu() {
        pauseMenu.clear();
        pauseMenu.setBackground(tinted("ticker.paper"));
        pauseMenu.pad(UiTheme.space("md"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("watch_menu_title"));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("ticker.ink"));
        pauseMenu.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        pauseMenu.add(title).center().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        pauseMenu.add(rule()).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();
        for (PauseMenu.Row row : PauseMenu.rows(menuPage)) {
            String words;
            double rowSpeed = PauseMenu.speedOf(row.id());
            if (row.labelKey() != null) {
                words = LanguageModLoader.getValue(row.labelKey());
            } else if (rowSpeed > 0) {
                words = (int) rowSpeed + "x";
            } else {
                words = LanguageModLoader.getValue(labelsText(frame.labelMode()));
            }
            VisTextButton b = new VisTextButton(PauseMenu.buttonText(words, row.hint()));
            tip(b, "tip_ux_watch_pausemenu_" + row.id());
            if (rowSpeed > 0) {
                b.setProgrammaticChangeEvents(false);
                b.setChecked(rowSpeed == speed);
            }
            String id = row.id();
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    pressMenu(id);
                }
            });
            pauseMenu.add(b).growX().minWidth(UiTheme.size("ticker.w") * 0.8f).padBottom(UiTheme.space("xs")).row();
        }
        if (pauseMenu.getStage() == null) {
            stage.addActor(pauseMenu);
        }
        pauseMenu.setVisible(true);
        pauseMenu.pack();
    }

    // ---- MATCH-UX-2: the Orders pop-out ----------------------------------------------------------------------------

    /** The dock's bar (button and summary) and the pop-out that holds the existing orders grid, moved not rewritten. */
    private void buildOrdersPop() {
        ordersOpenButton.setProgrammaticChangeEvents(false);
        ordersOpenButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (ordersPop.isVisible()) {
                    closeOrders();
                } else {
                    openOrders();
                }
            }
        });
        ordersSummary.setWrap(true);
        ordersSummary.setColor(UiTheme.color("ticker.ink.soft"));
        ordersBar.add(tip(ordersOpenButton, "watch_orders_tip")).growX().row();
        fit(ordersBar.add(ordersSummary)).growX();
        ordersSummary.setText(LanguageModLoader.getValue("watch_orders_summary_none"));
        ordersPop.setBackground(tinted("ticker.paper"));
        ordersPop.pad(UiTheme.space("md"));
        ordersPopPane.setFadeScrollBars(false);
        ordersPopPane.setScrollingDisabled(true, false);
        ordersPopPane.setActor(ordersTable);
        VisTextButton close = new VisTextButton(LanguageModLoader.getValue("watch_orders_close"));
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                closeOrders();
            }
        });
        ordersPop.add(ordersPopPane).growX().row();
        ordersPop.add(close).growX().padTop(UiTheme.space("xs"));
        ordersPop.setVisible(false);
    }

    /** the one-line summary of the orders in force: the shape, the style and the instruction chosen, else none */
    private String ordersSummaryLine() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ordersButtons.size() && i < orderLabels.size(); i++) {
            if (ordersButtons.get(i).isChecked()) {
                sb.append(sb.length() == 0 ? "" : ", ").append(orderLabels.get(i));
            }
        }
        return sb.length() == 0 ? LanguageModLoader.getValue("watch_orders_summary_none") : sb.toString();
    }

    /** "O" or the dock's Orders button: the shapes grid and the instructions in a pop-out over the pitch; the match pauses */
    public void openOrders() {
        if (ordersPop.isVisible() || keysOverlay.isVisible() || pauseMenu.isVisible() || statsPanel.isVisible()
                || skipping || over() || intro.active() || halfTimeActive() || outroActive() || shootoutActive()
                || subPanel.picking()) {
            return;
        }
        pausedBeforeOrders = viewer.paused();
        setPaused(true);
        refreshOrders();
        if (ordersPop.getStage() == null) {
            stage.addActor(ordersPop);
        }
        ordersPop.setVisible(true);
        layoutOrdersPop();
    }

    public void closeOrders() {
        if (!ordersPop.isVisible()) {
            return;
        }
        ordersPop.setVisible(false);
        setPaused(pausedBeforeOrders);
    }

    public boolean ordersPopShown() {
        return ordersPop.isVisible();
    }

    /** centred over the pitch like the menu and the keys; the grid scrolls when the window is short */
    private void layoutOrdersPop() {
        if (!ordersPop.isVisible()) {
            return;
        }
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        float pitchW = worldW - UiTheme.size("ticker.w");
        float w = Math.max(1f, Math.min(UiTheme.size("ticker.w") * 1.25f, pitchW - 2 * UiTheme.space("md")));
        ordersPop.getCell(ordersPopPane).width(w).maxHeight(worldH * 0.8f);
        ordersPop.invalidate();
        ordersPop.pack();
        if (ordersPop.getHeight() > worldH - 2 * UiTheme.space("md")) {
            ordersPop.setHeight(worldH - 2 * UiTheme.space("md"));
            ordersPop.validate();
        }
        float[] at = PauseMenu.position(worldW, worldH, UiTheme.size("ticker.w"), ordersPop.getWidth(),
                ordersPop.getHeight());
        ordersPop.setPosition(at[0], at[1]);
        ordersPop.toFront();
    }

    // ---- TB-10b: the shared board in the substitution pop-out ------------------------------------------------------

    /** name of the board's pop-out (tests) */
    public static final String SUB_BOARD_NAME = "watch-sub-board-pop";
    private final VisTable subBoardPop = new VisTable();

    /** TB-10b: the substitute picker's "Board" button: the shared board over the pitch; a bench man dropped on a place is the order */
    void openSubBoard() {
        com.rndmodgames.futtoboru.data.TeamSheet sheet = managerSide == Team.HOME ? match.getHomeSheet()
                : match.getAwaySheet();
        Club club = managerSide == Team.HOME ? homeClub : awayClub;
        if (sheet == null || club == null || session.readOnly()) {
            return;
        }
        java.time.LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        subBoardPop.setName(SUB_BOARD_NAME);
        subBoardPop.setBackground(tinted(SubstituteBoard.GROUND)); // the board inks are light: they sit on the board surface, not newsprint
        SubstituteBoard.pop(subBoardPop, new com.rndmodgames.futtoboru.ui.TacticBoardPanel(
                new SubstituteBoard(club, sheet, day, subPanel::state, this::substitute), this::refreshSubstitute),
                () -> subBoardPop.setVisible(false));
        if (subBoardPop.getStage() == null) {
            stage.addActor(subBoardPop);
        }
        subBoardPop.setVisible(true);
        layoutSubBoard();
    }

    boolean subBoardShown() {
        return subBoardPop.isVisible();
    }

    private void layoutSubBoard() {
        if (!subBoardPop.isVisible()) {
            return;
        }
        SubstituteBoard.layout(subBoardPop, stage.getViewport().getWorldWidth(), stage.getViewport().getWorldHeight());
    }

    // ---- MATCH-UX-11: the keys overlay ----------------------------------------------------------------------------

    /** "?" or F1: the watch screen's keys in one list; the match pauses behind it. Not while the menu or the stats are up. */
    public void openKeys() {
        if (keysOverlay.isVisible() || ordersPop.isVisible() || pauseMenu.isVisible() || statsPanel.isVisible()
                || skipping || over() || intro.active()) {
            return;
        }
        pausedBeforeKeys = viewer.paused();
        setPaused(true);
        keysOverlay.clear();
        keysOverlay.setBackground(tinted("ticker.paper"));
        keysOverlay.pad(UiTheme.space("md"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue(KeysOverlay.TITLE_KEY));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("ticker.ink"));
        keysOverlay.add(rule()).colspan(2).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        keysOverlay.add(title).colspan(2).center().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        keysOverlay.add(rule()).colspan(2).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();
        String orders = deadBallOrders();
        for (KeysOverlay.Binding b : KeysOverlay.BINDINGS) {
            VisLabel keys = new WrapLabel(b.keys());
            keys.setColor(UiTheme.color("ticker.ink"));
            VisLabel words = new WrapLabel(KeysOverlay.wordsOf(b, LanguageModLoader::getValue, orders));
            words.setColor(UiTheme.color("ticker.ink"));
            keysOverlay.add(keys).left().padRight(UiTheme.space("md")).padBottom(UiTheme.space("xxs"));
            keysOverlay.add(words).left().growX().padBottom(UiTheme.space("xxs")).row();
        }
        if (keysOverlay.getStage() == null) {
            stage.addActor(keysOverlay);
        }
        keysOverlay.setVisible(true);
        layoutKeys();
    }

    /** REV65-15: the dead-ball orders on the manager's sheet in words (null: no sheet, the row keeps its fixed words) */
    String deadBallOrders() {
        com.rndmodgames.futtoboru.data.TeamSheet sheet = managerSide == Team.HOME ? match.getHomeSheet()
                : match.getAwaySheet();
        Club club = managerSide == Team.HOME ? homeClub : awayClub;
        if (sheet == null || club == null) {
            return null;
        }
        java.util.Map<Long, com.rndmodgames.futtoboru.data.Player> squad =
                com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(club);
        java.time.LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        boolean penalties = com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.inForce(day,
                com.rndmodgames.futtoboru.engine.era.EraRules.competitionOf(match),
                com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(homeClub));
        return KeysOverlay.ordersWords(LanguageModLoader::getValue, sheet.getSetPieceTakers(),
                sheet.getPenaltyTakerId(), penalties, id -> {
                    com.rndmodgames.futtoboru.data.Player p = squad.get(id);
                    return p == null ? null : com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(p);
                });
    }

    public void closeKeys() {
        if (!keysOverlay.isVisible()) {
            return;
        }
        keysOverlay.setVisible(false);
        setPaused(pausedBeforeKeys);
    }

    public boolean keysOverlayShown() {
        return keysOverlay.isVisible();
    }

    /** centred over the pitch like the menu */
    private void layoutKeys() {
        if (!keysOverlay.isVisible()) {
            return;
        }
        keysOverlay.pack();
        float[] at = PauseMenu.position(stage.getViewport().getWorldWidth(), stage.getViewport().getWorldHeight(),
                UiTheme.size("ticker.w"), keysOverlay.getWidth(), keysOverlay.getHeight());
        keysOverlay.setPosition(at[0], at[1]);
        keysOverlay.toFront();
    }

    /** Keeps the menu centred over the pitch. */
    private void layoutPauseMenu() {
        if (!pauseMenu.isVisible()) {
            return;
        }
        pauseMenu.pack();
        float[] at = PauseMenu.position(stage.getViewport().getWorldWidth(), stage.getViewport().getWorldHeight(),
                UiTheme.size("ticker.w"), pauseMenu.getWidth(), pauseMenu.getHeight());
        pauseMenu.setPosition(at[0], at[1]);
        pauseMenu.toFront();
    }

    /** MATCH-UX-1: the stats panel is at most the room over the pitch and the window's height; the rest scrolls inside */
    private void capStats(float worldW, float worldH) {
        if (statsCell != null) {
            float frame = 2 * UiTheme.space("xs");
            float bar = UiTheme.size("ticker.rule.heavy") * 4f; // room for a scroll bar
            float maxW = Math.max(1f, pitchWidth(worldW) - frame);
            float maxH = Math.max(1f, worldH - frame);
            float w = statsContent.getPrefWidth();
            float h = statsContent.getPrefHeight();
            // a table's size ignores a cell's max: the cell gets its content's size, or the cap when that is more
            statsCell.width(w > maxW ? maxW : Math.min(maxW, w + (h > maxH ? bar : 0f)))
                    .height(h > maxH ? maxH : Math.min(maxH, h + (w > maxW ? bar : 0f)));
            statsPanel.invalidate(); // a cell's new size does not invalidate its table
        }
    }

    /** MATCH-UX-4: key T and the dock's button: the live team sheets over the pitch, on or off */
    public void toggleSheets() {
        if (sheetsOverlay.isVisible()) {
            sheetsOverlay.setVisible(false);
            return;
        }
        if (statsPanel.isVisible()) {
            return; // the stats panel owns the pitch while it is up
        }
        if (sheetsOverlay.getStage() == null) {
            stage.addActor(sheetsOverlay);
        }
        sheetsShownAt = -1;
        sheetsOverlay.setVisible(true);
        layoutSheets();
    }

    public boolean sheetsShown() {
        return sheetsOverlay.isVisible();
    }

    private final java.util.Map<com.rndmodgames.futtoboru.data.Player, Double> sheetSpreads = new java.util.HashMap<>();

    /** D46: the manager's doubt about the man at a place: none for his own men, the club's view of a stranger otherwise */
    private double markSpread(boolean home, int slot) {
        com.rndmodgames.futtoboru.data.Player p = playerOf.apply(MatchEvent.ref(home ? 0 : 1, slot));
        if (p == null) {
            return 0;
        }
        return sheetSpreads.computeIfAbsent(p, q -> {
            com.rndmodgames.futtoboru.system.SaveGame save = gameRef.getCurrentGame();
            return com.rndmodgames.futtoboru.engine.recruitment.Perception.isOwn(save, q) ? 0.0
                    : com.rndmodgames.futtoboru.tables.player.PlayerDetailData.markSpread(
                            com.rndmodgames.futtoboru.engine.recruitment.Perception.report(save, q, gameRef.random()));
        });
    }

    /** MATCH-UX-4: the sheets follow the match (a fresh read every ten match seconds), over the pitch above the transport bar */
    private void layoutSheets() {
        if (!sheetsOverlay.isVisible()) {
            return;
        }
        if (statsPanel.isVisible()) {
            sheetsOverlay.setVisible(false);
            return;
        }
        long at = live.world().tickCount() / (10L * live.events().tickHz());
        if (at != sheetsShownAt) {
            sheetsShownAt = at;
            sheetsOverlay.refresh(
                    TeamSheetsOverlay.of(live, match, surnameOf,
                            (home, place) -> benchSurname(home ? Team.HOME : Team.AWAY, place), this::markSpread),
                    homeClub.getName(), awayClub.getName());
        }
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        sheetsOverlay.layout(0f, TransportBar.height(), pitchWidth(worldW), worldH - TransportBar.height());
        sheetsOverlay.toFront();
    }

    /** Keeps the panel centred over the pitch (left of the ticker column). */
    private void layoutStats() {
        if (!statsPanel.isVisible()) {
            return;
        }
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        capStats(worldW, worldH);
        statsPanel.pack();
        statsPanel.setPosition((worldW - UiTheme.size("ticker.w")) / 2f - statsPanel.getWidth() / 2f,
                worldH / 2f - statsPanel.getHeight() / 2f);
    }

    private void refreshScore() {
        // MD-02d: a lead-in (and the card before it) shows the clock and score of its own frames, not the world's
        boolean leadIn = playback.phase() == ClipPlayback.Phase.LEAD_IN;
        int home = leadIn ? heldHome : live.homeGoals();
        int away = leadIn ? heldAway : live.awayGoals();
        long tick = !leadIn ? live.world().tickCount() : leadInPlaying ? viewer.shownTick() : playback.resumeTick();
        boolean secondHalf = leadIn ? tick > live.totalTicks() / 2 : live.inSecondHalf();
        boolean replayed = viewer.replaying() && !leadInPlaying;
        // FIX-ET-WATCH: once over, a tie that went to extra time shows its recorded score, marked a.e.t.
        int[] shown = shownScore(match, home, away, over() && !leadIn && !replayed);
        boolean aet = shown[2] == 1;
        home = shown[0];
        away = shown[1];
        scoreLabel.setText(scoreLine(homeClub.getName(), home, away, awayClub.getName(), aet));
        MatchEventLog log = live.events();
        int minute = log.minuteOf(tick);
        String replayTag = LanguageModLoader.getValue("watch_replay_tag");
        minuteLabel.setText(aet ? LanguageModLoader.getValue("fix_et_watch_after_extra_time")
                        : over() ? LanguageModLoader.getValue(frame.darkStop() ? "view_darkstop_caption" : "watch_full_time")
                                : LanguageModLoader.format("match_goal_minute", minute));
        String clockLine = aet ? LanguageModLoader.getValue("fix_et_watch_aet_mark")
                : Scoreboard.clockText(minute, secondHalf, over());
        scoreboard.set(home, away, replayed ? Scoreboard.withReplayTag(clockLine, replayTag) : clockLine);
    }

    /** MD-02a: the strip centred at the top of the pitch, left of the ticker column. */
    private void layoutScoreboard() {
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();
        scoreboard.fitTo(pitchWidth(worldW)); // MATCH-UX-8: never into the ticker column
        scoreboard.pack();
        scoreboard.setPosition(Math.round(scoreboardX(worldW, scoreboard.getWidth())),
                Math.round(worldH - scoreboard.getHeight() - UiTheme.space("sm")));
        timeline.sync(eventsRead);
        if (!viewer.replaying()) {
            timeline.select(-1L); // MATCH-UX-10: the mark lights only while its replay plays
        }
        timeline.setSize(scoreboard.getWidth(), timeline.getPrefHeight());
        timeline.setPosition(scoreboard.getX(), scoreboard.getY() - timeline.getHeight());
        float stripW = Math.min(scoreboard.getWidth(), pitchWidth(worldW)); // never into the ticker column
        strip.setSize(stripW, strip.getPrefHeight());
        strip.setPosition(Math.round(scoreboardX(worldW, stripW)), timeline.getY() - strip.getHeight());
        strip.setVisible(!intro.active() && !statsPanel.isVisible());
    }

    /** STAT-WIDGETS: saves where the panels are (the preferences, never the save) */
    private void savePanels() {
        if (preferences != null && preferences.prefs != null) {
            preferences.updateStatPanels(panelLayout);
        }
    }

    /**
     * STAT-WIDGETS: keeps the panels over the pitch, wholly inside the window left of the ticker column; their words
     * refresh twice a second from the event log (read only). They stay away from the pre-match scene and the stats sheet.
     */
    private void layoutPanels(float delta) {
        panels.setAllowed(!intro.active() && !statsPanel.isVisible());
        panelsAge += delta;
        if (panels.consumeDirty() || panelsAge >= PANELS_REFRESH_SECONDS) {
            panelsAge = 0f;
            int year = match.getMatchDateTime() != null ? match.getMatchDateTime().getYear() : 0;
            MatchStats stats = MatchStats.fromEvents(live.events(), tally);
            strip.update(stats, year);
            panels.update(stats, year, MatchMarks.of(live.events(), managerSide.ordinal()));
        }
        panels.layout(pitchWidth(stage.getViewport().getWorldWidth()), stage.getViewport().getWorldHeight());
    }

    /** MD-02a: the room over the pitch (the window left of the ticker column), in UI units. */
    static float pitchWidth(float worldW) {
        return Math.max(0f, worldW - UiTheme.size("ticker.w"));
    }

    /** MD-02a: the strip's left edge, centred over the pitch, never off its left side. */
    static float scoreboardX(float worldW, float stripW) {
        return Math.max(0f, (pitchWidth(worldW) - stripW) / 2f);
    }

    private void rebuildLines() {
        lines.clearChildren();
        float lineW = UiTheme.size("ticker.line.w");
        float wordsW = lineW - UiTheme.size("col.short") * 0.8f;
        for (TickerRow row : rows(printed, text)) {
            VisLabel minute = new WrapLabel(row.minute());
            minute.setColor(UiTheme.color("ticker.ink.soft"));
            VisLabel words = new WrapLabel(row.text());
            words.setWrap(true);
            words.setColor(UiTheme.color(row.colour()));
            if (row.strong()) {
                words.setFontScale(UiTheme.fontScale("subheading.minor"));
            }
            if (row.goalTick() >= 0) { // MATCH-UX-12: a click on a goal's row replays that goal
                final long tick = row.goalTick();
                com.badlogic.gdx.scenes.scene2d.utils.ClickListener replay = new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
                    @Override
                    public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y) {
                        replayIncident(tick);
                    }
                };
                minute.addListener(replay);
                words.addListener(replay);
            }
            lines.add(minute).top().left().width(UiTheme.size("col.short") * 0.8f);
            if (row.labelKey() == null) {
                lines.add(words).width(wordsW).left().padBottom(UiTheme.space("xs")).row();
                continue;
            }
            // MD-02g: a voice's line carries its small label (captain, trainer, crowd) above the words
            VisTable said = new VisTable();
            VisLabel voice = new WrapLabel(LanguageModLoader.getValue(row.labelKey()));
            voice.setColor(UiTheme.color("ticker.ink.soft"));
            said.add(voice).left().row();
            said.add(words).width(wordsW).left();
            lines.add(said).width(wordsW).left().padBottom(UiTheme.space("xs")).row();
        }
        scroll.setScrollPercentY(0f);
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        sounds.dispose(); // SND-05: every voice stops
        viewer.dispose();
        batch.dispose();
        stage.dispose();
        if (shellSkin != null) {
            com.rndmodgames.futtoboru.ui.shell.ShellSkin.release(shellSkin);
            shellSkin = null;
        }
    }

    /**
     * U-20 lane C: the theme's buttons and fonts on the controls dock (the same walker the game screen runs on its
     * stage; cheap when nothing changed). The ticker paper, its ink and the pitch are not touched.
     */
    private void dressDock() {
        if (!shellSkinTried) {
            shellSkinTried = true;
            if (themedDock()) {
                try {
                    shellSkin = com.rndmodgames.futtoboru.ui.shell.ShellSkin.acquire();
                } catch (RuntimeException | LinkageError noSkin) {
                    Log.warn(Log.UI_MATCH, "MatchWatchView", "theme skin unavailable, controls stay plain: " + noSkin);
                }
            }
        }
        if (shellSkin != null) {
            shellSkin.dressGame(dock);
            if (transportBar != null) {
                shellSkin.dressGame(transportBar);
            }
        }
    }
}
