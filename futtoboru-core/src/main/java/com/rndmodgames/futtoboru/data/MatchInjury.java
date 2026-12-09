package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * G-02 (D19-3): one man hurt in a match, stored on the {@link Match} per side. Decided by the instant result on its own
 * seeded stream; the days out are applied to the player by the match recorder.
 */
public class MatchInjury implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long personId;
    /** {@link InjuryKind#dataId()}. */
    private String kind;
    /** Minute he was hurt (1-90). */
    private Integer minute;
    /** Carried off only: the minute he came back on as a passenger, or null when he did not. */
    private Integer returnedMinute;
    /** Days out after the match (0 = fit for the next one). */
    private Integer daysOut;
    /** MATCH-03: what was done with him at the interval ({@link HurtCall} name), null when nothing was decided. */
    private String call;
    /** MATCH-03: the minute in the second half his injury got worse and he left the field, null when it did not. */
    private Integer worsenedMinute;
    /**
     * ECS-INJ: true when the ECS engine hurt him in play (an INJURY event of its own); null for a man of the injury
     * list rolled before kick-off (the instant result's, which the ECS engine plays as a weakened man).
     */
    private Boolean inPlay;

    public MatchInjury() {
    }

    public MatchInjury(Long personId, InjuryKind kind, int minute, Integer returnedMinute, int daysOut) {
        this.personId = personId;
        this.kind = kind.dataId();
        this.minute = minute;
        this.returnedMinute = returnedMinute;
        this.daysOut = daysOut;
    }

    /** MATCH-03: a copy of this record (the interval's choice is written on copies, never on the kick-off record). */
    public MatchInjury copy() {
        MatchInjury c = new MatchInjury();
        c.personId = personId;
        c.kind = kind;
        c.minute = minute;
        c.returnedMinute = returnedMinute;
        c.daysOut = daysOut;
        c.call = call;
        c.worsenedMinute = worsenedMinute;
        c.inPlay = inPlay;
        return c;
    }

    /** MATCH-03: the choice made at the interval, or null. */
    public HurtCall getCallEnum() {
        return HurtCall.parse(call);
    }

    /** MATCH-03: the kind the man is out with after the match: an injury that got worse lasts as a carried-off one. */
    public InjuryKind lastingKind() {
        return worsenedMinute != null ? InjuryKind.CARRIED_OFF : getKindEnum();
    }

    /** ECS-INJ: true when the ECS engine hurt him in play (not the roll before kick-off). */
    public boolean isInPlay() {
        return Boolean.TRUE.equals(inPlay);
    }

    public Boolean getInPlay() {
        return inPlay;
    }

    public void setInPlay(Boolean inPlay) {
        this.inPlay = inPlay;
    }

    public InjuryKind getKindEnum() {
        return InjuryKind.fromDataId(kind);
    }

    public Long getPersonId() {
        return personId;
    }

    public void setPersonId(Long personId) {
        this.personId = personId;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public Integer getMinute() {
        return minute;
    }

    public void setMinute(Integer minute) {
        this.minute = minute;
    }

    public Integer getReturnedMinute() {
        return returnedMinute;
    }

    public void setReturnedMinute(Integer returnedMinute) {
        this.returnedMinute = returnedMinute;
    }

    public Integer getDaysOut() {
        return daysOut;
    }

    public void setDaysOut(Integer daysOut) {
        this.daysOut = daysOut;
    }

    public String getCall() {
        return call;
    }

    public void setCall(String call) {
        this.call = call;
    }

    public Integer getWorsenedMinute() {
        return worsenedMinute;
    }

    public void setWorsenedMinute(Integer worsenedMinute) {
        this.worsenedMinute = worsenedMinute;
    }
}
