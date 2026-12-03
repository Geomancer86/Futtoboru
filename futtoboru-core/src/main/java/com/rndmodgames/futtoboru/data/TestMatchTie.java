package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * LG-1892f: one test match tie between a First Division club near the bottom and a Second Division club near the top
 * (kept in {@link TestMatchSeries}, saved with the First Division's season). The first match and every replay are
 * listed in {@link #getMatchIds()}, oldest first; the winner takes or keeps the First Division place.
 */
public class TestMatchTie implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the First Division club and its final place (16th, 15th, 14th in 1893) */
    private Long firstClubId;
    private Integer firstPlace;
    /** the Second Division club and its final place (1st, 2nd, 3rd) */
    private Long secondClubId;
    private Integer secondPlace;
    /** the neutral ground's data id (null: no ground was free, played at the First Division club's) */
    private String venue;
    /** the tie's matches: the first, then the replays */
    private List<Long> matchIds = new ArrayList<>();
    /** the club that plays in the First Division next season; null until decided */
    private Long winnerId;
    /** true when the replays ran out and the First Division club kept its place (D30: placeholder rule) */
    private Boolean decidedByCommittee;

    public TestMatchTie() {
    }

    public TestMatchTie(Long firstClubId, int firstPlace, Long secondClubId, int secondPlace) {
        this.firstClubId = firstClubId;
        this.firstPlace = firstPlace;
        this.secondClubId = secondClubId;
        this.secondPlace = secondPlace;
    }

    public Long getFirstClubId() {
        return firstClubId;
    }

    public Integer getFirstPlace() {
        return firstPlace;
    }

    public Long getSecondClubId() {
        return secondClubId;
    }

    public Integer getSecondPlace() {
        return secondPlace;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public List<Long> getMatchIds() {
        if (matchIds == null) {
            matchIds = new ArrayList<>();
        }
        return matchIds;
    }

    /** @return the latest match of the tie (the first or the last replay), or null */
    public Long lastMatchId() {
        return getMatchIds().isEmpty() ? null : getMatchIds().get(getMatchIds().size() - 1);
    }

    /** @return the replays played or arranged so far */
    public int replays() {
        return Math.max(0, getMatchIds().size() - 1);
    }

    public Long getWinnerId() {
        return winnerId;
    }

    public void setWinnerId(Long winnerId) {
        this.winnerId = winnerId;
    }

    public boolean isDecided() {
        return winnerId != null;
    }

    /** @return the loser, or null until decided */
    public Long loserId() {
        if (winnerId == null) {
            return null;
        }
        return winnerId.equals(firstClubId) ? secondClubId : firstClubId;
    }

    /** @return true when the Second Division club won: the two clubs swap divisions */
    public boolean swaps() {
        return winnerId != null && winnerId.equals(secondClubId);
    }

    public boolean isDecidedByCommittee() {
        return Boolean.TRUE.equals(decidedByCommittee);
    }

    public void setDecidedByCommittee(Boolean decidedByCommittee) {
        this.decidedByCommittee = decidedByCommittee;
    }

    /** @return true when the club plays in this tie */
    public boolean involves(Long clubId) {
        return clubId != null && (clubId.equals(firstClubId) || clubId.equals(secondClubId));
    }
}
