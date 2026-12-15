package com.rndmodgames.futtoboru.engine.simulation;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticInstructions;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.NamedTakers;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * Plays a game fixture on the ECS engine (E-17a, D20): builds the {@link EcsMatchInput} from the two clubs' team
 * sheets frozen at kick-off (G-01) and turns the {@link EcsMatchResult} into a {@link MatchOutcome}. {@code match.ecs}
 * never reads game data; this is the one place that copies it out.
 *
 * - Eleven, shape and style: the frozen {@link com.rndmodgames.futtoboru.data.TeamSheet}: slot i's man plays at the
 *   place's position ({@link TeamShape} maps to the engine's {@link Shape} by label, {@link ClubStyle} to
 *   {@link TeamStyle} by name). The engine needs eleven bodies, so an empty place (a club playing short) gets a
 *   stand-in at the bottom of the rating scale who never scores (interim, until the engine can play with ten).
 * - Ground and weather: {@link MatchFixture#weather()}; home side defends west and kicks off; 2 x 45 minutes; the away
 *   side carries the home advantage ({@code ActionParams.awayNoiseGain}) unless the ground is neutral (E-20).
 * - Toss and wind (ECS-WIND): MATCH-04's {@link MatchToss}, drawn as the instant result draws it, names the toss
 *   winner and his choice; the day's wind ({@link #windOf}) drifts the ball in flight. The toss goes on the outcome
 *   for the report and the feed.
 * - Scorers: the last player of the scoring side to play the ball; an own goal has no scorer.
 * - Penalty kicks (ECS-PEN-TAKER, from 1891): the frozen sheet's penalty man takes them while on the field, else the
 *   next by MATCH-05's rule ({@link #penaltyOrder}); each kick goes on the outcome credited to its taker.
 * - Injuries (ECS-INJ2, FUT-03): on an ECS match men are hurt only in play. The fixture's injury list (the instant
 *   result's per-match roll, kept on the fixture for the instant fallback) is not read: no man starts weakened by it
 *   and none of its men is listed. Men hurt in earlier matches are out by {@code Availability} (never on the sheet)
 *   and play at their own condition. ECS-INJ ({@link EcsInjuries}): the outcome's list of men hurt is the engine's
 *   INJURY events (days out by their severity, on the match's own stream; a stand-in hurt is an unnamed record), each
 *   man once, so the stats (live and stored, {@code MatchStats.fromEvents}) count exactly the list.
 * - Events (E-17): the engine's event log goes on the outcome in its compact saved form, and each goal's minute comes
 *   from its GOAL event, so the match keeps the engine's own timing (no G-03 draw).
 * - Clock (E-19d, D14): a match nobody watches ({@link #play}) runs its competition's {@code unwatched} tick profile
 *   from {@link TickProfiles}; a watched one ({@link #watch}) the {@code watched} profile; a replay the profile it was
 *   played at. The profile goes on the outcome and is saved with the match. ENG-30HZ (FUT-03 A-12 C): the core data
 *   has one clock (30 Hz) for both, so a fixture plays the same match watched or not.
 * - Tactics (TAC-03): each frozen sheet's tactic, compiled for the season ({@link TacticCompiler}), goes to the engine
 *   as {@link TacticKnobs} ({@link #tacticsOf}): the steps' ECS knob deltas, the place notes by position and the
 *   passing game; one entry per in-match order, the order's setting handed to the order. The toss setting decides the
 *   captain's call ({@link MatchToss#draw(MatchWeather, RandomSource, String, String)}). The default tactic is neutral:
 *   bit for bit the match before TAC-03.
 */
public final class EcsMatchEngineAdapter implements MatchEngine {

    static final int HALF_MINUTES = 45;
    /** Ratings of a stand-in for an empty place: the bottom of the 3..23 scale. */
    static final double STAND_IN_RATING = 3;
    /**
     * CAL-01b: rating points taken off every real man's ratings on the way into the engine. The engine is tuned (E-20)
     * on the generated 3d6 scale, where a League side's best eleven averages about 10; the RAT-01 hand ratings (D39)
     * put the same elevens at about 13.2 (tier 3 = 12-16 in the key attributes), which took the engine to 7.5 goals a
     * game. The offset maps the rated scale back onto the engine's: the measured gap between the two populations
     * (League best elevens 13.2, generated best elevens 9.9). Relative strength between men and clubs is kept.
     */
    public static final double RATED_SCALE_OFFSET = 3.3;

    /** B-14: a man's condition (0..100) before training first counts it (the training rules' default start). */
    static final double CONDITION_START = TrainingRules.DEFAULTS.value("condition-start");

    private final EcsMatchEngine engine;
    private final TickProfiles ticks;

    public EcsMatchEngineAdapter() {
        this(new EcsMatchEngine());
    }

    public EcsMatchEngineAdapter(EcsMatchEngine engine) {
        this(engine, TickProfiles.loadDefault());
    }

    /** An adapter with its own tick profiles (tests, calibration). */
    public EcsMatchEngineAdapter(EcsMatchEngine engine, TickProfiles ticks) {
        this.engine = engine;
        this.ticks = ticks;
    }

    /** The clock of a match of this fixture's competition that nobody watches. */
    public TickProfile unwatchedProfile(MatchFixture fixture) {
        return ticks.unwatched(fixture.competition());
    }

    /** The clock of a watched match. */
    public TickProfile watchedProfile() {
        return ticks.watched();
    }

    /**
     * ER65-01b: the era on {@code date} for {@code competition}'s country and family (the scoped read): a friendly
     * (null competition) is not filtered, an Italy-only or League-only event stays out of other matches.
     */
    static com.rndmodgames.futtoboru.system.data.EraProfile.Resolved scopedEra(java.time.LocalDate date,
            String competition) {
        return scopedEra(date, competition, null);
    }

    /**
     * POL-01 / INST-PAR: the one rules read both engines make, {@code EraRules.matchAt}: the game's era profile (the
     * loaded data, the career's Living History / Sandbox schedule) scoped to the competition (its CONT-12 rule block
     * on top), a friendly reading the home country's default. Before INST-PAR this engine read the shipped profile on
     * its own, so a schedule-moved substitute rule or a modded pack reached the instant result only.
     */
    static com.rndmodgames.futtoboru.system.data.EraProfile.Resolved scopedEra(java.time.LocalDate date,
            String competition, String homeCountry) {
        return com.rndmodgames.futtoboru.engine.era.EraRules.matchAt(date, competition, homeCountry);
    }

    /** Season (starting year) of a kick-off: seasons start in July. */
    static int seasonStartYear(java.time.LocalDateTime kickOff) {
        return SeasonWindow.yearOf(kickOff, java.time.Month.JULY); // ARG-PLAY-2
    }

    /**
     * The engine for this fixture's date (F-05): the era's Laws, ball, kit and ground on a copy of the engine's
     * parameters. A fixture without a date plays by the engine as built; one before the 1888-89 season plays by the
     * 1888-89 baseline.
     */
    EcsMatchEngine engineFor(MatchFixture fixture) {
        return engineFor(fixture, TickProfile.of(engine.params()));
    }

    /** As {@link #engineFor(MatchFixture)} on the clock {@code profile} (E-19d). */
    EcsMatchEngine engineFor(MatchFixture fixture, TickProfile profile) {
        if (fixture.kickOff() == null) {
            com.rndmodgames.futtoboru.match.ecs.PhysicsParams clocked = ticks.apply(engine.params(), profile);
            return clocked == engine.params() ? engine
                    : new EcsMatchEngine(clocked, engine.pitchParams(), engine.kit());
        }
        java.time.LocalDate date = fixture.kickOff().toLocalDate();
        if (date.isBefore(java.time.LocalDate.of(1888, 7, 1))) {
            date = java.time.LocalDate.of(1888, 7, 1);
        }
        int year = Math.max(1888, seasonStartYear(fixture.kickOff()));
        // ER65-01: the Laws, ball and kit for the fixture's country and competition (scoped read)
        com.rndmodgames.futtoboru.system.data.EraProfile.Resolved resolved = scopedEra(date, fixture.competition(),
                com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(fixture.home()));
        com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams pitch = pitchParams(fixture); // PITCH-01b: the ground's size
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams params = engine.params().withEra(resolved, year);
        // CAL65-FIX(b): the post-war scoring level goes on after the clock's calibration (ticks.json sets its own
        // dry.rollDrag), so an era value wins; an empty map before 1946 leaves 1888-1939 bit for bit the same
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams clocked = ticks.apply(params, profile)
                .withTuning(EraScoring.ecsTuning(date,
                        com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(fixture.home()), fixture.competition()));
        return new EcsMatchEngine(clocked, pitch,
                com.rndmodgames.futtoboru.match.ecs.body.KitParams.fromEra(resolved));
    }

    @Override
    public String id() {
        return ECS;
    }

    @Override
    public MatchOutcome play(MatchFixture fixture, RandomSource rng) {
        Eleven[] sides = Eleven.pair(fixture);
        Eleven home = sides[0];
        Eleven away = sides[1];
        MatchToss toss = tossOf(fixture, rng);
        boolean[] bare = bareOf(fixture); // PITCH-01b: the ground's wear at kick-off, kept in the snapshot
        // F-16 (D31): AI clubs give a half-time talk; the orders are kept so "watch again" replays the same match
        TickProfile profile = unwatchedProfile(fixture);
        EcsMatchEngine.Live live = engineFor(fixture, profile).start(input(fixture, home, away, toss, bare), rng);
        live.autoTalks(Team.HOME, Team.AWAY);
        live.autoCaptains(Team.HOME, Team.AWAY); // B-17: the captains' orders, logged
        live.autoSubs(Team.HOME, Team.AWAY); // TAC65-10: a booked man taken off under ANY, logged
        while (!live.finished()) {
            live.tick();
        }
        return outcome(home, away, live.result(), live.commands(), fixture, profile, toss, rng, bare);
    }

    @Override
    public WatchedMatch watch(MatchFixture fixture, RandomSource rng) {
        Eleven[] sides = Eleven.pair(fixture);
        Eleven home = sides[0];
        Eleven away = sides[1];
        MatchToss toss = tossOf(fixture, rng);
        boolean[] bare = bareOf(fixture); // PITCH-01b: the ground's wear at kick-off, kept in the snapshot
        TickProfile profile = watchedProfile();
        EcsMatchEngine.Live live = engineFor(fixture, profile).start(input(fixture, home, away, toss, bare), rng);
        // F-16: as headless, both sides get the AI's talk at the break (the manager's assistant); a pick made in the
        // view is ordered after it and overrides it
        live.autoTalks(Team.HOME, Team.AWAY);
        live.autoCaptains(Team.HOME, Team.AWAY); // B-17: the captains' orders, logged
        live.autoSubs(Team.HOME, Team.AWAY); // TAC65-10: a booked man taken off under ANY, logged
        return new WatchedMatch(live,
                () -> outcome(home, away, live.result(), live.commands(), fixture, profile, toss, rng, bare));
    }

    /**
     * F-07: the match readied from tick 0 with its recorded orders queued (they apply at their own ticks), on the clock
     * it was played at (E-19d).
     */
    WatchedMatch replay(MatchFixture fixture, RandomSource rng, TickProfile profile,
            List<com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand> commands) {
        Eleven[] sides = Eleven.pair(fixture);
        Eleven home = sides[0];
        Eleven away = sides[1];
        MatchToss toss = tossOf(fixture, rng);
        boolean[] bare = bareOf(fixture); // PITCH-01b: the ground's wear at kick-off, kept in the snapshot
        EcsMatchEngine.Live live = engineFor(fixture, profile).start(input(fixture, home, away, toss, bare), rng);
        for (com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand c : commands) {
            live.command(c);
        }
        return new WatchedMatch(live,
                () -> outcome(home, away, live.result(), live.commands(), fixture, profile, toss, rng, bare));
    }

    private static MatchOutcome outcome(Eleven home, Eleven away, EcsMatchResult r,
            List<com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand> commands, MatchFixture fixture,
            TickProfile profile, MatchToss toss, RandomSource rng, boolean[] bare) {
        List<Integer> homeMinutes = new ArrayList<>();
        List<Integer> awayMinutes = new ArrayList<>();
        for (MatchEvent e : r.events().of(MatchEventType.GOAL)) {
            (e.side() == Team.HOME ? homeMinutes : awayMinutes).add(e.minute());
        }
        if (homeMinutes.size() != r.homeGoals() || awayMinutes.size() != r.awayGoals()) {
            homeMinutes.clear(); // a goal the log missed: let the simulator draw the minutes
            awayMinutes.clear();
        }
        List<Long> homeScorers = new ArrayList<>();
        List<Long> awayScorers = new ArrayList<>();
        for (EcsMatchResult.Goal g : r.goals()) {
            if (!g.hasScorer()) {
                continue;
            }
            Eleven side = g.scoringTeam() == Team.HOME ? home : away;
            Long id = side.personIds.get(g.slot());
            if (id != null) {
                (g.scoringTeam() == Team.HOME ? homeScorers : awayScorers).add(id);
            }
        }
        // ECS-INJ2: the men hurt are the engine's alone (its INJURY events); the pre-match roll is not played
        InjuryRules rules = fixture.injuryRules() != null ? fixture.injuryRules() : InjuryRules.DEFAULTS;
        List<MatchInjury> homeHurt = EcsInjuries.of(r.events(), Team.HOME, home.personIds, rules, rng);
        List<MatchInjury> awayHurt = EcsInjuries.of(r.events(), Team.AWAY, away.personIds, rules, rng);
        com.rndmodgames.futtoboru.system.Log.debug(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                "EcsMatchEngineAdapter", "Injuries of " + fixture.matchKey() + ": home "
                        + EcsInjuries.describe(homeHurt) + "; away " + EcsInjuries.describe(awayHurt));
        ledger(fixture, commands, r.events());
        return new MatchOutcome(r.homeGoals(), r.awayGoals(), homeScorers, awayScorers, homeMinutes, awayMinutes,
                r.events().encode(),
                commands.isEmpty() ? null : com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.encode(commands),
                EngineSnapshot.encode(home.attendance, home.sheet, home.style, away.sheet, away.style, bare), r.stats(),
                null,
                null, homeHurt, awayHurt, profile.encode(), toss, penalties(home, away, r),
                substitutions(fixture, r.events())) // ER66-09b: the changes on the record, as the instant result's
                .withSight(r.sight()); // ENG-SIGHT-c: how far each side adapted to the murk
    }

    /** AI-LEDGER-1: the orders and changes of each side, tallied when a review switches the ledger on */
    private static void ledger(MatchFixture fixture,
            List<com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand> commands,
            com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog log) {
        if (!com.rndmodgames.futtoboru.engine.report.AiLedger.on()) {
            return;
        }
        ledgerOrders(fixture.home(), fixture.away(), commands);
        for (com.rndmodgames.futtoboru.data.Substitution s : substitutions(fixture, log)) {
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(s.getClubId(),
                    com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.SUB, 1);
        }
    }

    /** AI-LEDGER-1: a shape, style, instruction, plan or step order counts as a reshape for its side's club */
    static void ledgerOrders(Club home, Club away, List<com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand> commands) {
        for (com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand c : commands) {
            if (c.kind() != com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.SUBSTITUTE
                    && c.kind() != com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.TALK) {
                com.rndmodgames.futtoboru.engine.report.AiLedger.hit(c.side() == Team.HOME ? home : away,
                        com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.RESHAPE);
            }
        }
    }

    /**
     * ER66-09b: the substitutes the engine brought on (its SUBSTITUTION events, minute order), as the match records
     * them ({@link com.rndmodgames.futtoboru.data.Substitution}: player ids): the man of the slot then (the sheet's, or
     * an earlier substitute) off, the bench man on, the man who took the gloves when the keeper went off for an
     * outfield man. Empty when nobody came on (every match before 1965). The shoot-out reads who was on the pitch at
     * the final whistle from these, after either engine.
     */
    static List<com.rndmodgames.futtoboru.data.Substitution> substitutions(MatchFixture fixture,
            com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog log) {
        List<com.rndmodgames.futtoboru.data.Substitution> out = new ArrayList<>();
        if (fixture == null || log == null) {
            return out;
        }
        Long[][] slots = new Long[2][];
        List<List<Long>> benches = new ArrayList<>();
        Long[] clubs = new Long[2];
        for (int t = 0; t < 2; t++) {
            Club club = t == 0 ? fixture.home() : fixture.away();
            com.rndmodgames.futtoboru.data.TeamSheet sheet = t == 0 ? fixture.homeSheet() : fixture.awaySheet();
            Map<Long, Player> squad = club != null ? TeamSheets.squadById(club) : Map.of();
            clubs[t] = club != null ? club.getId() : null;
            slots[t] = new Long[TeamShape.SLOTS];
            List<Long> bench = new ArrayList<>();
            if (sheet != null) {
                for (int s = 0; s < TeamShape.SLOTS; s++) {
                    Long id = sheet.getPlayerId(s);
                    slots[t][s] = id != null && squad.containsKey(id) ? id : null;
                }
                for (Long id : sheet.getBench()) { // the bench as Eleven.of builds it (a man known, with a position)
                    Player p = id != null ? squad.get(id) : null;
                    if (p != null && p.getPosition() != null) {
                        bench.add(id);
                    }
                }
            }
            benches.add(bench);
        }
        com.rndmodgames.futtoboru.data.Substitution.Reason[] reasons = com.rndmodgames.futtoboru.data.Substitution.Reason
                .values();
        for (MatchEvent e : log.events()) {
            if (e.type() != MatchEventType.SUBSTITUTION || e.side() == null) {
                continue;
            }
            int t = e.side().ordinal();
            int slot = MatchEvent.refSlot(e.actor());
            int benchIndex = e.data() & 0xFF;
            int reason = (e.data() >> 8) & 0xFF;
            if (slot < 0 || slot >= TeamShape.SLOTS || benchIndex >= benches.get(t).size() || clubs[t] == null) {
                continue;
            }
            Long off = slots[t][slot];
            Long on = benches.get(t).get(benchIndex);
            int gloves = e.other() >= 0 ? MatchEvent.refSlot(e.other()) : -1;
            Long keeper = gloves >= 0 && gloves < TeamShape.SLOTS ? slots[t][gloves] : null;
            com.rndmodgames.futtoboru.data.Substitution.Reason why = reason < reasons.length ? reasons[reason]
                    : com.rndmodgames.futtoboru.data.Substitution.Reason.INJURY;
            out.add(keeper != null
                    ? new com.rndmodgames.futtoboru.data.Substitution(clubs[t], e.minute(), off, on, why, keeper)
                    : new com.rndmodgames.futtoboru.data.Substitution(clubs[t], e.minute(), off, on, why));
            slots[t][slot] = on;
        }
        return out;
    }

    /**
     * ECS-PEN-TAKER: the penalty kicks the engine played (its PENALTY events), credited to the man who took each, in
     * MATCH-05's form: a scored kick points at its goal among the side's goals ({@code goalIndex}). Null when none.
     */
    static List<PenaltyKicks.Kick> penalties(Eleven home, Eleven away, EcsMatchResult r) {
        List<PenaltyKicks.Kick> kicks = new ArrayList<>();
        int[] goals = new int[2];
        for (MatchEvent e : r.events().events()) {
            if (e.type() == MatchEventType.GOAL && e.side() != null) {
                goals[e.side().ordinal()]++;
                continue;
            }
            if (e.type() != MatchEventType.PENALTY || e.side() == null) {
                continue;
            }
            boolean isHome = e.side() == Team.HOME;
            int slot = MatchEvent.refSlot(e.actor());
            List<Long> ids = (isHome ? home : away).personIds;
            Long taker = slot >= 0 && slot < ids.size() ? ids.get(slot) : null;
            PenaltyKicks.Result result = e.penaltyResult() == MatchEvent.PENALTY_SCORED ? PenaltyKicks.Result.SCORED
                    : e.penaltyResult() == MatchEvent.PENALTY_SAVED ? PenaltyKicks.Result.SAVED
                            : PenaltyKicks.Result.MISSED;
            kicks.add(new PenaltyKicks.Kick(e.minute(), isHome, taker, result,
                    result == PenaltyKicks.Result.SCORED ? goals[e.side().ordinal()] : -1));
        }
        return kicks.isEmpty() ? null : kicks;
    }

    /**
     * ECS-PEN-TAKER: the sheet slots in the order they take a penalty kick, by MATCH-05's rule
     * ({@link PenaltyKicks#taker}): the man the frozen sheet names first when he is on it, then the rest of the eleven
     * by {@link PenaltyKicks#skill} (ties to the lower player id); stand-ins never. The engine gives the kick to the
     * first of them still on the field. Empty before the laws have the penalty kick (nothing changes before 1891).
     */
    static List<Integer> penaltyOrder(com.rndmodgames.futtoboru.data.TeamSheet gameSheet, Map<Long, Player> squad,
            MatchFixture fixture) {
        if (gameSheet == null || !PenaltyKicks.inForce(fixture)) {
            return List.of();
        }
        List<Integer> slots = new ArrayList<>();
        List<Player> men = new ArrayList<>();
        Long chosen = gameSheet.getPenaltyTakerId();
        int chosenSlot = -1;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = gameSheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p == null || p.getPerson() == null) {
                continue;
            }
            if (chosenSlot < 0 && id.equals(chosen)) {
                chosenSlot = s;
                continue;
            }
            slots.add(s);
            men.add(p);
        }
        Integer[] idx = new Integer[slots.size()];
        for (int k = 0; k < idx.length; k++) {
            idx[k] = k;
        }
        java.util.Arrays.sort(idx, (a, b) -> {
            int c = Double.compare(PenaltyKicks.skill(men.get(b)), PenaltyKicks.skill(men.get(a)));
            return c != 0 ? c : Long.compare(men.get(a).getId(), men.get(b).getId());
        });
        List<Integer> order = new ArrayList<>();
        if (chosenSlot >= 0) {
            order.add(chosenSlot);
        }
        for (Integer k : idx) {
            order.add(slots.get(k));
        }
        return order;
    }

    /**
     * A-10: the seed of a ground's patches: the home club's (its ground), so a ground keeps its patches all season;
     * the match key when the club has no id yet (placeholder D30 until grounds are records of their own).
     */
    static long groundSeed(MatchFixture fixture) {
        Long id = fixture.home() == null ? null : fixture.home().getId();
        long key = id != null ? id : fixture.matchKey().hashCode();
        return com.rndmodgames.futtoboru.engine.random.SplittableRandomSource.mix64(key ^ 0x6772_6f75_6e64L); // "ground"
    }

    /**
     * PITCH-01b: the ground the fixture is played at: the neutral venue when it has one ({@link MatchFixture#venue}),
     * else the home club's. Null when neither is known.
     */
    static com.rndmodgames.futtoboru.data.Stadium groundOf(MatchFixture fixture) {
        com.rndmodgames.futtoboru.data.Stadium venue = null;
        if (fixture.neutral() && fixture.venue() != null && !fixture.venue().isBlank()) {
            try {
                venue = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGroundByDataId(fixture.venue());
            } catch (RuntimeException noDatabase) {
                venue = null; // no grounds loaded (a bare test fixture): the home club's ground
            }
        }
        return venue != null ? venue : fixture.home() == null ? null : fixture.home().getStadium();
    }

    /**
     * PITCH-01b: the pitch of the fixture's ground ({@link com.rndmodgames.futtoboru.engine.grounds.GroundPitches},
     * PITCH-01a's file): size, slope and turf. The engine plays on it and the viewer draws it, so both are the same
     * size. {@link com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch#DEFAULT} for a ground with no entry.
     */
    public static com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch pitchOf(MatchFixture fixture) {
        com.rndmodgames.futtoboru.data.Stadium ground = groundOf(fixture);
        com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch p = ground == null ? null
                : com.rndmodgames.futtoboru.engine.grounds.GroundPitches.shared().pitch(ground.getDataId());
        return p == null ? com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch.DEFAULT : p;
    }

    /** PITCH-01b: the engine's ground for the fixture: its pitch's size under the Laws and kit of its season. */
    public static com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams pitchParams(MatchFixture fixture) {
        com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch p = pitchOf(fixture);
        if (fixture.kickOff() == null) {
            return com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams.forSeason(1888, p.lengthYd(), p.widthYd());
        }
        // ERA-94: nets and markings (twelve-yard line 1891, penalty area 1902) from the era data of the match's day
        java.time.LocalDate date = fixture.kickOff().toLocalDate();
        if (date.isBefore(java.time.LocalDate.of(1888, 7, 1))) {
            date = java.time.LocalDate.of(1888, 7, 1);
        }
        return com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams.forEra(scopedEra(date, fixture.competition(),
                com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(fixture.home())), p.lengthYd(),
                p.widthYd());
    }

    /**
     * PITCH-01b: the ground's fall along the pitch, m per m, positive toward the EAST goal. The viewer draws the town
     * end on the right (+x, EAST), so a pitch that "slopes to the town end" falls toward EAST.
     */
    static double slopeGrade(com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch p) {
        double grade = p.signedFallM() / (p.lengthYd() * com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams.YARD);
        return Math.max(-EcsMatchInput.MAX_SLOPE_GRADE, Math.min(EcsMatchInput.MAX_SLOPE_GRADE, grade));
    }

    /** PITCH-01b: a grass cell this worn (WEAR-01's 0..1) plays as bare ground; placeholder (D30). */
    static final double BARE_WEAR = 0.5;

    /**
     * PITCH-01b: the wear at which a cell of this turf plays bare: {@link #BARE_WEAR} on ordinary grass, sooner on
     * rough turf that wears faster, later on a cricket or lawn square ({@code GroundPitches.Surface} wear, placeholder).
     */
    static double bareAt(com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Surface turf) {
        double grass = com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Surface.GRASS.wear();
        return BARE_WEAR / (0.5 + 0.5 * turf.wear() / grass);
    }

    /**
     * PITCH-01b: which cells of the ground are worn bare at kick-off ({@code PatchPitch} grid): as the fixture's
     * snapshot recorded them for a match already played (so "watch again" plays the same ground), else from the
     * ground's season wear now ({@link com.rndmodgames.futtoboru.engine.grounds.Turf#cells}). Null (the A-10 layout)
     * for a snapshot from before PITCH-01b or a club with no ground.
     */
    static boolean[] bareOf(MatchFixture fixture) {
        if (fixture.engineSnapshot() != null) {
            EngineSnapshot.Decoded d = EngineSnapshot.decode(fixture.engineSnapshot());
            if (d != null) {
                return d.bare();
            }
        }
        com.rndmodgames.futtoboru.data.Stadium ground = groundOf(fixture);
        if (ground == null) {
            return null;
        }
        float[] wear = com.rndmodgames.futtoboru.engine.grounds.Turf.cells(ground);
        double at = bareAt(pitchOf(fixture).surface());
        boolean[] bare = new boolean[wear.length];
        for (int k = 0; k < wear.length; k++) {
            bare[k] = wear[k] >= at;
        }
        return bare;
    }

    /**
     * TAC66-12: the sheet's named corner, free-kick and long-throw men and man-marker as sheet slots (a man named who
     * is not in the eleven: -1, the best by attribute takes it); the marker's man is found later, on the other sheet.
     */
    static NamedTakers takersOf(com.rndmodgames.futtoboru.data.SetPieceTakers named, List<Long> playerIds) {
        if (named == null) {
            return NamedTakers.NONE;
        }
        return new NamedTakers(slotOf(playerIds, named.getCornerTakerId()),
                slotOf(playerIds, named.getFreeKickTakerId()), slotOf(playerIds, named.getLongThrowTakerId()),
                named.getMarkTargetId() == null ? -1 : slotOf(playerIds, named.getMarkerId()), -1);
    }

    private static int slotOf(List<Long> playerIds, Long id) {
        return id == null ? -1 : playerIds.indexOf(id);
    }

    /** The engine's input for the fixture with these two sides, on a still day with the engine's own coin. */
    static EcsMatchInput input(MatchFixture fixture, Eleven home, Eleven away) {
        return input(fixture, home, away, bareOf(fixture));
    }

    /** As {@link #input(MatchFixture, Eleven, Eleven)} with the ground's bare cells {@code bare} (null: A-10 layout). */
    static EcsMatchInput input(MatchFixture fixture, Eleven home, Eleven away, boolean[] bare) {
        com.rndmodgames.futtoboru.engine.grounds.GroundPitches.Pitch pitch = pitchOf(fixture);
        com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams size = pitchParams(fixture);
        // A-10: the day's surface with the home ground's patches (hollows, crowns); PITCH-01b: the cells WEAR-01's turf
        // has worn bare are worn too (mud on a wet day), on top of the goalmouths and centre; the ground's own size
        // and slope
        com.rndmodgames.futtoboru.match.ecs.PitchConditions ground = com.rndmodgames.futtoboru.match.ecs.PatchPitch.of(
                new UniformPitch(fixture.weather().surface(), fixture.weather().wetness()), groundSeed(fixture),
                size.lengthM() / 2, size.widthM() / 2, bare);
        return new EcsMatchInput(fixture.matchKey(), ground, 0.0, HALF_MINUTES,
                new EcsMatchInput.Side(home.sheet, home.style, home.penaltyOrder, home.tactics, home.book,
                        home.understanding, home.murk, home.takersAgainst(away), home.steps),
                new EcsMatchInput.Side(away.sheet, away.style, away.penaltyOrder, away.tactics, away.book,
                        away.understanding, away.murk, away.takersAgainst(home), away.steps),
                fixture.neutral(), home.attendance).withSlope(slopeGrade(pitch))
                .withSight(MatchSight.of(fixture, size.lengthM(), size.widthM())); // ENG-SIGHT-a: fog, unlit patches
    }

    /**
     * ECS-WIND: the engine's input for the fixture (also the calibration harness's, E-20) with the day's wind and the
     * toss: MATCH-04's {@link MatchToss}, drawn on the match's {@code "toss"} fork as the instant result draws it, so a
     * fixture has the same toss whichever engine plays it.
     */
    static EcsMatchInput input(MatchFixture fixture, Eleven home, Eleven away, MatchToss toss) {
        return input(fixture, home, away, toss, bareOf(fixture));
    }

    /** As {@link #input(MatchFixture, Eleven, Eleven, MatchToss)} on a ground with these bare cells (PITCH-01b). */
    static EcsMatchInput input(MatchFixture fixture, Eleven home, Eleven away, MatchToss toss, boolean[] bare) {
        return input(fixture, home, away, bare).withWind(windOf(fixture.weather()), tossOf(toss))
                .withAbandon(fixture.abandonAtMinute()).withAbandonWhy(fixture.abandonWhy()); // ENG-FOGSTOP
    }

    /** MATCH-04's toss for this fixture and match stream (the instant result's draw). */
    static MatchToss tossOf(MatchFixture fixture, RandomSource rng) {
        return MatchToss.draw(fixture.weather(), rng.fork("toss"), tossStep(fixture.homeSheet(), fixture),
                tossStep(fixture.awaySheet(), fixture)); // TAC-03: the captains' toss orders
    }

    /** TAC-03: the toss step a frozen sheet's tactic plays (null: the captain decides). */
    static String tossStep(com.rndmodgames.futtoboru.data.TeamSheet sheet, MatchFixture fixture) {
        return sheet == null ? null : compiled(sheet, fixture).step("toss");
    }

    /**
     * TAC-08: the side's familiarity and cohesion for the ECS engine from the fixture's readings (every bench order at
     * its own familiarity, C8); neutral when the fixture has none.
     */
    static com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understandingOf(
            com.rndmodgames.futtoboru.data.TeamSheet sheet, MatchFixture fixture) {
        com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding u = fixture == null ? null
                : fixture.understandingOf(sheet);
        return u == null ? com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding.NEUTRAL
                : u.ecs(TacticCatalogue.loadDefault().understanding());
    }

    /** TAC-03: the frozen sheet's tactic compiled for the fixture's season (TAC-13 era gates, the anachronism option). */
    static TacticEffect compiled(com.rndmodgames.futtoboru.data.TeamSheet sheet, MatchFixture fixture) {
        return TacticCompiler.compile(sheet.getTactic(), TacticContext.of(fixture.kickOff())
                .withAnachronism(fixture.anachronism()) // TAC-13 gates via TacticEra
                .withCountryOf(clubOf(sheet, fixture))); // TAC65-04: the country gates (catenaccio in Italy 1960)
    }

    /** TAC65-04: the fixture's club whose sheet this is (by club id), or null. */
    static Club clubOf(com.rndmodgames.futtoboru.data.TeamSheet sheet, MatchFixture fixture) {
        Long id = sheet == null ? null : sheet.getClubId();
        if (id == null || fixture == null) {
            return null;
        }
        if (fixture.home() != null && id.equals(fixture.home().getId())) {
            return fixture.home();
        }
        return fixture.away() != null && id.equals(fixture.away().getId()) ? fixture.away() : null;
    }

    /** The passing games the club styles already are (no brain profile of their own needed). */
    private static final String COMBINATION_STEP = "combination", DRIBBLING_STEP = "dribbling";

    /**
     * TAC-03: a sheet's tactic for the engine, one entry per {@link TeamInstruction} (ordinal): entry 0 the tactic as
     * picked; entry k with order k's setting left to the order, which plays its own B-17 numbers for that setting (so
     * an order changes the active step, and the default tactic with any order plays as before). Every entry of the
     * default tactic is {@link TacticKnobs#NEUTRAL}.
     */
    static List<TacticKnobs> tacticsOf(com.rndmodgames.futtoboru.data.Tactic tactic, TacticEffect effect,
            TacticCatalogue catalogue) {
        List<TacticKnobs> out = new ArrayList<>(TeamInstruction.values().length);
        for (TeamInstruction order : TeamInstruction.values()) {
            String ref = TacticInstructions.step(order);
            String freed = ref == null ? null : ref.substring(0, ref.indexOf(':'));
            out.add(knobsOf(tactic, effect, catalogue, freed));
        }
        return out;
    }

    /**
     * ORD-FOG: the long game of {@code sheet}'s tactic as the ECS side would read it in the murk
     * ({@code SightAdaptation.longGame}: the lofted pass's weight, the dribbling game's long kicks), 0..1, compiled
     * for the season of {@code kickOff}. What an AI secretary weighs before he gives the murk order.
     */
    public static double longGame(com.rndmodgames.futtoboru.data.TeamSheet sheet, java.time.LocalDateTime kickOff) {
        if (sheet == null) {
            return 0;
        }
        TacticEffect effect = TacticCompiler.compile(sheet.getTactic(), TacticContext.of(kickOff));
        TacticKnobs picked = knobsOf(sheet.getTactic(), effect, TacticCatalogue.loadDefault(), null);
        return com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.longGame(picked, styleOf(sheet.getStyle()),
                new com.rndmodgames.futtoboru.match.ecs.ai.AiParams());
    }

    /** TAC-03: the engine's knobs of a compiled tactic, setting {@code freed} (may be null) left out. */
    static TacticKnobs knobsOf(com.rndmodgames.futtoboru.data.Tactic tactic, TacticEffect effect,
            TacticCatalogue catalogue, String freed) {
        Map<String, Double> team = new TreeMap<>();
        for (TacticCatalogue.Setting setting : catalogue.settings()) {
            if (setting.id().equals(freed)) {
                continue;
            }
            TacticCatalogue.Step step = catalogue.step(setting.id(), effect.step(setting.id()));
            if (step == null) {
                continue;
            }
            for (Map.Entry<String, Double> k : step.ecs().knobs().entrySet()) {
                team.merge(k.getKey(), k.getValue(), Double::sum);
            }
            if (step.backFour() != null && effect.backFour(setting.id())) {
                // TAC66-07: the step's back-four form, as the compiler decided it (the instant result reads the same)
                for (Map.Entry<String, Double> k : step.backFour().ecs().knobs().entrySet()) {
                    team.merge(k.getKey(), k.getValue(), Double::sum);
                }
            }
        }
        Map<Position, Map<String, Double>> notes = new TreeMap<>();
        if (tactic != null) {
            for (Map.Entry<String, String> n : tactic.getNotes().entrySet()) {
                TacticCatalogue.PlaceNote note = catalogue.placeNote(n.getValue());
                Position at = positionOf(n.getKey());
                if (note != null && at != null && note.positions().contains(at)) {
                    notes.put(at, note.knobs());
                }
            }
        }
        String passing = Tactic_PASSING.equals(freed) ? null : effect.step(Tactic_PASSING);
        if (COMBINATION_STEP.equals(passing) || DRIBBLING_STEP.equals(passing)) {
            passing = null; // the club style's own profiles
        }
        return withRoles(TacticKnobs.of(team, notes, passing, effect.ecsPlans()), tactic, effect);
    }

    /**
     * TAC66-10: the roles compiled for the tactic's slots ({@link TacticEffect#roles()}, the same read as the instant
     * result's) as per-slot knobs: the role's duty as {@code roleDuty} (a {@code Shape.Duty} code), its {@code width}
     * as {@code roleWidth} (a factor less 1), its other knobs by name. None when the tactic has no role or its shape is
     * not the one played (the roles sit on that shape's slots): the knobs as they were.
     */
    static TacticKnobs withRoles(TacticKnobs knobs, com.rndmodgames.futtoboru.data.Tactic tactic, TacticEffect effect) {
        if (tactic == null || (effect.roles().isEmpty() && !tactic.hasOffsets())
                || playedShape(tactic.getShape(), effect) != tactic.getShape()) {
            return knobs;
        }
        Map<Integer, Map<String, Double>> slots = new TreeMap<>();
        for (int s = 1; s < TacticKnobs.SLOTS && tactic.hasOffsets(); s++) {
            // REV65-11: the discs moved off their spots on the board (the keeper keeps his goal)
            if (tactic.hasOffset(s)) {
                Map<String, Double> k = new TreeMap<>();
                k.put(TacticKnobs.Knob.SLOT_DEPTH.id, tactic.offsetDepth(s));
                k.put(TacticKnobs.Knob.SLOT_LATERAL.id, tactic.offsetLateral(s));
                slots.put(s, k);
            }
        }
        for (TacticEffect.SlotRole r : effect.roles()) {
            Map<String, Double> k = new TreeMap<>();
            for (Map.Entry<String, Double> e : r.knobs().entrySet()) {
                if (ROLE_WIDTH.equals(e.getKey())) {
                    k.merge(TacticKnobs.Knob.ROLE_WIDTH.id, e.getValue() - 1, Double::sum);
                } else {
                    k.merge(e.getKey(), e.getValue(), Double::sum);
                }
            }
            if (r.duty() != null) {
                k.put(TacticKnobs.Knob.ROLE_DUTY.id, (double) Shape.Duty.valueOf(r.duty()).code());
            }
            Map<String, Double> offset = slots.get(r.slot());
            if (offset != null) {
                k.putAll(offset);
            }
            slots.put(r.slot(), k);
        }
        return knobs.withSlots(shapeOf(tactic.getShape()), slots);
    }

    /** TAC66-10: the roles.json knob for a slot's width in attack (a factor; 1 = the duty's own). */
    private static final String ROLE_WIDTH = "width";

    private static final String Tactic_PASSING = com.rndmodgames.futtoboru.data.Tactic.PASSING;

    private static Position positionOf(String name) {
        try {
            return Position.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * ECS-WIND: wind speed in m/s for each strength: placeholder (D30), the middle of Beaufort 3 (gentle breeze), 5
     * (fresh breeze) and 8 (gale).
     */
    static final double BREEZE_MS = 4.4;
    static final double STRONG_MS = 9.4;
    static final double GALE_MS = 18.9;

    /** ECS-WIND: the engine's wind for the day's weather. */
    static EcsMatchInput.Wind windOf(MatchWeather weather) {
        double speed;
        switch (weather.wind()) {
            case BREEZE:
                speed = BREEZE_MS;
                break;
            case STRONG:
                speed = STRONG_MS;
                break;
            case GALE:
                speed = GALE_MS;
                break;
            default:
                return EcsMatchInput.Wind.CALM;
        }
        return new EcsMatchInput.Wind(speed, weather.windAcross());
    }

    /** ECS-WIND: the engine's view of MATCH-04's toss: the winner and whether he took the wind first or later. */
    static EcsMatchInput.Toss tossOf(MatchToss toss) {
        if (toss == null) {
            return null;
        }
        EcsMatchInput.Toss.Choice choice = toss.choice() == MatchToss.Choice.WIND_FIRST
                ? EcsMatchInput.Toss.Choice.WIND_FIRST
                : toss.choice() == MatchToss.Choice.WIND_LATER ? EcsMatchInput.Toss.Choice.WIND_LATER
                        : toss.choice() == MatchToss.Choice.KICK_OFF ? EcsMatchInput.Toss.Choice.KICK_OFF
                                : EcsMatchInput.Toss.Choice.OTHER;
        return new EcsMatchInput.Toss(toss.homeWon() ? Team.HOME : Team.AWAY, choice);
    }

    /** Attendance the crowd is sized for: three quarters of the home ground's capacity (the sim draws 60-90%). */
    static int expectedAttendance(MatchFixture fixture) {
        com.rndmodgames.futtoboru.data.Stadium ground = fixture.home().getStadium();
        return ground != null && ground.getCapacity() != null ? (int) (ground.getCapacity() * 0.75) : 0;
    }

    /** {@link Shape} of the engine for a sheet's {@link TeamShape} (same label, same slot positions). */
    static Shape shapeOf(TeamShape shape) {
        TeamShape s = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        for (Shape candidate : Shape.values()) {
            if (candidate.label().equals(s.label())) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("no engine shape for " + s.label());
    }

    /**
     * ERA-25: the shape a sheet plays under its compiled tactic: its own, unless the era denied its shape step (the W-M
     * before 1926-27), when the step played (the 2-3-5) gives the shape. The 1888 shapes always play as picked.
     */
    static TeamShape playedShape(TeamShape shape, TacticEffect effect) {
        TeamShape s = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        if (effect == null) {
            return s;
        }
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        TacticCatalogue.Step own = catalogue.shapeStep(s);
        String played = effect.step(TacticCatalogue.SHAPE);
        if (own == null || played == null || own.id().equals(played)) {
            return s;
        }
        TacticCatalogue.Step step = catalogue.step(TacticCatalogue.SHAPE, played);
        return step != null && step.shape() != null ? step.shape() : s;
    }

    /** {@link TeamStyle} of the engine for a club style; dribbling when none is set. */
    static TeamStyle styleOf(ClubStyle style) {
        return style == ClubStyle.COMBINATION ? TeamStyle.COMBINATION : TeamStyle.DRIBBLING;
    }

    /** A side for the engine: its sheet, its style and the person id of the man in each slot (null for a stand-in). */
    static final class Eleven {
        final TeamSheet sheet;
        final TeamStyle style;
        final List<Long> personIds;
        final int attendance;
        /** ECS-PEN-TAKER: sheet slots in penalty-taking order ({@link #penaltyOrder}); empty before 1891. */
        final List<Integer> penaltyOrder;
        /** TAC-03: the sheet's tactic for the engine, by order ({@link #tacticsOf}). */
        final List<TacticKnobs> tactics;
        /** TAC-05: the sheet's captain's book for the engine ({@link #bookOf}). */
        final CaptainBook book;
        /** TAC-08: the side's familiarity and cohesion for the engine (neutral without readings). */
        final com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding;
        /** ORD-FOG: the frozen sheet's order for a murky day (the player's, or the AI secretary's at kick-off). */
        final com.rndmodgames.futtoboru.data.MurkOrder murk;
        /** TAC66-12: the frozen sheet's named dead-ball men by slot (the marker's man still unknown, -1). */
        final NamedTakers takers;
        /** TAC66-12: the player id the named marker marks (null: none), and the game sheet's player id per slot. */
        final Long markTargetId;
        final List<Long> playerIds;
        /** TAC66-14: the steps the side may be ordered in play ({@link #stepsOf}). */
        final com.rndmodgames.futtoboru.match.ecs.ai.StepOrders steps;

        private Eleven(TeamSheet sheet, TeamStyle style, List<Long> personIds, int attendance,
                List<Integer> penaltyOrder, List<TacticKnobs> tactics, CaptainBook book,
                com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding,
                com.rndmodgames.futtoboru.data.MurkOrder murk) {
            this(sheet, style, personIds, attendance, penaltyOrder, tactics, book, understanding, murk,
                    NamedTakers.NONE, null, List.of(),
                    com.rndmodgames.futtoboru.match.ecs.ai.StepOrders.NONE);
        }

        private Eleven(TeamSheet sheet, TeamStyle style, List<Long> personIds, int attendance,
                List<Integer> penaltyOrder, List<TacticKnobs> tactics, CaptainBook book,
                com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding,
                com.rndmodgames.futtoboru.data.MurkOrder murk, NamedTakers takers, Long markTargetId,
                List<Long> playerIds, com.rndmodgames.futtoboru.match.ecs.ai.StepOrders steps) {
            this.steps = steps;
            this.takers = takers;
            this.markTargetId = markTargetId;
            this.playerIds = playerIds;
            this.understanding = understanding;
            this.murk = murk;
            this.sheet = sheet;
            this.style = style;
            this.personIds = personIds;
            this.attendance = attendance;
            this.penaltyOrder = penaltyOrder;
            this.tactics = tactics;
            this.book = book;
        }

        /**
         * F-07b: the two sides the engine plays, as the fixture's snapshot records them, or (a match not played yet, a
         * save from before F-07b) built from the clubs as they are now and rounded to what a snapshot keeps.
         */
        static Eleven[] pair(MatchFixture fixture) {
            Eleven home = of(fixture.homeSheet(), fixture.home(), fixture);
            Eleven away = of(fixture.awaySheet(), fixture.away(), fixture);
            EngineSnapshot.Decoded d = EngineSnapshot.decode(fixture.engineSnapshot());
            if (d == null) {
                d = EngineSnapshot.decode(EngineSnapshot.encode(expectedAttendance(fixture), home.sheet, home.style,
                        away.sheet, away.style));
            }
            // SUB-05a: the snapshot keeps the eleven; the bench comes from the frozen sheet (empty before 1965)
            return new Eleven[] {
                    new Eleven(d.homeSheet().withBench(home.sheet.bench()), d.homeStyle(), home.personIds, d.attendance(), home.penaltyOrder,
                            home.tactics, home.book, home.understanding, home.murk, home.takers, home.markTargetId,
                            home.playerIds, home.steps),
                    new Eleven(d.awaySheet().withBench(away.sheet.bench()), d.awayStyle(), away.personIds, d.attendance(), away.penaltyOrder,
                            away.tactics, away.book, away.understanding, away.murk, away.takers, away.markTargetId,
                            away.playerIds, away.steps) };
        }

        static Eleven of(com.rndmodgames.futtoboru.data.TeamSheet gameSheet, Club club, MatchFixture fixture) {
            TacticEffect effect = compiled(gameSheet, fixture);
            Shape shape = shapeOf(playedShape(gameSheet.getShape(), effect)); // ERA-25: era-gated shapes play the 2-3-5
            Map<Long, Player> squad = TeamSheets.squadById(club);
            // ECS-INJ2: the fixture's rolled injuries are not read; a man starts at his own ratings and condition
            List<AthleteInputs> inputs = new ArrayList<>(TeamShape.SLOTS);
            List<Long> ids = new ArrayList<>(TeamShape.SLOTS);
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                Position pos = shape.slot(s).position();
                Long playerId = gameSheet.getPlayerId(s);
                Player p = playerId != null ? squad.get(playerId) : null;
                inputs.add(p == null ? standIn(pos)
                        : shifted(onTheDay(inputs(p, pos, fixture), p, fixture), -RATED_SCALE_OFFSET));
                ids.add(p != null && p.getPerson() != null ? p.getPerson().getId() : null);
            }
            // SUB-05a: the named substitutes at their own position, inactive on the engine's bench
            List<AthleteInputs> bench = new ArrayList<>();
            for (Long benchId : gameSheet.getBench()) {
                Player p = benchId != null ? squad.get(benchId) : null;
                if (p != null && p.getPosition() != null) {
                    bench.add(shifted(onTheDay(inputs(p, p.getPosition(), fixture), p, fixture),
                            -RATED_SCALE_OFFSET));
                }
            }
            List<Long> playerIds = new ArrayList<>(TeamShape.SLOTS);
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                playerIds.add(gameSheet.getPlayerId(s));
            }
            com.rndmodgames.futtoboru.data.SetPieceTakers named = gameSheet.getSetPieceTakers();
            return new Eleven(new TeamSheet(shape, inputs).withBench(bench), styleOf(gameSheet.getStyle()), ids,
                    expectedAttendance(fixture), penaltyOrder(gameSheet, squad, fixture),
                    tacticsOf(gameSheet.getTactic(), effect, TacticCatalogue.loadDefault()),
                    bookOf(gameSheet, club, fixture), understandingOf(gameSheet, fixture), gameSheet.getMurkOrder(),
                    takersOf(named, playerIds), named != null ? named.getMarkTargetId() : null, playerIds,
                    stepsOf(effect, club, fixture));
        }

        /**
         * TAC66-12: this side's named dead-ball men with the marker's man found on {@code other}'s sheet (-1 when he
         * does not play); {@link NamedTakers#NONE} when nobody is named.
         */
        NamedTakers takersAgainst(Eleven other) {
            if (takers.none() && takers.marker() < 0) {
                return NamedTakers.NONE;
            }
            int target = markTargetId == null || other == null ? -1 : other.playerIds.indexOf(markTargetId);
            NamedTakers t = takers.withTarget(target);
            return t.none() ? NamedTakers.NONE : t;
        }
    }

    /**
     * TAC66-14: the catalogue steps a side may be ordered in play on the modern sheet, against its compiled tactic
     * ({@code TacticSteps}); {@code StepOrders.NONE} on the classic sheet, whose orders are the seven instructions.
     */
    static com.rndmodgames.futtoboru.match.ecs.ai.StepOrders stepsOf(TacticEffect effect, Club club,
            MatchFixture fixture) {
        int season = com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(
                fixture != null ? fixture.kickOff() : null);
        String country = club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
        return stepsOf(effect, season, country, fixture != null && fixture.anachronism());
    }

    /** TAC66-14: {@link #stepsOf(TacticEffect, Club, MatchFixture)} for a match of {@code season} in {@code country}. */
    static com.rndmodgames.futtoboru.match.ecs.ai.StepOrders stepsOf(TacticEffect effect, int season, String country,
            boolean anachronism) {
        if (!com.rndmodgames.futtoboru.engine.tactics.TacticSteps.modernOrders(season, country)) {
            return com.rndmodgames.futtoboru.match.ecs.ai.StepOrders.NONE;
        }
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        return com.rndmodgames.futtoboru.engine.tactics.TacticSteps.orders(effect, catalogue,
                com.rndmodgames.futtoboru.engine.tactics.TacticSteps.offered(catalogue, season, country, anachronism));
    }

    /**
     * TAC-05: the frozen sheet's captain's book as the engine plays it: each trigger by name (a step becomes its
     * in-match order, {@link TacticInstructions}; a step with no order and the hurt-man calls are left out: the engine
     * puts a passenger on the wing by itself), the armband man's slot, the chasing and holding plans from the club's
     * library compiled for the fixture's season, and the day's ground. {@link CaptainBook#NONE} for an empty book: the
     * captain's own B-17 reading, bit for bit as before.
     */
    static CaptainBook bookOf(com.rndmodgames.futtoboru.data.TeamSheet sheet, Club club, MatchFixture fixture) {
        com.rndmodgames.futtoboru.data.CaptainsBook book = sheet == null ? null : sheet.getCaptainsBook();
        if (book == null || book.isEmpty()) {
            return CaptainBook.NONE;
        }
        List<CaptainBook.Rule> rules = new ArrayList<>();
        boolean modern = com.rndmodgames.futtoboru.engine.tactics.TacticSteps.modernOrders(
                com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(
                        fixture != null ? fixture.kickOff() : null),
                club == null || club.getCountry() == null ? null : club.getCountry().getDataId());
        for (com.rndmodgames.futtoboru.data.BookTrigger t : book.getTriggers()) {
            if (t == null || !t.isValid()) {
                continue;
            }
            CaptainBook.When when = CaptainBook.When.valueOf(t.getWhen().name());
            switch (t.getThen()) {
                case CHASING -> rules.add(new CaptainBook.Rule(when, t.getMinute(), CaptainBook.Then.CHASING, null));
                case HOLDING -> rules.add(new CaptainBook.Rule(when, t.getMinute(), CaptainBook.Then.HOLDING, null));
                case STEP -> {
                    TeamInstruction order = TacticInstructions.instruction(t.getSetting(), t.getStep());
                    // TAC66-17: on the modern sheet a step is also ordered by its catalogue code (a STEP order)
                    int code = modern ? com.rndmodgames.futtoboru.engine.tactics.TacticSteps.code(
                            t.getSetting() + ":" + t.getStep()) : -1;
                    if (order != TeamInstruction.NONE || code >= 0) {
                        rules.add(new CaptainBook.Rule(when, t.getMinute(), CaptainBook.Then.ORDER, order, code));
                    }
                }
                default -> { }
            }
        }
        if (rules.isEmpty()) {
            return CaptainBook.NONE;
        }
        MatchWeather weather = fixture != null ? fixture.weather() : null;
        boolean heavy = weather != null
                && weather.surface() == com.rndmodgames.futtoboru.match.ecs.Surface.MUDDY;
        boolean frozen = weather != null
                && weather.surface() == com.rndmodgames.futtoboru.match.ecs.Surface.FROZEN;
        Long captain = sheet.getCaptainId();
        return new CaptainBook(captain != null ? sheet.slotOf(captain) : -1, rules,
                planOf(club, book.getChasingId(), fixture), planOf(club, book.getHoldingId(), fixture), heavy, frozen);
    }

    /** TAC-05: a library tactic as a plan of the book, null when the club has no tactic with that id. */
    static CaptainBook.Plan planOf(Club club, String tacticId, MatchFixture fixture) {
        com.rndmodgames.futtoboru.data.Tactic t = club == null ? null
                : com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.find(club, tacticId);
        if (t == null) {
            return null;
        }
        TacticEffect effect = TacticCompiler.compile(t, TacticContext.of(fixture != null ? fixture.kickOff() : null)
                .withAnachronism(fixture != null && fixture.anachronism()).withCountryOf(club)); // TAC65-04
        return new CaptainBook.Plan(shapeOf(playedShape(t.getShape(), effect)), styleOf(t.legacyStyle()),
                tacticsOf(t, effect, TacticCatalogue.loadDefault()));
    }

    /** Every rating moved by {@code shift} (clamped to 3..23); age and condition kept. */
    static AthleteInputs shifted(AthleteInputs a, double shift) {
        if (shift == 0) {
            return a;
        }
        return new AthleteInputs(a.position(), sh(a.speed(), shift), sh(a.acceleration(), shift),
                sh(a.dexterity(), shift), sh(a.stamina(), shift), sh(a.endurance(), shift), sh(a.strength(), shift),
                a.age(), a.condition(), a.shinPads(), sh(a.kicking(), shift), sh(a.technique(), shift),
                sh(a.heading(), shift), sh(a.handling(), shift), sh(a.dribbling(), shift), sh(a.tackling(), shift),
                sh(a.concentration(), shift), a.traits().map(r -> sh(r, shift)), a.knock());
    }

    /**
     * ENG-SIDE: the man as he is on the day, the per-man share of what the instant result applies to the side
     * (TR-3a {@code Fatigue.sideFactor}, VH-4b {@code VicesForm.sideFactor}): his ratings x his fatigue, rust, drink
     * wobble and illness dip ({@link #dayFactor}), and his chance of being hurt in a contact x the fatigue-scaled knock
     * ({@code Fatigue.knockFactor}) x his constitution's (VH-3a {@code Constitution.knockFactor}). No draw. A settled
     * man (factors exactly 1) is returned as he is, bit for bit.
     */
    static AthleteInputs onTheDay(AthleteInputs a, Player p, MatchFixture fixture) {
        java.time.LocalDate day = fixture != null && fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null;
        AthleteInputs out = scaled(a, dayFactor(p, day));
        double knock = com.rndmodgames.futtoboru.engine.training.Fatigue.knockFactor(p)
                * com.rndmodgames.futtoboru.engine.injuries.Constitution.knockFactor(p); // VH-3a: 1 at the mean
        return knock == 1.0 ? out : out.withKnock(Math.max(0.01, knock));
    }

    /**
     * ENG-SIDE: the factor on his ratings on {@code day} (fatigue and rust x drink and illness x, ENG-SPIRITS, his
     * spirits, MOR-03's {@code Spirits.manFactor}); 1 when settled.
     */
    static double dayFactor(Player p, java.time.LocalDate day) {
        return com.rndmodgames.futtoboru.engine.training.Fatigue.manFactor(p, day)
                * com.rndmodgames.futtoboru.engine.vices.VicesForm.manFactor(p, day)
                * com.rndmodgames.futtoboru.engine.morale.Spirits.manFactor(p);
    }

    /** ENG-SIDE: every rating x {@code factor} (clamped to 3..23); age, condition and pads kept. */
    static AthleteInputs scaled(AthleteInputs a, double factor) {
        if (factor == 1.0) {
            return a;
        }
        return new AthleteInputs(a.position(), sc(a.speed(), factor), sc(a.acceleration(), factor),
                sc(a.dexterity(), factor), sc(a.stamina(), factor), sc(a.endurance(), factor),
                sc(a.strength(), factor), a.age(), a.condition(), a.shinPads(), sc(a.kicking(), factor),
                sc(a.technique(), factor), sc(a.heading(), factor), sc(a.handling(), factor),
                sc(a.dribbling(), factor), sc(a.tackling(), factor), sc(a.concentration(), factor),
                a.traits().map(r -> sc(r, factor)), a.knock());
    }

    private static double sc(double r, double factor) {
        return Math.max(STAND_IN_RATING, Math.min(23, r * factor));
    }

    private static double sh(double r, double shift) {
        return Math.max(STAND_IN_RATING, Math.min(23, r + shift));
    }

    static AthleteInputs standIn(Position pos) {
        double r = STAND_IN_RATING;
        return new AthleteInputs(pos, r, r, r, r, r, r, 25, 1.0, null, r, r, r, r, r, r, r, Traits.uniform(r));
    }

    /** The player's ratings for the body and ball simulation, playing at {@code slot}'s position. */
    static AthleteInputs inputs(Player p, Position slot, MatchFixture fixture) {
        return inputs(p, slot, fixture == null ? null : fixture.kickOff());
    }

    /**
     * R-06b: the man's ratings for a trial scene on {@code day}, on the same scale as his ratings in a watched match
     * (the rated-scale offset applied), playing at {@code slot}.
     */
    public static AthleteInputs sceneInputs(Player p, Position slot, java.time.LocalDateTime day) {
        return shifted(inputs(p, slot, day), -RATED_SCALE_OFFSET);
    }

    private static AthleteInputs inputs(Player p, Position slot, java.time.LocalDateTime kickOff) {
        double age = 25;
        if (p.getPerson() != null && p.getPerson().getBirthDate() != null && kickOff != null) {
            long years = ChronoUnit.YEARS.between(p.getPerson().getBirthDate(), kickOff);
            if (years >= 14 && years <= 60) {
                age = years;
            }
        }
        double handling = InstantSubstitutes.handling(p); // SUB-05c: the one reading, shared with the keeper swap
        return new AthleteInputs(slot, v(p.getSpeed()), v(p.getAcceleration()), v(p.getDexterity()),
                v(p.getStamina()), v(p.getEndurance()), v(p.getStrength()), age, condition(p), null,
                v(p.getKicking()), v(p.getPassing()), v(p.getHeading()), handling, v(p.getDribbling()),
                v(p.getTackling()), v(p.getConcentration()), traits(p));
    }

    /**
     * B-14: the nineteen ratings the engine did not read before ENG-MEN2, in {@link Traits#NAMES} order; average where
     * the player has none.
     */
    static Traits traits(Player p) {
        return new Traits(v(p.getJumping()), v(p.getCourage()), v(p.getDetermination()), v(p.getLeadership()),
                v(p.getPerception()), v(p.getPositioning()), v(p.getTeamwork()), v(p.getLongShots()),
                v(p.getTrickShots()), v(p.getOneTwos()), v(p.getFreeKicks()), v(p.getCornerKicks()),
                v(p.getPenaltyKicks()), v(p.getThrowIns()), v(p.getMarking()), v(p.getAreaControl()),
                v(p.getPunching()), v(p.getRushingOut()), v(p.getAreaPositioning()), footballIq(p));
    }

    /**
     * B-14: his real condition at kick-off, 0..1 (G-09, 0..100 on the player); before training first counts it, the
     * training rules' start value ({@link #CONDITION_START}, as {@code Training#conditionOf} reads it).
     */
    static double condition(Player p) {
        Double c = p.getCondition();
        double v = c != null && !c.isNaN() ? c : CONDITION_START;
        return Math.max(0, Math.min(1, v / 100.0));
    }

    /** A rating on the 3..23 scale; average when the player has none. */
    /** B-06H IQ-06: his Football sense; derived (no dice) where the player has none yet. */
    public static double footballIq(Player p) {
        Float iq = p.getFootballIq();
        if (iq != null && !iq.isNaN()) {
            return iq;
        }
        return com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator.deriveFootballIq(
                p.getPerception(), p.getPositioning(), p.getTeamwork(), p.getConcentration());
    }

    private static double v(Float rating) {
        return rating == null || rating.isNaN() ? AthleteInputs.AVERAGE : rating;
    }
}
