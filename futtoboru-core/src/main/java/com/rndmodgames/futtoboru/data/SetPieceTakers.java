package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.Objects;

/**
 * TAC66-12 (TACTICS_MODERN.md 2, 7): the men a sheet names for its dead balls, and a named man-marker. Every field is
 * an optional player id (null: the side's best by attribute takes it, as before the names existed). The penalty man
 * stays {@link TeamSheet#getPenaltyTakerId()} (MATCH-05). A man named who is not on the field on the day (injured,
 * substituted, sent off, not picked) leaves the kick to the best by attribute. Plain state in the save (an optional
 * field: {@code SAVE_VERSION} stays 14).
 */
public class SetPieceTakers implements Serializable {

    private static final long serialVersionUID = 6612001L;

    /** Takes the corners. */
    private Long cornerTakerId;
    /** Takes the free kicks near their goal. */
    private Long freeKickTakerId;
    /** Takes the throw-ins near their goal (the long throw). */
    private Long longThrowTakerId;
    /** Our man told to mark {@link #markTargetId} (an opponent's player id) wherever he goes. */
    private Long markerId;
    private Long markTargetId;

    public SetPieceTakers() {
    }

    public SetPieceTakers(Long cornerTakerId, Long freeKickTakerId, Long longThrowTakerId, Long markerId,
            Long markTargetId) {
        this.cornerTakerId = cornerTakerId;
        this.freeKickTakerId = freeKickTakerId;
        this.longThrowTakerId = longThrowTakerId;
        this.markerId = markerId;
        this.markTargetId = markTargetId;
    }

    public SetPieceTakers copy() {
        return new SetPieceTakers(cornerTakerId, freeKickTakerId, longThrowTakerId, markerId, markTargetId);
    }

    /** True when nobody is named (the sheet plays as before TAC66-12). */
    public boolean none() {
        return cornerTakerId == null && freeKickTakerId == null && longThrowTakerId == null
                && (markerId == null || markTargetId == null);
    }

    /** Drops every name of {@code playerId} (he left the sheet). */
    public void forget(Long playerId) {
        if (playerId == null) {
            return;
        }
        if (playerId.equals(cornerTakerId)) {
            cornerTakerId = null;
        }
        if (playerId.equals(freeKickTakerId)) {
            freeKickTakerId = null;
        }
        if (playerId.equals(longThrowTakerId)) {
            longThrowTakerId = null;
        }
        if (playerId.equals(markerId)) {
            markerId = null;
        }
    }

    public Long getCornerTakerId() {
        return cornerTakerId;
    }

    public void setCornerTakerId(Long id) {
        this.cornerTakerId = id;
    }

    public Long getFreeKickTakerId() {
        return freeKickTakerId;
    }

    public void setFreeKickTakerId(Long id) {
        this.freeKickTakerId = id;
    }

    public Long getLongThrowTakerId() {
        return longThrowTakerId;
    }

    public void setLongThrowTakerId(Long id) {
        this.longThrowTakerId = id;
    }

    public Long getMarkerId() {
        return markerId;
    }

    public Long getMarkTargetId() {
        return markTargetId;
    }

    /** Our man {@code markerId} marks their {@code targetId} (either null: no named marking). */
    public void setMarker(Long markerId, Long targetId) {
        this.markerId = markerId;
        this.markTargetId = targetId;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof SetPieceTakers)) {
            return false;
        }
        SetPieceTakers t = (SetPieceTakers) o;
        return Objects.equals(cornerTakerId, t.cornerTakerId) && Objects.equals(freeKickTakerId, t.freeKickTakerId)
                && Objects.equals(longThrowTakerId, t.longThrowTakerId) && Objects.equals(markerId, t.markerId)
                && Objects.equals(markTargetId, t.markTargetId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cornerTakerId, freeKickTakerId, longThrowTakerId, markerId, markTargetId);
    }
}
