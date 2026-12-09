package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Match v1
 * 
 *  - Proposed or Scheduled Matches
 *  
 *  - Results are a separate object
 *  
 *      - But we can keep the aggregate score (GOALS) and the result (WIN - LOSE - DRAW) for quicker calculations / display
 *      
 *      - We can also keep the total attendance and money but we will need a separate object to keep track of tickets
 *          sold and money collection/income/revenue per day
 * 
 * TODO: research about original historic friendly matches, if they were played and happily tied or they always played penalties, etc.
 * 
 * @author Geomancer86
 */
public class Match implements Serializable {

    //
    private static final long serialVersionUID = 493790683292639017L;

    private Long id;
    
    // Avoid circular reference
    private Long homeClubId;
    private Long awayClubId;
    
    private LocalDateTime proposeDateTime;
    private LocalDateTime matchDateTime;
    
    // Competition tracking (v1.0 - Season Completion & Cup Draws)
    private Long competitionId;        // Competition this match belongs to (League or Cup)
    private Long competitionEditionId; // Edition this match belongs to (Season or Staging)
    private Integer round;             // Round number (for cups, null for leagues)
    
    // Bracket tracking (v1.0 - Complete Cup Bracket System)
    private Long parentMatch1Id;       // First parent match (winner advances to this match)
    private Long parentMatch2Id;       // Second parent match (winner advances to this match)
    private Integer bracketPosition;   // Position in round (1, 2, 3, ...)
    private String bracketPath;       // Unique path like "R1M1" (Round 1 Match 1)
    
    //
    private Integer matchType;
    private Integer matchRules;
    
    //
    private Boolean isProposed = false;
    private Boolean isAccepted = false;
    private Boolean isPlayed = false;
    
    // Keep it basic, for now there is no penalty kicks/score/tiebreaker
    private Integer homeGoals = 0;
    private Integer awayGoals = 0;
    
    // Scorers tracking (v1.0 - Awards System)
    private java.util.List<Long> homeScorerIds = new java.util.ArrayList<>();
    private java.util.List<Long> awayScorerIds = new java.util.ArrayList<>();

    // G-01: the team sheet each side played with, frozen at kick-off (null until played; optional in saves)
    private TeamSheet homeSheet;
    private TeamSheet awaySheet;

    // Goal minutes (G-03): one minute (1-90, half-time after 45) per goal of that side, ascending, so goal i of the
    // side was scored by its scorer i. Empty for a goalless side and for matches played before G-03 (old saves).
    private java.util.List<Integer> homeGoalMinutes = new java.util.ArrayList<>();
    private java.util.List<Integer> awayGoalMinutes = new java.util.ArrayList<>();
    /** G-02: the men hurt in this match, per side (optional: an older save or an unplayed match has none). */
    private java.util.List<MatchInjury> homeInjuries = new java.util.ArrayList<>();
    private java.util.List<MatchInjury> awayInjuries = new java.util.ArrayList<>();
    // PT-C02b: why the match went as it did, per side (MatchWhy cause codes; optional, null before)
    /**
     * MOR-01a fix: ids of the home side's men who could not play at kick-off (hurt, unregistered, suspended by the
     * club); null for a match played before this field. Spirits reads it, not the man's availability on Monday.
     */
    private java.util.List<Long> homeOutIds;
    private java.util.List<Long> awayOutIds;
    /** SUB-01: the substitutions made in the match, both sides, in order (optional; null = none, as every old save). */
    private java.util.List<Substitution> substitutions;
    /**
     * FIX-UI65: the person ids of the men (both sides) whose substitute at the interval the foreigners-per-sheet limit refused
     * (FIX-QUOTA2): they stayed on. Optional; null = none, as every old save.
     */
    private java.util.List<Long> subsRefused;
    /**
     * FIX-SUBORDER: the secretaries' tactical substitutions given at the interval that were not carried out (the one
     * substitute already gone on for a hurt man, or refused), both sides. Optional; null = none, as every old save.
     */
    private java.util.List<Substitution> subOrdersDropped;
    /**
     * ENG-SIGHT-c: how far each side adapted its game to fog, unlit patches and dusk ({@code SightAdaptation.encode},
     * the ECS engine's). Optional; null = neither did (every instant result, every old save).
     */
    private String sightShift;

    /** MD-01d: the word each secretary said to his men before kick-off ({@code DressingRoomWord}); null: none. */
    private String homeWord;
    private String awayWord;
    /** TRAVEL-01: the away side's travel plan ({@code TravelPlan.encode}); null: the club's standing policy. */
    private String awayTravel;
    /** TRAVEL-01: what the away side's journey cost, pence; null until it was made (kick-off) */
    private Integer awayTravelPence;
    /** PRESS-01: the guarantee, pence, the host paid a famous side to come; null for any other match */
    private Integer guaranteePence;
    /** TRAVEL-01: minutes the away side came in late (0: on time); null until the journey was made */
    private Integer awayLateMinutes;
    /** FIX-LINDEBT3: the club given the tie when the other scratched (CupScratch); null for a match played. */
    private Long walkoverClubId;
    /** MATCH-02: the word each captain carried into the second half ({@link IntervalWord} name); null: none. */
    private String homeIntervalWord;
    private String awayIntervalWord;
    /** MATCH-04: the toss and the ends chosen ({@code MatchToss.encode}); null: not recorded (older). */
    private String toss;
    /** MATCH-05: the penalty kicks ({@code PenaltyKicks.encode}); null: none (before 1891, ECS, or older). */
    private String penalties;
    /**
     * REF-01: the officials' names as the match was played ({@code MatchOfficials.encode}: referee, his town, the home
     * and the away umpire), so a later committee change never renames them; null: an unplayed match or an older save
     * (the names are then worked out from the fixture).
     */
    private String officials;

    private java.util.List<String> homeWhy;
    private java.util.List<String> awayWhy;
    // D36-8a: the one place the committee changed on each side's sheet at kick-off (optional, null when none)
    private CommitteeChange homeCommitteeChange;
    private CommitteeChange awayCommitteeChange;
    /** MGR-06: the favourite the committee put in per side at kick-off (optional in saves). */
    private CommitteeChange homeCommitteeFavour;
    private CommitteeChange awayCommitteeFavour;
    /** MGR-06: the man the side's secretary stood firm on for this match (optional in saves). */
    private Long homeStoodFirmId;
    private Long awayStoodFirmId;

    // Basic attendance stats to avoid overselling a Match
    private Integer attendance = 0;
    
    // Match revenue (ticket sales for home club) (v1.0)
    private BigDecimal matchRevenue;

    /**
     * P2-14: the ground data id of a neutral venue (a cup semi-final or final, engine/cup/NeutralVenues); null or
     * empty = the home club's ground. Saved with the match (an older save has none: home ground).
     */
    private String venue;

    /**
     * E-17 (D19-9): every event of the match as the ECS engine saw it, in the compact saved form of
     * {@code match.ecs.events.MatchEventLog} (a short versioned Base64 string, about 2 KB a match); read back with
     * {@code engine.report.MatchEvents.of(match)} for the ticker and the report. Null for a match the instant engine
     * played, an unplayed match and an older save. Player refs in it name the slots of {@link #getHomeSheet()} /
     * {@link #getAwaySheet()}.
     */
    private String eventLog;

    /**
     * LG-1892f: a test match between the First Division's bottom clubs and the Second's top clubs (engine/season/
     * TestMatches): a one-off tie (cup type, no cup edition) on a neutral ground. Null in older saves and other matches.
     */
    private Boolean testMatch;

    /** C2-10: true when extra time was played (its goals are in the score); null otherwise and in older saves. */
    private Boolean extraTime;

    /**
     * ER66-09: the shoot-out after this match (the kicks scored by each side; null when none, and in older saves) and
     * its kicks, {@code H|A:personId:SCORED|SAVED|MISSED} joined by {@code ;} in the order taken.
     */
    private Integer shootoutHome;
    private Integer shootoutAway;
    private String shootoutKicks;

    /**
     * F-06: the players' ratings and the man of the match, compact (see {@code engine.report.MatchRatings}); null for
     * an unplayed match or an older save.
     */
    private String ratings;

    /** F-12b: the team stats counted live, compact (see {@code engine.report.MatchStats}); null for older matches. */
    private String stats;

    /**
     * CONT-07: {@code CONTINENTAL} for a tie of a cross-border club competition (European Cup, Libertadores), so the
     * screens tell it from a domestic cup tie; null for every domestic match and in older saves (read as domestic).
     */
    private String competitionKind;

    /**
     * ECS-SAVE: every man's event counts of an ECS match, compact ({@code engine.report.MatchManCounts}), stored when
     * the save cuts an old match's event log down to its report; null while the whole log is kept, for the instant
     * engine and in older saves.
     */
    private String manCounts;

    /**
     * F-07: the {@code EcsMatchEngine.ENGINE_VERSION} that played the match (null: the instant engine, an unplayed match
     * or a save made before F-07; such a match cannot be watched again).
     */
    private String engineVersion;

    /**
     * E-19d: the ECS clock the match was played at, {@code TickProfile.encode} form ("15:4:2"); null: the instant
     * engine, or a match played before E-19d (30 Hz). "Watch again" replays it at this rate.
     */
    private String tickProfile;

    /** F-07: the manager's orders given while the match was watched, {@code MatchCommand.encode} form; null when none. */
    private String orders;

    /**
     * F-07b: the engine inputs of the match (both sides' athletes, styles, crowd) as {@code "S1:" + Base64}, about 450
     * characters; "watch again" reads these, not the players' ratings of today. Null: the instant engine, or a match
     * saved before F-07b (rebuilt from the current ratings).
     */
    private String engineSnapshot;

    /**
     * TAC-08: both sides' familiarity and cohesion readings at kick-off ({@code SideUnderstanding.encodePair}, about
     * 300 characters), so "watch again" and the report read what the match was played with. Null: a match played
     * before TAC-08 (or pruned with its replay inputs).
     */
    private String understanding;

    /**
     * E-22: the exact seed of the match's own random stream ({@code root.fork("match:" + key).getSeed()}), so a replay
     * never depends on how the stream is named or the root seeded later. Null: a save made before E-22.
     */
    private Long seed;

    /**
     * G-13: what the home club of a friendly paid its visitors (their guarantee or share of the gate, in pounds),
     * booked once when the match is recorded; null before that (and for league and cup matches, older saves).
     */
    private java.math.BigDecimal guarantee;

    /** FC-01a: the terms of the offer letter (guarantee, share of the gate); null for older saves and own proposals. */
    private FriendlyTerms friendlyTerms;

    /** FC-01c: the gate book's forecast, fixed when the fixture was agreed; null for older saves and other matches. */
    private ExpectedGate expectedGate;

    /**
     * FRIENDLY-MOTIVE: the bundle key of the one-line reason the committee arranged this friendly (naming the motive);
     * null when the fixture was not motive-arranged, and for older saves.
     */
    private String motiveWhyKey;

    /** GATE-01: the admission charged on the last day of sale, in pounds; null before a ticket was sold and for older saves. */
    private java.math.BigDecimal admissionCharged;

    /** GRD-02: pounds paid at the gate and never counted (gatemen, climbers); null for none and older saves. */
    private java.math.BigDecimal gateMissing;

    /** E-05: the lamp plan of an exhibition night (null: an ordinary match, an older save). */
    private ExhibitionPlan exhibition;

    /** E-06: "gala" or "ground-opening" for an occasion fixture; null otherwise. */
    private String occasion;

    /** GALA-01: the gala kind (occasions.json) of a daytime gala; null for none and older saves. */
    private String galaKind;

    /** GALA-01: shillings the gala cost, booked once at acceptance; null before and for no gala. */
    private Integer galaCostShillings;

    /** GALA-01: pounds of the played gate that the gala's bonus brought, set once the match is played; else null. */
    private java.math.BigDecimal galaBonusTaken;

    /** E-05: the kick-off hour when it is not the default 15:00 (an exhibition's 19:30 is 19 and 30 min in the date); null: default. */
    private Integer kickOffHour;

    /** E-05 (S10): the minute the referee abandoned the match (a total lamp failure); null: played out. */
    private Integer abandonedAtMinute;

    /** ENG-DARKSTOP: why the referee stopped it ("darkness": the light failed); null: played out or a lamp failure. */
    private String abandonedWhy;

    /** ENG-DARKSTOP: how many earlier meetings of this fixture were stopped for bad light and did not count; null: none. */
    private Integer darkVoids;

    /** ENG-DARKSTOP: the minute the last void meeting was stopped for bad light; null: none. */
    private Integer darkVoidMinute;

    /** ENG-DARKSTOP: the score ("2-1", home first) when the last void meeting was stopped; null: none. */
    private String darkVoidScore;

    /** ENG-FOGSTOP: why the last void meeting was stopped ("darkness" or "fog"); null: none, or darkness (older saves). */
    private String darkVoidWhy;

    /** POL-DARKGATE: the stopped meeting's gate and the home club's choice about it; null: none. */
    private DarkGate darkGate;

    /**
     * POST-01: the day the fixture was first fixed for, when a frozen or flooded ground postponed it (the match date
     * is then the rearranged day); null: never postponed, an older save.
     */
    private LocalDateTime postponedFrom;

    /** POST-01: how many times the ground was unfit on the match's day; null: never. */
    private Integer postponements;

    /** POST-01: why it was last called off ("frost" or "flood"); null: never postponed. */
    private String postponedWhy;

    /** CHARITY-01: the charity a charity cup match's gate goes to (its name); null: an ordinary match. */
    private String charity;

    /** WEATHER-01: played on a frozen or waterlogged ground the secretary chose to play on: more knocks, a smaller gate. */
    private Boolean groundRisk;

    // Match Type Constants
    public static final int FRIENDLY_MATCH = 1;
    public static final int LEAGUE_MATCH = 2;
    public static final int CUP_MATCH = 3;

    // 
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getHomeClubId() {
        return homeClubId;
    }

    public void setHomeClubId(Long homeClubId) {
        this.homeClubId = homeClubId;
    }

    public Long getAwayClubId() {
        return awayClubId;
    }

    public void setAwayClubId(Long awayClubId) {
        this.awayClubId = awayClubId;
    }

    public LocalDateTime getProposeDateTime() {
        return proposeDateTime;
    }

    public void setProposeDateTime(LocalDateTime proposeDateTime) {
        this.proposeDateTime = proposeDateTime;
    }

    public LocalDateTime getMatchDateTime() {
        return matchDateTime;
    }

    public void setMatchDateTime(LocalDateTime matchDateTime) {
        this.matchDateTime = matchDateTime;
    }

    public Integer getMatchType() {
        return matchType;
    }

    public void setMatchType(Integer matchType) {
        this.matchType = matchType;
    }

    public Integer getMatchRules() {
        return matchRules;
    }

    public void setMatchRules(Integer matchRules) {
        this.matchRules = matchRules;
    }

    public Boolean getIsProposed() {
        return isProposed;
    }

    public void setIsProposed(Boolean isProposed) {
        this.isProposed = isProposed;
    }

    public Boolean getIsAccepted() {
        return isAccepted;
    }

    public void setIsAccepted(Boolean isAccepted) {
        this.isAccepted = isAccepted;
    }

    public Boolean getIsPlayed() {
        return isPlayed;
    }

    public void setIsPlayed(Boolean isPlayed) {
        this.isPlayed = isPlayed;
    }

    public Integer getHomeGoals() {
        return homeGoals;
    }

    public void setHomeGoals(Integer homeGoals) {
        this.homeGoals = homeGoals;
    }

    public Integer getAwayGoals() {
        return awayGoals;
    }

    public void setAwayGoals(Integer awayGoals) {
        this.awayGoals = awayGoals;
    }

    public java.util.List<MatchInjury> getHomeInjuries() {
        if (homeInjuries == null) {
            homeInjuries = new java.util.ArrayList<>();
        }
        return homeInjuries;
    }

    public void setHomeInjuries(java.util.List<MatchInjury> homeInjuries) {
        this.homeInjuries = homeInjuries;
    }

    public java.util.List<MatchInjury> getAwayInjuries() {
        if (awayInjuries == null) {
            awayInjuries = new java.util.ArrayList<>();
        }
        return awayInjuries;
    }

    public void setAwayInjuries(java.util.List<MatchInjury> awayInjuries) {
        this.awayInjuries = awayInjuries;
    }

    /** D36-8a: the place the committee changed on the home side's sheet at kick-off; null when none. */
    public CommitteeChange getHomeCommitteeChange() {
        return homeCommitteeChange;
    }

    public void setHomeCommitteeChange(CommitteeChange homeCommitteeChange) {
        this.homeCommitteeChange = homeCommitteeChange;
    }

    /** D36-8a: the place the committee changed on the away side's sheet at kick-off; null when none. */
    public CommitteeChange getAwayCommitteeChange() {
        return awayCommitteeChange;
    }

    public void setAwayCommitteeChange(CommitteeChange awayCommitteeChange) {
        this.awayCommitteeChange = awayCommitteeChange;
    }

    /** MGR-06: the favourite the committee put in on the home side's sheet at kick-off; null when none. */
    public CommitteeChange getHomeCommitteeFavour() {
        return homeCommitteeFavour;
    }

    public void setHomeCommitteeFavour(CommitteeChange homeCommitteeFavour) {
        this.homeCommitteeFavour = homeCommitteeFavour;
    }

    /** MGR-06: the favourite the committee put in on the away side's sheet at kick-off; null when none. */
    public CommitteeChange getAwayCommitteeFavour() {
        return awayCommitteeFavour;
    }

    public void setAwayCommitteeFavour(CommitteeChange awayCommitteeFavour) {
        this.awayCommitteeFavour = awayCommitteeFavour;
    }

    /** MGR-06: the man the home secretary stood firm on (the committee gave way on him); null when none. */
    public Long getHomeStoodFirmId() {
        return homeStoodFirmId;
    }

    public void setHomeStoodFirmId(Long homeStoodFirmId) {
        this.homeStoodFirmId = homeStoodFirmId;
    }

    /** MGR-06: the man the away secretary stood firm on; null when none. */
    public Long getAwayStoodFirmId() {
        return awayStoodFirmId;
    }

    public void setAwayStoodFirmId(Long awayStoodFirmId) {
        this.awayStoodFirmId = awayStoodFirmId;
    }

    /** MD-01d: the home secretary's word to his men before kick-off; null when none was said. */
    public String getHomeWord() {
        return homeWord;
    }

    public void setHomeWord(String homeWord) {
        this.homeWord = homeWord;
    }

    public String getAwayTravel() {
        return awayTravel;
    }

    public void setAwayTravel(String awayTravel) {
        this.awayTravel = awayTravel;
    }

    public Integer getAwayTravelPence() {
        return awayTravelPence;
    }

    public void setAwayTravelPence(Integer awayTravelPence) {
        this.awayTravelPence = awayTravelPence;
    }

    public Integer getGuaranteePence() {
        return guaranteePence;
    }

    public void setGuaranteePence(Integer guaranteePence) {
        this.guaranteePence = guaranteePence;
    }

    public Integer getAwayLateMinutes() {
        return awayLateMinutes;
    }

    public void setAwayLateMinutes(Integer awayLateMinutes) {
        this.awayLateMinutes = awayLateMinutes;
    }

    public Long getWalkoverClubId() {
        return walkoverClubId;
    }

    public void setWalkoverClubId(Long walkoverClubId) {
        this.walkoverClubId = walkoverClubId;
    }

    public String getAwayWord() {
        return awayWord;
    }

    public void setAwayWord(String awayWord) {
        this.awayWord = awayWord;
    }

    /** MATCH-02: the home side's word at the interval ({@link IntervalWord} name); null when none was said. */
    public String getHomeIntervalWord() {
        return homeIntervalWord;
    }

    public void setHomeIntervalWord(String homeIntervalWord) {
        this.homeIntervalWord = homeIntervalWord;
    }

    /** MATCH-04: the toss of the match in its saved form ({@code MatchToss.decode}); null when not recorded. */
    public String getToss() {
        return toss;
    }

    public void setToss(String toss) {
        this.toss = toss;
    }

    /** MATCH-05: the penalty kicks of the match in their saved form ({@code PenaltyKicks.decode}); null for none. */
    public String getPenalties() {
        return penalties;
    }

    public void setPenalties(String penalties) {
        this.penalties = penalties;
    }

    /** REF-01: the officials' names as recorded at the whistle ({@code MatchOfficials.decode}); null when not recorded. */
    public String getOfficials() {
        return officials;
    }

    public void setOfficials(String officials) {
        this.officials = officials;
    }

    public String getAwayIntervalWord() {
        return awayIntervalWord;
    }

    public void setAwayIntervalWord(String awayIntervalWord) {
        this.awayIntervalWord = awayIntervalWord;
    }

    public java.util.List<Long> getHomeOutIds() {
        return homeOutIds;
    }

    public void setHomeOutIds(java.util.List<Long> homeOutIds) {
        this.homeOutIds = homeOutIds;
    }

    public java.util.List<Long> getAwayOutIds() {
        return awayOutIds;
    }

    public void setAwayOutIds(java.util.List<Long> awayOutIds) {
        this.awayOutIds = awayOutIds;
    }

    /** PT-C02b: the home side's cause codes ({@code MatchWhy}); null for a match recorded before them. */
    public java.util.List<String> getHomeWhy() {
        return homeWhy;
    }

    public void setHomeWhy(java.util.List<String> homeWhy) {
        this.homeWhy = homeWhy;
    }

    /** PT-C02b: the away side's cause codes ({@code MatchWhy}); null for a match recorded before them. */
    public java.util.List<String> getAwayWhy() {
        return awayWhy;
    }

    public void setAwayWhy(java.util.List<String> awayWhy) {
        this.awayWhy = awayWhy;
    }

    public java.util.List<Long> getHomeScorerIds() {
        return homeScorerIds;
    }

    public void setHomeScorerIds(java.util.List<Long> homeScorerIds) {
        this.homeScorerIds = homeScorerIds;
    }

    public java.util.List<Long> getAwayScorerIds() {
        return awayScorerIds;
    }

    public void setAwayScorerIds(java.util.List<Long> awayScorerIds) {
        this.awayScorerIds = awayScorerIds;
    }

    /**
     * G-01: the home side's team sheet as it stood at kick-off (who played, in which place, shape, style, captain);
     * null before the match is played. The line-up the match engines read (see {@link TeamSheet}).
     */
    public TeamSheet getHomeSheet() {
        return homeSheet;
    }

    public void setHomeSheet(TeamSheet homeSheet) {
        this.homeSheet = homeSheet;
    }

    /** G-01: the away side's team sheet as it stood at kick-off; null before the match is played. */
    public TeamSheet getAwaySheet() {
        return awaySheet;
    }

    public void setAwaySheet(TeamSheet awaySheet) {
        this.awaySheet = awaySheet;
    }

    /**
     * SUB-01: the substitutions made in the match (both sides, {@link Substitution#getClubId()} tells which), in the
     * order they were made, a read-only view; empty for every match so far (no era before 1965 names a substitute).
     * Never null; engines add through {@link #addSubstitution}.
     */
    public java.util.List<Substitution> getSubstitutions() {
        return substitutions != null ? java.util.Collections.unmodifiableList(substitutions)
                : java.util.Collections.emptyList();
    }

    /** SUB-INSTANT-STOP: forgets the substitutions (a match applied again from its stage, the interval or a stop). */
    public void clearSubstitutions() {
        substitutions = null;
    }

    /** SUB-01: records a substitution (the list is created on the first, so a match with none saves nothing new). */
    public void addSubstitution(Substitution substitution) {
        if (substitution == null) {
            return;
        }
        if (substitutions == null) {
            substitutions = new java.util.ArrayList<>();
        }
        substitutions.add(substitution);
    }

    /** FIX-UI65: the men whose substitute the foreigners-per-sheet limit refused, a read-only view; never null. */
    public java.util.List<Long> getSubsRefused() {
        return subsRefused != null ? java.util.Collections.unmodifiableList(subsRefused)
                : java.util.Collections.emptyList();
    }

    /** FIX-UI65: records the refused men (null or empty stores nothing, so a match with none saves nothing new). */
    public void setSubsRefused(java.util.List<Long> refused) {
        this.subsRefused = refused == null || refused.isEmpty() ? null : new java.util.ArrayList<>(refused);
    }

    /** ENG-SIGHT-c: how far each side adapted its game to the murk, or null when neither did. */
    public String getSightShift() {
        return sightShift;
    }

    /** ENG-SIGHT-c: records how far each side adapted to the murk (null: neither did, nothing new saved). */
    public void setSightShift(String shift) {
        this.sightShift = shift;
    }

    /** FIX-SUBORDER: the tactical orders given at the interval and not carried out, a read-only view; never null. */
    public java.util.List<Substitution> getSubOrdersDropped() {
        return subOrdersDropped != null ? java.util.Collections.unmodifiableList(subOrdersDropped)
                : java.util.Collections.emptyList();
    }

    /** FIX-SUBORDER: records the dropped orders (null or empty stores nothing). */
    public void setSubOrdersDropped(java.util.List<Substitution> dropped) {
        this.subOrdersDropped = dropped == null || dropped.isEmpty() ? null : new java.util.ArrayList<>(dropped);
    }

    /** G-03: the minute of each home goal, ascending (empty when unknown). Never null. */
    public java.util.List<Integer> getHomeGoalMinutes() {
        if (homeGoalMinutes == null) {
            homeGoalMinutes = new java.util.ArrayList<>();
        }
        return homeGoalMinutes;
    }

    public void setHomeGoalMinutes(java.util.List<Integer> homeGoalMinutes) {
        this.homeGoalMinutes = homeGoalMinutes;
    }

    /** G-03: the minute of each away goal, ascending (empty when unknown). Never null. */
    public java.util.List<Integer> getAwayGoalMinutes() {
        if (awayGoalMinutes == null) {
            awayGoalMinutes = new java.util.ArrayList<>();
        }
        return awayGoalMinutes;
    }

    public void setAwayGoalMinutes(java.util.List<Integer> awayGoalMinutes) {
        this.awayGoalMinutes = awayGoalMinutes;
    }

    public Integer getAttendance() {
        return attendance;
    }

    public void setAttendance(Integer attendance) {
        this.attendance = attendance;
    }
    
    // Competition tracking getters and setters
    public Long getCompetitionId() {
        return competitionId;
    }

    public void setCompetitionId(Long competitionId) {
        this.competitionId = competitionId;
    }

    public Long getCompetitionEditionId() {
        return competitionEditionId;
    }

    public void setCompetitionEditionId(Long competitionEditionId) {
        this.competitionEditionId = competitionEditionId;
    }

    public Integer getRound() {
        return round;
    }

    public void setRound(Integer round) {
        this.round = round;
    }

    /**
     * Match Revenue Getters and Setters (v1.0)
     * 
     * Revenue from ticket sales (for home club)
     */
    public BigDecimal getMatchRevenue() {
        return matchRevenue != null ? matchRevenue : BigDecimal.ZERO;
    }

    public void setMatchRevenue(BigDecimal matchRevenue) {
        this.matchRevenue = matchRevenue;
    }
    
    // Bracket tracking getters and setters (v1.0 - Complete Cup Bracket System)
    public Long getParentMatch1Id() {
        return parentMatch1Id;
    }
    
    public void setParentMatch1Id(Long parentMatch1Id) {
        this.parentMatch1Id = parentMatch1Id;
    }
    
    public Long getParentMatch2Id() {
        return parentMatch2Id;
    }
    
    public void setParentMatch2Id(Long parentMatch2Id) {
        this.parentMatch2Id = parentMatch2Id;
    }
    
    public Integer getBracketPosition() {
        return bracketPosition;
    }
    
    public void setBracketPosition(Integer bracketPosition) {
        this.bracketPosition = bracketPosition;
    }
    
    public String getBracketPath() {
        return bracketPath;
    }
    
    public void setBracketPath(String bracketPath) {
        this.bracketPath = bracketPath;
    }

    /** @return the neutral ground's data id, or null when the match is at the home club's ground (P2-14) */
    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public FriendlyTerms getFriendlyTerms() {
        return friendlyTerms;
    }

    public void setFriendlyTerms(FriendlyTerms friendlyTerms) {
        this.friendlyTerms = friendlyTerms;
    }

    /** FRIENDLY-MOTIVE: the bundle key of why the committee arranged this friendly, or null. */
    public String getMotiveWhyKey() {
        return motiveWhyKey;
    }

    public void setMotiveWhyKey(String motiveWhyKey) {
        this.motiveWhyKey = motiveWhyKey;
    }

    public java.math.BigDecimal getAdmissionCharged() {
        return admissionCharged;
    }

    public void setAdmissionCharged(java.math.BigDecimal admissionCharged) {
        this.admissionCharged = admissionCharged;
    }

    /** GRD-02: the pounds that went missing at the gate (zero when none) */
    public java.math.BigDecimal getGateMissing() {
        return gateMissing != null ? gateMissing : java.math.BigDecimal.ZERO;
    }

    public void setGateMissing(java.math.BigDecimal gateMissing) {
        this.gateMissing = gateMissing;
    }

    public ExpectedGate getExpectedGate() {
        return expectedGate;
    }

    public void setExpectedGate(ExpectedGate expectedGate) {
        this.expectedGate = expectedGate;
    }

    /** G-13: the visitors' guarantee of a played friendly in pounds; null until booked. */
    public java.math.BigDecimal getGuarantee() {
        return guarantee;
    }

    public void setGuarantee(java.math.BigDecimal guarantee) {
        this.guarantee = guarantee;
    }

    /** @return true for a test match between the divisions (LG-1892f) */
    public boolean isTestMatch() {
        return Boolean.TRUE.equals(testMatch);
    }

    public Boolean getTestMatch() {
        return testMatch;
    }

    public Boolean getExtraTime() {
        return extraTime;
    }

    public void setExtraTime(Boolean extraTime) {
        this.extraTime = extraTime;
    }

    public Integer getShootoutHome() {
        return shootoutHome;
    }

    public Integer getShootoutAway() {
        return shootoutAway;
    }

    /** ER66-09: the kicks scored in the shoot-out that settled the tie after this match (null: none). */
    public void setShootout(Integer home, Integer away) {
        this.shootoutHome = home;
        this.shootoutAway = away;
    }

    public String getShootoutKicks() {
        return shootoutKicks;
    }

    public void setShootoutKicks(String shootoutKicks) {
        this.shootoutKicks = shootoutKicks;
    }

    public void setTestMatch(Boolean testMatch) {
        this.testMatch = testMatch;
    }

    /** E-17: the match's events in their compact saved form, null when none (instant engine, older save). */
    public String getEventLog() {
        return eventLog;
    }

    public void setEventLog(String eventLog) {
        this.eventLog = eventLog;
    }

    /** F-06: the match's ratings in their compact saved form, null when none. */
    public String getRatings() {
        return ratings;
    }

    public void setRatings(String ratings) {
        this.ratings = ratings;
    }

    /** CONT-07: the match's competition kind; {@link CompetitionKind#DOMESTIC} when unset (older saves). */
    public CompetitionKind getCompetitionKind() {
        return CompetitionKind.of(competitionKind);
    }

    /** CONT-07: sets the competition kind (domestic is stored as null, so a domestic match saves as before). */
    public void setCompetitionKind(CompetitionKind kind) {
        this.competitionKind = kind == null ? null : kind.saved();
    }

    /** CONT-07: true for a tie of a continental club competition. */
    public boolean isContinental() {
        return getCompetitionKind() == CompetitionKind.CONTINENTAL;
    }

    public String getStats() {
        return stats;
    }

    public void setStats(String stats) {
        this.stats = stats;
    }

    public String getManCounts() {
        return manCounts;
    }

    public void setManCounts(String manCounts) {
        this.manCounts = manCounts;
    }

    /** F-07: engine version that played the match, null when unknown. */
    public String getEngineVersion() {
        return engineVersion;
    }

    public void setEngineVersion(String engineVersion) {
        this.engineVersion = engineVersion;
    }

    /** E-19d: the ECS tick profile the match was played at, null when unknown (30 Hz). */
    public String getTickProfile() {
        return tickProfile;
    }

    public void setTickProfile(String tickProfile) {
        this.tickProfile = tickProfile;
    }

    /** F-07: the encoded manager's orders of the match, null when none. */
    public String getOrders() {
        return orders;
    }

    public String getEngineSnapshot() {
        return engineSnapshot;
    }

    public void setEngineSnapshot(String engineSnapshot) {
        this.engineSnapshot = engineSnapshot;
    }

    public String getUnderstanding() {
        return understanding;
    }

    public void setUnderstanding(String understanding) {
        this.understanding = understanding;
    }

    public Long getSeed() {
        return seed;
    }

    public void setSeed(Long seed) {
        this.seed = seed;
    }

    public void setOrders(String orders) {
        this.orders = orders;
    }

    /** E-05: the exhibition lamp plan, null on an ordinary match. */
    public ExhibitionPlan getExhibition() {
        return exhibition;
    }

    public void setExhibition(ExhibitionPlan exhibition) {
        this.exhibition = exhibition;
    }

    /** E-06: the occasion kind ("gala", "ground-opening"), null for none. */
    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public String getGalaKind() {
        return galaKind;
    }

    public void setGalaKind(String galaKind) {
        this.galaKind = galaKind;
    }

    public Integer getGalaCostShillings() {
        return galaCostShillings;
    }

    public void setGalaCostShillings(Integer galaCostShillings) {
        this.galaCostShillings = galaCostShillings;
    }

    public java.math.BigDecimal getGalaBonusTaken() {
        return galaBonusTaken;
    }

    public void setGalaBonusTaken(java.math.BigDecimal galaBonusTaken) {
        this.galaBonusTaken = galaBonusTaken;
    }

    /** E-05: the kick-off hour set from an exhibition plan; null = the friendly default. */
    public Integer getKickOffHour() {
        return kickOffHour;
    }

    public void setKickOffHour(Integer kickOffHour) {
        this.kickOffHour = kickOffHour;
    }

    /** E-05 (S10): the minute the match was abandoned, null when it was played out. */
    public Integer getAbandonedAtMinute() {
        return abandonedAtMinute;
    }

    public void setAbandonedAtMinute(Integer abandonedAtMinute) {
        this.abandonedAtMinute = abandonedAtMinute;
    }

    public String getAbandonedWhy() {
        return abandonedWhy;
    }

    public void setAbandonedWhy(String abandonedWhy) {
        this.abandonedWhy = abandonedWhy;
    }

    public Integer getDarkVoids() {
        return darkVoids;
    }

    public void setDarkVoids(Integer darkVoids) {
        this.darkVoids = darkVoids;
    }

    public Integer getDarkVoidMinute() {
        return darkVoidMinute;
    }

    public void setDarkVoidMinute(Integer darkVoidMinute) {
        this.darkVoidMinute = darkVoidMinute;
    }

    public String getDarkVoidScore() {
        return darkVoidScore;
    }

    public void setDarkVoidScore(String darkVoidScore) {
        this.darkVoidScore = darkVoidScore;
    }

    public String getDarkVoidWhy() {
        return darkVoidWhy;
    }

    public void setDarkVoidWhy(String darkVoidWhy) {
        this.darkVoidWhy = darkVoidWhy;
    }

    public DarkGate getDarkGate() {
        return darkGate;
    }

    public void setDarkGate(DarkGate darkGate) {
        this.darkGate = darkGate;
    }

    public LocalDateTime getPostponedFrom() {
        return postponedFrom;
    }

    public void setPostponedFrom(LocalDateTime postponedFrom) {
        this.postponedFrom = postponedFrom;
    }

    public Integer getPostponements() {
        return postponements;
    }

    public void setPostponements(Integer postponements) {
        this.postponements = postponements;
    }

    public String getCharity() {
        return charity;
    }

    public void setCharity(String charity) {
        this.charity = charity;
    }

    public String getPostponedWhy() {
        return postponedWhy;
    }

    public void setPostponedWhy(String postponedWhy) {
        this.postponedWhy = postponedWhy;
    }

    public Boolean getGroundRisk() {
        return groundRisk;
    }

    public void setGroundRisk(Boolean groundRisk) {
        this.groundRisk = groundRisk;
    }
}
