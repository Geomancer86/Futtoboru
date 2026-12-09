package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.system.generators.NameSex;

/**
 * SUCC-05 (D83, docs/design/SUCCESSION_V2.md 3.1, 8): one member of the player's man's family ({@link Family}): his
 * wife, a child or a brother or sister. A name, a birth day and a sex; {@code personId} once he is a person of the world
 * (an heir picked, a son on the books: later cards). Optional in saves.
 */
public class Kin implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String SPOUSE = "spouse";
    public static final String CHILD = "child";
    public static final String SIBLING = "sibling";

    private String relation;
    private String name;
    private String lastname;
    private LocalDate birthDate;
    private NameSex sex;
    /** null reads as alive */
    private Boolean alive;
    private Long personId;
    /** SUCC-06: a child's schooling path once chosen (null: not yet), the letter that asked and its reply-by day */
    private String schooling;
    private Long schoolingLetterId;
    private LocalDate schoolingReplyBy;
    /** SUCC-14: school, trade, football or home, set the day he or she leaves school (null before) */
    private String path;
    private LocalDate leftSchoolOn;
    private LocalDate firstMatchOn;
    private LocalDate marriedOn;
    /** a child's husband or wife (name only) */
    private String partner;

    public Kin() {
    }

    public Kin(String relation, String name, String lastname, LocalDate birthDate, NameSex sex) {
        this.relation = relation;
        this.name = name;
        this.lastname = lastname;
        this.birthDate = birthDate;
        this.sex = sex;
    }

    public String getRelation() {
        return relation;
    }

    public void setRelation(String relation) {
        this.relation = relation;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastname() {
        return lastname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }

    /** @return "first last", trimmed */
    public String fullName() {
        return ((name == null ? "" : name) + " " + (lastname == null ? "" : lastname)).trim();
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public NameSex getSex() {
        return sex;
    }

    public void setSex(NameSex sex) {
        this.sex = sex;
    }

    public boolean isAlive() {
        return alive == null || alive;
    }

    public void setAlive(Boolean alive) {
        this.alive = alive;
    }

    public Long getPersonId() {
        return personId;
    }

    public void setPersonId(Long personId) {
        this.personId = personId;
    }

    public String getSchooling() {
        return schooling;
    }

    public void setSchooling(String schooling) {
        this.schooling = schooling;
    }

    public Long getSchoolingLetterId() {
        return schoolingLetterId;
    }

    public void setSchoolingLetterId(Long schoolingLetterId) {
        this.schoolingLetterId = schoolingLetterId;
    }

    public LocalDate getSchoolingReplyBy() {
        return schoolingReplyBy;
    }

    public void setSchoolingReplyBy(LocalDate schoolingReplyBy) {
        this.schoolingReplyBy = schoolingReplyBy;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public LocalDate getLeftSchoolOn() {
        return leftSchoolOn;
    }

    public void setLeftSchoolOn(LocalDate leftSchoolOn) {
        this.leftSchoolOn = leftSchoolOn;
    }

    public LocalDate getFirstMatchOn() {
        return firstMatchOn;
    }

    public void setFirstMatchOn(LocalDate firstMatchOn) {
        this.firstMatchOn = firstMatchOn;
    }

    public LocalDate getMarriedOn() {
        return marriedOn;
    }

    public void setMarriedOn(LocalDate marriedOn) {
        this.marriedOn = marriedOn;
    }

    public String getPartner() {
        return partner;
    }

    public void setPartner(String partner) {
        this.partner = partner;
    }

    /** @return his or her age in whole years on {@code day} (0 with no birth day) */
    public int ageOn(LocalDate day) {
        return birthDate == null || day == null ? 0 : Math.max(0, java.time.Period.between(birthDate, day).getYears());
    }
}
