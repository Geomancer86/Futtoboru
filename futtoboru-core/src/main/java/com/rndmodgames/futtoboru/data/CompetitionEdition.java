package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Competition Edition v1
 * 
 *  - we use the editions to represent:
 *  
 *      - Cup Stagings (that's what they are called at least in uk english)
 *      - League Seasons
 * 
 * @author Geomancer86
 */
public class CompetitionEdition implements Serializable {

    //
    private static final long serialVersionUID = -6380157833948278072L;

    //
    private Long id;

    // stable data id from the game data (P2-4, D11); null for objects made during play
    private String dataId;
    private String name;
    private String description;
    private String urlSource;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    
    // quantities
    private Integer invitedClubs;
    private Integer participantClubs;
    private Integer matchesPlayed;
    private Integer goalsScored;
    
    // NOTE: all TODOs are TBD here
    // TODO: list of participant ids
    // TODO: list of invited ids
    // TODO: list of complete historic match results, goals, cards, attendance, referee, etc.
    // TODO: final game id so it can be linked to historic match result in deeper detail
    
    private Long championsId;
    private Long runnersUpId;
    
    //
    private List<Long> participantClubsIds = new ArrayList<>();
    
    // final league table of this season, written when the season completes (P2-6); empty for cups and running seasons
    private List<LeagueStandingRow> finalStandings = new ArrayList<>();

    /**
     * P2-14: a cup drawn round by round (the season calendar's {@code open-draw}): the last round drawn so far; null
     * for a cup paired by its first draw's bracket (and every cup of an older save).
     */
    private Integer drawnRounds;

    /** P2-14: the clubs through to the next round, waiting for its draw (open-draw cups only) */
    private List<Long> drawPool = new ArrayList<>();

    // G-08: the re-election vote after this season (null when the League's rule has none for it)
    private ReElection reElection;

    /** LG-1892f: the test matches after this First Division season (null when none were played, older saves) */
    private TestMatchSeries testMatches;

    /**
     * CUP-02: the entrants that skip the qualifying rounds (by last season's run in this save, engine/cup/CupEntry);
     * empty for an edition from the data (its list is the first round proper) and in older saves.
     */
    private List<Long> exemptClubsIds = new ArrayList<>();

    /** CUP-02: the qualifying rounds before the first round proper (null or 0: none, every older edition) */
    private Integer qualifyingRounds;

    /** C2-12: the sections of a cup's groups stage (engine/cup/CupGroups); empty for a knockout-only edition. */
    private List<CupSection> sections = new ArrayList<>();

    public List<CupSection> getSections() {
        if (sections == null) {
            sections = new ArrayList<>();
        }
        return sections;
    }

    public void setSections(List<CupSection> sections) {
        this.sections = sections;
    }

    public TestMatchSeries getTestMatches() {
        return testMatches;
    }

    public void setTestMatches(TestMatchSeries testMatches) {
        this.testMatches = testMatches;
    }

    public ReElection getReElection() {
        return reElection;
    }

    public void setReElection(ReElection reElection) {
        this.reElection = reElection;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUrlSource() {
        return urlSource;
    }

    public void setUrlSource(String urlSource) {
        this.urlSource = urlSource;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public Integer getInvitedClubs() {
        return invitedClubs;
    }

    public void setInvitedClubs(Integer invitedClubs) {
        this.invitedClubs = invitedClubs;
    }

    public Integer getParticipantClubs() {
        return participantClubs;
    }

    public void setParticipantClubs(Integer participantClubs) {
        this.participantClubs = participantClubs;
    }

    public Integer getMatchesPlayed() {
        return matchesPlayed;
    }

    public void setMatchesPlayed(Integer matchesPlayed) {
        this.matchesPlayed = matchesPlayed;
    }

    public Integer getGoalsScored() {
        return goalsScored;
    }

    public void setGoalsScored(Integer goalsScored) {
        this.goalsScored = goalsScored;
    }

    public Long getChampionsId() {
        return championsId;
    }

    public void setChampionsId(Long championsId) {
        this.championsId = championsId;
    }

    public Long getRunnersUpId() {
        return runnersUpId;
    }

    public void setRunnersUpId(Long runnersUpId) {
        this.runnersUpId = runnersUpId;
    }

    public List<Long> getParticipantClubsIds() {
        return participantClubsIds;
    }

    public void setParticipantClubsIds(List<Long> participantClubsIds) {
        this.participantClubsIds = participantClubsIds;
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    public List<LeagueStandingRow> getFinalStandings() {
        if (finalStandings == null) {
            finalStandings = new ArrayList<>();
        }
        return finalStandings;
    }

    public void setFinalStandings(List<LeagueStandingRow> finalStandings) {
        this.finalStandings = finalStandings;
    }

    public Integer getDrawnRounds() {
        return drawnRounds;
    }

    public void setDrawnRounds(Integer drawnRounds) {
        this.drawnRounds = drawnRounds;
    }

    /** True when the cup is drawn round by round (P2-14): later ties get their clubs at their round's draw */
    public boolean isOpenDraw() {
        return drawnRounds != null;
    }

    public List<Long> getDrawPool() {
        if (drawPool == null) {
            drawPool = new ArrayList<>();
        }
        return drawPool;
    }

    public void setDrawPool(List<Long> drawPool) {
        this.drawPool = drawPool;
    }

    public List<Long> getExemptClubsIds() {
        if (exemptClubsIds == null) {
            exemptClubsIds = new ArrayList<>();
        }
        return exemptClubsIds;
    }

    public void setExemptClubsIds(List<Long> exemptClubsIds) {
        this.exemptClubsIds = exemptClubsIds;
    }

    /** @return the qualifying rounds before the first round proper (0 when none) */
    public int getQualifyingRounds() {
        return qualifyingRounds == null ? 0 : qualifyingRounds;
    }

    public void setQualifyingRounds(Integer qualifyingRounds) {
        this.qualifyingRounds = qualifyingRounds;
    }
}
