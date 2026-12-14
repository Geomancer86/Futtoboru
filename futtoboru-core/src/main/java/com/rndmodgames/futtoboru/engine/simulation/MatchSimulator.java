package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * Plays one match of the game (P2-2, E-17a): freezes both team sheets on the match at kick-off (G-01,
 * {@link TeamSheets#kickOff}), asks its {@link MatchEngine} for the score and scorers ({@link InstantMatchEngine} by
 * default, the ECS engine when the world was made with it or Settings selects it, see {@link MatchEngines}, and the
 * instant result again as the fallback when the ECS engine fails, E06-PLUMB), writes them into the
 * {@link Match}, then adds the goal minutes and the gate. Everything that follows from a result is
 * {@link MatchResultRecorder#record(Match)}.
 *
 * @author Geomancer86
 */
public class MatchSimulator {

    private final SaveGame currentGame;
    private final RandomSource root;
    private final MatchEngine engine;
    /** TRAVEL-01: the travel numbers of the game's data (the code defaults without a database) */
    private final com.rndmodgames.futtoboru.engine.travel.TravelRules travelRules;
    /** ENG-DARKSTOP: the atmosphere era table of the game's data (the darkness law); null without a database */
    private final com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra atmosphere;

    /** Draws from the game's random source ({@code game.random()}) with the selected engine. */
    public MatchSimulator(Futtoboru gameInstance) {
        this(gameInstance, Futtoboru.randomOf(gameInstance));
    }

    /**
     * @param root each match draws from {@code root.fork("match:" + id)}, its gate from {@code fork("gate:" + id)},
     *             its goal minutes from {@code fork("minutes:" + id)} (G-03), its injuries from
     *             {@code fork("injuries:" + id)} (G-02) and its weather from
     *             {@code fork("weather:" + date + ":" + ground)}, so a result depends on the seed and the match, not on
     *             the order the day's matches are played
     */
    public MatchSimulator(Futtoboru gameInstance, RandomSource root) {
        this(gameInstance, root, MatchEngines.forGame(gameInstance.getCurrentGame()));
    }

    /** MATCH-02: the secretary's club, whose interval word follows his orders; null when he has none. */
    private static Long playerClubIdOf(SaveGame game) {
        Club mine = game != null ? game.getCurrentClub() : null;
        return mine != null ? mine.getId() : null;
    }

    public MatchSimulator(Futtoboru gameInstance, RandomSource root, MatchEngine engine) {
        this.currentGame = gameInstance.getCurrentGame();
        this.root = root;
        this.engine = engine;
        com.rndmodgames.futtoboru.system.DatabaseLoader db = gameInstance.getDatabase();
        this.travelRules = com.rndmodgames.futtoboru.engine.travel.TravelRules.of(db != null ? db.getGameData() : null);
        this.atmosphere = db != null && db.getGameData() != null ? db.getGameData().atmosphere() : null;
    }

    /** The engine deciding this simulator's results. */
    public MatchEngine engine() {
        return engine;
    }

    /** A match readied for its engine (fixture built, kick-off sheets and injuries written on the match). */
    public static final class Prepared {
        private final Match match;
        private final Club homeClub;
        private final Club awayClub;
        private final String matchKey;
        private final boolean neutral;
        private final MatchFixture fixture;
        /** ENG-DARKSTOP: the minute the referee stops it for bad light (ENG-FOGSTOP: or fog), 0 = none */
        private final int darkMinute;
        /** ENG-FOGSTOP: why the referee stops it ({@link DarkStops#WHY} or {@link FogStops#WHY}), null = no stop */
        private final String stopWhy;

        private Prepared(Match match, Club homeClub, Club awayClub, String matchKey, boolean neutral,
                MatchFixture fixture) {
            this(match, homeClub, awayClub, matchKey, neutral, fixture, 0, null);
        }

        private Prepared(Match match, Club homeClub, Club awayClub, String matchKey, boolean neutral,
                MatchFixture fixture, int darkMinute, String stopWhy) {
            this.darkMinute = darkMinute;
            this.stopWhy = darkMinute > 0 ? stopWhy : null;
            this.match = match;
            this.homeClub = homeClub;
            this.awayClub = awayClub;
            this.matchKey = matchKey;
            this.neutral = neutral;
            this.fixture = fixture;
        }

        public Match match() {
            return match;
        }

        public Club homeClub() {
            return homeClub;
        }

        public Club awayClub() {
            return awayClub;
        }

        public MatchFixture fixture() {
            return fixture;
        }

        /** ENG-DARKSTOP: the minute the referee stops this match for bad light, 0 when it is played out (or fogbound). */
        public int darkMinute() {
            return DarkStops.WHY.equals(stopWhy) ? darkMinute : 0;
        }

        /** ENG-FOGSTOP: the minute the referee stops this match for fog, 0 when it is played out (or stopped for dark). */
        public int fogMinute() {
            return FogStops.WHY.equals(stopWhy) ? darkMinute : 0;
        }

        /** ENG-FOGSTOP: the minute the referee stops this match (bad light or fog), 0 when it is played out. */
        public int stopMinute() {
            return darkMinute;
        }

        /** ENG-FOGSTOP: why the referee stops it ({@link DarkStops#WHY}, {@link FogStops#WHY}), null when he does not. */
        public String stopWhy() {
            return stopWhy;
        }
    }

    /** NAT-19: a prepared match for an international: a transient match (never in the save) and its stand-in clubs. */
    public static Prepared preparedFor(Match match, Club homeClub, Club awayClub, MatchFixture fixture) {
        return new Prepared(match, homeClub, awayClub, fixture.matchKey(), false, fixture);
    }

    /**
     * E-21f: the prepared match readied to be watched, on the same stream {@link #compute} uses, so watching it to the
     * end gives the outcome {@code compute} gives. Null when the engine has nothing to watch (the instant result).
     */
    public WatchedMatch watch(Prepared p) {
        return engine.watch(p.fixture, root.fork("match:" + p.matchKey));
    }

    /** F-07: a played match that can be watched again: ECS-played with its kick-off sheets and its seed's key saved. */
    public static boolean canWatchAgain(Match match) {
        return match != null && Boolean.TRUE.equals(match.getIsPlayed()) && match.getEngineVersion() != null
                && match.getEventLog() != null && match.getEventLog().startsWith("E1:") && match.getHomeSheet() != null
                && match.getAwaySheet() != null && match.getHomeClubId() != null && match.getAwayClubId() != null;
    }

    /**
     * F-07: a played match rebuilt as it was kicked off (frozen sheets and injuries on the match, ground, weather, era
     * by its date) on its own stream {@code root.fork("match:" + key)}, with its saved orders; nothing is written on the
     * match. Null when {@link #canWatchAgain} is false or a club is gone.
     */
    public Replay replay(Match match) {
        if (!canWatchAgain(match)) {
            return null;
        }
        Club homeClub = currentGame.getClubById(match.getHomeClubId());
        Club awayClub = currentGame.getClubById(match.getAwayClubId());
        if (homeClub == null || awayClub == null) {
            return null;
        }
        String matchKey = matchKeyOf(match);
        boolean neutral = NeutralVenues.isNeutral(match);
        String groundKey = neutral && match.getVenue() != null ? match.getVenue() : MatchWeather.groundOf(homeClub);
        MatchWeather weather = MatchWeather.of(root,
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null, groundKey);
        MatchFixture fixture = new MatchFixture(matchKey, homeClub, awayClub, match.getMatchDateTime(), weather,
                neutral, match.getHomeSheet(), match.getAwaySheet(), match.getHomeInjuries(), match.getAwayInjuries(),
                InjuryRules.current(), match.getEngineSnapshot(), competitionDataId(currentGame, match),
                abandonMinuteOf(match)).withAnachronism(WorldOptions.anachronism(currentGame))
                .withVenue(neutral ? match.getVenue() : null).withExhibition(match.getExhibition())
                .withContinental(match.isContinental())
                .withAbandonWhy(DarkStops.stopped(match) ? match.getAbandonedWhy() : null); // ENG-FOGSTOP: the caption
        // TAC-08: the readings the match was played with (none before TAC-08: played and replayed without)
        com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding[] read =
                com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding.decodePair(match.getUnderstanding());
        fixture = fixture.withUnderstanding(read[0], read[1]);
        return new Replay(new Prepared(match, homeClub, awayClub, matchKey, neutral, fixture),
                new EcsMatchEngineAdapter(),
                match.getSeed() != null ? RandomSource.seeded(match.getSeed()) : root.fork("match:" + matchKey), match);
    }

    /** F-07: the rebuilt match; {@link #start} gives a fresh world to watch, {@link #matchesRecord} checks it. */
    public static final class Replay {
        private final Prepared prepared;
        private final EcsMatchEngineAdapter adapter;
        private final RandomSource rng;
        private final Match match;

        private Replay(Prepared prepared, EcsMatchEngineAdapter adapter, RandomSource rng, Match match) {
            this.prepared = prepared;
            this.adapter = adapter;
            this.rng = rng;
            this.match = match;
        }

        public Prepared prepared() {
            return prepared;
        }

        /**
         * The match readied again from tick 0 with its saved orders queued (a new world each call), at the clock it
         * was played at (E-19d: the saved tick profile; a match saved before it played at 30 Hz).
         */
        public WatchedMatch start() {
            return adapter.replay(prepared.fixture, rng,
                    com.rndmodgames.futtoboru.match.ecs.TickProfile.decode(match.getTickProfile()),
                    match.getOrders() == null ? java.util.List.of()
                            : com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.decode(match.getOrders()));
        }

        /** CUP65-04: the record's scorers are the ninety minutes' own, then any extra time's (appended after). */
        private boolean startsWith(java.util.List<Long> record, java.util.List<Long> played) {
            return com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore.played(match)
                    ? record.size() >= played.size() && record.subList(0, played.size()).equals(played)
                    : played.equals(record);
        }

        /** True when the rebuild plays to the saved score, scorers and events (same engine, same data). */
        public boolean matchesRecord() {
            if (!com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.ENGINE_VERSION.equals(match.getEngineVersion())) {
                return false;
            }
            WatchedMatch w = start();
            w.playToEnd();
            MatchOutcome o = w.outcome();
            // FIX-ET-WATCH: extra time (instant, after the match: goals with no scorers or events) is not in the
            // rebuild; its goals are the record less the ninety minutes, shown after the play (never below them)
            boolean scoreMatches = com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore.played(match)
                    ? com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore.goals(match, o.homeGoals(),
                            o.awayGoals()) != null
                    : match.getHomeGoals() != null && match.getAwayGoals() != null
                            && o.homeGoals() == match.getHomeGoals() && o.awayGoals() == match.getAwayGoals();
            return scoreMatches
                    && startsWith(match.getHomeScorerIds(), o.homeScorerIds())
                    && startsWith(match.getAwayScorerIds(), o.awayScorerIds())
                    && java.util.Objects.equals(o.eventLog(), match.getEventLog());
        }
    }

    /** E-19d: data id of the match's competition (null: a friendly, or a competition made without one). */
    static String competitionDataId(SaveGame game, Match match) {
        return com.rndmodgames.futtoboru.engine.era.EraRules.competitionOf(game, match);
    }

    /**
     * E-05 (S10): the minute the referee abandons {@code match} (a total lamp failure fixed on its exhibition plan when
     * the offer was accepted), 0 for every other match, so no seeded result moves unless an exhibition is involved.
     */
    static int abandonMinuteOf(Match match) {
        if (match.getExhibition() != null) {
            return match.getExhibition().abandonAtMinute();
        }
        // ENG-DARKSTOP: a played match the referee stopped for bad light is rebuilt to the same minute (watch again)
        return DarkStops.stopped(match) ? match.getAbandonedAtMinute() : 0;
    }

    /**
     * The key of the match's streams; ENG-DARKSTOP: the replay of a meeting voided for bad light plays on streams of
     * its own ({@code "<id>#dark<n>"}), so it is a new match, not the voided one again.
     */
    static String matchKeyOf(Match match) {
        String key = match.getId() != null ? String.valueOf(match.getId())
                : match.getHomeClubId() + "-" + match.getAwayClubId() + "@" + match.getMatchDateTime();
        return DarkStops.voids(match) > 0 ? key + "#dark" + DarkStops.voids(match) : key;
    }

    /** Simulate a match and generate result: prepare, compute, apply. */
    public boolean simulateMatch(Match match) {
        Prepared prepared = prepare(match);
        if (prepared == null) {
            return false;
        }
        apply(prepared, compute(prepared));
        return true;
    }

    /**
     * Step 1 (single thread): validates the match, freezes the team sheets and rolls the injuries on it, builds the
     * fixture. Null when the match cannot be played.
     */
    public Prepared prepare(Match match) {
        if (match == null || match.getIsPlayed()) {
            return null; // Match already played or invalid
        }

        // CRITICAL: Validate teams exist before simulation
        if (match.getHomeClubId() == null || match.getAwayClubId() == null) {
            Log.error(Log.ENGINE_MATCH, "MatchSimulator", "Cannot simulate match - missing teams (Home: " +
                match.getHomeClubId() + ", Away: " + match.getAwayClubId() + ")");
            return null;
        }

        Club homeClub = currentGame.getClubById(match.getHomeClubId());
        Club awayClub = currentGame.getClubById(match.getAwayClubId());

        if (homeClub == null || awayClub == null) {
            Log.error(Log.ENGINE_MATCH, "MatchSimulator", "Cannot simulate match - club not found (Home ID: " +
                match.getHomeClubId() + ", Away ID: " + match.getAwayClubId() + ")");
            return null;
        }

        // One stream per match (P2-0)
        String matchKey = matchKeyOf(match);

        // G-01: the team sheets at kick-off, frozen on the match
        TeamSheet homeSheet = TeamSheets.kickOff(match, homeClub, true, currentGame, root);
        TeamSheet awaySheet = TeamSheets.kickOff(match, awayClub, false, currentGame, root);
        // TAC-08: both sides' familiarity and cohesion at kick-off, the AI's as the player's (D31); a club's first match
        // seeds it at the neutral point; frozen on the match so a replay and the report read the same numbers
        com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding homeUnderstanding =
                com.rndmodgames.futtoboru.engine.team.Understanding.prepare(currentGame, homeClub, homeSheet);
        com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding awayUnderstanding =
                com.rndmodgames.futtoboru.engine.team.Understanding.prepare(currentGame, awayClub, awaySheet);
        match.setUnderstanding(com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding.encodePair(homeUnderstanding,
                awayUnderstanding));
        // MD-01d: each AI secretary says his word to the men (no draws; it moves spirits on Monday, never the score)
        com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.atKickOff(match, homeClub, awayClub, currentGame);

        // TRAVEL-01: the away side's journey (cost, tiredness, a late arrival): home and neutral matches are untouched
        boolean neutralTie = NeutralVenues.isNeutral(match);
        com.rndmodgames.futtoboru.engine.travel.Travel.atKickOff(travelRules, match, neutralTie, homeClub, awayClub,
                InstantMatchEngine.onField(awaySheet, awayClub), root.fork("travel:" + matchKey),
                match.getMatchDateTime(), com.rndmodgames.futtoboru.engine.career.CareerLanguages.tourFactor(currentGame, awayClub, homeClub),
                awayClub != currentGame.getCurrentClub()); // CAREER-11; FIX-ARGMONEY: an AI club's fare is cut to its means

        // G-02 (D19-3): men hurt during the match, on their own stream (the other draws stay the same); the engine
        // weighs them (the instant result: a passenger is worth less from his minute on, a man carried off nothing)
        InjuryRules injuryRules = InjuryRules.current();
        RandomSource injuries = root.fork("injuries:" + matchKey);
        // RULE-EFF1: dangerous play a foul from 1892, a little fewer knocks (1 before: the same draws as ever)
        double lawKnocks = MatchInjuries.lawKnockFactor(
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null,
                competitionDataId(currentGame, match),
                com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(homeClub)); // ER65-01 / POL-01: the scoped read
        match.setHomeInjuries(MatchInjuries.roll(InstantMatchEngine.onField(homeSheet, homeClub), injuryRules,
                injuries.fork("home"), lawKnocks));
        match.setAwayInjuries(MatchInjuries.roll(InstantMatchEngine.onField(awaySheet, awayClub), injuryRules,
                injuries.fork("away"), lawKnocks));

        // P2-14: a neutral ground (cup semi-final or final) has no home advantage and its own weather
        boolean neutral = NeutralVenues.isNeutral(match);
        String groundKey = neutral && match.getVenue() != null ? match.getVenue() : MatchWeather.groundOf(homeClub);
        MatchWeather weather = MatchWeather.of(root,
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null, groundKey);
        // ENG-DARKSTOP: from the 1889 law the referee may stop a match running into the dark, on its own stream and
        // before either engine plays, so both stop at the same minute (an exhibition keeps its lamps' minute)
        int abandon = abandonMinuteOf(match);
        int dark = abandon > 0 ? 0 : DarkStops.decide(atmosphere, match, homeClub, neutral,
                neutral ? NeutralVenues.stadiumOf(match, currentGame) : homeClub.getStadium(),
                root.fork("darkstop:" + matchKey));
        // ENG-FOGSTOP: the fog may thicken until the referee cannot see both goals, on a stream of its own (the dark
        // draws are as before); at most one stop a match: the earlier of the two
        int fog = abandon > 0 ? 0 : FogStops.decide(atmosphere, match, homeClub, weather,
                root.fork("fogstop:" + matchKey));
        String stopWhy = null;
        if (fog > 0 && (dark == 0 || fog < dark)) {
            dark = fog;
            stopWhy = FogStops.WHY;
        } else if (dark > 0) {
            stopWhy = DarkStops.WHY;
        }
        MatchFixture fixture = new MatchFixture(matchKey, homeClub, awayClub, match.getMatchDateTime(),
                weather, neutral, homeSheet, awaySheet, match.getHomeInjuries(), match.getAwayInjuries(), injuryRules,
                null, competitionDataId(currentGame, match), abandon > 0 ? abandon : dark)
                .withAnachronism(WorldOptions.anachronism(currentGame)).withVenue(neutral ? match.getVenue() : null)
                .withUnderstanding(homeUnderstanding, awayUnderstanding)
                .withExhibition(match.getExhibition()) // ENG-SIGHT-a: the lamps' unlit patches
                .withContinental(match.isContinental()) // FIX-CONTSLICE-b
                .withAbandonWhy(stopWhy); // ENG-FOGSTOP: the viewer's caption
        return new Prepared(match, homeClub, awayClub, matchKey, neutral, fixture, dark, stopWhy);
    }

    /**
     * Step 2 (any thread, E-19a): the engine's outcome for a prepared match. Reads only the fixture and the match's own
     * random stream, so the day's matches may be computed in any order or in parallel with the same results.
     */
    public MatchOutcome compute(Prepared p) {
        if (engine instanceof InstantMatchEngine) {
            return engine.play(p.fixture, root.fork("match:" + p.matchKey));
        }
        try {
            return engine.play(p.fixture, root.fork("match:" + p.matchKey));
        } catch (RuntimeException | AssertionError | StackOverflowError e) {
            // E06-PLUMB: the instant result is the fallback, so a match the ECS engine cannot build or play never
            // stops the season; it is played on the same stream as an instant match would be
            Log.warn(Log.ENGINE_MATCH, "MatchSimulator", "Engine " + engine.id() + " failed on match " + p.matchKey
                    + " (" + e + "), playing the instant result");
            return fallback(p);
        }
    }

    /** E06-PLUMB: the instant result of a prepared match (the fallback when the selected engine fails). */
    MatchOutcome fallback(Prepared p) {
        return new InstantMatchEngine(IntervalWords.hook(playerClubIdOf(currentGame), null, java.util.Map.of(), roomShift(currentGame)))
                .play(p.fixture, root.fork("match:" + p.matchKey));
    }

    /** CAREER-08: a club's secretary's dressing-room shift on its captain's faithfulness to the book */
    static java.util.function.ToDoubleFunction<com.rndmodgames.futtoboru.data.Club> roomShift(
            com.rndmodgames.futtoboru.system.SaveGame game) {
        return club -> game == null ? 0 : com.rndmodgames.futtoboru.engine.career.DressingRoom.adherenceShift(
                com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(game, club));
    }

    /** MATCH-02: true when this simulator's engine is the instant result in two halves (an interval to stop at). */
    public boolean hasInterval() {
        return engine instanceof InstantMatchEngine;
    }

    /**
     * MATCH-02: the instant result of a prepared match with the secretary's own word at the interval ({@code said};
     * null: his standing order), on the same stream as {@link #compute}: the first half is the same draw for draw,
     * only the second half follows the word. AI sides' words are theirs as ever.
     */
    public MatchOutcome computeWithWord(Prepared p, com.rndmodgames.futtoboru.data.IntervalWord said) {
        return computeAtInterval(p, said, java.util.Map.of());
    }

    /**
     * MATCH-03: as {@link #computeWithWord}, with the secretary's calls on his men hurt in the first half
     * ({@code calls} by person id; a man not named gets the trainer's advice).
     */
    public MatchOutcome computeAtInterval(Prepared p, com.rndmodgames.futtoboru.data.IntervalWord said,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls) {
        return computeAtInterval(p, said, calls, null);
    }

    /**
     * SUB-07: as {@link #computeAtInterval(Prepared, com.rndmodgames.futtoboru.data.IntervalWord, java.util.Map)}
     * with the secretary's tactical substitution ({@code sub}; null: the trainer's plan).
     */
    public MatchOutcome computeAtInterval(Prepared p, com.rndmodgames.futtoboru.data.IntervalWord said,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls, InstantSubstitutes.Order sub) {
        return computeAtInterval(p, said, calls, sub, java.util.List.of());
    }

    /**
     * TAC66-14 (INST-PAR): as {@link #computeAtInterval(Prepared, com.rndmodgames.futtoboru.data.IntervalWord,
     * java.util.Map, InstantSubstitutes.Order)} with the secretary's step orders for the second half ({@code steps}:
     * catalogue step codes, {@code TacticSteps#code}), on the same stream: the first half is the same draw for draw.
     */
    public MatchOutcome computeAtInterval(Prepared p, com.rndmodgames.futtoboru.data.IntervalWord said,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls, InstantSubstitutes.Order sub,
            java.util.List<Integer> steps) {
        InstantMatchEngine instant = new InstantMatchEngine(
                IntervalWords.hook(playerClubIdOf(currentGame), said, calls, sub, roomShift(currentGame), steps));
        return instant.play(p.fixture, root.fork("match:" + p.matchKey));
    }

    /**
     * SUB-INSTANT-STOP: as {@link #computeAtInterval(Prepared, com.rndmodgames.futtoboru.data.IntervalWord,
     * java.util.Map, InstantSubstitutes.Order)} with the second half played in stages to 60' and 75' ({@code later}:
     * the secretary's orders by stop minute, a {@link InstantSubstitutes.Order#KEEP} cancels the trainer's change).
     * Goals before a stop never depend on the order given at it. The player's side is the club of the game.
     */
    public MatchOutcome computeStaged(Prepared p, com.rndmodgames.futtoboru.data.IntervalWord said,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls, InstantSubstitutes.Order sub,
            java.util.Map<Integer, InstantSubstitutes.Order> later) {
        return computeStaged(p, said, calls, sub, later, java.util.List.of());
    }

    /** TAC66-14: {@link #computeStaged} with the secretary's step orders given at the interval. */
    public MatchOutcome computeStaged(Prepared p, com.rndmodgames.futtoboru.data.IntervalWord said,
            java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls, InstantSubstitutes.Order sub,
            java.util.Map<Integer, InstantSubstitutes.Order> later, java.util.List<Integer> steps) {
        InstantMatchEngine instant = new InstantMatchEngine(
                IntervalWords.hook(playerClubIdOf(currentGame), said, calls, sub, roomShift(currentGame), steps))
                .withStops(p.homeClub.getId().equals(playerClubIdOf(currentGame)), later);
        return instant.play(p.fixture, root.fork("match:" + p.matchKey));
    }

    /**
     * The outcomes of a day's prepared matches, in the same order. The ECS engine (slow, pure per match) is computed in
     * parallel on a shared daemon pool of {@code min(matches, processors - 1)} threads; the instant engine, or a single
     * match or processor, stays on the calling thread. Same results either way (E-19a).
     */
    public List<MatchOutcome> computeAll(List<Prepared> prepared) {
        return computeAll(null, null, prepared);
    }

    /**
     * PERF-2: as {@link #computeAll(List)} with the player's match ({@code head}, readied by {@code headSimulator})
     * as the day's first task, so it runs beside the others instead of alone before them; its outcome is the list's
     * first, the day's follow in order. Each match reads only its fixture and its own stream
     * ({@code root.fork("match:" + key)}), so the outcomes are those of computing them one by one, in any order.
     * {@code head} null: the day's matches only.
     */
    public List<MatchOutcome> computeAll(MatchSimulator headSimulator, Prepared head, List<Prepared> prepared) {
        return computeAll(headSimulator, head, prepared, null);
    }

    /**
     * CT-01: as above; {@code done} (any thread, may be null) is told each outcome as its match finishes, for the
     * Continue's progress. It only observes: the outcomes and their order are unchanged.
     */
    public List<MatchOutcome> computeAll(MatchSimulator headSimulator, Prepared head, List<Prepared> prepared,
            java.util.function.BiConsumer<Prepared, MatchOutcome> done) {
        List<Supplier<MatchOutcome>> tasks = new ArrayList<>(prepared.size() + 1);
        if (head != null) {
            MatchSimulator sim = headSimulator != null ? headSimulator : this;
            tasks.add(() -> told(done, head, sim.compute(head)));
        }
        for (Prepared p : prepared) {
            tasks.add(() -> told(done, p, compute(p)));
        }
        return run(tasks);
    }

    private static MatchOutcome told(java.util.function.BiConsumer<Prepared, MatchOutcome> done, Prepared p,
            MatchOutcome outcome) {
        if (done != null) {
            done.accept(p, outcome);
        }
        return outcome;
    }

    /** The tasks' outcomes in order: on the pool (ECS engine, two or more tasks and threads), else on this thread. */
    private List<MatchOutcome> run(List<Supplier<MatchOutcome>> tasks) {
        int n = tasks.size();
        int threads = Math.min(n, Runtime.getRuntime().availableProcessors() - 1);
        if (!MatchEngine.ECS.equals(engine.id()) || threads < 2) {
            List<MatchOutcome> out = new ArrayList<>(n);
            for (Supplier<MatchOutcome> task : tasks) {
                out.add(task.get());
            }
            return out;
        }
        ExecutorService pool = pool();
        List<Future<MatchOutcome>> futures = new ArrayList<>(n);
        // never more tasks in flight than threads: the shared pool may be larger than this day needs; fair, so the
        // tasks start in the order submitted (PERF-2: the player's match, the longest alone, first)
        Semaphore gate = new Semaphore(threads, true);
        for (Supplier<MatchOutcome> task : tasks) {
            futures.add(pool.submit(() -> {
                gate.acquire();
                try {
                    return task.get();
                } finally {
                    gate.release();
                }
            }));
        }
        List<MatchOutcome> out = new ArrayList<>(n);
        for (Future<MatchOutcome> f : futures) {
            try {
                out.add(f.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while playing the match day", e);
            } catch (ExecutionException e) {
                throw new IllegalStateException("match failed on the pool", e.getCause());
            }
        }
        return out;
    }

    private static ExecutorService sharedPool;

    /** Created once, sized to the machine (processors - 1, at least 2), daemon threads. */
    private static synchronized ExecutorService pool() {
        if (sharedPool == null) {
            int size = Math.max(2, Runtime.getRuntime().availableProcessors() - 1);
            AtomicInteger id = new AtomicInteger();
            sharedPool = Executors.newFixedThreadPool(size, r -> {
                Thread t = new Thread(r, "match-day-" + id.incrementAndGet());
                t.setDaemon(true);
                return t;
            });
        }
        return sharedPool;
    }

    /** E-05 (S10): strikes the goals drawn at {@code abandon} or later off an instant result, keeping scorers in order. */
    static void abandonInstant(Match match, int abandon) {
        int[] keep = new int[2];
        for (int side = 0; side < 2; side++) {
            List<Integer> minutes = side == 0 ? match.getHomeGoalMinutes() : match.getAwayGoalMinutes();
            List<Long> scorers = side == 0 ? match.getHomeScorerIds() : match.getAwayScorerIds();
            int goals = side == 0 ? match.getHomeGoals() : match.getAwayGoals();
            int kept = 0;
            for (int i = 0; i < goals && minutes != null && i < minutes.size(); i++) {
                if (minutes.get(i) != null && minutes.get(i) < abandon) {
                    kept++;
                }
            }
            keep[side] = kept;
            if (minutes != null && minutes.size() > kept) {
                List<Integer> cut = new ArrayList<>(minutes.subList(0, kept));
                if (side == 0) {
                    match.setHomeGoalMinutes(cut);
                } else {
                    match.setAwayGoalMinutes(cut);
                }
            }
            if (scorers.size() > kept) {
                scorers.subList(kept, scorers.size()).clear();
            }
        }
        match.setHomeGoals(keep[0]);
        match.setAwayGoals(keep[1]);
    }

    /**
     * WEATHER-01: a match the secretary chose to play on a frozen or waterlogged ground ({@code Match.groundRisk}) hurts
     * more men with a knock: for each man who took the field, an extra knock with the knock chance times
     * {@code KNOCK_FACTOR - 1} (the engine's own injuries untouched, so no ECS physics changes), on the stream
     * {@code groundrisk:<match>}; a man already hurt in play is not hurt twice. Any other match is untouched.
     */
    private void groundRiskKnocks(Prepared p, Match match) {
        double extra = com.rndmodgames.futtoboru.engine.temporal.GroundCalls.knockFactor(match) - 1.0;
        if (extra <= 0) {
            return;
        }
        InjuryRules base = InjuryRules.current();
        InjuryRules.Rule k = base.get(com.rndmodgames.futtoboru.data.InjuryKind.KNOCK);
        InjuryRules knocksOnly = InjuryRules.of(
                new InjuryRules.Rule(com.rndmodgames.futtoboru.data.InjuryKind.CARRIED_OFF, 0, 1, 1, 0, 1),
                new InjuryRules.Rule(com.rndmodgames.futtoboru.data.InjuryKind.PASSENGER, 0, 1, 1, 0, 1),
                new InjuryRules.Rule(com.rndmodgames.futtoboru.data.InjuryKind.KNOCK, k.chancePerMatch * extra,
                        k.minDays, k.maxDays, 0, 1));
        RandomSource rng = root.fork("groundrisk:" + p.matchKey);
        match.setHomeInjuries(withKnocks(match.getHomeInjuries(),
                MatchInjuries.roll(InstantMatchEngine.onField(p.fixture.homeSheet(), p.homeClub), knocksOnly,
                        rng.fork("home"))));
        match.setAwayInjuries(withKnocks(match.getAwayInjuries(),
                MatchInjuries.roll(InstantMatchEngine.onField(p.fixture.awaySheet(), p.awayClub), knocksOnly,
                        rng.fork("away"))));
    }

    private static List<com.rndmodgames.futtoboru.data.MatchInjury> withKnocks(
            List<com.rndmodgames.futtoboru.data.MatchInjury> hurt,
            List<com.rndmodgames.futtoboru.data.MatchInjury> knocks) {
        List<com.rndmodgames.futtoboru.data.MatchInjury> out = new java.util.ArrayList<>(
                hurt != null ? hurt : List.of());
        for (com.rndmodgames.futtoboru.data.MatchInjury n : knocks) {
            boolean already = false;
            for (com.rndmodgames.futtoboru.data.MatchInjury h : out) {
                already |= h.getPersonId() != null && h.getPersonId().equals(n.getPersonId());
            }
            if (!already) {
                out.add(n);
            }
        }
        return out;
    }


    private static Stadium groundOf(Match match, Club homeClub, boolean neutral) {
        Stadium ground = neutral ? DatabaseLoader.getInstance().getGroundByDataId(match.getVenue()) : null;
        if (ground == null || ground.getCapacity() == null) {
            ground = homeClub.getStadium();
        }
        return ground;
    }

    /** The gate of a match: 60-90% of the capacity by the day's {@code draw} (0-1), times the crowd factors. */
    public static int gateFor(int capacity, double draw, double leagueFactor, double groundFactor) {
        return (int) (capacity * (0.6 + draw * 0.3) * leagueFactor * groundFactor);
    }

    /** REV3-09 (placeholder, D30): a friendly draws this share of the crowd a league match of the same pairing draws */
    public static final double FRIENDLY_SHARE = 0.5;

    /**
     * REV3-09: the gate of a match of {@code type}: a friendly (any non-competitive match) draws {@link #FRIENDLY_SHARE}
     * of the league gate of the same draw; no gate is ever above the ground's capacity.
     */
    public static int gateFor(int capacity, double draw, double leagueFactor, double groundFactor, Match match) {
        double share = match != null && match.getMatchType() != null && match.getMatchType() == Match.FRIENDLY_MATCH
                ? FRIENDLY_SHARE : 1.0;
        return Math.max(0, Math.min(capacity, (int) (gateFor(capacity, draw, leagueFactor, groundFactor) * share)));
    }

    /** CUP65-10 (placeholder, D30): a cup semi-final or final at a neutral ground fills this much of it at the least */
    public static final double NEUTRAL_CUP_FLOOR = 0.85;

    /**
     * CUP65-10: the gate of a cup match at a neutral ground (semi-final, final): the crowd comes from two towns, so the
     * ground fills from {@link #NEUTRAL_CUP_FLOOR} of its capacity to full by the day's {@code draw}; never above the
     * capacity, never below {@code gate}. Any other match keeps {@code gate}.
     */
    public static int neutralCupGate(Match match, int capacity, double draw, int gate) {
        if (match == null || !NeutralVenues.isNeutral(match) || match.getMatchType() == null
                || match.getMatchType() != Match.CUP_MATCH) {
            return gate;
        }
        int lifted = (int) (capacity * (NEUTRAL_CUP_FLOOR + (1 - NEUTRAL_CUP_FLOOR) * draw));
        return Math.max(gate, Math.min(capacity, lifted));
    }

    /** R88-05: the days a ground's tickets are sold over (the day of the match and the 7 before) */
    public static final int SELLING_DAYS = 8;

    /**
     * R88-05: the least a neutral cup tie sells a day, so the money booked from the sales matches the crowd
     * {@link #neutralCupGate} records (before, the sale ran on the home club's ordinary model while the crowd was lifted
     * to the floor, a semi-final of 21,630 booking the takings of a few hundred). 0 for any other match.
     */
    public static int neutralCupDailyFloor(Match match, int capacity) {
        if (neutralCupGate(match, capacity, 0.0, 0) <= 0) {
            return 0;
        }
        return (int) Math.ceil(capacity * NEUTRAL_CUP_FLOOR / SELLING_DAYS);
    }

    /**
     * ENG65M-04 (D31): the least a domestic cup tie (R88B-01: and a League match) sells on each of its remaining sale days, so the money booked
     * reaches the crowd the result records ({@link #expectedGate}, the middle draw of {@link #gate}): the rest of that
     * crowd, less the {@code sold} so far, over the days left (the match day counted). Before it the sale ran on the
     * League model (about 58% of the ground) and only on the days the tie was known, while the result recorded 60-90%
     * of the ground: an FA Cup tie booked about 0.11 a head against a League gate's 0.15 at a dearer price, a replay
     * drawn four days out 0.04 (Bournemouth v Brentford, 12,585 recorded and 520 booked). 0 for a League match, a
     * friendly. ENG65MB-04: a continental and a charity cup tie have it too (the exclusion left their sale at the League model's
     * 58% against a recorded crowd of 60-90%: 0.139 and 0.07-0.12 a head against the League's 0.207). Any club alike; the price is untouched.
     *
     * @param daysLeft whole days to the match (0 on the day)
     */
    public static int cupDailyFloor(SaveGame game, Match match, Club home, int sold, long daysLeft) {
        // R88B-01 (D31): a home League match too: its sale reached 2-4d a head against the 5d asked and similar crowds
        // booked 2-3x apart; the holders of season tickets come free on the day, so they are not sold
        boolean league = match != null && match.getMatchType() != null && match.getMatchType() == Match.LEAGUE_MATCH
                && match.getVenue() == null;
        if (match == null || home == null || match.getMatchType() == null
                || (match.getMatchType() != Match.CUP_MATCH && !league)
                || daysLeft < 0) {
            return 0;
        }
        int free = league ? com.rndmodgames.futtoboru.engine.finances.SeasonTickets.holdersAt(home, match) : 0;
        int rest = expectedGate(game, match, home) - free - Math.max(0, sold);
        return rest <= 0 ? 0 : (int) Math.ceil(rest / (double) (daysLeft + 1));
    }

    /**
     * ENG65C-03: the even share of a League match's or home cup tie's aim still to sell a day ({@code LeagueGate.expectedSale}
     * of the ground times {@code multiplier}, the day's crowd factors: curve, visitor, price, mood), less the holders who
     * come free and the {@code sold} so far, over the days left (the match day counted); 0 once reached; -1 for a match
     * with no aim (a friendly, a neutral ground: their own models).
     */
    public static int aimedDaily(SaveGame game, Match match, Club home, int sold, long daysLeft, int capacity,
            double multiplier) {
        if (!onSaleModel(match) || home == null || daysLeft < 0) {
            return -1;
        }
        int free = match.getMatchType() == Match.LEAGUE_MATCH
                ? com.rndmodgames.futtoboru.engine.finances.SeasonTickets.holdersAt(home, match) : 0;
        int aim = (int) Math.min(capacity, com.rndmodgames.futtoboru.engine.finances.LeagueGate.expectedSale(capacity) * multiplier);
        int rest = aim - free - Math.max(0, sold);
        return rest <= 0 ? 0 : (int) Math.ceil(rest / (double) (daysLeft + 1));
    }

    /**
     * MATCH-UX-9: the gate the pre-match card shows before the match is played: the same model as the result with the
     * middle draw (75%); 0 when the ground has no capacity. ENG65C-03: a League or cup match at the home ground shows
     * the sale's aim ({@link #saleTarget}), the crowd the sale records.
     */
    public static int expectedGate(SaveGame currentGame, Match match, Club homeClub) {
        Stadium ground = groundOf(match, homeClub, NeutralVenues.isNeutral(match));
        if (ground == null || ground.getCapacity() == null) {
            return 0;
        }
        if (onSaleModel(match)) {
            return saleTarget(currentGame, match, ground.getCapacity(), 1.0);
        }
        return neutralCupGate(match, ground.getCapacity(), 0.5,
                com.rndmodgames.futtoboru.engine.finances.FriendlyDraw.capped(currentGame, match, gateFor(ground.getCapacity(), 0.5,
                com.rndmodgames.futtoboru.engine.finances.LeagueGate.crowdFactor(currentGame, match),
                com.rndmodgames.futtoboru.engine.temporal.GroundCalls.crowdFactor(match)
                * com.rndmodgames.futtoboru.engine.finances.FriendlyDraw.factor(currentGame, match), match))); // ARGMD-06, L4-07
    }

    /** ENG65C-03: an unsold League or cup match's drawn crowd runs from this share of the sale's aim to its mirror above */
    static final double SALE_DRAW_LOW = 0.8;

    /**
     * ENG65C-03: a League or cup match at the home club's ground: its crowd is what the day's sale brings on average
     * ({@code LeagueGate.expectedSale} times the crowd factors: on a crowd curve, the home club's own crowd and the
     * visitor's pull), not 60-90% of the ground times a factor already scaled to that sale. Before it the sale was
     * floored at 0.75 of the ground times the curve's share, 1.31 times the curve: Blackburn, Fulham and Villa drew
     * 1.5-2 times their 1965-66 averages. Neutral grounds and friendlies keep their own models.
     */
    static boolean onSaleModel(Match match) {
        return match != null && match.getMatchType() != null && !NeutralVenues.isNeutral(match)
                && (match.getMatchType() == Match.LEAGUE_MATCH || match.getMatchType() == Match.CUP_MATCH);
    }

    /** ENG65C-03: the crowd the sale aims at on a ground of {@code capacity}, times {@code draw}; never above the ground */
    static int saleTarget(SaveGame game, Match match, int capacity, double draw) {
        double crowd = com.rndmodgames.futtoboru.engine.finances.LeagueGate.expectedSale(capacity)
                * com.rndmodgames.futtoboru.engine.finances.LeagueGate.crowdFactor(game, match)
                * com.rndmodgames.futtoboru.engine.temporal.GroundCalls.crowdFactor(match) * draw;
        return Math.max(0, Math.min(capacity, (int) crowd));
    }

    /**
     * FIX-VIEW-CROWD: the gate {@link #apply} records for this match (FIX-AIBUY: the tickets sold, else a draw on its own stream {@code fork("gate:" + key)}, so
     * asking first never changes it): 60-90% of the capacity of the ground played at (P2-14: a neutral venue) times the
     * crowd factors, 1000-5000 without a capacity. The watch screen fills its stands with it before the result is written.
     */
    public int gate(Prepared p) {
        // FIX-AIBUY: one source of truth: the crowd is what the sale put on the match (tickets sold + the holders come free
        // on the day), the same count the gate book and the takings are made of; the draw only stands for a match
        // nobody sold tickets for (an unsold league fixture of a foreign country, a neutral day without a sale)
        return crowd(p.match.getAttendance(), () -> drawnGate(p));
    }

    /** FIX-AIBUY: the recorded crowd: the sale's count when there is one, else the draw (not asked for when sold) */
    public static int crowd(Integer sold, java.util.function.IntSupplier drawn) {
        return sold != null && sold > 0 ? sold : drawn.getAsInt();
    }

    /** the old draw: 60-90% of the ground's capacity times the crowd factors, on its own stream */
    int drawnGate(Prepared p) {
        RandomSource gate = root.fork("gate:" + p.matchKey);
        Stadium ground = groundOf(p.match, p.homeClub, p.neutral);
        if (ground != null && ground.getCapacity() != null) {
            double draw = gate.nextDouble();
            if (onSaleModel(p.match)) {
                return saleTarget(currentGame, p.match, ground.getCapacity(), SALE_DRAW_LOW + draw * 2 * (1 - SALE_DRAW_LOW));
            }
            return neutralCupGate(p.match, ground.getCapacity(), draw,
                    com.rndmodgames.futtoboru.engine.finances.FriendlyDraw.capped(currentGame, p.match,
                    gateFor(ground.getCapacity(), draw,
                    com.rndmodgames.futtoboru.engine.finances.LeagueGate.crowdFactor(currentGame, p.match), // ALL-01e
                    com.rndmodgames.futtoboru.engine.temporal.GroundCalls.crowdFactor(p.match) // WEATHER-01
                    * com.rndmodgames.futtoboru.engine.finances.FriendlyDraw.factor(currentGame, p.match), p.match))); // ARGMD-06, L4-07
        }
        return 1000 + gate.nextInt(4000); // default attendance if no stadium data
    }

    /** Step 3 (single thread, in the day's order): writes the outcome and the gate on the match. */
    public void apply(Prepared p, MatchOutcome outcome) {
        Match match = p.match;
        Club homeClub = p.homeClub;
        Club awayClub = p.awayClub;
        String matchKey = p.matchKey;

        match.setHomeGoals(outcome.homeGoals());
        match.setAwayGoals(outcome.awayGoals());
        match.setIsPlayed(true);
        match.getHomeScorerIds().clear();
        match.getAwayScorerIds().clear();
        match.getHomeScorerIds().addAll(outcome.homeScorerIds());
        match.getAwayScorerIds().addAll(outcome.awayScorerIds());

        // Goal minutes: the engine's own (E-17, ECS events) when it timed its goals, else drawn (G-03) after the
        // scorers, on their own stream, so scores and scorers never depend on them
        if (outcome.hasGoalMinutes()) {
            match.setHomeGoalMinutes(new java.util.ArrayList<>(outcome.homeGoalMinutes()));
            match.setAwayGoalMinutes(new java.util.ArrayList<>(outcome.awayGoalMinutes()));
        } else {
            // MATCH-01: a result played in two halves puts each goal in its half
            GoalMinutes.assign(match, outcome.halfTime(), outcome.interval() != null ? outcome.interval().cuts() : null,
                    root.fork("minutes:" + matchKey));
        }
        // E-05 (S10): an abandoned match (a total lamp failure) is recorded as played to the minute the referee stopped
        // it. The ECS engine stopped at that minute itself; the instant result drew its minutes above, so the goals
        // from that minute on are struck off (the score then, the scorers in goal order, the kicks)
        int abandon = p.fixture.abandonAtMinute();
        List<PenaltyKicks.Kick> kicks = outcome.penalties();
        if (abandon > 0) {
            if (outcome.eventLog() == null) {
                abandonInstant(match, abandon);
                kicks = kicks == null ? null : kicks.stream().filter(k -> k.minute() < abandon).toList();
            }
            match.setAbandonedAtMinute(abandon);
            match.setAbandonedWhy(p.stopWhy); // ENG-DARKSTOP: the light failed; ENG-FOGSTOP: or the fog came down
        } else {
            match.setAbandonedAtMinute(null);
            match.setAbandonedWhy(null);
        }
        // E-17 (D19-9): every event, compact, for the ticker and the report (null from the instant engine)
        match.setEventLog(outcome.eventLog());
        // MATCH-03: the injuries as the second half left them (the interval's call, a worsening), else as kicked off
        match.setHomeInjuries(outcome.homeInjuries() != null ? outcome.homeInjuries() : p.fixture.homeInjuries());
        match.setAwayInjuries(outcome.awayInjuries() != null ? outcome.awayInjuries() : p.fixture.awayInjuries());
        groundRiskKnocks(p, match);
        // SUB-03: the substitutions made (none before the era allows them; an abandoned match keeps those before it)
        match.clearSubstitutions(); // applied again at the interval or a stop: the outcome is the whole record
        for (com.rndmodgames.futtoboru.data.Substitution s : outcome.substitutions()) {
            if (abandon <= 0 || s.getMinute() < abandon) {
                match.addSubstitution(s);
            }
        }
        // FIX-UI65: the men the foreigners-per-sheet limit kept on at the interval (FIX-QUOTA2), for the report
        match.setSubsRefused(abandon > 0 && abandon <= 45 ? null : outcome.subsRefused());
        // MATCH-02: the word each captain carried into the second half (the full-time line says whether it worked)
        IntervalDecisions interval = outcome.interval();
        // FIX-SUBORDER: a secretary's tactical order the referee never saw carried out (the one substitute already on
        // for a hurt man), for the report; nothing when the match was abandoned before the interval
        java.util.List<com.rndmodgames.futtoboru.data.Substitution> dropped = new java.util.ArrayList<>();
        if (interval != null && !(abandon > 0 && abandon <= 45)) {
            for (com.rndmodgames.futtoboru.data.Substitution d : new com.rndmodgames.futtoboru.data.Substitution[] {
                    InstantSubstitutes.dropped(match.getHomeClubId(), outcome.substitutions(), interval.homeSub()),
                    InstantSubstitutes.dropped(match.getAwayClubId(), outcome.substitutions(), interval.awaySub()) }) {
                if (d != null) {
                    dropped.add(d);
                }
            }
        }
        match.setSubOrdersDropped(dropped);
        match.setHomeIntervalWord(interval != null && interval.homeWord() != null ? interval.homeWord().name() : null);
        match.setAwayIntervalWord(interval != null && interval.awayWord() != null ? interval.awayWord().name() : null);
        // MATCH-04: the toss and the ends chosen (the instant result; null from the ECS engine)
        match.setToss(outcome.toss() != null ? outcome.toss().encode() : null);
        // MATCH-05: the penalty kicks (from the 1891 laws), a scored one at its goal's minute; null when none
        match.setPenalties(PenaltyKicks.encode(PenaltyKicks.withGoalMinutes(kicks,
                match.getHomeGoalMinutes(), match.getAwayGoalMinutes())));
        // REF-01: the officials' names as they stood that day (every match, the AI clubs' too); no draw, no effect
        match.setOfficials(com.rndmodgames.futtoboru.engine.officials.MatchOfficials.encode(
                com.rndmodgames.futtoboru.engine.officials.MatchOfficials.of(currentGame, match, homeClub, awayClub)));
        // F-12b: the team stats counted live (ball control, corners), so the result screen shows what was played
        match.setStats(outcome.stats());
        match.setSightShift(outcome.sight()); // ENG-SIGHT-c: how far each side adapted to the murk (ECS only)
        // F-06: ratings and the man of the match, from the events (or the result for an instant match)
        com.rndmodgames.futtoboru.engine.report.MatchRatings.apply(match, homeClub, awayClub);
        // F-07: what a "watch again" needs to rebuild the match: the engine version and the manager's orders
        match.setEngineVersion(outcome.eventLog() != null ? com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.ENGINE_VERSION : null);
        // E-19d: the clock it was played at, so "watch again" replays it at the same rate
        match.setTickProfile(outcome.tickProfile());
        match.setOrders(outcome.orders());
        // F-07b: the exact engine inputs, so "watch again" never reads today's ratings
        match.setEngineSnapshot(outcome.engineSnapshot());
        // E-22: the exact stream seed, so a later change to the fork naming or the root seed cannot break old replays
        match.setSeed(root.fork("match:" + matchKey).getSeed());

        // Calculate attendance (simple: based on the capacity of the ground played at, P2-14: a neutral venue)
        match.setAttendance(gate(p));

        Log.info(Log.ENGINE_MATCH, "MatchSimulator: " + homeClub.getName() + " " + outcome.homeGoals() +
                " - " + outcome.awayGoals() + " " + awayClub.getName() + " (" + engine.id() + ")");

        // Club statistics, points, cup advancement and match lists: MatchResultRecorder.record (P2-2)
    }
}
