package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * ARG-PLAY-3 (D71 Q4): one case of "amateurismo marron": under a strictly amateur body a club slips a man money or
 * finds him a job (a railway or firm clerkship) to lure him from another club ({@link #LURE}) or to keep him when
 * another club tries ({@link #KEEP}, answering a lure). A lure is decided on {@link #due}. Every case carries a seeded
 * risk of the body's inquiry ({@link #inquiry}): a fine, points off, or the man banned. Saved in
 * {@code SaveGame.underTheTable} (optional, no save version bump).
 */
public class UnderTheTable implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String LURE = "lure";
    public static final String KEEP = "keep";
    /** MGR-12: an entrenador paid under the table (the case runs to {@link #due}, the season's end) */
    public static final String COACH = "coach";

    public static final String MONEY = "money";
    public static final String JOB = "job";

    public static final String OPEN = "open";
    /** the lure worked: he joined the luring club as a member */
    public static final String JOINED = "joined";
    /** his club kept him (its own money or job) */
    public static final String KEPT = "kept";
    /** he would not leave his club */
    public static final String REFUSED = "refused";
    /** he was gone, or a club was missing, on the day */
    public static final String LAPSED = "lapsed";
    /** a keep case: done at once (the money or the job given) */
    public static final String GIVEN = "given";

    // inquiry verdicts
    public static final String FINE = "fine";
    public static final String POINTS = "points";
    public static final String BAN = "ban";

    private Long id;
    /** the club that pays (the luring club, or the keeping club) */
    private Long club;
    /** the other club: the man's club for a lure, the luring club for a keep */
    private Long otherClub;
    private Long player;
    private String purpose = LURE;
    private String kind = MONEY;
    /** what it cost the paying club (pence) */
    private int costPence;
    private LocalDateTime made;
    /** the man's answer (a lure); null for a keep */
    private LocalDateTime due;
    private String status = OPEN;
    /** the lure a keep case answers, or null */
    private Long answers;
    /** the letter to a human club whose man is lured, or null */
    private Long letter;
    /** the day the body's inquiry rules, or null when none comes */
    private LocalDateTime inquiry;
    /** the inquiry's verdict once ruled ({@link #FINE}, {@link #POINTS}, {@link #BAN}), else null */
    private String verdict;
    /** the weekly paper hints at the case (drawn with the inquiry; true or false rumour) */
    private boolean hinted;
    /** a human club whose man it is chose to let the lure ride */
    private boolean ridden;
    /** MGR-12: the hidden coach of a {@link #COACH} case (a Person id), else null (optional in saves) */
    private Long person;

    public UnderTheTable() {
    }

    public boolean isHinted() {
        return hinted;
    }

    public void setHinted(boolean hinted) {
        this.hinted = hinted;
    }

    public boolean isRidden() {
        return ridden;
    }

    public void setRidden(boolean ridden) {
        this.ridden = ridden;
    }

    public UnderTheTable(Long club, Long otherClub, Long player, String purpose, String kind, int costPence,
            LocalDateTime made) {
        this.club = club;
        this.otherClub = otherClub;
        this.player = player;
        this.purpose = purpose;
        this.kind = kind;
        this.costPence = costPence;
        this.made = made;
    }

    public boolean isOpen() {
        return OPEN.equals(status);
    }

    public boolean isLure() {
        return LURE.equals(purpose);
    }

    /** MGR-12: a paid coach kept hidden under the amateur body ({@link #COACH}); {@link #person} is the man */
    public boolean isCoach() {
        return COACH.equals(purpose);
    }

    public Long getPerson() {
        return person;
    }

    public void setPerson(Long person) {
        this.person = person;
    }

    public boolean isJob() {
        return JOB.equals(kind);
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

    public Long getOtherClub() {
        return otherClub;
    }

    public Long getPlayer() {
        return player;
    }

    public String getPurpose() {
        return purpose;
    }

    public String getKind() {
        return kind;
    }

    public int getCostPence() {
        return costPence;
    }

    public LocalDateTime getMade() {
        return made;
    }

    public LocalDateTime getDue() {
        return due;
    }

    public void setDue(LocalDateTime due) {
        this.due = due;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getAnswers() {
        return answers;
    }

    public void setAnswers(Long answers) {
        this.answers = answers;
    }

    public Long getLetter() {
        return letter;
    }

    public void setLetter(Long letter) {
        this.letter = letter;
    }

    public LocalDateTime getInquiry() {
        return inquiry;
    }

    public void setInquiry(LocalDateTime inquiry) {
        this.inquiry = inquiry;
    }

    public String getVerdict() {
        return verdict;
    }

    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }
}
