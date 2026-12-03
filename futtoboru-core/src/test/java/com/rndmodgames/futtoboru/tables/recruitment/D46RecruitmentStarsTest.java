package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.club.CommitteeScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * D46-B3: the recruitment judgements and the supporters in words and stars. Mapping rules (a star and its word never
 * disagree, the spread is the observer's) and a headless walk of Candidates, Compare, the trial mark and the
 * Committee screen at 1280x720 and 2560x1440 with the three "Show figures" modes.
 */
@Tag("slow")
class D46RecruitmentStarsTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;
    private GameOptions.FiguresMode mode;

    @BeforeEach
    void world() {
        mode = GameOptions.figuresMode();
        GameOptions.setFiguresMode(GameOptions.FiguresMode.WORDS_STARS);
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
    }

    @AfterEach
    void restore() {
        GameOptions.setFiguresMode(mode);
    }

    // ------------------------------------------------------------------------------------------- mapping

    private static Map<Attr, Range> ranges(float lo, float hi, float centre) {
        Map<Attr, Range> m = new HashMap<>();
        for (Attr a : Perception.ATTRIBUTES) {
            m.put(a, Perception.seen(lo, hi, centre));
        }
        return m;
    }

    @Test
    void aLevelAndItsStarsAgreeAtTheMiddleOfEveryBand() {
        float[] middles = { 6f, 9f, 11f, 13f, 16f };
        for (int i = 0; i < middles.length; i++) {
            Map<Attr, Range> r = ranges(middles[i], middles[i], middles[i]);
            int level = CandidateOpinions.level(CandidateOpinions.ability(r, false));
            PerceptionStars.Rating stars = PerceptionStars.onScale(CandidateOpinions.abilityRange(r, false),
                    CandidateOpinions.LEVEL_CUTS);
            assertEquals(i + 1, level);
            assertTrue(stars.exact(), "a certain view is exact");
            assertEquals(level * 2, stars.lo(), "level " + level + " is " + level + " stars");
        }
    }

    @Test
    void aWiderViewShowsDoubtAndAnUnseenManNoStars() {
        Map<Attr, Range> doubtful = ranges(8f, 16f, 12f);
        PerceptionStars.Rating wide = PerceptionStars.onScale(CandidateOpinions.abilityRange(doubtful, false),
                CandidateOpinions.LEVEL_CUTS);
        assertFalse(wide.exact(), "a wide range is not exact");
        assertTrue(wide.hi() > wide.lo());
        Map<Attr, Range> none = ranges(0, 0, 0);
        none.replaceAll((a, r) -> Perception.UNSEEN);
        assertFalse(PerceptionStars.onScale(CandidateOpinions.abilityRange(none, false), CandidateOpinions.LEVEL_CUTS)
                .seen());
    }

    @Test
    void aTrialMarkAndItsStarsAgreeWithItsWord() {
        assertEquals("trial_mark_1", Trials.wordsKey(30));
        for (int tenths : new int[] { 40, 50, 60, 70, 90 }) {
            int band = Integer.parseInt(Trials.wordsKey(tenths).substring("trial_mark_".length()));
            PerceptionStars.Rating r = Trials.markStars(tenths);
            assertTrue(r.exact());
            assertTrue(Math.abs(r.lo() - band * 2) <= 1, tenths + " tenths: band " + band + " is " + r.lo() + " halves");
        }
    }

    @Test
    void theSupportersMoodIsOneCertainStarValue() {
        for (int mood : new int[] { 5, 30, 50, 70, 95 }) {
            PerceptionStars.Rating r = Supporters.stars(mood);
            assertTrue(r.exact());
            int band = Supporters.band(mood) + 1;
            assertTrue(Math.abs(r.lo() - band * 2) <= 1, mood + ": band " + band + " is " + r.lo() + " halves");
        }
        assertTrue(Supporters.stars(95).lo() > Supporters.stars(5).lo());
    }

    @Test
    void lettersTellStarsInWordsOnlyWhenTheyShow() {
        PerceptionStars.Rating exact = PerceptionStars.exact(13f);
        GameOptions.setFiguresMode(GameOptions.FiguresMode.WORDS);
        assertEquals("good", PerceptionStars.withText("good", exact));
        GameOptions.setFiguresMode(GameOptions.FiguresMode.WORDS_STARS);
        assertEquals("good (3 stars)", PerceptionStars.withText("good", exact).replace("3.0", "3"));
        assertTrue(PerceptionStars.text(PerceptionStars.NONE).isEmpty());
        assertTrue(PerceptionStars.text(new PerceptionStars.Rating(true, 4, 8)).contains("2"));
    }

    // ------------------------------------------------------------------------------------------- screens

    private CandidatesScreenTable candidates() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return screen;
    }

    private static int stars(com.badlogic.gdx.scenes.scene2d.Group root) {
        return collect(root, StarRating.class).size();
    }

    @Test
    void candidatesShowStarsBesideTheTrainersLevelAndFitInEveryMode() {
        int withStars = -1;
        for (GameOptions.FiguresMode m : GameOptions.FiguresMode.values()) {
            GameOptions.setFiguresMode(m);
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    CandidatesScreenTable screen = candidates();
                    place(stage, size, screen);
                    assertFits(stage, screen, where("candidates " + m, size));
                    if (m == GameOptions.FiguresMode.WORDS_STARS && size == SIZES[0]) {
                        withStars = visibleStars(screen);
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
        assertTrue(withStars > 0, "stars show in words + stars mode");
    }

    /** stars that take room (words-only mode makes them zero wide) */
    private static int visibleStars(com.badlogic.gdx.scenes.scene2d.Group root) {
        int n = 0;
        for (StarRating s : collect(root, StarRating.class)) {
            if (s.getPrefWidth() > 0) {
                n++;
            }
        }
        return n;
    }

    @Test
    void wordsOnlyModeDrawsNoStarsOnCandidates() {
        GameOptions.setFiguresMode(GameOptions.FiguresMode.WORDS);
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            assertEquals(0, visibleStars(screen));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void compareCardShowsStarsForBothMenAndFits() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            int before = stars(screen);
            press(buttonLabelled(screen, LanguageModLoader.getValue("compare_button")));
            settle(stage);
            assertTrue(stars(screen) >= before + 2, "the card adds stars for ours and his");
            assertFits(stage, screen, "compare with stars");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aPlayedTrialShowsItsMarkInWordsAndStars() {
        List<com.rndmodgames.futtoboru.data.recruitment.Candidate> men = CandidatePools.inRegion(save,
                CandidatePools.regionOf(mine).dataId());
        Player man = men.get(0).getPlayer();
        Trial t = new Trial(mine.getId(), man.getId(), 1L, today.plusDays(3), today);
        t.play(70);
        save.getTrials().add(t);
        Stage stage = stage();
        try {
            com.kotcrab.vis.ui.widget.VisTable cell = TrialControl.build(save, mine, man, today, () -> { });
            place(stage, SIZES[0], cell);
            assertEquals(1, stars(cell), "the mark has its stars");
            assertTrue(text(cell).contains(LanguageModLoader.getValue(Trials.wordsKey(70))));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theCommitteeScreenShowsTheSupportersStarsAndFitsInEveryMode() {
        for (GameOptions.FiguresMode m : GameOptions.FiguresMode.values()) {
            GameOptions.setFiguresMode(m);
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    if (mine.getCommittee() == null || mine.getCommittee().getSeasonYear() == null) {
                        com.rndmodgames.futtoboru.data.ClubCommittee c = new com.rndmodgames.futtoboru.data.ClubCommittee();
                        c.setConfidence(48);
                        c.setSeasonYear(1888);
                        c.setTargetPosition(6);
                        mine.setCommittee(c);
                    }
                    CommitteeScreenTable screen = new CommitteeScreenTable(application);
                    screen.updateDynamicComponents();
                    place(stage, size, screen);
                    String where = where("committee " + m, size);
                    assertFits(stage, screen, where);
                    assertNotNull(text(screen), where);
                    if (m == GameOptions.FiguresMode.WORDS_STARS) {
                        assertTrue(visibleStars(screen) >= 1, where + ": the supporters' stars");
                    } else {
                        assertEquals(0, visibleStars(screen), where);
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
