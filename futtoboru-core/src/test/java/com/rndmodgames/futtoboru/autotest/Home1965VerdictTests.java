package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.SeasonVerdict;
import com.rndmodgames.futtoboru.data.SeasonVerdict.Aim;
import com.rndmodgames.futtoboru.data.SeasonVerdict.Man;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.season.SeasonVerdicts;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.main.HomeScreenTable;
import com.rndmodgames.futtoboru.tables.main.SeasonVerdictCard;

/**
 * WK-04: Home's season-end verdict card of a real England 1965-66 career (the manager rung): it shows the four sections
 * in the game's words (no raw key), goes away when another season has been played into, and the full Home fits at
 * 960x540 and 1280x720.
 */
@Tag("slow")
class Home1965VerdictTests extends ScreenHarness {

    private static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private ClubCommittee judged() {
        Club club = run.game.getCurrentClub();
        ClubCommittee c = CommitteeManager.seated(run.game, club);
        int year = 1965;
        c.setSeasonYear(year);
        c.setStartBalance(new BigDecimal("1000"));
        c.setSecretaryId(1L);
        SeasonVerdict v = SeasonVerdicts.build(club, c, year,
                List.of(new Aim(SeasonVerdicts.AIM_LEAGUE, 4, 8, "League: finished 3 of 22, within the top 5. Expectation met."),
                        new Aim(SeasonVerdicts.AIM_BALANCE, 2, -5, "Balance: the accounts fell short of what the board asked.")),
                LocalDateTime.of(year, 8, 1, 0, 0), LocalDateTime.of(year + 1, 5, 6, 0, 0), new BigDecimal("900"), 50, 53,
                false);
        v.getMen().clear();
        v.getMen().add(new Man(SeasonVerdicts.AWARD_PLAYER, "A. Player", "wk04_why_player", List.of("Good (4 stars)", "38")));
        v.getMen().add(new Man(SeasonVerdicts.AWARD_YOUNG, "B. Young", "wk04_why_young", List.of("19", "Fair (3 stars)", "20")));
        v.getMen().add(new Man(SeasonVerdicts.AWARD_SIGNING, "C. Signing", "wk04_why_signing", List.of("Good (4 stars)", "30")));
        c.setVerdict(v);
        return c;
    }

    @Test
    void theHomeCardShowsTheVerdictAndFitsBothWindows() {
        Club club = run.game.getCurrentClub();
        ClubCommittee c = judged();
        assertNotNull(SeasonVerdictCard.shown(club, c));
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                HomeScreenTable home = new HomeScreenTable(run.app);
                home.updateDynamicComponents();
                place(stage, size, home);
                String where = where("home verdict", size);
                SeasonVerdictCard card = home.findActor(SeasonVerdictCard.NAME);
                assertNotNull(card, where + ": the verdict card");
                String text = text(card);
                assertFalse(text.contains("wk04_"), where + ": a raw key\n" + text);
                assertTrue(text.contains("A. Player") && text.contains("B. Young") && text.contains("C. Signing"), text);
                assertTrue(text.contains("Well done (4 stars)") && text.contains("Short of the mark (2 stars)"), text);
                assertTrue(text.contains("up from"), text);
                assertFits(stage, home, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theCardGoesOnceTheNextSeasonIsUnderway() {
        Club club = run.game.getCurrentClub();
        ClubCommittee c = judged();
        c.setSeasonYear(1966);
        club.setMatchesPlayed(3);
        assertNull(SeasonVerdictCard.shown(club, c));
        club.setMatchesPlayed(0);
        assertNotNull(SeasonVerdictCard.shown(club, c), "before the new season's first match it still shows");
    }

    private static String text(com.badlogic.gdx.scenes.scene2d.Actor root) {
        StringBuilder sb = new StringBuilder();
        collect(root, sb);
        return sb.toString();
    }

    private static void collect(com.badlogic.gdx.scenes.scene2d.Actor a, StringBuilder sb) {
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label l) {
            sb.append(l.getText()).append('\n');
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group g) {
            for (com.badlogic.gdx.scenes.scene2d.Actor child : g.getChildren()) {
                collect(child, sb);
            }
        }
    }
}
