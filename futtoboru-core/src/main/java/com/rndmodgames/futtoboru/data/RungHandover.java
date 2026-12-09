package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * MGR-07 (D73, docs/design/MANAGER_CAREER.md §6.1-2): the last step of a club's top post up the role ladder. The rung
 * the top post was last offered, the answer ({@code none} for the rung the club held when the record began,
 * {@code pending} while the player's letter waits, {@code accept}, {@code refuse}), the player's letter, the reply-by
 * day, and the man the club appointed at the step (the secretary who keeps the paperwork desks under a manager, or the
 * man appointed over a top post who refused). Optional on the save (null until the first day with a latched rung), so
 * no version bump.
 */
public class RungHandover implements Serializable {

    private static final long serialVersionUID = 1L;

    private String rung;
    private String answer;
    private Long letterId;
    /** the reply-by day of the player's letter (epoch day), null when none */
    private Long replyBy;
    /** the man appointed at the step (a person id), null when none */
    private Long appointedId;

    public RungHandover() {
    }

    public RungHandover(String rung, String answer) {
        this.rung = rung;
        this.answer = answer;
    }

    public String getRung() {
        return rung;
    }

    public void setRung(String rung) {
        this.rung = rung;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }

    public Long getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(Long replyBy) {
        this.replyBy = replyBy;
    }

    public Long getAppointedId() {
        return appointedId;
    }

    public void setAppointedId(Long appointedId) {
        this.appointedId = appointedId;
    }
}
