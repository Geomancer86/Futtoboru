package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * BUG-12: the men the committee would sign for the player's club on 1 May, waiting for his answer. They stay in the
 * free-agent pool until {@code ContractManager.answerProposal} signs the ones not struck (or, unanswered after
 * {@link #replyBy}, all of them). Saved in {@code SaveGame.proposedSignings} (optional, saveVersion 3).
 */
public class SigningProposal implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long club;
    private int season;
    private LocalDateTime replyBy;
    /** the proposed men, by player id */
    private List<Long> players = new ArrayList<>();
    /** one line per man for the screen and the letter (name, position, terms), same order as {@link #players} */
    private List<String> lines = new ArrayList<>();

    public SigningProposal() {
    }

    public Long getClub() {
        return club;
    }

    public void setClub(Long club) {
        this.club = club;
    }

    public int getSeason() {
        return season;
    }

    public void setSeason(int season) {
        this.season = season;
    }

    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    public List<Long> getPlayers() {
        if (players == null) {
            players = new ArrayList<>();
        }
        return players;
    }

    public List<String> getLines() {
        if (lines == null) {
            lines = new ArrayList<>();
        }
        return lines;
    }
}
