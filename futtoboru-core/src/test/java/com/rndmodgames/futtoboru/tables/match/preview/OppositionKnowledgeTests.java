package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Card;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Man;

/**
 * MD-01b (D46): on a new game, the opposition card shows each of their men as our judges know him: a man never seen
 * is "no opinion" with no stars; once our trainer has seen him he has a word and stars, and the more he has seen the
 * narrower the stars' spread. The same game gives the same card (named forks, no new draw).
 */
@Tag("slow")
class OppositionKnowledgeTests extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;
    private static Club them;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c != mine && c.getPlayers().size() >= 11) {
                them = c;
                break;
            }
        }
        assertNotNull(them);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Card card() {
        TeamSheet sheet = new TeamSheet(them.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        for (int i = 0; i < 11; i++) {
            sheet.setPlayerId(i, them.getPlayers().get(i).getId());
        }
        Match next = new Match();
        next.setHomeClubId(mine.getId());
        next.setAwayClubId(them.getId());
        next.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 30));
        return OppositionData.of(ClubJudges.of(g, mine, root), next, them, sheet, id -> {
            Club c = g.getClubById(id);
            return c != null ? c.getName() : null;
        }, p -> 0);
    }

    private static Man manOf(Card card, Player p) {
        for (Man m : card.eleven()) {
            if (m.player() == p) {
                return m;
            }
        }
        throw new AssertionError(p + " not in the eleven");
    }

    @Test
    void theSpreadFollowsWhatOurMenHaveSeen() {
        Player p = them.getPlayers().get(5);
        Man unseen = manOf(card(), p);
        assertFalse(unseen.view().seen(), "nobody of ours has seen him yet");
        assertEquals("perceive_no_opinion", unseen.wordKey());
        assertFalse(unseen.stars().seen());

        Observers.Observer eye = null;
        for (Observers.Observer o : Observers.of(g, mine, root)) {
            if (eye == null || Observers.TRAINER.equals(o.role())) {
                eye = o;
            }
        }
        assertNotNull(eye, "the club has someone to watch");
        Perception.watch(g, eye.key(), p, Perception.MATCH_MINUTES);
        Man once = manOf(card(), p);
        assertTrue(once.view().seen(), "seen once: a view");
        assertTrue(once.wordKey().startsWith("perceive_band_"), once.wordKey());
        assertTrue(once.stars().seen());
        Man again = manOf(card(), p);
        assertEquals(once.view().toString(), again.view().toString(), "the same view every time: no new draw");
        assertEquals(once.stars(), again.stars());

        Perception.watch(g, eye.key(), p, 15 * Perception.MATCH_MINUTES);
        Man often = manOf(card(), p);
        assertTrue(often.view().width() < once.view().width(),
                "more seen, a narrower range: " + once.view() + " then " + often.view());
        assertTrue(often.stars().hi() - often.stars().lo() <= once.stars().hi() - once.stars().lo(),
                "and the stars no vaguer");

        // the other men of their eleven are still unseen
        Man other = manOf(card(), them.getPlayers().get(6));
        assertEquals("perceive_no_opinion", other.wordKey());
    }
}
