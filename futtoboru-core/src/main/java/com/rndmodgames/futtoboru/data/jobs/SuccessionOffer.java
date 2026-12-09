package com.rndmodgames.futtoboru.data.jobs;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * CAREER-12: the player's secretary is retiring, has died, or has been out of work too long: the committee offers the
 * career to a man of its choosing. Only the facts are saved; the candidates are drawn again from a seeded stream
 * keyed to {@code date} and the old man's id, so a save holds no unregistered people. Optional in saves.
 */
public class SuccessionOffer implements Serializable {

    private static final long serialVersionUID = 1L;

    /** why: retired (his own choice or asked to), died, or jobless too long */
    public static final String RETIRED = "retired";
    public static final String DIED = "died";
    public static final String JOBLESS = "jobless";
    /** SUCC-07: the player hands the club over of his own choice, at any age */
    public static final String HANDOVER = "handover";

    /** SUCC-07: the old man's fate after a hand-over: a seat on the committee, a post elsewhere, or retirement */
    public static final String FATE_COMMITTEE = "committee";
    public static final String FATE_ELSEWHERE = "elsewhere";
    public static final String FATE_RETIRED = "retired";

    private String reason;
    private LocalDateTime date;
    /** the old man (the owner when it was made) */
    private Long person;
    /** the club the new man takes over, null when the old man had none */
    private Long club;
    /** false: he may stay on (a retirement of his own choice, or the committee's asking); true: the career must go on */
    private boolean forced;
    /** FIX-SUCCESSION-CHOICE: the player ended the career here; the save opens on the career summary */
    private boolean ended;
    /** SUCC-07: what becomes of the old man (a {@code FATE_*}); null means retired. Optional in saves. */
    private String fate;

    public SuccessionOffer() {
    }

    public SuccessionOffer(String reason, LocalDateTime date, Long person, Long club, boolean forced) {
        this.reason = reason;
        this.date = date;
        this.person = person;
        this.club = club;
        this.forced = forced;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public Long getPerson() {
        return person;
    }

    public void setPerson(Long person) {
        this.person = person;
    }

    public Long getClub() {
        return club;
    }

    public void setClub(Long club) {
        this.club = club;
    }

    public boolean isForced() {
        return forced;
    }

    public void setForced(boolean forced) {
        this.forced = forced;
    }

    public boolean isEnded() {
        return ended;
    }

    public void setEnded(boolean ended) {
        this.ended = ended;
    }

    public String getFate() {
        return fate != null ? fate : FATE_RETIRED;
    }

    public void setFate(String fate) {
        this.fate = fate;
    }
}
