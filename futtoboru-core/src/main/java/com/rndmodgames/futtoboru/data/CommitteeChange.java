package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * D36-8a: the one place the committee changed on a team sheet at kick-off (committee night), kept on the
 * {@link Match} per side (optional in saves). The letter and the sheet mark are D36-8b's.
 */
public class CommitteeChange implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The reasons ({@code committee_night_reason_<reason>} keys, D36-8b). */
    public static final String OUT_OF_POSITION = "out_of_position";
    public static final String WEAKER = "weaker";

    /** The sheet place changed (0 = keeper). */
    private Integer slot;
    /** The man the player named for the place. */
    private Long outPlayerId;
    /** The man the committee put there. */
    private Long inPlayerId;
    private String reason;

    public CommitteeChange() {
    }

    public CommitteeChange(int slot, Long outPlayerId, Long inPlayerId, String reason) {
        this.slot = slot;
        this.outPlayerId = outPlayerId;
        this.inPlayerId = inPlayerId;
        this.reason = reason;
    }

    public int getSlot() {
        return slot != null ? slot : 0;
    }

    public Long getOutPlayerId() {
        return outPlayerId;
    }

    public Long getInPlayerId() {
        return inPlayerId;
    }

    public String getReason() {
        return reason;
    }
}
