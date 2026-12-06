package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * R-07 (docs/design/RECRUITMENT_AND_TRIALS.md §6.1, §6.3): terms a club put to a man of its shortlist. Amateur
 * (expenses only) or professional (weekly wage, optional summer pay, a job found, a signing-on present). He answers on
 * {@link #due}: accepts, refuses with a reason, or asks for more ({@link #askedPence}). Money in pence (240 to the
 * pound). Saved in {@code SaveGame.offers} (optional, saveVersion 3).
 */
public class Offer implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String AMATEUR = "amateur";
    public static final String PROFESSIONAL = "professional";
    /** AMATEUR-PRO: a smaller weekly wage, no summer pay, the man keeps his day work (placeholder, D30) */
    public static final String SEMI_PROFESSIONAL = "semi-professional";

    // statuses
    /** with the man, answered on {@link #due} */
    public static final String SENT = "sent";
    public static final String ACCEPTED = "accepted";
    public static final String REFUSED = "refused";
    /** he wants more: {@link #askedPence} a week */
    public static final String ASKED = "asked";
    /** the committee voted the wage down; never sent */
    public static final String VOTED_DOWN = "voted-down";
    /** R-07w: the club took the terms back before he answered (or let a stale reply lapse); he is free to hear others */
    public static final String WITHDRAWN = "withdrawn";

    private Long id;
    private Long club;
    private Long player;
    private String kind = PROFESSIONAL;
    private int weeklyPence;
    private int summerPence;
    private int expensesPence;
    /** the job found for him (an occupation id of {@code Signings.JOBS}), or null */
    private String job;
    private int jobPence;
    private int signingOnPence;
    private LocalDateTime made;
    private LocalDateTime due;
    private String status = SENT;
    /** the refusal reason (a {@code Signings.REASON_*} id), or null */
    private String reason;
    private Integer askedPence;
    /** the offers this club made him so far, this one included */
    private int round = 1;
    /** TRF-04: the seasons the engagement runs (null = 1; only where the era rule allows more) */
    private Integer years;

    public Offer() {
    }

    public Offer(Long club, Long player, String kind) {
        this.club = club;
        this.player = player;
        this.kind = kind;
    }

    public boolean isProfessional() {
        return PROFESSIONAL.equals(kind);
    }

    public boolean isSemiProfessional() {
        return SEMI_PROFESSIONAL.equals(kind);
    }

    /** @return true for a paid engagement (a wage): professional or semi-professional */
    public boolean isPaid() {
        return isProfessional() || isSemiProfessional();
    }

    public boolean isOpen() {
        return SENT.equals(getStatus());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClub() {
        return club;
    }

    public void setClub(Long club) {
        this.club = club;
    }

    public Long getPlayer() {
        return player;
    }

    public void setPlayer(Long player) {
        this.player = player;
    }

    public String getKind() {
        return kind != null ? kind : PROFESSIONAL;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public int getWeeklyPence() {
        return weeklyPence;
    }

    public void setWeeklyPence(int weeklyPence) {
        this.weeklyPence = weeklyPence;
    }

    public int getSummerPence() {
        return summerPence;
    }

    public void setSummerPence(int summerPence) {
        this.summerPence = summerPence;
    }

    public int getExpensesPence() {
        return expensesPence;
    }

    public void setExpensesPence(int expensesPence) {
        this.expensesPence = expensesPence;
    }

    public String getJob() {
        return job;
    }

    public void setJob(String job) {
        this.job = job;
    }

    public int getJobPence() {
        return jobPence;
    }

    public void setJobPence(int jobPence) {
        this.jobPence = jobPence;
    }

    public int getSigningOnPence() {
        return signingOnPence;
    }

    public void setSigningOnPence(int signingOnPence) {
        this.signingOnPence = signingOnPence;
    }

    public LocalDateTime getMade() {
        return made;
    }

    public void setMade(LocalDateTime made) {
        this.made = made;
    }

    public LocalDateTime getDue() {
        return due;
    }

    public void setDue(LocalDateTime due) {
        this.due = due;
    }

    public String getStatus() {
        return status != null ? status : SENT;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    /** CAREER-11: who carries the talks with a man whose tongue the secretary lacks ({@code interpreter}, {@code secretary}); optional in saves */
    private String goBetween;

    public String getGoBetween() {
        return goBetween;
    }

    public void setGoBetween(String goBetween) {
        this.goBetween = goBetween;
    }

    public Integer getAskedPence() {
        return askedPence;
    }

    public void setAskedPence(Integer askedPence) {
        this.askedPence = askedPence;
    }

    /** TRF-04: the seasons the terms run (1 when none was chosen) */
    public int getYears() {
        return years != null && years > 1 ? years : 1;
    }

    /** TRF-04: 1 is stored as nothing, so an offer of one season saves exactly as before */
    public void setYears(int years) {
        this.years = years > 1 ? years : null;
    }

    public int getRound() {
        return round;
    }

    public void setRound(int round) {
        this.round = round;
    }

    @Override
    public String toString() {
        return "Offer[club " + club + ", man " + player + ", " + getKind() + " " + weeklyPence + "d, " + getStatus()
                + "]";
    }
}
