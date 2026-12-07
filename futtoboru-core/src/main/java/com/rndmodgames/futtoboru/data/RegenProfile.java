package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/**
 * RG-4 (D75, REGENS.md §3 and P2): a <b>profile</b>, the shape of a footballer a later regen may take after; never a
 * man to place in the world. Built by {@code engine.regen.RegenProfiles}: source {@code A} from the sourced men of the
 * world when a career starts (or an older save loads), source {@code B} from any man who retires in this career.
 * Kept in the save ({@code SaveGame.regenProfiles}). RG-5 ({@code engine.regen.Regens}) picks templates from it.
 *
 * <p>Fields as REGENS.md §3 lists them. Height/build are not in the model yet (no man has them), so they are not
 * here; RG-5 adds them when the body model does.
 */
public class RegenProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    /** source letters (REGENS.md §3) */
    public static final String RECORD = "A";
    public static final String CAREER = "B";
    /** RG-11: a profile from an archive file of the mod folder ({@code engine.regen.RegenArchives}) */
    public static final String ARCHIVE = "C";

    /** {@code A:<person data id>}, {@code B:<person data id | p + runtime id>} or {@code C:<archive>:<profile id>} */
    private String id;
    /** the display name used only in comparisons ("the next {label}") */
    private String label;
    /** the season (first year) his peak was read in */
    private Integer era;
    /** country data id and birth area of the man */
    private String country;
    private String birthArea;
    /** {@link Position} name, null when he had none */
    private String position;
    /** the sourced role notes of his squad rating (empty when none) */
    private List<String> roles = new ArrayList<>();
    /** attribute -> its value less the mean of his attributes (one decimal), sorted by name */
    private TreeMap<String, Double> shape = new TreeMap<>();
    /** best R seen (0-1, three decimals) and his age then */
    private Double peakR;
    private Integer peakAge;
    /** career-arc marker from the age of the peak: early, prime or late */
    private String arc;
    /** hidden traits, 0..100 (Temperament.of, Constitution.of) */
    private Double temperament;
    private Double constitution;
    /** his reputation when read (Person.reputation, RG-2 fame) */
    private Integer fame;
    /** {@link #RECORD} or {@link #CAREER} */
    private String source;
    /** the man it came from (the cooldown rule needs to know if he still plays): data id, runtime person id */
    private String personDataId;
    private Long personId;
    /** source B: the season he retired in (null for A) */
    private Integer retiredSeason;
    /** RG-5: the last season a regen was made from this profile (the cooldown rule), null when none yet */
    private Integer lastRegenSeason;

    /** the save codec (libGDX Json) builds it empty */
    public RegenProfile() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Integer getEra() {
        return era;
    }

    public void setEra(Integer era) {
        this.era = era;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getBirthArea() {
        return birthArea;
    }

    public void setBirthArea(String birthArea) {
        this.birthArea = birthArea;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public List<String> getRoles() {
        if (roles == null) {
            roles = new ArrayList<>();
        }
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public TreeMap<String, Double> getShape() {
        if (shape == null) {
            shape = new TreeMap<>();
        }
        return shape;
    }

    public void setShape(TreeMap<String, Double> shape) {
        this.shape = shape;
    }

    public Double getPeakR() {
        return peakR;
    }

    public void setPeakR(Double peakR) {
        this.peakR = peakR;
    }

    public Integer getPeakAge() {
        return peakAge;
    }

    public void setPeakAge(Integer peakAge) {
        this.peakAge = peakAge;
    }

    public String getArc() {
        return arc;
    }

    public void setArc(String arc) {
        this.arc = arc;
    }

    public Double getTemperament() {
        return temperament;
    }

    public void setTemperament(Double temperament) {
        this.temperament = temperament;
    }

    public Double getConstitution() {
        return constitution;
    }

    public void setConstitution(Double constitution) {
        this.constitution = constitution;
    }

    public Integer getFame() {
        return fame;
    }

    public void setFame(Integer fame) {
        this.fame = fame;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getPersonDataId() {
        return personDataId;
    }

    public void setPersonDataId(String personDataId) {
        this.personDataId = personDataId;
    }

    public Long getPersonId() {
        return personId;
    }

    public void setPersonId(Long personId) {
        this.personId = personId;
    }

    public Integer getRetiredSeason() {
        return retiredSeason;
    }

    public void setRetiredSeason(Integer retiredSeason) {
        this.retiredSeason = retiredSeason;
    }

    public Integer getLastRegenSeason() {
        return lastRegenSeason;
    }

    public void setLastRegenSeason(Integer lastRegenSeason) {
        this.lastRegenSeason = lastRegenSeason;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RegenProfile)) {
            return false;
        }
        RegenProfile x = (RegenProfile) o;
        return Objects.equals(id, x.id) && Objects.equals(label, x.label) && Objects.equals(era, x.era)
                && Objects.equals(country, x.country) && Objects.equals(birthArea, x.birthArea)
                && Objects.equals(position, x.position) && Objects.equals(getRoles(), x.getRoles())
                && Objects.equals(getShape(), x.getShape()) && Objects.equals(peakR, x.peakR)
                && Objects.equals(peakAge, x.peakAge) && Objects.equals(arc, x.arc)
                && Objects.equals(temperament, x.temperament) && Objects.equals(constitution, x.constitution)
                && Objects.equals(fame, x.fame) && Objects.equals(source, x.source)
                && Objects.equals(personDataId, x.personDataId) && Objects.equals(personId, x.personId)
                && Objects.equals(retiredSeason, x.retiredSeason)
                && Objects.equals(lastRegenSeason, x.lastRegenSeason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, era, source, personId);
    }

    @Override
    public String toString() {
        return id + " " + label + " " + position + " R" + peakR + "@" + peakAge + " " + arc + " " + era;
    }
}
