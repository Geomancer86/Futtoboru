package com.rndmodgames.futtoboru.engine.cup;

import java.util.List;

import com.rndmodgames.futtoboru.engine.cup.TieRules.Rule;
import com.rndmodgames.futtoboru.engine.cup.TieRules.Step;
import com.rndmodgames.futtoboru.engine.cup.TieRules.Venue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * C2-10 (COMPETITIONS_V2 2.3, D73): the one tie resolver. Given a tie's {@link TieRules} and the matches of the tie
 * played so far (side A is the home side of the first match), it answers "decided by X" or what comes next (the second
 * leg, extra time, a replay at a venue). It holds no state: the step reached is worked out again from the matches, so
 * a saved tie resumes exactly. AI ties and the player's go through the same call ({@link CupBracketManager}).
 * Lots and coin tosses draw from {@code replay-decider:<id of the last match>} (the legacy fork name, kept).
 */
public final class TieResolver {

    /** The name prefix of the stream a lot or a coin toss draws from (unchanged from the legacy path). */
    public static final String DECIDER_STREAM = "replay-decider:";

    private TieResolver() {
    }

    /** A match of the tie, from side A's point of view. */
    public static final class Played {
        public final long matchId;
        /** True when side A was the home side (the nominal home side on a neutral ground). */
        public final boolean aHome;
        public final int goalsA;
        public final int goalsB;
        /** True when extra time was played in this match (its goals included above). */
        public final boolean extraTime;

        /** ER66-09: the kicks each side scored in the shoot-out after this match; null when none was played. */
        public final Integer shootoutA;
        public final Integer shootoutB;

        public Played(long matchId, boolean aHome, int goalsA, int goalsB, boolean extraTime) {
            this(matchId, aHome, goalsA, goalsB, extraTime, null, null);
        }

        public Played(long matchId, boolean aHome, int goalsA, int goalsB, boolean extraTime, Integer shootoutA,
                Integer shootoutB) {
            this.matchId = matchId;
            this.aHome = aHome;
            this.goalsA = goalsA;
            this.goalsB = goalsB;
            this.extraTime = extraTime;
            this.shootoutA = shootoutA;
            this.shootoutB = shootoutB;
        }

        /** ER66-09: a played match of the tie whose side A is {@code sideA}, its shoot-out (if any) included. */
        public static Played of(com.rndmodgames.futtoboru.data.Match m, Long sideA) {
            boolean aHome = sideA != null && sideA.equals(m.getHomeClubId());
            int home = m.getHomeGoals() != null ? m.getHomeGoals() : 0;
            int away = m.getAwayGoals() != null ? m.getAwayGoals() : 0;
            Integer sh = m.getShootoutHome();
            Integer sa = m.getShootoutAway();
            boolean shot = sh != null && sa != null;
            return new Played(m.getId() != null ? m.getId() : 0L, aHome, aHome ? home : away, aHome ? away : home,
                    Boolean.TRUE.equals(m.getExtraTime()), shot ? (aHome ? sh : sa) : null,
                    shot ? (aHome ? sa : sh) : null);
        }
    }

    /** What the resolver says. */
    public enum Kind {
        /** Side {@link Decision#aWins} goes through. */
        DECIDED,
        /** Both sides share the honour (no winner). */
        SHARED,
        /** Play the second leg (home and away swapped). */
        NEXT_LEG,
        /** Play extra time in the match just played. */
        EXTRA_TIME,
        /** Play one more match at {@link Decision#venue}. */
        REPLAY,
        /**
         * ER66-09: take kicks from the penalty mark after the match just played ({@link PenaltyShootout}), record them
         * on it ({@code Match#setShootout}) and ask again: the tie is then decided by {@code PENALTIES}.
         */
        SHOOTOUT
    }

    /** The answer. */
    public static final class Decision {
        public final Kind kind;
        public final boolean aWins;
        /** The step or score that decided it (null for NORMAL time / aggregate, see {@link #how}). */
        public final String how;
        public final Venue venue;
        /** True when the replay is a play-off (PLAYOFF_NEUTRAL). */
        public final boolean playoff;

        private Decision(Kind kind, boolean aWins, String how, Venue venue, boolean playoff) {
            this.kind = kind;
            this.aWins = aWins;
            this.how = how;
            this.venue = venue;
            this.playoff = playoff;
        }

        static Decision decided(boolean aWins, String how) {
            return new Decision(Kind.DECIDED, aWins, how, null, false);
        }

        static Decision of(Kind kind) {
            return new Decision(kind, false, null, null, false);
        }

        static Decision replay(Venue venue, boolean playoff) {
            return new Decision(Kind.REPLAY, false, null, venue, playoff);
        }

        @Override
        public String toString() {
            switch (kind) {
            case DECIDED:
                return (aWins ? "A" : "B") + " by " + how;
            case REPLAY:
                return (playoff ? "PLAYOFF " : "REPLAY ") + venue;
            default:
                return kind.name();
            }
        }
    }

    /**
     * The tie's state after the matches {@code played} (in order; never empty).
     *
     * @param upperIsA for {@link Step#UPPER_STAYS}: true when side A is the upper side (null: A)
     * @param seasonYear the start year of the tie's season (for dated away goals)
     * @param random the game's root stream for lots and coins (null: side A)
     */
    public static Decision resolve(TieRules rules, List<Played> played, Boolean upperIsA, int seasonYear,
            RandomSource random) {
        if (played == null || played.isEmpty()) {
            throw new IllegalArgumentException("a tie needs a match played");
        }
        int first = rules.legs();
        if (played.size() < first) {
            return Decision.of(Kind.NEXT_LEG);
        }
        int cursor = 0;
        int replays = 0;
        // unit 0: the first match or the two legs; then one unit per replay
        int index = first;
        while (true) {
            boolean last = index >= played.size();
            Played tail = played.get(index - 1);
            int a;
            int b;
            int awayA = 0;
            int awayB = 0;
            boolean twoLegs = index == first && first == 2;
            if (twoLegs) {
                a = played.get(0).goalsA + played.get(1).goalsA;
                b = played.get(0).goalsB + played.get(1).goalsB;
                for (int i = 0; i < 2; i++) {
                    Played p = played.get(i);
                    if (p.aHome) {
                        awayB += p.goalsB;
                    } else {
                        awayA += p.goalsA;
                    }
                }
            } else {
                a = tail.goalsA;
                b = tail.goalsB;
            }
            Step stepTaken = null;
            if (a != b) {
                if (!last) {
                    throw new IllegalStateException("a decided tie has a match after it");
                }
                String how = tail.extraTime ? "EXTRA_TIME" : twoLegs ? "AGGREGATE" : index > first ? "REPLAY"
                        : "SCORE";
                return Decision.decided(a > b, how);
            }
            // level: walk the steps from the cursor
            Decision next = null;
            while (next == null) {
                if (cursor >= rules.steps().size()) {
                    next = lots(tail, random, "LOTS");
                    break;
                }
                Rule r = rules.steps().get(cursor);
                switch (r.step) {
                case EXTRA_TIME:
                    if (tail.extraTime) {
                        cursor++;
                    } else {
                        next = Decision.of(Kind.EXTRA_TIME);
                    }
                    break;
                case AWAY_GOALS:
                    cursor++;
                    if (twoLegs && seasonYear >= rules.awayGoalsFrom() && awayA != awayB) {
                        next = Decision.decided(awayA > awayB, "AWAY_GOALS");
                    }
                    break;
                case REPLAY:
                    if (!r.repeat) {
                        cursor++;
                        next = Decision.replay(r.venue, false);
                    } else if (replays < TieRules.UNLIMITED_REPLAY_CAP) {
                        next = Decision.replay(r.venue, false);
                    } else {
                        cursor++;
                    }
                    break;
                case PLAYOFF_NEUTRAL:
                    cursor++;
                    next = Decision.replay(Venue.NEUTRAL, true);
                    break;
                case COIN_TOSS:
                case LOTS:
                case PENALTIES: // C2-11: a seeded lot unless the era plays a shoot-out (ER66-09, tie.decider)
                    if (rules.shootout()) {
                        next = tail.shootoutA != null && tail.shootoutB != null
                                && !tail.shootoutA.equals(tail.shootoutB)
                                        ? Decision.decided(tail.shootoutA > tail.shootoutB, "PENALTIES")
                                        : Decision.of(Kind.SHOOTOUT);
                    } else {
                        next = lots(tail, random, r.step.name());
                    }
                    break;
                case UPPER_STAYS:
                    next = Decision.decided(upperIsA == null || upperIsA, "UPPER_STAYS");
                    break;
                case SHARED:
                    next = Decision.of(Kind.SHARED);
                    break;
                default:
                    cursor++;
                }
                stepTaken = r.step;
            }
            if (last) {
                return next;
            }
            if (next.kind != Kind.REPLAY) {
                throw new IllegalStateException("a tie went on after " + next + " (" + stepTaken + ")");
            }
            replays++;
            index++;
        }
    }

    /** A lot or a coin: the home side of the last match wins on true (the legacy draw, one boolean). */
    private static Decision lots(Played tail, RandomSource random, String how) {
        boolean homeWins = random == null || random.fork(DECIDER_STREAM + tail.matchId).nextBoolean();
        return Decision.decided(homeWins == tail.aHome, how);
    }
}
