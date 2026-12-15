package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.Log;

/**
 * Club v1
 * 
 * @author Geomancer86
 */
public class Club implements Serializable {

    private static final long serialVersionUID = -2626184195364944334L;

    private Long id;


    // stable data id from the game data (P2-4, D11); null for objects made during play
    private String dataId;
    
    /**
     * Club Official Names
     * 
     * TODO: club nicknames need to be temporal/script based
     */
    private String name;
    private String fullName;
    private String shortName;
    private String initials;
    private String urlSource;
    
    /**
     * Foundation Date
     */
    private Integer year;
    private Integer month;
    private Integer day;
    
    /**
     * Club City
     */
    private Country country;
    private State state;
    private City city;
    private Place place;
    /** W65-15 (Q2): the states the club played for by date when its successor rule is ambiguous (null = none) */
    private List<StateSpan> stateHistory;

    /**
     * Club Ground
     */
    private Stadium stadium;
    
    /**
     * Current Club League/Division (might be null if there is not a league)
     */
    private League currentLeague;
    
    /**
     * TODO WIP
     * 
     * Players At Club
     * 
     * This doesn't indicate a true relation as there is no contracts yet
     */
    private List<Player> players = new ArrayList<>();

    /**
     * G-01: the standing team sheet (XI, shape, style, captain). The player edits his club's; an AI club's is the
     * sheet of its last match. Null until first needed ({@code engine.team.TeamSheets#standing}); optional in saves.
     */
    private TeamSheet teamSheet;

    /**
     * RES-01: the player's own second-eleven sheet for Saturday reserve matches; null = the committee picks it
     * ({@code engine.team.SecondEleven}). AI clubs leave it null. Optional in saves.
     */
    private TeamSheet secondSheet;

    /**
     * TAC-01: the club's tactic library (named tactics, {@code engine.tactics.TacticLibrary}); empty until the club
     * keeps one (an old save gets its sheet's tactic by migration). Optional in saves.
     */
    private List<Tactic> tactics = new ArrayList<>();
    /** TRAVEL-01: the club's standing travel policy for away matches ({@code TravelPlan.encode}); null: by distance and means. Optional in saves. */
    private String travelPolicy;
    /** TAC-01: the id of the library tactic in force on the standing sheet; null = none chosen. Optional in saves. */
    private String activeTacticId;
    /**
     * TAC-11: the library id of the club's identity (its usual way of playing, {@code engine.team.AiTactics}); null =
     * none (the committee re-picks shape and style every match). Optional in saves.
     */
    private String identityTacticId;
    /** TAC-11: "sourced" (from evidence, tactics/identities.json) or "derived" (from the eleven). Optional. */
    private String identityBasis;
    /** TAC-11: when the club last gave up its passing game after a poor run (null: never). Optional. */
    private java.time.LocalDateTime identityChanged;
    /** TAC-11: the passing step it gave up then (for the papers' line). Optional. */
    private String identityGivenUp;

    /** RES-01: the second eleven's last matches, newest last (a few only). Optional in saves. */
    private List<ReserveResult> reserveResults = new ArrayList<>();

    /**
     * G-05: the club's committee (members, the season's expectations, its confidence in the secretary). Made at the
     * new game's setup and on loading a save without one (FIX-RED2, {@code CommitteeManager.ensureAll});
     * optional in saves.
     */
    private ClubCommittee committee;

    /** FAN-01: the supporters' mood and its last causes ({@code engine.fans.Supporters}); optional in saves. */
    private SupportersMood supporters;
    private ClubRecords records;
    /** ECO-15: socios and dues (member clubs) or directors' loans and dividend (board clubs); optional in saves. */
    private ClubMembership membership;
    /** MONEY-EVENTS: dated real grants, loans and their repayments ({@code engine.finances.MoneyEvents}); optional in saves. */
    private java.util.List<ClubMoneyEntry> moneyEvents;

    /**
     * ECO65-PH2: the club's own members' money (season tickets and members' subscriptions), pounds a year, from its
     * start squad's {@code subscriptions}; null = its standing's figure ({@code economy.json}). Optional in saves.
     */
    private java.math.BigDecimal subscriptions;

    /**
     * ENG65C-04: the crowd the club's League home matches centre on, people, from its start squad's
     * {@code leagueCrowdAverage} (its sourced 1965-66 home average); null = the curve on its members' money. Optional in saves.
     */
    private Integer leagueCrowdAverage;

    /**
     * CAL-GATE88-B: the division level (effective, 1 = top) its {@link #leagueCrowdAverage} was carried at by the last
     * season rollover ({@code engine.finances.CarriedCrowd}); null = the level it plays at (a start squad's figure).
     * Optional in saves.
     */
    private Integer leagueCrowdLevel;

    /**
     * ECO65-PH3: what this club pays a FOREIGN visiting side for a friendly at its ground, in shillings, scaled by its
     * division (squad {@code foreignGuarantee}); null = the visitors' standing figure ({@code friendlyGuarantee}).
     */
    private java.math.BigDecimal foreignGuarantee;

    /**
     * NAC67-30: true for an invented continental entrant ("Champions of Malta"): it lives in its own competition only,
     * never in another club's rival news, digest or friendly pool. Optional in saves (false).
     */
    private boolean placeholderEntrant;

    /**
     * D60 P6: the club's stature, 0-100 points ({@code engine.club.ClubStature}: words and 1-5 stars cut at
     * 20/40/60/80). Moved once a season at the rollover. Null in an older save: derived on load
     * ({@code ClubStature.ensureAll}).
     */
    private Double stature;

    /** GP-09a: the chairman's and the AI manager's traits and the chairman's open ask; optional in saves. */
    private BoardBook board;

    /** G-09: the club's training ({@code engine.training.Training#of}); optional in saves. */
    private ClubTraining training;
    
    /**
     * Proposed Matches (this will be almost always clean/empty)
     *  - AI or Player needs to reply them for YES/NO and move them to scheduled or delete them
     */
    
    /**
     * Club Proposed, Scheduled and Played Matches
     */
    private List<Match> proposedMatches = new ArrayList<>();
    private List<Match> scheduledMatches = new ArrayList<>();
    private List<Match> playedMatches = new ArrayList<>();
    
    /**
     * Club Finances
     */
    private BigDecimal clubBalance;

    /**
     * ECO-COVER: true when the start data gave the club no balance of its own and the loader fell back to its standing's
     * starting balance (the only balance the start may still raise to its close-season cover); never saved.
     */
    private transient boolean balanceFromFallback;

    /**
     * ECO-05 (D73, ECONOMY_1965 §2.5): the id of the money the club keeps its books in ({@code currencies.json}),
     * from its country's dated money ({@code BookMoney}). The save holds the books in this money; the engine still
     * reckons in pounds until ECO-06 (the save codec converts at its boundary).
     */
    private String bookCurrency;

    /**
     * FIX-ARG-WAGES: the factor a start pack's stated wage bill set the opening contracts by ({@code PackBooks}), kept
     * so every later band (asking wages, offers, renewals, AI signings) is scaled the same way; and a pack's wage bill
     * is a year's pay over 52 weeks, so a club with one pays its men the playing wage the year round. Null (no pack
     * books, every 1888-1893 and England club) changes nothing.
     */
    private BigDecimal wageScale;

    public BigDecimal getWageScale() {
        return wageScale;
    }

    public void setWageScale(BigDecimal wageScale) {
        this.wageScale = wageScale;
    }

    /**
     * MGR-03b (D73, MANAGER_CAREER §5): the highest rung of the role ladder the club has reached ({@code secretary},
     * {@code secretary-manager}, {@code manager}), latched by {@code TopPost.latch}; {@code ClubRoles.rungOf} never
     * reads a lower one once it is set, so a club never steps back. Optional: null until the first latch.
     */
    private String rung;

    /** MGR-07 (D73, MANAGER_CAREER §6.1-2): the top post's last step up the ladder and its answer; optional */
    private RungHandover handover;

    public RungHandover getHandover() {
        return handover;
    }

    public void setHandover(RungHandover handover) {
        this.handover = handover;
    }

    public String getRung() {
        return rung;
    }

    public void setRung(String rung) {
        this.rung = rung;
    }

    public String getBookCurrency() {
        return bookCurrency;
    }

    public void setBookCurrency(String bookCurrency) {
        this.bookCurrency = bookCurrency;
    }

    /**
     * Financial History Tracking (v1.0)
     * 
     * Tracks financial snapshots over time for charting and analysis
     */
    private List<FinancialSnapshot> financialHistory = new ArrayList<>();
    
    /**
     * Match Income Tracking (v1.0)
     * 
     * Tracks income from individual matches
     */
    private List<MatchIncome> matchIncomes = new ArrayList<>();
    
    /**
     * Club Expenses Tracking (v1.0)
     * 
     * Tracks detailed expense breakdown over time
     */
    private List<ClubExpenses> expensesHistory = new ArrayList<>();
    
    /**
     * Player Contracts (v1.0)
     * 
     * Tracks all player contracts at the club
     */
    private List<PlayerContract> playerContracts = new ArrayList<>();
    
    /**
     * Current Period Financial Tracking (v1.0)
     * 
     * Tracks income and expenditure for current season/month
     */
    private BigDecimal seasonIncome = BigDecimal.ZERO;
    private BigDecimal seasonExpenditure = BigDecimal.ZERO;
    /** BUG-09: the season's prize money, part of seasonIncome (optional in saves) */
    private BigDecimal seasonPrizeIncome = BigDecimal.ZERO;
    private BigDecimal monthIncome = BigDecimal.ZERO;
    private BigDecimal monthExpenditure = BigDecimal.ZERO;

    /** G-12: this season's budget and debt state (null until the first weekly count) */
    private com.rndmodgames.futtoboru.finances.Budget budget;
    
    /**
     * Club Staff Tracking (v1.0)
     * 
     * Maps profession ID to person ID holding that position.
     * null value means position is vacant.
     */
    private Map<Long, Long> staff = new HashMap<>(); // Profession ID -> Person ID
    
    /**
     * Club Statistics (v1.0)
     * 
     * Track club performance across all competitions
     */
    /** GATE-01: the admission chosen for each kind of home match; null until the club chooses (older saves, AI clubs). */
    private AdmissionChoice admissionChoice;

    /**
     * FRIENDLY-MOTIVE: the aim the secretary sets for auto-arranged friendlies ({@code earn_money} /
     * {@code match_fitness}); null = no preference (the default, arranging unchanged). Optional on the save, so older
     * saves load with none and {@code SAVE_VERSION} stays unchanged.
     */
    private String friendlyMotive;

    private Integer matchesPlayed = 0;
    private Integer matchesWon = 0;
    private Integer matchesDrawn = 0;
    private Integer matchesLost = 0;
    private Integer goalsScored = 0;
    private Integer goalsConceded = 0;
    private Integer points = 0; // For league competitions (3 for win, 1 for draw, 0 for loss)
    
    public Club() {
        
    }
    
    /**
     * Used to Hack an Unavailable/Unselectable on Club Selectboxes
     */
    public Club(String name) {
        
        this.name = name;
    }

    public AdmissionChoice getAdmissionChoice() {
        return admissionChoice;
    }

    public void setAdmissionChoice(AdmissionChoice admissionChoice) {
        this.admissionChoice = admissionChoice;
    }

    /** FRIENDLY-MOTIVE: the stored motive for auto-arranged friendlies, or null when none is set. */
    public String getFriendlyMotive() {
        return friendlyMotive;
    }

    public void setFriendlyMotive(String friendlyMotive) {
        this.friendlyMotive = friendlyMotive;
    }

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

    /** CLUB-RENAME-LIVE: old name by the last year it was in use (null on an old save: no rename seen yet) */
    private java.util.TreeMap<Integer, String> formerNames;

    /** CLUB-RENAME-LIVE: records that {@code oldName} was the club's name up to and including {@code lastYear} */
    public void rememberFormerName(int lastYear, String oldName) {
        if (formerNames == null) {
            formerNames = new java.util.TreeMap<>();
        }
        formerNames.put(lastYear, oldName);
    }

    /** CLUB-RENAME-LIVE: the name the club bore in {@code year}: a former name if it had since been renamed */
    public String nameInYear(int year) {
        if (formerNames != null) {
            java.util.Map.Entry<Integer, String> e = formerNames.ceilingEntry(year);
            if (e != null) {
                return e.getValue();
            }
        }
        return name;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    public String getInitials() {
        return initials;
    }

    public void setInitials(String initials) {
        this.initials = initials;
    }

    public String getUrlSource() {
        return urlSource;
    }

    public void setUrlSource(String urlSource) {
        this.urlSource = urlSource;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public Integer getMonth() {
        return month;
    }

    public void setMonth(Integer month) {
        this.month = month;
    }

    public Integer getDay() {
        return day;
    }

    public void setDay(Integer day) {
        this.day = day;
    }

    public Country getCountry() {
        return country;
    }

    public void setCountry(Country country) {
        this.country = country;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public City getCity() {
        return city;
    }

    public void setCity(City city) {
        this.city = city;
    }

    /** PLACE-01: the town the club belongs to (places.json), or null when the data names none */
    public Place getPlace() {
        return place;
    }

    public void setPlace(Place place) {
        this.place = place;
    }

    /** W65-15: the club's state spells (never null) */
    public List<StateSpan> getStateHistory() {
        return stateHistory == null ? java.util.Collections.<StateSpan>emptyList() : stateHistory;
    }

    public void setStateHistory(List<StateSpan> stateHistory) {
        this.stateHistory = stateHistory == null || stateHistory.isEmpty() ? null : stateHistory;
    }

    public Stadium getStadium() {
        return stadium;
    }

    public void setStadium(Stadium stadium) {
        this.stadium = stadium;
    }

    public League getCurrentLeague() {
        return currentLeague;
    }

    public void setCurrentLeague(League currentLeague) {
        this.currentLeague = currentLeague;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public List<Match> getProposedMatches() {
        return proposedMatches;
    }

    public void setProposedMatches(List<Match> proposedMatches) {
        this.proposedMatches = proposedMatches;
    }

    public List<Match> getScheduledMatches() {
        return scheduledMatches;
    }

    public void setScheduledMatches(List<Match> scheduledMatches) {
        this.scheduledMatches = scheduledMatches;
    }

    public List<Match> getPlayedMatches() {
        return playedMatches;
    }

    public void setPlayedMatches(List<Match> playedMatches) {
        this.playedMatches = playedMatches;
    }

    public void setPlayers(List<Player> players) {
        this.players = players;
    }

    public String getTravelPolicy() {
        return travelPolicy;
    }

    public void setTravelPolicy(String travelPolicy) {
        this.travelPolicy = travelPolicy;
    }

    /** G-01: the standing team sheet, or null when none was picked yet (use {@code TeamSheets.standing}). */
    public TeamSheet getTeamSheet() {
        return teamSheet;
    }

    public void setTeamSheet(TeamSheet teamSheet) {
        this.teamSheet = teamSheet;
    }

    /** TAC-01: the tactic library, live and never null (a club with none yet has an empty list). */
    public List<Tactic> getTactics() {
        if (tactics == null) {
            tactics = new ArrayList<>();
        }
        return tactics;
    }

    public void setTactics(List<Tactic> tactics) {
        this.tactics = tactics;
    }

    /** TAC-01: the id of the library tactic in force, or null. */
    public String getActiveTacticId() {
        return activeTacticId;
    }

    public void setActiveTacticId(String activeTacticId) {
        this.activeTacticId = activeTacticId;
    }

    public String getIdentityTacticId() {
        return identityTacticId;
    }

    public void setIdentityTacticId(String identityTacticId) {
        this.identityTacticId = identityTacticId;
    }

    public String getIdentityBasis() {
        return identityBasis;
    }

    public void setIdentityBasis(String identityBasis) {
        this.identityBasis = identityBasis;
    }

    public java.time.LocalDateTime getIdentityChanged() {
        return identityChanged;
    }

    public void setIdentityChanged(java.time.LocalDateTime identityChanged) {
        this.identityChanged = identityChanged;
    }

    public String getIdentityGivenUp() {
        return identityGivenUp;
    }

    public void setIdentityGivenUp(String identityGivenUp) {
        this.identityGivenUp = identityGivenUp;
    }

    /** RES-01: the player's second-eleven sheet, null when the committee picks it. */
    public TeamSheet getSecondSheet() {
        return secondSheet;
    }

    public void setSecondSheet(TeamSheet secondSheet) {
        this.secondSheet = secondSheet;
    }

    /** TOUR-01: close-season tours accepted (and the last few done); optional in saves, new field appended */
    private List<Tour> tours = new ArrayList<>();

    /** TOUR-01: the club's tours (never null; old saves have none). */
    public List<Tour> getTours() {
        if (tours == null) {
            tours = new ArrayList<>();
        }
        return tours;
    }

    /** TS-02b: the evening of the club's booked trial match (offered or held), null when none; optional in saves */
    private java.time.LocalDateTime trialMatchAt;

    /** TS-02b: the club's booked trial match evening, or null. */
    public java.time.LocalDateTime getTrialMatchAt() {
        return trialMatchAt;
    }

    public void setTrialMatchAt(java.time.LocalDateTime trialMatchAt) {
        this.trialMatchAt = trialMatchAt;
    }

    /** TS-02b: true when the club has its trial match booked on {@code day}: no friendly may take the day. */
    public boolean hasTrialMatchOn(java.time.LocalDate day) {
        return trialMatchAt != null && day != null && trialMatchAt.toLocalDate().equals(day);
    }

    /** XI2-FR: second-eleven friendlies arranged (and the last few called off or played); optional in saves */
    private List<ReserveFriendly> reserveFriendlies = new ArrayList<>();

    /** XI2-FR: the club's arranged second-eleven friendlies (never null; old saves have none). */
    public List<ReserveFriendly> getReserveFriendlies() {
        if (reserveFriendlies == null) {
            reserveFriendlies = new ArrayList<>();
        }
        return reserveFriendlies;
    }

    /** RES-01: the second eleven's last matches (never null). */
    public List<ReserveResult> getReserveResults() {
        if (reserveResults == null) {
            reserveResults = new ArrayList<>();
        }
        return reserveResults;
    }

    /** G-05: the committee (every club has one from the new game's setup; null only in a bare test club). */
    public ClubCommittee getCommittee() {
        return committee;
    }

    public void setCommittee(ClubCommittee committee) {
        this.committee = committee;
    }

    /** FAN-01: the supporters' mood, or null before the first weekly judgement. */
    public SupportersMood getSupporters() {
        return supporters;
    }

    public void setSupporters(SupportersMood supporters) {
        this.supporters = supporters;
    }

    /** AN-02: the club's record book, or null before its first competitive match (optional in saves). */
    /** D60 P6: stature points 0-100; null = not set yet (read it through {@code ClubStature}). */
    public Double getStature() {
        return stature;
    }

    public void setStature(Double stature) {
        this.stature = stature;
    }

    /** GP-09a: the board book, or null before the traits were drawn ({@code engine.club.BoardTraits}). */
    public BoardBook getBoard() {
        return board;
    }

    public void setBoard(BoardBook board) {
        this.board = board;
    }

    /** ECO-15: the club's membership books, or null before the first month ({@code engine.finances.MemberClubs}). */
    public ClubMembership getMembership() {
        return membership;
    }

    public void setMembership(ClubMembership membership) {
        this.membership = membership;
    }

    /** MONEY-EVENTS: the club's money-event ledger, oldest first (empty for a save without one) */
    public java.util.List<ClubMoneyEntry> getMoneyEvents() {
        if (moneyEvents == null) {
            moneyEvents = new java.util.ArrayList<>();
        }
        return moneyEvents;
    }

    public ClubRecords getRecords() {
        return records;
    }

    public void setRecords(ClubRecords records) {
        this.records = records;
    }

    /** G-09: the training (week plan, intensity, special weeks, reports), or null before the first game day. */
    public ClubTraining getTraining() {
        return training;
    }

    public void setTraining(ClubTraining training) {
        this.training = training;
    }

    public BigDecimal getClubBalance() {
        return clubBalance;
    }

    public boolean isBalanceFromFallback() {
        return balanceFromFallback;
    }

    public void setBalanceFromFallback(boolean balanceFromFallback) {
        this.balanceFromFallback = balanceFromFallback;
    }

    public void setClubBalance(BigDecimal clubBalance) {
        this.clubBalance = clubBalance;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Club other = (Club) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }

    /**
     * Club Staff Management (v1.0)
     */
    public Map<Long, Long> getStaff() {
        if (staff == null) {
            staff = new HashMap<>();
        }
        return staff;
    }

    public void setStaff(Map<Long, Long> staff) {
        this.staff = staff;
    }

    /**
     * Utility: Get staff member ID for a profession
     */
    public Long getStaffId(Long professionId) {
        return staff != null ? staff.get(professionId) : null;
    }

    /**
     * Utility: Set staff member ID for a profession
     */
    public void setStaffId(Long professionId, Long personId) {
        if (staff == null) {
            staff = new HashMap<>();
        }
        if (personId == null) {
            staff.remove(professionId);
        } else {
            staff.put(professionId, personId);
        }
    }

    /**
     * Utility: Check if position is vacant
     */
    public boolean isPositionVacant(Long professionId) {
        return staff == null || staff.get(professionId) == null;
    }

    /**
     * Club Statistics Getters and Setters
     */
    public Integer getMatchesPlayed() {
        return matchesPlayed != null ? matchesPlayed : 0;
    }

    public void setMatchesPlayed(Integer matchesPlayed) {
        this.matchesPlayed = matchesPlayed != null ? matchesPlayed : 0;
    }

    public Integer getMatchesWon() {
        return matchesWon != null ? matchesWon : 0;
    }

    public void setMatchesWon(Integer matchesWon) {
        this.matchesWon = matchesWon != null ? matchesWon : 0;
    }

    public Integer getMatchesDrawn() {
        return matchesDrawn != null ? matchesDrawn : 0;
    }

    public void setMatchesDrawn(Integer matchesDrawn) {
        this.matchesDrawn = matchesDrawn != null ? matchesDrawn : 0;
    }

    public Integer getMatchesLost() {
        return matchesLost != null ? matchesLost : 0;
    }

    public void setMatchesLost(Integer matchesLost) {
        this.matchesLost = matchesLost != null ? matchesLost : 0;
    }

    public Integer getGoalsScored() {
        return goalsScored != null ? goalsScored : 0;
    }

    public void setGoalsScored(Integer goalsScored) {
        this.goalsScored = goalsScored != null ? goalsScored : 0;
    }

    public Integer getGoalsConceded() {
        return goalsConceded != null ? goalsConceded : 0;
    }

    public void setGoalsConceded(Integer goalsConceded) {
        this.goalsConceded = goalsConceded != null ? goalsConceded : 0;
    }

    public Integer getPoints() {
        return points != null ? points : 0;
    }

    public void setPoints(Integer points) {
        this.points = points != null ? points : 0;
    }
    
    /**
     * Utility: Get goal difference (goals scored - goals conceded)
     */
    public Integer getGoalDifference() {
        return getGoalsScored() - getGoalsConceded();
    }
    
    /**
     * Financial History Getters and Setters (v1.0)
     */
    public List<FinancialSnapshot> getFinancialHistory() {
        if (financialHistory == null) {
            financialHistory = new ArrayList<>();
        }
        return financialHistory;
    }

    public void setFinancialHistory(List<FinancialSnapshot> financialHistory) {
        this.financialHistory = financialHistory;
    }
    
    /**
     * Add a financial snapshot to history
     */
    public void addFinancialSnapshot(FinancialSnapshot snapshot) {
        if (financialHistory == null) {
            financialHistory = new ArrayList<>();
        }
        financialHistory.add(snapshot);
    }
    
    /**
     * Match Income Getters and Setters (v1.0)
     */
    public List<MatchIncome> getMatchIncomes() {
        if (matchIncomes == null) {
            matchIncomes = new ArrayList<>();
        }
        return matchIncomes;
    }

    public void setMatchIncomes(List<MatchIncome> matchIncomes) {
        this.matchIncomes = matchIncomes;
    }
    
    /**
     * Add match income
     */
    public void addMatchIncome(MatchIncome income) {
        if (matchIncomes == null) {
            matchIncomes = new ArrayList<>();
        }
        matchIncomes.add(income);
    }
    
    /**
     * Club Expenses Getters and Setters (v1.0)
     */
    public List<ClubExpenses> getExpensesHistory() {
        if (expensesHistory == null) {
            expensesHistory = new ArrayList<>();
        }
        return expensesHistory;
    }

    public void setExpensesHistory(List<ClubExpenses> expensesHistory) {
        this.expensesHistory = expensesHistory;
    }
    
    /**
     * Add expense record
     */
    public void addExpense(ClubExpenses expense) {
        if (expensesHistory == null) {
            expensesHistory = new ArrayList<>();
        }
        expensesHistory.add(expense);
    }
    
    /**
     * Player Contracts Getters and Setters (v1.0)
     */
    public List<PlayerContract> getPlayerContracts() {
        if (playerContracts == null) {
            playerContracts = new ArrayList<>();
        }
        return playerContracts;
    }

    public void setPlayerContracts(List<PlayerContract> playerContracts) {
        this.playerContracts = playerContracts;
    }
    
    public void addPlayerContract(PlayerContract contract) {
        if (contract == null) {
            Log.error(Log.DATA_GENERATION, "Club", "Cannot add null contract to club: " + getName());
            return;
        }
        getPlayerContracts().add(contract);
        Log.each(Log.DATA_GENERATION, "Club", () -> "Added contract ID " + contract.getId() + 
            " for player ID " + contract.getPlayerId() + " to club " + getName() + 
            " (total contracts: " + getPlayerContracts().size() + ")");
    }
    
    /**
     * Get contract for a specific player.
     * DAY-PERF: a hot lookup (the recruitment judges call it per man per day), so it logs nothing; it used to build and
     * print two debug lines per call, a third of the AI signings' cost.
     */
    public PlayerContract getContractForPlayer(Long playerId) {
        if (playerId == null) {
            Log.debug(Log.DATA_GENERATION, "Club", "getContractForPlayer called with null playerId for club: " + getName());
            return null;
        }
        if (playerContracts == null) {
            return null;
        }
        for (PlayerContract contract : playerContracts) {
            if (contract.getPlayerId() != null && contract.getPlayerId().equals(playerId)) {
                return contract;
            }
        }
        return null;
    }
    
    /**
     * Current Period Financial Tracking Getters and Setters (v1.0)
     */
    public com.rndmodgames.futtoboru.finances.Budget getBudget() {
        return budget;
    }

    public void setBudget(com.rndmodgames.futtoboru.finances.Budget budget) {
        this.budget = budget;
    }

    public BigDecimal getSeasonIncome() {
        return seasonIncome != null ? seasonIncome : BigDecimal.ZERO;
    }

    public void setSeasonIncome(BigDecimal seasonIncome) {
        this.seasonIncome = seasonIncome != null ? seasonIncome : BigDecimal.ZERO;
    }

    public BigDecimal getSeasonPrizeIncome() {
        return seasonPrizeIncome != null ? seasonPrizeIncome : BigDecimal.ZERO;
    }

    public void setSeasonPrizeIncome(BigDecimal seasonPrizeIncome) {
        this.seasonPrizeIncome = seasonPrizeIncome != null ? seasonPrizeIncome : BigDecimal.ZERO;
    }

    public BigDecimal getSeasonExpenditure() {
        return seasonExpenditure != null ? seasonExpenditure : BigDecimal.ZERO;
    }

    public void setSeasonExpenditure(BigDecimal seasonExpenditure) {
        this.seasonExpenditure = seasonExpenditure != null ? seasonExpenditure : BigDecimal.ZERO;
    }

    public BigDecimal getMonthIncome() {
        return monthIncome != null ? monthIncome : BigDecimal.ZERO;
    }

    public void setMonthIncome(BigDecimal monthIncome) {
        this.monthIncome = monthIncome != null ? monthIncome : BigDecimal.ZERO;
    }

    public BigDecimal getMonthExpenditure() {
        return monthExpenditure != null ? monthExpenditure : BigDecimal.ZERO;
    }

    public void setMonthExpenditure(BigDecimal monthExpenditure) {
        this.monthExpenditure = monthExpenditure != null ? monthExpenditure : BigDecimal.ZERO;
    }

    @Override
    public String toString() {
        return name;
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    /** ECO65-PH2: the club's own members' money, pounds a year, or null for its standing's figure */
    public java.math.BigDecimal getSubscriptions() {
        return subscriptions;
    }

    public boolean isPlaceholderEntrant() {
        return placeholderEntrant;
    }

    public void setPlaceholderEntrant(boolean placeholderEntrant) {
        this.placeholderEntrant = placeholderEntrant;
    }

    public java.math.BigDecimal getForeignGuarantee() {
        return foreignGuarantee;
    }

    public void setForeignGuarantee(java.math.BigDecimal foreignGuarantee) {
        this.foreignGuarantee = foreignGuarantee;
    }

    public void setSubscriptions(java.math.BigDecimal subscriptions) {
        this.subscriptions = subscriptions;
    }

    /** ENG65C-04: the crowd its League home matches centre on, or null for the curve on its members' money */
    public Integer getLeagueCrowdAverage() {
        return leagueCrowdAverage;
    }

    public void setLeagueCrowdAverage(Integer leagueCrowdAverage) {
        this.leagueCrowdAverage = leagueCrowdAverage;
    }

    /** CAL-GATE88-B: the level its own crowd was carried at, or null for the level it plays at */
    public Integer getLeagueCrowdLevel() {
        return leagueCrowdLevel;
    }

    public void setLeagueCrowdLevel(Integer leagueCrowdLevel) {
        this.leagueCrowdLevel = leagueCrowdLevel;
    }
}
