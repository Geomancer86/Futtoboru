package com.rndmodgames.futtoboru.engine.morale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/** AIP-04: an AI secretary warns the man in poor form or with a fresh offence, through the player's warning. */
@Tag("slow")
class AiWarnWordsTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 10, 1, 4, 0);
    private SaveGame game;
    private Club ai;

    @BeforeEach
    void newGame() {
        game = fresh();
        ai = aiClub(game);
    }

    private SaveGame fresh() {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        g.getPromises().clear();
        g.getDisciplineCases().clear();
        Club c = aiClub(g);
        for (Player p : c.getPlayers()) {
            p.setSpirits(null);
            p.setLastWordOn(null);
        }
        c.getPlayedMatches().clear();
        return g;
    }

    private static Club aiClub(SaveGame g) {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c != g.getCurrentClub() && c.getPlayers() != null && c.getPlayers().size() >= 12) {
                return c;
            }
        }
        throw new AssertionError("no AI club");
    }

    /** Three played matches of the AI club with slot 0 rated {@code first} and every other man 7.0. */
    private static void threeMatches(Club club, double first) {
        for (int k = 1; k <= 3; k++) {
            Match m = new Match();
            m.setHomeClubId(club.getId());
            m.setAwayClubId(-1L);
            m.setMatchDateTime(MONDAY.minusDays(7L * k));
            m.setIsPlayed(true);
            m.setHomeGoals(0);
            m.setAwayGoals(1);
            TeamSheet sheet = new TeamSheet();
            StringBuilder r = new StringBuilder();
            for (int i = 0; i < 22; i++) {
                if (i < 11) {
                    sheet.setPlayerId(i, club.getPlayers().get(i).getId());
                }
                int tenths = i >= 11 ? 0 : i == 0 ? (int) Math.round(first * 10) : 70;
                r.append(i == 0 ? "" : ",").append(tenths);
            }
            m.setHomeSheet(sheet);
            m.setHomeOutIds(new ArrayList<>());
            m.setRatings(r.append(";1").toString());
            club.getPlayedMatches().add(m);
        }
    }

    private static void offence(SaveGame g, Club club, Player man, String kind, LocalDateTime day) {
        DisciplineCase c = new DisciplineCase();
        c.setId((long) g.getDisciplineCases().size() + 1);
        c.setClubId(club.getId());
        c.setPlayerId(man.getId());
        c.setKind(kind);
        c.setOffenceDate(day);
        g.getDisciplineCases().add(c);
    }

    @Test
    void theManInPoorFormIsWarnedAndTheManInFormIsNot() {
        threeMatches(ai, 4.0);
        Player poor = ai.getPlayers().get(0);
        Player good = ai.getPlayers().get(1);
        assertEquals(poor, Words.aiWarnTarget(game, ai, MONDAY));
        Words.aiWeekly(game, MONDAY);
        assertEquals(MONDAY, poor.getLastWordOn());
        assertEquals(50.0 + Words.WARN_SHIFT, Spirits.of(poor), 0.0001);
        assertNull(good.getLastWordOn());
        assertEquals(50.0, Spirits.of(good), 0.0001);
    }

    @Test
    void nobodyIsWarnedWhenTheWholeSideIsInForm() {
        threeMatches(ai, 6.5);
        assertNull(Words.aiWarnTarget(game, ai, MONDAY));
    }

    @Test
    void aManAlreadyLowIsNotWarnedForForm() {
        threeMatches(ai, 4.0);
        ai.getPlayers().get(0).setSpirits(30.0);
        assertNull(Words.aiWarnTarget(game, ai, MONDAY));
    }

    @Test
    void aFreshOffenceComesBeforePoorFormAndAnOldOneIsForgotten() {
        threeMatches(ai, 4.0);
        Player drinker = ai.getPlayers().get(5);
        Player idler = ai.getPlayers().get(6);
        offence(game, ai, idler, "late-train", MONDAY.minusDays(30));
        assertEquals(ai.getPlayers().get(0), Words.aiWarnTarget(game, ai, MONDAY));
        offence(game, ai, drinker, "drink", MONDAY.minusDays(3));
        assertEquals(drinker, Words.aiWarnTarget(game, ai, MONDAY));
        Words.aiWeekly(game, MONDAY);
        assertEquals(50.0 + Words.WARN_SHIFT, Spirits.of(drinker), 0.0001);
        assertNull(idler.getLastWordOn());
    }

    @Test
    void theAiWarningHasTheSameEffectAsThePlayersWarning() {
        threeMatches(ai, 4.0);
        Player poor = ai.getPlayers().get(0);
        Player ours = game.getCurrentClub().getPlayers().get(0);
        ours.setSpirits(null);
        ours.setLastWordOn(null);
        assertNull(Words.speak(game, game.getCurrentClub(), ours, Words.WARN, Words.DEFAULT_MATCHES, MONDAY));
        Words.aiWeekly(game, MONDAY);
        assertEquals(Spirits.of(ours), Spirits.of(poor), 0.0001);
        assertEquals(ours.getLastWordOn(), poor.getLastWordOn());
        assertEquals("word_too_soon", Words.whyNot(game, ai, poor, MONDAY.plusDays(3)));
    }

    @Test
    void theSameSeedGivesTheSameWarnings() {
        threeMatches(ai, 4.0);
        offence(game, ai, ai.getPlayers().get(4), "absence", MONDAY.minusDays(2));
        int a = Words.aiWeekly(game, MONDAY);
        SaveGame again = fresh();
        Club ai2 = aiClub(again);
        threeMatches(ai2, 4.0);
        offence(again, ai2, ai2.getPlayers().get(4), "absence", MONDAY.minusDays(2));
        int b = Words.aiWeekly(again, MONDAY);
        assertEquals(a, b);
        for (int i = 0; i < ai.getPlayers().size(); i++) {
            assertEquals(Spirits.of(ai.getPlayers().get(i)), Spirits.of(ai2.getPlayers().get(i)), 0.0001);
            assertEquals(ai.getPlayers().get(i).getLastWordOn(), ai2.getPlayers().get(i).getLastWordOn());
        }
        assertNotNull(ai2.getPlayers().get(4).getLastWordOn());
        NewGameFixture.bind(application, game);
    }
}
