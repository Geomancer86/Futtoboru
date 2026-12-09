package com.rndmodgames.futtoboru.tables.competitions;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.cup.TieState;
import com.rndmodgames.futtoboru.engine.cup.FullTimeWords;
import com.rndmodgames.futtoboru.engine.cup.TieText;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-11: what a cup page shows of each tie of one edition, read from {@link TieState} (nothing recomputed here): the
 * winner to colour and the aggregate line, both on the tie's latest match only (a first leg alone never marks a
 * winner; a second leg marks the club that went through on the aggregate or the tiebreak).
 */
final class TieRows {

    private final SaveGame save;
    private final List<Match> matches;
    private final RandomSource random;
    private final Set<Long> hasFollowUp = new HashSet<>();
    private final Map<Long, TieState> states = new HashMap<>();

    TieRows(SaveGame save, List<Match> editionMatches, RandomSource random) {
        this.save = save;
        this.matches = editionMatches;
        this.random = random;
        for (Match m : editionMatches) {
            if (CupBracketManager.isFollowUp(m) && m.getParentMatch1Id() != null) {
                hasFollowUp.add(m.getParentMatch1Id());
            }
        }
    }

    /** True when no later match of the tie (second leg, replay) follows this one. */
    boolean latest(Match m) {
        return m.getId() == null || !hasFollowUp.contains(m.getId());
    }

    private TieState state(Match m) {
        if (m.getId() == null) {
            return null;
        }
        return states.computeIfAbsent(m.getId(), id -> TieState.of(save, m, matches, random));
    }

    /**
     * The club to colour as having gone through in the row of {@code m}: the tie's winner on its latest match; null on
     * an earlier match of a two-legged tie; else the higher score of the match.
     */
    Long winner(Match m) {
        TieState s = state(m);
        if (s != null && s.twoLegged()) {
            return latest(m) && s.decided() ? s.winnerId() : null;
        }
        if (s != null && latest(m) && s.decided() && s.winnerId() != null) {
            return s.winnerId();
        }
        return CupDetailScreenTable.winnerId(m);
    }

    /** The line to show under the row of {@code m}: only on the tie's latest match, null when there is nothing to add. */
    String line(Match m) {
        if (!latest(m)) {
            return null;
        }
        TieState s = state(m);
        if (s == null || s.phase() == TieState.Phase.NOT_STARTED) {
            return null;
        }
        return FullTimeWords.tieLine(s, TieText.names(save)); // POL-27c: one wording; TieText only for open ties, single legs, shared honours, upper side stays
    }
}
