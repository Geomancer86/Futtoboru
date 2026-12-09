package com.rndmodgames.futtoboru.data.jobs;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * TRN-01: a club's trainer in change. It opens when the committee gives the trainer a week's notice (or the post is
 * empty), runs while the post is advertised and the applicants are read, and ends when the engaged man takes the post
 * or the deadline passes. The player's club and the AI clubs go through the same record (TRN-02, D31). Saved in
 * {@code SaveGame.trainerSearches} (optional, saveVersion 3).
 */
public class TrainerSearch implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "open";
    public static final String FILLED = "filled";
    public static final String CLOSED = "closed";

    /** TRN-02: the secretary's committee gave notice (the player's call, or an old save) */
    public static final String REASON_COMMITTEE = "committee";
    /** TRN-02: the club finished in the bottom of its table */
    public static final String REASON_POOR_SEASON = "poor_season";
    /** TRN-02: the committee judged the man weak (one or two stars) */
    public static final String REASON_WEAK = "weak";
    /** TRN-02: the man left for a bigger club */
    public static final String REASON_LEFT = "left";

    private Long club;
    private String status;
    private LocalDateTime opened;
    /** the day the dismissed trainer leaves, or null while the post is empty */
    private LocalDateTime noticeEnds;
    /** the dismissed trainer, until he leaves */
    private Long outgoing;
    /** the man dismissed, for good: this club does not take him back */
    private Long dismissedId;
    /** the day the advert was placed, or null while the post is not advertised */
    private LocalDateTime advertised;
    private LocalDateTime applicantsDue;
    private Boolean applicantsIn;
    private List<Long> applicants = new ArrayList<>();
    /** what each applicant asks, in pence a week, in the order of {@link #applicants} */
    private List<Integer> asks = new ArrayList<>();
    /** the applicants the committee would not pay */
    private List<Long> voted = new ArrayList<>();
    private LocalDateTime closes;
    private Long engaged;
    private Integer engagedPence;
    private LocalDateTime startsOn;
    private Long letter;
    /** TRN-02: why the post fell open ({@link #REASON_POOR_SEASON}...), null for an old save (the committee's call) */
    private String reason;
    /** TRN-02: the applicant who is another club's trainer and would leave it for this one, or null */
    private Long poached;
    /** TRN-02: the club that man would leave */
    private Long poachedFrom;
    /** TRN-02: the club the outgoing man leaves this one for (reason {@link #REASON_LEFT}) */
    private Long leftFor;
    /** MGR-09: the post searched for ({@code Profession} data id); null = the trainer (TRN-01, old saves) */
    private String post;

    public TrainerSearch() {
    }

    public TrainerSearch(Long club, LocalDateTime opened, LocalDateTime closes) {
        this.club = club;
        this.opened = opened;
        this.closes = closes;
        this.status = OPEN;
    }

    /** @return the post searched for: its profession data id ({@code trainer} when none is stored) */
    public String getPost() {
        return post != null ? post : com.rndmodgames.futtoboru.data.Profession.TRAINER;
    }

    /** MGR-09: a search for another post than the trainer's */
    public void setPost(String post) {
        this.post = com.rndmodgames.futtoboru.data.Profession.TRAINER.equals(post) ? null : post;
    }

    public Long getClub() {
        return club;
    }

    public String getStatus() {
        return status != null ? status : OPEN;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isOpen() {
        return OPEN.equals(getStatus());
    }

    public LocalDateTime getOpened() {
        return opened;
    }

    public LocalDateTime getNoticeEnds() {
        return noticeEnds;
    }

    public void setNoticeEnds(LocalDateTime noticeEnds) {
        this.noticeEnds = noticeEnds;
    }

    public Long getOutgoing() {
        return outgoing;
    }

    public void setOutgoing(Long outgoing) {
        this.outgoing = outgoing;
    }

    public Long getDismissedId() {
        return dismissedId;
    }

    public void setDismissedId(Long dismissedId) {
        this.dismissedId = dismissedId;
    }

    public LocalDateTime getAdvertised() {
        return advertised;
    }

    public void setAdvertised(LocalDateTime advertised) {
        this.advertised = advertised;
    }

    public LocalDateTime getApplicantsDue() {
        return applicantsDue;
    }

    public void setApplicantsDue(LocalDateTime applicantsDue) {
        this.applicantsDue = applicantsDue;
    }

    public boolean isApplicantsIn() {
        return Boolean.TRUE.equals(applicantsIn);
    }

    public void setApplicantsIn(boolean in) {
        this.applicantsIn = in;
    }

    public List<Long> getApplicants() {
        if (applicants == null) {
            applicants = new ArrayList<>();
        }
        return applicants;
    }

    public List<Integer> getAsks() {
        if (asks == null) {
            asks = new ArrayList<>();
        }
        return asks;
    }

    public List<Long> getVoted() {
        if (voted == null) {
            voted = new ArrayList<>();
        }
        return voted;
    }

    public LocalDateTime getCloses() {
        return closes;
    }

    public void setCloses(LocalDateTime closes) {
        this.closes = closes;
    }

    public Long getEngaged() {
        return engaged;
    }

    public int getEngagedPence() {
        return engagedPence != null ? engagedPence : 0;
    }

    public void engage(Long person, int pence, LocalDateTime startsOn) {
        this.engaged = person;
        this.engagedPence = pence;
        this.startsOn = startsOn;
    }

    public LocalDateTime getStartsOn() {
        return startsOn;
    }

    public Long getLetter() {
        return letter;
    }

    public void setLetter(Long letter) {
        this.letter = letter;
    }

    public String getReason() {
        return reason != null ? reason : REASON_COMMITTEE;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getPoached() {
        return poached;
    }

    public Long getPoachedFrom() {
        return poachedFrom;
    }

    public void setPoached(Long poached, Long from) {
        this.poached = poached;
        this.poachedFrom = from;
    }

    public Long getLeftFor() {
        return leftFor;
    }

    public void setLeftFor(Long leftFor) {
        this.leftFor = leftFor;
    }
}
