package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Person v1
 * 
 *  - Holds the data for each one of the persons in game: Players, Managers, Staff, etc.
 * 
 * @author Geomancer86
 */
public class Person implements Serializable {

    private static final long serialVersionUID = 2212901640133697781L;

    /** UXP-19: set on the page-person of a committee man (built on demand, never saved); null for a real person */
    private transient CommitteeMember seat;

    public CommitteeMember getSeat() {
        return seat;
    }

    public void setSeat(CommitteeMember seat) {
        this.seat = seat;
    }

    private Long id;


    // stable data id from the game data (P2-4, D11); null for objects made during play
    private String dataId;
    private String name;
    private String lastname;
    
    /**
     * Birth Date
     */
    private LocalDateTime birthDate;
    
    /**
     * Birth Place
     */
    private Country country;
    private State state;
    private City city;
    
    /**
     * NOTE: we keep track of the IDs for saving and loading / serializing, 
     * 
     *          and then we load the transient objects if/when needed
     */
    private Long currentClubId;
    /** R-05: the club he last left (G-04 rollover), for the May "not retained" lists; optional in saves */
    private Long previousClubId;
    /** AGE-01: the season (its first year) at whose close he retired, null while he plays on; optional in saves */
    private Integer retiredSeason;
    
    private Profession primaryProfession;
    private Country currentCountry;
    
    /**
     * Reputation (v1.0: basic)
     * Range: 0-100
     * Default: 50 (neutral)
     */
    private Integer reputation = 50;

    /** FIX-SUCC-FAME: his name as a player, kept when he takes a secretary's post (then {@link #reputation} is his standing in the role); optional in saves */
    private Integer playingFame;

    /**
     * CAREER-02: why his standing moved, the last lines (one per season or event, "year;change;reason,reason");
     * optional in saves (null reads as empty); see {@code engine/jobs/FameLog}.
     */
    private List<String> fameLog;

    /** TRF-03: the bars laid on him (an SFA ban, later strike, outlaw and defector bans); optional in saves (null: none) */
    private List<PersonBar> bars;

    /**
     * TRF-12: the country (a data id) he lives in and the day he arrived there, set when he moves to a club abroad (the
     * residency clock of {@code engine/recruitment/Residency}); optional in saves (null: he has always lived where he
     * plays, the clock is not running).
     */
    private String residentIn;
    private LocalDateTime residentSince;

    /**
     * TRF-15: the country (a data id) whose national side he was lost to, and the day: a strict amateur of that body
     * who turned professional abroad ({@code engine/recruitment/StateFootball#turnedPro}); optional in saves (null:
     * never lost). The national side's call-ups read it ({@code engine/internationals/CallUps}).
     */
    private String amateurLostTo;
    private LocalDateTime amateurLostSince;
    
    /**
     * Job Applications (v1.0)
     * List of active application IDs
     */
    private List<Long> activeApplicationIds = new ArrayList<>();
    
    /**
     * Pending Job Offers (v1.0)
     * List of pending offer IDs
     */
    private List<Long> pendingOfferIds = new ArrayList<>();
    
    /**
     * Application tracking (v1.0)
     * Limit: 3 applications per week
     */
    private LocalDateTime lastJobApplicationDate;
    private Integer applicationsThisWeek = 0;

    /**
     * R-11a (design §10.1, saves v3): the languages he speaks, understands and reads/writes (levels 0-4), his home
     * language, the rate area he was born in and the country his parents came from (null = his own). Generated from
     * his upbringing only ({@code LanguageGenerator}), never from football ability.
     */
    private List<com.rndmodgames.futtoboru.data.language.LanguageSkill> languages = new ArrayList<>();
    private String homeLanguage;
    private String birthArea;
    private String parentsOrigin;
    /**
     * RG-5 (D75, REGENS.md §4.6): the regen profile he takes after ({@code A:<data id>} or {@code B:<key>}, the source
     * letter first); null for every man who is not a regen. Hidden: never shown before the press names the likeness
     * (RG-8). Optional, no save bump.
     */
    private String regenOf;

    /** R-09: how he judges a footballer (staff, the secretary), null for a man who has never been asked to judge */
    private StaffJudgement judgement;

    /** CAREER-07: his background data id ({@code system.newgame.Backgrounds}); null (old saves) is the clerk */
    private String backgroundId;
    /** CAREER-04a: the skills he learns by doing (negotiating, administration, press, tactics) and their ledger; optional */
    private SecretaryCraft craft;
    /** CAREER-12: the secretary he succeeded / who succeeded him (person ids); optional */
    private Long predecessorId;
    private Long successorId;
    /** CAREER-12: the committee's goodwill a successful predecessor left him (confidence points, once); optional */
    private Integer legacyTrust;
    /** SUCC-11: the old man who stayed on the committee backs (or, disgraced, harms) his successor: name, weekly points, until; optional */
    private String backerName;
    private Integer backingWeekly;
    private LocalDateTime backingUntil;
    /** SUCC-02: the fan standing a predecessor's legacy left him at his club (points, may be negative); optional */
    private Integer legacyFans;
    /** SUCC-06: the schooling path an heir had as a boy ({@code ground-staff}, {@code grammar}, {@code trade}); optional */
    private String schooling;
    /** SUCC-08: his standing with the fans of each club he has held the top post at (club id to standing); optional */
    private java.util.Map<Long, ManagerFans> managerFans;
    /** CAREER-12: the retirement letters sent to him (1 may retire, 2 asked to); optional */
    private Integer retirementLetter;
    /** CAREER-12: since when he has had no post (first seen); optional */
    private LocalDateTime joblessSince;

    /**
     * MGR-03b (D73, MANAGER_CAREER §6): the title his engagement as a club's top post names, a ladder rung
     * ({@code secretary}, {@code secretary-manager}, {@code manager}): his club's rung when he took the post (an old
     * save's {@code manager} loads as {@code secretary-manager}). It changes only by a new engagement (MGR-07's letter
     * later). Optional: null for a man who never held a top post.
     */
    private String contractTitle;

    /**
     * SUCC-05 (D83, SUCCESSION_V2 3.1, 8; save 14): the player's man's wife, children and brothers and sisters and the
     * marriage letters' state ({@code engine/career/FamilyLife}). Optional: null for every man without one.
     */
    private Family family;

    /** @return his family, or null when he has none yet */
    public Family getFamily() {
        return family;
    }

    public void setFamily(Family family) {
        this.family = family;
    }

    /** SUCC-05: his family, made now when he had none */
    public Family family() {
        if (family == null) {
            family = new Family();
        }
        return family;
    }

    public String getContractTitle() {
        return contractTitle;
    }

    public void setContractTitle(String contractTitle) {
        this.contractTitle = contractTitle;
    }

    public Long getPredecessorId() {
        return predecessorId;
    }

    public void setPredecessorId(Long predecessorId) {
        this.predecessorId = predecessorId;
    }

    public Long getSuccessorId() {
        return successorId;
    }

    public void setSuccessorId(Long successorId) {
        this.successorId = successorId;
    }

    public String getBackerName() {
        return backerName;
    }

    /** SUCC-11: signed confidence points a week while {@link #getBackingUntil()} lasts (0: none) */
    public int getBackingWeekly() {
        return backingWeekly != null ? backingWeekly : 0;
    }

    public LocalDateTime getBackingUntil() {
        return backingUntil;
    }

    public void setBacking(String backerName, Integer weekly, LocalDateTime until) {
        this.backerName = backerName;
        this.backingWeekly = weekly;
        this.backingUntil = until;
    }

    public int getLegacyTrust() {
        return legacyTrust != null ? legacyTrust : 0;
    }

    public void setLegacyTrust(Integer legacyTrust) {
        this.legacyTrust = legacyTrust;
    }

    public String getSchooling() {
        return schooling;
    }

    public void setSchooling(String schooling) {
        this.schooling = schooling;
    }

    public int getLegacyFans() {
        return legacyFans != null ? legacyFans : 0;
    }

    public void setLegacyFans(Integer legacyFans) {
        this.legacyFans = legacyFans;
    }

    /** SUCC-08: his record and standing at this club, or null when he has none yet */
    public ManagerFans managerFansAt(Long clubId) {
        return managerFans == null || clubId == null ? null : managerFans.get(clubId);
    }

    /** SUCC-08: his record and standing at this club, created on first use */
    public ManagerFans managerFansOrCreate(Long clubId) {
        if (managerFans == null) {
            managerFans = new java.util.LinkedHashMap<>();
        }
        return managerFans.computeIfAbsent(clubId, k -> new ManagerFans());
    }

    public int getRetirementLetter() {
        return retirementLetter != null ? retirementLetter : 0;
    }

    public void setRetirementLetter(Integer retirementLetter) {
        this.retirementLetter = retirementLetter;
    }

    public LocalDateTime getJoblessSince() {
        return joblessSince;
    }

    public void setJoblessSince(LocalDateTime joblessSince) {
        this.joblessSince = joblessSince;
    }
    /** CAREER-08: his men's view of him, -100..+100; null = neutral (optional in saves); see {@code engine/career/DressingRoom} */
    private Double dressingRoom;
    /** CAREER-08: why it moved, the last lines ("year;change x10;source"); and his spells in posts ("club;name;from;to;end;honours") */
    private List<String> dressingRoomWhy;
    private List<String> spells;
    /** CAREER-10: his honours ("year;kind;clubId;club"), optional in saves */
    private List<String> honours;

    //
    public Person() {
        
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

    public String getLastname() {
        return lastname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }

    public LocalDateTime getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDateTime birthDate) {
        this.birthDate = birthDate;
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

    public Profession getPrimaryProfession() {
        return primaryProfession;
    }

    public void setPrimaryProfession(Profession primaryProfession) {
        this.primaryProfession = primaryProfession;
    }

    public Country getCurrentCountry() {
        return currentCountry;
    }

    public void setCurrentCountry(Country currentCountry) {
        this.currentCountry = currentCountry;
    }

    public Long getCurrentClubId() {
        return currentClubId;
    }

    public Integer getRetiredSeason() {
        return retiredSeason;
    }

    public void setRetiredSeason(Integer retiredSeason) {
        this.retiredSeason = retiredSeason;
    }

    public boolean isRetired() {
        return retiredSeason != null;
    }

    public Long getPreviousClubId() {
        return previousClubId;
    }

    public void setPreviousClubId(Long previousClubId) {
        this.previousClubId = previousClubId;
    }

    public void setCurrentClubId(Long currentClubId) {
        this.currentClubId = currentClubId;
    }
    
    /**
     * Job System Getters and Setters (v1.0)
     */
    public Integer getReputation() {
        if (reputation == null) {
            reputation = 50; // Default
        }
        return reputation;
    }

    public void setReputation(Integer reputation) {
        this.reputation = reputation;
    }

    /** @return his fame as a player once he has left the pitch for the secretary's desk; null when none was kept */
    public Integer getPlayingFame() {
        return playingFame;
    }

    public void setPlayingFame(Integer playingFame) {
        this.playingFame = playingFame;
    }

    public List<String> getFameLog() {
        if (fameLog == null) {
            fameLog = new ArrayList<>();
        }
        return fameLog;
    }

    public void setFameLog(List<String> fameLog) {
        this.fameLog = fameLog;
    }

    public List<Long> getActiveApplicationIds() {
        if (activeApplicationIds == null) {
            activeApplicationIds = new ArrayList<>();
        }
        return activeApplicationIds;
    }

    public void setActiveApplicationIds(List<Long> activeApplicationIds) {
        this.activeApplicationIds = activeApplicationIds;
    }

    public List<Long> getPendingOfferIds() {
        if (pendingOfferIds == null) {
            pendingOfferIds = new ArrayList<>();
        }
        return pendingOfferIds;
    }

    public void setPendingOfferIds(List<Long> pendingOfferIds) {
        this.pendingOfferIds = pendingOfferIds;
    }

    public LocalDateTime getLastJobApplicationDate() {
        return lastJobApplicationDate;
    }

    public void setLastJobApplicationDate(LocalDateTime lastJobApplicationDate) {
        this.lastJobApplicationDate = lastJobApplicationDate;
    }

    public Integer getApplicationsThisWeek() {
        if (applicationsThisWeek == null) {
            applicationsThisWeek = 0;
        }
        return applicationsThisWeek;
    }

    public void setApplicationsThisWeek(Integer applicationsThisWeek) {
        this.applicationsThisWeek = applicationsThisWeek;
    }

    /**
     * Utility: Check if can apply for more jobs this week
     * 
     * @param currentGameDate The current game date (not real-world time)
     * @return true if can apply, false if limit reached
     */
    public boolean canApplyForJob(LocalDateTime currentGameDate) {
        if (currentGameDate == null) {
            // Fallback to real-world time if game date not available (shouldn't happen)
            currentGameDate = LocalDateTime.now();
        }
        
        // Reset counter if new week
        if (lastJobApplicationDate != null) {
            LocalDateTime weekAgo = currentGameDate.minusDays(7);
            if (lastJobApplicationDate.isBefore(weekAgo)) {
                applicationsThisWeek = 0;
            }
        }
        return getApplicationsThisWeek() < com.rndmodgames.futtoboru.data.jobs.JobConstants.MAX_APPLICATIONS_PER_WEEK;
    }
    
    /**
     * Legacy method for backward compatibility - uses real-world time (not recommended)
     * @deprecated Use canApplyForJob(LocalDateTime) instead
     */
    @Deprecated
    public boolean canApplyForJob() {
        return canApplyForJob(LocalDateTime.now());
    }

    /**
     * Utility: Increment application counter
     * 
     * @param currentGameDate The current game date (not real-world time)
     */
    public void incrementApplicationCount(LocalDateTime currentGameDate) {
        if (currentGameDate == null) {
            // Fallback to real-world time if game date not available (shouldn't happen)
            currentGameDate = LocalDateTime.now();
        }
        
        if (canApplyForJob(currentGameDate)) {
            setApplicationsThisWeek(getApplicationsThisWeek() + 1);
            lastJobApplicationDate = currentGameDate;
        }
    }
    
    /**
     * Legacy method for backward compatibility - uses real-world time (not recommended)
     * @deprecated Use incrementApplicationCount(LocalDateTime) instead
     */
    @Deprecated
    public void incrementApplicationCount() {
        incrementApplicationCount(LocalDateTime.now());
    }

    public String getDataId() {
        return dataId;
    }

    /** @return his languages, home language first (never null; empty until generated) */
    public List<com.rndmodgames.futtoboru.data.language.LanguageSkill> getLanguages() {
        if (languages == null) {
            languages = new ArrayList<>();
        }
        return languages;
    }

    public void setLanguages(List<com.rndmodgames.futtoboru.data.language.LanguageSkill> languages) {
        this.languages = languages == null ? new ArrayList<>() : languages;
    }

    /** @return the skill in one language, or null when he has none */
    public com.rndmodgames.futtoboru.data.language.LanguageSkill getLanguage(String languageId) {
        for (com.rndmodgames.futtoboru.data.language.LanguageSkill s : getLanguages()) {
            if (s.getLanguage() != null && s.getLanguage().equals(languageId)) {
                return s;
            }
        }
        return null;
    }

    /** @return the language data id he grew up speaking at home, or null before generation */
    public String getHomeLanguage() {
        return homeLanguage;
    }

    public void setHomeLanguage(String homeLanguage) {
        this.homeLanguage = homeLanguage;
    }

    /** @return the rate area ({@code areas.json}) he was born in, or null (born abroad, or not generated) */
    public String getBirthArea() {
        return birthArea;
    }

    public void setBirthArea(String birthArea) {
        this.birthArea = birthArea;
    }

    /** @return the country data id his parents came from when not his own, else null */
    /** RG-5: the regen profile id he takes after, or null */
    public String getRegenOf() {
        return regenOf;
    }

    public void setRegenOf(String regenOf) {
        this.regenOf = regenOf;
    }

    public String getParentsOrigin() {
        return parentsOrigin;
    }

    public void setParentsOrigin(String parentsOrigin) {
        this.parentsOrigin = parentsOrigin;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    /** @return his judging skills and bias (R-09), or null */
    public StaffJudgement getJudgement() {
        return judgement;
    }

    public void setJudgement(StaffJudgement judgement) {
        this.judgement = judgement;
    }

    /** @return the data id of his background (CAREER-07), or null for none (the clerk) */
    public String getBackgroundId() {
        return backgroundId;
    }

    public void setBackgroundId(String backgroundId) {
        this.backgroundId = backgroundId;
    }

    /** CAREER-04a: his craft, made on first use (old saves: none until he does something) */
    public SecretaryCraft getCraft() {
        return craft;
    }

    public void setCraft(SecretaryCraft craft) {
        this.craft = craft;
    }

    /** CAREER-04a: his craft, made now when he had none */
    public SecretaryCraft craft() {
        if (craft == null) {
            craft = new SecretaryCraft();
        }
        return craft;
    }

    // ---- CAREER-08 (kept together): dressing room and spells, optional and null-safe

    /** @return his men's view of him, -100..+100 (0, neutral, for null) */
    public double getDressingRoom() {
        return dressingRoom == null ? 0 : dressingRoom;
    }

    public void setDressingRoom(Double dressingRoom) {
        this.dressingRoom = dressingRoom;
    }

    public List<String> getDressingRoomWhy() {
        if (dressingRoomWhy == null) {
            dressingRoomWhy = new ArrayList<>();
        }
        return dressingRoomWhy;
    }

    public List<String> getSpells() {
        if (spells == null) {
            spells = new ArrayList<>();
        }
        return spells;
    }

    /** CAREER-10: his honours, one string each (see {@code Honours}) */
    public List<String> getHonours() {
        if (honours == null) {
            honours = new ArrayList<>();
        }
        return honours;
    }

    /** TRF-03: the bars laid on him, oldest first (see {@code engine/recruitment/Bars}) */
    public List<PersonBar> getBars() {
        if (bars == null) {
            bars = new ArrayList<>();
        }
        return bars;
    }

    /** @return true when he carries any bar at all, without making the list */
    public boolean hasBars() {
        return bars != null && !bars.isEmpty();
    }

    /** TRF-12: the country he lives in since {@link #getResidentSince()}; null when no move abroad set it */
    public String getResidentIn() {
        return residentIn;
    }

    public void setResidentIn(String residentIn) {
        this.residentIn = residentIn;
    }

    /** TRF-12: the day he arrived in {@link #getResidentIn()}; null when no move abroad set it */
    public LocalDateTime getResidentSince() {
        return residentSince;
    }

    public void setResidentSince(LocalDateTime residentSince) {
        this.residentSince = residentSince;
    }

    /** TRF-15: the national side he was lost to by turning professional abroad (a country data id), or null */
    public String getAmateurLostTo() {
        return amateurLostTo;
    }

    public void setAmateurLostTo(String amateurLostTo) {
        this.amateurLostTo = amateurLostTo;
    }

    /** TRF-15: the day he was lost to {@link #getAmateurLostTo()}; null when never lost */
    public LocalDateTime getAmateurLostSince() {
        return amateurLostSince;
    }

    public void setAmateurLostSince(LocalDateTime amateurLostSince) {
        this.amateurLostSince = amateurLostSince;
    }
}
