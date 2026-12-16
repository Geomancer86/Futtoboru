package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CLUB-ARRIVALS: an 1888 career takes in the clubs the later packs list, as non-league clubs on their founding day
 * (Sheffield United, 22 March 1889) or the pack's handover (1 April), with ground, pack men and a full squad, a news
 * letter, and a place among the applicants at the next meeting; an older save catches up at load with one item.
 */
@Tag("slow") // D111: 27 s, over the 2 s of a per-merge test
class ClubArrivalsTests extends BaseTest {

    static final LocalDateTime SHEFFIELD_DAY = LocalDateTime.of(1889, 3, 22, 4, 0);
    static final LocalDateTime HANDOVER_1889 = LocalDateTime.of(1889, 4, 1, 4, 0);
    static final LocalDateTime SAVED_AT = LocalDateTime.of(2026, 12, 5, 12, 0);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static PlayerBot newGame() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        return PlayerBot.newGame(1888L, s);
    }

    private static ClubArrivals.Context ctx(PlayerBot bot, List<Message> sink) {
        return new ClubArrivals.Context(bot.game(), DatabaseLoader.getInstance(), bot.app.random(),
                sink != null ? sink::add : null);
    }

    private static ClubArrivals.Arrival find(List<ClubArrivals.Arrival> all, String id) {
        return all.stream().filter(a -> a.clubDataId().equals(id)).findFirst().orElse(null);
    }

    @Test
    void theLaterPacksClubsAreListedWithTheirDays() {
        PlayerBot bot = newGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<ClubArrivals.Arrival> all = ClubArrivals.arrivals(bot.game(), db);
        ClubArrivals.Arrival sheffield = find(all, "sheffield-united");
        assertNotNull(sheffield, "Sheffield United arrives");
        assertEquals(LocalDate.of(1889, 3, 22), sheffield.day(), "on its founding day");
        assertEquals("1889-90", sheffield.squadSeason());
        assertEquals(LocalDate.of(1892, 3, 15), find(all, "liverpool").day(), "Liverpool on its founding day");
        assertEquals(LocalDate.of(1889, 4, 1), find(all, "royal-arsenal").day(), "no day known: the 1889-90 handover");
        assertEquals("1890-91", find(all, "ardwick").squadSeason());
        assertNotNull(find(all, "newcastle-united"));
        for (ClubArrivals.Arrival a : all) {
            assertNull(ClubArrivals.inGame(bot.game(), a.clubDataId()), a.clubDataId() + " is not in the 1888 world");
            assertFalse(db.entersLater(a.clubDataId()), a.clubDataId() + " enters with its league instead");
            assertEquals("england", db.getGameData().get("club", a.clubDataId()).ref("country"),
                    a.clubDataId() + ": only the career's countries");
        }
        for (int i = 1; i < all.size(); i++) {
            assertFalse(all.get(i).day().isBefore(all.get(i - 1).day()), "by day");
        }
    }

    @Test
    void sheffieldUnitedArrivesOnItsDayWithGroundSquadAndNews() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        List<Message> news = new ArrayList<>();
        assertTrue(ClubArrivals.daily(ctx(bot, news), SHEFFIELD_DAY.minusDays(1)).isEmpty(), "not before its day");
        int before = g.getAllClubs().size();
        g.setGameDate(SHEFFIELD_DAY);
        List<Club> in = ClubArrivals.daily(ctx(bot, news), SHEFFIELD_DAY);
        assertEquals(1, in.size(), "only Sheffield United on 22 March 1889");
        Club su = in.get(0);
        assertEquals("sheffield-united", su.getDataId());
        assertEquals(before + 1, g.getAllClubs().size());
        assertTrue(su == g.getClubById(su.getId()), "the game's own object");
        assertNull(DatabaseLoader.getInstance().getClubByDataId("sheffield-united"), "no database copy");
        assertNotNull(su.getStadium());
        assertEquals("bramall-lane", su.getStadium().getDataId());
        assertTrue(su.getStadium().getCapacity() > 0);
        assertNull(Leagues.of(g, su), "a non-league club");
        assertNotNull(su.getCommittee(), "its committee from its first day");
        assertTrue(su.getPlayers().size() >= 11, su.getPlayers().size() + " men");
        long real = su.getPlayers().stream().filter(p -> p.getPerson().getDataId() != null).count();
        assertTrue(real >= 6, real + " of its pack men");
        for (Player p : su.getPlayers()) {
            PlayerContract c = su.getContractForPlayer(p.getId());
            assertNotNull(c, p.getPerson().getLastname() + " is engaged");
            assertEquals(LocalDate.of(1890, 4, 30), c.getEndDate().toLocalDate(), "for 1889-90");
            assertEquals(su.getId(), p.getPerson().getCurrentClubId());
        }
        assertEquals(1, news.size());
        assertEquals(ClubArrivals.MSG_ARRIVED, news.get(0).getMessageType());
        assertTrue(news.get(0).getTitle().contains("Sheffield United"), news.get(0).getTitle());
        assertTrue(news.get(0).getTitle().contains("Bramall Lane"), news.get(0).getTitle());
        assertTrue(ClubArrivals.daily(ctx(bot, news), SHEFFIELD_DAY).isEmpty(), "once");
        assertEquals(1, news.size());
    }

    @Test
    void theHandoverClubsArriveTogetherAndNoManIsInTwoSquads() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        List<Message> news = new ArrayList<>();
        g.setGameDate(SHEFFIELD_DAY);
        ClubArrivals.daily(ctx(bot, news), SHEFFIELD_DAY);
        g.setGameDate(HANDOVER_1889);
        List<Club> in = ClubArrivals.daily(ctx(bot, news), HANDOVER_1889);
        assertTrue(in.size() >= 10, in.size() + " clubs at the 1889-90 handover");
        assertNotNull(ClubArrivals.inGame(g, "royal-arsenal"));
        assertNotNull(ClubArrivals.inGame(g, "newton-heath"));
        assertEquals(2, news.size(), "one letter for 22 March, one for 1 April");
        // a pack man already in the world stays where the save has him: no arriving man is also elsewhere
        Set<String> newcomers = new HashSet<>();
        Set<Long> arrivedIds = new HashSet<>();
        Set<Long> grounds = new HashSet<>();
        in.add(ClubArrivals.inGame(g, "sheffield-united"));
        for (Club c : in) {
            arrivedIds.add(c.getId());
            for (Player p : c.getPlayers()) {
                String id = p.getPerson().getDataId();
                if (id != null) {
                    assertTrue(newcomers.add(id), id + " is in two arriving squads");
                }
            }
        }
        for (Club c : g.getAllClubs()) {
            if (!arrivedIds.contains(c.getId())) {
                for (Player p : c.getPlayers()) {
                    assertFalse(p.getPerson().getDataId() != null && newcomers.contains(p.getPerson().getDataId()),
                            p.getPerson().getDataId() + " is at " + c.getName() + " and at an arriving club");
                }
            }
            if (c.getStadium() != null && c.getStadium().getId() != null && arrivedIds.contains(c.getId())) {
                assertTrue(grounds.add(c.getStadium().getId()), c.getName() + ": stadium id shared");
            }
        }
        for (Club c : g.getAllClubs()) {
            if (!arrivedIds.contains(c.getId()) && c.getStadium() != null) {
                assertFalse(grounds.contains(c.getStadium().getId()), c.getName() + "'s stadium id reused");
            }
        }
    }

    @Test
    void anArrivedClubStandsForElection() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        for (int d = 0; d < 60 && Leagues.topOf(g, "england-fl") == null; d++) {
            bot.playDay(); // the League is formed in April 1888
        }
        assertNotNull(Leagues.topOf(g, "england-fl"), "the League exists");
        g.setGameDate(SHEFFIELD_DAY);
        Club su = ClubArrivals.daily(ctx(bot, null), SHEFFIELD_DAY).get(0);
        ReElectionManager rm = bot.app.getGameEngine().getAuthorityManager().getReElectionManager();
        assertTrue(rm.eligibleApplicants(Leagues.topOf(g, "england-fl")).contains(su),
                "Sheffield United may apply to the League by the save's own vote");
    }

    @Test
    void anOlderSaveCatchesUpAtLoadWithOneItem() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        // a save made before arrivals existed: its day is past the 1889-90 handover and it has none of the clubs
        g.setGameDate(LocalDateTime.of(1889, 6, 1, 4, 0));
        SaveGame loaded = SaveCodec.decode(SaveCodec.encode(g, "arrivals", SAVED_AT)).getGame();
        assertNotNull(loaded);
        Club su = ClubArrivals.inGame(loaded, "sheffield-united");
        assertNotNull(su, "caught up at load");
        assertTrue(su.getPlayers().size() >= 11);
        assertNotNull(ClubArrivals.inGame(loaded, "royal-arsenal"));
        assertNull(ClubArrivals.inGame(loaded, "ardwick"), "1890-91's clubs still ahead");
        long items = loaded.getAllMessages().stream()
                .filter(m -> ClubArrivals.MSG_SINCE.equals(m.getMessageType())).count();
        assertEquals(1, items, "one 'clubs formed since' item");
        assertTrue(loaded.getAllMessages().stream().noneMatch(m -> ClubArrivals.MSG_ARRIVED.equals(m.getMessageType())));
        // loading it again changes nothing (the load stays idempotent)
        int clubs = loaded.getAllClubs().size();
        SaveGame again = SaveCodec.decode(SaveCodec.encode(loaded, "arrivals", SAVED_AT)).getGame();
        assertEquals(clubs, again.getAllClubs().size());
        assertEquals(1, again.getAllMessages().stream()
                .filter(m -> ClubArrivals.MSG_SINCE.equals(m.getMessageType())).count());
    }
}
