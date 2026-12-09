package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * SUB-01 (D73, docs/design/ERA_RULES_1946_1966.md 6.1): one substitution in a played match, stored on the
 * {@link Match} ({@link Match#getSubstitutions()}): the side, the minute, the man who went off, the man of the bench
 * who came on and why. No engine writes one yet (SUB-03 and SUB-05b do); every era before 1965 has none.
 */
public class Substitution implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Why the substitute came on. */
    public enum Reason {
        /** A man off or a passenger (England 1965-66). */
        INJURY,
        /** The injured keeper (Italy 1965, Argentina 1959). */
        KEEPER,
        /** Any man, any minute (England from 1966-67). */
        TACTICAL
    }

    private Long clubId;
    private Integer minute;
    private Long offId;
    private Long onId;
    private Reason reason;
    /**
     * SUB-05c (6.4): the outfield man (player id) who took the gloves when the keeper was replaced by an outfield
     * substitute (the substitute plays his place); null for every other change and in older saves.
     */
    private Long keeperId;

    public Substitution() {
    }

    public Substitution(Long clubId, int minute, Long offId, Long onId, Reason reason) {
        this.clubId = clubId;
        this.minute = minute;
        this.offId = offId;
        this.onId = onId;
        this.reason = reason;
    }

    /** SUB-05c: a keeper replaced by an outfield substitute, {@code keeperId} going in goal. */
    public Substitution(Long clubId, int minute, Long offId, Long onId, Reason reason, Long keeperId) {
        this(clubId, minute, offId, onId, reason);
        this.keeperId = keeperId;
    }

    public Long getClubId() {
        return clubId;
    }

    public Integer getMinute() {
        return minute;
    }

    public Long getOffId() {
        return offId;
    }

    public Long getOnId() {
        return onId;
    }

    public Reason getReason() {
        return reason;
    }

    /** SUB-05c: the outfield man who went in goal for the replaced keeper, null when nobody did. */
    public Long getKeeperId() {
        return keeperId;
    }

    @Override
    public String toString() {
        return clubId + " " + minute + "' " + onId + " for " + offId + " (" + reason + ")"
                + (keeperId != null ? ", " + keeperId + " in goal" : "");
    }
}
