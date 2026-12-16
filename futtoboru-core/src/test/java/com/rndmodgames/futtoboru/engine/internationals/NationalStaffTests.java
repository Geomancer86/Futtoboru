package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-16: a national side's staff posts come from the body's dated {@code posts.json} row (none = no staff), a man hired
 * for one is paid by the Association (the wage is on the side's slot), the budget row caps what it will pay, an AI side
 * fills its posts by the same short list, and the physio and doctor cut a called-up man's injury days.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
public class NationalStaffTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final LocalDateTime DAY = LocalDate.of(1889, 3, 4).atTime(9, 0);

    /** the scottish-fa from 1880: two scouts, a physio and a doctor; budget 3 pounds a year only for the physio */
    public static final String POSTS = "[{\"id\": \"posts-sfa-sample\", \"body\": \"scottish-fa\","
            + " \"from\": \"1880-01-01\", \"posts\": [{\"id\": \"physio\", \"count\": 1, \"appointedBy\": \"committee\"},"
            + " {\"id\": \"doctor\", \"count\": 1, \"appointedBy\": \"committee\"},"
            + " {\"id\": \"scout\", \"count\": 2, \"appointedBy\": \"committee\"}],"
            + " \"dualRole\": \"allowed\", \"friendlyRule\": \"body-arranges\","
            + " \"confidence\": \"placeholder\", \"sources\": []}]";

    /** the game data with the sample posts row (the shipped data has none yet) */
    public static GameData sample(String posts) {
        Map<String, String> files = new HashMap<>();
        files.put("core/internationals/posts.json", posts);
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return files.containsKey(path) ? files.get(path) : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        });
    }

    @Test
    void aSideHiresItsPhysioAtTheAssociationsCostAndAiSidesFillTheirPosts() {
        GameData data = sample(POSTS);
        assertEquals("", data.getReport().errorsText());
        AwayWindows windows = AwayWindows.of(data);
        NationalData national = windows.national();
        Map<String, String> bodies = windows.bodyCountry();
        SaveGame game = new SaveGame();
        game.setSeed(16L);
        RandomSource root = RandomSource.seeded(16L);

        NationalData.Posts row = NationalStaff.row(national, bodies, "scotland", DAY.toLocalDate());
        assertNotNull(row, "the sample row covers 1889");
        assertEquals(List.of("physio", "doctor", "scout"), NationalStaff.openRoles(row));
        assertNull(NationalStaff.row(national, bodies, "scotland", LocalDate.of(1870, 1, 1)), "no row, no staff");
        assertEquals(4, NationalStaff.slots(game, row, "scotland").size(), "one physio, one doctor, two scouts");

        // the player's side: a short list is drawn once, one click hires, the wage sits on the side's slot
        List<NationalStaff.Candidate> men = NationalStaff.candidates(game, row, "scotland", "physio", 0, DAY, root);
        assertEquals(NationalStaff.COUNT, men.size());
        assertEquals(men.get(0).id(), NationalStaff.candidates(game, row, "scotland", "physio", 0, DAY, root).get(0).id(),
                "the same men on every look");
        assertFalse(men.get(0).why().contains("nat_staff_"), men.get(0).why());
        assertEquals(NationalStaff.Result.HIRED,
                NationalStaff.hire(game, row, "scotland", "physio", 0, men.get(0).id(), DAY));
        NationalStaff.Slot physio = NationalStaff.slots(game, row, "scotland").get(0);
        assertEquals(men.get(0).id(), physio.personId());
        assertEquals(men.get(0).askPence(), physio.weekPence(), "the Association pays his ask");
        assertTrue(NationalStaff.yearlyWages(game, "scotland") > 0);
        assertEquals(NationalStaff.Result.FILLED,
                NationalStaff.hire(game, row, "scotland", "physio", 0, men.get(1).id(), DAY));
        assertEquals(NationalStaff.Result.NOT_OPEN,
                NationalStaff.hire(game, row, "scotland", "assistant", 0, men.get(1).id(), DAY), "no assistant post");

        // an AI side (the player holds no post) hires every post its row has
        NationalStaff.daily(game, national, bodies, DAY, root);
        for (NationalStaff.Slot s : game.getNationalStaff()) {
            if ("scotland".equals(s.country())) {
                assertFalse(s.vacant(), s.role() + " " + s.index());
            }
        }

        // the physio and the doctor cut a called-up man's injury days; a man not with a side is not helped
        com.rndmodgames.futtoboru.data.Country scot = new com.rndmodgames.futtoboru.data.Country();
        scot.setDataId("scotland");
        com.rndmodgames.futtoboru.data.Person man = new com.rndmodgames.futtoboru.data.Person();
        man.setCountry(scot);
        Player away = new Player();
        away.setPerson(man);
        away.setCallUp(DAY, "m-1");
        Player home = new Player();
        home.setPerson(man);
        assertEquals(20, NationalStaff.sideDays(game, home, 20), "not with a side");
        assertEquals(20, NationalStaff.sideDays(new SaveGame(), away, 20), "no staff, no cut");
        int cut = NationalStaff.sideDays(game, away, 20);
        assertTrue(cut < 20 && cut >= 10, "the physio and the doctor shorten it: " + cut);
    }

    @Test
    void shippedDataGivesA1965NationalPostAHireablePhysioWhomTheMarketNeverOffersAClub() {
        AwayWindows windows = AwayWindows.of(GameData.loadDefault());
        LocalDateTime day = LocalDate.of(1965, 9, 1).atTime(9, 0);
        SaveGame game = new SaveGame();
        game.setSeed(16L);
        RandomSource root = RandomSource.seeded(16L);
        NationalData.Posts row = NationalStaff.row(windows.national(), windows.bodyCountry(), "scotland",
                day.toLocalDate());
        assertNotNull(row, "the shipped data has Scotland's staff row for 1965");
        assertTrue(NationalStaff.openRoles(row).contains("physio"));
        List<NationalStaff.Candidate> men = NationalStaff.candidates(game, row, "scotland", "physio", 0, day, root);
        assertFalse(men.isEmpty(), "a hireable physio");
        Long hired = men.get(0).id();
        assertEquals(NationalStaff.Result.HIRED, NationalStaff.hire(game, row, "scotland", "physio", 0, hired, day));
        assertTrue(NationalStaff.employs(game, hired));

        // a club's free-market draw never returns the man the Association pays
        com.rndmodgames.futtoboru.data.Club club = new com.rndmodgames.futtoboru.data.Club("Some Club");
        club.setId(100L);
        club.setCountry(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId("scotland"));
        game.addClub(club);
        for (int d = 0; d < 40; d++) {
            LocalDateTime when = day.plusDays(d + 1L);
            com.rndmodgames.futtoboru.data.jobs.TrainerSearch s = com.rndmodgames.futtoboru.engine.jobs.TrainerHiring
                    .shortlistNow(game, club, com.rndmodgames.futtoboru.data.Profession.PHYSIO, when, root);
            assertNotNull(s);
            assertFalse(s.getApplicants().contains(hired), "day " + d);
            game.getTrainerSearches().clear();
        }
    }

    @Test
    void theBudgetRowCapsTheWage() {
        String capped = POSTS.replace("\"dualRole\"", "\"budget\": {\"currency\": \"gbp\", \"perYear\": 1,"
                + " \"covers\": [\"physio\"]}, \"dualRole\"");
        GameData data = sample(capped);
        assertEquals("", data.getReport().errorsText());
        AwayWindows windows = AwayWindows.of(data);
        SaveGame game = new SaveGame();
        game.setSeed(16L);
        RandomSource root = RandomSource.seeded(16L);
        NationalData.Posts row = NationalStaff.row(windows.national(), windows.bodyCountry(), "scotland",
                DAY.toLocalDate());
        List<NationalStaff.Candidate> men = NationalStaff.candidates(game, row, "scotland", "physio", 0, DAY, root);
        assertEquals(NationalStaff.Result.OVER_BUDGET,
                NationalStaff.hire(game, row, "scotland", "physio", 0, men.get(0).id(), DAY),
                "a pound a year pays no man");
        List<NationalStaff.Candidate> doctors = NationalStaff.candidates(game, row, "scotland", "doctor", 0, DAY, root);
        assertEquals(NationalStaff.Result.OVER_BUDGET,
                NationalStaff.hire(game, row, "scotland", "doctor", 0, doctors.get(0).id(), DAY),
                "the doctor is not a post the budget covers");
    }
}
