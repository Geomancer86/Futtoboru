package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Competitions v1
 * 
 *  - TODO:
 *      - Leagues are a Competition, rework
 *      
 *      - Add the competition type ID:
 *      
 *          - 1: Knockout / Cup
 *          - 2: League
 *          - X: Flexible for other cup types (for example leagues with playoffs)
 *          
 *          - NOTE: we can use the competition type to implement PROMOTION/RELEGATION matches,
 *                   as they are a single match competition on their own with a defined prize besides money
 *          
 *      - Authority ID
 *      
 *      - Historic Dates, cup draw date, initial match date, final match date
 *      
 *      - Historic Participants:
 *          - Invited
 *          - Accepting
 *          
 *      - Winner, Runner Up, Etc.
 *      - Final Match Result and Attendance
 * 
 * @author Geomancer86
 */
public class Competition implements Serializable {

    //
    private static final long serialVersionUID = 1028475113111090045L;

    private Long id;


    // stable data id from the game data (P2-4, D11); null for objects made during play
    private String dataId;
    private String name;
    private String fullname;
    private String competitionType;
    private String urlSource;
    private Long authorityId;
    private Long countryId;
    private Integer level;
    private LocalDateTime creationDate;

    /**
     * CONT-07: {@code CONTINENTAL} for a cross-border club competition (European Cup, Libertadores); null for a
     * country's own competition and in older saves (read as domestic, no save version bump).
     */
    private String kind;
    
    public static final String COMPETITION_CUP = "CUP";
    public static final String COMPETITION_LEAGUE = "LEAGUE";
    
    /**
     * Each yearly occurence:
     *  - Leagues call them a Season
     *  - Cups call them a Staging
     */
    private List<CompetitionEdition> editions = new ArrayList<>();
    
    /**
     * FIX-CUPSHARE: a deep copy for one game. A game writes to its competitions (edition dates, participants, exempt
     * lists, qualifying rounds, draws, standings); the loaded data must stay as loaded, so each new game (and a second
     * game in the same session) starts from its own copy. Same ids and data ids as the original.
     */
    public Competition copyForGame() {
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            try (java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(bytes)) {
                out.writeObject(this);
            }
            try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(
                    new java.io.ByteArrayInputStream(bytes.toByteArray()))) {
                return (Competition) in.readObject();
            }
        } catch (java.io.IOException | ClassNotFoundException e) {
            throw new IllegalStateException("cannot copy competition " + dataId, e);
        }
    }

    //
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFullname() {
        return fullname;
    }

    public String getCompetitionType() {
        return competitionType;
    }

    public void setCompetitionType(String competitionType) {
        this.competitionType = competitionType;
    }

    public String getUrlSource() {
        return urlSource;
    }

    public void setUrlSource(String urlSource) {
        this.urlSource = urlSource;
    }

    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public Long getAuthorityId() {
        return authorityId;
    }

    public void setAuthorityId(Long authorityId) {
        this.authorityId = authorityId;
    }

    public Long getCountryId() {
        return countryId;
    }

    public void setCountryId(Long countryId) {
        this.countryId = countryId;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    /** CONT-07: the competition's kind; {@link CompetitionKind#DOMESTIC} when unset (older saves). */
    public CompetitionKind getKind() {
        return CompetitionKind.of(kind);
    }

    /** CONT-07: sets the kind (domestic is stored as null). */
    public void setKind(CompetitionKind kind) {
        this.kind = kind == null ? null : kind.saved();
    }

    /** CONT-07: true for a continental club competition. */
    public boolean isContinental() {
        return getKind() == CompetitionKind.CONTINENTAL;
    }

    public LocalDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDateTime creationDate) {
        this.creationDate = creationDate;
    }

    public List<CompetitionEdition> getEditions() {
        return editions;
    }

    public void setEditions(List<CompetitionEdition> editions) {
        this.editions = editions;
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }
}
