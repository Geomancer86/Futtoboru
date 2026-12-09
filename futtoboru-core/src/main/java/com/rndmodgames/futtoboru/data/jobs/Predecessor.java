package com.rndmodgames.futtoboru.data.jobs;

import java.io.Serializable;

/**
 * CAREER-12: a secretary the player was before the present one, as he left: his name and what the career record held.
 * His honours stay with his clubs; this is his place in the person's history. Optional in saves.
 */
public class Predecessor implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long person;
    private String name;
    private String reason;
    /** the football year he left */
    private Integer year;
    private Integer seasons;
    private Integer cups;
    private Integer menSigned;
    private Integer dismissals;
    private Integer fame;
    private Long club;
    /** SUCC-09: how the man after him came (an {@code Inheritance} kind), null for the committee's plain man. Optional. */
    private String successorKind;

    public Predecessor() {
    }

    public Long getPerson() {
        return person;
    }

    public void setPerson(Long person) {
        this.person = person;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public int getYear() {
        return year != null ? year : 0;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public int getSeasons() {
        return seasons != null ? seasons : 0;
    }

    public void setSeasons(Integer seasons) {
        this.seasons = seasons;
    }

    public int getCups() {
        return cups != null ? cups : 0;
    }

    public void setCups(Integer cups) {
        this.cups = cups;
    }

    public int getMenSigned() {
        return menSigned != null ? menSigned : 0;
    }

    public void setMenSigned(Integer menSigned) {
        this.menSigned = menSigned;
    }

    public int getDismissals() {
        return dismissals != null ? dismissals : 0;
    }

    public void setDismissals(Integer dismissals) {
        this.dismissals = dismissals;
    }

    public int getFame() {
        return fame != null ? fame : 50;
    }

    public void setFame(Integer fame) {
        this.fame = fame;
    }

    public Long getClub() {
        return club;
    }

    public void setClub(Long club) {
        this.club = club;
    }

    public String getSuccessorKind() {
        return successorKind;
    }

    public void setSuccessorKind(String successorKind) {
        this.successorKind = successorKind;
    }
}
