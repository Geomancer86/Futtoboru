package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Player Contract v1.0
 * 
 * Comprehensive contract system supporting multiple contract types,
 * bonuses, clauses, and negotiable terms.
 * 
 * Based on research from Football Manager, FIFA Manager, Championship Manager,
 * and historical 1888-89 data.
 * 
 * @author Geomancer86
 */
public class PlayerContract implements Serializable {

    private static final long serialVersionUID = 1L;
    
    // ========================================
    // BASIC INFORMATION
    // ========================================
    private Long id;
    private Long playerId;
    private Long clubId;
    private Integer contractType; // AMATEUR, SEMI_PRO, PROFESSIONAL, etc.
    
    // ========================================
    // CONTRACT TERMS
    // ========================================
    private LocalDateTime startDate;
    private LocalDateTime endDate; // null for indefinite
    private Integer contractLengthMonths; // null for indefinite
    
    // ========================================
    // FINANCIAL TERMS
    // ========================================
    private BigDecimal weeklyWage = BigDecimal.ZERO;
    /** SQD-02: when his wage was last raised (better terms), or null. Optional in saves. */
    private LocalDateTime termsRaised;
    private LocalDateTime proApproach;
    private LocalDateTime turnedPaid;
    /** SQD-03: the club lists him as open to offers (the circular); null or false = not listed. Optional in saves. */
    private Boolean openToOffers;
    private BigDecimal signingBonus = BigDecimal.ZERO;
    private BigDecimal loyaltyBonus = BigDecimal.ZERO;
    private BigDecimal agentFee = BigDecimal.ZERO;
    
    // ========================================
    // PERFORMANCE BONUSES (per occurrence)
    // ========================================
    private BigDecimal appearanceFee = BigDecimal.ZERO;
    private BigDecimal unusedSubstituteFee = BigDecimal.ZERO;
    private BigDecimal goalBonus = BigDecimal.ZERO;
    private BigDecimal assistBonus = BigDecimal.ZERO;
    private BigDecimal cleanSheetBonus = BigDecimal.ZERO;
    private BigDecimal manOfTheMatchBonus = BigDecimal.ZERO;
    
    // ========================================
    // ACHIEVEMENT BONUSES (one-time)
    // ========================================
    private BigDecimal leagueWinBonus = BigDecimal.ZERO;
    private BigDecimal leagueRunnerUpBonus = BigDecimal.ZERO;
    private BigDecimal cupWinBonus = BigDecimal.ZERO;
    private BigDecimal cupRunnerUpBonus = BigDecimal.ZERO;
    private BigDecimal promotionBonus = BigDecimal.ZERO;
    private BigDecimal relegationWageDrop = BigDecimal.ZERO; // Percentage (0-100)
    
    // ========================================
    // STANDING BONUSES
    // ========================================
    private BigDecimal top3FinishBonus = BigDecimal.ZERO;
    private BigDecimal topHalfFinishBonus = BigDecimal.ZERO;
    private BigDecimal avoidRelegationBonus = BigDecimal.ZERO;
    
    // ========================================
    // SEASONAL PERFORMANCE BONUSES
    // ========================================
    private BigDecimal topGoalscorerBonus = BigDecimal.ZERO;
    private BigDecimal mostAssistsBonus = BigDecimal.ZERO;
    private BigDecimal playerOfTheYearBonus = BigDecimal.ZERO;
    private BigDecimal mostCleanSheetsBonus = BigDecimal.ZERO;
    
    // ========================================
    // BEHAVIOR BONUSES
    // ========================================
    private BigDecimal goodConductBonus = BigDecimal.ZERO; // No cards/disciplinary issues
    private BigDecimal gentlemanBonus = BigDecimal.ZERO; // Fair play, sportsmanship
    private BigDecimal partnershipBonus = BigDecimal.ZERO; // Team chemistry, assists to specific players
    
    // ========================================
    // CONTRACT CLAUSES
    // ========================================
    private BigDecimal minimumFeeRelease = null; // null = no clause
    private BigDecimal relegationReleaseFee = null;
    private BigDecimal promotionReleaseFee = null;
    private BigDecimal sellOnFeePercentage = null; // 0-100
    private Boolean hasExtensionOption = false;
    private Integer extensionOptionMonths = null;
    
    // ========================================
    // CONTRACT STATUS
    // ========================================
    private Boolean isActive = true;
    private Boolean isNegotiating = false;
    private LocalDateTime lastNegotiationDate = null;
    
    // ========================================
    // HISTORICAL TRACKING
    // ========================================
    private BigDecimal totalWagesPaid = BigDecimal.ZERO;
    private BigDecimal totalBonusesPaid = BigDecimal.ZERO;
    private Integer appearances = 0;
    private Integer goals = 0;
    private Integer assists = 0;
    private Integer cleanSheets = 0;

    // ========================================
    // G-04: ONE-SEASON ENGAGEMENT (all optional in saves: an older save derives them on load)
    // ========================================
    /** The season the engagement is for (1888 = 1888-89); it ends on 30 April of the next year */
    private Integer season;
    /** Weekly pay in the close season (May-August); zero = no summer pay */
    private BigDecimal summerWage = BigDecimal.ZERO;
    /** ECO88-01: the wage he signed for at the career's start (his ask while that engagement runs), or null */
    private BigDecimal signedAsk;
    /** ECO88-01: the last season of the engagement {@link #signedAsk} was signed for */
    private Integer signedAskSeason;
    /** An amateur's weekly expenses in the playing season (fares, loss of time); amateurs take no wage */
    private BigDecimal weeklyExpenses = BigDecimal.ZERO;
    /** R-07: the job found for him (an occupation id of {@code Signings.JOBS}), or null */
    private String jobFound;
    /** R-07: the weekly wage of that job (paid by his employer, not the club) */
    private BigDecimal jobWage;
    /**
     * TRF-04: the last season of a multi-season engagement (1965 = 1965-66); null = {@link #season} (one season, every
     * save made before TRF-04). {@code season} stays the season running: the rollover moves it on while seasons remain.
     */
    private Integer lastSeason;
    /** TRF-04: the seasons the engagement was signed for (null = 1, older saves) */
    private Integer termSeasons;
    /** TRF-04: the seasons offered at the retained list (null = the era's term for him) */
    private Integer offeredSeasons;

    /** The retained list: the club's decision for next season (null = not decided yet) */
    public enum Retain { RETAINED, NOT_RETAINED }

    /** A man's answer to the terms offered for next season */
    public enum Answer { ACCEPTED, DECLINED }

    private Retain retain;
    /** Terms offered for next season (the weekly wage, the summer pay) */
    private BigDecimal offeredWage;
    private BigDecimal offeredSummerWage;
    /** When the terms were sent to the man (null = not sent yet); he answers the next day */
    private LocalDateTime offerSentDate;
    private Answer answer;
    /** How many times terms were sent (each answer is its own seeded draw) */
    private Integer offers = 0;
    /** RET-01: why he declined the terms ({@code ContractTerms.REFUSED_*}; null otherwise; optional in saves) */
    private String refusalReason;
    /** RET-02e: the shillings a week more he said he wants when he declined for money (null otherwise; optional) */
    private Integer refusalShillings;
    /** RET-02f: the club whose terms he has, when another club's approach was why he declined (null otherwise) */
    private String refusalClub;
    /**
     * TRF-05 (Eastham 1963): put on the transfer list at the retained list: held on his present terms until sold, open
     * to offers (null = not listed; optional in saves)
     */
    private Boolean transferListed;
    /**
     * TRF-07: while he is on loan, the club that lent him (his engagement travels with him to the borrower, who pays
     * his wage, and comes back at the season's end); null when he is at his own club. Optional in saves.
     */
    private Long loanFrom;
    /** TRF-05: the fee his club asks for a listed man, in pence (null = none) */
    private Integer listedFeePence;
    /** TRF-05: the day the tribunal hears his appeal against the fee (null = no appeal) */
    private LocalDateTime appealHearing;
    /** TRF-05: the fee the tribunal fixed, in pence (null = not heard yet); a rival's fee for him is this one */
    private Integer tribunalFeePence;
    /** GP-01a: his club's "will not sell" holds until this day (null = none). Optional in saves. */
    private LocalDateTime notForSaleUntil;
    /** GP-01a: the reason of the held answer (AskingPrice.Refusal name). Optional in saves. */
    private String notForSaleWhy;

    // ========================================
    // CONSTRUCTORS
    // ========================================
    public PlayerContract() {
    }
    
    public PlayerContract(Long playerId, Long clubId, Integer contractType) {
        this.playerId = playerId;
        this.clubId = clubId;
        this.contractType = contractType;
        this.startDate = LocalDateTime.now();
    }
    
    // ========================================
    // CALCULATION METHODS
    // ========================================
    
    /**
     * Calculate weekly cost (base wage only)
     * Does not include bonuses (calculated separately)
     */
    public BigDecimal calculateWeeklyCost() {
        return weeklyWage != null ? weeklyWage : BigDecimal.ZERO;
    }
    
    /**
     * Estimate total contract value
     * Includes wages, signing bonus, loyalty bonus
     * Does not include performance bonuses (variable)
     */
    public BigDecimal calculateTotalValue() {
        BigDecimal total = BigDecimal.ZERO;
        
        // Base wages
        if (contractLengthMonths != null && weeklyWage != null) {
            // Approximate: months * 4.33 weeks per month
            BigDecimal totalWages = weeklyWage.multiply(BigDecimal.valueOf(contractLengthMonths * 4.33));
            total = total.add(totalWages);
        }
        
        // Signing bonus
        if (signingBonus != null) {
            total = total.add(signingBonus);
        }
        
        // Loyalty bonus
        if (loyaltyBonus != null) {
            total = total.add(loyaltyBonus);
        }
        
        return total;
    }
    
    /**
     * Check if contract is expired
     */
    public boolean isExpired(LocalDateTime currentDate) {
        if (endDate == null) {
            return false; // Indefinite contract
        }
        return currentDate.isAfter(endDate);
    }
    
    /**
     * Check if contract is expiring soon
     */
    public boolean isExpiringSoon(LocalDateTime currentDate, int monthsWarning) {
        if (endDate == null) {
            return false; // Indefinite contract
        }
        LocalDateTime warningDate = endDate.minusMonths(monthsWarning);
        return currentDate.isAfter(warningDate) && !isExpired(currentDate);
    }
    
    /**
     * Get remaining contract length in months
     */
    public Integer getRemainingMonths(LocalDateTime currentDate) {
        if (endDate == null) {
            return null; // Indefinite
        }
        if (currentDate.isAfter(endDate)) {
            return 0; // Expired
        }
        long months = java.time.temporal.ChronoUnit.MONTHS.between(currentDate, endDate);
        return (int) months;
    }
    
    // ========================================
    // GETTERS AND SETTERS
    // ========================================
    
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public Integer getContractType() {
        return contractType;
    }

    public void setContractType(Integer contractType) {
        this.contractType = contractType;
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

    public Integer getContractLengthMonths() {
        return contractLengthMonths;
    }

    public void setContractLengthMonths(Integer contractLengthMonths) {
        this.contractLengthMonths = contractLengthMonths;
    }

    public BigDecimal getWeeklyWage() {
        return weeklyWage != null ? weeklyWage : BigDecimal.ZERO;
    }

    public void setWeeklyWage(BigDecimal weeklyWage) {
        this.weeklyWage = weeklyWage;
    }

    public BigDecimal getSigningBonus() {
        return signingBonus != null ? signingBonus : BigDecimal.ZERO;
    }

    public void setSigningBonus(BigDecimal signingBonus) {
        this.signingBonus = signingBonus;
    }

    public BigDecimal getLoyaltyBonus() {
        return loyaltyBonus != null ? loyaltyBonus : BigDecimal.ZERO;
    }

    public void setLoyaltyBonus(BigDecimal loyaltyBonus) {
        this.loyaltyBonus = loyaltyBonus;
    }

    public BigDecimal getAgentFee() {
        return agentFee != null ? agentFee : BigDecimal.ZERO;
    }

    public void setAgentFee(BigDecimal agentFee) {
        this.agentFee = agentFee;
    }

    public BigDecimal getAppearanceFee() {
        return appearanceFee != null ? appearanceFee : BigDecimal.ZERO;
    }

    public void setAppearanceFee(BigDecimal appearanceFee) {
        this.appearanceFee = appearanceFee;
    }

    public BigDecimal getUnusedSubstituteFee() {
        return unusedSubstituteFee != null ? unusedSubstituteFee : BigDecimal.ZERO;
    }

    public void setUnusedSubstituteFee(BigDecimal unusedSubstituteFee) {
        this.unusedSubstituteFee = unusedSubstituteFee;
    }

    public BigDecimal getGoalBonus() {
        return goalBonus != null ? goalBonus : BigDecimal.ZERO;
    }

    public void setGoalBonus(BigDecimal goalBonus) {
        this.goalBonus = goalBonus;
    }

    public BigDecimal getAssistBonus() {
        return assistBonus != null ? assistBonus : BigDecimal.ZERO;
    }

    public void setAssistBonus(BigDecimal assistBonus) {
        this.assistBonus = assistBonus;
    }

    public BigDecimal getCleanSheetBonus() {
        return cleanSheetBonus != null ? cleanSheetBonus : BigDecimal.ZERO;
    }

    public void setCleanSheetBonus(BigDecimal cleanSheetBonus) {
        this.cleanSheetBonus = cleanSheetBonus;
    }

    public BigDecimal getManOfTheMatchBonus() {
        return manOfTheMatchBonus != null ? manOfTheMatchBonus : BigDecimal.ZERO;
    }

    public void setManOfTheMatchBonus(BigDecimal manOfTheMatchBonus) {
        this.manOfTheMatchBonus = manOfTheMatchBonus;
    }

    public BigDecimal getLeagueWinBonus() {
        return leagueWinBonus != null ? leagueWinBonus : BigDecimal.ZERO;
    }

    public void setLeagueWinBonus(BigDecimal leagueWinBonus) {
        this.leagueWinBonus = leagueWinBonus;
    }

    public BigDecimal getLeagueRunnerUpBonus() {
        return leagueRunnerUpBonus != null ? leagueRunnerUpBonus : BigDecimal.ZERO;
    }

    public void setLeagueRunnerUpBonus(BigDecimal leagueRunnerUpBonus) {
        this.leagueRunnerUpBonus = leagueRunnerUpBonus;
    }

    public BigDecimal getCupWinBonus() {
        return cupWinBonus != null ? cupWinBonus : BigDecimal.ZERO;
    }

    public void setCupWinBonus(BigDecimal cupWinBonus) {
        this.cupWinBonus = cupWinBonus;
    }

    public BigDecimal getCupRunnerUpBonus() {
        return cupRunnerUpBonus != null ? cupRunnerUpBonus : BigDecimal.ZERO;
    }

    public void setCupRunnerUpBonus(BigDecimal cupRunnerUpBonus) {
        this.cupRunnerUpBonus = cupRunnerUpBonus;
    }

    public BigDecimal getPromotionBonus() {
        return promotionBonus != null ? promotionBonus : BigDecimal.ZERO;
    }

    public void setPromotionBonus(BigDecimal promotionBonus) {
        this.promotionBonus = promotionBonus;
    }

    public BigDecimal getRelegationWageDrop() {
        return relegationWageDrop != null ? relegationWageDrop : BigDecimal.ZERO;
    }

    public void setRelegationWageDrop(BigDecimal relegationWageDrop) {
        this.relegationWageDrop = relegationWageDrop;
    }

    public BigDecimal getTop3FinishBonus() {
        return top3FinishBonus != null ? top3FinishBonus : BigDecimal.ZERO;
    }

    public void setTop3FinishBonus(BigDecimal top3FinishBonus) {
        this.top3FinishBonus = top3FinishBonus;
    }

    public BigDecimal getTopHalfFinishBonus() {
        return topHalfFinishBonus != null ? topHalfFinishBonus : BigDecimal.ZERO;
    }

    public void setTopHalfFinishBonus(BigDecimal topHalfFinishBonus) {
        this.topHalfFinishBonus = topHalfFinishBonus;
    }

    public BigDecimal getAvoidRelegationBonus() {
        return avoidRelegationBonus != null ? avoidRelegationBonus : BigDecimal.ZERO;
    }

    public void setAvoidRelegationBonus(BigDecimal avoidRelegationBonus) {
        this.avoidRelegationBonus = avoidRelegationBonus;
    }

    public BigDecimal getTopGoalscorerBonus() {
        return topGoalscorerBonus != null ? topGoalscorerBonus : BigDecimal.ZERO;
    }

    public void setTopGoalscorerBonus(BigDecimal topGoalscorerBonus) {
        this.topGoalscorerBonus = topGoalscorerBonus;
    }

    public BigDecimal getMostAssistsBonus() {
        return mostAssistsBonus != null ? mostAssistsBonus : BigDecimal.ZERO;
    }

    public void setMostAssistsBonus(BigDecimal mostAssistsBonus) {
        this.mostAssistsBonus = mostAssistsBonus;
    }

    public BigDecimal getPlayerOfTheYearBonus() {
        return playerOfTheYearBonus != null ? playerOfTheYearBonus : BigDecimal.ZERO;
    }

    public void setPlayerOfTheYearBonus(BigDecimal playerOfTheYearBonus) {
        this.playerOfTheYearBonus = playerOfTheYearBonus;
    }

    public BigDecimal getMostCleanSheetsBonus() {
        return mostCleanSheetsBonus != null ? mostCleanSheetsBonus : BigDecimal.ZERO;
    }

    public void setMostCleanSheetsBonus(BigDecimal mostCleanSheetsBonus) {
        this.mostCleanSheetsBonus = mostCleanSheetsBonus;
    }

    public BigDecimal getGoodConductBonus() {
        return goodConductBonus != null ? goodConductBonus : BigDecimal.ZERO;
    }

    public void setGoodConductBonus(BigDecimal goodConductBonus) {
        this.goodConductBonus = goodConductBonus;
    }

    public BigDecimal getGentlemanBonus() {
        return gentlemanBonus != null ? gentlemanBonus : BigDecimal.ZERO;
    }

    public void setGentlemanBonus(BigDecimal gentlemanBonus) {
        this.gentlemanBonus = gentlemanBonus;
    }

    public BigDecimal getPartnershipBonus() {
        return partnershipBonus != null ? partnershipBonus : BigDecimal.ZERO;
    }

    public void setPartnershipBonus(BigDecimal partnershipBonus) {
        this.partnershipBonus = partnershipBonus;
    }

    public BigDecimal getMinimumFeeRelease() {
        return minimumFeeRelease;
    }

    public void setMinimumFeeRelease(BigDecimal minimumFeeRelease) {
        this.minimumFeeRelease = minimumFeeRelease;
    }

    public BigDecimal getRelegationReleaseFee() {
        return relegationReleaseFee;
    }

    public void setRelegationReleaseFee(BigDecimal relegationReleaseFee) {
        this.relegationReleaseFee = relegationReleaseFee;
    }

    public BigDecimal getPromotionReleaseFee() {
        return promotionReleaseFee;
    }

    public void setPromotionReleaseFee(BigDecimal promotionReleaseFee) {
        this.promotionReleaseFee = promotionReleaseFee;
    }

    public BigDecimal getSellOnFeePercentage() {
        return sellOnFeePercentage;
    }

    public void setSellOnFeePercentage(BigDecimal sellOnFeePercentage) {
        this.sellOnFeePercentage = sellOnFeePercentage;
    }

    public Boolean getHasExtensionOption() {
        return hasExtensionOption != null ? hasExtensionOption : false;
    }

    public void setHasExtensionOption(Boolean hasExtensionOption) {
        this.hasExtensionOption = hasExtensionOption;
    }

    public Integer getExtensionOptionMonths() {
        return extensionOptionMonths;
    }

    public void setExtensionOptionMonths(Integer extensionOptionMonths) {
        this.extensionOptionMonths = extensionOptionMonths;
    }

    public Boolean getIsActive() {
        return isActive != null ? isActive : true;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Boolean getIsNegotiating() {
        return isNegotiating != null ? isNegotiating : false;
    }

    public void setIsNegotiating(Boolean isNegotiating) {
        this.isNegotiating = isNegotiating;
    }

    public LocalDateTime getLastNegotiationDate() {
        return lastNegotiationDate;
    }

    public void setLastNegotiationDate(LocalDateTime lastNegotiationDate) {
        this.lastNegotiationDate = lastNegotiationDate;
    }

    public BigDecimal getTotalWagesPaid() {
        return totalWagesPaid != null ? totalWagesPaid : BigDecimal.ZERO;
    }

    public void setTotalWagesPaid(BigDecimal totalWagesPaid) {
        this.totalWagesPaid = totalWagesPaid;
    }

    public BigDecimal getTotalBonusesPaid() {
        return totalBonusesPaid != null ? totalBonusesPaid : BigDecimal.ZERO;
    }

    public void setTotalBonusesPaid(BigDecimal totalBonusesPaid) {
        this.totalBonusesPaid = totalBonusesPaid;
    }

    public Integer getAppearances() {
        return appearances != null ? appearances : 0;
    }

    public void setAppearances(Integer appearances) {
        this.appearances = appearances;
    }

    public Integer getGoals() {
        return goals != null ? goals : 0;
    }

    public void setGoals(Integer goals) {
        this.goals = goals;
    }

    public Integer getAssists() {
        return assists != null ? assists : 0;
    }

    public void setAssists(Integer assists) {
        this.assists = assists;
    }

    public Integer getCleanSheets() {
        return cleanSheets != null ? cleanSheets : 0;
    }

    public void setCleanSheets(Integer cleanSheets) {
        this.cleanSheets = cleanSheets;
    }

    /**
     * ECO88-01: the ask he signed his start terms on, while that engagement runs (its last season not past and not
     * renewed: a new engagement moves {@link #getLastSeason()}); null otherwise, and in saves made before it.
     */
    public BigDecimal signedAskOn(int season) {
        if (signedAsk == null || signedAskSeason == null || season > signedAskSeason
                || !signedAskSeason.equals(getLastSeason())) {
            return null;
        }
        return signedAsk;
    }

    /** ECO88-01: records the wage he signed for at the start as his ask for this engagement */
    public void signAsk(BigDecimal ask) {
        this.signedAsk = ask;
        this.signedAskSeason = getLastSeason();
    }

    /** @return the season the engagement is for (1888 = 1888-89), or null in a save made before G-04 */
    public Integer getSeason() {
        return season;
    }

    public void setSeason(Integer season) {
        this.season = season;
    }

    /** @return TRF-04: the last season of the engagement (its {@link #getSeason()} for a one-season one) */
    public Integer getLastSeason() {
        return lastSeason != null ? lastSeason : season;
    }

    public void setLastSeason(Integer lastSeason) {
        this.lastSeason = lastSeason;
    }

    /** @return TRF-04: the seasons he signed for (1 for a one-season engagement and for saves before TRF-04) */
    public int getTermSeasons() {
        return termSeasons != null && termSeasons > 0 ? termSeasons : 1;
    }

    public void setTermSeasons(Integer termSeasons) {
        this.termSeasons = termSeasons;
    }

    public Integer getOfferedSeasons() {
        return offeredSeasons;
    }

    public void setOfferedSeasons(Integer offeredSeasons) {
        this.offeredSeasons = offeredSeasons;
    }

    /** @return TRF-04: the seasons left counting {@code running} (1 in the last; 1 without a season) */
    public int seasonsLeft(int running) {
        Integer last = getLastSeason();
        return last == null ? 1 : Math.max(1, last - running + 1);
    }

    /** @return TRF-04: true when the engagement ends with {@code season} (its last season, or earlier) */
    public boolean endsWith(int season) {
        Integer last = getLastSeason();
        return last == null || last <= season;
    }

    public BigDecimal getSummerWage() {
        return summerWage != null ? summerWage : BigDecimal.ZERO;
    }

    public void setSummerWage(BigDecimal summerWage) {
        this.summerWage = summerWage;
    }

    /** @return true when the man is paid in the close season */
    public boolean hasSummerPay() {
        return getSummerWage().signum() > 0;
    }

    public BigDecimal getWeeklyExpenses() {
        return weeklyExpenses != null ? weeklyExpenses : BigDecimal.ZERO;
    }

    public void setWeeklyExpenses(BigDecimal weeklyExpenses) {
        this.weeklyExpenses = weeklyExpenses;
    }

    public String getJobFound() {
        return jobFound;
    }

    public void setJobFound(String jobFound) {
        this.jobFound = jobFound;
    }

    public BigDecimal getJobWage() {
        return jobWage != null ? jobWage : BigDecimal.ZERO;
    }

    public void setJobWage(BigDecimal jobWage) {
        this.jobWage = jobWage;
    }

    /** @return true for an amateur (no wage, expenses only) */
    public boolean isAmateur() {
        return contractType != null && contractType == ContractType.AMATEUR;
    }

    public Retain getRetain() {
        return retain;
    }

    public void setRetain(Retain retain) {
        this.retain = retain;
    }

    public BigDecimal getOfferedWage() {
        return offeredWage;
    }

    public void setOfferedWage(BigDecimal offeredWage) {
        this.offeredWage = offeredWage;
    }

    public BigDecimal getOfferedSummerWage() {
        return offeredSummerWage;
    }

    public void setOfferedSummerWage(BigDecimal offeredSummerWage) {
        this.offeredSummerWage = offeredSummerWage;
    }

    public LocalDateTime getOfferSentDate() {
        return offerSentDate;
    }

    public void setOfferSentDate(LocalDateTime offerSentDate) {
        this.offerSentDate = offerSentDate;
    }

    public Answer getAnswer() {
        return answer;
    }

    public void setAnswer(Answer answer) {
        this.answer = answer;
    }

    public String getRefusalReason() {
        return refusalReason;
    }

    public void setRefusalReason(String refusalReason) {
        this.refusalReason = refusalReason;
    }

    /** @return RET-02e: the shillings a week more he wants (a money refusal), or null */
    public Integer getRefusalShillings() {
        return refusalShillings;
    }

    public void setRefusalShillings(Integer refusalShillings) {
        this.refusalShillings = refusalShillings;
    }

    /** @return RET-02f: the name of the club whose terms he has (an approach was why he declined), or null */
    public String getRefusalClub() {
        return refusalClub;
    }

    public void setRefusalClub(String refusalClub) {
        this.refusalClub = refusalClub;
    }

    public int getOffers() {
        return offers != null ? offers : 0;
    }

    public void setOffers(Integer offers) {
        this.offers = offers;
    }

    /** Clears the retained-list marks (a new engagement starts without them) */
    public void clearRetainedList() {
        retain = null;
        transferListed = null; // TRF-05
        offeredWage = null;
        offeredSummerWage = null;
        offerSentDate = null;
        answer = null;
        offers = 0;
        refusalReason = null;
        refusalShillings = null;
        refusalClub = null;
        offeredSeasons = null;
    }

    /** TRF-07: the club that lent him, or null when he is not on loan. */
    public Long getLoanFrom() {
        return loanFrom;
    }

    public void setLoanFrom(Long loanFrom) {
        this.loanFrom = loanFrom;
    }

    /** TRF-07: true while he is on loan from another club. */
    public boolean isOnLoan() {
        return loanFrom != null;
    }

    public boolean isTransferListed() {
        return Boolean.TRUE.equals(transferListed);
    }

    public void setTransferListed(boolean listed) {
        this.transferListed = listed ? Boolean.TRUE : null;
    }

    public Integer getListedFeePence() {
        return listedFeePence;
    }

    public void setListedFeePence(Integer listedFeePence) {
        this.listedFeePence = listedFeePence;
    }

    public LocalDateTime getAppealHearing() {
        return appealHearing;
    }

    public void setAppealHearing(LocalDateTime appealHearing) {
        this.appealHearing = appealHearing;
    }

    public Integer getTribunalFeePence() {
        return tribunalFeePence;
    }

    public void setTribunalFeePence(Integer tribunalFeePence) {
        this.tribunalFeePence = tribunalFeePence;
    }

    /** GP-01a: until this day his club's "will not sell" stands, whatever changes (null = no answer held) */
    public LocalDateTime getNotForSaleUntil() {
        return notForSaleUntil;
    }

    /** GP-01a: the reason of the held "will not sell" (an AskingPrice reason name), or null */
    public String getNotForSaleWhy() {
        return notForSaleWhy;
    }

    /** GP-01a: holds his club's "will not sell" until {@code until} for {@code why}; null clears it */
    public void holdNotForSale(LocalDateTime until, String why) {
        this.notForSaleUntil = until;
        this.notForSaleWhy = until == null ? null : why;
    }

    public boolean isOpenToOffers() {
        return Boolean.TRUE.equals(openToOffers);
    }

    public void setOpenToOffers(boolean openToOffers) {
        this.openToOffers = openToOffers ? Boolean.TRUE : null;
    }

    /** AMATEUR-PRO: when paid terms were last put to this amateur, or null. Optional in saves. */
    public LocalDateTime getProApproach() {
        return proApproach;
    }

    public void setProApproach(LocalDateTime proApproach) {
        this.proApproach = proApproach;
    }

    /** AMATEUR-PRO: when he turned from amateur to paid terms, or null. Optional in saves. */
    public LocalDateTime getTurnedPaid() {
        return turnedPaid;
    }

    public void setTurnedPaid(LocalDateTime turnedPaid) {
        this.turnedPaid = turnedPaid;
    }

    public LocalDateTime getTermsRaised() {
        return termsRaised;
    }

    public void setTermsRaised(LocalDateTime termsRaised) {
        this.termsRaised = termsRaised;
    }
}
