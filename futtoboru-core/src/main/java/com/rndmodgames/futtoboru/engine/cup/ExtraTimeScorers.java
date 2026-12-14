package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;

/**
 * CUP65-04: the scorers and minutes of a match's extra-time goals. Extra time is drawn on the instant rate after the
 * ninety minutes ({@link ExtraTimeScore}), so its goals have no play behind them: each is credited to a man of the
 * side's sheet by the same scorer draw the instant result uses ({@link TeamStrength#pickScorer}: by place and
 * finishing) and given a minute from 91 to 120 (15 + 15 minutes after the ninety; placeholder, D30), distinct on a
 * side, ascending. They are appended to the match's scorer and minute lists, so the report, the letter and the
 * scorers' tables add up to the score after extra time. Draws run on their own stream, so no score ever moves.
 */
public final class ExtraTimeScorers {

    public static final int FIRST_MINUTE = 91;
    public static final int LAST_MINUTE = 120;

    private ExtraTimeScorers() {
    }

    /**
     * Appends {@code homeGoals} and {@code awayGoals} extra-time goals to the match's scorer and minute lists.
     *
     * @param random the match's extra-time scorers stream ({@code fork("extra-time-scorers:" + id)})
     */
    public static void credit(Match match, Club homeClub, Club awayClub, int homeGoals, int awayGoals,
            RandomSource random) {
        append(match.getHomeScorerIds(), match.getHomeGoalMinutes(), match.getHomeSheet(), homeClub, homeGoals,
                random.fork("home"));
        append(match.getAwayScorerIds(), match.getAwayGoalMinutes(), match.getAwaySheet(), awayClub, awayGoals,
                random.fork("away"));
    }

    private static void append(List<Long> scorers, List<Integer> minutes, TeamSheet sheet, Club club, int goals,
            RandomSource random) {
        if (goals <= 0) {
            return;
        }
        List<Integer> drawn = new ArrayList<>();
        while (drawn.size() < goals && drawn.size() < LAST_MINUTE - FIRST_MINUTE + 1) {
            int minute = random.nextInt(FIRST_MINUTE, LAST_MINUTE + 1);
            if (!drawn.contains(minute)) {
                drawn.add(minute);
            }
        }
        Collections.sort(drawn);
        Map<Long, Player> squad = club != null && club.getPlayers() != null ? TeamSheets.squadById(club) : Map.of();
        for (int i = 0; i < drawn.size(); i++) {
            Player scorer = sheet != null && !squad.isEmpty() ? TeamStrength.pickScorer(sheet, squad, random) : null;
            if (scorer == null && club != null && club.getTeamSheet() != null && !squad.isEmpty()) {
                scorer = TeamStrength.pickScorer(club.getTeamSheet(), squad, random); // CUP65-13: the club's own sheet
            }
            if (scorer == null && !squad.isEmpty()) {
                scorer = anyMan(squad, random); // CUP65-13: never a goal with no man (the lists add up)
            }
            if (scorer != null && scorer.getPerson() != null) {
                scorers.add(scorer.getPerson().getId());
            }
            minutes.add(drawn.get(i));
        }
    }

    /** CUP65-13: a man of the squad by a plain draw (a world match with no sheet), null when none has a person. */
    private static Player anyMan(Map<Long, Player> squad, RandomSource random) {
        List<Long> ids = new ArrayList<>();
        for (Map.Entry<Long, Player> e : squad.entrySet()) {
            if (e.getValue() != null && e.getValue().getPerson() != null) {
                ids.add(e.getKey());
            }
        }
        if (ids.isEmpty()) {
            return null;
        }
        Collections.sort(ids);
        return squad.get(ids.get(random.nextInt(ids.size())));
    }

    /** One extra-time goal: its minute and the man credited (null: none known). */
    public record Goal(int minute, boolean home, Long scorerId) {
    }

    /**
     * The extra-time goals of a match that had {@code home90}-{@code away90} after the ninety minutes, in minute order
     * (the last goals of each side's lists); empty when it had none or the lists do not hold them.
     */
    public static List<Goal> of(Match match, int home90, int away90) {
        int[] et = ExtraTimeScore.goals(match, home90, away90);
        List<Goal> out = new ArrayList<>();
        if (et == null) {
            return out;
        }
        tail(out, true, et[0], match.getHomeScorerIds(), match.getHomeGoalMinutes());
        tail(out, false, et[1], match.getAwayScorerIds(), match.getAwayGoalMinutes());
        out.sort((a, b) -> Integer.compare(a.minute(), b.minute()));
        return out;
    }

    private static void tail(List<Goal> out, boolean home, int goals, List<Long> scorers, List<Integer> minutes) {
        for (int k = 0; k < goals; k++) {
            int i = minutes.size() - goals + k;
            int s = scorers.size() - goals + k; // a goal with no scorer on the record (an own goal) has no entry
            if (i >= 0 && minutes.get(i) != null && minutes.get(i) >= FIRST_MINUTE) {
                out.add(new Goal(minutes.get(i), home, s >= 0 ? scorers.get(s) : null));
            }
        }
    }
}
