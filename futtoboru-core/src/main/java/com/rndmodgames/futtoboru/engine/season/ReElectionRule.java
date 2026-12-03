package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * G-08: a League's re-election rule, read from its competition record ({@code competitions.json}):
 * after each season that starts in {@code reElectionFrom..reElectionUntil}, the bottom {@code reElectionPlaces}
 * clubs retire and seek re-election at the annual meeting, {@code annualMeetingAfterDays} after the season is
 * complete. Sourced for 1888-89 (the bottom four, all re-elected); the meeting date is a placeholder (D30).
 */
public final class ReElectionRule {

    private final int places;
    private final int fromYear;
    private final int untilYear;
    private final int meetingAfterDays;
    /** ALL-01c: the competition whose annual meeting comes first (the Alliance meets after the League's), or null. */
    private final String afterCompetition;
    /** ALL-01c: the clubs the league wants; empty chairs (a member gone up) are filled at the vote. Null: no rule. */
    private final Integer chairs;

    public ReElectionRule(int places, int fromYear, int untilYear, int meetingAfterDays) {
        this(places, fromYear, untilYear, meetingAfterDays, null, null);
    }

    public ReElectionRule(int places, int fromYear, int untilYear, int meetingAfterDays, String afterCompetition,
            Integer chairs) {
        this.places = places;
        this.fromYear = fromYear;
        this.untilYear = untilYear;
        this.meetingAfterDays = meetingAfterDays;
        this.afterCompetition = afterCompetition;
        this.chairs = chairs;
    }

    /** @return the rule of a competition record, or null when it has none */
    public static ReElectionRule of(DataRecord competition) {
        if (competition == null || competition.integer("reElectionPlaces") == null) {
            return null;
        }
        int places = competition.integer("reElectionPlaces");
        Integer from = competition.integer("reElectionFrom");
        Integer until = competition.integer("reElectionUntil");
        Integer after = competition.integer("annualMeetingAfterDays");
        return new ReElectionRule(places, from != null ? from : Integer.MIN_VALUE,
                until != null ? until : Integer.MAX_VALUE, after != null ? after : 7, competition.str("afterCompetition"),
                competition.integer("chairs"));
    }

    /** ALL-01c: the rule of a league's classpath rule file ({@link RuleFile}), or null when it has none. */
    static ReElectionRule of(com.badlogic.gdx.utils.JsonValue file) {
        Integer places = RuleFile.integer(file, "reElectionPlaces");
        if (places == null) {
            return null;
        }
        Integer from = RuleFile.integer(file, "reElectionFrom");
        Integer until = RuleFile.integer(file, "reElectionUntil");
        Integer after = RuleFile.integer(file, "annualMeetingAfterDays");
        return new ReElectionRule(places, from != null ? from : Integer.MIN_VALUE,
                until != null ? until : Integer.MAX_VALUE, after != null ? after : 7,
                RuleFile.text(file, "afterCompetition"), RuleFile.integer(file, "chairs"));
    }

    /** @return the rule of the competition with this data id in the game data, or null */
    public static ReElectionRule of(GameData data, String competitionDataId) {
        if (competitionDataId == null) {
            return null;
        }
        ReElectionRule fromData = data != null ? of(data.get(GameData.COMPETITION, competitionDataId)) : null;
        return fromData != null ? fromData : of(RuleFile.of(competitionDataId)); // ALL-01c: a league founded in play
    }

    /** @return true when the season starting in this year ends with a re-election */
    public boolean appliesTo(int seasonStartYear) {
        return places > 0 && seasonStartYear >= fromYear && seasonStartYear <= untilYear;
    }

    /** LG-1892d: the same rule with another number of re-election places (an era parameter's word). */
    public ReElectionRule withPlaces(int places) {
        return new ReElectionRule(places, fromYear, untilYear, meetingAfterDays, afterCompetition, chairs);
    }

    public int getPlaces() {
        return places;
    }

    public int getMeetingAfterDays() {
        return meetingAfterDays;
    }

    /** @return the competition whose annual meeting is held first, or null */
    public String getAfterCompetition() {
        return afterCompetition;
    }

    /** @return the clubs the league wants, or null (no chairs rule: only the retiring places are voted on) */
    public Integer getChairs() {
        return chairs;
    }
}
