package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WHYNOT (2026-12-03 playtest): the player detail page of a man who is not ours says in one plain line whether we may
 * sign him and, when we cannot, why (read-only). Built headless on the autumn save at 1280x720 and 2560x1440; the
 * Shortlist is built at both sizes too. Each screen must still fit and raise no error.
 */
@Tag("slow")
class OfferWhyNotLayoutTest extends SaveScreenHarness {

    /** the two window sizes the item asks for */
    private static final int[][] WHY_SIZES = { { 1280, 720 }, { 2560, 1440 } };

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** a registered man of another club (not the player's own) */
    private Player stranger() {
        Club mine = game.getCurrentClub();
        for (Club c : game.getAllClubs()) {
            if (c != null && c != mine && c.getPlayers() != null) {
                for (Player p : c.getPlayers()) {
                    if (p != null && p.getId() != null && p.getPerson() != null) {
                        return p;
                    }
                }
            }
        }
        throw new IllegalStateException("no other club's man in the save");
    }

    @Test
    void aStrangersPageSaysWhyWeCannotSignHimAndFitsAtBothSizes() {
        Player man = stranger();
        Club mine = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        String why = Signings.whyNot(game, mine, man, day);
        assertNotNull(why, "another club's man cannot be signed from the offer form");
        for (int[] size : WHY_SIZES) {
            application.getSession().navigation().reset(); // a fresh menu starts at HOME, not the last man's page
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedPlayer(man);
            open(GameScreenId.PLAYER_DETAIL);
            assertTrue(text(stage().getRoot()).contains(t(why)),
                    "the reason we cannot sign him, at " + size[0] + "x" + size[1]);
            assertSound("stranger page at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void theShortlistBuildsAndFitsAtBothSizes() {
        for (int[] size : WHY_SIZES) {
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.SHORTLIST);
            assertSound("shortlist at " + size[0] + "x" + size[1]);
        }
    }
}
