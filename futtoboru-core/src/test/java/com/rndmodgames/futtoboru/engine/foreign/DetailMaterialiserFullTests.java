package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/** LD-08: Squads to Full, finances from the wealth band, staff, contracts and grounds; the raised league's books. */
class DetailMaterialiserFullTests {

    private static final AiSquads.Names NAMES = new AiSquads.Names(List.of("Juan", "Pedro", "Luis", "Carlos"),
            List.of("Rocha", "Silva", "Cortes", "Lezcano"));
    private static final String LEAGUE = "test-t2-primera-b";
    private static final String SEASON = "1966";
    private static final LocalDate DAY = LocalDate.of(1966, 7, 1);
    private static final List<String> IDS = List.of("alpha", "beta", "gamma", "delta");
    private static final Map<String, Profession> PROFESSIONS = new HashMap<>();

    static {
        long id = 1;
        for (String p : List.of(Profession.PLAYER, Profession.COACH, Profession.PHYSIO, Profession.CHIEF_SCOUT,
                Profession.ASSISTANT_MANAGER, Profession.YOUTH_COACH)) {
            Profession prof = new Profession();
            prof.setId(id++);
            prof.setDataId(p);
            PROFESSIONS.put(p, prof);
        }
    }

    /** every post open but the youth coach's (not yet on its ladder row) */
    private static final DetailMaterialiser.FullWorld WORLD = new DetailMaterialiser.FullWorld(DAY, c -> NAMES,
            PROFESSIONS::get, (club, post) -> !Profession.YOUTH_COACH.equals(post));

    private static List<Club> clubs() {
        List<Club> out = new ArrayList<>();
        long id = 500;
        for (String dataId : IDS) {
            Club c = new Club();
            c.setId(id++);
            c.setDataId(dataId);
            c.setName(Character.toUpperCase(dataId.charAt(0)) + dataId.substring(1));
            out.add(c);
        }
        return out;
    }

    private static List<DetailUpgrade> raise(SaveGame game, List<Club> clubs, long seed) {
        return DetailMaterialiser.raiseToFull(game, RandomSource.seeded(seed), null, LEAGUE, SEASON, Detail.SQUADS,
                Detail.FULL, clubs, WORLD);
    }

    @Test
    void onlyAMoveIntoQuickOrFullCrosses() {
        assertTrue(DetailMaterialiser.crossesToFull(Detail.SQUADS, Detail.FULL));
        assertTrue(DetailMaterialiser.crossesToFull(Detail.SCORES, Detail.QUICK));
        assertFalse(DetailMaterialiser.crossesToFull(Detail.QUICK, Detail.FULL));
        assertFalse(DetailMaterialiser.crossesToFull(Detail.SCORES, Detail.SQUADS));
        SaveGame game = new SaveGame();
        assertTrue(DetailMaterialiser.raiseToFull(game, RandomSource.seeded(1), null, LEAGUE, SEASON, Detail.QUICK,
                Detail.FULL, clubs(), WORLD).isEmpty());
        assertTrue(game.getDetailUpgrades().isEmpty());
    }

    @Test
    void eachClubGetsMenContractsStaffAGroundAndBooksAllLabelledGenerated() {
        SaveGame game = new SaveGame();
        List<Club> clubs = clubs();
        List<DetailUpgrade> rows = raise(game, clubs, 1966);
        assertEquals(IDS.size(), rows.size());
        Set<String> bands = new HashSet<>();
        for (int i = 0; i < clubs.size(); i++) {
            Club c = clubs.get(i);
            DetailUpgrade row = rows.get(i);
            WealthBand band = WealthBand.of(row.getWealthBand());
            assertNotNull(band, c.getDataId());
            bands.add(band.id());
            assertEquals(AiSquads.SQUAD_SIZE, c.getPlayers().size(), "the squad's men are people now");
            assertEquals(AiSquads.SQUAD_SIZE, c.getPlayerContracts().size(), "each with an engagement");
            for (com.rndmodgames.futtoboru.data.Player p : c.getPlayers()) {
                assertNotNull(p.getCeiling(), "RG-3a: a generated man has a hidden ceiling");
                assertTrue(p.getCeiling() >= 0 && p.getCeiling() <= 1);
            }
            for (PlayerContract k : c.getPlayerContracts()) {
                assertTrue(k.getWeeklyWage().signum() > 0);
                assertTrue(k.getEndDate().getYear() > DAY.getYear());
                // FIX-REDDEV: it ends on the last moment of a season of the club's country, 1 to 3 seasons on
                int last = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(c,
                        k.getEndDate().toLocalDate());
                assertEquals(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(c, last),
                        k.getEndDate(), "a season's end");
                int first = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(c, DAY);
                assertTrue(last >= first && last < first + DetailMaterialiser.CONTRACT_YEARS, "season " + last);
                assertTrue(row.isGenerated(k.getPlayerId()), "every man labelled generated (D65)");
            }
            assertEquals(4, row.getGeneratedStaff().size(), "four posts open, the youth coach's not yet");
            assertNull(c.getStaffId(PROFESSIONS.get(Profession.YOUTH_COACH).getId()));
            for (String post : StaffPosts.POSTS) {
                if (!Profession.YOUTH_COACH.equals(post)) {
                    Long man = c.getStaffId(PROFESSIONS.get(post).getId());
                    assertTrue(row.isGenerated(man), post);
                }
            }
            assertTrue(row.isGeneratedGround());
            assertEquals(band.capacity(), c.getStadium().getCapacity());
            assertEquals(0, band.opening().compareTo(c.getClubBalance()), "books open from the band");
            assertEquals(0, band.opening().compareTo(row.getOpeningBalance()));
            assertEquals(1, c.getFinancialHistory().size(), "the opening balance is a history row");
        }
        assertEquals(IDS.size(), game.getAiSquads().size(), "Squads first, the one squads path");
        assertEquals(IDS.size() * (AiSquads.SQUAD_SIZE + 4), game.getAllPersons().size());
        assertTrue(bands.size() > 1, "the bands follow the squads' strength: " + bands);
    }

    @Test
    void fromScoresTheSquadsStepComesFirstWithTheSameMen() {
        SaveGame squads = new SaveGame();
        List<AiSquad> made = DetailMaterialiser.raiseLeague(squads, RandomSource.seeded(7), null, LEAGUE, SEASON,
                Detail.SCORES, Detail.SQUADS, IDS, c -> NAMES);
        SaveGame full = new SaveGame();
        DetailMaterialiser.raiseToFull(full, RandomSource.seeded(7), null, LEAGUE, SEASON, Detail.SCORES, Detail.FULL,
                clubs(), WORLD);
        for (int i = 0; i < IDS.size(); i++) {
            assertEquals(made.get(i).getMen().toString(), full.getAiSquads().get(i).getMen().toString());
        }
    }

    @Test
    void aClubIsRaisedOnceAndKeepsItsOwnGroundAndBooks() {
        SaveGame game = new SaveGame();
        List<Club> clubs = clubs();
        Stadium own = new Stadium();
        own.setCapacity(1234);
        clubs.get(0).setStadium(own);
        clubs.get(0).setClubBalance(new BigDecimal("77"));
        List<DetailUpgrade> first = raise(game, clubs, 1966);
        assertSame(own, clubs.get(0).getStadium());
        assertFalse(first.get(0).isGeneratedGround());
        assertEquals(0, new BigDecimal("77").compareTo(clubs.get(0).getClubBalance()));
        assertNull(first.get(0).getOpeningBalance());

        int persons = game.getAllPersons().size();
        List<DetailUpgrade> again = raise(game, clubs, 999);
        assertSame(first.get(1), again.get(1));
        assertEquals(persons, game.getAllPersons().size(), "made once");
        assertEquals(AiSquads.SQUAD_SIZE, clubs.get(1).getPlayers().size());
    }

    @Test
    void theRoundRobinMeetsEveryPairOnceInARound() {
        Set<String> met = new HashSet<>();
        for (int n = 0; n < 3; n++) {
            Set<Integer> playing = new HashSet<>();
            for (int[] p : FullRounds.pairs(4, n)) {
                assertTrue(playing.add(p[0]) && playing.add(p[1]), "a club plays once a round");
                assertTrue(met.add(Math.min(p[0], p[1]) + "-" + Math.max(p[0], p[1])));
            }
        }
        assertEquals(6, met.size());
        assertEquals(2, FullRounds.pairs(5, 0).size(), "odd count: one rests");
    }

    /** a world raised and played a few rounds */
    private record Played(SaveGame game, List<Club> clubs, List<DetailUpgrade> rows, List<FullRounds.Result> results) {
    }

    private static Played play(long seed, int rounds) {
        SaveGame game = new SaveGame();
        List<Club> clubs = clubs();
        List<DetailUpgrade> rows = raise(game, clubs, seed);
        List<FullRounds.Result> results = FullRounds.play(game, RandomSource.seeded(seed), LEAGUE, SEASON, clubs,
                LocalDate.of(1966, 8, 20), 0, rounds);
        return new Played(game, clubs, rows, results);
    }

    @Test
    void anUpgradedLeaguePlaysAFewRoundsAndItsBooksBalance() {
        Played p = play(1966, 4);
        assertEquals(8, p.results().size(), "two matches a round");
        for (int i = 0; i < p.clubs().size(); i++) {
            Club c = p.clubs().get(i);
            BigDecimal gates = BigDecimal.ZERO;
            for (MatchIncome m : c.getMatchIncomes()) {
                gates = gates.add(m.getTicketRevenue());
            }
            BigDecimal spent = BigDecimal.ZERO;
            for (ClubExpenses e : c.getExpensesHistory()) {
                spent = spent.add(e.getTotalExpenses());
                assertTrue(e.getPlayerWages().signum() > 0 && e.getStaffWages().signum() > 0, "men and staff paid");
            }
            assertEquals(4, c.getExpensesHistory().size(), "one week booked a round");
            assertFalse(c.getMatchIncomes().isEmpty(), c.getDataId() + " had a home gate");
            assertEquals(0, gates.compareTo(c.getSeasonIncome()), "income booked = gates");
            assertEquals(0, spent.compareTo(c.getSeasonExpenditure()), "expenditure booked = weeks");
            BigDecimal expected = p.rows().get(i).getOpeningBalance().add(gates).subtract(spent);
            assertEquals(0, expected.compareTo(c.getClubBalance()),
                    c.getDataId() + ": opening + gates - weeks = balance");
            assertEquals(1 + 4, c.getFinancialHistory().size(), "the opening row and a snapshot a week");
        }
        Map<String, Integer> played = new HashMap<>();
        for (FullRounds.Result r : p.results()) {
            played.merge(r.home(), 1, Integer::sum);
            played.merge(r.away(), 1, Integer::sum);
            assertTrue(r.attendance() > 0 && r.gate().signum() > 0);
        }
        for (String id : IDS) {
            assertEquals(4, played.get(id), id);
        }
    }

    @Test
    void sameSeedSameResult() {
        Played a = play(1966, 3);
        Played b = play(1966, 3);
        assertEquals(a.rows().toString(), b.rows().toString());
        assertEquals(a.results(), b.results());
        for (int i = 0; i < a.clubs().size(); i++) {
            assertEquals(0, a.clubs().get(i).getClubBalance().compareTo(b.clubs().get(i).getClubBalance()));
            assertEquals(a.clubs().get(i).getPlayers().get(5).getPositioning(),
                    b.clubs().get(i).getPlayers().get(5).getPositioning());
        }
        Played c = play(1967, 3);
        assertFalse(a.results().equals(c.results()) && a.rows().toString().equals(c.rows().toString()),
                "another seed, another league");
    }
}
