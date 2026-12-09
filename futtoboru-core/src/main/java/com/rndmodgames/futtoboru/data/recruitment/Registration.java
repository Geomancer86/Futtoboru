package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * R-07 (docs/design/RECRUITMENT_AND_TRIALS.md §6.2): a man's registration with a club for a season, by the rules of
 * {@code recruitment/rules.json} in force on the day he signed. {@link #PENDING} until {@link #approval} (FA
 * registration, the residence he must take up before 1889, the League's 7-day wait from 1890, the FA Council's consent
 * to a second registration in a season); he cannot play before. A man of a squad without a registration (the men a
 * club had at the start, or re-engaged at the rollover) counts as registered. Saved in {@code SaveGame.registrations}
 * (optional, saveVersion 3).
 */
public class Registration implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String PENDING = "pending";
    public static final String APPROVED = "approved";
    /** the FA Council refused its consent to a second registration */
    public static final String REFUSED = "refused";

    private Long player;
    private Long club;
    /** the season (1888 = 1888-89) */
    private Integer season;
    private String status = PENDING;
    private LocalDateTime signed;
    private LocalDateTime approval;
    private boolean professional;
    /** he had to take up residence near the ground (the 1885-1889 rule) */
    private boolean residence;
    /** a second registration in the season: the FA Council decides on {@link #approval} */
    private boolean consent;
    /** the club he leaves (a second registration), or null */
    private Long fromClub;
    /**
     * TRF-06: a man already in the club's squad registered again (an amateur turning professional): not a new
     * signing, so the transfer deadline does not bar him. Optional in saves (false).
     */
    private boolean settled;

    public boolean isSettled() {
        return settled;
    }

    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    public Registration() {
    }

    public Registration(Long player, Long club, Integer season, LocalDateTime signed) {
        this.player = player;
        this.club = club;
        this.season = season;
        this.signed = signed;
    }

    public boolean isPending() {
        return PENDING.equals(getStatus());
    }

    public Long getPlayer() {
        return player;
    }

    public Long getClub() {
        return club;
    }

    public Integer getSeason() {
        return season;
    }

    public String getStatus() {
        return status != null ? status : PENDING;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSigned() {
        return signed;
    }

    public LocalDateTime getApproval() {
        return approval;
    }

    public void setApproval(LocalDateTime approval) {
        this.approval = approval;
    }

    public boolean isProfessional() {
        return professional;
    }

    public void setProfessional(boolean professional) {
        this.professional = professional;
    }

    public boolean isResidence() {
        return residence;
    }

    public void setResidence(boolean residence) {
        this.residence = residence;
    }

    public boolean isConsent() {
        return consent;
    }

    public void setConsent(boolean consent) {
        this.consent = consent;
    }

    public Long getFromClub() {
        return fromClub;
    }

    public void setFromClub(Long fromClub) {
        this.fromClub = fromClub;
    }

    @Override
    public String toString() {
        return "Registration[man " + player + ", club " + club + ", " + season + ", " + getStatus() + " " + approval
                + ", signed " + signed + (professional ? ", pro" : ", amateur") + (consent ? ", consent from " + fromClub
                        : fromClub != null ? ", from " + fromClub : "")
                + "]";
    }
}
