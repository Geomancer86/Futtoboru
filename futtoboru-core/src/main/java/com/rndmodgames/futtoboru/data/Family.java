package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * SUCC-05 (D83, docs/design/SUCCESSION_V2.md 3.1, 8): the player's man's family ({@link Person#getFamily()}): his
 * wife, children and brothers and sisters, and the state of the marriage letters ({@code engine/career/FamilyLife}).
 * Optional in saves (save 14): null for every AI man (SUCC-15 draws theirs).
 */
public class Family implements Serializable {

    private static final long serialVersionUID = 1L;

    private Kin spouse;
    private List<Kin> children;
    private List<Kin> siblings;
    /** true once the brothers and sisters were drawn (New Game or the save 14 backfill), even none */
    private Boolean siblingsDrawn;

    /** the last answer to a marriage letter: null (never asked), pending, not-yet, never, marry */
    private String marriageAnswer;
    /** the bride the open letter proposes (null when no letter is open) */
    private Kin proposed;
    private Long marriageLetterId;
    private LocalDate marriageReplyBy;
    /** the year of the last marriage letter (one a year) */
    private Integer lastOfferYear;
    private LocalDate marriedOn;

    public Kin getSpouse() {
        return spouse;
    }

    public void setSpouse(Kin spouse) {
        this.spouse = spouse;
    }

    public boolean isMarried() {
        return spouse != null;
    }

    public List<Kin> getChildren() {
        if (children == null) {
            children = new ArrayList<>();
        }
        return children;
    }

    public void setChildren(List<Kin> children) {
        this.children = children;
    }

    public List<Kin> getSiblings() {
        if (siblings == null) {
            siblings = new ArrayList<>();
        }
        return siblings;
    }

    public void setSiblings(List<Kin> siblings) {
        this.siblings = siblings;
    }

    public boolean isSiblingsDrawn() {
        return Boolean.TRUE.equals(siblingsDrawn);
    }

    public void setSiblingsDrawn(Boolean siblingsDrawn) {
        this.siblingsDrawn = siblingsDrawn;
    }

    public String getMarriageAnswer() {
        return marriageAnswer;
    }

    public void setMarriageAnswer(String marriageAnswer) {
        this.marriageAnswer = marriageAnswer;
    }

    public Kin getProposed() {
        return proposed;
    }

    public void setProposed(Kin proposed) {
        this.proposed = proposed;
    }

    public Long getMarriageLetterId() {
        return marriageLetterId;
    }

    public void setMarriageLetterId(Long marriageLetterId) {
        this.marriageLetterId = marriageLetterId;
    }

    public LocalDate getMarriageReplyBy() {
        return marriageReplyBy;
    }

    public void setMarriageReplyBy(LocalDate marriageReplyBy) {
        this.marriageReplyBy = marriageReplyBy;
    }

    public Integer getLastOfferYear() {
        return lastOfferYear;
    }

    public void setLastOfferYear(Integer lastOfferYear) {
        this.lastOfferYear = lastOfferYear;
    }

    public LocalDate getMarriedOn() {
        return marriedOn;
    }

    public void setMarriedOn(LocalDate marriedOn) {
        this.marriedOn = marriedOn;
    }

    /** @return the birth day of the youngest child, or null with none */
    public LocalDate lastBirth() {
        LocalDate last = null;
        for (Kin k : getChildren()) {
            if (k.getBirthDate() != null && (last == null || k.getBirthDate().isAfter(last))) {
                last = k.getBirthDate();
            }
        }
        return last;
    }
}
