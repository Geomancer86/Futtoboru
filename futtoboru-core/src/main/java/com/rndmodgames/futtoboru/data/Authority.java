package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Authority v1
 * 
 *  - Hierarchy based
 *  - Very basic version won't need much work until we add either a second division or another country league
 *      - Avoid lots of rework, design with the second country in mind
 *      - Start implementing second country teams as soon as possible
 *      
 * 
 * @author Geomancer86
 */
public class Authority implements Serializable {

    //
    private static final long serialVersionUID = 8829512634721594943L;

    //
    private Long id;
    /** MC-01: the id in authorities.json (null on an authority from an old save) */
    private String dataId;
    private String name;
    private String shortName;
    private String description;
    private String sourceUrl;
    private LocalDateTime foundingDate;
    private Country country;
    private Integer level;
    private Authority parent;
    
    // 
    @Deprecated
    private List<League> leagues = new ArrayList<>();

    /**
     * FIX-CUPSHARE: the game's own authority: same fields (country and parent stay the loaded objects), its own list
     * of leagues, so the leagues one game creates never reach the loaded data or a second game of the session.
     */
    public Authority copyForGame() {
        Authority copy = new Authority();
        copy.id = id;
        copy.dataId = dataId;
        copy.name = name;
        copy.shortName = shortName;
        copy.description = description;
        copy.sourceUrl = sourceUrl;
        copy.foundingDate = foundingDate;
        copy.country = country;
        copy.level = level;
        copy.parent = parent;
        copy.leagues = leagues != null ? new ArrayList<>(leagues) : new ArrayList<>();
        return copy;
    }

    //
    public Long getId() {
        return id;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public LocalDateTime getFoundingDate() {
        return foundingDate;
    }

    public void setFoundingDate(LocalDateTime foundingDate) {
        this.foundingDate = foundingDate;
    }

    public Country getCountry() {
        return country;
    }

    public void setCountry(Country country) {
        this.country = country;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public Authority getParent() {
        return parent;
    }

    public void setParent(Authority parent) {
        this.parent = parent;
    }

    public List<League> getLeagues() {
        return leagues;
    }

    public void setLeagues(List<League> leagues) {
        this.leagues = leagues;
    }
}