package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * G-08: the re-election of a League season, kept on the season's {@link CompetitionEdition} (saved with it).
 * Opened when the season completes (the bottom clubs must retire and seek re-election, other clubs apply), held at
 * the annual meeting: the member clubs that are not up for re-election vote, the clubs with the most votes fill the
 * places. Candidates are the retiring clubs first, then the applicants; {@link #getVotes()} is in the same order.
 */
public class ReElection implements Serializable {

    private static final long serialVersionUID = 1L;

    /** League places put to the vote (the retiring clubs', plus the new ones when the League grows, LG-14). */
    private Integer places;
    /** The annual meeting: the vote is held on the first game day at or after it. */
    private LocalDateTime meeting;
    /** The bottom clubs of the final table, best placed first. */
    private List<Long> retiringIds = new ArrayList<>();
    /** Clubs from outside the League that applied, in application order. */
    private List<Long> applicantIds = new ArrayList<>();
    /** True once the meeting has voted. */
    private Boolean held = Boolean.FALSE;
    /** Votes per candidate (retiring, then applicants), filled at the meeting. */
    private List<Integer> votes = new ArrayList<>();
    /** The clubs elected to the places, most votes first. */
    private List<Long> electedIds = new ArrayList<>();

    /** RE-01: the clubs that canvassed (the player's and the AI candidates'), parallel to {@link #canvassChoices}. */
    private List<Long> canvassClubs = new ArrayList<>();
    /** RE-01: what each of them chose (see ReElectionCanvass); null-safe for older saves. */
    private List<String> canvassChoices = new ArrayList<>();

    public List<Long> getCanvassClubs() {
        if (canvassClubs == null) {
            canvassClubs = new ArrayList<>();
        }
        return canvassClubs;
    }

    public List<String> getCanvassChoices() {
        if (canvassChoices == null) {
            canvassChoices = new ArrayList<>();
        }
        return canvassChoices;
    }

    /** @return what {@code clubId} chose to do, or null when it has not canvassed */
    public String canvassOf(Long clubId) {
        int i = getCanvassClubs().indexOf(clubId);
        return i >= 0 && i < getCanvassChoices().size() ? getCanvassChoices().get(i) : null;
    }

    /** Records the club's choice (once: a second call is ignored). */
    public void setCanvass(Long clubId, String choice) {
        if (clubId != null && choice != null && canvassOf(clubId) == null) {
            getCanvassClubs().add(clubId);
            getCanvassChoices().add(choice);
        }
    }

    /** ALL-01d: the player's answer to "Apply?" (or, for a League loser, "Seek a place?"). */
    public static final String APPLY = "apply";
    public static final String DECLINE = "decline";

    /** ALL-01d: the player's club asked by letter to apply to this vote; null in older saves and when nobody was asked. */
    private Long ownClubId;
    /** ALL-01d: the letter that asks (its id), to find this vote from the inbox. */
    private Long ownLetterId;
    /** ALL-01d: {@link #APPLY} / {@link #DECLINE} as the secretary answered; null = no reply yet. */
    private String ownAnswer;
    /** ALL-01d: what the committee does when no reply comes (said in the letter). */
    private String ownDefault;
    /** ALL-01d: true once the notice and canvass letters went out after the secretary applied. */
    private Boolean ownCanvassSent;

    public Long getOwnClubId() {
        return ownClubId;
    }

    public void setOwnClubId(Long ownClubId) {
        this.ownClubId = ownClubId;
    }

    public Long getOwnLetterId() {
        return ownLetterId;
    }

    public void setOwnLetterId(Long ownLetterId) {
        this.ownLetterId = ownLetterId;
    }

    public String getOwnAnswer() {
        return ownAnswer;
    }

    public void setOwnAnswer(String ownAnswer) {
        this.ownAnswer = ownAnswer;
    }

    public String getOwnDefault() {
        return ownDefault;
    }

    public void setOwnDefault(String ownDefault) {
        this.ownDefault = ownDefault;
    }

    public boolean isOwnCanvassSent() {
        return Boolean.TRUE.equals(ownCanvassSent);
    }

    public void setOwnCanvassSent(boolean ownCanvassSent) {
        this.ownCanvassSent = ownCanvassSent;
    }

    /** ALL-01d: the answer that stands: the secretary's, else the committee's default (null when nobody was asked). */
    public String ownDecision() {
        return ownAnswer != null ? ownAnswer : ownDefault;
    }

    /** LG-14: new League places in this vote (the League grows); null in older saves and when it keeps its size. */
    private Integer extraPlaces;
    /** LG-14: the League's size next season when it grows; null otherwise. */
    private Integer growsTo;

    /** @return the new places (0 when the League keeps its size) */
    public int getExtraPlaces() {
        return extraPlaces != null ? extraPlaces : 0;
    }

    public void setExtraPlaces(Integer extraPlaces) {
        this.extraPlaces = extraPlaces;
    }

    public Integer getGrowsTo() {
        return growsTo;
    }

    public void setGrowsTo(Integer growsTo) {
        this.growsTo = growsTo;
    }

    public Integer getPlaces() {
        return places;
    }

    public void setPlaces(Integer places) {
        this.places = places;
    }

    public LocalDateTime getMeeting() {
        return meeting;
    }

    public void setMeeting(LocalDateTime meeting) {
        this.meeting = meeting;
    }

    public List<Long> getRetiringIds() {
        if (retiringIds == null) {
            retiringIds = new ArrayList<>();
        }
        return retiringIds;
    }

    public void setRetiringIds(List<Long> retiringIds) {
        this.retiringIds = retiringIds;
    }

    public List<Long> getApplicantIds() {
        if (applicantIds == null) {
            applicantIds = new ArrayList<>();
        }
        return applicantIds;
    }

    public void setApplicantIds(List<Long> applicantIds) {
        this.applicantIds = applicantIds;
    }

    public boolean isHeld() {
        return Boolean.TRUE.equals(held);
    }

    public void setHeld(boolean held) {
        this.held = held;
    }

    public List<Integer> getVotes() {
        if (votes == null) {
            votes = new ArrayList<>();
        }
        return votes;
    }

    public void setVotes(List<Integer> votes) {
        this.votes = votes;
    }

    public List<Long> getElectedIds() {
        if (electedIds == null) {
            electedIds = new ArrayList<>();
        }
        return electedIds;
    }

    public void setElectedIds(List<Long> electedIds) {
        this.electedIds = electedIds;
    }

    /** @return the retiring clubs, then the applicants */
    public List<Long> candidates() {
        List<Long> all = new ArrayList<>(getRetiringIds());
        all.addAll(getApplicantIds());
        return all;
    }
}
