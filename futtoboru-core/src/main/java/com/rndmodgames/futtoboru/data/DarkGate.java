package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * POL-DARKGATE: the gate of a match the referee stopped for bad light and voided (ENG-DARKSTOP), and what the home
 * club did with it: kept it, handed it back at the gate, or gave pass-out checks good for the replay. Saved on the
 * match ({@link Match#getDarkGate()}, optional: no save version).
 */
public class DarkGate implements Serializable {

    private static final long serialVersionUID = 1L;

    /** What the home club had booked from the stopped meeting's gate, in its book money. */
    private BigDecimal taken;
    /** The same takings in engine pounds (the match's revenue at the stop). */
    private BigDecimal revenue;
    /** The crowd at the stop. */
    private int crowd;
    /** The day of the stop. */
    private LocalDateTime stoppedOn;
    /** The secretary answers by this day; unanswered, the committee's default is taken. */
    private LocalDateTime replyBy;
    /** The committee's letter (the player's club only). */
    private Long letterId;
    /** {@code KEEP}, {@code REFUND} or {@code CHECKS}; null while open. */
    private String policy;
    /** True when the committee chose because the secretary did not answer. */
    private boolean lapsed;
    /** The men who come back to the replay on a check, free (CHECKS only). */
    private int checks;
    /** The supporters' mood moved by the choice. */
    private int moodDelta;
    /** The money handed back (REFUND only), in book money. */
    private BigDecimal refunded;

    public boolean isOpen() {
        return policy == null;
    }

    public BigDecimal getTaken() {
        return taken;
    }

    public void setTaken(BigDecimal taken) {
        this.taken = taken;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public void setRevenue(BigDecimal revenue) {
        this.revenue = revenue;
    }

    public int getCrowd() {
        return crowd;
    }

    public void setCrowd(int crowd) {
        this.crowd = crowd;
    }

    public LocalDateTime getStoppedOn() {
        return stoppedOn;
    }

    public void setStoppedOn(LocalDateTime stoppedOn) {
        this.stoppedOn = stoppedOn;
    }

    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }

    public String getPolicy() {
        return policy;
    }

    public void setPolicy(String policy) {
        this.policy = policy;
    }

    public boolean isLapsed() {
        return lapsed;
    }

    public void setLapsed(boolean lapsed) {
        this.lapsed = lapsed;
    }

    public int getChecks() {
        return checks;
    }

    public void setChecks(int checks) {
        this.checks = checks;
    }

    public int getMoodDelta() {
        return moodDelta;
    }

    public void setMoodDelta(int moodDelta) {
        this.moodDelta = moodDelta;
    }

    public BigDecimal getRefunded() {
        return refunded;
    }

    public void setRefunded(BigDecimal refunded) {
        this.refunded = refunded;
    }
}
