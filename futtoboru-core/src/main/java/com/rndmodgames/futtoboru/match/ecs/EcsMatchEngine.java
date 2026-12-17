package com.rndmodgames.futtoboru.match.ecs;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.AiSetup;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTalk;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.KitParams;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventDetector;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.Officials;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Entry point of the ECS match engine, shaped like V2's {@code MatchEngine.play(input, rng)} (§5.2). The game reaches
 * it through {@code engine.simulation.EcsMatchEngineAdapter} behind {@code -Dfuttoboru.match.engine=ecs} (E-17a).
 *
 * Plays a whole match headless: builds the world, lines up both sides at their kick-off spots (E-13 bodies, 1888-89
 * kit, default 110 x 70 yd ground), places the ball on the centre spot, spawns the referee and the two club umpires,
 * puts the 1888-89 Laws on the match (E-16: kick-off, goals, restarts, offside, fouls, half-time with change of ends,
 * full time) and wires the player AI (E-15, {@link AiSetup}); home defends the west goal and kicks off. The result
 * carries the score, who scored each goal and every event ({@link MatchEventDetector}, E-17), read from the
 * state after each tick so the events never change a simulated bit.
 */
public final class EcsMatchEngine {

    /** Saved with every match (§5.3); bump when a change alters any simulated bit. */
    public static final String ENGINE_VERSION = String.valueOf("ecs-0.84"); // ecs-0.84 CAL-ENG66-75 (D30 placeholders, sourced targets): the English League scores less from 1 July 1966 and again from 1 July 1968 (era/scoring.json: keepers reach further, fewer shots; the First Division from 1968 without 1965's draw cuts), 3.2 to ~3.0 and ~2.5 goals a game; every match before 1 July 1966 and outside England bit for bit; ecs-0.83 CAL-PRESS-B (D86/D31, placeholder D30): closing:pressHigh still netted +0.27 a match (GF +0.32, GA +0.05, 300 paired 1965-66 fixtures); the beaten-press window opened on any ball out of the zone (117 a match, 78 % won back in ~4.8 s), so it now opens only on a real break: the other side owns the ball out of the zone, has touched it there, and a man of the pressing side from behind its forward line is upfield of it by more than recoverAheadM (AiContext.trackPress, pressPlayedThrough; TeamPhaseComponent.pressExit, hashed only for a zone side): ~16 a match; the zone adds no chaser of its own (TacticKnobs.PRESS_ZONE_CHASERS 1 -> 0: one extra man presses there, the step's), and a man presses only with 0.55 of his reserve (AiContext.PRESS_RESERVE_MIN, was 0.45: the press fades from about the 35th minute); same fixtures after: GF +0.16, GA +0.08, net +0.08 (se 0.15); sides without a press zone (1888-1957 every side) play bit for bit; ecs-0.82 FIX-CAL88 (D31, placeholder D30): CAL-TAC66's closing-down hold-back (a goToMan side's extra chaser keeps his place while the ball is in its own third) played in every era and took 1888-89 from 4.44 to 4.93 goals a game (bands 4.45 +-0.25); it now plays only where era/scoring.json sets ai.closingHoldsBack (the post-war row, 1946 on): 1888-1945 closing down goes in anywhere again, 1946 on bit for bit as ecs-0.81; ecs-0.81 FATIGUE-BITE (D45/D31, placeholder D30): tiredness barely hurt play (a 0.1 reserve gap cost 1.5-2.5 % pace, sprint pace ignored the reserve): a man is tired from match reserve 0.45 to fully at 0.15 (AthleteComponent.tired, body.biteFrom/biteSpan in engine/ticks.json); while the other side has the ball a tired man sprints and cruises up to 15 % slower (AiContext.defendingBite: tracking back, closing down, chasing runners), lunges 12 % slower and reaches 40 % less with his tackling foot, and his passes and crosses take up to 1.25x noise (shots keep theirs), so the last 20-30 minutes tell and a side that ran itself out (pressHigh, goToMan) pays late; ecs-0.80 CAL-TAC66-B (D86/D31, placeholder D30): closing:pressHigh was a free gain (same fixtures: GF +0.59, GA -0.13: ~21 more balls won a match in their third, one in nine a shot; a press played through cost nothing and its fatigue barely told): a man presses in the zone only with 0.45 of his match reserve left (AiContext.PRESS_RESERVE_MIN; the step drains it faster, fatigueRate 0.2 -> 0.3, so the press fades in the second half), and once the other side plays the ball out of the zone past the press, for up to 15 s (until the ball is won back or dead) the men left upfield of it jog back out of the play, the side defends a cover man short, and the other side plays it as a counter-attack whatever its orders (AiContext.trackPress, pressBeaten, pressBroken); tempo: the short-pass length had the wrong sign (patient played the longer ball, quick the shorter), patience is off in the side's own third (the safe ball round the back still lost it in front of goal) and gives up 0.3 of a forward ball's progress (was 0.4); sides without these steps play bit for bit; ecs-0.79 CAL-TAC66 (D86/D31, placeholder D30): closing:goToMan was a free gain (its extra chaser stood as a second cover man between ball and goal: same fixtures, ~0.3 goals a match fewer against, as many for): its extra man now holds his place in the side's own third and closes down only beyond it (AiContext.closingHeldBack), and it costs running (fatigueRate 0.05 -> 0.25) and a line 5 m higher; tempo:patient was broken (forward passes weighed a fifth and a ball back toward its own goal as good as one forward: ~3.5x corners against, +1.6 goals against a match): patience gives up 0.4 of a forward ball's progress (was 0.8), never improves a ball back, and is off in the side's own third; pressHigh costs fatigueRate 0.2 and lineBiasM 8 (data); sides without these steps play bit for bit; ecs-0.78 TAC-NE: mixed marking on ECS (defence:mixed, knob zonePickUp, from 1958 as data): a back holds the line and steps across (weight 0.8, was the marking 0.45-0.6) to the man who comes within the marking radius of his spot, dropping goal-side of him only when he is behind the line; the cost is the running (fatigueRate 0.03) and the hole a man pulled out of place leaves (shots against stay near zonal: not dominant); cautious AI managers take it (leanings.json, 0.4); needsEngine cleared; sides without it play bit for bit (placeholder D30); ecs-0.77 CAL-ET (D45, D78): the Scottish First Division shoots more (era/scoring.json scottish-league ai.wShot 2.1, placeholder D30): AI sheets 3.11 to 3.68 goals a game (real 3.69), draws 17.3 % (16.3), home wins 52.3 % (51.3); extra time in every cup plays thirty minutes at the match's own scoring rate (instant result, era rows) instead of a flat 30 % one-goal coin a side; 1888-1945 ECS bit for bit; ecs-0.76 CAL-DRAWS (D45, D78): post-war results against the real seasons with AI clubs' career sheets (era/scoring.json, placeholder D30): the First Division side a goal or more behind plays nervier (action.heartFromGoals 1, heartGain 0.25: fewer late equalisers, more decided games), a level side there goes at them from the 40th minute with the stance line 8 m (ai.levelAttackMinute, ai.stanceLineM), away noise 0.5 (First) and 0.7 (post-war England), First Division keepers 0.25/0.45 and ai.wShot 1.8, Second Division ai.wShot 1.7 (goals back to ~3.1); the same nerves in the Fourth Division (0.15, wShot 2.3 keeps its goals) and the Scottish First Division (0.3, a level side going at them from the 55th); First Division draws 28.8 to 20.6 % at 3.14 goals (real 22.3, 3.15), Fourth 26.5 to 19.6 % (21.6), Scottish First 28.1 to 19.3 % (16.3), England home wins ~50 to ~53 % (53.5), Argentina untouched; CalDriftBandsTest draws/home-win bands; 1888-1945 bit for bit; ecs-0.75 CAL-DRIFT (D45, D78): post-war ECS scoring back in its bands with AI clubs' career sheets: on the modern sheet an AI identity no longer plays the 1880s dribbling game (AiTactics; 1965 sides on it scored ~0.6 goals a game fewer), post-war keepers reach less (era/scoring.json postwar rows 0.15-0.35 m, First Division 0.30-0.50) and lower divisions shoot more (ai.wShot third 1.6, fourth 2.1, Scottish second 2.55 with keepers 0.08-0.28 m); CalDriftBandsTest: England 1965-66 AI sides 3.13 goals a game, Argentina 1965 2.20; 1888-1939 bit for bit (placeholder D30); ecs-0.74 FIX-REV88-D (REV88-08): goal credit: a keeper's hands or a deflection off the defending side straight from a shot or a header (within 3 s, placeholder D30) credit the shooter, not an own goal (own goals ~17 % to ~2-4 % of goals in 1888 and 1965); play bit for bit, only the credited scorer moves; ecs-0.73 FIX-ECS65-RED: the TAC66-11 roles made to tell (placeholder D30): the wide man who cuts inside shoots from 4 m further per unit of wShot and his shot weighs 1 + 1.5 wShot (was 0.5), his carry in toward goal counts 1.0 per unit of cutInside in the direction choice (the carry step had turned him back up the wing), team-mates look for the playmaker at 1 + 1.0 outletWeight (was 0.6); sides without roles play bit for bit; ecs-0.72 TAC66-27b: the corner set-ups win the ball (CornerSetUp): a zonal man attacks a ball he can head in his zone with a set jump (further reach, nearer, an aerial duel edge) and heads it clear, a man-for-man marker stays goal-side of his man in play and goes up with him (body position: the duel edge); costs: a man coming in from a planned run takes a zonal man's edge at the seam of his zone, and a dart from a planned run to the near post gets across the marker (the edge against him); zonal and man for man reopen from 1958 and AI clubs pick them by squad; sides without a set-up play bit for bit (placeholder D30); ecs-0.71 MATCHREV-06: neutral linesmen (era rules.officialsAppointment NEUTRAL, REV65-06; LawsParams.officialsNeutral from withEra) lean to no club, so their flags carry no club lean (no draw added; club linesmen and the 1888-1891 umpires bit for bit); ecs-0.70 FIX-FOULS65 (MATCHREV-02): a referee in full control (1895) takes up a trip or a push at its own claim rate, not 9 in 10 of every lunge that meets a man (fouls ~60 to ~25 a match 1895-1945; 1888-1894 bit for bit); post-war (era/scoring.json) the cover man holds his point while the first defender is on the carrier (ai.coverHoldsBehindMate) and a chaser shoulder-charges only from 66 degrees of the carrier's front (ai.chargeBehindCos 0.4): 1965 fouls ~110 to ~25 a match (placeholder D30); ecs-0.69 TAC66-27: planned set pieces: the corner routines run their men in late from a start spot to the near or far post as the kick is struck (engine/trees runs, attackRun), a fourth routine lifts the corner back to a shooter at the edge of the box, and the defending side's corner set-up picks its tree (zonal: men on the posts, across the six-yard line and on the spot; man for man: each outfielder goal-side of an attacker in the box, markMan); AI clubs pick both from their men (AiModern.setPieces); sides with no routine and no set-up play bit for bit (placeholder D30); ecs-0.68 TAC66-26: fluid interchange (with the interchange setting a man drawn out of his place into a team-mate's of his line or the next trades places with him for good when that shortens both men's way to a place, the team-mate free of the ball, a chase or a run fills the one left; the sheet's places move, so everything done by place follows; a man in another's place, or passing to one, passes less truly by pair cohesion and familiarity, the side tires faster; brains.json interchange rows from 1958, placeholder); sides without the setting play bit for bit; ecs-0.67 TAC66-25: the overlapping full back (an OVERLAP-duty full back runs past the man on the ball on his flank in the other half, outside him; a holding half drops into his space; the carrier looks for the run; brains.json overlap rows from 1958, placeholder); sides without the duty play bit for bit; ecs-0.66 TAC66-24: man-marking per slot: from the season's manMarking row a MARK slot (stopper role, catenaccio and 1-3-3-3 markers) follows his duty man anywhere in his own half (no leash to his zone), races to stay tight on him whatever his marking, closes him on the ball, helps a team-mate only near his man, never runs back to his place, and a marker without a man from the table takes the nearest free attacker by role; sides without markers play bit for bit; ecs-0.65 TAC66-23: the libero takes the ball the other side plays (or a loose one) into the space behind his back line (a head start in his side's race for it, brains.json sweeperClaimS) and steps into midfield with it only with no opponent within the season's free radius (sweeperCarry rows from 1958, placeholder), else passes or clears; sides without a libero play bit for bit; ecs-0.64 TAC66-07: the back four steps up together for offside on its leader's call (a ball back or square), a man out of step by cohesion plays the runners on (offsideTrap with a flat back four under the two-opponent law; the old shapes keep the static line); ecs-0.63 TAC66-05: the ECS AI plays tempo (patient: safer lanes, sideways passes, the ball kept; quick: forward first, through and long balls, released sooner) and the counter-attack (a window after winning the ball in open play: forward passes, balls in behind, the carry, runs sooner and one more runner); neutral knobs play bit for bit; TAC66-06 the press zone, TAC66-10 per-slot roles and TAC66-12: named corner, free-kick and long-throw takers and a named man-marker (SetPieceRole, UnitDefence) ride the same version (default knobs play bit for bit); TAC66-11 rides ecs-0.64 too: the new roles on ECS (ball-winner closes down in his zone, team-mates look for the playmaker who takes no man, long balls and crosses to the target man who holds it up, the free role drifts to the ball side and space, the wide man cuts inside and shoots; per-slot knobs chaser, outletWeight, targetWeight, freedom, wShot, cutInside; hug the line reads its early cross; no roles plays bit for bit); ecs-0.62 ENG-FOGSTOP: the referee may stop a match when the fog comes down and he cannot see both goals (a seeded thickening of the day's fog in the fog months, FogStops; the ECS match plays to that minute as for darkness, the earlier of the two stops wins, one voids budget); (ecs-0.60 never used: reserved for ENG-FOGSTOP, which shipped as 0.62); ecs-0.61 FIX-CONTSLICE-b: a continental tie has no dusk window (a floodlit night, as the darkness stop reads it; fog and lamps unchanged); ecs-0.59 ORD-FOG: the secretary's order for a murky day (keep it on the ground: the whole shift, whatever the orders and place notes; play our usual game: the shift times 1 - sightUsualHold; leave it to the captain: as ecs-0.57), the AI's from its identity and the forecast; (ecs-0.58 never used: claimed by ENG-FOGSTOP, which shipped as 0.62); ecs-0.57 ENG-SIGHT-c: the sides adapt to fog, unlit patches and deep dusk (shorter passing and a lower ball, the back line a little deeper, the keeper nearer his line, the wingers infield; the shift grows with the murk and a long-ball side's long game, an order or a place note for the long ball holds part of it back; SightAdaptation through TacticKnobs, AiParams sight*; dusk from the darkness stop's gloom, read only by the adaptation; the report's why line); (ecs-0.56 never used: claimed by ENG-FOGSTOP, which shipped as 0.62); ecs-0.55 ENG-DARKSTOP: from the IFAB law of 1889 the referee may stop a match running into the dark (a seeded chance rising with the gloom, DarkStops; the ECS match plays to that minute as for a lamp failure); ecs-0.54 ENG-SPIRITS: MOR-03 spirits scale each man's ratings (Spirits.manFactor via the adapter's dayFactor; 1 at level, so no golden moves); ecs-0.53 ENG-SIGHT-b: sight on (fog and unlit patches make far and dark men harder to read: noisier beliefs, long balls into the murk riskier; a long ball weighs the clarity of its target; Sight weight 1, fog loss 1.0 by the square of distance over visibility, dark loss 0.4, floor 0.3; lamp sightReach so a lit night is ~90 % lit); ecs-0.52 TAC65-06: catenaccio in ECS (the libero sweeps behind the line, stoppers mark the strikers man for man, brains.json markingSweeper), an in-match order from its era gate; ecs-0.51 TAC65-05: ECS anchors for 4-2-4, 4-3-3 and 4-4-2 (a spot per phase from each slot's duty, overlapping full backs, brains.json markingModern; the 1888-1957 shapes play bit for bit as before); ecs-0.50 CAL-25: a side three or more down loses heart (noise, wins by 5+ about 11 %), the keeper holds his ground at a penalty kick and dives late, a penalty struck truer (conversion about 70 %), 1891 referee discretion 0.11 -> 0.105; ecs-0.49 FIX-CAL91: 1891 referee discretion share 0.15 -> 0.11 (1891-92 back in its bands); ecs-0.48 RULE-EFF2: added time (1898) and the advantage (1903) from the era day; ecs-0.47 RULE-EFF1: 1889-93 laws (referee without appeal 1889/1891, kicker's second touch and dangerous play 1892, penalty for pushing 1893); ecs-0.46 ERA-25: 1903-25 laws from the era day (restarts, ten yards, offside line of the day), third back, W-M, free-kick specialist; ecs-0.45 ERA-94: Pack A laws (1895 referee full control, penalty area and nets from the era day); ecs-0.43 TAC-CAL: tuning after TAC-11 identities (dry roll drag, dribble space, away noise); ecs-0.42 TAC-08: familiarity and cohesion (pass noise, confusion spells, duties, offside line); ecs-0.41 PITCH-01b: each ground's size, slope and season wear

    /**
     * The engine version read through a call, not the inlined constant: ENGINE_VERSION is initialised through
     * String.valueOf so javac does not copy it into other classes (a stale test class kept the old text, SPD-04).
     */
    public static String engineVersion() {
        return ENGINE_VERSION;
    }

    private final PhysicsParams params;
    private final PitchParams pitchParams;
    private final KitParams kit;

    public EcsMatchEngine() {
        this(new PhysicsParams());
    }

    public EcsMatchEngine(PhysicsParams params) {
        this(params, PitchParams.defaults1888(), KitParams.season1888());
    }

    /** An engine for one era: its Laws and ball in {@code params}, its ground and kit (F-05). */
    public EcsMatchEngine(PhysicsParams params, PitchParams pitchParams, KitParams kit) {
        this.params = params.validate();
        this.pitchParams = pitchParams;
        this.kit = kit.validate();
    }

    public PhysicsParams params() {
        return params;
    }

    public PitchParams pitchParams() {
        return pitchParams;
    }

    public KitParams kit() {
        return kit;
    }

    /** The clock this engine plays at (E-19d). */
    public TickProfile tickProfile() {
        return TickProfile.of(params);
    }

    /**
     * @param rng the match fork, {@code game.random().fork("match:" + input.matchKey())}
     */
    public EcsMatchResult play(EcsMatchInput input, RandomSource rng) {
        return play(input, rng, null);
    }

    /**
     * Same as {@link #play(EcsMatchInput, RandomSource)}; {@code atFullTime} (may be null) then reads the world, e.g.
     * the calibration harness counting injuries (E-20). It runs after the last tick, so it never changes a result.
     */
    public EcsMatchResult play(EcsMatchInput input, RandomSource rng,
            java.util.function.Consumer<MatchWorld> atFullTime) {
        return play(input, rng, atFullTime, List.of());
    }

    /** Replays a watched match from its seed and its recorded orders (F-01): the same result as the watched one. */
    public EcsMatchResult replay(EcsMatchInput input, RandomSource rng, List<MatchCommand> commands) {
        return play(input, rng, null, commands);
    }

    private EcsMatchResult play(EcsMatchInput input, RandomSource rng,
            java.util.function.Consumer<MatchWorld> atFullTime, List<MatchCommand> commands) {
        Live live = start(input, rng);
        for (MatchCommand c : commands) {
            live.command(c);
        }
        while (!live.finished()) {
            live.tick();
        }
        if (atFullTime != null) {
            synchronized (Families.LOCK) {
                atFullTime.accept(live.world());
            }
        }
        return live.result();
    }

    /**
     * A match readied to be played tick by tick (E-21f: the match screen watches it in the viewer). Playing it to the
     * end gives exactly the result of {@link #play(EcsMatchInput, RandomSource)} for the same input and stream: the
     * viewer's draw passes never change a simulated bit.
     */
    public Live start(EcsMatchInput input, RandomSource rng) {
        Setup s;
        synchronized (Families.LOCK) {
            s = setUp(input, rng);
        }
        return new Live(s, input, rng);
    }

    /** One match in progress: {@link #tick()} until {@link #finished()}, then {@link #result()}. */
    /** Ordinals of a side's shape, style and instruction in force, and those waiting for a dead ball (-1 none). */
    public record OrderState(int shape, int style, int instruction, int pendingShape, int pendingStyle,
            int pendingInstruction) {
    }

    public final class Live {
        private final Setup s;
        private final EcsMatchInput input;
        private final RandomSource rng;
        private final long halfTicks;
        private final List<EcsMatchResult.Goal> goals = new ArrayList<>();
        private long done;
        private double halfTimeMass;
        private final List<MatchCommand> commands = new ArrayList<>();
        private final List<MatchCommand> queued = new ArrayList<>();
        /** F-16: these sides' AI talks are given by the engine itself at the break (headless AI matches). */
        private final java.util.Set<Team> autoTalks = java.util.EnumSet.noneOf(Team.class);
        /** B-17: these sides' captains give the period orders at dead balls (logged), until their manager orders. */
        private final java.util.Set<Team> autoCaptains = java.util.EnumSet.noneOf(Team.class);
        /** B-17: sides whose manager has given an instruction: their captain leaves the orders to him. */
        private final java.util.Set<Team> managed = java.util.EnumSet.noneOf(Team.class);
        /** TAC65-10: these sides' AI takes off a man whose name was taken (under ANY, after 60'), logged as an order. */
        private final java.util.Set<Team> autoSubs = java.util.EnumSet.noneOf(Team.class);
        /** TAC65-10: sides whose manager has given his own substitute order: the AI leaves the bench to him. */
        private final java.util.Set<Team> subsManaged = java.util.EnumSet.noneOf(Team.class);
        private boolean aiSubOrdering;
        /** TAC65-10: per side, the AI has ordered its booked man off (once a match). */
        private final boolean[] bookedOrdered = new boolean[2];
        /** TAC65-10: fouls given against each player ref so far, read from the log up to entry {@code foulsRead}. */
        private final int[] foulsGiven = new int[32];
        private int foulsRead;
        /** B-17: the captains' leadership (the best on each sheet at kick-off), by team ordinal. */
        private final double[] captainLead = new double[2];
        private boolean captainOrdering;
        /** TAC-05: each side's captain's book in play, by team ordinal (null: none, the B-17 reading). */
        private final BookState[] books = new BookState[2];
        /** TAC-05: leadership and football sense (shares) by team ordinal and original slot, for the book's captain. */
        private final double[][] lead = new double[2][MAX_SLOTS];
        private final double[][] sense = new double[2][MAX_SLOTS];
        /** TAC-05: the score at the break (-1 until the second half). */
        private int halfHome = -1, halfAway = -1;
        private boolean talked;
        /** TAC-14: shots and goals so far by player ref, read from the log up to entry {@code dangerRead}. */
        private final int[] dangerShots = new int[32], dangerGoals = new int[32];
        private int dangerRead;
        /** A-14A: ticks with the ball dead (restart pending) and throw-ins awarded; read after each tick, never hashed. */
        private long deadBallTicks;
        private int throwIns;
        private boolean wasDead;
        /** F-12b: the live count behind the watched stats panel (the result's stats come from the log, MD-02h). */
        private final com.rndmodgames.futtoboru.engine.report.MatchStats.Tally tally;
        /** A-02: the state hash at kick-off and after every minute (reads only, so no simulated bit moves). */
        private final StateTrail trail;
        private final long ticksPerMinute;
        /** SUB-05b: the substitutes' system of a match with a bench (TAC65-08: or a substitute order), else null. */
        private SubstitutionSystem subs;

        private Live(Setup s, EcsMatchInput input, RandomSource rng) {
            this.s = s;
            this.input = input;
            this.rng = rng;
            this.halfTicks = (long) input.halfMinutes() * 60L * params.tickHz;
            this.tally = new com.rndmodgames.futtoboru.engine.report.MatchStats.Tally(s.world());
            this.ticksPerMinute = 60L * params.tickHz;
            s.play().abandonAtTick = input.abandonAtMinute() > 0 ? input.abandonAtMinute() * ticksPerMinute : 0;
            s.play().abandonWhy = input.abandonAtMinute() > 0 ? input.abandonWhy() : null; // ENG-FOGSTOP: viewer only
            this.trail = new StateTrail(params.tickHz);
            trail.add(s.world().stateHash());
            // SUB-05b: only a match with a bench needs the substitutes' log (none before 1965)
            this.subs = input.home().sheet().bench().isEmpty() && input.away().sheet().bench().isEmpty() ? null
                    : s.world().engine().getSystem(SubstitutionSystem.class);
            for (Entity e : s.world().engine().getEntitiesFor(
                    Families.all(BodyComponent.class, com.rndmodgames.futtoboru.match.ecs.action.SkillComponent.class))) {
                int t = e.getComponent(BodyComponent.class).team.ordinal();
                com.rndmodgames.futtoboru.match.ecs.action.SkillComponent skill =
                        e.getComponent(com.rndmodgames.futtoboru.match.ecs.action.SkillComponent.class);
                double lead = skill.leadership;
                captainLead[t] = Math.max(captainLead[t], lead);
                int slot = e.getComponent(BodyComponent.class).slot;
                if (slot >= 0 && slot < MAX_SLOTS) {
                    this.lead[t][slot] = lead;
                    this.sense[t][slot] = skill.sense;
                }
            }
            for (Team side : Team.values()) {
                CaptainBook book = (side == Team.HOME ? input.home() : input.away()).book();
                if (!book.isEmpty()) { // TAC-05: its own stream, so no other draw moves
                    books[side.ordinal()] = new BookState(book, rng.fork("book:" + side.name()));
                }
            }
        }

        /** A-02: the state hash at kick-off and after each minute played so far (see {@link StateTrail}). */
        public StateTrail trail() {
            return trail;
        }

        public MatchWorld world() {
            return s.world();
        }

        /** The input this match was started with (the pre-match scene reads attendance and ground from it). */
        public EcsMatchInput input() {
            return input;
        }

        /** The side that kicked off the first half (the engine's decision; the pre-match toss is phrased from it). */
        public Team kickingOff() {
            return Team.values()[s.play().kickedOffFirst];
        }

        /** E-23: the side that won the toss (the other kicks off, unless he took the kick-off: TAC-03). */
        public Team tossWinner() {
            return s.tossWinner();
        }

        /** E-23: the end the toss winner chose to defend. */
        public PitchEnd tossWinnerDefends() {
            return firstHalfEnds().endDefendedBy(tossWinner());
        }

        /** ECS-WIND: the air the ball flies through, m/s along x (toward EAST); 0 on a still day. */
        public double windX() {
            return s.world().engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class).physics()
                    .windX();
        }

        /** ECS-WIND: the air the ball flies through, m/s along y; 0 on a still day or down the ground. */
        public double windY() {
            return s.world().engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class).physics()
                    .windY();
        }

        /**
         * PITCH-01b: the side attacking down the slope now (the ends change at half time), null on a level ground.
         */
        public Team downhillAttacker() {
            double grade = input.slopeGrade();
            return grade == 0 ? null : s.play().ends().attackerOf(grade > 0 ? PitchEnd.EAST : PitchEnd.WEST);
        }

        /** The ends of the first half as the engine set them (valid before the first tick). */
        public MatchEnds firstHalfEnds() {
            return s.play().ends();
        }

        /**
         * The manager's order (F-01), logged and applied at the start of tick {@code c.tick()} (not before the next
         * tick to play); it takes effect at the next dead ball. Same seed + same commands = same match.
         */
        public void command(MatchCommand c) {
            if (c.tick() < done) {
                throw new IllegalArgumentException("tick " + c.tick() + " is already played (" + done + ")");
            }
            int at = queued.size();
            while (at > 0 && queued.get(at - 1).tick() > c.tick()) {
                at--;
            }
            queued.add(at, c);
            commands.add(c);
            if ((c.kind() == MatchCommand.Kind.INSTRUCTION || c.kind() == MatchCommand.Kind.STEP)
                    && !captainOrdering) {
                managed.add(c.side()); // B-17: the manager has taken the orders over from his captain
            }
            if (c.kind() == MatchCommand.Kind.SUBSTITUTE && !aiSubOrdering) {
                subsManaged.add(c.side()); // TAC65-10: the manager's own change: the AI leaves his bench alone
            }
        }

        /** An order given now, at the next tick to play. */
        public MatchCommand order(Team side, MatchCommand.Kind kind, int arg) {
            MatchCommand c = new MatchCommand(done, side, kind, arg);
            command(c);
            return c;
        }

        /** F-16: the engine gives these sides' half-time talks by {@link TeamTalk#aiChoice} (headless matches). */
        public void autoTalks(Team... sides) {
            autoTalks.addAll(java.util.Arrays.asList(sides));
        }

        /**
         * B-17: these sides' captains pick the period orders at each dead ball by the score and the minute
         * ({@link com.rndmodgames.futtoboru.match.ecs.ai.Captain#order}); each change is ordered now, so it is logged and
         * replays. A side whose manager gives an instruction keeps his orders from then on.
         */
        public void autoCaptains(Team... sides) {
            autoCaptains.addAll(java.util.Arrays.asList(sides));
        }

        /**
         * TAC65-10 (START_1965.md TAC65-10, ERA_RULES 6.4 ANY): these sides' AI takes off a man whose name the referee
         * took ({@link com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes#NAME_TAKEN_FOULS} fouls given
         * against him) at a dead ball from the 60th minute, where the day's rule allows any change. Each change is
         * ordered now (a logged {@code SUBSTITUTE} command, checked by the referee as the manager's), so it replays.
         * Before the any-reason rule (1965-66: injury only) nothing is read and nothing ordered.
         */
        public void autoSubs(Team... sides) {
            autoSubs.addAll(java.util.Arrays.asList(sides));
        }

        /** TAC65-10: the AI's booked-man change at the start of a dead ball (reads the log, orders through it). */
        private void bookedCall() {
            if (subs == null || s.world().params().rules.substituteReason()
                    != com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason.ANY) {
                return;
            }
            readFouls();
            double minute = com.rndmodgames.futtoboru.match.ecs.ai.Captain.minute(done, halfTicks);
            if (minute < com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.BOOKED_FROM) {
                return;
            }
            for (Team side : autoSubs) {
                int t = side.ordinal();
                if (subsManaged.contains(side) || bookedOrdered[t]) {
                    continue;
                }
                for (int slot = 1; slot < 16; slot++) {
                    if (foulsGiven[MatchEvent.ref(t, slot)]
                            < com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.NAME_TAKEN_FOULS) {
                        continue;
                    }
                    int place = subs.benchFor(side, slot);
                    if (place < 0 || subs.checkOrder(side, slot, place) != null) {
                        continue;
                    }
                    bookedOrdered[t] = true;
                    aiSubOrdering = true;
                    try {
                        command(MatchCommand.substitute(done, side, slot, place));
                    } finally {
                        aiSubOrdering = false;
                    }
                    break;
                }
            }
        }

        /**
         * TAC65-10: counts the fouls given since the last read by player ref; a substitute who takes over a slot starts
         * with a clean name. Reads the log only: no draw, nothing hashed.
         */
        private void readFouls() {
            MatchEventLog log = s.events().log();
            for (; foulsRead < log.size(); foulsRead++) {
                MatchEventType type = log.type(foulsRead);
                if (type != MatchEventType.FOUL && type != MatchEventType.SUBSTITUTION) {
                    continue;
                }
                MatchEvent e = log.get(foulsRead);
                int ref = e.actor();
                if (ref < 0 || ref >= foulsGiven.length) {
                    continue;
                }
                if (type == MatchEventType.SUBSTITUTION) {
                    foulsGiven[ref] = 0;
                } else if (e.given()) {
                    foulsGiven[ref]++;
                }
            }
        }

        /** TAC65-10, read only: fouls given against {@code side}'s man of original slot {@code slot} so far. */
        public int foulsGiven(Team side, int slot) {
            readFouls();
            int ref = MatchEvent.ref(side.ordinal(), slot);
            return ref < 0 ? 0 : foulsGiven[ref];
        }

        /** B-17: the captains' calls at the start of a dead ball (reads the state, orders through the log). */
        private void captainsCall() {
            double minute = com.rndmodgames.futtoboru.match.ecs.ai.Captain.minute(done, halfTicks);
            for (Team side : autoCaptains) {
                if (managed.contains(side)) {
                    continue;
                }
                if (books[side.ordinal()] != null) { // TAC-05: the book in place of the captain's own reading
                    bookCall(side, books[side.ordinal()], minute, false);
                    continue;
                }
                int diff = side == Team.HOME ? homeGoals() - awayGoals() : awayGoals() - homeGoals();
                com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction call =
                        com.rndmodgames.futtoboru.match.ecs.ai.Captain.order(diff, minute, captainLead[side.ordinal()]);
                OrderState st = orderState(side);
                int effective = st.pendingInstruction() >= 0 ? st.pendingInstruction() : st.instruction();
                if (call.ordinal() != effective) {
                    captainOrdering = true;
                    try {
                        order(side, MatchCommand.Kind.INSTRUCTION, call.ordinal());
                    } finally {
                        captainOrdering = false;
                    }
                }
            }
        }

        /**
         * TAC-05: the captain reads his book at a dead ball (or at the break): each trigger not yet carried out whose
         * situation holds is first read (a misread lets it pass), then acted on after his delay, at a dead ball, with
         * his chance per dead ball ({@link CaptainBook}); a half-time situation is carried out at the break, surely
         * (the score at the change is plain to read, and the break is long enough to tell every man). Every
         * change is ordered now, so it is logged and replays; the era's bench rule decides when it takes hold.
         */
        private void bookCall(Team side, BookState b, double minute, boolean atBreak) {
            int t = side.ordinal();
            TeamTacticsComponent tc = tacticsOf(side);
            if (tc == null) {
                return;
            }
            int captain = captainSlot(t, b.book.captainSlot(), tc);
            double l = captain >= 0 ? lead[t][captain] : 0;
            double iq = captain >= 0 ? sense[t][captain] : 0;
            int diff = side == Team.HOME ? homeGoals() - awayGoals() : awayGoals() - homeGoals();
            List<CaptainBook.Rule> rules = b.book.rules();
            for (int i = 0; i < rules.size(); i++) {
                if (b.done[i]) {
                    continue;
                }
                CaptainBook.Rule r = rules.get(i);
                if (!holds(r, side, tc, b.book, diff, minute)) {
                    b.dueAt[i] = Double.NaN; // a situation that passed is read afresh when it comes again
                    continue;
                }
                if (r.when().atHalf()) { // the break: the orders are carried onto the field, no draw
                    b.done[i] = true;
                    act(side, b.book, r);
                    continue;
                }
                if (Double.isNaN(b.dueAt[i])) {
                    if (b.rng.nextDouble() < CaptainBook.misreadChance(iq)) {
                        b.done[i] = true; // he misread it and lets it pass
                        continue;
                    }
                    b.dueAt[i] = minute + CaptainBook.delayMinutes(l);
                }
                if (minute < b.dueAt[i]) {
                    continue;
                }
                if (b.rng.nextDouble() >= CaptainBook.actChance(l)) {
                    continue; // not this dead ball
                }
                b.done[i] = true;
                act(side, b.book, r);
            }
        }

        /** TAC-05: the armband man while he is on the field, else the best leader left; -1 with nobody. */
        private int captainSlot(int t, int armband, TeamTacticsComponent tc) {
            if (armband >= 0 && armband < tc.size && tc.slotOf[armband] != TeamTacticsComponent.NO_SLOT) {
                return armband;
            }
            int best = -1;
            for (int k = 0; k < tc.size && k < MAX_SLOTS; k++) {
                if (tc.slotOf[k] != TeamTacticsComponent.NO_SLOT && (best < 0 || lead[t][k] > lead[t][best])) {
                    best = k;
                }
            }
            return best;
        }

        /** TAC-05: does the rule's situation hold now for this side. */
        private boolean holds(CaptainBook.Rule r, Team side, TeamTacticsComponent tc, CaptainBook book, int diff,
                double minute) {
            boolean second = halfHome >= 0;
            int halfDiff = side == Team.HOME ? halfHome - halfAway : halfAway - halfHome;
            return switch (r.when()) {
                case BEHIND_AFTER -> diff < 0 && minute >= r.minute();
                case BEHIND_BY_TWO_AFTER -> diff <= -2 && minute >= r.minute();
                case AHEAD_AFTER -> diff > 0 && minute >= r.minute();
                case AHEAD_BY_TWO_AFTER -> diff >= 2 && minute >= r.minute();
                case LEVEL_AT_HALF -> second && halfDiff == 0;
                case AHEAD_AT_HALF -> second && halfDiff > 0;
                case BEHIND_AT_HALF -> second && halfDiff < 0;
                case AGAINST_WIND -> second && againstWind(side);
                case HEAVY_GROUND -> book.heavyGround();
                case FROZEN_GROUND -> book.frozenGround();
                case MAN_HURT -> (tc.offMask | tc.passengerMask) != 0;
                case DANGER_MAN_UNMARKED -> dangerManShowing(side == Team.HOME ? Team.AWAY : Team.HOME);
            };
        }

        /**
         * TAC-14: has the other side's most dangerous man (the one with the most goals, then shots, so far) scored or
         * had two shots. Read from the event log, only counting the events not yet read; no draw, nothing hashed.
         */
        private boolean dangerManShowing(Team foe) {
            MatchEventLog log = s.events().log();
            for (; dangerRead < log.size(); dangerRead++) {
                MatchEventType type = log.type(dangerRead);
                if (type != MatchEventType.SHOT && type != MatchEventType.GOAL) {
                    continue;
                }
                MatchEvent e = log.get(dangerRead);
                int ref = e.actor();
                if (ref < 0 || ref >= dangerShots.length || (type == MatchEventType.GOAL && e.ownGoal())) {
                    continue;
                }
                if (type == MatchEventType.SHOT) {
                    dangerShots[ref]++;
                } else {
                    dangerGoals[ref]++;
                }
            }
            for (int slot = 0; slot < 16; slot++) {
                int ref = foe.ordinal() * 16 + slot;
                if (dangerGoals[ref] > 0 || dangerShots[ref] >= CaptainBook.DANGER_SHOTS) {
                    return true;
                }
            }
            return false;
        }

        /** TAC-05: the side plays into a wind down the ground of at least {@link CaptainBook#WIND_AGAINST_MS}. */
        private boolean againstWind(Team side) {
            EcsMatchInput.Wind wind = input.wind();
            if (wind.calm() || wind.across() || wind.speedMs() < CaptainBook.WIND_AGAINST_MS) {
                return false;
            }
            double x = windX();
            return x != 0 && (x > 0) != (s.play().attackSign(side) > 0);
        }

        /** TAC-05: carries a rule out: an order, or a plan of the book (its shape and style, then the plan). */
        private void act(Team side, CaptainBook book, CaptainBook.Rule r) {
            captainOrdering = true;
            try {
                OrderState st = orderState(side);
                if (r.then() == CaptainBook.Then.ORDER) {
                    TeamTacticsComponent tc = tacticsOf(side);
                    if (r.step() >= 0 && tc != null && tc.stepOrders().get(r.step()) != null) {
                        order(side, MatchCommand.Kind.STEP, r.step()); // TAC66-17: a modern step, as a STEP order
                    } else if (r.order() != com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction.NONE) {
                        instruct(side, st, r.order());
                    }
                    return;
                }
                int slot = r.then() == CaptainBook.Then.CHASING ? CaptainBook.CHASING : CaptainBook.HOLDING;
                CaptainBook.Plan plan = book.plan(slot);
                if (plan == null) { // no plan chosen: throw men forward, or keep it tight (B-17's own orders)
                    instruct(side, st, slot == CaptainBook.CHASING
                            ? com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction.BACKS_UP
                            : com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction.STAY_HOME);
                    return;
                }
                int shape = st.pendingShape() >= 0 ? st.pendingShape() : st.shape();
                if (plan.shape().ordinal() != shape) {
                    order(side, MatchCommand.Kind.SHAPE, plan.shape().ordinal());
                }
                int style = st.pendingStyle() >= 0 ? st.pendingStyle() : st.style();
                if (plan.style().ordinal() != style) {
                    order(side, MatchCommand.Kind.STYLE, plan.style().ordinal());
                }
                order(side, MatchCommand.Kind.TACTIC, slot);
            } finally {
                captainOrdering = false;
            }
        }

        private void instruct(Team side, OrderState st,
                com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction instruction) {
            int effective = st.pendingInstruction() >= 0 ? st.pendingInstruction() : st.instruction();
            if (instruction != null && instruction.ordinal() != effective) {
                order(side, MatchCommand.Kind.INSTRUCTION, instruction.ordinal());
            }
        }

        private TeamTacticsComponent tacticsOf(Team side) {
            for (Entity e : s.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
                TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
                if (tc.team == side) {
                    return tc;
                }
            }
            return null;
        }

        /** True once the break has come (second half). */
        public boolean inSecondHalf() {
            return s.play().half == 2;
        }

        /**
         * F-16 (D31): the talk an AI side gives at the break, chosen from the score and the two sheets' strength and
         * ordered now, so it is logged and replays. Nothing for NONE.
         */
        public void aiTalk(Team side) {
            int diff = side == Team.HOME ? homeGoals() - awayGoals() : awayGoals() - homeGoals();
            double mine = TeamTalk.strength((side == Team.HOME ? input.home() : input.away()).sheet());
            double theirs = TeamTalk.strength((side == Team.HOME ? input.away() : input.home()).sheet());
            TeamTalk talk = TeamTalk.aiChoice(diff, mine - theirs);
            if (talk != TeamTalk.NONE) {
                order(side, MatchCommand.Kind.TALK, talk.ordinal());
            }
        }

        /**
         * TAC65-09: the substitutes' system, for read-only questions (the watch screen's Substitute button:
         * {@link SubstitutionSystem#checkOrder}, its bench and the men on the field); null when the world has none.
         */
        public SubstitutionSystem substitutes() {
            return s.world().engine().getSystem(SubstitutionSystem.class);
        }

        /** Every order given so far, in the order given: what the recorded result keeps. */
        public List<MatchCommand> commands() {
            return java.util.Collections.unmodifiableList(commands);
        }

        /**
         * Read only (no sim change): what a side's orders stand at: in force now, and still waiting for a dead ball
         * (held by the side's tactics, or logged for the next tick and not yet given). A pending entry is -1 when none.
         */
        public OrderState orderState(Team side) {
            for (Entity e : s.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
                TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
                if (tc.team != side) {
                    continue;
                }
                int ps = tc.pendingShape() == null ? -1 : tc.pendingShape().ordinal();
                int py = tc.pendingStyle() == null ? -1 : tc.pendingStyle().ordinal();
                int pi = tc.pendingInstruction() == null ? -1 : tc.pendingInstruction().ordinal();
                for (MatchCommand c : queued) {
                    if (c.side() == side) {
                        switch (c.kind()) {
                            case SHAPE -> ps = c.arg();
                            case STYLE -> py = c.arg();
                            case INSTRUCTION -> pi = c.arg();
                            default -> { }
                        }
                    }
                }
                return new OrderState(tc.shape.ordinal(), tc.style.ordinal(), tc.instruction.ordinal(), ps, py, pi);
            }
            return new OrderState(-1, -1, -1, -1, -1, -1);
        }

        /**
         * TAC66-14, read only: the catalogue step code ordered in play per setting id for {@code side}, those in force
         * and those logged for the next tick (empty: none).
         */
        public java.util.Map<String, Integer> stepsOrdered(Team side) {
            TeamTacticsComponent tc = tacticsOf(side);
            if (tc == null) {
                return java.util.Map.of();
            }
            java.util.Map<String, Integer> out = new java.util.TreeMap<>(tc.stepsInForce());
            for (MatchCommand c : queued) {
                if (c.side() == side && c.kind() == MatchCommand.Kind.STEP) {
                    com.rndmodgames.futtoboru.match.ecs.ai.StepOrders.Entry e = tc.stepOrders().get(c.arg());
                    if (e != null) {
                        out.put(e.setting(), c.arg());
                    }
                }
            }
            return out;
        }

        /** TAC66-14, read only: the steps {@code side} may be ordered in play. */
        public com.rndmodgames.futtoboru.match.ecs.ai.StepOrders stepOrders(Team side) {
            TeamTacticsComponent tc = tacticsOf(side);
            return tc == null ? com.rndmodgames.futtoboru.match.ecs.ai.StepOrders.NONE : tc.stepOrders();
        }

        private void give(MatchCommand c) {
            if (c.kind() == MatchCommand.Kind.SUBSTITUTE) { // TAC65-08: held by the substitutes' system, not the tactics
                if (subs == null) {
                    subs = s.world().engine().getSystem(SubstitutionSystem.class);
                }
                subs.order(c.side(), c.subSlot(), c.subBench());
                return;
            }
            for (Entity e : s.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
                TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
                if (tc.team == c.side()) {
                    tc.order(c);
                }
            }
        }

        /** Ticks played so far. */
        public long ticksDone() {
            return done;
        }

        /** Ticks of the whole match (two halves), or up to the minute the referee abandons it (E-05, S10). */
        public long totalTicks() {
            // RULE-EFF2: from 1898 the referee adds time lost to each half (0 before: two halves on the minute)
            long full = halfTicks * 2 + s.play().addedFirst + s.play().addedSecond;
            return input.abandonAtMinute() > 0 ? Math.min(full, input.abandonAtMinute() * ticksPerMinute) : full;
        }

        public boolean finished() {
            return done >= totalTicks();
        }

        public int homeGoals() {
            return s.play().homeGoals;
        }

        public int awayGoals() {
            return s.play().awayGoals;
        }

        /** F-12b: the live tally behind the team stats. */
        public com.rndmodgames.futtoboru.engine.report.MatchStats.Tally tally() {
            return tally;
        }

        /** A-14A: ticks so far with the ball out of play or a restart pending (kick-offs and goal pauses included). */
        public long deadBallTicks() {
            return deadBallTicks;
        }

        /** A-14A: throw-ins awarded so far. */
        public int throwIns() {
            return throwIns;
        }

        /** A-14A: the tick profile's clock and how much of it the ball was dead, one line for logs and reports. */
        public String tickStats() {
            long t = s.world().tickCount();
            return String.format(java.util.Locale.ROOT, "%s: %d ticks, %d dead-ball (%.1f %%)",
                    TickProfile.of(s.world().params()), t, deadBallTicks, t == 0 ? 0.0 : 100.0 * deadBallTicks / t);
        }

        /** The events so far (grows while the match is played). */
        public MatchEventLog events() {
            return s.events().log();
        }

        /**
         * Plays one tick and notes a goal if one was given (E-17a): the side it counts for and the last player to play
         * the ball, and lets the event detector read the tick (E-17). Reads the state only after the tick, so it never
         * changes a simulated bit.
         */
        public void tick() {
            if (finished()) {
                throw new IllegalStateException("the match is over");
            }
            while (!queued.isEmpty() && queued.get(0).tick() <= done) {
                give(queued.remove(0));
            }
            PlayStateComponent play = s.play();
            int home = play.homeGoals;
            int away = play.awayGoals;
            s.world().tick();
            s.events().afterTick();
            logSubstitutions();
            tally.afterTick();
            done++;
            boolean dead = play.phase == PlayStateComponent.STOPPED;
            if (dead && !wasDead && !autoCaptains.isEmpty()) {
                captainsCall();
            }
            if (dead && !wasDead && !autoSubs.isEmpty()) {
                bookedCall(); // TAC65-10
            }
            if (dead) {
                deadBallTicks++;
                if (!wasDead && play.restartType() == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.THROW_IN) {
                    throwIns++;
                }
            }
            wasDead = dead;
            if (done % ticksPerMinute == 0) {
                trail.add(s.world().stateHash());
            }
            if (halfHome < 0 && s.play().half == 2) { // TAC-05: the break: the score then, and the books read
                if (s.play().addedFirst > 0) { // RULE-EFF2: the second half's minutes count from its own kick-off
                    s.events().log().setFirstHalfAddedTicks(s.play().addedFirst);
                }
                halfHome = play.homeGoals;
                halfAway = play.awayGoals;
                for (Team t : autoCaptains) {
                    if (books[t.ordinal()] != null && !managed.contains(t)) {
                        bookCall(t, books[t.ordinal()], 45.0, true);
                    }
                }
            }
            if (!autoTalks.isEmpty() && !talked && s.play().half == 2) {
                talked = true;
                for (Team t : autoTalks) {
                    aiTalk(t);
                }
            }
            if (done == halfTicks) {
                halfTimeMass = s.ball().massKg;
            }
            if (play.homeGoals == home && play.awayGoals == away) {
                return;
            }
            Team scoring = play.homeGoals != home ? Team.HOME : Team.AWAY;
            PossessionComponent poss = s.ballEntity().getComponent(PossessionComponent.class);
            int index = com.rndmodgames.futtoboru.match.ecs.action.GoalCredit.creditedIndex(poss, scoring.ordinal(),
                    s.world().tickCount(), s.world().tickSeconds()); // FIX-REV88-D: the shooter's on a save or block
            int team = index >= 0 && index < s.teamOf().length ? s.teamOf()[index] : -1;
            int slot = team >= 0 ? s.slotOf()[index] : -1;
            goals.add(new EcsMatchResult.Goal(scoring, team < 0 ? null : Team.values()[team], slot,
                    s.world().tickCount()));
        }

        /**
         * SUB-05b: each substitute who came on this tick, into the event log (his side, the slot he took, where he came
         * on, his bench place and the reason; SUB-05d: other = the man who went in goal for a keeper replaced by an outfield
         * substitute, else -1); the voice beat is {@link SubstitutionSystem#voiceKey}. Reads only.
         */
        private void logSubstitutions() {
            if (subs == null) {
                return;
            }
            for (SubstitutionSystem.Change c : subs.drain()) {
                s.events().log().add(s.world().tickCount(), com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.SUBSTITUTION,
                        c.team(), com.rndmodgames.futtoboru.match.ecs.events.MatchEvent.ref(c.team(), c.slot()),
                        c.gloves() >= 0 ? com.rndmodgames.futtoboru.match.ecs.events.MatchEvent.ref(c.team(), c.gloves()) : -1,
                        c.x(), c.y(), c.benchIndex() | c.reason().ordinal() << 8);
            }
            // TAC65-08: a manager's order the referee would not allow (its report line: Refusal.key())
            for (SubstitutionSystem.Refused r : subs.drainRefused()) {
                s.events().log().add(s.world().tickCount(), MatchEventType.SUB_REFUSED, r.team(),
                        com.rndmodgames.futtoboru.match.ecs.events.MatchEvent.ref(r.team(), r.slot()), -1, 0, 0,
                        r.benchIndex() | r.why().ordinal() << 8);
            }
        }

        /** The result of the finished match. */
        public EcsMatchResult result() {
            if (!finished()) {
                throw new IllegalStateException("the match is not over");
            }
            PlayStateComponent play = s.play();
            long actions = s.world().engine().getSystem(ActionSystem.class).totalActions();
            return new EcsMatchResult(input.matchKey(), ENGINE_VERSION, rng.getSeed(), s.world().tickCount(),
                    s.world().stateHash(), halfTimeMass == 0 ? s.ball().massKg : halfTimeMass, s.ball().massKg, play.homeGoals, play.awayGoals, actions,
                    play.offsidesGiven, play.foulsGiven, goals, s.events().log(),
                    // MD-02h: from the stored log alone, so a match nobody watched has the same stats as a watched one
                    com.rndmodgames.futtoboru.engine.report.MatchStats.fromEvents(s.events().log(), null).encode(),
                    // ENG-SIGHT-c: how far each side adapted to the murk, for the report's why line
                    com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.encode(tacticsOf(Team.HOME),
                            tacticsOf(Team.AWAY)));
        }
    }

    /** TAC-05: most men a side can have (original slots). */
    private static final int MAX_SLOTS = 16;

    /** TAC-05: one side's book in play: its stream, and per rule whether it is done and when he acts on it. */
    private static final class BookState {
        final CaptainBook book;
        final RandomSource rng;
        final boolean[] done;
        final double[] dueAt;

        BookState(CaptainBook book, RandomSource rng) {
            this.book = book;
            this.rng = rng;
            this.done = new boolean[book.rules().size()];
            this.dueAt = new double[book.rules().size()];
            java.util.Arrays.fill(dueAt, Double.NaN);
        }
    }

    /** The world at kick-off and what {@link #runHalf} needs. */
    private record Setup(MatchWorld world, Entity ballEntity, BallComponent ball, PlayStateComponent play,
            int[] teamOf, int[] slotOf, MatchEventDetector events, Team tossWinner) {
    }

    private Setup setUp(EcsMatchInput input, RandomSource rng) {
        PitchGeometry pitch = new PitchGeometry(pitchParams);
        MatchWorld world = new MatchWorld(params, input.pitch(), rng);
        MatchSystems.installSimulation(world, pitch);
        // E-23: the captains toss, from its own sub-stream so no other draw moves. The winner chooses ends, the loser
        // kicks off (1888 laws). ECS-WIND: the toss the game drew (MATCH-04) names the winner and his choice; the end
        // is then drawn on "toss:ends", and the wind blows toward the end he attacks first (WIND_FIRST) or his own
        // (WIND_LATER). Without a drawn toss the engine's own coin decides as before.
        RandomSource tossRng = rng.fork("toss");
        boolean coinWinner = tossRng.nextBoolean();
        boolean coinEnd = tossRng.nextBoolean();
        EcsMatchInput.Toss call = input.toss();
        Team tossWinner = call != null ? call.winner() : coinWinner ? Team.HOME : Team.AWAY;
        PitchEnd winnerDefends = (call != null ? rng.fork("toss:ends").nextBoolean() : coinEnd) ? PitchEnd.WEST
                : PitchEnd.EAST;
        windOver(world, input, call, winnerDefends, rng);
        if (input.slopeGrade() != 0) {
            // PITCH-01b: the ground's fall is fixed to the ground; the side going downhill changes with the ends
            world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.body.LocomotionSystem.class)
                    .setSlope(input.slopeGrade());
            world.engine().getSystem(ActionSystem.class).setSlope(input.slopeGrade());
        }
        // ENG-SIGHT-a/b: the day's fog and unlit patches reach perception (noisier beliefs; no draw)
        com.rndmodgames.futtoboru.match.ecs.ai.PerceptionSystem perceive = world.engine()
                .getSystem(com.rndmodgames.futtoboru.match.ecs.ai.PerceptionSystem.class);
        if (perceive != null) {
            perceive.setSight(input.sight());
        }
        // TAC-03: a winner who took the kick-off kicks off; the loser chose the ends
        Team kickingOff = call != null && call.choice() == EcsMatchInput.Toss.Choice.KICK_OFF ? tossWinner
                : tossWinner.other();
        MatchEnds ends = new MatchEnds(winnerDefends == PitchEnd.WEST ? tossWinner : kickingOff);
        BodySpawner.spawnTeams(world, pitch, input.home().sheet(), input.away().sheet(), kit, ends,
                kickingOff);
        Entity ballEntity = world.spawn(SpawnRole.BALL);
        BallComponent ball = BallComponent.atRest(0, 0, params.ballDryMassKg * (1.0 + input.ballCarryShare()));
        ballEntity.add(ball);
        Officials.spawn(world, pitch, ends);
        CrowdSystem.spawn(world, pitch, input.attendance(), input.neutral());
        PlayStateComponent play = PlayStateComponent.attach(ballEntity, ends, kickingOff, input.halfMinutes(),
                params.tickHz);
        AiSetup.install(world, side(input.home()), side(input.away()), ends);
        // ENG-SIGHT-c: in fog, unlit patches and dusk both sides adapt their game (none on a clear day; no draw)
        com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation adapt =
                com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation.applies(input.sight())
                        ? new com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation(input.sight(), params.ai,
                                pitch.halfLength(), pitch.halfWidth())
                        : null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) { // TAC-05
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            tc.setSight(adapt);
            tc.setMurkOrder((tc.team == Team.HOME ? input.home() : input.away()).murk()); // ORD-FOG
            tc.setStepOrders((tc.team == Team.HOME ? input.home() : input.away()).steps()); // TAC66-14
            CaptainBook book = (tc.team == Team.HOME ? input.home() : input.away()).book();
            for (int slot = CaptainBook.CHASING; slot < CaptainBook.SLOTS; slot++) {
                CaptainBook.Plan plan = book.plan(slot);
                if (plan != null) {
                    tc.setBookTactics(slot,
                            plan.knobs().toArray(new com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs[0]));
                }
            }
        }
        world.engine().getSystem(ActionSystem.class).setHomeGround(!input.neutral());
        // TAC-08: each side's familiarity and cohesion (neutral: nothing changes, nothing drawn)
        AiSetup.understanding(world, input.home().understanding(), input.away().understanding());
        world.engine().getSystem(ActionSystem.class).setUnderstanding(Team.HOME, input.home().understanding(),
                input.home().style() == com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle.COMBINATION);
        world.engine().getSystem(ActionSystem.class).setUnderstanding(Team.AWAY, input.away().understanding(),
                input.away().style() == com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle.COMBINATION);
        world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem.class)
                .setHomeGround(!input.neutral()); // B-19: the home side's calls carry in its own ground's din
        // SUB-05a: the named substitutes, inactive off the field, after every other entity (none before 1965)
        BodySpawner.spawnBench(world, input.home().sheet(), input.away().sheet());

        int[] teamOf = new int[world.engine().getEntities().size()];
        int[] slotOf = new int[teamOf.length];
        java.util.Arrays.fill(teamOf, -1);
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, IdentityComponent.class))) {
            int index = e.getComponent(IdentityComponent.class).index;
            BodyComponent body = e.getComponent(BodyComponent.class);
            teamOf[index] = body.team.ordinal();
            slotOf[index] = body.slot;
        }

        PitchConditions day = input.pitch() instanceof PatchPitch patched ? patched.day() : input.pitch(); // A-10
        MatchEventDetector events = new MatchEventDetector(world, pitch, ballEntity, play, day,
                input.halfMinutes(), params.ballDryMassKg);
        events.logToss(tossWinner, winnerDefends);
        return new Setup(world, ballEntity, ball, play, teamOf, slotOf, events, tossWinner);
    }

    /**
     * ECS-WIND: sets the air the ball flies through. Down the ground the toss gives its direction: toward the end the
     * winner attacks in the first half when he took the wind first, toward his own end when he faced it first; with
     * no such choice (a stub input) and across the ground the direction is drawn on {@code "wind"}. The speed is the
     * input's times {@link PhysicsParams#windDriftShare}. A still day sets nothing.
     */
    private void windOver(MatchWorld world, EcsMatchInput input, EcsMatchInput.Toss call, PitchEnd winnerDefends,
            RandomSource rng) {
        EcsMatchInput.Wind wind = input.wind();
        if (wind.calm() || params.windDriftShare <= 0) {
            return;
        }
        double speed = wind.speedMs() * params.windDriftShare;
        double sign;
        if (!wind.across() && call != null && call.choice() == EcsMatchInput.Toss.Choice.WIND_FIRST) {
            sign = winnerDefends.opposite().sign();
        } else if (!wind.across() && call != null && (call.choice() == EcsMatchInput.Toss.Choice.WIND_LATER
                || call.choice() == EcsMatchInput.Toss.Choice.KICK_OFF)) { // TAC-03: the loser took the wind first
            sign = winnerDefends.sign();
        } else {
            sign = rng.fork("wind").nextBoolean() ? 1 : -1;
        }
        double ax = wind.across() ? 0.0 : sign * speed;
        double ay = wind.across() ? sign * speed : 0.0;
        // A-10: the gusts' phases from their own fork, so no other draw moves
        RandomSource weather = rng.fork("weather");
        double phaseA = 2 * Math.PI * weather.nextDouble();
        double phaseB = 2 * Math.PI * weather.nextDouble();
        world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class).setWind(ax, ay, phaseA,
                phaseB);
        world.engine().getSystem(ActionSystem.class).setWind(ax, ay); // A-10: kicks aim through the day's wind
    }

    private static AiSetup.Side side(EcsMatchInput.Side s) {
        int[] order = new int[s.penaltyOrder().size()];
        for (int k = 0; k < order.length; k++) {
            order[k] = s.penaltyOrder().get(k);
        }
        return new AiSetup.Side(s.sheet().shape(), s.style(), order, s.sheet().lineup(), s.tactics(), s.takers());
    }
}
