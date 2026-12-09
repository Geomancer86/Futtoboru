package com.rndmodgames.futtoboru.system.generators;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.Log;

/**
 * E-01b: positions for players the data gives none (generated people, a squad player without a {@code positions}
 * entry, an old save). No dice: a squad player without a position takes the 2-3-5 slot his squad is shortest of
 * (the rule the data's {@code placeholder} positions follow, docs/DATA_MODEL.md "Positions and dribbling"); a
 * generated player gets the line his seeded attributes suit best. Same seed, same positions.
 */
public final class PositionAssigner {

    /** Players per slot in the 2-3-5: 1 goalkeeper, 2 full backs, 3 half backs, one of each forward slot. */
    private static final Map<Position, Integer> TWO_THREE_FIVE = new EnumMap<>(Position.class);
    static {
        for (Position p : Position.values()) {
            TWO_THREE_FIVE.put(p, p.isV2() ? 0 : 1); // TAC65-01: the v2 places are no slot of the 2-3-5
        }
        TWO_THREE_FIVE.put(Position.FULL_BACK, 2);
        TWO_THREE_FIVE.put(Position.HALF_BACK, 3);
    }

    private PositionAssigner() {
    }

    /**
     * Gives every player of the squad without a position, in squad order, the slot the squad is shortest of: the
     * line with the fewest players for what the 2-3-5 asks of it (1 / 2 / 3 / 5), then that line's slot with the
     * fewest; ties in {@link Position.Line} and {@link Position} order.
     *
     * @return how many players got a position
     */
    public static int fillMissing(List<Player> squad) {
        return fillMissing(squad, null);
    }

    /**
     * POS-b (D31): {@link #fillMissing(List)} against the club's shape (a 4-2-4 asks 1 / 4 / 2 / 4 of its lines and
     * its own places: two full backs, two centre-halves...); null: the 2-3-5.
     */
    public static int fillMissing(List<Player> squad, com.rndmodgames.futtoboru.data.TeamShape shape) {
        if (squad == null) {
            return 0;
        }
        Map<Position, Integer> target = targets(shape);
        Map<Position, Integer> count = counts(squad);
        int assigned = 0;
        for (Player player : squad) {
            if (player == null || player.getPosition() != null) {
                continue;
            }
            // first the line the squad is shortest of, then that line's shortest slot (count/target compared
            // cross-multiplied, whole numbers; ties to the earlier one)
            Position.Line line = null;
            for (Position.Line l : Position.Line.values()) {
                if (line == null || lineCount(count, l) * lineTarget(target, line)
                        < lineCount(count, line) * lineTarget(target, l)) {
                    line = l;
                }
            }
            Position shortest = null;
            for (Position p : Position.values()) {
                if (p.getLine() == line && target.get(p) > 0 && (shortest == null
                        || count.get(p) * target.get(shortest) < count.get(shortest) * target.get(p))) {
                    shortest = p;
                }
            }
            player.setPosition(shortest);
            count.merge(shortest, 1, Integer::sum);
            assigned++;
        }
        return assigned;
    }

    /** {@link #fillMissing(List)} for each club; logs the clubs that needed it. */
    public static int fillMissing(Iterable<Club> clubs, String why) {
        int total = 0;
        if (clubs == null) {
            return 0;
        }
        for (Club club : clubs) {
            if (club == null) {
                continue;
            }
            int n = fillMissing(club.getPlayers());
            if (n > 0) {
                Log.info(Log.DATA_GENERATION, "PositionAssigner", why + ": " + n + " players of " + club.getName()
                        + " got a 2-3-5 slot");
            }
            total += n;
        }
        return total;
    }

    /**
     * @return true when the squad has a goalkeeper, two full backs, three half backs and five forwards (the 2-3-5;
     *         game rules read the club's own shape, {@code ClubShape.canField}, POS-b)
     */
    public static boolean canFieldTwoThreeFive(List<Player> squad) {
        return com.rndmodgames.futtoboru.engine.team.ClubShape.canField(
                com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE, squad);
    }

    /**
     * The position a generated player's (seeded) attributes suit best: the line with the best average of its
     * skills (goal: shot stopping, area control, hand to hand, rushing out; back: tackling, marking, strength,
     * heading; half: passing, tackling, endurance, teamwork; forward: dribbling, kicking, speed, trick shots), ties
     * to the earlier line. A forward goes to the wing when speed is his best forward skill, inside when dribbling,
     * else centre; the side follows whether his dexterity is even. Whole-number maths, no dice.
     */
    public static Position forGenerated(Player p) {
        int goal = w(p.getShotStopping()) + w(p.getAreaControl()) + w(p.getHandToHand()) + w(p.getRushingOut());
        int back = w(p.getTackling()) + w(p.getMarking()) + w(p.getStrength()) + w(p.getHeading());
        int half = w(p.getPassing()) + w(p.getTackling()) + w(p.getEndurance()) + w(p.getTeamwork());
        int forward = w(p.getDribbling()) + w(p.getKicking()) + w(p.getSpeed()) + w(p.getTrickShots());
        int best = Math.max(Math.max(goal, back), Math.max(half, forward));
        if (goal == best) {
            return Position.GOALKEEPER;
        }
        if (back == best) {
            return Position.FULL_BACK;
        }
        if (half == best) {
            return Position.HALF_BACK;
        }
        boolean right = w(p.getDexterity()) % 2 == 0;
        int speed = w(p.getSpeed());
        int dribbling = w(p.getDribbling());
        int kicking = w(p.getKicking());
        if (kicking >= speed && kicking >= dribbling) {
            return Position.CENTRE_FORWARD;
        }
        if (speed >= dribbling) {
            return right ? Position.RIGHT_WING : Position.LEFT_WING;
        }
        return right ? Position.INSIDE_RIGHT : Position.INSIDE_LEFT;
    }

    /**
     * FIX-CB65: {@link #forGenerated(Player)} for a modern sheet (the era's gates offer a back four, see
     * {@code TacticEra.modernSheet}): a back whose heading, strength and marking beat his tackling, speed and
     * endurance is a centre-half, the others stay full backs. Before that the old places only.
     */
    public static Position forGenerated(Player p, boolean modernSheet) {
        Position base = forGenerated(p);
        return modernSheet && base == Position.FULL_BACK ? modernBack(p) : base;
    }

    /** FIX-CB65: a full back's modern place: centre-half when his central skills lead, else full-back. */
    public static Position modernBack(Player p) {
        int central = w(p.getHeading()) + w(p.getStrength()) + w(p.getMarking());
        int wide = w(p.getTackling()) + w(p.getSpeed()) + w(p.getEndurance());
        return central >= wide ? Position.CENTRE_HALF : Position.FULL_BACK;
    }

    /**
     * FIX-CB65 (placeholder, D30): on a modern sheet, a back whose position the data only fills in (source
     * {@code placeholder}, see {@code GameData.placeholderPositions}) is a centre-half when his own attributes say so
     * ({@link #modernBack}). A sourced position is never touched. At least two full backs stay in the squad; the men
     * are taken in squad order.
     *
     * @param squad    the club's men, attributes generated, positions set
     * @param unsourced the men whose position is a placeholder (by identity)
     */
    public static void modernBacks(List<Player> squad, java.util.Set<Player> unsourced) {
        int fullBacks = 0;
        for (Player p : squad) {
            fullBacks += p.getPosition() == Position.FULL_BACK ? 1 : 0;
        }
        for (Player p : squad) {
            if (fullBacks <= 2) {
                return;
            }
            if (p.getPosition() == Position.FULL_BACK && unsourced.contains(p) && modernBack(p) == Position.CENTRE_HALF) {
                p.setPosition(Position.CENTRE_HALF);
                fullBacks--;
            }
        }
    }

    private static Map<Position, Integer> counts(List<Player> squad) {
        Map<Position, Integer> count = new EnumMap<>(Position.class);
        for (Position p : Position.values()) {
            count.put(p, 0);
        }
        for (Player player : squad) {
            if (player != null && player.getPosition() != null) {
                count.merge(player.getPosition(), 1, Integer::sum);
            }
        }
        return count;
    }

    private static int lineCount(Map<Position, Integer> count, Position.Line line) {
        int n = 0;
        for (Position p : Position.values()) {
            n += p.getLine() == line ? count.get(p) : 0;
        }
        return n;
    }

    private static int lineTarget(Map<Position, Integer> target, Position.Line line) {
        int n = 0;
        for (Position p : Position.values()) {
            n += p.getLine() == line ? target.get(p) : 0;
        }
        return n;
    }

    /** POS-b: players per place of {@code shape} (null or the 2-3-5: the 1888 table) */
    private static Map<Position, Integer> targets(com.rndmodgames.futtoboru.data.TeamShape shape) {
        if (shape == null || shape == com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE) {
            return TWO_THREE_FIVE;
        }
        Map<Position, Integer> t = new EnumMap<>(Position.class);
        for (Position p : Position.values()) {
            t.put(p, 0);
        }
        for (Position p : shape.slots()) {
            t.merge(p, 1, Integer::sum);
        }
        return t;
    }

    private static int w(Float v) {
        return v == null ? 10 : Math.round(v);
    }
}
