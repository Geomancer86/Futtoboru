package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-01c, headless at 1280x720 and 960x540: an AI club's bid for one of our men shows its why line and the three
 * answers (accept, ask more, will not sell) inside the window, every button live.
 */
@Tag("slow")
class AiOfferLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDateTime OCT_1965 = LocalDateTime.of(1965, 10, 4, 12, 0);

    @Test
    void aBidShowsItsWhyAndTheThreeAnswers() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        Player own = null;
        for (Player p : mine.getPlayers()) {
            if (own == null && p != null && p.getId() != null && mine.getContractForPlayer(p.getId()) != null) {
                own = p;
            }
        }
        assertNotNull(own);
        Club rival = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        Approach a = new Approach(rival.getId(), mine.getId(), own.getId(), 40 * 12, OCT_1965, OCT_1965.plusDays(10));
        a.setId(save.getIdAllocator().nextId());
        a.setFeePence(30000 * 240);
        a.setOffer(true);
        a.setWhy(rival.getName() + " offer £30,000 for Collins: they want a better inside right than any they have.");
        save.getApproaches().add(a);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                VisTable row = SigningForm.approachActions(save, a, OCT_1965, () -> { });
                place(stage, size, row);
                String where = where("AI bid 1965", size);
                Label why = row.findActor(SigningForm.OFFER_WHY);
                assertNotNull(why, where + ": the why line");
                float[] b = bounds(why);
                assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window");
                String all = text(row);
                assertTrue(all.contains(LanguageModLoader.getValue("fee_accept")), where);
                assertTrue(all.contains(LanguageModLoader.getValue("gp01c_will_not_sell_button")), where);
                assertFits(stage, row, where);
                assertEveryButtonListens(row, where);
            } finally {
                stage.dispose();
            }
        }
        save.getApproaches().remove(a);
    }
}
