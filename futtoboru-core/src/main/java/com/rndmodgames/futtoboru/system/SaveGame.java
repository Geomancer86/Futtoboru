package com.rndmodgames.futtoboru.system;

import java.beans.Transient;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.system.data.IdAllocator;

/**
 * Save Game v1
 *  
 *  - Player Owner
 *      - Password if Set
 *  
 *  - Game Creation Time
 *  - Last Saved Time
 *      - If not saved once don't allow to Continue Game
 *  
 *  - Selected Countries
 *  - Selected Leagues
 *  - Clubs & Players Database
 *  - Staff Database
 *  - Other Relevant Data to Ensure 100% Saving & Restoring Game Feature
 * 
 * @author Geomancer86
 */
public class SaveGame implements Serializable {

    private static final long serialVersionUID = -5607039189697722153L;

    /**
     * Owner
     *      > Current Club
     *      
     */
    private Person owner;
    
    /**
     * This is the selection of countries that the player selected to be simulated on a New Game
     */
    private List<Country> selectedCountries = new ArrayList<>();
    
    // Game Start Date and Current Game Date (Working)
    private LocalDateTime gameStartDate;
    private LocalDateTime gameDate;
    
    /**
     * We need to Save and Track updated data, the data on Database is mostly static
     * 
     *  - TODO
     *      - save current main authority and keep track of authority hierarchies as new authorities are created and power shifts
     *      - save current leagues
     *      - save current clubs
     *      
     *  - TODO: when the game is being played we have to make sure we always use the most recent/updated data version and not the original static data from the DatabaseLoader
     */
    private Authority mainAuthority;

    /**
     * C2-04 (D73, COMPETITIONS_V2 §3, §4.3): every live governing body that runs leagues, the main authority first
     * ({@link #getBodies}). {@link com.rndmodgames.futtoboru.engine.season.Leagues#all} iterates these, not one body's
     * list. A save of version 7 or older gets {@code [mainAuthority]} from its migration (SAVE_VERSION 8).
     */
    private List<Authority> bodies = new ArrayList<>();
    
    /**
     * Competitions
     */
    private List<Competition> allCups = new ArrayList<>();
    private List<Competition> allLeagues = new ArrayList<>();

    /** CHARITY-01: the charity cups of the seasons played (their Competitions are in {@link #allCups}); null in an older save. */
    private List<com.rndmodgames.futtoboru.data.CharityRecord> charityRecords;
    
    private Boolean isSaved = false; // default to unsaved game
    
    /**
     * Inbox Support
     * 
     *  - Inbox Message
     *  - LocalDateTime messageDate;
     *  - Boolean isRead;
     *  - Boolean isDeleted;
     *  
     *  - Person remitent;
     *  
     *  - String messageText;
     *      - Support for Markup & Coloring
     *      - Support for [BUTTONS] redirecting to an existing window + options, for example personDetails(player)
     *      - Support for [OPTIONS] with different outcomes [YES/NO] [MULTIPLE] [ETC] 
     *  
     *
     * Script Support
     *  
     *  - Scripts will be loaded during new game when picking a Season, and will need to be saved within the SaveGame
     *      until they are fired.
     *  
     *  - Some events will allow the player to decide, for example: other clubs got historically relegated, but the player can choose to keep it in the league 
     *  
     *  
     * Inbox Manager
     * 
     * Scripts Manager
     *  - Basic Script:
     *      - Forms The League on [X DATE] with [X CLUBS] and [X RULES]
     */
    private List<Message> allMessages = new ArrayList<>();
    
    /**
     * Scheduled Messages (v2.0)
     * 
     * Messages that are scheduled for future delivery.
     * These are moved to allMessages when their scheduledDate is reached.
     */
    private List<Message> scheduledMessages = new ArrayList<>();
    
    /**
     * Ids of the era events (EraProfile) already announced in the inbox (G-11). Optional: null in older saves.
     */
    private List<String> announcedEraEvents = new ArrayList<>();

    /**
     * GP-16: the letter kinds (message types) whose one-time help line was already shown in this career. Optional:
     * null in older saves ({@link #getSeenLetterKinds()} makes it), so no save version bump.
     */
    private List<String> seenLetterKinds;

    /** @return the letter kinds whose first-time help line was shown (never null; mutable) */
    public List<String> getSeenLetterKinds() {
        if (seenLetterKinds == null) {
            seenLetterKinds = new ArrayList<>();
        }
        return seenLetterKinds;
    }

    /**
     * POL-26b (QOL-B3a): the matches whose unpicked team sheet already stopped a run (once per match, kept across a
     * load). Optional: null in older saves ({@link #getSheetStoppedMatches()} makes it), so no save version bump.
     */
    private List<Long> sheetStoppedMatches;

    /** @return the ids of the matches whose unpicked-sheet stop was already given (never null; mutable) */
    public List<Long> getSheetStoppedMatches() {
        if (sheetStoppedMatches == null) {
            sheetStoppedMatches = new ArrayList<>();
        }
        return sheetStoppedMatches;
    }

    /** FS-01: the guided pre-season's progress. Optional: null in older saves ({@link #getPreseason()} makes it). */
    private com.rndmodgames.futtoboru.data.PreseasonProgress preseason;

    /** @return the guided pre-season's progress (never null) */
    public com.rndmodgames.futtoboru.data.PreseasonProgress getPreseason() {
        if (preseason == null) {
            preseason = new com.rndmodgames.futtoboru.data.PreseasonProgress();
        }
        return preseason;
    }

    /** ALL-01b: the Football Alliance's founding (invitations, answers, outcome). Optional: null in older saves. */
    private com.rndmodgames.futtoboru.data.LeagueFounding allianceFounding;

    /** @return the Alliance's founding, or null before it was first tried */
    public com.rndmodgames.futtoboru.data.LeagueFounding getAllianceFounding() {
        return allianceFounding;
    }

    public void setAllianceFounding(com.rndmodgames.futtoboru.data.LeagueFounding allianceFounding) {
        this.allianceFounding = allianceFounding;
    }

    /**
     * Scripts Support
     */
    private List<BasicScript> gameScripts = new ArrayList<>();
    
    /**
     * Clubs Database
     */
    private List<Club> allClubs = new ArrayList<>();
    
    /**
     * Person Database
     */
    private List<Person> allPersons = new ArrayList<>();
    
    /**
     * Player Database
     */
    private List<Player> allPlayers = new ArrayList<>();
    
    /**
     * Job System Data (v1.0)
     */
    private List<JobOpening> activeJobOpenings = new ArrayList<>();
    private List<JobApplication> allApplications = new ArrayList<>();
    private List<JobOffer> pendingOffers = new ArrayList<>();
    
    /**
     * Attribute Tracking System (v1.0)
     * Stores weekly snapshots of player attributes for change tracking
     */
    private List<PlayerAttributeSnapshot> playerAttributeSnapshots = new ArrayList<>();
    
    /**
     * Runtime ids of every object made during play (P2-4): starts at IdAllocator.GAME_START, saved with the game
     */
    private IdAllocator idAllocator = new IdAllocator(IdAllocator.GAME_START);

    /**
     * POL-03: ids of inbox letters, from IdAllocator.LETTER_START, saved with the game (an older save has none: it
     * starts there, above every letter it holds, see {@link #reserveLetterIds()})
     */
    private IdAllocator letterIdAllocator = new IdAllocator(IdAllocator.LETTER_START);

    /**
     * The save slot's name (P2-5): set when the game is saved or loaded, not saved inside the game itself
     * (it is in the save file's summary)
     */
    private transient String saveName;

    /** START-AUG: the committee runs the player's club while an August start plays the close season (never saved) */
    private transient boolean committeeInCharge;

    /** The seed of the game's root random source (P2-0): saved, and restored when the game is loaded */
    private Long seed;

    /**
     * C2-10 (D73 Q4): {@code dated} when the career's cup ties follow each competition's dated tie rules
     * ({@link com.rndmodgames.futtoboru.engine.cup.TieRules}); null or {@code legacy} (every older save) keeps the
     * pre-C2-10 path: one replay, then the coin.
     */
    private String tieRules;

    /**
     * G-04: men without a club (not retained, or declined their club's terms) at a season rollover. Before
     * retain and transfer (1893-94) any club may sign them; clubs short of men sign from here first.
     */
    private List<Player> freeAgents = new ArrayList<>();

    /** G-04: the season of the engagements running now (1888 = 1888-89); null until the contract manager first runs */
    private Integer contractsSeason;

    /** G-04: the season whose retained list has been opened (its letter sent) */
    private Integer retainedListSeason;

    /**
     * R-03: the men of the candidate pools, every region (engine/recruitment/CandidatePools). Optional in saves: a
     * save without them gets this season's pools on load.
     */
    private List<com.rndmodgames.futtoboru.data.recruitment.Candidate> candidates = new ArrayList<>();

    /** R-03: the season (start year) the pools were last built for, and the month (yyyy-mm) of the last arrivals */
    private Integer candidatePoolSeason;
    private String candidateArrivalsMonth;

    /**
     * R-04: what the player's club's observers have seen of other men (minutes per observer and man,
     * engine/recruitment/Perception). Optional in saves: a save without it gets the club's played matches on load.
     */
    private List<com.rndmodgames.futtoboru.data.recruitment.Knowledge> knowledge = new ArrayList<>();
    /** R-04: true once the club's matches played before R-04 have been counted (Perception.ensure) */
    private Boolean knowledgeCounted;
    /** R-04: lookup of {@link #knowledge} by (observer, man); rebuilt when missing (never saved) */
    private transient java.util.Map<String, com.rndmodgames.futtoboru.data.recruitment.Knowledge> knowledgeIndex;

    /**
     * R-05: the men who reached each club (letters, adverts, tips, agents, "not retained" lists) and its shortlist
     * (engine/recruitment/Shortlists). Optional in saves.
     */
    private List<com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry> shortlist = new ArrayList<>();
    /** R-05: the adverts clubs placed (engine/recruitment/CandidateSources). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.Advert> adverts = new ArrayList<>();
    /** R-05: the season (start year) whose May "not retained" lists went out */
    private Integer notRetainedListSeason;
    /** R-07: the terms clubs put to men (engine/recruitment/Signings). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.Offer> offers = new ArrayList<>();
    /** R-07: the registrations of men signed by R-07 (engine/recruitment/Registrations). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.Registration> registrations = new ArrayList<>();
    /** DIS-01: discipline cases of every club (engine/discipline/DisciplineCases). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.DisciplineCase> disciplineCases = new ArrayList<>();

    /** VH-6a: rumours of a man's drinking heard from observers (engine/discipline/DrinkRumours). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.DrinkRumour> drinkRumours = new ArrayList<>();

    /** WEATHER-01: the player's calls on an unfit or doubtful ground (engine/temporal/GroundCalls). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.GroundCall> groundCalls = new ArrayList<>();

    /** DIS-02: FA complaints, hearings and suspensions of every club (engine/discipline/FaCommissions). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.FaCase> faCases = new ArrayList<>();

    /** MOR-02: unhappy men's requests of every club (engine/morale/UnrestRequests). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.UnrestRequest> unrestRequests = new ArrayList<>();

    /** TRF-17: the claims for new terms after the maximum wage went (engine/contracts/WageRush). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.WageClaim> wageClaims = new ArrayList<>();

    /** MED-01: the treatment of every man hurt in a match, every club (engine/injuries/Treatments). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.Treatment> treatments = new ArrayList<>();

    /** MOR-04: the minute book of promises of a place (engine/morale/Words). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.WordPromise> promises = new ArrayList<>();

    /** R-07: close-season approaches to the player's men (engine/recruitment/Poaching). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.Approach> approaches = new ArrayList<>();
    /** TRF-07: men lent between clubs from 1966-67 (engine/recruitment/Loans), kept after the return. Optional. */
    private List<com.rndmodgames.futtoboru.data.recruitment.Loan> loans = new ArrayList<>();
    /** SCOT-PRO: men sent north to lure a Scot south before 1893 (engine/recruitment/ScotchProfessors). Optional. */
    private List<com.rndmodgames.futtoboru.data.recruitment.ScotchApproach> scotchApproaches = new ArrayList<>();
    /** ARG-PLAY-3: "amateurismo marron" cases: money or a job slipped to a man under an amateur body. Optional. */
    private List<com.rndmodgames.futtoboru.data.recruitment.UnderTheTable> underTheTable = new ArrayList<>();
    /** SCOT-PRO2: the committee's letter pointing at the Scots has been sent (once per career). Optional. */
    private Boolean scotchPointerSent;
    /** AGM-01a: the annual meeting of each club each season, the facts as they were (optional, saveVersion 3). */
    private List<com.rndmodgames.futtoboru.data.AnnualMeetingRecord> annualMeetings = new ArrayList<>();
    /** BUG-12: the men the committee would sign for the player's club on 1 May, until he answers (optional). */
    private com.rndmodgames.futtoboru.data.SigningProposal proposedSignings;
    private com.rndmodgames.futtoboru.data.CareerRecord careerRecord;
    /** RET-02e: how the player's club's retained list was settled at the last rollover (optional, saveVersion 3). */
    private com.rndmodgames.futtoboru.data.RetainedSettlement retainedSettlement;
    /** FC-01a: the fixture offers clubs wrote, open and recently answered (optional, saveVersion 3). */
    private List<com.rndmodgames.futtoboru.data.FixtureOffer> fixtureOffers = new ArrayList<>();
    /** NAT-07 (D88): the internationals played, oldest first (optional; absent in older saves). */
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalRecord.Entry> nationalRecord;
    /** NAT-08 (D88): the international tournament editions the career plays, one per competition (saveVersion 15). */
    private List<com.rndmodgames.futtoboru.engine.internationals.TournamentState> tournaments;
    /** NAT-13 (D88): each side's manager, and the appointments and dismissals the paper reports (optional). */
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalManagers.Post> nationalManagers;
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalManagers.News> nationalManagerNews;
    /** NAT-15 (D88): the player's watch list, named squad and XI for his national side (optional; absent in older saves). */
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalSideState> nationalSides;
    /** NAT-16: the national staff posts, optional (null in older saves) */
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalStaff.Slot> nationalStaff;
    /** NAT-14a (D88): the national post the player holds, with or without a club (saveVersion 16; null: none). */
    private com.rndmodgames.futtoboru.engine.internationals.NationalPost nationalPost;
    /** NAT-18 (D88): the friendlies and tour matches the player's national manager arranged (optional; absent in older saves). */
    private List<com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture> arrangedFriendlies;
    /** NATARG-14: the friendlies offered to the player's national side and his answers (optional; absent in older saves). */
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalInvites.Invite> friendlyInvites;
    /** NAT-14b (D88): the national posts open for applications (optional; absent in older saves). */
    private List<com.rndmodgames.futtoboru.engine.internationals.NationalOffers.Vacancy> nationalVacancies;
    /** QOL-12: the secretary's pencil notes, by player id as text (optional; absent in older saves). */
    private java.util.Map<String, String> playerNotes = new java.util.TreeMap<>();
    /** CRAM-WORLD: the world options the career began with (WorldOptions keys; optional, saveVersion 3). */
    private java.util.Map<String, String> world = new java.util.TreeMap<>();
    /**
     * W-03: the game's era schedule, event id to its date in force ({@code yyyy-mm-dd}) or {@code pending} (held out);
     * empty in Historical and older saves (optional, no version step). Read through {@code engine.era.EraSchedule}.
     */
    private java.util.Map<String, String> eraSchedule = new java.util.TreeMap<>();
    /** W-03: how each scheduled event came into force, id to "{@code yyyy-mm-dd how}" (historical, vote, sandbox). */
    private java.util.Map<String, String> eraLedger = new java.util.TreeMap<>();
    /** W-04: the pressure ledger, word to its last monthly levels (0-100, comma separated, oldest first); empty = not written. */
    private java.util.Map<String, String> pressureLedger = new java.util.TreeMap<>();
    /**
     * W-09: the hazards that fired, "{@code yyyy-mm-dd kind clubId}" to "{@code cause=1.25;dead=3;follow=yyyy-mm-dd}"
     * (follow becomes {@code done}); empty in Historical and older saves (optional). Read through engine.era.Hazards.
     */
    private java.util.Map<String, String> hazardLog = new java.util.TreeMap<>();
    /** W-10b: officials the FA has banned, official id to the last day of the ban (yyyy-mm-dd); empty in Historical and older saves (optional). */
    private java.util.Map<String, String> bannedOfficials = new java.util.TreeMap<>();
    /**
     * W-05: the meeting log, "{@code yyyy-mm-dd body}" to that meeting's motions ("{@code id=passed 3/4;id=failed
     * 1/4}"); empty in Historical and older saves (optional). Read through {@code engine.era.Meetings}.
     */
    private java.util.Map<String, String> meetingLog = new java.util.TreeMap<>();
    /**
     * W-13: the club delegate's book (engine/era/Delegate): the player's votes ("vote yyyy body event" to FOR, AGAINST
     * or ABSTAIN), the motion tabled each year ("table yyyy"), letters sent and the ceremonial minutes. Empty when
     * no meeting has come; optional in saves.
     */
    private java.util.Map<String, String> delegateBook = new java.util.TreeMap<>();
    /**
     * ASM-02 (D89): who holds each office with terms, key {@code body/office}, value {@code name|since|termEnd|G or H}
     * (G generated, H a sourced historical figure). Empty until the first day an office is read; optional in saves.
     */
    private java.util.Map<String, String> officeHolders = new java.util.TreeMap<>();
    /**
     * ASM-03 (D89): the blocs on the last season start, key {@code country/bloc} = the member club ids, comma separated;
     * {@code country/@} = the day they were computed. Empty until first read; optional in saves.
     */
    private java.util.Map<String, String> blocs = new java.util.TreeMap<>();
    /** ASM-10 (D89): the presidency's politics state (saveVersion 17; null in an older save or until first written). */
    private com.rndmodgames.futtoboru.engine.era.PoliticsState politics;
    /** W-13: the delegate's Standing points (0-100); null until a vote or a tabled motion first moves it. Optional. */
    private Integer delegateStanding;
    /** WHO-RUNS (D93): the answer to "who runs training": "trainer" or "manager"; null = not asked yet. Optional. */
    private String trainingRunner;
    /** DELEG-01: the standing delegation policies of every club (engine/inbox/InboxDelegate). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.DelegationPolicy> delegationPolicies = new ArrayList<>();
    /** DEL-01d: the secretary's record of each delegate's picks, per club and kind of letter (optional, no bump) */
    private List<com.rndmodgames.futtoboru.data.DelegateRecord> delegateRecords = new ArrayList<>();
    /** PAR-LINE: what rival AI clubs did that the world says aloud (wage trims, board asks); optional, older saves have none */
    private List<com.rndmodgames.futtoboru.data.AiClubEvent> aiClubEvents = new ArrayList<>();
    /** BRIEF-01 (save v20): the signing briefs filed with the clubs' transfer-fees holders (optional; older saves have none) */
    private List<com.rndmodgames.futtoboru.data.SigningBrief> signingBriefs = new ArrayList<>();
    /** SIGN-FIX-04 (save v21): the player's talks with other clubs over a man (bid, agreed fee, terms); older saves have none */
    private List<com.rndmodgames.futtoboru.data.BidTalk> bidTalks = new ArrayList<>();
    /** SIGN-FOLLOW (save v22): where the player's Signing view stands on each man (begun, a free man's draft) */
    private List<com.rndmodgames.futtoboru.data.SigningStepState> signingSteps = new ArrayList<>();
    /** W65-10: the squads of AI-only clubs, made once when their league first runs and then kept (optional, no bump) */
    private List<com.rndmodgames.futtoboru.data.AiSquad> aiSquads = new ArrayList<>();
    /** LD-08: the clubs raised from Squads to Full detail, each once, with what was generated (optional, no bump) */
    private List<com.rndmodgames.futtoboru.data.DetailUpgrade> detailUpgrades = new ArrayList<>();
    /** LD-09: men of leagues compacted down to Scores, drawn back first when a league rises (optional, no bump) */
    private List<com.rndmodgames.futtoboru.data.DormantMan> dormantMen = new ArrayList<>();
    /** LD-11: league detail changes asked for in a running game, pending then applied at the rollover (optional, no bump) */
    private List<com.rndmodgames.futtoboru.data.DetailChange> detailLedger = new ArrayList<>();
    /**
     * RG-4 (D75): the regen profile pool, source A (the record, read when the career started) and source B (men who
     * retired in this career), see {@code engine.regen.RegenProfiles}. Null in a save from before v12: the load builds
     * it from source A.
     */
    private List<com.rndmodgames.futtoboru.data.RegenProfile> regenProfiles;
    /** RG-8 (D75): hype claims about young men, raised/grown/faded by {@code engine.regen.Hype} (optional, no bump) */
    private List<com.rndmodgames.futtoboru.data.HypeClaim> hypeClaims = new ArrayList<>();
    /** RG-14 (REGENS.md §12): boys of 14-16 noted before the pools at 17 (optional, no bump; older saves: empty) */
    private List<com.rndmodgames.futtoboru.data.Boy> boys = new ArrayList<>();

    /**
     * Proposed Matches
     */
    
    // required for de-serializing
    public SaveGame() {
        
    }
    
    /**
     * Creates New Save Game
     */
    public SaveGame(Person owner, List<Country> selectedCountries) {
        
        this.owner = owner;
        this.setSelectedCountries(selectedCountries);
    }

    /**
     * Get Current Club Utility Method
     * 
     * Returns null if player is unemployed (no current club)
     */
    public Club getCurrentClub() {
        if (owner == null || owner.getCurrentClubId() == null || committeeInCharge) {
            return null; // Player is unemployed (or START-AUG: not yet at his desk, the committee runs the club)
        }
        return getClubById(owner.getCurrentClubId());
    }

    /**
     * START-AUG (D57 Q-G6): true while an August start plays the close season before the secretary arrives: the
     * player keeps his post ({@code owner.currentClubId}, so no club fills it) but no system treats his club as the
     * player's ({@link #getCurrentClub()} is null), so the committee and the AI run it as they run every other club.
     */
    public boolean isCommitteeInCharge() {
        return committeeInCharge;
    }

    public void setCommitteeInCharge(boolean committeeInCharge) {
        this.committeeInCharge = committeeInCharge;
    }
    
    /**
     * Get Club Utility Method:
     * 
     *  - During ingame, do not use DatabaseLoader as the clubs returned will be static and not the saved on file
     */
    public Club getClubById(Long id) {
        if (id == null) {
            return null; // Null ID means no club
        }
        
        if (allClubs == null) {
            return null; // No clubs loaded
        }
        
        for (Club club : allClubs) {
            if (club == null || club.getId() == null) {
                continue; // Skip null clubs or clubs with null IDs
            }
            
            if (club.getId().equals(id)) {
                return club;
            }
        }
        
        return null; // Club not found
    }

    /**
     * P2-13: lists a club in the game unless a club with its id is listed already (every per-club daily and weekly
     * step runs once per entry of {@link #getAllClubs()}).
     *
     * @return true when the club was added
     */
    public boolean addClub(Club club) {
        if (club == null) {
            return false;
        }
        if (allClubs == null) {
            allClubs = new ArrayList<>();
        }
        for (Club listed : allClubs) {
            if (listed == club || (listed != null && listed.getId() != null && listed.getId().equals(club.getId()))) {
                return false;
            }
        }
        allClubs.add(club);
        return true;
    }

    /**
     * P2-13: drops the later entries of a club listed more than once (by id, or the same object), keeping the order.
     * Saves made before P2-13 list the clubs of the selected countries twice; on load both entries are the one saved
     * club object, the one every other reference points at, so the first entry is kept.
     *
     * @return how many entries were dropped
     */
    public int removeDuplicateClubs() {
        if (allClubs == null) {
            return 0;
        }
        java.util.Set<Long> ids = new java.util.HashSet<>();
        java.util.Set<Club> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        int before = allClubs.size();
        allClubs.removeIf(c -> c != null && (!seen.add(c) || (c.getId() != null && !ids.add(c.getId()))));
        return before - allClubs.size();
    }

    /**
     * P2-13: drops the later copies of a weekly/initial attribute snapshot taken twice (same player, date and type),
     * which games with a club listed twice took for every player of that club.
     *
     * @return how many snapshots were dropped
     */
    public int removeDuplicateSnapshots() {
        if (playerAttributeSnapshots == null) {
            return 0;
        }
        java.util.Set<String> keys = new java.util.HashSet<>();
        int before = playerAttributeSnapshots.size();
        playerAttributeSnapshots.removeIf(s -> s != null
                && !keys.add(s.getPlayerId() + "@" + s.getSnapshotDate() + "@" + s.getSnapshotType()));
        return before - playerAttributeSnapshots.size();
    }

    //
    /**
     * @return the allocator for runtime ids of objects made during play (never null)
     */
    public IdAllocator getIdAllocator() {
        if (idAllocator == null) {
            idAllocator = new IdAllocator(IdAllocator.GAME_START);
        }
        return idAllocator;
    }

    public void setIdAllocator(IdAllocator idAllocator) {
        this.idAllocator = idAllocator;
    }

    /** POL-03: @return the allocator for inbox letter ids (never null; its own band, see IdAllocator.LETTER_START) */
    public IdAllocator getLetterIdAllocator() {
        if (letterIdAllocator == null) {
            letterIdAllocator = new IdAllocator(IdAllocator.LETTER_START);
        }
        return letterIdAllocator;
    }

    public void setLetterIdAllocator(IdAllocator letterIdAllocator) {
        this.letterIdAllocator = letterIdAllocator;
    }

    /** POL-03: @return a new inbox letter id; never a game id, so letters never move a match's or a man's id */
    public long nextLetterId() {
        return getLetterIdAllocator().nextId();
    }

    /**
     * POL-03: puts the letter allocator above every letter the game holds (delivered and scheduled). A save from
     * before POL-03 has no letter allocator and letters numbered by the game allocator; they keep their ids and the
     * next letter is still unique. Idempotent: a current save is already above its letters.
     */
    public void reserveLetterIds() {
        IdAllocator letters = getLetterIdAllocator();
        if (letters.peek() < IdAllocator.LETTER_START) {
            letters.reserveUpTo(IdAllocator.LETTER_START - 1);
        }
        for (List<Message> list : List.of(getAllMessages(), getScheduledMessages())) {
            for (Message m : list) {
                if (m != null && m.getId() != null) {
                    letters.reserveUpTo(m.getId());
                }
            }
        }
    }

    /**
     * Gives a person made during play (the manager, generated people) a runtime id if it has none
     */
    public void assignId(Person person) {
        if (person != null && person.getId() == null) {
            person.setId(getIdAllocator().nextId());
        }
    }

    /** CRAM-WORLD: the world options this career was created with (never null; empty in older saves) */
    public java.util.Map<String, String> getWorld() {
        if (world == null) {
            world = new java.util.TreeMap<>();
        }
        return world;
    }

    public void setWorld(java.util.Map<String, String> world) {
        this.world = world;
    }

    /** W-03: the era schedule (never null; empty in Historical and older saves) */
    public java.util.Map<String, String> getEraSchedule() {
        if (eraSchedule == null) {
            eraSchedule = new java.util.TreeMap<>();
        }
        return eraSchedule;
    }

    public void setEraSchedule(java.util.Map<String, String> eraSchedule) {
        this.eraSchedule = eraSchedule;
    }

    /** W-05: the meeting log (never null; empty in Historical and older saves) */
    public java.util.Map<String, String> getMeetingLog() {
        if (meetingLog == null) {
            meetingLog = new java.util.TreeMap<>();
        }
        return meetingLog;
    }

    public void setMeetingLog(java.util.Map<String, String> meetingLog) {
        this.meetingLog = meetingLog;
    }

    /** W-13: the delegate's book (never null; empty before the first meeting letter) */
    public java.util.Map<String, String> getDelegateBook() {
        if (delegateBook == null) {
            delegateBook = new java.util.TreeMap<>();
        }
        return delegateBook;
    }

    public void setDelegateBook(java.util.Map<String, String> delegateBook) {
        this.delegateBook = delegateBook;
    }

    /** @return the office-holders of the authorities' bodies (ASM-02; never null, empty in an older save) */
    public java.util.Map<String, String> getOfficeHolders() {
        if (officeHolders == null) {
            officeHolders = new java.util.TreeMap<>();
        }
        return officeHolders;
    }

    /** @return the bloc membership of the last season start (ASM-03, see {@code engine.era.Blocs}; never null) */
    public java.util.Map<String, String> getBlocs() {
        if (blocs == null) {
            blocs = new java.util.TreeMap<>();
        }
        return blocs;
    }

    /** @return the politics state (ASM-10), or null; write through {@code PoliticsState.of} */
    public com.rndmodgames.futtoboru.engine.era.PoliticsState getPolitics() {
        return politics;
    }

    public void setPolitics(com.rndmodgames.futtoboru.engine.era.PoliticsState politics) {
        this.politics = politics;
    }

    /** W-13: the delegate's Standing points, or null when never moved (read through {@code engine.era.Delegate}) */
    public Integer getDelegateStanding() {
        return delegateStanding;
    }

    public void setDelegateStanding(Integer delegateStanding) {
        this.delegateStanding = delegateStanding;
    }

    /** W-03: the era ledger (never null; empty in Historical and older saves) */
    public java.util.Map<String, String> getEraLedger() {
        if (eraLedger == null) {
            eraLedger = new java.util.TreeMap<>();
        }
        return eraLedger;
    }

    /** W-09: the hazard log (never null; empty in Historical and older saves). */
    public java.util.Map<String, String> getHazardLog() {
        if (hazardLog == null) {
            hazardLog = new java.util.TreeMap<>();
        }
        return hazardLog;
    }

    /** W-10b: the banned officials (never null; empty in Historical and older saves). */
    public java.util.Map<String, String> getBannedOfficials() {
        if (bannedOfficials == null) {
            bannedOfficials = new java.util.TreeMap<>();
        }
        return bannedOfficials;
    }

    public void setBannedOfficials(java.util.Map<String, String> bannedOfficials) {
        this.bannedOfficials = bannedOfficials;
    }

    public void setHazardLog(java.util.Map<String, String> hazardLog) {
        this.hazardLog = hazardLog;
    }

    /** W-04: the pressure ledger (never null; empty in Historical and older saves). Read through engine.era.PressureLedger. */
    public java.util.Map<String, String> getPressureLedger() {
        if (pressureLedger == null) {
            pressureLedger = new java.util.TreeMap<>();
        }
        return pressureLedger;
    }

    public void setPressureLedger(java.util.Map<String, String> pressureLedger) {
        this.pressureLedger = pressureLedger;
    }

    public void setEraLedger(java.util.Map<String, String> eraLedger) {
        this.eraLedger = eraLedger;
    }

    /** DELEG-01: the standing delegation policies of every club (never null; empty in older saves) */
    public String getTrainingRunner() {
        return trainingRunner;
    }

    public void setTrainingRunner(String trainingRunner) {
        this.trainingRunner = trainingRunner;
    }

    public List<com.rndmodgames.futtoboru.data.DelegationPolicy> getDelegationPolicies() {
        if (delegationPolicies == null) {
            delegationPolicies = new ArrayList<>();
        }
        return delegationPolicies;
    }

    public void setDelegationPolicies(List<com.rndmodgames.futtoboru.data.DelegationPolicy> delegationPolicies) {
        this.delegationPolicies = delegationPolicies;
    }

    /** DEL-01d: how each delegate's past picks turned out, per club and kind (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.DelegateRecord> getDelegateRecords() {
        if (delegateRecords == null) {
            delegateRecords = new ArrayList<>();
        }
        return delegateRecords;
    }

    public void setDelegateRecords(List<com.rndmodgames.futtoboru.data.DelegateRecord> delegateRecords) {
        this.delegateRecords = delegateRecords;
    }

    /** BRIEF-01: the signing briefs, every club's (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.SigningBrief> getSigningBriefs() {
        if (signingBriefs == null) {
            signingBriefs = new ArrayList<>();
        }
        return signingBriefs;
    }

    /** SIGN-FIX-04: the player's talks over other clubs' men (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.BidTalk> getBidTalks() {
        if (bidTalks == null) {
            bidTalks = new ArrayList<>();
        }
        return bidTalks;
    }

    public void setBidTalks(List<com.rndmodgames.futtoboru.data.BidTalk> bidTalks) {
        this.bidTalks = bidTalks;
    }

    /** SIGN-FOLLOW: the Signing views' steps and drafts (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.SigningStepState> getSigningSteps() {
        if (signingSteps == null) {
            signingSteps = new ArrayList<>();
        }
        return signingSteps;
    }

    public void setSigningSteps(List<com.rndmodgames.futtoboru.data.SigningStepState> signingSteps) {
        this.signingSteps = signingSteps;
    }

    public void setSigningBriefs(List<com.rndmodgames.futtoboru.data.SigningBrief> signingBriefs) {
        this.signingBriefs = signingBriefs;
    }

    /** W65-10: the saved squads of AI-only clubs (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.AiSquad> getAiSquads() {
        if (aiSquads == null) {
            aiSquads = new ArrayList<>();
        }
        return aiSquads;
    }

    /** LD-08: never null */
    public List<com.rndmodgames.futtoboru.data.DetailUpgrade> getDetailUpgrades() {
        if (detailUpgrades == null) {
            detailUpgrades = new ArrayList<>();
        }
        return detailUpgrades;
    }

    /** RG-4: the regen profile pool; null until {@code RegenProfiles.ensure} builds it */
    public List<com.rndmodgames.futtoboru.data.RegenProfile> getRegenProfiles() {
        return regenProfiles;
    }

    public void setRegenProfiles(List<com.rndmodgames.futtoboru.data.RegenProfile> regenProfiles) {
        this.regenProfiles = regenProfiles;
    }

    /** RG-14: the boys (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.Boy> getBoys() {
        if (boys == null) {
            boys = new ArrayList<>();
        }
        return boys;
    }

    /** RG-8: the hype claims (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.HypeClaim> getHypeClaims() {
        if (hypeClaims == null) {
            hypeClaims = new ArrayList<>();
        }
        return hypeClaims;
    }

    /** LD-09: the dormant pool (never null; empty in older saves) */
    public List<com.rndmodgames.futtoboru.data.DormantMan> getDormantMen() {
        if (dormantMen == null) {
            dormantMen = new ArrayList<>();
        }
        return dormantMen;
    }

    /** LD-11: the league detail ledger, pending and applied changes in the order asked (never null) */
    public List<com.rndmodgames.futtoboru.data.DetailChange> getDetailLedger() {
        if (detailLedger == null) {
            detailLedger = new ArrayList<>();
        }
        return detailLedger;
    }

    public void setAiSquads(List<com.rndmodgames.futtoboru.data.AiSquad> aiSquads) {
        this.aiSquads = aiSquads;
    }

    /** @return the seed of the game's root random source, or null before the game is made current */
    public Long getSeed() {
        return seed;
    }

    public String getTieRules() {
        return tieRules;
    }

    public void setTieRules(String tieRules) {
        this.tieRules = tieRules;
    }

    public void setSeed(Long seed) {
        this.seed = seed;
    }

    /** @return the free-agent pool (never null) */
    public List<Player> getFreeAgents() {
        if (freeAgents == null) {
            freeAgents = new ArrayList<>();
        }
        return freeAgents;
    }

    public void setFreeAgents(List<Player> freeAgents) {
        this.freeAgents = freeAgents;
    }

    public Integer getContractsSeason() {
        return contractsSeason;
    }

    public void setContractsSeason(Integer contractsSeason) {
        this.contractsSeason = contractsSeason;
    }

    public Integer getRetainedListSeason() {
        return retainedListSeason;
    }

    /** @return the candidate pools, every region (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Candidate> getCandidates() {
        if (candidates == null) {
            candidates = new ArrayList<>();
        }
        return candidates;
    }

    public void setCandidates(List<com.rndmodgames.futtoboru.data.recruitment.Candidate> candidates) {
        this.candidates = candidates;
    }

    public Integer getCandidatePoolSeason() {
        return candidatePoolSeason;
    }

    public void setCandidatePoolSeason(Integer candidatePoolSeason) {
        this.candidatePoolSeason = candidatePoolSeason;
    }

    /** @return R-04's exposure records (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Knowledge> getKnowledge() {
        if (knowledge == null) {
            knowledge = new ArrayList<>();
        }
        return knowledge;
    }

    /** @return the record of (observer, man), made (with 0 minutes) when {@code create}, else null when none */
    public com.rndmodgames.futtoboru.data.recruitment.Knowledge knowledgeOf(String observer, Long player,
            boolean create) {
        List<com.rndmodgames.futtoboru.data.recruitment.Knowledge> all = getKnowledge();
        if (knowledgeIndex == null || knowledgeIndex.size() != all.size()) {
            knowledgeIndex = new java.util.HashMap<>();
            for (com.rndmodgames.futtoboru.data.recruitment.Knowledge k : all) {
                knowledgeIndex.put(com.rndmodgames.futtoboru.data.recruitment.Knowledge.key(k.getObserver(),
                        k.getPlayer()), k);
            }
        }
        String key = com.rndmodgames.futtoboru.data.recruitment.Knowledge.key(observer, player);
        com.rndmodgames.futtoboru.data.recruitment.Knowledge k = knowledgeIndex.get(key);
        if (k == null && create) {
            k = new com.rndmodgames.futtoboru.data.recruitment.Knowledge(observer, player, 0f);
            all.add(k);
            knowledgeIndex.put(key, k);
        }
        return k;
    }

    public boolean isKnowledgeCounted() {
        return Boolean.TRUE.equals(knowledgeCounted);
    }

    public void setKnowledgeCounted(boolean knowledgeCounted) {
        this.knowledgeCounted = knowledgeCounted;
    }

    /** @return the FC-01a fixture offers (never null) */
    public List<com.rndmodgames.futtoboru.data.FixtureOffer> getFixtureOffers() {
        if (fixtureOffers == null) {
            fixtureOffers = new ArrayList<>();
        }
        return fixtureOffers;
    }

    /** @return the offers made (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Offer> getOffers() {
        if (offers == null) {
            offers = new ArrayList<>();
        }
        return offers;
    }

    /** @return CT-02: the registrations, or null when none were ever filed (does not create the list) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Registration> peekRegistrations() {
        return registrations;
    }

    /** @return the R-07 registrations (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Registration> getRegistrations() {
        if (registrations == null) {
            registrations = new ArrayList<>();
        }
        return registrations;
    }

    /** @return BUG-12: the signings waiting for the player's answer, or null */
    public com.rndmodgames.futtoboru.data.SigningProposal getProposedSignings() {
        return proposedSignings;
    }

    /** AN-02: the secretary's career record (created on first use; null in an old save until then). */
    public com.rndmodgames.futtoboru.data.CareerRecord getCareerRecord() {
        return careerRecord;
    }

    public com.rndmodgames.futtoboru.data.CareerRecord careerRecord() {
        if (careerRecord == null) {
            careerRecord = new com.rndmodgames.futtoboru.data.CareerRecord();
        }
        return careerRecord;
    }

    public void setCareerRecord(com.rndmodgames.futtoboru.data.CareerRecord careerRecord) {
        this.careerRecord = careerRecord;
    }

    public void setProposedSignings(com.rndmodgames.futtoboru.data.SigningProposal proposedSignings) {
        this.proposedSignings = proposedSignings;
    }

    /** @return RET-02e: how the player's club's last retained list was settled, or null */
    public com.rndmodgames.futtoboru.data.RetainedSettlement getRetainedSettlement() {
        return retainedSettlement;
    }

    public void setRetainedSettlement(com.rndmodgames.futtoboru.data.RetainedSettlement retainedSettlement) {
        this.retainedSettlement = retainedSettlement;
    }

    /** MED-01: @return the treatments of hurt men (never null) */
    public List<com.rndmodgames.futtoboru.data.Treatment> getTreatments() {
        if (treatments == null) {
            treatments = new ArrayList<>();
        }
        return treatments;
    }

    /** @return TRF-17: the claims for new terms after the maximum wage went (never null) */
    public List<com.rndmodgames.futtoboru.data.WageClaim> getWageClaims() {
        if (wageClaims == null) {
            wageClaims = new ArrayList<>();
        }
        return wageClaims;
    }

    /** @return the unhappy men's requests (never null) */
    public List<com.rndmodgames.futtoboru.data.UnrestRequest> getUnrestRequests() {
        if (unrestRequests == null) {
            unrestRequests = new ArrayList<>();
        }
        return unrestRequests;
    }

    /** @return the discipline cases (never null) */
    public List<com.rndmodgames.futtoboru.data.DisciplineCase> getDisciplineCases() {
        if (disciplineCases == null) {
            disciplineCases = new ArrayList<>();
        }
        return disciplineCases;
    }

    /** @return the drink rumours (never null) */
    public List<com.rndmodgames.futtoboru.data.DrinkRumour> getDrinkRumours() {
        if (drinkRumours == null) {
            drinkRumours = new ArrayList<>();
        }
        return drinkRumours;
    }

    /** @return the ground calls (never null) */
    public List<com.rndmodgames.futtoboru.data.GroundCall> getGroundCalls() {
        if (groundCalls == null) {
            groundCalls = new ArrayList<>();
        }
        return groundCalls;
    }

    /** @return the FA cases (never null) */
    public List<com.rndmodgames.futtoboru.data.FaCase> getFaCases() {
        if (faCases == null) {
            faCases = new ArrayList<>();
        }
        return faCases;
    }

    /** @return the minute book of promises (never null) */
    public List<com.rndmodgames.futtoboru.data.WordPromise> getPromises() {
        if (promises == null) {
            promises = new ArrayList<>();
        }
        return promises;
    }

    /** @return true once the SCOT-PRO2 pointer letter was sent */
    public boolean isScotchPointerSent() {
        return Boolean.TRUE.equals(scotchPointerSent);
    }

    public void setScotchPointerSent(boolean sent) {
        this.scotchPointerSent = sent ? Boolean.TRUE : null;
    }

    /** @return the ARG-PLAY-3 under-the-table cases (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.UnderTheTable> getUnderTheTable() {
        if (underTheTable == null) {
            underTheTable = new ArrayList<>();
        }
        return underTheTable;
    }

    /** @return the SCOT-PRO approaches to Scots (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.ScotchApproach> getScotchApproaches() {
        if (scotchApproaches == null) {
            scotchApproaches = new ArrayList<>();
        }
        return scotchApproaches;
    }

    /** TRF-07: @return the loans, running and returned (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Loan> getLoans() {
        if (loans == null) {
            loans = new ArrayList<>();
        }
        return loans;
    }

    /** @return the close-season approaches (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Approach> getApproaches() {
        if (approaches == null) {
            approaches = new ArrayList<>();
        }
        return approaches;
    }

    /** QOL-12: longest pencil note, in characters. */
    public static final int NOTE_MAX = 140;

    /** @return the pencil note on a man, "" when none */
    public String getPlayerNote(Long playerId) {
        String n = playerId == null || playerNotes == null ? null : playerNotes.get(String.valueOf(playerId));
        return n == null ? "" : n;
    }

    /** QOL-12: set the note on a man (trimmed, at most {@link #NOTE_MAX} characters); an empty one removes it. */
    public void setPlayerNote(Long playerId, String text) {
        if (playerId == null) {
            return;
        }
        if (playerNotes == null) {
            playerNotes = new java.util.TreeMap<>();
        }
        String t = text == null ? "" : text.strip();
        if (t.length() > NOTE_MAX) {
            t = t.substring(0, NOTE_MAX).strip();
        }
        if (t.isEmpty()) {
            playerNotes.remove(String.valueOf(playerId));
        } else {
            playerNotes.put(String.valueOf(playerId), t);
        }
    }

    /** @return the internationals played so far, oldest first (never null, live list) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalRecord.Entry> getNationalRecord() {
        if (nationalRecord == null) {
            nationalRecord = new ArrayList<>();
        }
        return nationalRecord;
    }

    /** @return the tournament editions the career plays or played (never null, live list) */
    public List<com.rndmodgames.futtoboru.engine.internationals.TournamentState> getTournaments() {
        if (tournaments == null) {
            tournaments = new ArrayList<>();
        }
        return tournaments;
    }

    /** @return the national managers in post (never null, live list) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalManagers.Post> getNationalManagers() {
        if (nationalManagers == null) {
            nationalManagers = new ArrayList<>();
        }
        return nationalManagers;
    }

    /** @return the national staff slots (never null, live list) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalStaff.Slot> getNationalStaff() {
        if (nationalStaff == null) {
            nationalStaff = new ArrayList<>();
        }
        return nationalStaff;
    }

    /** @return the national managers' appointments and dismissals, oldest first (never null, live list) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalManagers.News> getNationalManagerNews() {
        if (nationalManagerNews == null) {
            nationalManagerNews = new ArrayList<>();
        }
        return nationalManagerNews;
    }

    /** @return the national posts open for applications (never null, live list; NAT-14b) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalOffers.Vacancy> getNationalVacancies() {
        if (nationalVacancies == null) {
            nationalVacancies = new ArrayList<>();
        }
        return nationalVacancies;
    }

    /**
     * NAT-ARG67 (D88): the holding "club" of the sourced capped men who play for no club of the world (optional in
     * the save; null until a side with sourced caps needs one). It is never in the club list, so no AI loop sees it.
     */
    private com.rndmodgames.futtoboru.data.Club cappedHolder;

    public com.rndmodgames.futtoboru.data.Club getCappedHolder() {
        return cappedHolder;
    }

    public void setCappedHolder(com.rndmodgames.futtoboru.data.Club cappedHolder) {
        this.cappedHolder = cappedHolder;
    }

    /** @return what the player keeps for his national side (never null, live list; NAT-15) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalSideState> getNationalSides() {
        if (nationalSides == null) {
            nationalSides = new ArrayList<>();
        }
        return nationalSides;
    }

    /** @return the friendlies the player arranged, oldest first (never null, live list; NAT-18) */
    public List<com.rndmodgames.futtoboru.engine.internationals.CallUps.Fixture> getArrangedFriendlies() {
        if (arrangedFriendlies == null) {
            arrangedFriendlies = new ArrayList<>();
        }
        return arrangedFriendlies;
    }

    /** @return the friendlies offered to the player's national side, oldest first (never null, live list; NATARG-14) */
    public List<com.rndmodgames.futtoboru.engine.internationals.NationalInvites.Invite> getFriendlyInvites() {
        if (friendlyInvites == null) {
            friendlyInvites = new ArrayList<>();
        }
        return friendlyInvites;
    }

    /** @return the national post the player holds, or null (NAT-14a) */
    public com.rndmodgames.futtoboru.engine.internationals.NationalPost getNationalPost() {
        return nationalPost;
    }

    public void setNationalPost(com.rndmodgames.futtoboru.engine.internationals.NationalPost nationalPost) {
        this.nationalPost = nationalPost;
    }

    /** @return every note, player id (as text) to text; never null, read-only */
    public java.util.Map<String, String> getPlayerNotes() {
        return playerNotes == null ? java.util.Map.of() : java.util.Collections.unmodifiableMap(playerNotes);
    }

    /** @return the rival clubs' sayable doings (never null), PAR-LINE */
    public List<com.rndmodgames.futtoboru.data.AiClubEvent> getAiClubEvents() {
        if (aiClubEvents == null) {
            aiClubEvents = new ArrayList<>();
        }
        return aiClubEvents;
    }

    /** @return the annual meetings held, one record per club and season (never null) */
    public List<com.rndmodgames.futtoboru.data.AnnualMeetingRecord> getAnnualMeetings() {
        if (annualMeetings == null) {
            annualMeetings = new ArrayList<>();
        }
        return annualMeetings;
    }

    /** @return every club's shortlist entries (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry> getShortlist() {
        if (shortlist == null) {
            shortlist = new ArrayList<>();
        }
        return shortlist;
    }

    /** SCT-01: the men clubs sent to watch a candidate. Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.WatchTrip> watchTrips = new ArrayList<>();

    /** @return the watching trips (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.WatchTrip> getWatchTrips() {
        if (watchTrips == null) {
            watchTrips = new ArrayList<>();
        }
        return watchTrips;
    }

    /** OPP-WATCH: the men clubs sent to watch their next opponent. Optional in saves (no version bump). */
    private List<com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip> oppositionWatches = new ArrayList<>();

    /** @return the trips to watch an opponent (never null) */
    public List<com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip> getOppositionWatches() {
        if (oppositionWatches == null) {
            oppositionWatches = new ArrayList<>();
        }
        return oppositionWatches;
    }

    /** GP-03a: the orders clubs gave their chief scouts. Optional in saves (no version bump). */
    private List<com.rndmodgames.futtoboru.data.matchday.ScoutOrder> scoutOrders = new ArrayList<>();

    /** @return the chief scouts' orders (never null) */
    public List<com.rndmodgames.futtoboru.data.matchday.ScoutOrder> getScoutOrders() {
        if (scoutOrders == null) {
            scoutOrders = new ArrayList<>();
        }
        return scoutOrders;
    }

    /** RES-03b: the played matches of the reserve competitions. Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.ReserveFixtureResult> reserveFixtures = new ArrayList<>();

    /** @return the played reserve-competition matches (never null) */
    public List<com.rndmodgames.futtoboru.data.ReserveFixtureResult> getReserveFixtures() {
        if (reserveFixtures == null) {
            reserveFixtures = new ArrayList<>();
        }
        return reserveFixtures;
    }

    /** SCT-02: the trials clubs gave in practice matches. Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.Trial> trials = new ArrayList<>();

    /** @return the trials (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Trial> getTrials() {
        if (trials == null) {
            trials = new ArrayList<>();
        }
        return trials;
    }

    /** R-06b: the trial days clubs held on their grounds (the drill scenes). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.TrialDay> trialDays = new ArrayList<>();

    /** @return the trial days (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.TrialDay> getTrialDays() {
        if (trialDays == null) {
            trialDays = new ArrayList<>();
        }
        return trialDays;
    }

    /** TS-02a: the clubs' August trial matches (First XI v Reserves with trialists). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.recruitment.TrialMatch> trialMatches = new ArrayList<>();

    /** @return the trial matches (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.TrialMatch> getTrialMatches() {
        if (trialMatches == null) {
            trialMatches = new ArrayList<>();
        }
        return trialMatches;
    }

    /** TRN-01: the clubs' trainers in change (engine/jobs/TrainerHiring). Optional in saves. */
    private List<com.rndmodgames.futtoboru.data.jobs.TrainerSearch> trainerSearches = new ArrayList<>();
    /** TRN-01: the weekly wage (pence) a club agreed with a trainer it engaged, by club id. Optional in saves. */
    private java.util.Map<String, Integer> trainerWages = new java.util.TreeMap<>();
    /** SCOT-PLAY-2: a human club's men's-expenses policy (engine/era/AmateurExpenses), by club id. Optional. */
    private java.util.Map<String, String> expensesPolicies = new java.util.TreeMap<>();

    /** JOB-02: AI secretaries who moved to another club's post, recent ones (engine/jobs/SecretaryMoves). Optional. */
    private List<com.rndmodgames.futtoboru.data.jobs.SecretaryMove> secretaryMoves = new ArrayList<>();
    /** CAREER-12: a succession the player has been offered and has not answered (engine/jobs/Succession). Optional. */
    private com.rndmodgames.futtoboru.data.jobs.SuccessionOffer succession;
    /** CAREER-12: the men the player was before the present one (oldest first), as they left. Optional. */
    private List<com.rndmodgames.futtoboru.data.jobs.Predecessor> predecessors = new ArrayList<>();

    /** TAC-07: each club's cohesion matrix, packed, by club id (engine/team/Cohesion). Optional in saves, no bump. */
    private java.util.Map<String, String> cohesion = new java.util.TreeMap<>();

    /** TAC-07: the clubs' cohesion matrices, packed text by club id (never null; read through engine/team/Cohesion) */
    public java.util.Map<String, String> getCohesion() {
        if (cohesion == null) {
            cohesion = new java.util.TreeMap<>();
        }
        return cohesion;
    }

    /** TAC-06: each club's tactical familiarity, packed, by club id (engine/team/Familiarity). Optional, no bump. */
    private java.util.Map<String, String> familiarity = new java.util.TreeMap<>();

    /** TAC-06: the clubs' familiarity books, packed text by club id (never null; read through engine/team/Familiarity) */
    public java.util.Map<String, String> getFamiliarity() {
        if (familiarity == null) {
            familiarity = new java.util.TreeMap<>();
        }
        return familiarity;
    }

    /** GP-05a: each club's results per shape and book, packed, by club id (engine/report/ShapeRecords). Optional in saves. */
    private java.util.Map<String, String> shapeRecords = new java.util.TreeMap<>();

    public java.util.Map<String, String> getShapeRecords() {
        if (shapeRecords == null) {
            shapeRecords = new java.util.TreeMap<>();
        }
        return shapeRecords;
    }

    /** TAC66-18: each club's results per instruction step and season, packed, by club id (engine/report/StepRecords). Optional in saves. */
    private java.util.Map<String, String> stepRecords = new java.util.TreeMap<>();

    public java.util.Map<String, String> getStepRecords() {
        if (stepRecords == null) {
            stepRecords = new java.util.TreeMap<>();
        }
        return stepRecords;
    }

    /** TAC-10: each club's tactics ledger, packed, by club id (engine/report/TacticLedger). Optional in saves, no bump. */
    private java.util.Map<String, String> tacticLedger = new java.util.TreeMap<>();

    /** TAC-10: the clubs' tactics ledgers, packed text by club id (never null; read through engine/report/TacticLedger) */
    public java.util.Map<String, String> getTacticLedger() {
        if (tacticLedger == null) {
            tacticLedger = new java.util.TreeMap<>();
        }
        return tacticLedger;
    }

    /** @return the recent secretaries' moves between clubs (never null) */
    public com.rndmodgames.futtoboru.data.jobs.SuccessionOffer getSuccession() {
        return succession;
    }

    public void setSuccession(com.rndmodgames.futtoboru.data.jobs.SuccessionOffer succession) {
        this.succession = succession;
    }

    public List<com.rndmodgames.futtoboru.data.jobs.Predecessor> getPredecessors() {
        if (predecessors == null) {
            predecessors = new ArrayList<>();
        }
        return predecessors;
    }

    public List<com.rndmodgames.futtoboru.data.jobs.SecretaryMove> getSecretaryMoves() {
        if (secretaryMoves == null) {
            secretaryMoves = new ArrayList<>();
        }
        return secretaryMoves;
    }

    /** @return the trainer searches, open and past (never null) */
    public List<com.rndmodgames.futtoboru.data.jobs.TrainerSearch> getTrainerSearches() {
        if (trainerSearches == null) {
            trainerSearches = new ArrayList<>();
        }
        return trainerSearches;
    }

    /** SCOT-PLAY-2: the men's-expenses policy a human club chose, by club id (never null; absent = strict) */
    public java.util.Map<String, String> getExpensesPolicies() {
        if (expensesPolicies == null) {
            expensesPolicies = new java.util.TreeMap<>();
        }
        return expensesPolicies;
    }

    /** @return the weekly wage in pence agreed with the club's engaged trainer, by club id (never null) */
    public java.util.Map<String, Integer> getTrainerWages() {
        if (trainerWages == null) {
            trainerWages = new java.util.TreeMap<>();
        }
        return trainerWages;
    }

    /** @return the adverts placed (never null) */
    public List<com.rndmodgames.futtoboru.data.recruitment.Advert> getAdverts() {
        if (adverts == null) {
            adverts = new ArrayList<>();
        }
        return adverts;
    }

    public Integer getNotRetainedListSeason() {
        return notRetainedListSeason;
    }

    public void setNotRetainedListSeason(Integer notRetainedListSeason) {
        this.notRetainedListSeason = notRetainedListSeason;
    }

    public String getCandidateArrivalsMonth() {
        return candidateArrivalsMonth;
    }

    public void setCandidateArrivalsMonth(String candidateArrivalsMonth) {
        this.candidateArrivalsMonth = candidateArrivalsMonth;
    }

    public void setRetainedListSeason(Integer retainedListSeason) {
        this.retainedListSeason = retainedListSeason;
    }

    /** @return the name of the save slot this game was last saved to or loaded from, or null */
    public String getSaveName() {
        return saveName;
    }

    public void setSaveName(String saveName) {
        this.saveName = saveName;
    }

    public Person getOwner() {
        return owner;
    }

    public void setOwner(Person owner) {
        this.owner = owner;
    }

    @Transient
    public List<Country> getSelectedCountries() {
        return selectedCountries;
    }

    public void setSelectedCountries(List<Country> selectedCountries) {
        this.selectedCountries = selectedCountries;
    }

    public LocalDateTime getGameStartDate() {
        return gameStartDate;
    }

    public void setGameStartDate(LocalDateTime gameStartDate) {
        this.gameStartDate = gameStartDate;
    }

    public LocalDateTime getGameDate() {
        return gameDate;
    }

    public void setGameDate(LocalDateTime gameDate) {
        this.gameDate = gameDate;
    }

    public Authority getMainAuthority() {
        return mainAuthority;
    }

    /** Sets the main authority; it becomes (or replaces the old main authority as) the first of {@link #getBodies}. */
    public void setMainAuthority(Authority mainAuthority) {
        Authority old = this.mainAuthority;
        this.mainAuthority = mainAuthority;
        if (bodies == null) {
            bodies = new ArrayList<>();
        }
        if (old != null && old != mainAuthority) {
            bodies.remove(old);
        }
        firstBody();
    }

    /**
     * C2-04: the governing bodies that run leagues in this game (never null), the main authority first. A game whose
     * main authority was set without {@link #setMainAuthority} gets it put first here.
     */
    public List<Authority> getBodies() {
        if (bodies == null) {
            bodies = new ArrayList<>();
        }
        firstBody();
        return bodies;
    }

    /** C2-04: adds a governing body after the ones already held (no duplicates). */
    public void addBody(Authority body) {
        if (body != null && !getBodies().contains(body)) {
            bodies.add(body);
        }
    }

    private void firstBody() {
        if (mainAuthority != null && (bodies.isEmpty() || bodies.get(0) != mainAuthority)) {
            bodies.remove(mainAuthority);
            bodies.add(0, mainAuthority);
        }
    }

    /** CHARITY-01: the charity cup records, made on first use (an older save has none). */
    public List<com.rndmodgames.futtoboru.data.CharityRecord> getCharityRecords() {
        if (charityRecords == null) {
            charityRecords = new ArrayList<>();
        }
        return charityRecords;
    }

    public List<Competition> getAllCups() {
        return allCups;
    }

    public void setAllCups(List<Competition> allCups) {
        this.allCups = allCups;
    }

    public List<Competition> getAllLeagues() {
        return allLeagues;
    }

    public void setAllLeagues(List<Competition> allLeagues) {
        this.allLeagues = allLeagues;
    }

    public Boolean getIsSaved() {
        return isSaved;
    }

    public void setIsSaved(Boolean isSaved) {
        this.isSaved = isSaved;
    }

    /** @return the ids of the era events already announced (never null) */
    public List<String> getAnnouncedEraEvents() {
        if (announcedEraEvents == null) {
            announcedEraEvents = new ArrayList<>();
        }
        return announcedEraEvents;
    }

    public List<BasicScript> getGameScripts() {
        return gameScripts;
    }

    public void setGameScripts(List<BasicScript> gameScripts) {
        this.gameScripts = gameScripts;
    }

    public List<Club> getAllClubs() {
        return allClubs;
    }

    public void setAllClubs(List<Club> allClubs) {
        this.allClubs = allClubs;
    }

    public List<Person> getAllPersons() {
        return allPersons;
    }

    public void setAllPersons(List<Person> allPersons) {
        this.allPersons = allPersons;
    }

    public List<Player> getAllPlayers() {
        return allPlayers;
    }

    public void setAllPlayers(List<Player> allPlayers) {
        this.allPlayers = allPlayers;
    }
    
    /**
     * Job System Getters and Setters (v1.0)
     */
    public List<JobOpening> getActiveJobOpenings() {
        if (activeJobOpenings == null) {
            activeJobOpenings = new ArrayList<>();
        }
        return activeJobOpenings;
    }

    public void setActiveJobOpenings(List<JobOpening> activeJobOpenings) {
        this.activeJobOpenings = activeJobOpenings;
    }

    public List<JobApplication> getAllApplications() {
        if (allApplications == null) {
            allApplications = new ArrayList<>();
        }
        return allApplications;
    }

    public void setAllApplications(List<JobApplication> allApplications) {
        this.allApplications = allApplications;
    }

    public List<JobOffer> getPendingOffers() {
        if (pendingOffers == null) {
            pendingOffers = new ArrayList<>();
        }
        return pendingOffers;
    }

    public void setPendingOffers(List<JobOffer> pendingOffers) {
        this.pendingOffers = pendingOffers;
    }
    
    /**
     * Inbox Messages Getters and Setters
     */
    public List<Message> getAllMessages() {
        if (allMessages == null) {
            allMessages = new ArrayList<>();
        }
        return allMessages;
    }

    public void setAllMessages(List<Message> allMessages) {
        this.allMessages = allMessages;
    }
    
    /**
     * Get scheduled messages (not yet delivered)
     */
    public List<Message> getScheduledMessages() {
        if (scheduledMessages == null) {
            scheduledMessages = new ArrayList<>();
        }
        return scheduledMessages;
    }
    
    /**
     * Set scheduled messages
     */
    public void setScheduledMessages(List<Message> scheduledMessages) {
        this.scheduledMessages = scheduledMessages;
    }
    
    /**
     * Attribute Tracking System Getters/Setters (v1.0)
     */
    public List<PlayerAttributeSnapshot> getPlayerAttributeSnapshots() {
        if (playerAttributeSnapshots == null) {
            playerAttributeSnapshots = new ArrayList<>();
        }
        return playerAttributeSnapshots;
    }

    public void setPlayerAttributeSnapshots(List<PlayerAttributeSnapshot> playerAttributeSnapshots) {
        this.playerAttributeSnapshots = playerAttributeSnapshots;
    }
    
    /**
     * Get snapshots for a specific player
     */
    public List<PlayerAttributeSnapshot> getPlayerSnapshots(Long playerId) {
        List<PlayerAttributeSnapshot> result = new ArrayList<>();
        if (playerAttributeSnapshots == null || playerId == null) {
            return result;
        }
        for (PlayerAttributeSnapshot snapshot : playerAttributeSnapshots) {
            if (snapshot != null && snapshot.getPlayerId() != null && snapshot.getPlayerId().equals(playerId)) {
                result.add(snapshot);
            }
        }
        return result;
    }
}
