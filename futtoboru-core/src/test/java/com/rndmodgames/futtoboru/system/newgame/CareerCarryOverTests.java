package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.IdAllocator;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CARRY-89: a season-1 save carried into a new season's start world. The start world here is a stub (a fresh new
 * career moved to 1 August 1889 with a "Football League 1889-90" edition, the START-89 pack is a parallel lane), the
 * save the v0.6.1 autumn one (and the v0.6.2 spring ECS one for the whole path).
 */
@Tag("slow") // each test loads a save and builds a new career
class CareerCarryOverTests extends BaseTest {

    private static final String AUTUMN = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final String SPRING = "saves/v0.6.2_1888-89_spring_ecs-world.json.gz";
    private static final long SEED = 1889L;
    private static final LocalDateTime START_1889 = LocalDateTime.of(1889, 8, 1, 0, 0);
    private static final String LEAGUE_1889 = "Football League 1889-90";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** One carry-over with everything the tests compare, taken before the transplant changes the objects. */
    private static final class Run {
        SaveGame save;
        SaveGame fresh;
        Club savedClub;
        Club freshClub;
        Object freshLeagueBefore;
        List<Match> freshFixtures;
        Map<String, String> menBefore = new HashMap<>();
        Set<Long> freshOnlyMen = new HashSet<>();
        Player movedToAi;
        Club aiClub;
        CareerCarryOver.Result result;
    }

    private static Run run(String saveFile) throws IOException {
        Run r = new Run();
        r.fresh = freshWorld();
        r.save = load(saveFile);
        r.savedClub = r.save.getCurrentClub();
        assertNotNull(r.savedClub);
        r.freshClub = r.fresh.getClubById(r.savedClub.getId());
        assertNotNull(r.freshClub, "the start world has the club");
        r.freshLeagueBefore = r.freshClub.getCurrentLeague();
        r.freshFixtures = new ArrayList<>(r.freshClub.getScheduledMatches());
        for (Player p : r.savedClub.getPlayers()) {
            r.menBefore.put(key(p), describe(p, r.savedClub));
        }
        // a man of the saved squad (a data man) stands in an AI squad of 1889-90; that club has eleven men
        Set<Long> savedIds = new HashSet<>();
        for (Player p : r.savedClub.getPlayers()) {
            savedIds.add(p.getId());
        }
        r.aiClub = r.fresh.getAllClubs().stream().filter(c -> "stoke".equals(c.getDataId())).findFirst().orElseThrow();
        for (Player p : new ArrayList<>(r.freshClub.getPlayers())) {
            if (r.movedToAi == null && savedIds.contains(p.getId()) && p.getId() < IdAllocator.GAME_START) {
                r.movedToAi = p;
                PlayerContract c = r.freshClub.getContractForPlayer(p.getId());
                r.freshClub.getPlayers().remove(p);
                r.freshClub.getPlayerContracts().remove(c);
                c.setClubId(r.aiClub.getId());
                r.aiClub.getPlayers().add(p);
                r.aiClub.addPlayerContract(c);
                p.getPerson().setCurrentClubId(r.aiClub.getId());
            }
        }
        assertNotNull(r.movedToAi, "a data man of the saved squad");
        while (r.aiClub.getPlayers().size() > CareerCarryOver.MIN_SQUAD) {
            Player extra = r.aiClub.getPlayers().get(r.aiClub.getPlayers().size() - 1);
            if (extra == r.movedToAi) {
                extra = r.aiClub.getPlayers().get(0);
            }
            r.aiClub.getPlayers().remove(extra);
            r.aiClub.getPlayerContracts().remove(r.aiClub.getContractForPlayer(extra.getId()));
            extra.getPerson().setCurrentClubId(null);
            r.fresh.getFreeAgents().add(extra);
        }
        for (Player p : r.freshClub.getPlayers()) {
            if (!savedIds.contains(p.getId())) {
                r.freshOnlyMen.add(p.getId());
            }
        }
        r.result = CareerCarryOver.transplant(r.save, r.fresh);
        return r;
    }

    // ------------------------------------------------------------------------------------------------ the club

    @Test
    void theClubsMenComeFromTheSaveWithTheirAttributesAgesContractsConditionAndFans() throws IOException {
        Run r = run(AUTUMN);
        Club club = r.result.club();
        assertSame(r.freshClub, club, "the club object stays the world's (Leagues hold it)");
        assertEquals(r.menBefore.size(), club.getPlayers().size());
        for (Player p : club.getPlayers()) {
            assertEquals(r.menBefore.get(key(p)), describe(p, club), "carried as he was: " + key(p));
            assertEquals(club.getId(), p.getPerson().getCurrentClubId());
            assertEquals(p.getId(), p.getPerson().getId());
        }
        assertEquals(club.getPlayers().size(), club.getPlayerContracts().size(), "one engagement a man");
        for (PlayerContract c : club.getPlayerContracts()) {
            assertEquals(club.getId(), c.getClubId());
        }
    }

    @Test
    void balanceBooksGroundCommitteeAndSupportersComeFromTheSave() throws IOException {
        Run r = run(AUTUMN);
        Club club = r.result.club();
        assertEquals(0, r.savedClub.getClubBalance().compareTo(club.getClubBalance()));
        assertSame(r.savedClub.getFinancialHistory(), club.getFinancialHistory());
        assertSame(r.savedClub.getExpensesHistory(), club.getExpensesHistory());
        assertSame(r.savedClub.getStadium(), club.getStadium(), "the ground as the save left it");
        assertNotNull(club.getCommittee());
        assertSame(r.savedClub.getCommittee(), club.getCommittee());
        assertEquals(r.savedClub.getSupporters(), club.getSupporters());
        assertSame(r.savedClub.getRecords(), club.getRecords(), "the club's record book");
    }

    @Test
    void leagueMembershipAndTheNewFixturesStayTheStartWorlds() throws IOException {
        Run r = run(AUTUMN);
        Club club = r.result.club();
        assertSame(r.freshLeagueBefore, club.getCurrentLeague());
        assertEquals(r.freshFixtures, club.getScheduledMatches());
        for (Club c : r.fresh.getAllClubs()) {
            if (c.getId().equals(club.getId())) {
                assertSame(club, c);
            }
        }
    }

    @Test
    void theSecretaryComesWithHisCareerReputationAndFame() throws IOException {
        Run r = run(AUTUMN);
        Person savedOwner = r.save.getOwner();
        String name = savedOwner.getName() + " " + savedOwner.getLastname();
        Integer reputation = savedOwner.getReputation();
        SaveGame g = r.result.game();
        Person owner = g.getOwner();
        assertSame(savedOwner, owner);
        assertEquals(name, owner.getName() + " " + owner.getLastname());
        assertEquals(reputation, owner.getReputation());
        assertEquals(r.result.club().getId(), owner.getCurrentClubId());
        assertSame(r.result.club(), g.getCurrentClub());
        assertEquals(1, g.getAllPersons().stream().filter(p -> p == owner).count(), "in the world once");
        assertSame(r.save.getCareerRecord(), g.getCareerRecord());
        if (r.result.club().getCommittee().getSecretaryId() != null) {
            assertEquals(owner.getId(), r.result.club().getCommittee().getSecretaryId(), "the committee's secretary");
        }
        assertTrue(owner.getId() >= IdAllocator.GAME_START);
    }

    @Test
    void theMatchHistoryComesWithRenumberedIdsAndItsEditions() throws IOException {
        Run r = run(AUTUMN);
        Club club = r.result.club();
        assertFalse(club.getPlayedMatches().isEmpty(), "autumn 1888: matches played");
        Set<Long> editionIds = new HashSet<>();
        for (Competition c : r.fresh.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                editionIds.add(e.getId());
            }
        }
        for (Competition c : r.fresh.getAllCups()) {
            for (CompetitionEdition e : c.getEditions()) {
                editionIds.add(e.getId());
            }
        }
        Set<Long> men = new HashSet<>();
        club.getPlayers().forEach(p -> men.add(p.getId()));
        boolean ourScorer = false;
        for (Match m : club.getPlayedMatches()) {
            assertTrue(club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()));
            if (m.getCompetitionEditionId() != null) {
                assertTrue(editionIds.contains(m.getCompetitionEditionId()), "its edition is carried: " + m.getId());
            }
            List<Long> ours = club.getId().equals(m.getHomeClubId()) ? m.getHomeScorerIds() : m.getAwayScorerIds();
            for (Long id : ours) {
                ourScorer |= men.contains(id);
            }
        }
        assertTrue(ourScorer, "the scorers follow their men's numbers");
    }

    // ------------------------------------------------------------------------------------------------ history

    @Test
    void theSeasonAsPlayedReplacesTheRealOneAndTheNewSeasonStays() throws IOException {
        Run r = run(AUTUMN);
        SaveGame g = r.result.game();
        // CARRY-89b: the start date stays the new world's (its scripts run from it); History shows the played season
        assertEquals(START_1889, g.getGameStartDate(), "the world's own start");
        Competition league = footballLeague(g);
        List<CompetitionEdition> old = league.getEditions().stream()
                .filter(e -> CareerCarryOver.seasonOf(e) == 1888).toList();
        assertEquals(1, old.size(), "one 1888-89 edition: " + league.getEditions());
        Competition saved = footballLeague(r.save);
        assertTrue(saved.getEditions().contains(old.get(0)), "the save's own edition");
        assertTrue(league.getEditions().stream().anyMatch(e -> LEAGUE_1889.equals(e.getName())), "1889-90 stays");
        assertTrue(r.result.editionsCarried() > 0);
        // every club's record book is the one the save played
        for (Club c : r.save.getAllClubs()) {
            Club same = g.getClubById(c.getId());
            if (same != null && c.getRecords() != null) {
                ClubRecords rec = same.getRecords();
                assertSame(c.getRecords(), rec, c.getName());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the world

    @Test
    void aManInAnAiSquadStaysWithThePlayerAndTheAiClubSignsALocalMan() throws IOException {
        Run r = run(AUTUMN);
        Long moved = r.movedToAi.getId();
        assertTrue(r.result.takenFromAi().contains(moved));
        assertTrue(r.result.club().getPlayers().stream().anyMatch(p -> moved.equals(p.getId())));
        assertTrue(r.aiClub.getPlayers().stream().noneMatch(p -> moved.equals(p.getId())));
        assertNull(r.aiClub.getContractForPlayer(moved));
        assertEquals(CareerCarryOver.MIN_SQUAD, r.aiClub.getPlayers().size(), "topped up to eleven");
        assertEquals(1, r.result.generatedForAi().size());
        Long gen = r.result.generatedForAi().get(0);
        assertTrue(r.aiClub.getPlayers().stream().anyMatch(p -> gen.equals(p.getId())));
        assertNotNull(r.aiClub.getContractForPlayer(gen));
        noDuplicatePerson(r.result.game());
    }

    @Test
    void theStartWorldsOwnMenOfTheClubLeaveForTheFreeAgents() throws IOException {
        Run r = run(AUTUMN);
        assertEquals(r.freshOnlyMen, new HashSet<>(r.result.releasedToFreeAgents()));
        for (Long id : r.freshOnlyMen) {
            assertTrue(r.fresh.getFreeAgents().stream().anyMatch(p -> id.equals(p.getId())), "free: " + id);
        }
        noDuplicatePerson(r.result.game());
    }

    @Test
    void theSavesGameIdsAreRenumberedAndNoIdIsUsedTwice() throws IOException {
        Run r = run(AUTUMN);
        assertFalse(r.result.remapped().isEmpty());
        for (Long now : r.result.remapped().values()) {
            assertTrue(now >= IdAllocator.GAME_START);
        }
        assertTrue(r.fresh.getIdAllocator().peek() > r.result.remapped().values().stream().mapToLong(x -> x).max()
                .orElse(0));
        Set<Long> matchIds = new HashSet<>();
        for (Club c : r.fresh.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                matchIds.add(m.getId());
            }
        }
        for (Match m : r.result.club().getPlayedMatches()) {
            assertFalse(matchIds.contains(m.getId()), "a carried match keeps no id of a new fixture: " + m.getId());
        }
        noDuplicatePerson(r.result.game());
    }

    @Test
    void aSaveWithoutAClubIsRefused() throws IOException {
        SaveGame fresh = freshWorld();
        SaveGame save = load(AUTUMN);
        save.getOwner().setCurrentClubId(null);
        assertThrows(IllegalArgumentException.class, () -> CareerCarryOver.transplant(save, fresh));
        assertTrue(CareerCarryOver.needsSeasonEnd(load(AUTUMN), fresh), "autumn 1888 is before 1889-90");
    }

    @Test
    void theSameInputsGiveTheSameResult() throws IOException {
        String first = fingerprint(run(AUTUMN));
        String second = fingerprint(run(AUTUMN));
        assertTrue(first.length() > 1000);
        assertEquals(first, second);
    }

    /** The whole path on the spring save: the committee finishes 1888-89, the played final table is carried. */
    @Test
    void theWholePathFinishesTheSeasonAndCarriesItsChampion() throws IOException {
        SaveGame fresh = freshWorld();
        SaveGame save = load(SPRING);
        assertTrue(CareerCarryOver.needsSeasonEnd(save, fresh));
        CareerCarryOver.Result result = CareerCarryOver.carryOver(application, save, fresh);
        assertFalse(CareerCarryOver.needsSeasonEnd(save, fresh), "the save stands in 1889: " + save.getGameDate());
        CompetitionEdition played = footballLeague(result.game()).getEditions().stream()
                .filter(e -> CareerCarryOver.seasonOf(e) == 1888).findFirst().orElseThrow();
        assertFalse(played.getFinalStandings().isEmpty(), "the final table of 1888-89 as played");
        assertNotNull(played.getChampionsId(), "its champion");
        assertNotNull(result.game().getClubById(played.getChampionsId()));
        noDuplicatePerson(result.game());
    }

    // ------------------------------------------------------------------------------------------------ fixtures

    /** A stub of the 1889-90 start world: a new career at Preston moved to 1 August 1889, with its 1889-90 edition. */
    private static SaveGame freshWorld() {
        application.prepareNewGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Fresh");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        Season season = db.getSeasonByDataId("1888-89");
        SaveGame game = new NewCareerBuilder(application).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("preston-north-end")));
        game.setSeed(SEED);
        game.setGameStartDate(START_1889);
        game.setGameDate(START_1889);
        CompetitionEdition next = new CompetitionEdition();
        next.setId(game.getIdAllocator().nextId());
        next.setName(LEAGUE_1889);
        next.setStartDate(LocalDateTime.of(1889, 9, 7, 15, 0));
        footballLeague(game).getEditions().add(next);
        return game;
    }

    private static Competition footballLeague(SaveGame game) {
        for (Competition c : game.getAllLeagues()) {
            if ("football-league".equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no Football League in " + game.getAllLeagues());
    }

    private static SaveGame load(String file) throws IOException {
        try (InputStream raw = CareerCarryOverTests.class.getClassLoader().getResourceAsStream(file)) {
            assertNotNull(raw, file);
            try (InputStream in = new GZIPInputStream(raw)) {
                LoadResult result = SaveCodec.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                assertTrue(result.isLoaded(), result.toString());
                return result.getGame();
            }
        }
    }

    private static String key(Player p) {
        return p.getPerson().getName() + " " + p.getPerson().getLastname() + " " + p.getPerson().getBirthDate();
    }

    private static String describe(Player p, Club club) {
        PlayerContract c = club.getContractForPlayer(p.getId());
        return key(p) + " " + p.getPosition() + " " + p.getPassing() + "," + p.getAcceleration() + ","
                + p.getShotStopping() + "," + p.getCourage() + " cond " + p.getCondition() + " fans "
                + (p.getFans() != null ? p.getFans().getPoints() : null) + " contract "
                + (c != null ? c.getContractType() + "/" + c.getWeeklyWage() + "/" + c.getEndDate() : null);
    }

    private static void noDuplicatePerson(SaveGame g) {
        Map<Long, String> where = new HashMap<>();
        for (Club c : g.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                String before = where.put(p.getPerson().getId(), c.getName());
                assertNull(before, p.getPerson().getId() + " at " + before + " and " + c.getName());
            }
        }
        for (Player p : g.getFreeAgents()) {
            String before = where.put(p.getPerson().getId(), "free");
            assertNull(before, p.getPerson().getId() + " at " + before + " and free");
        }
        Set<Long> persons = new HashSet<>();
        for (Person p : g.getAllPersons()) {
            assertTrue(persons.add(p.getId()), "one person a number: " + p.getId());
        }
    }

    private static String fingerprint(Run r) {
        StringBuilder sb = new StringBuilder();
        Club club = r.result.club();
        sb.append(r.result.remapped()).append('\n').append(r.result.generatedForAi()).append('\n');
        for (Player p : club.getPlayers()) {
            sb.append(p.getId()).append(' ').append(describe(p, club)).append('\n');
        }
        for (Player p : r.aiClub.getPlayers()) {
            sb.append(p.getId()).append(' ').append(describe(p, r.aiClub)).append('\n');
        }
        for (Match m : club.getPlayedMatches()) {
            sb.append(m.getId()).append(':').append(m.getCompetitionEditionId()).append(m.getHomeScorerIds())
                    .append(m.getAwayScorerIds()).append('\n');
        }
        for (CompetitionEdition e : footballLeague(r.result.game()).getEditions()) {
            sb.append(e.getId()).append(e.getName()).append(e.getParticipantClubsIds()).append('\n');
        }
        sb.append(r.result.game().getOwner().getId()).append(r.result.game().getIdAllocator().peek());
        return sb.toString();
    }
}
