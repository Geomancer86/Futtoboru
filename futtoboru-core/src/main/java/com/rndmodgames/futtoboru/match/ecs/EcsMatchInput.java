package com.rndmodgames.futtoboru.match.ecs;

import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Input of {@link EcsMatchEngine#play}. Stand-in for the V2 {@code MatchInput} (docs/design/MATCH_ENGINE_V2.md §3,
 * E-02a, not written yet); rules profile and kit join it at E-16/E-17.
 *
 * @param matchKey       stable id of the match (the caller forks {@code "match:" + matchKey})
 * @param pitch          ground and weather
 * @param ballCarryShare water left in the ball from an earlier wet match, share of dry mass (BKP §1.3: 0..0.31)
 * @param halfMinutes    length of a half (45 in 1888-89)
 * @param home           home side: team sheet (shape + eleven) and style
 * @param away           away side
 * @param neutral        played at a neutral ground (cup semi-final or final): no home advantage (E-20)
 * @param attendance     spectators expected (E-18: the crowd's density); 0 or less: {@link CrowdSystem#DEFAULT_ATTENDANCE}
 * @param wind           ECS-WIND: the wind of the day ({@link Wind#CALM}: the ball flies as before it existed)
 * @param toss           ECS-WIND: the toss the game drew (MATCH-04, {@code MatchToss}); null: the engine tosses its own
 *                       coin (E-23)
 * @param abandonAtMinute E-05 (S10): the match is stopped at this minute (the referee abandons it), 0 = played out
 * @param slopeGrade     PITCH-01b: the ground's fall along the pitch, metres per metre, positive when it falls toward
 *                       the EAST goal (+x), negative toward the WEST; 0: level. Fixed to the ground, so the side
 *                       attacking downhill changes at half time with the ends.
 * @param sight          ENG-SIGHT-a: fog visibility and the unlit patches of an exhibition night ({@link Sight#CLEAR}:
 *                       nothing limits sight; null is read as clear). Zero effect until ENG-SIGHT-b.
 * @param abandonWhy     ENG-FOGSTOP: why the referee stops it at {@code abandonAtMinute} ("darkness", "fog"); null for
 *                       a lamp failure or no stop. For the viewer's caption only: no system reads it, not hashed
 */
public record EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
        Side away, boolean neutral, int attendance, Wind wind, Toss toss, int abandonAtMinute, double slopeGrade,
        Sight sight, String abandonWhy) {

    /**
     * ECS-WIND: the wind over the ground, constant through the match. Down the ground it blows along the pitch toward
     * one goal (which one the toss decides, {@link Toss}); across it, toward one touchline.
     *
     * @param speedMs metres per second, 0 for a still day
     * @param across  it blows across the ground (no end has it at its back)
     */
    public record Wind(double speedMs, boolean across) {

        /** A still day. */
        public static final Wind CALM = new Wind(0.0, false);

        public Wind {
            if (!(speedMs >= 0 && speedMs < 60)) {
                throw new IllegalArgumentException("wind " + speedMs);
            }
        }

        /** True on a still day. */
        public boolean calm() {
            return speedMs == 0;
        }
    }

    /**
     * ECS-WIND: the toss the game drew before kick-off: the winner, and whether he took the wind at his back first,
     * faced it first, or chose his end for something else (sun, slope: the engine draws which end).
     */
    public record Toss(Team winner, Choice choice) {

        /** What the winner chose. */
        public enum Choice {
            /** the wind at his men's backs in the first half */
            WIND_FIRST,
            /** against the wind first, to have it after the interval */
            WIND_LATER,
            /** an end for some other reason: the engine draws which */
            OTHER,
            /**
             * TAC-03: he took the kick-off instead ("the winner picks kick-off or ends"): the loser chooses ends and
             * takes the wind at his back first; the winner's side kicks off
             */
            KICK_OFF
        }

        public Toss {
            if (winner == null || choice == null) {
                throw new IllegalArgumentException(winner + " " + choice);
            }
        }
    }

    /**
     * One side: its eleven in their shape and its style (E-15).
     *
     * @param penaltyOrder ECS-PEN-TAKER: the sheet slots (0..10) in the order they take a penalty kick (the sheet's
     *                     penalty man first, then the fallback by the game's rule); the first man of it still on the
     *                     field takes the kick. Empty: the nearest outfielder takes it, as before the order existed.
     * @param book         TAC-05: the captain's book ({@code CaptainBook.NONE}: his own B-17 reading, as before)
     * @param understanding TAC-08: the side's familiarity and cohesion ({@code TeamUnderstanding.NEUTRAL}: as before)
     * @param murk         ORD-FOG: the secretary's order for a murky day ({@code MurkOrder.CAPTAIN}: as before)
     * @param takers       TAC66-12: the named corner, free-kick and long-throw men and man-marker ({@code NONE}: as
     *                     before)
     * @param steps        TAC66-14: the catalogue steps the side may be ordered in play ({@code StepOrders.NONE}: none)
     */
    public record Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder,
            java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics,
            com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook book,
            com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding,
            com.rndmodgames.futtoboru.data.MurkOrder murk,
            com.rndmodgames.futtoboru.match.ecs.ai.NamedTakers takers,
            com.rndmodgames.futtoboru.match.ecs.ai.StepOrders steps) {

        /** ORD-FOG: a side naming nobody for the dead balls (TAC66-12) and with no step orders (TAC66-14). */
        public Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder,
                java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics,
                com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook book,
                com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding,
                com.rndmodgames.futtoboru.data.MurkOrder murk) {
            this(sheet, style, penaltyOrder, tactics, book, understanding, murk, null, null);
        }

        /** TAC66-12: a side with its named dead-ball men and no step orders (TAC66-14). */
        public Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder,
                java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics,
                com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook book,
                com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding,
                com.rndmodgames.futtoboru.data.MurkOrder murk,
                com.rndmodgames.futtoboru.match.ecs.ai.NamedTakers takers) {
            this(sheet, style, penaltyOrder, tactics, book, understanding, murk, takers, null);
        }

        public Side {
            if (sheet == null || style == null) {
                throw new IllegalArgumentException("sheet and style are required");
            }
            tactics = tactics == null ? java.util.List.of() : java.util.List.copyOf(tactics);
            book = book == null ? com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook.NONE : book;
            understanding = understanding != null ? understanding
                    : com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding.NEUTRAL;
            penaltyOrder = penaltyOrder == null ? java.util.List.of() : java.util.List.copyOf(penaltyOrder);
            for (int s : penaltyOrder) {
                if (s < 0 || s > 10) {
                    throw new IllegalArgumentException("penalty slot " + s);
                }
            }
            murk = com.rndmodgames.futtoboru.data.MurkOrder.orCaptain(murk);
            takers = takers == null ? com.rndmodgames.futtoboru.match.ecs.ai.NamedTakers.NONE : takers;
            steps = steps != null ? steps : com.rndmodgames.futtoboru.match.ecs.ai.StepOrders.NONE;
        }

        /** TAC66-14: the same side with the steps it may be ordered in play. */
        public Side withSteps(com.rndmodgames.futtoboru.match.ecs.ai.StepOrders orders) {
            return new Side(sheet, style, penaltyOrder, tactics, book, understanding, murk, takers, orders);
        }

        /** TAC-08: a side with its understanding, the murk left to the captain (ORD-FOG). */
        public Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder,
                java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics,
                com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook book,
                com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding understanding) {
            this(sheet, style, penaltyOrder, tactics, book, understanding, null);
        }

        /** TAC-05: a side with its tactics and book, without understanding readings (TAC-08: neutral). */
        public Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder,
                java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics,
                com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook book) {
            this(sheet, style, penaltyOrder, tactics, book, null);
        }

        /** TAC-03: a side with its tactics and no captain's book. */
        public Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder,
                java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics) {
            this(sheet, style, penaltyOrder, tactics, null, null);
        }

        /** The default tactic (TAC-03: every knob neutral). */
        public Side(TeamSheet sheet, TeamStyle style, java.util.List<Integer> penaltyOrder) {
            this(sheet, style, penaltyOrder, null);
        }

        /**
         * TAC-03: the same side playing {@code tactics} (by {@code TeamInstruction} ordinal: entry 0 the picked
         * tactic, entry k with order k in force; a shorter list repeats entry 0).
         */
        public Side withTactics(java.util.List<com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs> tactics) {
            return new Side(sheet, style, penaltyOrder, tactics, book, understanding, murk, takers, steps);
        }

        /** TAC-05: the same side with its captain's book. */
        public Side withBook(com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook book) {
            return new Side(sheet, style, penaltyOrder, tactics, book, understanding, murk, takers, steps);
        }

        /** TAC-08: the same side with its understanding (familiarity and cohesion readings; null: neutral). */
        public Side withUnderstanding(com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding u) {
            return new Side(sheet, style, penaltyOrder, tactics, book, u, murk, takers, steps);
        }

        /** TAC66-12: the same side with its named dead-ball men (null: nobody named). */
        public Side withTakers(com.rndmodgames.futtoboru.match.ecs.ai.NamedTakers t) {
            return new Side(sheet, style, penaltyOrder, tactics, book, understanding, murk, t, steps);
        }

        /** ORD-FOG: the same side under the secretary's order for a murky day (null: left to the captain). */
        public Side withMurk(com.rndmodgames.futtoboru.data.MurkOrder order) {
            return new Side(sheet, style, penaltyOrder, tactics, book, understanding, order, takers, steps);
        }

        /** A side with no penalty order (the nearest outfielder takes a penalty kick). */
        public Side(TeamSheet sheet, TeamStyle style) {
            this(sheet, style, java.util.List.of());
        }

        /** Eleven average players in 2-3-5 playing the dribbling game: the stub until E-17 brings real squads. */
        public static Side stub() {
            return new Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING);
        }
    }

    public EcsMatchInput {
        if (matchKey == null || pitch == null || home == null || away == null) {
            throw new IllegalArgumentException("matchKey, pitch and both sides are required");
        }
        if (!(ballCarryShare >= 0 && ballCarryShare <= 1) || halfMinutes < 0) {
            throw new IllegalArgumentException("carry " + ballCarryShare + ", half " + halfMinutes);
        }
        if (wind == null) {
            wind = Wind.CALM;
        }
        if (abandonAtMinute < 0) {
            throw new IllegalArgumentException("abandon " + abandonAtMinute);
        }
        if (!(Math.abs(slopeGrade) <= MAX_SLOPE_GRADE)) {
            throw new IllegalArgumentException("slope " + slopeGrade);
        }
        if (sight == null) {
            sight = Sight.CLEAR;
        }
    }

    /** With nothing limiting sight ({@link Sight#CLEAR}). */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
            Side away, boolean neutral, int attendance, Wind wind, Toss toss, int abandonAtMinute, double slopeGrade) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind, toss, abandonAtMinute,
                slopeGrade, Sight.CLEAR, null);
    }

    /** ENG-SIGHT-a: the same match with this sight (null: clear). */
    public EcsMatchInput withSight(Sight s) {
        return new EcsMatchInput(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind,
                toss, abandonAtMinute, slopeGrade, s, abandonWhy);
    }

    /** PITCH-01b: the steepest fall a ground may have (5 m over the shortest Laws pitch of 100 yd, rounded up). */
    public static final double MAX_SLOPE_GRADE = 0.06;

    /** On a level ground. */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
            Side away, boolean neutral, int attendance, Wind wind, Toss toss, int abandonAtMinute) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind, toss, abandonAtMinute,
                0.0);
    }

    /** PITCH-01b: the same match on a ground that falls {@code grade} m per m toward the EAST goal (negative: WEST). */
    public EcsMatchInput withSlope(double grade) {
        return new EcsMatchInput(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind,
                toss, abandonAtMinute, grade, sight, abandonWhy);
    }

    /** Played out (no abandonment). */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
            Side away, boolean neutral, int attendance, Wind wind, Toss toss) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind, toss, 0);
    }

    /** E-05 (S10): the same match stopped at {@code minute} (0 = played out). */
    public EcsMatchInput withAbandon(int minute) {
        return new EcsMatchInput(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind,
                toss, minute, slopeGrade, sight, abandonWhy);
    }

    /** ENG-FOGSTOP: the same match with the why of its referee's stop (null: none, or a lamp failure). */
    public EcsMatchInput withAbandonWhy(String why) {
        return new EcsMatchInput(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, wind,
                toss, abandonAtMinute, slopeGrade, sight, why);
    }

    /** On a still day, the engine tossing its own coin (E-23). */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
            Side away, boolean neutral, int attendance) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, Wind.CALM, null);
    }

    /** ECS-WIND: the same match with this wind and toss. */
    public EcsMatchInput withWind(Wind w, Toss t) {
        return new EcsMatchInput(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, attendance, w, t,
                abandonAtMinute, slopeGrade, sight, abandonWhy);
    }

    /** With the default attendance. */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
            Side away, boolean neutral) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, home, away, neutral, 0);
    }

    /** On the home side's ground. */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes, Side home,
            Side away) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, home, away, false);
    }

    /** Two stub sides ({@link Side#stub()}). */
    public EcsMatchInput(String matchKey, PitchConditions pitch, double ballCarryShare, int halfMinutes) {
        this(matchKey, pitch, ballCarryShare, halfMinutes, Side.stub(), Side.stub());
    }

    /** A 1888-89 match between two stub sides: two halves of 45 minutes, dry ball at kick-off. */
    public EcsMatchInput(String matchKey, PitchConditions pitch) {
        this(matchKey, pitch, 0.0, 45);
    }
}
