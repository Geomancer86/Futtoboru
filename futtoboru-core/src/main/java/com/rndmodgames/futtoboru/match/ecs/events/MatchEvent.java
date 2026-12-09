package com.rndmodgames.futtoboru.match.ecs.events;

import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * One event of a match (E-17, docs/design/MATCH_ENGINE_ECS.md §5.1), a read view built on demand from a
 * {@link MatchEventLog} (the log itself keeps primitives only). Players are named by a <i>player ref</i>: {@code
 * team.ordinal() * 16 + slot} in his team sheet ({@link #refTeam}, {@link #refSlot}), -1 for nobody.
 *
 * @param tick   simulation tick
 * @param minute match minute, 1..45 in the first half, 46..90 in the second (no added time in 1888)
 * @param side   the side the event belongs to (see {@link MatchEventType}), null for none
 * @param actor  player ref of the main actor, -1 none
 * @param other  player ref of the second actor (keeper's shooter, foul victim, man collided with), -1 none
 * @param x      where, metres from the centre spot along the length (positive = east)
 * @param y      where, metres across
 * @param data   type-specific bits ({@link MatchEventType}, the accessors below)
 */
public record MatchEvent(long tick, int minute, MatchEventType type, Team side, int actor, int other, double x,
        double y, int data) {

    // ---- data bits of appeals (OFFSIDE_APPEAL, FOUL, DISPUTED_GOAL) -------------------------------------------------

    static final int VOTE_HOME_SHIFT = 0, VOTE_AWAY_SHIFT = 2, VOTE_REF_SHIFT = 4;
    static final int REFEREE_CALLED = 1 << 6, GIVEN = 1 << 7, KIND_SHIFT = 8;
    /** DISPUTED_GOAL: the goal counted in the end. */
    public static final int GOAL_STOOD = 1 << 12;
    /** B-19 (MATCH_VOICES 5.1) appeals: the umpires' lean decided it; the crowd's part of the lean did. */
    public static final int LEAN_DECIDED = 1 << 13, CROWD_SWAYED = 1 << 14;
    /** ENG-LINESMEN (1891+) appeals: a linesman's club lean in his flag decided it. */
    public static final int FLAG_LEAN = 1 << 15;

    /** FOUL kinds beyond the LawRecord foul kinds (1 from behind, 2 keeper charge, 3 rough charge). */
    public static final int FOUL_HANDBALL = 4, FOUL_CARRYING = 5;
    /** MD-02h: CHARGE kinds. */
    public static final int CHARGE_FAIR = 1, CHARGE_FORBIDDEN = 2, BALL_WON = 3;
    /** MD-02h: PASS data bit: it found a team-mate. */
    public static final int PASS_FOUND = 1;
    /** PASS-WHY: PASS data bit: a long ball (a lofted kick to a man, or a cross), not a pass along the ground. */
    public static final int PASS_LONG = 2;
    /** EV-POST: SAVE data bit: a big save (a hard shot going in under the bar). */
    public static final int BIG_SAVE = 1 << 8;
    /** EV-POST: NEAR_MISS data bit: it went over the bar (else wide). */
    public static final int MISS_OVER = 1;
    /** EV-POST: WOODWORK data: the crossbar (FrameMember.CROSSBAR ordinal); 0 and 1 are the posts. */
    public static final int WOODWORK_BAR = 2;
    /** ECS-PEN-TAKER: PENALTY results. */
    public static final int PENALTY_SCORED = 0, PENALTY_SAVED = 1, PENALTY_MISSED = 2;
    /** Injury severities. */
    public static final int KNOCK = 1, PASSENGER = 2, CARRIED_OFF = 3;

    /** Packs the votes of an appeal (-1 no vote, 0 no, 1 yes) and, for a FOUL, its kind. */
    public static int appeal(int homeVote, int awayVote, boolean refereeCalled, int refereeVote, boolean given, int kind) {
        return ((homeVote + 1) << VOTE_HOME_SHIFT) | ((awayVote + 1) << VOTE_AWAY_SHIFT)
                | ((refereeVote + 1) << VOTE_REF_SHIFT) | (refereeCalled ? REFEREE_CALLED : 0) | (given ? GIVEN : 0)
                | (kind << KIND_SHIFT);
    }

    /** The filter level this event shows at (D19-9). */
    public MatchEventLevel level() {
        switch (type) {
            case KICK_OFF:
                return (data & 1) != 0 ? MatchEventLevel.KEY : MatchEventLevel.FULL;
            case SHOT:
            case SAVE:
            case HEAVY_BALL:
            case NEAR_MISS:
                return MatchEventLevel.EXTENDED;
            case OFFSIDE_APPEAL:
            case FOUL:
                return given() ? MatchEventLevel.EXTENDED : MatchEventLevel.FULL;
            case INJURY:
                return severity() >= PASSENGER ? MatchEventLevel.KEY : MatchEventLevel.EXTENDED;
            case PASS:
            case CHARGE:
            case CORNER:
            case FREE_KICK:
            case BALL_CONTROL:
            case PENALTY_AWARDED: // PEN-WHISTLE: the whistle's cue; the later PENALTY carries the story
                return MatchEventLevel.FULL; // MD-02h: counted for the stats, the reporter has no line for them
            default:
                return MatchEventLevel.KEY;
        }
    }

    /** Appeals: upheld (offside or foul given; a disputed goal's line decision reversed). */
    public boolean given() {
        return (data & GIVEN) != 0;
    }

    /** Appeals: the referee was asked. */
    public boolean refereeCalled() {
        return (data & REFEREE_CALLED) != 0;
    }

    /** Appeals: the home club's umpire's vote, -1 none, 0 no, 1 yes. */
    public int homeUmpireVote() {
        return ((data >> VOTE_HOME_SHIFT) & 3) - 1;
    }

    /** Appeals: the away club's umpire's vote. */
    public int awayUmpireVote() {
        return ((data >> VOTE_AWAY_SHIFT) & 3) - 1;
    }

    /** Appeals: the referee's vote, -1 when he was not asked. */
    public int refereeVote() {
        return ((data >> VOTE_REF_SHIFT) & 3) - 1;
    }

    /** FOUL: the kind (1 from behind, 2 keeper charge, 3 rough charge, {@link #FOUL_HANDBALL}, {@link #FOUL_CARRYING}). */
    public int foulKind() {
        return (data >> KIND_SHIFT) & 15;
    }

    /** B-19 appeals: the home umpire's lean (or the crowd through it) changed the decision. */
    public boolean leanDecided() {
        return (data & LEAN_DECIDED) != 0;
    }

    /** B-19 appeals: the crowd's pressure changed the decision. */
    public boolean crowdSwayed() {
        return (data & CROWD_SWAYED) != 0;
    }

    /** ENG-LINESMEN appeals: a linesman's club lean in his flag changed the referee's decision. */
    public boolean flagLean() {
        return (data & FLAG_LEAN) != 0;
    }

    /** DISPUTED_GOAL: the goal counted in the end. */
    public boolean goalStood() {
        return (data & GOAL_STOOD) != 0;
    }

    /** GOAL: an own goal (the last touch was by the other side). */
    public boolean ownGoal() {
        return type == MatchEventType.GOAL && (data & 1) != 0;
    }

    /** SHOT: a header. */
    public boolean header() {
        return type == MatchEventType.SHOT && (data & 1) != 0;
    }

    /** EV-POST: SAVE: a big save (a hard shot going in). */
    public boolean bigSave() {
        return type == MatchEventType.SAVE && (data & BIG_SAVE) != 0;
    }

    /** EV-POST: WOODWORK: it struck the crossbar (else a post). */
    public boolean hitBar() {
        return type == MatchEventType.WOODWORK && data == WOODWORK_BAR;
    }

    /** EV-POST: NEAR_MISS: over the bar (else wide of a post). */
    public boolean missOver() {
        return type == MatchEventType.NEAR_MISS && (data & MISS_OVER) != 0;
    }

    /** EV-POST: NEAR_MISS: by how many centimetres it missed. */
    public int missCm() {
        return type == MatchEventType.NEAR_MISS ? data >>> 1 : 0;
    }

    /** EV-POST: a near thing for the crowd: the woodwork, a near miss or a big save. */
    public boolean nearThing() {
        return type == MatchEventType.WOODWORK || type == MatchEventType.NEAR_MISS || bigSave();
    }

    /** PASS: it found a team-mate. */
    public boolean passFound() {
        return type == MatchEventType.PASS && (data & PASS_FOUND) != 0;
    }

    /** PASS-WHY: PASS: a long ball (lofted kick or cross); false for a pass along the ground and in an older log. */
    public boolean passLong() {
        return type == MatchEventType.PASS && (data & PASS_LONG) != 0;
    }

    /** CHARGE: {@link #CHARGE_FAIR}, {@link #CHARGE_FORBIDDEN} or {@link #BALL_WON}; 0 for other events. */
    public int chargeKind() {
        return type == MatchEventType.CHARGE ? data : 0;
    }

    /** ECS-PEN-TAKER: PENALTY: {@link #PENALTY_SCORED}, {@link #PENALTY_SAVED} or {@link #PENALTY_MISSED}; -1 otherwise. */
    public int penaltyResult() {
        return type == MatchEventType.PENALTY ? data : -1;
    }

    /** INJURY: {@link #KNOCK}, {@link #PASSENGER} or {@link #CARRIED_OFF}. */
    public int severity() {
        return type == MatchEventType.INJURY ? data : 0;
    }

    /** HALF_TIME, FULL_TIME: home goals at that time. */
    public int homeScore() {
        return data & 0xFF;
    }

    /**
     * TAC66-28, FULL_TIME only: the time-wasting the referee met (data bits 16-21: home cautions 16-17, away 18-19,
     * home wasted 20, away wasted 21). 0 for every match no side played "when ahead" with a slowed dead ball.
     */
    public static final int WASTE_SHIFT = 16;

    /** FULL_TIME: true when {@code team} slowed its dead balls with the lead (the referee added the time back). */
    public boolean wastedTime(Team team) {
        return type == MatchEventType.FULL_TIME && ((data >> (WASTE_SHIFT + 4 + team.ordinal())) & 1) != 0;
    }

    /** FULL_TIME: the time-wasting cautions the referee gave {@code team} (only where the era takes names). */
    public int wasteCautions(Team team) {
        return type == MatchEventType.FULL_TIME ? (data >> (WASTE_SHIFT + 2 * team.ordinal())) & 3 : 0;
    }

    /** HALF_TIME, FULL_TIME: away goals at that time. */
    public int awayScore() {
        return (data >> 8) & 0xFF;
    }

    /** True when this event is shown under {@code filter}. */
    public boolean shownAt(MatchEventLevel filter) {
        return filter.shows(level());
    }

    // ---- player refs -----------------------------------------------------------------------------------------------

    /** A player ref for {@code team.ordinal()} and {@code slot}; -1 when either is unknown. */
    public static int ref(int team, int slot) {
        return team < 0 || slot < 0 || slot >= 16 ? -1 : team * 16 + slot;
    }

    /** The team of a player ref, null for -1. */
    public static Team refTeam(int ref) {
        return ref < 0 ? null : Team.values()[ref / 16];
    }

    /** The slot of a player ref, -1 for -1. */
    public static int refSlot(int ref) {
        return ref < 0 ? -1 : ref % 16;
    }
}
