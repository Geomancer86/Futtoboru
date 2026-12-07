package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/** RG-10b, headless: a candidate with a live public claim shows the talk hint in the detail pane and the screen fits. */
@Tag("slow")
class RG10bTalkLayoutTest extends ScreenHarness {

    private static final float[][] TWO = { { 1280, 720, 1 }, { 960, 540, 1 } };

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
    void aHintedCandidateShowsTheTalkAndFits() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        for (Candidate c : men) {
            HypeClaim h = new HypeClaim();
            h.setSubject(c.getPlayer().getId());
            h.setKind(HypeClaim.NEXT);
            h.setComparedTo("A:star-1860");
            h.setComparedLabel("Nick Star");
            h.setBy("paper:england");
            h.setByKind(HypeClaim.BY_PRESS);
            h.setSize(0.9);
            h.setLo(0.8);
            h.setHi(1.0);
            h.setConfidence(0.8);
            save.getHypeClaims().add(h);
        }
        assertTrue(LanguageModLoader.format("rg10b_talk_line", "Nick Star").startsWith("Talked of as the next Nick Star"));
        for (float[] size : TWO) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                Table rows = screen.findActor("cand-rows");
                List<Label> names = new ArrayList<>();
                for (Label l : collect(rows, Label.class)) {
                    if ("cand-row".equals(l.getName())) {
                        names.add(l);
                    }
                }
                assertTrue(!names.isEmpty());
                for (var l : names.get(names.size() - 1).getListeners()) {
                    if (l instanceof ClickListener) {
                        ((ClickListener) l).clicked(null, 0, 0);
                    }
                }
                settle(stage);
                Group panel = screen.findActor("cand-panel");
                assertTrue(text(panel).contains("Talked of as the next Nick Star"), where("hint shown", size));
                assertFits(stage, screen, where("candidates with talk hint", size));
            } finally {
                stage.dispose();
            }
        }
    }
}
