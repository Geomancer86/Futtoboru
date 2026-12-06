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

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }
}
