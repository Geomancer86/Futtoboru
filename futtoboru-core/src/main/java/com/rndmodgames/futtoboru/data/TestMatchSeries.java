package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * LG-1892f: the test matches after a First Division season (kept on that {@link CompetitionEdition}, saved with it):
 * the ties, and whether their outcome has moved the clubs between the divisions ({@link #isApplied()}). Until then
 * neither division's next season is generated and neither annual meeting is held.
 */
public class TestMatchSeries implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the season's start year (1892 for the April 1893 ties) */
    private Integer year;
    private List<TestMatchTie> ties = new ArrayList<>();
    /** true once the winners and losers have changed divisions */
    private Boolean applied = Boolean.FALSE;

    public TestMatchSeries() {
    }

    public TestMatchSeries(int year) {
        this.year = year;
    }

    public Integer getYear() {
        return year;
    }

    public List<TestMatchTie> getTies() {
        if (ties == null) {
            ties = new ArrayList<>();
        }
        return ties;
    }

    public boolean isApplied() {
        return Boolean.TRUE.equals(applied);
    }

    public void setApplied(boolean applied) {
        this.applied = applied;
    }

    /** RULE-DIV: true for automatic promotion and relegation (decided ties, no matches); null in older saves. */
    private Boolean automatic;

    public boolean isAutomatic() {
        return Boolean.TRUE.equals(automatic);
    }

    public void setAutomatic(boolean automatic) {
        this.automatic = automatic ? Boolean.TRUE : null;
    }

    /** @return true when every tie has a winner */
    public boolean allDecided() {
        for (TestMatchTie t : getTies()) {
            if (!t.isDecided()) {
                return false;
            }
        }
        return true;
    }

    /** @return the tie the club plays in, or null */
    public TestMatchTie tieOf(Long clubId) {
        for (TestMatchTie t : getTies()) {
            if (t.involves(clubId)) {
                return t;
            }
        }
        return null;
    }

    /** @return true when the tie's match belongs to this series */
    public boolean hasMatch(Long matchId) {
        for (TestMatchTie t : getTies()) {
            if (matchId != null && t.getMatchIds().contains(matchId)) {
                return true;
            }
        }
        return false;
    }
}
