package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.morale.SpiritsWords;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.ConditionWords;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.tables.club.TrainingScreenTable;
import com.rndmodgames.futtoboru.tables.jobs.JobBoardData;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.futtoboru.tables.person.ManagerDetailsData;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.squad.PlayersListTable;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;

/**
 * STARS-01 (D46): values of other scales (a match mark, a reputation, the committee's confidence) as exact stars that
 * read like an attribute's, their word and stars never disagreeing; our own man's attribute as exact stars; a change
 * shown by its sign only unless "Show figures" is on.
 */
class StarsMappingTest {

    private static final double[] CUTS = { 20, 40, 60, 80 };

    @Test
    void theCutsLandOnTheAttributeBandEdges() {
        assertEquals(7f, PerceptionStars.toAttributeScale(20, CUTS), 1e-4);
        assertEquals(11f, PerceptionStars.toAttributeScale(40, CUTS), 1e-4);
        assertEquals(13f, PerceptionStars.toAttributeScale(50, CUTS), 1e-4);
        assertEquals(19f, PerceptionStars.toAttributeScale(80, CUTS), 1e-4);
        // the outer bands are as wide as their neighbours
        assertEquals(3f, PerceptionStars.toAttributeScale(0, CUTS), 1e-4);
        assertEquals(23f, PerceptionStars.toAttributeScale(100, CUTS), 1e-4);
        assertThrows(IllegalArgumentException.class, () -> PerceptionStars.toAttributeScale(1, new double[] { 1, 2 }));
    }

    @Test
    void aBandsMiddleIsItsWholeStarAndTheStarsAreExact() {
        for (int band = 1; band <= 5; band++) {
            double middle = band * 20 - 10; // 10, 30, 50, 70, 90
            PerceptionStars.Rating r = PerceptionStars.onScale(middle, CUTS);
            assertTrue(r.exact(), "a judgement everyone sees alike is exact");
            assertEquals(band * 2, r.lo(), "the middle of band " + band);
            assertEquals(band, PerceptionStars.band(middle, CUTS));
        }
        // the word's band and the stars never part by more than half a star
        for (int v = 0; v <= 100; v++) {
            int stars = PerceptionStars.onScale(v, CUTS).lo();
            int band = PerceptionStars.band(v, CUTS);
            assertTrue(Math.abs(stars - band * 2) <= 1, v + ": " + stars + " half stars, band " + band);
        }
        assertEquals(2, PerceptionStars.onScale(-50, CUTS).lo(), "never under one star");
        assertEquals(10, PerceptionStars.onScale(500, CUTS).lo(), "never over five");
    }

    @Test
    void ourOwnManIsExactAtHisBand() {
        PerceptionStars.Rating r = PerceptionStars.exact(17f);
        assertTrue(r.exact());
        assertEquals(8, r.lo());
        assertEquals("perceive_band_4", Perception.bandKey(Perception.exact(17f)));
        assertEquals(PerceptionStars.of(Perception.exact(9.3f)), PerceptionStars.exact(9.3f));
    }

    @Test
    void aMarkFollowsItsWord() {
        assertEquals(PlayerDetailData.MarkWord.GREAT, PlayerDetailData.markWord(8.0));
        assertEquals(10, PlayerDetailData.markStars(8.5).lo());
        assertEquals(8, PlayerDetailData.markStars(7.0).lo(), "good: four stars");
        assertEquals(6, PlayerDetailData.markStars(6.0).lo(), "fair: three stars");
        assertEquals(4, PlayerDetailData.markStars(5.0).lo(), "poor: two stars");
        assertEquals(2, PlayerDetailData.markStars(3.0).lo(), "very poor: one star");
        for (int tenths = 10; tenths <= 100; tenths++) {
            double mark = tenths / 10.0;
            int stars = PlayerDetailData.markStars(mark).lo();
            int word = switch (PlayerDetailData.markWord(mark)) {
            case GREAT -> 10;
            case GOOD -> 8;
            case FAIR -> 6;
            case POOR -> 4;
            };
            assertTrue(stars <= word + 1 && (word == 4 || stars >= word - 1), mark + ": " + stars + " half stars");
        }
    }

    @Test
    void reputationAndConfidenceHaveWordsAndStars() {
        assertEquals("pd_reputation_1", ManagerDetailsData.reputationKey(5));
        assertEquals("pd_reputation_3", ManagerDetailsData.reputationKey(50));
        assertEquals("pd_reputation_5", ManagerDetailsData.reputationKey(95));
        assertEquals(6, ManagerDetailsData.reputationStars(50).lo());
        assertTrue(ManagerDetailsData.reputationStars(50).exact());
        // the confidence stars follow its words: delighted five, satisfied three, displeased one
        assertEquals("committee_confidence_delighted", Committee.confidenceKey(90));
        assertEquals(10, ManagerDetailsData.confidenceStars(90).lo());
        assertEquals("committee_confidence_satisfied", Committee.confidenceKey(57));
        assertEquals(6, ManagerDetailsData.confidenceStars(57).lo());
        assertEquals(2, ManagerDetailsData.confidenceStars(25).lo());
    }

    // ------------------------------------------------------------------------------------------------ STARS-02

    @Test
    void aRangeOnAnotherScaleKeepsItsObserversDoubt() {
        PerceptionStars.Rating narrow = PerceptionStars.onScale(Perception.seen(49, 51, 50), CUTS);
        assertTrue(narrow.exact(), "a narrow view is exact");
        assertEquals(6, narrow.lo());
        PerceptionStars.Rating wide = PerceptionStars.onScale(Perception.seen(20, 80, 50), CUTS);
        assertFalse(wide.exact(), "a wide view shows his doubt");
        assertEquals(3, wide.lo(), "the cut between the first two words is a star and a half");
        assertEquals(9, wide.hi());
        assertEquals(PerceptionStars.NONE, PerceptionStars.onScale(Perception.UNSEEN, CUTS));
        assertEquals(PerceptionStars.NONE, PerceptionStars.whole(0), "unknown to the crowd: no stars");
        assertEquals(6, PerceptionStars.whole(3).lo());
        assertTrue(PerceptionStars.whole(5).exact());
    }

    /** the side strength is our club's view of their eleven, never the true strength (it was a leak) */
    @Test
    void theOtherSideIsOurJudgesViewNotItsTruth() {
        List<MatchPreviewData.Line> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            eleven.add(new MatchPreviewData.Line(Position.CENTRE_FORWARD, new Player(), 21.0)); // the truth: rare men
        }
        // our judges think them poor, and are fairly sure: the view says so whatever the truth
        Perception.Range view = MatchPreviewData.sideView(eleven, false, p -> Perception.seen(6.5f, 7.5f, 7f));
        assertEquals(7f, view.centre(), 1e-4);
        assertEquals("preview_strength_weak", MatchPreviewData.sideKey(view));
        assertTrue(MatchPreviewData.sideStars(view).lo() <= 2);
        // the same men rated otherwise by the truth change nothing: the view never reads it
        List<MatchPreviewData.Line> weaker = new ArrayList<>();
        for (MatchPreviewData.Line l : eleven) {
            weaker.add(new MatchPreviewData.Line(l.slot(), l.player(), 4.0));
        }
        assertEquals(view.centre(), MatchPreviewData.sideView(weaker, false, p -> Perception.seen(6.5f, 7.5f, 7f))
                .centre(), 1e-6);
        // never seen: no opinion, and the committee will not say who is stronger
        Perception.Range unseen = MatchPreviewData.sideView(eleven, false, p -> Perception.UNSEEN);
        assertFalse(unseen.seen());
        assertEquals("perceive_no_opinion", MatchPreviewData.sideKey(unseen));
        assertEquals(PerceptionStars.NONE, MatchPreviewData.sideStars(unseen));
        Perception.Range ours = MatchPreviewData.sideView(weaker, true, p -> {
            throw new AssertionError("our own men need no judges");
        });
        assertEquals(4f, ours.centre(), 1e-4);
        assertTrue(MatchPreviewData.sideStars(ours).exact(), "our own side is known");
        assertEquals(MatchPreviewData.Favourite.UNKNOWN, MatchPreviewData.favourite(ours, unseen));
        assertEquals(MatchPreviewData.Favourite.AWAY, MatchPreviewData.favourite(ours, view));
        // half the eleven seen: the view widens with the men nobody saw
        int[] n = { 0 };
        Perception.Range half = MatchPreviewData.sideView(eleven, false,
                p -> n[0]++ % 2 == 0 ? Perception.seen(6.5f, 7.5f, 7f) : Perception.UNSEEN);
        assertTrue(half.width() > view.width() + 4, half + " wider than " + view);
        assertFalse(MatchPreviewData.sideStars(half).exact());
    }

    @Test
    void conditionAndSpiritsStarsFollowTheirWords() {
        assertEquals(10, TeamSheetEditor.conditionStars(92).lo(), "fresh: five stars");
        assertEquals(8, TeamSheetEditor.conditionStars(77.5).lo(), "fit: four");
        assertEquals(6, TeamSheetEditor.conditionStars(62.5).lo(), "tired: three");
        assertEquals(4, TeamSheetEditor.conditionStars(47.5).lo(), "jaded: two");
        for (int c = 0; c <= 100; c++) {
            int stars = TeamSheetEditor.conditionStars(c).lo();
            int word = switch (ConditionWords.of(c)) {
            case FRESH -> 10;
            case FIT -> 8;
            case TIRED -> 6;
            case JADED -> 4;
            };
            assertTrue(stars <= word + 1 && (word == 4 || stars >= word - 1), c + ": " + stars + " half stars");
        }
        assertEquals(2, TeamSheetEditor.spiritsStars(15).lo(), "sulking: one star");
        assertEquals(4, TeamSheetEditor.spiritsStars(37.5).lo(), "out of sorts: two");
        assertEquals(6, TeamSheetEditor.spiritsStars(57.5).lo(), "content: three");
        assertTrue(TeamSheetEditor.spiritsStars(75).lo() >= 7, "fine: four and more");
        assertEquals("spirits_fine", SpiritsWords.key(75));
    }

    @Test
    void fanLoveIsOneStarATier() {
        assertEquals(PerceptionStars.NONE, PlayersListTable.fanStars(0));
        for (int tier = 1; tier <= 5; tier++) {
            assertEquals(tier * 2, PlayersListTable.fanStars(tier).lo());
            assertTrue(PlayersListTable.fanStars(tier).exact(), "the crowd's view is plain");
        }
    }

    @Test
    void theLastRatingsReadInWords() {
        assertNull(PlayerDetailData.sparkWord(List.of()));
        assertEquals(PlayerDetailData.MarkWord.GOOD, PlayerDetailData.sparkWord(List.of(6.0, 7.0, 7.4)));
        assertEquals(PlayerDetailData.MarkWord.POOR, PlayerDetailData.sparkWord(List.of(4.0, 5.0)));
    }

    @Test
    void aTrainerByTheCommitteeAndAnApplicantByHisLetter() {
        assertEquals(PerceptionStars.NONE, TrainingScreenTable.trainerStars(-1));
        for (int skill = 3; skill <= 23; skill++) {
            PerceptionStars.Rating r = TrainingScreenTable.trainerStars(skill);
            assertTrue(r.exact(), "the committee sees him at work");
            int word = switch (Training.trainerKey(skill)) {
            case "training_trainer_4" -> 10;
            case "training_trainer_3" -> 8;
            case "training_trainer_2" -> 6;
            default -> 4;
            };
            assertTrue(r.lo() <= word + 1 && (word == 4 || r.lo() >= word - 1), skill + ": " + r.lo());
            PerceptionStars.Rating letter = TrainingScreenTable.applicantStars(skill);
            assertTrue(letter.seen() && letter.lo() <= r.lo() && r.lo() <= letter.hi(), "his letter holds the truth");
        }
        assertFalse(TrainingScreenTable.applicantStars(14).exact(), "a letter leaves doubt");
    }

    @Test
    void anApplicationsFitHasWordsAndStarsNotAPercentage() {
        assertEquals("jobs_fit_1", JobBoardData.fitKey(20));
        assertEquals("jobs_fit_3", JobBoardData.fitKey(60));
        assertEquals("jobs_fit_4", JobBoardData.fitKey(73));
        assertEquals("jobs_fit_5", JobBoardData.fitKey(100));
        assertEquals(10, JobBoardData.fitStars(100).lo());
        assertTrue(JobBoardData.fitStars(73).exact());
        assertEquals(PerceptionStars.band(73, JobBoardData.FIT_CUTS) * 2,
                JobBoardData.fitStars(80).lo(), "the middle of a word's band is its whole star");
    }

    @Test
    void aChangeShowsItsSignOnlyWithoutFigures() {
        assertEquals("+", Cards.changeShown("[+1.5]", false));
        assertEquals("-", Cards.changeShown("-2.0", false));
        assertEquals("", Cards.changeShown("[=]", false));
        assertEquals("", Cards.changeShown("", false));
        assertEquals("[+1.5]", Cards.changeShown("[+1.5]", true));
    }
}
