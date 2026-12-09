package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-08, headless at 1280x720 and 960x540: the terms form names the signing-on limit under the signing-on row from
 * 1901 (£10) and says there is none from 1961, inside the window; the "more" button stops at the limit; a refused send
 * names the rule. In 1888 there is no such line.
 */
@Tag("slow")
class SigningOnLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDateTime OCT_1905 = LocalDateTime.of(1905, 10, 7, 12, 0);
    private static final LocalDateTime OCT_1965 = LocalDateTime.of(1965, 10, 7, 12, 0);

    private SaveGame save;
    private Club mine;
    private Player man;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, save.getGameDate(), Futtoboru.randomOf(application));
        }
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        man = men.get(0).getPlayer();
    }

    private VisTable form(Offer draft, String result, LocalDateTime day) {
        return SigningForm.form(save, mine, man, draft, result, day, Futtoboru.randomOf(application), r -> { },
                () -> { }, () -> { });
    }

    private Offer pro(LocalDateTime day) {
        Offer o = Signings.draft(save, mine, man, day);
        Signings.setKind(o, true);
        return o;
    }

    private static void inWindow(Stage stage, Label l, String where) {
        float[] b = bounds(l);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    @Test
    void theLimitLineFitsFrom1901AndTheStepStopsAtIt() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                VisTable f = form(pro(OCT_1905), Signings.SIGNING_ON_OVER_CAP, OCT_1905);
                place(stage, size, f);
                String where = where("signing-on 1905", size);
                Label cap = f.findActor(SigningForm.SIGNING_ON_CAP);
                assertNotNull(cap, where + ": the limit line");
                assertTrue(cap.getText().toString().contains("£10"), where + ": " + cap.getText());
                inWindow(stage, cap, where);
                assertTrue(text(f).contains(LanguageModLoader.getValue("signing_result_signing_on_over_cap")), where);
                assertFits(stage, f, where);
                assertEveryButtonListens(f, where);
            } finally {
                stage.dispose();
            }
        }
        // the flow: "more" on signing, pressed past the limit, stops at £10
        Offer draft = pro(OCT_1905);
        VisTable f = form(draft, null, OCT_1905);
        for (int i = 0; i < 40; i++) {
            press(buttonLabelled(f, LanguageModLoader.getValue("signing_more")));
        }
        assertEquals(10 * 240, draft.getSigningOnPence());
    }

    @Test
    void noLimitFrom1961AndNoLineIn1888() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                VisTable f = form(pro(OCT_1965), null, OCT_1965);
                place(stage, size, f);
                String where = where("signing-on 1965", size);
                Label cap = f.findActor(SigningForm.SIGNING_ON_CAP);
                assertNotNull(cap, where);
                assertEquals(LanguageModLoader.getValue("trf08_no_cap_line"), cap.getText().toString());
                inWindow(stage, cap, where);
                assertFits(stage, f, where);
            } finally {
                stage.dispose();
            }
        }
        assertNull(form(pro(save.getGameDate()), null, save.getGameDate()).findActor(SigningForm.SIGNING_ON_CAP),
                "no signing-on limit in 1888");
    }
}
