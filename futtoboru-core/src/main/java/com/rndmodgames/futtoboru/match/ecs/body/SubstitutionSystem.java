package com.rndmodgames.futtoboru.match.ecs.body;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * SUB-05b (D73, ERA_RULES_1946_1966.md 6.2-6.4): substitutes come on in the ECS match. At a dead ball, where the
 * season's {@link RulesProfile} allows one ({@code maxSubstitutes} per side, {@code substituteReason}), a named man on
 * the bench ({@link BenchComponent}, SUB-05a) is brought on: the trainer signals, the referee waves him on at the
 * halfway touchline.
 *
 * <p><b>Who decides</b> is the instant result's substitution plan ({@link InstantSubstitutes}, SUB-03/SUB-07), so both
 * engines agree: the referee's check ({@link InstantSubstitutes#replaceable}: a man carried off, or a passenger before
 * 70'; a knock does not count; GOALKEEPER_INJURY only the keeper's slot), the bench pick
 * ({@link InstantSubstitutes#pickIndex}: a keeper for the keeper's place, an outfield man for an outfield place) and,
 * under ANY (England 1966-67), the trainer's {@link InstantSubstitutes.Plan} from the score at the change of ends (an
 * extra forward when behind after 65', a defender one goal up after 80', the tiredest man after 60'), its minute drawn
 * on {@code "tactic-sub:home"} / {@code "tactic-sub:away"} only when a plan is made.
 *
 * <p><b>Slot takeover:</b> every system keys a player on his body entity (creation index, original slot), so the
 * substitute takes over the departing man's slot in place: the slot's body plays on with the substitute's inputs
 * (athlete limits, skills, fresh stamina, unhurt), stands at the halfway touchline, and the side lays out its places
 * again ({@link TeamTacticsComponent#substituted}). The departing man is off for good: the bench entity turns
 * {@link BenchComponent#active} with the slot it took, the tick and the reason, all in the state hash. Each change is
 * queued for the event log ({@link #drain}) with the voice beat {@link #VOICE_KEY}.
 *
 * <p><b>Keeper hurt, outfield substitute</b> (SUB-05c, 6.4): the best-handling fit outfield man on the field takes the
 * gloves ({@link InstantSubstitutes#bestHandler}, as the instant result) and the substitute plays his place
 * ({@link TeamTacticsComponent#gloves}). A passenger is replaced only when hurt before 70': the minute he was first seen
 * hurt, not the dead ball the substitute waits for.
 *
 * <p><b>The manager's order</b> (TAC65-08, START_1965.md 5): a logged {@code MatchCommand.Kind.SUBSTITUTE} reaches
 * {@link #order} at its tick and waits here for the next dead ball, where it goes before the trainer's own changes of
 * that side. The referee checks it there against the day's rule ({@link RulesProfile}, read from
 * {@code EraRules.at(date, country, competition)}: the injured man only in 1965-66 England, any man from 1967-68,
 * Scotland from 13 Aug 1966), the limit and the bench; an order he will not allow is dropped with a {@link Refused}
 * ({@link #drainRefused}, logged as {@code SUB_REFUSED}, its report line {@link Refusal#key()}). A match without an
 * order reads and draws nothing new.
 *
 * <p>No bench, or a season without substitutes (every match before 1965), and this system reads nothing and draws
 * nothing: the match is bit for bit as before.
 */
public final class SubstitutionSystem extends EntitySystem implements SimSystem {

    private static final Team[] TEAMS = Team.values();

    /** The voice beat of a change: "the trainer signals, the referee waves him on" ({@code voice_sub_on_<n>}). */
    public static final String VOICE_KEY = "voice_sub_on";

    /**
     * SUB-05d: the voice beat of a keeper replaced by an outfield substitute, saying who went in goal
     * ({@code voice_sub_keeper_<n>}: {0} the man on, {1} the keeper off, {2} the man in goal).
     */
    public static final String VOICE_KEEPER_KEY = "voice_sub_keeper";

    /**
     * One change made: team ordinal, original slot taken, bench place, tick, {@link Substitution.Reason} and
     * (SUB-05c/d) {@code gloves}, the original slot of the outfield man who went in goal, -1 for every other change.
     */
    public record Change(int team, int slot, int benchIndex, long tick, Substitution.Reason reason, double x,
            double y, int gloves) {

        /** SUB-05d: the voice beat of this change ({@link #VOICE_KEEPER_KEY} when a man went in goal). */
        public String voiceKey() {
            return gloves >= 0 ? VOICE_KEEPER_KEY : VOICE_KEY;
        }
    }

    /**
     * SUB-05d: the voice beat of a logged SUBSTITUTION event: {@link #VOICE_KEEPER_KEY} when its {@code other} names
     * the man who went in goal, {@link #VOICE_KEY} otherwise.
     */
    public static String voiceKey(com.rndmodgames.futtoboru.match.ecs.events.MatchEvent event) {
        return event != null && event.other() >= 0 ? VOICE_KEEPER_KEY : VOICE_KEY;
    }

    /** TAC65-08: why the referee would not allow a manager's substitute order. Saved by ordinal: only append. */
    public enum Refusal {
        /** The day's rule has no substitutes (or none for this match). */
        NO_SUBSTITUTES,
        /** The rule allows only an injured man (or only the injured keeper) and this one is not. */
        NOT_INJURED,
        /** The side has used every substitute the rule allows. */
        LIMIT,
        /** ERA-SUBWIN: the rule allows a change only up to half-time and the second half is under way. */
        AFTER_INTERVAL,
        /** There is no man at that bench place, or he has already come on. */
        NO_MAN,
        /** The man named has already gone off (replaced or sent off), or is not on the field. */
        ALREADY_OFF;

        /** The report line's language key ({@code {0}} the man off, {@code {1}} the bench man, {@code {2}} the club). */
        public String key() {
            return "match_sub_order_refused_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** TAC65-08: a manager's order refused: team ordinal, the original slot named, the bench place, tick, why. */
    public record Refused(int team, int slot, int benchIndex, long tick, Refusal why) {
    }

    /** TAC65-08: a manager's order waiting for the next dead ball. */
    private record Order(Team team, int slot, int benchIndex) {
    }

    private final MatchWorld world;
    private PitchGeometry pitch;
    private MatchRoster.Slice players;
    private ImmutableArray<Entity> bench;
    private ImmutableArray<Entity> balls;
    private ImmutableArray<Entity> teams;
    /** Per side: the half-time plan is settled (ANY only), and the minute the planned change falls due (-1 none). */
    private final boolean[] planned = new boolean[2];
    private final int[] planDue = {-1, -1};
    private final InstantSubstitutes.Plan[] plan = new InstantSubstitutes.Plan[2];
    private final List<Change> pending = new ArrayList<>();
    /** TAC65-08: the manager's orders waiting for a dead ball (given order), and those refused since the last drain. */
    private final List<Order> orders = new ArrayList<>();
    private final List<Refused> refused = new ArrayList<>();
    /** SUB-05c: per side and original slot, the minute (of the 90) the man was first seen hurt (passenger or off), -1. */
    private final int[][] hurtMinute = new int[2][MAX_SLOTS];

    /** Original slots a side may have (the tactics' slot bit mask). */
    private static final int MAX_SLOTS = 32;

    public SubstitutionSystem(MatchWorld world) {
        super(SystemPriority.SUBSTITUTION);
        this.world = world;
        for (int[] side : hurtMinute) {
            Arrays.fill(side, -1);
        }
    }

    public void setPitch(PitchGeometry pitch) {
        this.pitch = pitch;
    }

    @Override
    public void addedToEngine(Engine engine) {
        players = world.roster().slice(LocomotionSystem.family());
        bench = engine.getEntitiesFor(Families.all(BenchComponent.class));
        balls = engine.getEntitiesFor(Families.all(PlayStateComponent.class));
        teams = engine.getEntitiesFor(Families.all(TeamTacticsComponent.class));
    }

    /**
     * TAC65-08: the manager's order (a logged {@code SUBSTITUTE} command, given at its tick): bench place
     * {@code benchIndex} of {@code team} on for the man of original slot {@code slot} at the next dead ball.
     */
    public void order(Team team, int slot, int benchIndex) {
        if (team == null) {
            throw new IllegalArgumentException("no side");
        }
        orders.add(new Order(team, slot, benchIndex));
    }

    /** TAC65-08: the manager's orders refused since the last drain, in order (the engine logs them); clears them. */
    public List<Refused> drainRefused() {
        if (refused.isEmpty()) {
            return List.of();
        }
        List<Refused> out = List.copyOf(refused);
        refused.clear();
        return out;
    }

    @Override
    public void update(float ignoredFrameDelta) {
        if (bench.size() == 0 || balls.size() == 0 || !world.params().rules.substitutesAllowed()) {
            if (!orders.isEmpty()) { // TAC65-08: nobody may come on in this match: refused at once
                Refusal why = world.params().rules.substitutesAllowed() ? Refusal.NO_MAN : Refusal.NO_SUBSTITUTES;
                for (Order o : orders) {
                    refuse(o, why);
                }
                orders.clear();
            }
            return; // every match before 1965: nothing read, nothing drawn
        }
        PlayStateComponent play = balls.get(0).getComponent(PlayStateComponent.class);
        if (!play.started || play.fullTime()) {
            return;
        }
        noteInjuries(play);
        if (play.half == 2 && !planned[0]) {
            planHalfTime(play);
        }
        if (play.stopped()) {
            deadBall(play);
        }
    }

    /** The changes made since the last drain, in order (the engine logs them); clears the queue. */
    public List<Change> drain() {
        if (pending.isEmpty()) {
            return List.of();
        }
        List<Change> out = List.copyOf(pending);
        pending.clear();
        return out;
    }

    /** Substitutes used so far by {@code team}. */
    public int used(Team team) {
        int n = 0;
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && b.active) {
                n++;
            }
        }
        return n;
    }

    /**
     * SUB-05c: notes the minute each man is first seen a passenger or off, so the 70' cut-off for a passenger (6.4) is
     * read at the minute he was hurt, not at the dead ball the substitute waits for.
     */
    private void noteInjuries(PlayStateComponent play) {
        int n = players.refresh();
        int minute = -1;
        for (int i = 0; i < n; i++) {
            BodyComponent b = players.body[i];
            InjuryComponent inj = players.injury[i];
            if (inj == null || inj.state < InjuryComponent.PASSENGER || b.slot < 0 || b.slot >= MAX_SLOTS) {
                continue;
            }
            int[] side = hurtMinute[b.team.ordinal()];
            if (side[b.slot] < 0) {
                if (minute < 0) {
                    minute = minute(play);
                }
                side[b.slot] = minute;
            }
        }
    }

    /** SUB-05c: the minute the man of {@code slot} was hurt, or {@code fallback} when it is not known. */
    private int hurtAt(Team team, int slot, int fallback) {
        if (slot < 0 || slot >= MAX_SLOTS) {
            return fallback;
        }
        int m = hurtMinute[team.ordinal()][slot];
        return m >= 0 ? m : fallback;
    }

    /** The minute of the 90 (the halves scaled to 45 minutes each, so short test matches read the same). */
    private int minute(PlayStateComponent play) {
        if (play.halfTicks <= 0) {
            return 0;
        }
        long t = world.tickCount();
        long into = play.half == 1 ? t : t - play.secondHalfFrom();
        int m = (int) (45L * Math.max(0, into) / play.halfTicks);
        return (play.half - 1) * 45 + Math.min(m, 44);
    }

    /** ERA-SUBWIN: the second half has kicked off (a change at the interval is made before this tick). */
    private boolean secondHalfUnderway(PlayStateComponent play) {
        return play.half == 2 && world.tickCount() > play.secondHalfFrom();
    }

    /** SUB-07 (ANY): each side's trainer plans his change from the score at the change of ends. */
    private void planHalfTime(PlayStateComponent play) {
        planned[0] = true;
        planned[1] = true;
        if (world.params().rules.substituteReason() != SubstituteReason.ANY) {
            return;
        }
        for (Team t : TEAMS) {
            int s = t.ordinal();
            if (used(t) >= world.params().rules.maxSubstitutes() || unused(t) == 0) {
                continue;
            }
            InstantSubstitutes.Plan p = InstantSubstitutes.Plan.of(play.goals(t) - play.goals(t.other()));
            int from;
            int span;
            switch (p) {
                case FORWARD -> {
                    from = InstantSubstitutes.BEHIND_FROM;
                    span = InstantSubstitutes.BEHIND_SPAN;
                }
                case DEFENDER -> {
                    from = InstantSubstitutes.PROTECT_FROM;
                    span = InstantSubstitutes.PROTECT_SPAN;
                }
                default -> {
                    from = InstantSubstitutes.TACTICAL_FROM;
                    span = InstantSubstitutes.TACTICAL_SPAN;
                }
            }
            plan[s] = p;
            planDue[s] = from + world.random().fork("tactic-sub:" + (t == Team.HOME ? "home" : "away")).nextInt(span);
        }
    }

    private int unused(Team team) {
        int n = 0;
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && !b.active) {
                n++;
            }
        }
        return n;
    }

    /** At a dead ball: each side, home first, brings on whom the rule and the plan allow. */
    private void deadBall(PlayStateComponent play) {
        RulesProfile rules = world.params().rules;
        int minute = minute(play);
        boolean keeperOnly = rules.substituteReason() == SubstituteReason.GOALKEEPER_INJURY;
        boolean windowOpen = rules.substituteWindowOpen(secondHalfUnderway(play));
        int n = players.refresh();
        for (Team t : TEAMS) {
            if (!windowOpen) { // ERA-SUBWIN: no change after the interval, the AI's included; orders are refused
                plan[t.ordinal()] = null;
                if (!orders.isEmpty()) {
                    managerOrders(t, play, minute);
                }
                continue;
            }
            if (!orders.isEmpty()) {
                managerOrders(t, play, minute); // TAC65-08: the manager's own changes before the trainer's
                n = players.refresh();
            }
            // injuries first, in slot order (as the instant result: a hurt man before any tactical change)
            for (int i = 0; i < n; i++) {
                if (used(t) >= rules.maxSubstitutes() || unused(t) == 0) {
                    break;
                }
                BodyComponent b = players.body[i];
                InjuryComponent inj = players.injury[i];
                if (b.team != t || inj == null || replaced(t, b.slot) || play.sentOff(players.index[i])
                        || (keeperOnly && b.slot != 0)) {
                    continue;
                }
                if (!InstantSubstitutes.replaceable(inj.carriedOff, inj.state == InjuryComponent.PASSENGER,
                        hurtAt(t, b.slot, minute))) {
                    continue;
                }
                bringOn(t, i, b.slot == 0, keeperOnly,
                        keeperOnly ? Substitution.Reason.KEEPER : Substitution.Reason.INJURY);
            }
            int s = t.ordinal();
            if (plan[s] != null && minute >= planDue[s]) {
                InstantSubstitutes.Plan p = plan[s];
                plan[s] = null; // the trainer decides once, as at the instant result's interval
                if (used(t) < rules.maxSubstitutes() && unused(t) > 0) {
                    tactical(t, p, play);
                }
            }
        }
    }

    /**
     * TAC65-08: the waiting orders of {@code team}, in the order given: each one the referee allows is made now, each
     * one he does not is refused; either way it is done with. An order for a man still lying hurt on the field waits
     * for the first dead ball after he has been helped off (the referee's check reads him carried off then).
     */
    private void managerOrders(Team t, PlayStateComponent play, int minute) {
        RulesProfile rules = world.params().rules;
        for (int k = 0; k < orders.size();) {
            Order o = orders.get(k);
            if (o.team() != t) {
                k++;
                continue;
            }
            Entity benchEntity = benchEntity(t, o.benchIndex());
            int i = member(t, o.slot());
            if (i >= 0 && players.injury[i] != null && players.injury[i].liesOnField()) {
                k++; // a man still lying hurt on the field: the change waits until he has been helped off
                continue;
            }
            orders.remove(k);
            boolean onField = i >= 0 && !replaced(t, o.slot()) && !play.sentOff(players.index[i]);
            boolean hurt = onField && hurt(t, i, o.slot(), minute);
            Refusal why = check(rules, benchEntity != null && !benchEntity.getComponent(BenchComponent.class).active,
                    onField, used(t), hurt, o.slot() == 0, rules.substituteWindowOpen(secondHalfUnderway(play)));
            Substitution.Reason reason = switch (rules.substituteReason()) {
                case GOALKEEPER_INJURY -> Substitution.Reason.KEEPER;
                case INJURY -> Substitution.Reason.INJURY;
                default -> hurt ? Substitution.Reason.INJURY : Substitution.Reason.TACTICAL;
            };
            if (why != null) {
                refuse(o, why);
                continue;
            }
            BenchComponent sub = benchEntity.getComponent(BenchComponent.class);
            // SUB-05c (6.4): an outfield man for the keeper: the best-handling outfield man takes the gloves
            int gloves = o.slot() == 0 && sub.inputs.position() != Position.GOALKEEPER ? bestHandler(t, i) : -1;
            takeOver(t, i, benchEntity, reason, gloves);
        }
    }

    /** The referee's injury check of slice member {@code i} (original slot {@code slot}) at {@code minute}. */
    private boolean hurt(Team t, int i, int slot, int minute) {
        InjuryComponent inj = players.injury[i];
        return inj != null && InstantSubstitutes.replaceable(inj.carriedOff, inj.state == InjuryComponent.PASSENGER,
                hurtAt(t, slot, minute));
    }

    /**
     * TAC65-08/09: the referee's check of a manager's substitute order, pure: null when he allows it, else why not.
     * Shared by the engine at the dead ball ({@link #managerOrders}) and the watch screen's Substitute button
     * ({@link #checkOrder}), so the button greys out for exactly the orders the referee would refuse.
     *
     * @param benchManFree the bench place names a man who has not come on
     * @param onField      the man named is on the field (not replaced, not sent off)
     * @param used         substitutes the side has used
     * @param hurt         the man named passes the injury check ({@link InstantSubstitutes#replaceable})
     * @param keeperSlot   the man named holds the keeper's original slot
     */
    public static Refusal check(RulesProfile rules, boolean benchManFree, boolean onField, int used, boolean hurt,
            boolean keeperSlot) {
        return check(rules, benchManFree, onField, used, hurt, keeperSlot, true);
    }

    /** ERA-SUBWIN: as above; {@code windowOpen} false (the second half under way, rule INTERVAL) refuses every order. */
    public static Refusal check(RulesProfile rules, boolean benchManFree, boolean onField, int used, boolean hurt,
            boolean keeperSlot, boolean windowOpen) {
        if (!rules.substitutesAllowed()) {
            return Refusal.NO_SUBSTITUTES;
        }
        if (!windowOpen) {
            return Refusal.AFTER_INTERVAL;
        }
        if (!benchManFree) {
            return Refusal.NO_MAN;
        }
        if (!onField) {
            return Refusal.ALREADY_OFF;
        }
        if (used >= rules.maxSubstitutes()) {
            return Refusal.LIMIT;
        }
        return switch (rules.substituteReason()) {
            case GOALKEEPER_INJURY -> hurt && keeperSlot ? null : Refusal.NOT_INJURED;
            case INJURY -> hurt ? null : Refusal.NOT_INJURED;
            case ANY -> null;
            default -> Refusal.NO_SUBSTITUTES;
        };
    }

    /**
     * TAC65-09, read only (no sim change, nothing drawn): the referee's {@link #check} of an order of {@code team} to
     * send bench place {@code benchIndex} on for original slot {@code slot}, as it stands now.
     */
    public Refusal checkOrder(Team team, int slot, int benchIndex) {
        RulesProfile rules = world.params().rules;
        if (!rules.substitutesAllowed() || players == null || balls.size() == 0) {
            return check(rules, false, false, 0, false, false);
        }
        PlayStateComponent play = balls.get(0).getComponent(PlayStateComponent.class);
        Entity benchEntity = benchEntity(team, benchIndex);
        int i = member(team, slot);
        boolean onField = i >= 0 && !replaced(team, slot) && !play.sentOff(players.index[i]);
        // a man lying hurt where he fell: the engine holds the order until he is helped off, then he passes the check
        boolean hurt = onField && (hurt(team, i, slot, minute(play))
                || players.injury[i] != null && players.injury[i].liesOnField());
        return check(rules, benchEntity != null && !benchEntity.getComponent(BenchComponent.class).active, onField,
                used(team), hurt, slot == 0, rules.substituteWindowOpen(secondHalfUnderway(play)));
    }

    /** TAC65-09, read only: the bench places of {@code team} named on the sheet, in order (empty: no bench). */
    public List<Integer> benchPlaces(Team team) {
        List<Integer> out = new ArrayList<>();
        if (bench == null) {
            return out;
        }
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team) {
                out.add(b.benchIndex);
            }
        }
        out.sort(null);
        return out;
    }

    /**
     * TAC65-10, read only (nothing drawn): the bench place the AI sends on for {@code team}'s man of original slot
     * {@code slot}: the first unused bench man of his line, else the first outfield man (a keeper for the keeper); -1
     * when there is nobody or he is not on the field.
     */
    public int benchFor(Team team, int slot) {
        if (players == null || bench == null) {
            return -1;
        }
        int i = member(team, slot);
        if (i < 0) {
            return -1;
        }
        Position at = players.athlete[i] != null ? players.athlete[i].position : null;
        List<Position> positions = benchPositions(team);
        int k = slot == 0 || at == null || at == Position.GOALKEEPER
                ? InstantSubstitutes.pickIndex(positions, slot == 0, false)
                : InstantSubstitutes.pickLineIndex(positions, at.getLine());
        Entity e = k >= 0 ? unusedEntity(team, k) : null;
        return e != null ? e.getComponent(BenchComponent.class).benchIndex : -1;
    }

    /**
     * MATCH-UX-4, read only: the match reserve (1 fresh .. 0 spent) of the man now holding original slot {@code slot}
     * (a substitute once he is on), -1 when there is no such man.
     */
    public double reserveOf(Team team, int slot) {
        if (players == null) {
            return -1;
        }
        int i = member(team, slot);
        return i < 0 || players.athlete[i] == null ? -1 : players.athlete[i].reserve;
    }

    /** MATCH-UX-4, read only: the bench place of the substitute now playing in original slot {@code slot}, -1 when none. */
    public int benchOn(Team team, int slot) {
        if (bench == null) {
            return -1;
        }
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && b.active && b.slot == slot) {
                return b.benchIndex;
            }
        }
        return -1;
    }

    /** TAC65-09, read only: the original slots of {@code team}'s men on the field now (not replaced, not sent off). */
    public List<Integer> onField(Team team) {
        List<Integer> out = new ArrayList<>();
        if (players == null || balls.size() == 0) {
            return out;
        }
        PlayStateComponent play = balls.get(0).getComponent(PlayStateComponent.class);
        int n = players.refresh();
        for (int i = 0; i < n; i++) {
            BodyComponent b = players.body[i];
            if (b.team == team && b.slot >= 0 && !replaced(team, b.slot) && !play.sentOff(players.index[i])) {
                out.add(b.slot);
            }
        }
        out.sort(null);
        return out;
    }

    private void refuse(Order o, Refusal why) {
        refused.add(new Refused(o.team().ordinal(), o.slot(), o.benchIndex(), world.tickCount(), why));
    }

    /** TAC65-08: the bench entity of {@code team} at bench place {@code benchIndex}, or null. */
    private Entity benchEntity(Team team, int benchIndex) {
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && b.benchIndex == benchIndex) {
                return bench.get(i);
            }
        }
        return null;
    }

    /** TAC65-08: the slice member of {@code team}'s original slot {@code slot}, or -1. */
    private int member(Team team, int slot) {
        int n = players.refresh();
        for (int i = 0; i < n; i++) {
            if (players.body[i].team == team && players.body[i].slot == slot) {
                return i;
            }
        }
        return -1;
    }

    /** True when original slot {@code slot} of {@code team} has already been taken over by a substitute. */
    private boolean replaced(Team team, int slot) {
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && b.active && b.slot == slot) {
                return true;
            }
        }
        return false;
    }

    /** SUB-07 (6.4 ANY): the trainer's planned change, if he finds his man (instant result's {@code planned}). */
    private void tactical(Team t, InstantSubstitutes.Plan p, PlayStateComponent play) {
        int man;
        List<Position> positions = benchPositions(t);
        int pick;
        switch (p) {
            case FORWARD -> {
                man = tiredest(t, play, 101, Position.Line.BACK, Position.Line.HALF);
                pick = InstantSubstitutes.pickLineIndex(positions, Position.Line.FORWARD);
            }
            case DEFENDER -> {
                man = tiredest(t, play, 101, Position.Line.FORWARD, Position.Line.FORWARD);
                pick = InstantSubstitutes.pickBackIndex(positions);
            }
            default -> {
                man = tiredest(t, play, InstantSubstitutes.TIRED_BELOW, Position.Line.BACK, Position.Line.HALF,
                        Position.Line.FORWARD);
                pick = InstantSubstitutes.pickIndex(positions, false, false);
            }
        }
        if (man >= 0 && pick >= 0) {
            takeOver(t, man, unusedEntity(t, pick), Substitution.Reason.TACTICAL, -1);
        }
    }

    /**
     * ANY: the fit man of {@code team} (not the keeper's slot, not hurt, not sent off, not a substitute) of one of
     * {@code lines} with the lowest match reserve (as a condition 0..100) below {@code below}; slot order on a tie; -1.
     */
    private int tiredest(Team team, PlayStateComponent play, double below, Position.Line... lines) {
        int best = -1;
        double low = below;
        int bestSlot = Integer.MAX_VALUE;
        for (int i = 0; i < players.refresh(); i++) {
            BodyComponent b = players.body[i];
            AthleteComponent a = players.athlete[i];
            InjuryComponent inj = players.injury[i];
            if (b.team != team || b.slot == 0 || a == null || (inj != null && inj.state >= InjuryComponent.PASSENGER)
                    || play.sentOff(players.index[i]) || replaced(team, b.slot) || !inLines(a.position, lines)) {
                continue;
            }
            double c = 100.0 * a.reserve;
            if (c < low || (c == low && best >= 0 && b.slot < bestSlot)) {
                low = c;
                best = i;
                bestSlot = b.slot;
            }
        }
        return best;
    }

    private static boolean inLines(Position p, Position.Line... lines) {
        if (p == null) {
            return false;
        }
        for (Position.Line l : lines) {
            if (p.getLine() == l) {
                return true;
            }
        }
        return false;
    }

    /** The unused bench men of {@code team}'s positions, in bench order. */
    private List<Position> benchPositions(Team team) {
        List<Position> out = new ArrayList<>();
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && !b.active) {
                out.add(b.inputs.position());
            }
        }
        return out;
    }

    /** The {@code k}-th unused bench entity of {@code team} (bench order). */
    private Entity unusedEntity(Team team, int k) {
        int seen = 0;
        for (int i = 0; i < bench.size(); i++) {
            BenchComponent b = bench.get(i).getComponent(BenchComponent.class);
            if (b.team == team && !b.active && seen++ == k) {
                return bench.get(i);
            }
        }
        return null;
    }

    private void bringOn(Team t, int i, boolean keeperSlot, boolean keeperOnly, Substitution.Reason reason) {
        List<Position> positions = benchPositions(t);
        int pick = InstantSubstitutes.pickIndex(positions, keeperSlot, keeperOnly);
        if (pick >= 0) {
            // SUB-05c (6.4): an outfield man for the keeper: the best-handling outfield man takes the gloves
            int gloves = keeperSlot && positions.get(pick) != Position.GOALKEEPER ? bestHandler(t, i) : -1;
            takeOver(t, i, unusedEntity(t, pick), reason, gloves);
        }
    }

    /**
     * SUB-05c (6.4): the original slot of {@code team}'s best-handling fit outfield man on the field (not the keeper of
     * slice member {@code keeper}, not hurt, not sent off), by {@link InstantSubstitutes#bestHandler} on the slots in
     * order, as the instant result picks; -1 when there is none.
     */
    private int bestHandler(Team team, int keeper) {
        PlayStateComponent play = balls.get(0).getComponent(PlayStateComponent.class);
        List<Double> handling = new ArrayList<>();
        for (int i = 0; i < players.refresh(); i++) {
            BodyComponent b = players.body[i];
            if (b.team != team || i == keeper || b.slot < 0 || b.slot >= MAX_SLOTS) {
                continue;
            }
            InjuryComponent inj = players.injury[i];
            if ((inj != null && inj.state >= InjuryComponent.PASSENGER) || play.sentOff(players.index[i])) {
                continue;
            }
            while (handling.size() <= b.slot) {
                handling.add(null);
            }
            SkillComponent skill = players.skill[i];
            handling.set(b.slot, skill != null ? skill.handling : SkillComponent.AVERAGE.handling);
        }
        return InstantSubstitutes.bestHandler(handling);
    }

    /**
     * The bench man of {@code benchEntity} takes over the slot of slice member {@code i}; {@code gloves} (SUB-05c, an
     * original slot or -1) is the outfield man who keeps goal for a keeper replaced by an outfield substitute.
     */
    private void takeOver(Team t, int i, Entity benchEntity, Substitution.Reason reason, int gloves) {
        if (benchEntity == null) {
            return;
        }
        BenchComponent sub = benchEntity.getComponent(BenchComponent.class);
        BodyParams p = world.params().body;
        BodyComponent b = players.body[i];
        players.athlete[i].takeOver(AthleteComponent.from(sub.inputs, p));
        SkillComponent skill = players.skill[i];
        if (skill != SkillComponent.AVERAGE) {
            skill.takeOver(SkillComponent.from(sub.inputs, p));
        }
        players.injury[i].substituted();
        // on at the halfway line, on the touchline nearer where the departing man went off
        double side = b.y >= 0 ? 1 : -1;
        b.x = 0;
        b.y = pitch != null ? side * pitch.halfWidth() : b.y;
        b.prevX = b.x;
        b.prevY = b.y;
        b.vx = 0;
        b.vy = 0;
        b.stumbleTicks = 0;
        b.downTicks = 0;
        b.diveTicks = 0;
        b.diveRecoverTicks = 0;
        b.lungeTicks = 0;
        if (players.move[i] != null) {
            players.move[i].stop();
        }
        if (players.action[i] != null) {
            players.action[i].cancel();
        }
        sub.active = true;
        sub.slot = b.slot;
        sub.tickOn = world.tickCount();
        sub.reason = reason.ordinal();
        if (b.slot >= 0 && b.slot < MAX_SLOTS) {
            hurtMinute[t.ordinal()][b.slot] = -1; // the new man is unhurt
        }
        relayout(t, b.slot, gloves);
        pending.add(new Change(t.ordinal(), b.slot, sub.benchIndex, world.tickCount(), reason, b.x, b.y, gloves));
    }

    /** The side lays out its places again with the new man in, and the holder of the keeper slot keeps goal. */
    private void relayout(Team t, int slot, int gloves) {
        for (int k = 0; k < teams.size(); k++) {
            TeamTacticsComponent tc = teams.get(k).getComponent(TeamTacticsComponent.class);
            if (tc.team != t) {
                continue;
            }
            tc.substituted(slot, gloves);
            for (int i = 0; i < players.refresh(); i++) {
                BodyComponent b = players.body[i];
                if (b.team == t && players.athlete[i] != null && b.slot >= 0 && b.slot < tc.slotOf.length) {
                    int s = tc.slotOf[b.slot];
                    players.athlete[i].setKeeper(s != TeamTacticsComponent.NO_SLOT && tc.keeperSlot(s));
                }
            }
        }
    }
}
