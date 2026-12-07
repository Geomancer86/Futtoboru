package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Match Income v1
 * 
 * Tracks income generated from a specific match.
 * This is separate from the Match object to allow detailed tracking
 * and historical analysis.
 * 
 * @author Geomancer86
 */
public class MatchIncome implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long matchId;
    private Long clubId; // Home club (the one receiving income)
    private BigDecimal ticketRevenue;
    private Integer attendance;
    private LocalDateTime matchDate;
    private Integer matchType; // Match.FRIENDLY_MATCH, Match.LEAGUE_MATCH, Match.CUP_MATCH
    
    // Additional revenue sources (future expansion)
    private BigDecimal hospitalityRevenue = BigDecimal.ZERO;
    private BigDecimal merchandiseRevenue = BigDecimal.ZERO;
    
    /** G-13: a friendly's guarantee: paid to the visitors (positive) or by the home club (negative). */
    private BigDecimal guarantee = BigDecimal.ZERO;
    /** ECO-12: the league's levy paid off the gate (home club, book money); see {@link #getLeagueLevy()}. */
    private BigDecimal leagueLevy;
    /** ECO-12: the visitors' share, paid (negative) or received (positive), book money. */
    private BigDecimal visitorsShare;
    /** CONT-14: the organiser's levy off a continental gate (home club, book money), a record only. */
    private BigDecimal organiserLevy;
    /** CONT-14: the competition the gate was taken in (a continental cup), for the ledger line; null otherwise. */
    private String competitionName;
    /** CONT-14: the money of the ground when a share came from a gate taken in another money, else null. */
    private String gateCurrency;
    /** CONT-14: that share in the ground's money ({@link #gateCurrency}), a record only. */
    private BigDecimal gateAmount;

    // Constructors
    public MatchIncome() {
    }
    
    public MatchIncome(Long matchId, Long clubId, BigDecimal ticketRevenue, 
                      Integer attendance, LocalDateTime matchDate, Integer matchType) {
        this.matchId = matchId;
        this.clubId = clubId;
        this.ticketRevenue = ticketRevenue;
        this.attendance = attendance;
        this.matchDate = matchDate;
        this.matchType = matchType;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public BigDecimal getTicketRevenue() {
        return ticketRevenue != null ? ticketRevenue : BigDecimal.ZERO;
    }

    public void setTicketRevenue(BigDecimal ticketRevenue) {
        this.ticketRevenue = ticketRevenue;
    }

    public Integer getAttendance() {
        return attendance;
    }

    public void setAttendance(Integer attendance) {
        this.attendance = attendance;
    }

    public LocalDateTime getMatchDate() {
        return matchDate;
    }

    public void setMatchDate(LocalDateTime matchDate) {
        this.matchDate = matchDate;
    }

    public Integer getMatchType() {
        return matchType;
    }

    public void setMatchType(Integer matchType) {
        this.matchType = matchType;
    }

    public BigDecimal getHospitalityRevenue() {
        return hospitalityRevenue != null ? hospitalityRevenue : BigDecimal.ZERO;
    }

    public void setHospitalityRevenue(BigDecimal hospitalityRevenue) {
        this.hospitalityRevenue = hospitalityRevenue;
    }

    public BigDecimal getMerchandiseRevenue() {
        return merchandiseRevenue != null ? merchandiseRevenue : BigDecimal.ZERO;
    }

    public void setMerchandiseRevenue(BigDecimal merchandiseRevenue) {
        this.merchandiseRevenue = merchandiseRevenue;
    }
    
    /**
     * Get total revenue from all sources
     */
    public BigDecimal getTotalRevenue() {
        return getTicketRevenue()
            .add(getHospitalityRevenue())
            .add(getMerchandiseRevenue())
            .add(getGuarantee());
    }

    /** G-13: received as visitors (positive) or paid as the home club (negative); zero for most matches. */
    public BigDecimal getGuarantee() {
        return guarantee != null ? guarantee : BigDecimal.ZERO;
    }

    public void setGuarantee(BigDecimal guarantee) {
        this.guarantee = guarantee;
    }

    /** ECO-12: the league's levy the home club paid off this gate (book money; a record, already out of ticketRevenue). */
    public BigDecimal getLeagueLevy() {
        return leagueLevy != null ? leagueLevy : BigDecimal.ZERO;
    }

    public void setLeagueLevy(BigDecimal leagueLevy) {
        this.leagueLevy = leagueLevy;
    }

    /**
     * ECO-12: the visitors' share of this gate (book money): paid by the home club (negative, already out of its
     * ticketRevenue) or received by the visitors (positive, already in their ticketRevenue). A record only.
     */
    public BigDecimal getVisitorsShare() {
        return visitorsShare != null ? visitorsShare : BigDecimal.ZERO;
    }

    public void setVisitorsShare(BigDecimal visitorsShare) {
        this.visitorsShare = visitorsShare;
    }

    public BigDecimal getOrganiserLevy() {
        return organiserLevy != null ? organiserLevy : BigDecimal.ZERO;
    }

    public void setOrganiserLevy(BigDecimal organiserLevy) {
        this.organiserLevy = organiserLevy;
    }

    public String getCompetitionName() {
        return competitionName;
    }

    public void setCompetitionName(String competitionName) {
        this.competitionName = competitionName;
    }

    public String getGateCurrency() {
        return gateCurrency;
    }

    public void setGateCurrency(String gateCurrency) {
        this.gateCurrency = gateCurrency;
    }

    public BigDecimal getGateAmount() {
        return gateAmount != null ? gateAmount : BigDecimal.ZERO;
    }

    public void setGateAmount(BigDecimal gateAmount) {
        this.gateAmount = gateAmount;
    }
}
