package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * Country v1
 * 
 * @author Geomancer86
 */
public class Country implements Serializable {

    private static final long serialVersionUID = -6484625123682174509L;

    private Long id;


    // stable data id from the game data (P2-4, D11); null for objects made during play
    private String dataId;
    private String commonName;
    private String formalName;
    private Continent continent;
    
    private Boolean defaultCountry;
    // ARG-PLAY-4 (D71 Q3): the country's own money; null = pounds sterling
    private Currency currency;

    // W65-01: names by date (West Germany 1949-1990...); null or empty = commonName always
    private java.util.List<com.rndmodgames.futtoboru.system.data.CountryName> nameHistory;

    // W65-02: a dated state (yyyy[-mm[-dd]], null = always) and the data ids of the states that followed it
    private String from;
    private String until;
    private java.util.List<String> successors;
    // W65-15 (Q2): the dated states that name this country among their successors (linked at load; null = none)
    private java.util.List<Country> predecessors;

    private League lowestActiveLeague;
    private League lowestAvailableLeague;
    
    //
    public Country() {
        
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCommonName() {
        return commonName;
    }

    public void setCommonName(String commonName) {
        this.commonName = commonName;
    }

    public String getFormalName() {
        return formalName;
    }

    public void setFormalName(String formalName) {
        this.formalName = formalName;
    }
    
    public Continent getContinent() {
        return continent;
    }

    public void setContinent(Continent continent) {
        this.continent = continent;
    }

    public Boolean getDefaultCountry() {
        return defaultCountry;
    }

    public void setDefaultCountry(Boolean defaultCountry) {
        this.defaultCountry = defaultCountry;
    }

    public League getLowestActiveLeague() {
        return lowestActiveLeague;
    }

    public void setLowestActiveLeague(League lowestActiveLeague) {
        this.lowestActiveLeague = lowestActiveLeague;
    }

    public League getLowestAvailableLeague() {
        return lowestAvailableLeague;
    }

    public void setLowestAvailableLeague(League lowestAvailableLeague) {
        this.lowestAvailableLeague = lowestAvailableLeague;
    }

    @Override
    public String toString() {
        
        return commonName;
    }

    /** ARG-PLAY-4: the country's own money, or null for pounds sterling */
    public Currency getCurrency() {
        return currency;
    }

    public void setCurrency(Currency currency) {
        this.currency = currency;
    }

    public void setNameHistory(java.util.List<com.rndmodgames.futtoboru.system.data.CountryName> nameHistory) {
        this.nameHistory = nameHistory;
    }

    /** W65-01: the name the country bore on a day (yyyy[-mm[-dd]]), else its common name */
    public String getNameOn(String day) {
        return com.rndmodgames.futtoboru.system.data.CountryName.nameOn(nameHistory, day, commonName);
    }

    /** W65-01: the name the country bore on a day, else its common name */
    public String getNameOn(java.time.LocalDate day) {
        return day == null ? commonName : getNameOn(day.toString());
    }

    /** W65-02: the first day of the state, or null when it always existed */
    public String getFrom() {
        return from;
    }

    /** W65-02: the last day of the state, or null when it still exists */
    public String getUntil() {
        return until;
    }

    public void setDates(String from, String until) {
        this.from = from;
        this.until = until;
    }

    /** W65-02: the data ids of the states that followed this one (never null) */
    public java.util.List<String> getSuccessors() {
        return successors == null ? java.util.Collections.<String>emptyList() : successors;
    }

    public void setSuccessors(java.util.List<String> successors) {
        this.successors = successors;
    }

    /** W65-15: the states that stood for this country before it (the Soviet Union for Ukraine; never null) */
    public java.util.List<Country> getPredecessors() {
        return predecessors == null ? java.util.Collections.<Country>emptyList() : predecessors;
    }

    public void setPredecessors(java.util.List<Country> predecessors) {
        this.predecessors = predecessors == null || predecessors.isEmpty() ? null : predecessors;
    }

    /** W65-02: true when the state existed on the day (yyyy[-mm[-dd]]; a partial {@code until} covers its year/month) */
    public boolean existsOn(String day) {
        return day == null || (from == null || from.compareTo(day) <= 0)
                && (until == null || day.compareTo(until) <= 0 || day.startsWith(until));
    }

    /** W65-02: true when the state existed on the day */
    public boolean existsOn(java.time.LocalDate day) {
        return day == null || existsOn(day.toString());
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }
}
