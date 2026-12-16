package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RatingBasis;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RAT-E8 (D46/D62): the "why" line of a man's rating: built from evidence (zeros omitted, period wording), by hand, or
 * from the c = 0 prior; another club's man shows only the public facts; and the player page holds it at every size.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class RatingBasisLineTests extends ScreenHarness {

    private static RatingBasis evidence(Integer apps, Integer goals, Integer cup, Integer caps, boolean captain, double c) {
        return new RatingBasis(RatingBasis.Kind.EVIDENCE, 0.6, c, apps, goals, cup, caps, captain);
    }

    @Test
    void evidenceLineListsTheFactsInWordsAndOmitsZeros() {
        RatingBasisLine.Line line = RatingBasisLine.of(evidence(14, 2, 0, 1, false, 1.0), true);
        assertEquals(LanguageModLoader.format("rat_basis_from", "14 League games, 2 goals, 1 cap"), line.text());
        assertTrue(line.text().contains("14 League games, 2 goals, 1 cap"), line.text());
        assertFalse(line.text().contains("Cup"), "a zero is omitted: " + line.text());
        String full = RatingBasisLine.of(evidence(1, 1, 3, 9, true, 1.0), true).text();
        assertTrue(full.contains("1 League game, 1 goal, 3 Cup ties, 9 caps, captain"), full);
        String nulls = RatingBasisLine.of(evidence(null, null, 5, null, false, 1.0), true).text();
        assertTrue(nulls.contains("5 Cup ties") && !nulls.contains("League") && !nulls.contains("goal"), nulls);
    }

    @Test
    void confidenceStarsAreWiderWhenConfidenceIsLow() {
        var sure = RatingBasisLine.of(evidence(20, 5, 2, 3, false, 1.0), true).stars();
        var thin = RatingBasisLine.of(evidence(2, 0, 0, 0, false, 0.1), true).stars();
        assertTrue(sure.exact(), "sure: exact stars");
        assertFalse(thin.exact());
        assertTrue(thin.hi() - thin.lo() > sure.hi() - sure.lo());
    }

    @Test
    void handAndPriorLines() {
        RatingBasisLine.Line hand = RatingBasisLine.of(RatingBasis.hand(), true);
        assertEquals("Rated by hand from the sources", hand.text());
        assertNull(hand.stars());
        RatingBasisLine.Line prior = RatingBasisLine.of(RatingBasis.prior(0.35), true);
        assertEquals("No record found: judged as a reserve of his club", prior.text());
        var widest = prior.stars();
        var thin = RatingBasisLine.of(new RatingBasis(RatingBasis.Kind.EVIDENCE, 0.35, 0.1, 2, 0, 0, 0, false), true)
                .stars();
        assertTrue(widest.hi() - widest.lo() >= thin.hi() - thin.lo(), "c = 0 is the widest range");
        assertFalse(widest.exact());
        // an evidence row with no counted fact says the same as no record
        assertEquals(prior.text(), RatingBasisLine.of(evidence(0, 0, 0, 0, false, 0.5), true).text());
        assertNull(RatingBasisLine.of(null, true), "no basis, no line");
    }

    @Test
    void anotherClubsManShowsOnlyThePublicFacts() {
        RatingBasisLine.Line ev = RatingBasisLine.of(evidence(14, 2, 0, 1, true, 1.0), false);
        assertTrue(ev.text().contains("14 League games, 2 goals, 1 cap, captain"));
        assertNull(ev.stars(), "the stars would give the rating away");
        assertNull(RatingBasisLine.of(RatingBasis.hand(), false), "how we rated him is our business");
        RatingBasisLine.Line prior = RatingBasisLine.of(RatingBasis.prior(0.35), false);
        assertNull(prior.stars());
    }

    // ---------------------------------------------------------------------------------------- the player page

    @Test
    void thePlayerPageShowsTheThreeLinesAtEverySize() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Player man = mine.getPlayers().get(0);
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        Player stranger = other.getPlayers().get(0);
        RatingBasis[] cases = { evidence(14, 2, 0, 1, true, 0.9), RatingBasis.hand(), RatingBasis.prior(0.35) };
        String[] expect = { "14 League games, 2 goals, 1 cap, captain", "Rated by hand from the sources",
                "No record found: judged as a reserve of his club" };
        for (int i = 0; i < cases.length; i++) {
            man.setRatingBasis(cases[i]);
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    String where = where("player page rating basis " + i, size);
                    assertFits(stage, screen, where);
                    String text = text(screen);
                    assertTrue(text.contains(expect[i]), where + ": " + text);
                    assertTrue(text.contains(LanguageModLoader.getValue("player_rating_basis")), where);
                    assertFalse(text.contains("rat_basis") || text.contains("rat_ev_") || text.contains("player_rating_basis"),
                            where + ": no raw key");
                    assertLabelsSound(screen, where);
                } finally {
                    stage.dispose();
                }
            }
        }
        // another club's man: the public facts only, no stars, no hand line
        stranger.setRatingBasis(RatingBasis.hand());
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(stranger);
                place(stage, size, screen);
                assertFalse(text(screen).contains("Rated by hand"), "not ours: " + text(screen));
                assertFits(stage, screen, where("stranger page", size));
            } finally {
                stage.dispose();
            }
        }
        stranger.setRatingBasis(evidence(14, 2, 0, 1, false, 0.9));
        Stage stage = stage();
        try {
            PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
            screen.updateDynamicComponents(stranger);
            place(stage, SIZES[0], screen);
            assertTrue(text(screen).contains("14 League games, 2 goals, 1 cap"), text(screen));
        } finally {
            stage.dispose();
        }
    }

    /** no label is a vertical strip (a wrapped label with no width), no wrapped label without a width */
    private static void assertLabelsSound(com.badlogic.gdx.scenes.scene2d.Group screen, String where) {
        for (Label l : collect(screen, Label.class)) {
            if (!l.isVisible() || l.getText().length() == 0) {
                continue;
            }
            if (l.getWrap()) {
                assertTrue(l.getWidth() > 0, where + ": a wrapped label with no width: " + l.getText());
            }
            float line = l.getStyle().font.getLineHeight() * l.getFontScaleY();
            assertTrue(l.getHeight() <= line * 8 || l.getText().length() > 80,
                    where + ": a label stacked vertically: '" + l.getText() + "' " + l.getWidth() + "x" + l.getHeight());
        }
        assertNotNull(screen);
    }
}
