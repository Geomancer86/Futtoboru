package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POS-b (D31, playtest 261d58fe): the shape a club's squad is read against: the shape of its standing team sheet (the
 * player's pick, or the committee's), or, when none is picked yet, the era's usual shape for the club's country on the
 * game day ({@link TacticEra#usualShape}: tactics/options.json, D80: no literals). Squad depth, "can the club field a
 * side", the line a short squad signs for and the slot a man without a position takes all read it, every club alike.
 */
public final class ClubShape {

    private ClubShape() {
    }

    /** {@link #of(SaveGame, Club)} on the game being played. */
    public static TeamShape of(Club club) {
        return of(null, club);
    }

    /**
     * @param g    the game (its day dates the era shape; null: the game being played)
     * @param club the club
     * @return its standing sheet's shape, else the era's usual shape for its country (never null)
     */
    public static TeamShape of(SaveGame g, Club club) {
        if (club != null && club.getTeamSheet() != null && club.getTeamSheet().getShape() != null) {
            return club.getTeamSheet().getShape();
        }
        return eraShape(g, club);
    }

    /** The era's usual shape for {@code club}'s country on the day of {@code g} (null: the game being played). */
    public static TeamShape eraShape(SaveGame g, Club club) {
        SaveGame game = g != null ? g : EraRules.currentGame();
        LocalDateTime when = game != null ? game.getGameDate() : null;
        return eraShape(TacticContext.seasonOf(when), countryOf(club));
    }

    /** The era's usual shape in {@code season} in {@code country} (a country data id, null: the baseline). */
    public static TeamShape eraShape(int season, String country) {
        TeamShape s = TacticEra.usualShape(season, country);
        return s != null ? s : TeamShape.TWO_THREE_FIVE;
    }

    /** @return the men of the squad in each line, by their own position (Position.Line order) */
    public static int[] lineCounts(List<Player> squad) {
        int[] have = new int[Position.Line.values().length];
        if (squad != null) {
            for (Player p : squad) {
                if (p != null && p.getPosition() != null) {
                    have[p.getPosition().getLine().ordinal()]++;
                }
            }
        }
        return have;
    }

    /** @return true when the squad has, line by line, the men {@code shape} needs (2-3-5: 1 / 2 / 3 / 5) */
    public static boolean canField(TeamShape shape, List<Player> squad) {
        return shortLine(shape, squad) == null;
    }

    /** {@link #canField(TeamShape, List)} for the club's own shape and men. */
    public static boolean canField(SaveGame g, Club club) {
        return club != null && canField(of(g, club), club.getPlayers());
    }

    /** @return the first line (goal, backs, halves, forwards) of {@code shape} the squad cannot fill, or null */
    public static Position.Line shortLine(TeamShape shape, List<Player> squad) {
        TeamShape s = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        int[] have = lineCounts(squad);
        for (Position.Line line : Position.Line.values()) {
            if (have[line.ordinal()] < s.count(line)) {
                return line;
            }
        }
        return null;
    }

    private static String countryOf(Club club) {
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }
}
