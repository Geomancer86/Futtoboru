package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ALL-01b: a league being founded during the game (the Football Alliance, May 1889): the invitations, the answers,
 * the founding meeting and its outcome. Optional in saves (null in an older save: nothing has been tried yet).
 */
public class LeagueFounding implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "open";
    public static final String FOUNDED = "founded";
    public static final String LAPSED = "lapsed";

    public static final String JOIN = "join";
    public static final String DECLINE = "decline";

    /** the league's competition data id */
    private String dataId;
    /** the year of this attempt (a lapsed founding is tried again the next close season) */
    private int year;
    private String state;
    private LocalDateTime opened;
    private LocalDateTime meeting;
    /** clubs invited, voted-out League clubs first */
    private List<Long> invitedIds = new ArrayList<>();
    private List<Long> acceptedIds = new ArrayList<>();
    private List<Long> declinedIds = new ArrayList<>();
    /** the clubs that stood for the empty chairs, and those the ballot elected */
    private List<Long> candidateIds = new ArrayList<>();
    private List<Long> electedIds = new ArrayList<>();
    /** the player's club when it was asked (invited, or offered to stand for a chair); null otherwise */
    private Long playerClubId;
    private boolean playerInvited;
    /** {@link #JOIN}, {@link #DECLINE}, or null (no answer yet; the committee accepts at the meeting) */
    private String playerAnswer;
    /** the letter that asks the player (needs a reply) */
    private Long letterId;

    public boolean isOpen() {
        return OPEN.equals(state);
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public LocalDateTime getOpened() {
        return opened;
    }

    public void setOpened(LocalDateTime opened) {
        this.opened = opened;
    }

    public LocalDateTime getMeeting() {
        return meeting;
    }

    public void setMeeting(LocalDateTime meeting) {
        this.meeting = meeting;
    }

    public List<Long> getInvitedIds() {
        if (invitedIds == null) {
            invitedIds = new ArrayList<>();
        }
        return invitedIds;
    }

    public List<Long> getAcceptedIds() {
        if (acceptedIds == null) {
            acceptedIds = new ArrayList<>();
        }
        return acceptedIds;
    }

    public List<Long> getDeclinedIds() {
        if (declinedIds == null) {
            declinedIds = new ArrayList<>();
        }
        return declinedIds;
    }

    public List<Long> getCandidateIds() {
        if (candidateIds == null) {
            candidateIds = new ArrayList<>();
        }
        return candidateIds;
    }

    public List<Long> getElectedIds() {
        if (electedIds == null) {
            electedIds = new ArrayList<>();
        }
        return electedIds;
    }

    public Long getPlayerClubId() {
        return playerClubId;
    }

    public void setPlayerClubId(Long playerClubId) {
        this.playerClubId = playerClubId;
    }

    public boolean isPlayerInvited() {
        return playerInvited;
    }

    public void setPlayerInvited(boolean playerInvited) {
        this.playerInvited = playerInvited;
    }

    public String getPlayerAnswer() {
        return playerAnswer;
    }

    public void setPlayerAnswer(String playerAnswer) {
        this.playerAnswer = playerAnswer;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }
}
