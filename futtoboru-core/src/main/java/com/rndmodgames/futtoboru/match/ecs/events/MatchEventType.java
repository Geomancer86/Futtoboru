package com.rndmodgames.futtoboru.match.ecs.events;

/**
 * Kinds of {@link MatchEvent} (docs/design/MATCH_ENGINE_ECS.md §5.1, D19-9). The codes are saved (compact event log
 * on the match): never renumber one, only append.
 */
public enum MatchEventType {
    /** The ball played from the centre: side = the side kicking off; data bit 0 = it opened a half. */
    KICK_OFF(1),
    /** A kick (or header) at the goal mouth: actor = the shooter; data bit 0 = a header, bits 1.. = ball speed dm/s. */
    SHOT(2),
    /**
     * The keeper stopped a shot: actor = the keeper, other = the shooter; data bits 0..7 = the ActionRecord outcome,
     * bit 8 = a big save ({@link MatchEvent#BIG_SAVE}: a hard shot that was going in).
     */
    SAVE(3),
    /**
     * A goal given: side = the side it counts for, actor = the last man to play the ball (an own goal when he is of
     * the other side); data bit 0 = own goal, bit 1 = it stood after a dispute.
     */
    GOAL(4),
    /** A goal (or no goal) disputed on the line (no nets): side = the side appealing; votes in data. */
    DISPUTED_GOAL(5),
    /** An offside appeal: side = the side appealing, actor = the man said to be offside; votes in data. */
    OFFSIDE_APPEAL(6),
    /**
     * A foul appeal (charge from behind, keeper charge, rough charge, handball, carrying): side = the offender's side,
     * actor = the offender, other = the man wronged; votes and the foul kind in data.
     */
    FOUL(7),
    /**
     * A man hurt: side = his side, actor = him, other = the man he collided with; data = severity (1 knock, 2
     * passenger, 3 carried off).
     */
    INJURY(8),
    /** The lace cut a header (he takes a knock): actor = the header. */
    LACE_CUT(9),
    /** The wet leather grew heavy: data = the ball's mass in grams. */
    HEAVY_BALL(10),
    /** Half-time: data = home goals | away goals &lt;&lt; 8. */
    HALF_TIME(11),
    /** Full time: data = home goals | away goals &lt;&lt; 8. */
    FULL_TIME(12),
    /** A man sent off by the referee: side = his side, actor = him. */
    SENDING_OFF(13),
    /** E-23: the toss before the first tick: side = the winner, data = the PitchEnd ordinal he chose to defend. */
    TOSS(14),
    /**
     * MD-02h: a pass settled (a kick with the PASS or CROSS intent): side = the passer's side, actor = the passer,
     * other = the next man to play the ball (-1 when play stopped first); x, y = where it was kicked; data bit 0 = found
     * a team-mate. Logged when settled, so its tick is the next touch's or the stoppage's.
     */
    PASS(15),
    /**
     * MD-02h: a charge: side = the charger's side, actor = the charger, other = the man charged; data =
     * {@link MatchEvent#CHARGE_FAIR}, {@link MatchEvent#CHARGE_FORBIDDEN} (from behind or at a protected keeper) or
     * {@link MatchEvent#BALL_WON} (the ball taken off a dribbler: actor = the winner, other = the dribbler).
     */
    CHARGE(16),
    /** MD-02h: a corner awarded: side = the side taking it; x, y = the corner. */
    CORNER(17),
    /** MD-02h: a free kick awarded (foul, handball, carrying, offside): side = the side taking it; data = LawRecord type. */
    FREE_KICK(18),
    /** MD-02h: at the break and at full time, one per side: side, data = ticks that side was last on the ball so far. */
    BALL_CONTROL(19),
    /**
     * EV-POST: the ball struck a post or the bar from the field while in play: side = the side attacking that goal,
     * actor = its man who last played the ball (-1 when a defender touched it last), other = the defender who turned
     * it onto the woodwork (-1 none); x, y = where it touched; data = the {@code FrameMember} ordinal (0 south post,
     * 1 north post, 2 crossbar). Once per flight: the next touch or stoppage arms it again.
     */
    WOODWORK(20),
    /**
     * EV-POST: a shot that went over the goal line close to the frame, nobody touching it after the kick: side = the
     * shooting side, actor = the shooter; x, y = where it crossed; data bit 0 = over the bar (else wide), bits 1.. =
     * by how many centimetres it missed.
     */
    NEAR_MISS(21),
    /**
     * ECS-PEN-TAKER: a penalty kick (from 1891) settled: side = the side that took it, actor = the taker, other = the
     * keeper who saved it (-1 otherwise); x, y = the spot; data = {@link MatchEvent#PENALTY_SCORED},
     * {@link MatchEvent#PENALTY_SAVED} or {@link MatchEvent#PENALTY_MISSED}. Logged when settled: a scored kick just
     * before its GOAL, a saved one just before its SAVE.
     */
    PENALTY(22),
    /**
     * SUB-05b: a substitute came on at a dead ball (from 1965 in England): side = his side, actor = the slot he took
     * over (the departing man's ref), other = (SUB-05d) the outfield man who went in goal for a keeper replaced by an
     * outfield substitute, else -1; x, y = where he came on; data = bench place | {@code Substitution.Reason}
     * ordinal &lt;&lt; 8. The voice beat is {@code SubstitutionSystem.voiceKey(event)}.
     */
    SUBSTITUTION(23),
    /**
     * TAC65-08: a manager's substitute order (a logged {@code MatchCommand.Kind.SUBSTITUTE}) the referee would not
     * allow: side = the side, actor = the man he meant to take off (his ref), other = -1; data = bench place |
     * {@code SubstitutionSystem.Refusal} ordinal &lt;&lt; 8. Its report line is {@code Refusal.key()}.
     */
    SUB_REFUSED(24),
    /**
     * PEN-WHISTLE: a penalty kick awarded (from 1891, {@code RulesProfile#penalties}), on the tick the referee gives
     * it: side = the side that will take it, actor = the offender, other = the man wronged (-1 for a handball); x, y =
     * where the offence was; data = the LawRecord type (FOUL, HANDBALL or CARRYING). The kick's result is the later
     * {@link #PENALTY}; this one is for the referee's whistle and has no reporter's line.
     */
    PENALTY_AWARDED(25);

    private static final MatchEventType[] BY_CODE = new MatchEventType[32];
    static {
        for (MatchEventType t : values()) {
            BY_CODE[t.code] = t;
        }
    }

    private final int code;

    MatchEventType(int code) {
        this.code = code;
    }

    /** The saved code. */
    public int code() {
        return code;
    }

    /** @return the type of a saved code, null when unknown (a newer save) */
    public static MatchEventType ofCode(int code) {
        return code > 0 && code < BY_CODE.length ? BY_CODE[code] : null;
    }
}
