package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-OFFERTEXT, headless: on the offer-terms form every wrapped label has a real width and reads in a few lines,
 * not one or two letters per line (playtest 3 Dec, bug 4), at 1280x720 and 2560x1440.
 */
@Tag("slow")
class OfferTermsTextLayoutTest extends ScreenHarness {

    private static final float MIN_WIDTH = 150f;
    private static final int MAX_LINES = 6;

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
    }

    @Test
    void everyWrappedLabelOnTheTermsFormReadsHorizontally() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        assertTrue(Shortlists.add(save, mine, men.get(0).getPlayer(), today));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = new ShortlistScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_offer")));
                settle(stage);
                // SIGN-UX-01: Offer opens the Signing view at its Target; Begin opens his terms (kept in the save after)
                com.badlogic.gdx.scenes.scene2d.ui.Button begin = screen.findActor(SigningView.BEGIN);
                if (begin != null) {
                    press(begin);
                    settle(stage);
                }
                press(buttonLabelled(screen, LanguageModLoader.getValue("signing_kind_professional")));
                settle(stage);
                String where = where("offer terms", size);
                assertNotNull(screen.findActor("terms-expects"), where + ": the form is open");
                int wrapped = 0;
                for (VisLabel l : collect(screen, VisLabel.class)) {
                    if (!l.getWrap() || l.getText().length() < 20) {
                        continue;
                    }
                    wrapped++;
                    String what = where + ": '" + l.getText() + "' (" + l.getName() + ")";
                    assertTrue(l.getWidth() >= MIN_WIDTH, what + " is only " + l.getWidth() + " wide");
                    float lineHeight = l.getStyle().font.getLineHeight() * l.getFontScaleY();
                    assertTrue(l.getHeight() <= lineHeight * MAX_LINES + 1,
                            what + " runs to " + l.getHeight() + " high, " + lineHeight + " a line");
                }
                assertTrue(wrapped >= 3, where + ": the form has its wrapped lines, found " + wrapped);
            } finally {
                stage.dispose();
            }
        }
    }
}
