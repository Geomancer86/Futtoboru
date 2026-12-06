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
        if (fromData != null) {
            return fromData;
        }
        ReElectionRule fromFile = of(RuleFile.of(competitionDataId)); // ALL-01c: a league founded in play
        return fromFile != null ? fromFile : ofPyramid(competitionDataId);
    }

    /**
     * C2-09: a division with no rule of its own takes its pyramid's {@code exit} link of kind {@code reElection}: the
     * bottom {@code count} seek re-election in the link's seasons ({@code from}..{@code until}), the meeting a week
     * after the season (placeholder D30), its {@code chairs} if the data gives them. Null when the data has none.
     */
    static ReElectionRule ofPyramid(String divisionId) {
        String pyramid = Pyramids.ofDivision(divisionId);
        Integer level = Pyramids.levelOf(pyramid, divisionId);
        if (level == null) {
            return null;
        }
        for (PyramidSeason.Link l : Pyramids.links(pyramid)) {
            PyramidSeason.Mechanism m = l.lower() != null && l.lower().equals(level) ? l.exit("reElection") : null;
            if (m != null && m.count() != null && m.isHeld()) { // C2-17: a vote not held yet is marks only
                return of(m, l);
            }
        }
        return null;
    }

    /** C2-09: the rule of a {@code reElection} exit mechanism of a link (package-private for tests). */
    static ReElectionRule of(PyramidSeason.Mechanism m, PyramidSeason.Link l) {
        return new ReElectionRule(m.count(), l.from(), l.until(), 7, null, m.chairs());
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
