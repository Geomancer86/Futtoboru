package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REC-READ, headless: Candidates, Shortlist and the terms form at 1280x720 and 2560x1440. Every man's line says why
 * he is listed and the next step, the Shortlist states the order of the steps, the form shows the band he expects,
 * the committee vote risk with stars and a help line per term, and no greyed control lacks its why.
 */
@Tag("slow")
class RecReadLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
        // no friendly ahead: "Offer a trial" is greyed and must say why
        mine.getScheduledMatches().removeIf(m -> m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH);
    }

    private Player firstMan() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        return men.get(0).getPlayer();
    }

    private static boolean hasTooltip(Actor a) {
        for (var l : a.getListeners()) {
            if (l.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static void assertEveryGreyedButtonSaysWhy(Group root, String where) {
        for (Button b : collect(root, Button.class)) {
            if (b.isDisabled()) {
                String label = b instanceof TextButton t ? t.getText().toString() : b.toString();
                assertTrue(hasTooltip(b), where + ": greyed '" + label + "' has no why");
            }
        }
    }

    private static int stepLines(Group root) {
        int n = 0;
        for (VisLabel l : collect(root, VisLabel.class)) {
            n += "rec-read-step".equals(l.getName()) ? 1 : 0;
        }
        return n;
    }

    private static void assertNoRawKey(Group root, String where) {
        assertFalse(text(root).contains("rec_read_"), where + ": no raw key");
    }

    @Test
    void candidatesSayWhyAndNextAndGreyedButtonsSayWhy() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("candidates", size);
                assertFits(stage, screen, where);
                assertTrue(stepLines(screen) > 0, where + ": every man has his why and next step");
                String next = LanguageModLoader.getValue("rec_read_next_add");
                assertTrue(text(screen).contains(next), where + ": the next step for an unlisted man is Add");
                TextButton trial = buttonLabelled(screen, LanguageModLoader.getValue("trial_button"));
                assertNotNull(trial);
                assertTrue(trial.isDisabled(), where + ": no friendly, no trial");
                assertEveryGreyedButtonSaysWhy(screen, where);
                assertNoRawKey(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theShortlistStatesTheOrderAndEachMansNextStep() {
        assertTrue(Shortlists.add(save, mine, firstMan(), today));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = new ShortlistScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("shortlist", size);
                assertFits(stage, screen, where);
                assertNotNull(screen.findActor("rec-read-steps"), where + ": the order of the steps");
                assertTrue(stepLines(screen) == 1, where + ": the listed man has his line");
                assertTrue(text(screen).contains(LanguageModLoader.getValue("rec_read_next_watch")),
                        where + ": a man just listed is to be watched next");
                assertEveryGreyedButtonSaysWhy(screen, where);
                assertNoRawKey(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theTermsFormShowsTheBandTheVoteRiskAndHelpPerTerm() {
        assertTrue(Shortlists.add(save, mine, firstMan(), today));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = new ShortlistScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_offer")));
                settle(stage);
                TextButton begin = screen.findActor(SigningView.BEGIN); // SIGN-UX-01: the view opens at its Target step
                if (begin != null && !begin.isDisabled()) {
                    press(begin);
                    settle(stage);
                }
                TextButton pro = buttonLabelled(screen, LanguageModLoader.getValue("signing_kind_professional"));
                assertNotNull(pro, "the form opens with its kinds");
                press(pro);
                settle(stage);
                String where = where("terms form", size);
                assertFits(stage, screen, where);
                assertNotNull(screen.findActor("terms-expects"), where + ": the band he expects");
                assertNotNull(screen.findActor("terms-vote-risk"), where + ": the vote risk");
                String shown = text(screen);
                for (String key : new String[] { "rec_read_help_kind", "rec_read_help_wage", "rec_read_help_summer",
                        "rec_read_help_job", "rec_read_help_signing_on" }) {
                    assertTrue(shown.contains(LanguageModLoader.getValue(key)), where + ": help " + key);
                }
                Group risk = screen.findActor("terms-vote-risk");
                assertFalse(collect(risk, StarRating.class).isEmpty(), where + ": the vote risk has its stars");
                assertEveryGreyedButtonSaysWhy(screen, where);
                assertEveryButtonListens(screen, where);
                assertNoRawKey(screen, where);
                // an amateur offer: the expenses help line
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_kind_amateur")));
                settle(stage);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("rec_read_help_expenses")),
                        where + ": help on expenses");
                assertFits(stage, screen, where + " amateur");
            } finally {
                stage.dispose();
            }
        }
    }
}
