package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.era.Bodies;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * START65-08 (START_1965): a career started from the season-1965-66 pack by id (New Game lists it since START65-UNHIDE)
 * builds England's four divisions (22/22/24/24) and Scotland's two (18/19) with the pack's 129 clubs, each in its
 * division, both countries Full (Q1: no digest), the Football League, FA, Scottish League and Scottish FA live with
 * their 1965-66 rules, and the four cups' editions registered.
 *
 * <p>START65-09: every club of the pack is set up, the player's and the AI's alike (D31): its rung and a top post titled
 * Manager (the squad's manager at an AI club, the player at his own), the squad's president as its chairman, an
 * engagement for every man, the squad's balance, and its wages on the squad's yearly bill.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class StartSeason1965BuildTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";
    private static final Map<String, Integer> DIVISIONS = new LinkedHashMap<>();
    static {
        DIVISIONS.put("football-league-1965-66", 22);
        DIVISIONS.put("football-league-second-1965-66", 22);
        DIVISIONS.put("football-league-third-1965-66", 24);
        DIVISIONS.put("football-league-fourth-1965-66", 24);
        DIVISIONS.put("scottish-league-1965-66", 18);
        DIVISIONS.put("scottish-league-second-1965-66", 19);
    }

    private static final Map<String, String> AUTHORITY = new LinkedHashMap<>();
    static {
        AUTHORITY.put("football-league", "football-league");
        AUTHORITY.put("football-league-second", "football-league");
        AUTHORITY.put("football-league-third", "football-league");
        AUTHORITY.put("football-league-fourth", "football-league");
        AUTHORITY.put("fa-cup", "football-association");
        AUTHORITY.put("scottish-league", "scottish-football-league");
        AUTHORITY.put("scottish-league-second", "scottish-football-league");
        AUTHORITY.put("scottish-cup", "scottish-fa");
    }
    static Map<String, String> authorityOf = new LinkedHashMap<>();
    static Map<String, Set<String>> members = new LinkedHashMap<>();
    static Set<String> editionIds = new HashSet<>();
    static Set<String> clubsInGame = new HashSet<>();
    static List<String> bodies = new ArrayList<>();
    static List<String> englandBodies;
    static List<String> scotlandBodies;
    static EraProfile.Resolved rules;
    static int shortSquads;
    static boolean englandFull;
    static boolean scotlandFull;
    static String startSeason;
    static boolean hidden;
    /** START65-09: the setup of each club the pack lists a squad for, by club data id */
    static Map<String, Setup> setups = new LinkedHashMap<>();
    static int packSquads;
    static String playerClub;

    /** START65-09: what one club starts with, compared with its squad record */
    record Setup(String rung, String title, String shown, boolean topPostIsPacks, boolean chairmanIsPacks,
            int men, int engaged, boolean balanceIsPacks, boolean billIsPacks, boolean trainer, boolean packManager,
            boolean secretaryRun) {

        /** the setup with the man in the top post left out (the player's own club keeps him) */
        List<Object> shape() {
            return List.of(rung, title, shown, chairmanIsPacks, men == engaged, balanceIsPacks, billIsPacks, trainer);
        }
    }

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        startSeason = db.getStartSeason();
        hidden = !db.getGameData().startableSeasons().contains(SEASON);
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season, SEASON + " is built");
        Country england = db.getCountryByDataId("england");
        Country scotland = db.getCountryByDataId("scotland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        selected.add(scotland);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("liverpool")).seed(SEED));
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null && DIVISIONS.containsKey(e.getDataId())) {
                    Set<String> ids = new HashSet<>();
                    for (Long id : e.getParticipantClubsIds()) {
                        Club club = game.getClubById(id);
                        ids.add(club == null ? "#" + id : club.getDataId());
                        if (club == null || club.getPlayers().size() < 11) {
                            shortSquads++;
                        }
                    }
                    members.put(e.getDataId(), ids);
                }
            }
        }
        for (Competition c : game.getAllCups()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null) {
                    editionIds.add(e.getDataId());
                }
            }
        }
        for (Club c : game.getAllClubs()) {
            clubsInGame.add(c.getDataId());
        }
        playerClub = game.getCurrentClub().getDataId();
        List<DataRecord> squads = db.getGameData().records("squad", SEASON);
        packSquads = squads.size();
        for (DataRecord sq : squads) {
            Club data = db.getClubByDataId(sq.ref("club"));
            Club c = data == null ? null : game.getClubById(data.getId());
            if (c != null) {
                setups.put(c.getDataId(), setupOf(game, db, c, sq));
            }
        }
        LocalDate day = LocalDate.of(1965, 8, 21);
        englandBodies = Bodies.table().bodiesOn("england", day);
        scotlandBodies = Bodies.table().bodiesOn("scotland", day);
        rules = app.getGameEngine().era().at(day, null, "football-league");
        for (String a : new String[] { "football-association", "football-league", "scottish-fa",
                "scottish-football-league" }) {
            if (db.getAuthorityByDataId(a) != null) {
                bodies.add(a);
            }
        }
        for (String c : AUTHORITY.keySet()) {
            Competition comp = db.getCompetitionByDataId(c);
            com.rndmodgames.futtoboru.data.Authority a = comp == null || comp.getAuthorityId() == null ? null
                    : db.getAuthorities().stream().filter(x -> x.getId().equals(comp.getAuthorityId())).findFirst()
                            .orElse(null);
            authorityOf.put(c, a == null ? null : a.getDataId());
        }
        GameData data = db.getGameData();
        englandFull = LeagueDetail.atBuild(data, "football-league", "england", 1).builds();
        scotlandFull = LeagueDetail.atBuild(data, "scottish-league", "scotland", 1).builds();
    }

    private static Setup setupOf(SaveGame game, DatabaseLoader db, Club c, DataRecord sq) {
        Person top = StaffRoles.topPostOf(game, c);
        Person packManager = db.getPersonByDataId(sq.ref("manager"));
        Person packPresident = db.getPersonByDataId(sq.ref("president"));
        CommitteeMember chairman = c.getCommittee() == null ? null : c.getCommittee().member(CommitteeMember.PRESIDENT);
        int engaged = 0;
        for (Player p : c.getPlayers()) {
            if (c.getContractForPlayer(p.getId()) != null) {
                engaged++;
            }
        }
        boolean balance = sq.decimal("balance") != null && c.getClubBalance() != null
                && sq.decimal("balance").compareTo(c.getClubBalance()) == 0 && c.getClubBalance().signum() > 0;
        // the bill: the squad's yearly wageBill over 52 weeks, to a pound (whole shillings a man); none named: any bill
        java.math.BigDecimal bill = ContractTerms.wageBill(c, false);
        boolean billIsPacks = sq.decimal("wageBill") == null ? bill.signum() >= 0
                : Math.abs(bill.doubleValue() - sq.decimal("wageBill").doubleValue() / 52) <= 1.0
                // FIX-ENG65MEANS (22cfe94d9): a club whose sourced home crowd prices its means below the bill opens cut to them
                || c.getLeagueCrowdAverage() != null && bill.signum() > 0
                        && bill.doubleValue() < sq.decimal("wageBill").doubleValue() / 52;
        return new Setup(c.getRung(), top == null ? null : top.getContractTitle(), RoleTitles.shown(game, c),
                top != null && packManager != null && top == packManager,
                // the squad's president when it names one (every League squad), else the committee's own
                chairman != null && (packPresident == null || packPresident.getName().equals(chairman.getName())
                        && packPresident.getLastname().equals(chairman.getLastname())),
                c.getPlayers().size(), engaged, balance, billIsPacks, StaffRoles.trainerOf(game, c) != null,
                packManager != null, "secretary".equals(sq.str("managerPost", null)));
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void builtFromThePackById() {
        assertEquals(SEASON, startSeason);
        assertFalse(hidden, "New Game lists 1965-66 (START65-UNHIDE)");
    }

    @Test
    void sixDivisionsWithTheirClubs() {
        Map<String, Integer> sizes = new LinkedHashMap<>();
        members.forEach((k, v) -> sizes.put(k, v.size()));
        assertEquals(DIVISIONS, sizes);
        Set<String> all = new HashSet<>();
        for (Set<String> m : members.values()) {
            for (String c : m) {
                assertTrue(all.add(c), "one division only: " + c);
            }
        }
        assertEquals(129, all.size(), "129 clubs");
        assertTrue(clubsInGame.containsAll(all), "every club is in the game");
        assertTrue(members.get("football-league-1965-66").contains("liverpool"));
        assertEquals(0, shortSquads, "every member fields eleven");
    }

    @Test
    void bothCountriesFullAndBodiesLive() {
        assertTrue(englandFull && scotlandFull, "Q1: both countries built in full, no digest");
        assertTrue(englandBodies.contains("fifa") && scotlandBodies.contains("fifa"), "continental bodies live");
        for (Map.Entry<String, String> e : AUTHORITY.entrySet()) {
            assertEquals(e.getValue(), authorityOf.get(e.getKey()), e.getKey());
        }
        assertEquals(List.of("football-association", "football-league", "scottish-fa", "scottish-football-league"),
                bodies);
    }

    @Test
    void eraRulesOf1965() {
        assertNotNull(rules);
        assertEquals(4, rules.getInt("league.divisions"));
        assertEquals(22, rules.getInt("league.topDivisionClubs"));
    }

    @Test
    void cupEditionsRegistered() {
        for (String id : List.of("fa-cup-1965-66", "football-league-cup-1965-66", "scottish-cup-1965-66",
                "scottish-league-cup-1965-66")) {
            assertTrue(editionIds.contains(id), id);
        }
    }

    @Test
    void everyClubHasAManagerTitledTopPost() {
        assertEquals(297, packSquads, "the pack's squads: 129 League clubs, 40 cup entrants and 128 generated non-League qualifiers (FA-QUAL65)");
        assertEquals(packSquads, setups.size(), "every squad's club is in the game");
        setups.forEach((club, s) -> {
            // CLUB-NOMGR (6aba26319): the data flag says which club a secretary still ran (Queen's Park, East Stirlingshire)
            String post = s.secretaryRun() ? "secretary" : "manager";
            assertEquals(post, s.rung(), club + ": a 1965 English or Scottish club's rung");
            assertEquals(post, s.title(), club + ": the top post's title");
            assertEquals(s.secretaryRun() ? "Secretary" : "Manager", s.shown(), club);
            if (s.packManager() && !club.equals(playerClub)) {
                assertTrue(s.topPostIsPacks(), club + ": the squad's manager holds the post");
            }
        });
        assertTrue(setups.values().stream().filter(s -> s.packManager() || s.secretaryRun()).count() >= 129,
                "every League squad names one, or says a secretary runs it");
        assertTrue(setups.values().stream().filter(Setup::secretaryRun).count() < 5, "secretary-run clubs are the exception");
    }

    @Test
    void everyClubHasItsChairmanEngagementsAndBalance() {
        setups.forEach((club, s) -> {
            assertTrue(s.chairmanIsPacks(), club + ": a chairman, the squad's president where it names one");
            assertTrue(s.men() >= 11, club);
            assertEquals(s.men(), s.engaged(), club + ": an engagement for every man");
            assertTrue(s.balanceIsPacks(), club + ": the squad's balance, above nought");
            assertTrue(s.billIsPacks(), club + ": wages on the squad's yearly bill");
            assertTrue(s.trainer(), club + ": a trainer");
        });
    }

    @Test
    void anAiClubIsSetUpAsThePlayersClub() {
        Setup mine = setups.get("liverpool");
        Setup theirs = setups.get("everton");
        assertNotNull(mine);
        assertNotNull(theirs);
        assertEquals("liverpool", playerClub);
        assertEquals(mine.shape(), theirs.shape(), "D31: the same setup, the player's club and the AI's");
        assertTrue(theirs.topPostIsPacks() && !mine.topPostIsPacks(), "the player holds his own club's top post");
    }
}
