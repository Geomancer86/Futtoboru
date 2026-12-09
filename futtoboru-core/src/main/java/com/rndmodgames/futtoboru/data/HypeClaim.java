package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/**
 * RG-8 (D75, REGENS.md §5): one piece of hype, talk about a young man and never the truth: "the next {label}". Raised,
 * grown, faded and settled by {@code engine.regen.Hype}; kept in the save ({@code SaveGame.hypeClaims}, optional, no
 * bump) so the paper (RG-9) prints only what is stored. The size is the voice's own perceived ceiling of the man: a
 * range on the R scale (0-1) as wide as the voice's doubt, shown as words + stars (D46) through
 * {@code PerceptionStars}.
 */
public class HypeClaim implements Serializable {

    private static final long serialVersionUID = 1L;

    /** kinds (REGENS.md §5): RG-8 raises {@link #NEXT}; the others are for RG-9/RG-10 */
    public static final String NEXT = "next";
    public static final String BETTER = "better";
    public static final String STYLE = "style";
    public static final String BUST = "bust";

    /** who says it: a club's own staff about its own man, another club's staff, a paper, the town's talk */
    public static final String BY_OWN = "own";
    public static final String BY_RIVAL = "rival";
    public static final String BY_PRESS = "press";
    public static final String BY_TALK = "talk";

    /** the man talked about (runtime player id) */
    private Long subject;
    private String kind;
    /** the profile he is compared to ({@code RegenProfile.id}) and its label as said */
    private String comparedTo;
    private String comparedLabel;
    /** the voice's key (an observer key, {@code paper:<country>}, {@code talk:<club id>}) and its kind */
    private String by;
    private String byKind;
    /** RG-9: who the voice is as said ("Mr Smith") and its role ("trainer"); null for a paper, the town, old saves */
    private String byName;
    private String byRole;
    /** the club of the voice (own/rival staff, the town's talk); null for a paper */
    private Long clubId;
    /** the day it was raised and the season (first year) */
    private LocalDate date;
    private Integer season;
    /** the voice's perceived ceiling, R scale: estimate and range (re-read each week as the voice sees more) */
    private Double size;
    private Double lo;
    private Double hi;
    /** how loud the talk is, 0..1: grows while he plays, fades when he does not; at 0 the claim is gone */
    private Double confidence;
    /** the day the talk died away (null while it lives) */
    private LocalDate fadedOn;
    /** RG-9: the day the talk first grew loud (the paper prints it once); null until then */
    private LocalDate grownOn;
    /** settled at 24 or on his peak (REGENS.md §5): the day, and whether he reached the man he was compared to */
    private boolean settled;
    private LocalDate settledOn;
    private Boolean livedUp;
    /** RG-10: the fame (Person.reputation points) this claim holds on the man now; null = none. Optional in saves. */
    private Integer fameLift;
    /** RG-10: true once a lived-up claim has paid its settle bonus (the gain is kept for good). Optional in saves. */
    private Boolean fameKept;

    /** the save codec (libGDX Json) builds it empty */
    public HypeClaim() {
    }

    /** @return true while the claim is talked about (neither faded nor settled) */
    public boolean live() {
        return !settled && fadedOn == null;
    }

    /** @return true when everyone can hear it (a paper, the town's talk); staff talk stays inside its club */
    public boolean isPublic() {
        return BY_PRESS.equals(byKind) || BY_TALK.equals(byKind);
    }

    public Long getSubject() {
        return subject;
    }

    public void setSubject(Long subject) {
        this.subject = subject;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getComparedTo() {
        return comparedTo;
    }

    public void setComparedTo(String comparedTo) {
        this.comparedTo = comparedTo;
    }

    public String getComparedLabel() {
        return comparedLabel;
    }

    public void setComparedLabel(String comparedLabel) {
        this.comparedLabel = comparedLabel;
    }

    public String getBy() {
        return by;
    }

    public void setBy(String by) {
        this.by = by;
    }

    public String getByKind() {
        return byKind;
    }

    public void setByKind(String byKind) {
        this.byKind = byKind;
    }

    public String getByName() {
        return byName;
    }

    public void setByName(String byName) {
        this.byName = byName;
    }

    public String getByRole() {
        return byRole;
    }

    public void setByRole(String byRole) {
        this.byRole = byRole;
    }

    public LocalDate getGrownOn() {
        return grownOn;
    }

    public void setGrownOn(LocalDate grownOn) {
        this.grownOn = grownOn;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Integer getSeason() {
        return season;
    }

    public void setSeason(Integer season) {
        this.season = season;
    }

    public Double getSize() {
        return size;
    }

    public void setSize(Double size) {
        this.size = size;
    }

    public Double getLo() {
        return lo;
    }

    public void setLo(Double lo) {
        this.lo = lo;
    }

    public Double getHi() {
        return hi;
    }

    public void setHi(Double hi) {
        this.hi = hi;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public LocalDate getFadedOn() {
        return fadedOn;
    }

    public void setFadedOn(LocalDate fadedOn) {
        this.fadedOn = fadedOn;
    }

    public boolean isSettled() {
        return settled;
    }

    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    public LocalDate getSettledOn() {
        return settledOn;
    }

    public void setSettledOn(LocalDate settledOn) {
        this.settledOn = settledOn;
    }

    public Boolean getLivedUp() {
        return livedUp;
    }

    public void setLivedUp(Boolean livedUp) {
        this.livedUp = livedUp;
    }

    public Integer getFameLift() {
        return fameLift;
    }

    public void setFameLift(Integer fameLift) {
        this.fameLift = fameLift;
    }

    public Boolean getFameKept() {
        return fameKept;
    }

    public void setFameKept(Boolean fameKept) {
        this.fameKept = fameKept;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HypeClaim)) {
            return false;
        }
        HypeClaim x = (HypeClaim) o;
        return settled == x.settled && Objects.equals(subject, x.subject) && Objects.equals(kind, x.kind)
                && Objects.equals(comparedTo, x.comparedTo) && Objects.equals(comparedLabel, x.comparedLabel)
                && Objects.equals(by, x.by) && Objects.equals(byKind, x.byKind) && Objects.equals(clubId, x.clubId)
                && Objects.equals(date, x.date) && Objects.equals(season, x.season) && Objects.equals(size, x.size)
                && Objects.equals(lo, x.lo) && Objects.equals(hi, x.hi) && Objects.equals(confidence, x.confidence)
                && Objects.equals(fadedOn, x.fadedOn) && Objects.equals(settledOn, x.settledOn)
                && Objects.equals(livedUp, x.livedUp) && Objects.equals(fameLift, x.fameLift)
                && Objects.equals(fameKept, x.fameKept);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subject, kind, comparedTo, by, date);
    }

    @Override
    public String toString() {
        return "hype " + kind + " " + subject + " ~ " + comparedLabel + " by " + by + " (" + byKind + ") size " + size
                + " [" + lo + "," + hi + "] conf " + confidence + (settled ? " settled " + livedUp : "")
                + (fadedOn != null ? " faded " + fadedOn : "");
    }
}
