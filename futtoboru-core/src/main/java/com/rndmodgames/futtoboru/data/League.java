package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.List;

/**
 * League v1
 * 
 * NOTE: Parent is a transient field to avoid an infinite serializing cycle. DC-02 (D80): the country is saved (by
 * its data id, as a club's is) and explicit for every league, England's too; read it through
 * {@code engine.country.CountryContext}.
 * 
 * @author Geomancer86
 */
public class League implements Serializable {

    private static final long serialVersionUID = -7242166000324792981L;

    private Long id;
    /**
     * ALL-01a: the stable data id of the league's competition ({@code football-league}; the Alliance gets its own).
     * Additive save field: null in a save made before it ({@code Leagues} then matches it by name, and the first
     * league counts as the Football League).
     */
    private String dataId;
    private String name;
    private Integer level;
    /**
     * C2-05a (D73): the id of the pyramid (pyramids.json, {@code england-fl}) the league is a division of, or null for
     * a league outside every pyramid (the Alliance, the Scottish League until its pyramid is data). Additive save
     * field: null in an older save ({@code Leagues.pyramidOf} then reads it from the league's data id).
     */
    private String pyramidId;
    /**
     * LG-1892e: the year the league lapsed (the Alliance absorbed by the League's Second Division in 1892), or null
     * while it plays. A lapsed league keeps its history but has no clubs, seasons or meetings. Additive save field.
     */
    private Integer lapsedYear;
    /**
     * SCO-1890 (D58): the country data id of a league that plays on its own country's season calendar
     * ({@code scotland}); null for a league on England's calendar. Additive save field. This is the calendar
     * country only: the league's country is {@link #getCountry()} (DC-02, {@code CountryContext.of(League)}).
     */
    private String countryDataId;
    /**
     * ARG67-04: the regional body (an {@code authorities.json} id of kind {@code regional}) whose own season calendar
     * the league plays on, when the data gives that body one; null for every other league (then
     * {@link #getCountryDataId()} is its calendar). Additive save field.
     */
    private String calendarBody;
    private String sourceLink;
    
    private List<Club> leagueClubs;
    
    /**
     * Competition Rules (v1.0)
     * Defines points system, tie-breaking criteria, and match format
     */
    private CompetitionRules rules;
    
    /**
     * League Editions (Seasons)
     * Tracks history of champions, participants, etc.
     */
    private List<CompetitionEdition> editions = new java.util.ArrayList<>();
    
    /** DC-02 (D80): the league's country, saved by data id; England for a league of a pre-DC-02 save (v13 step). */
    private Country country;
    private transient League parent;
    
    //
    public League() {
        
    }

    public Long getId() {
        return id;
    }

    /** SCO-1890: the country whose season calendar the league plays on, or null (England's calendar). */
    public String getCountryDataId() {
        return countryDataId;
    }

    public void setCountryDataId(String countryDataId) {
        this.countryDataId = countryDataId;
    }

    /** ARG67-04: the regional body whose own calendar the league plays on, or null */
    public String getCalendarBody() {
        return calendarBody;
    }

    public void setCalendarBody(String calendarBody) {
        this.calendarBody = calendarBody;
    }

    /**
     * ARG67-04: the key of the season calendar the league's fixtures, seasons and rollover follow: its regional body's
     * own calendar when it has one, else its calendar country ({@link #getCountryDataId()}, null = England's).
     */
    public String calendarKey() {
        return calendarBody != null ? calendarBody : countryDataId;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    public Integer getLapsedYear() {
        return lapsedYear;
    }

    public void setLapsedYear(Integer lapsedYear) {
        this.lapsedYear = lapsedYear;
    }

    /** @return true when the league has lapsed (LG-1892e) */
    public boolean isLapsed() {
        return lapsedYear != null;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Country getCountry() {
        return country;
    }

    public void setCountry(Country country) {
        this.country = country;
    }

    public String getPyramidId() {
        return pyramidId;
    }

    public void setPyramidId(String pyramidId) {
        this.pyramidId = pyramidId;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getSourceLink() {
        return sourceLink;
    }

    public void setSourceLink(String sourceLink) {
        this.sourceLink = sourceLink;
    }

    public List<Club> getLeagueClubs() {
        return leagueClubs;
    }

    public void setLeagueClubs(List<Club> leagueClubs) {
        this.leagueClubs = leagueClubs;
    }

    public League getParent() {
        return parent;
    }

    public void setParent(League parent) {
        this.parent = parent;
    }
    
    /**
     * Get competition rules for this league
     * @return CompetitionRules, or null if not set
     */
    public CompetitionRules getRules() {
        return rules;
    }
    
    /**
     * Set competition rules for this league
     * @param rules CompetitionRules to set
     */
    public void setRules(CompetitionRules rules) {
        this.rules = rules;
    }
    
    public List<CompetitionEdition> getEditions() {
        return editions;
    }

    public void setEditions(List<CompetitionEdition> editions) {
        this.editions = editions;
    }
    
    /**
     * Get competition rules with default fallback
     * If rules are not set, returns default modern rules (3-1-0, goal difference)
     * @return CompetitionRules (never null)
     */
    public CompetitionRules getRulesOrDefault() {
        if (rules == null) {
            return CompetitionRules.createDefaultRules();
        }
        return rules;
    }
    
    @Override
    public String toString() {
        return name;
    }
}