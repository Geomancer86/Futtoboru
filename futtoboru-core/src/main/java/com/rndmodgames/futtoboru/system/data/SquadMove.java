package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.List;

/**
 * GD-PACK (VAL-03): a sourced move of a man between two clubs inside one season. He is in both squads of that season
 * (the one way a man may be in two). GD-PACK2: registration reads the date: he is registered for {@code from} until it
 * and for {@code to} from it ({@link #clubOn}).
 *
 * @param person canonical person id
 * @param from canonical club id he left
 * @param to canonical club id he joined
 * @param date the date of the move ({@code YYYY[-MM[-DD]]}) or null
 * @param source where the move is from
 */
public record SquadMove(String person, String from, String to, String date, String source) {

    /** @return the first day of the move's date (a year or month stands for its first day), or null when undated/bad */
    public LocalDate day() {
        if (date == null) {
            return null;
        }
        try {
            String[] p = date.trim().split("-");
            return LocalDate.of(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 1,
                    p.length > 2 ? Integer.parseInt(p[2]) : 1);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** @return the move has happened by {@code day} (an undated move counts as done from the start) */
    public boolean doneBy(LocalDate day) {
        LocalDate d = day();
        return d == null || !d.isAfter(day);
    }

    /**
     * @return the club the man is registered for on {@code day} given his moves of the season (the last one done
     *         wins; none done: the {@code from} of the first), or null when he has no move
     */
    public static String clubOn(List<SquadMove> moves, LocalDate day) {
        if (moves == null || moves.isEmpty()) {
            return null;
        }
        String club = moves.get(0).from();
        for (SquadMove m : moves) {
            if (m.doneBy(day)) {
                club = m.to();
            }
        }
        return club;
    }
}
