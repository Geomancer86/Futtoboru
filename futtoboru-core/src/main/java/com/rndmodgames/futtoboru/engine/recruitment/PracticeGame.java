package com.rndmodgames.futtoboru.engine.recruitment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneResult;

/**
 * TS-01 (RECRUITMENT_AND_TRIALS.md §5.4b): the practice game of a trial day, small sides of our own men and the
 * trialist, resolved cheaply and without the ECS: a dozen passages of play, each a few seeded draws weighted by the
 * man's attributes against those of our men (reading the play, finding a man, the shot or the tackle). The same
 * stream gives the same game. The game shows how he reads play and what he does with the ball in company; the drills
 * show his pace and touch ({@link TrialDays#focusOf}). All numbers are placeholders (D30).
 */
final class PracticeGame {

    /** passages of play in the game */
    static final int PASSAGES = 12;
    /** minutes of him the observers see (placeholder, D30) */
    static final float MINUTES = 30f;
    /** our men beside him: five outfield men, sides split by the game */
    static final int OUR_MEN = 5;

    /** What the game gave: counts the trainer reports on. */
    record Result(int involved, int reads, int passes, int passesOk, int shots, int goals, int duels, int duelsWon,
            int ourGoals, int theirGoals) {
    }

    private PracticeGame() {
    }

    /** Our first {@link #OUR_MEN} outfield men by id (the keeper stays out of small sides). */
    static List<Player> ourMen(Club club, Player man) {
        List<Player> squad = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null && !p.getId().equals(man.getId())
                    && p.getPosition() != Position.GOALKEEPER) {
                squad.add(p);
            }
        }
        squad.sort(Comparator.comparing(Player::getId));
        return squad.size() > OUR_MEN ? new ArrayList<>(squad.subList(0, OUR_MEN)) : squad;
    }

    /** FU-PRACTICEWATCH: the trialist's place in a watched game: side B (away), slot 0 (he stands first on his side). */
    static final int WATCHED_REF = MatchEvent.ref(1, 0);

    /**
     * FU-PRACTICEWATCH: what a watched game (the {@code PRACTICE_GAME} scene) gave, counted the way {@link #play} counts
     * the cheap one so both reports compare: he was in the play on each pass, shot or charge of his, read it when he
     * won the ball or met a pass meant for the other side, passed (found a man or not), shot and scored, and went in
     * for the ball (a charge by or on him, won when he charged fairly or took the ball). His side is side B.
     * Pure on the events.
     */
    static Result read(SceneResult scene) {
        int ref = WATCHED_REF;
        int involved = 0;
        int reads = 0;
        int passes = 0;
        int passesOk = 0;
        int shots = 0;
        int goals = 0;
        int duels = 0;
        int duelsWon = 0;
        int ourGoals = 0;
        int theirGoals = 0;
        for (MatchEvent e : scene.events()) {
            boolean mine = e.actor() == ref;
            switch (e.type()) {
                case PASS -> {
                    if (mine) {
                        involved++;
                        passes++;
                        passesOk += (e.data() & MatchEvent.PASS_FOUND) != 0 ? 1 : 0;
                    } else if (e.other() == ref && e.side() == Team.HOME) {
                        reads++; // a pass of the other side that came to him
                    }
                }
                case SHOT -> {
                    if (mine) {
                        involved++;
                        shots++;
                    }
                }
                case GOAL -> {
                    boolean ours = e.side() == Team.AWAY;
                    if (ours) {
                        ourGoals++;
                    } else {
                        theirGoals++;
                    }
                    if (mine && ours && !e.ownGoal()) {
                        goals++;
                    }
                }
                case CHARGE -> {
                    if (mine || e.other() == ref) {
                        involved++;
                        duels++;
                        duelsWon += mine && e.data() != MatchEvent.CHARGE_FORBIDDEN ? 1 : 0;
                        reads += mine && e.data() == MatchEvent.BALL_WON ? 1 : 0;
                    }
                }
                default -> {
                }
            }
        }
        return new Result(involved, Math.min(reads, involved), passes, passesOk, shots, goals, duels, duelsWon,
                ourGoals, theirGoals);
    }

    static boolean attacker(Player man) {
        return man.getPosition() != null && man.getPosition().getLine() == Position.Line.FORWARD;
    }

    static Result play(Player man, List<Player> ours, RandomSource rng) {
        double read = mean(man, "perception", "footballIq", "positioning");
        double touch = mean(man, "passing", "teamwork");
        double finish = mean(man, "long_shots", "dribbling");
        double tackle = mean(man, "tackling", "marking");
        double ourRead = mean(ours, "perception", "footballIq", "positioning");
        double ourFinish = mean(ours, "long_shots", "dribbling");
        double ourTackle = mean(ours, "tackling", "marking");
        boolean attacker = attacker(man);
        int involved = 0;
        int reads = 0;
        int passes = 0;
        int passesOk = 0;
        int shots = 0;
        int goals = 0;
        int duels = 0;
        int duelsWon = 0;
        int ourGoals = 0;
        int theirGoals = 0;
        for (int i = 0; i < PASSAGES; i++) {
            boolean ourSide = rng.nextBoolean();
            // the passage may end in a goal for one side or the other, a little by the side's finishing
            double chance = 0.12 + 0.2 * (ourSide ? finish : ourFinish) / 23.0;
            if (rng.nextDouble() < chance) {
                if (ourSide) {
                    ourGoals++;
                } else {
                    theirGoals++;
                }
            }
            if (rng.nextDouble() >= 0.6) {
                continue; // he was not in this passage
            }
            involved++;
            if (rng.nextDouble() < clamp(0.5 + (read - ourRead) / 30.0)) {
                reads++;
            }
            if (attacker || i % 2 == 0) {
                passes++;
                if (rng.nextDouble() < clamp(0.45 + touch / 40.0)) {
                    passesOk++;
                }
            }
            if (attacker) {
                if (rng.nextDouble() < 0.4) {
                    shots++;
                    if (rng.nextDouble() < clamp(0.1 + 0.35 * finish / 23.0)) {
                        goals++;
                        ourGoals++;
                    }
                }
            } else {
                duels++;
                if (rng.nextDouble() < clamp(0.5 + (tackle - ourTackle) / 30.0)) {
                    duelsWon++;
                }
            }
        }
        return new Result(involved, reads, passes, passesOk, shots, goals, duels, duelsWon, ourGoals, theirGoals);
    }

    private static double clamp(double p) {
        return Math.max(0.05, Math.min(0.95, p));
    }

    private static double mean(List<Player> men, String... ids) {
        if (men.isEmpty()) {
            return 10.0;
        }
        double sum = 0;
        for (Player p : men) {
            sum += mean(p, ids);
        }
        return sum / men.size();
    }

    private static double mean(Player p, String... ids) {
        double sum = 0;
        for (String id : ids) {
            Float v = null;
            for (Perception.Attr a : Perception.ATTRIBUTES) {
                if (a.id().equals(id)) {
                    v = a.of(p);
                }
            }
            sum += v != null ? v : 10f;
        }
        return sum / ids.length;
    }
}
