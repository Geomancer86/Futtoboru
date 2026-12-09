package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.ClubArrivals;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CLUB-ARRIVALS: {@link PlayerBot} at Nottingham Forest from the 1888-89 new game into 1892-93, every daily invariant
 * of {@link GameplayRun} kept: the clubs the later packs list are in the running world, Sheffield United (22 March
 * 1889) and Liverpool (15 March 1892) among them, each with its ground and a squad, and each told in the news.
 */
@Tag("slow")
class ClubArrivalsCareerBotTest extends BaseTest {

    private static final LocalDate STOP = LocalDate.of(1892, 9, 1);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anEighteenEightyEightWorldFindsLiverpoolAndSheffieldUnitedInEighteenNinetyTwo() {
        GameplayRun.Plan p = GameplayRun.Plan.of(1888L);
        p.strategy.clubDataId = "nottingham-forest";
        p.until = STOP;
        p.dismissalsPerSeason = 7;
        GameplayRun run = GameplayRun.play(p);
        SaveGame g = run.bot.game();
        assertEquals(STOP, run.bot.today());
        for (String id : new String[] { "sheffield-united", "liverpool", "royal-arsenal", "ardwick", "newcastle-united" }) {
            Club c = ClubArrivals.inGame(g, id);
            assertNotNull(c, id + " is in the 1892-93 world");
            assertTrue(c == g.getClubById(c.getId()), id + ": the game's own object");
            assertNotNull(c.getStadium(), id + " has a ground");
            assertTrue(c.getPlayers().size() >= 11, id + ": " + c.getPlayers().size() + " men");
            League l = Leagues.of(g, c);
            System.out.println("CLUB-ARRIVALS " + id + ": " + (l != null ? l.getName() : "no league") + ", "
                    + c.getPlayers().size() + " men");
        }
        assertEquals("anfield", ClubArrivals.inGame(g, "liverpool").getStadium().getDataId());
        assertTrue(g.getAllMessages().stream().anyMatch(m -> ClubArrivals.MSG_ARRIVED.equals(m.getMessageType())
                && m.getTitle() != null && m.getTitle().contains("Liverpool")), "Liverpool's news letter");
        assertTrue(Leagues.inTwoLeagues(g).isEmpty(), "a club in two leagues: " + Leagues.inTwoLeagues(g));
    }
}
