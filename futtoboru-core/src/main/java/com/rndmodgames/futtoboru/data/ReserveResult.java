package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * RES-01: one match of a club's second eleven, kept on the club ({@link Club#getReserveResults()}, the last few only):
 * the day, the other club (its second eleven), whether at home, the score from this club's side and who played.
 * Plain state, optional in saves.
 */
public class ReserveResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDateTime date;
    private Long opponentId;
    private boolean home;
    private int goalsFor;
    private int goalsAgainst;
    private List<Long> playerIds = new ArrayList<>();
    /** RES-01b: a local side's name when the opponent was not a League club (then {@link #opponentId} is null) */
    private String opponentName;

    public ReserveResult() {
    }

    public ReserveResult(LocalDateTime date, Long opponentId, boolean home, int goalsFor, int goalsAgainst,
            List<Long> playerIds) {
        this.date = date;
        this.opponentId = opponentId;
        this.home = home;
        this.goalsFor = goalsFor;
        this.goalsAgainst = goalsAgainst;
        this.playerIds = playerIds != null ? new ArrayList<>(playerIds) : new ArrayList<>();
    }

    public LocalDateTime getDate() {
        return date;
    }

    public Long getOpponentId() {
        return opponentId;
    }

    public boolean isHome() {
        return home;
    }

    public int getGoalsFor() {
        return goalsFor;
    }

    public int getGoalsAgainst() {
        return goalsAgainst;
    }

    public List<Long> getPlayerIds() {
        return playerIds;
    }

    /** RES-02: each man's mark in tenths, in the order of {@link #playerIds}; null in older saves */
    private List<Integer> marks;

    public List<Integer> getMarks() {
        return marks;
    }

    public void setMarks(List<Integer> marks) {
        this.marks = marks != null ? new ArrayList<>(marks) : null;
    }

    /** RES-02: the man's mark in tenths in this match, or null (he did not play, or no marks kept) */
    public Integer markOf(Long playerId) {
        if (marks == null || playerId == null) {
            return null;
        }
        int i = playerIds.indexOf(playerId);
        return i >= 0 && i < marks.size() ? marks.get(i) : null;
    }

    /** XI2-FR: true when this was a friendly the secretary (or an AI club's secretary) arranged; absent in older saves */
    private boolean friendly;

    public boolean isFriendly() {
        return friendly;
    }

    public void setFriendly(boolean friendly) {
        this.friendly = friendly;
    }

    public String getOpponentName() {
        return opponentName;
    }

    public void setOpponentName(String opponentName) {
        this.opponentName = opponentName;
    }
}
