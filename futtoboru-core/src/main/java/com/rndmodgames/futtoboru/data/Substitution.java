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

    public Substitution() {
    }

    public Substitution(Long clubId, int minute, Long offId, Long onId, Reason reason) {
        this.clubId = clubId;
        this.minute = minute;
        this.offId = offId;
        this.onId = onId;
        this.reason = reason;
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

    @Override
    public String toString() {
        return clubId + " " + minute + "' " + onId + " for " + offId + " (" + reason + ")";
    }
}
