package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HL-B3b (D46): the Committee and Training screens, headless on the autumn save at 1280x720. Committee: the standing,
 * the why lines, the supporters' card, the motion card (a put asks first; Cancel changes nothing; Yes carries a vote
 * into the minute book and shuts the other motions for the month) and the members. Training: the trainer and the
 * note, the plan, the templates (the chosen one is off), and the trainer's post from notice through the advert and the
 * applicants to the engagement, each step on the screen.
 */
@Tag("slow")
class CommitteeTrainingFlowTest extends SaveScreenHarness {

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    // =============================================================================================== committee

    @Test
    void theCommitteeScreenShowsItsCardsAndFits() {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        assertNotNull(c);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.format("committee_title", mine.getName())), "the title");
        assertTrue(shown.contains(t("committee_why_heading")), "the why card");
        assertTrue(shown.contains(t("supporters_heading")), "the supporters' card");
        assertTrue(shown.contains(t("motion_heading")), "the motion card");
        assertTrue(shown.contains(t("committee_members")), "the members");
        assertTrue(shown.contains(c.getMembers().get(0).getFullName()), "a member by name");
        assertEquals(Motions.KINDS.size() + 3, buttons(t("motion_put")).size(),
                "one button for each kind of motion, the two rule-book motions (DIS-03) and more for wages (MEANS-01)");
        assertTrue(shown.contains(t("rules_heading")), "the rule book card (DIS-03)");
        assertSound("committee");
    }

    @Test
    void aMotionAsksFirstCancelChangesNothingYesCarriesAVoteIntoTheMinuteBook() {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        c.getMotions().clear();
        LocalDateTime now = game.getGameDate();
        assertNull(Motions.whyNot(game, mine, Motions.KINDS.get(0), now), "the wage band may be put");
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        List<TextButton> puts = buttons(t("motion_put"));
        assertFalse(puts.get(0).isDisabled(), "the wage band's button is on");
        assertTrue(text(stage().getRoot()).contains(t("uxp_com_no_minutes")), "UXP-12: the empty minute book says what will come");

        // Cancel: the question was asked and nothing changed
        pressAndFrame(puts.get(0));
        assertTrue(dialogOpen(), "the committee is asked first");
        assertTrue(text(stage().getRoot()).contains(t("motion_title")));
        pressAndFrame(button("cancel"));
        assertTrue(c.getMotions().isEmpty(), "cancelled: no motion");

        // Yes: the vote is taken, by name, and the minute book shows it
        pressAndFrame(buttons(t("motion_put")).get(0));
        answerYes("motion_yes");
        assertEquals(1, c.getMotions().size(), "a motion put");
        assertEquals(c.getMembers().size(), c.getMotions().get(0).getVotes().size(), "every member voted");
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("motion_minutes")), "the minute book appears");
        assertTrue(shown.contains(c.getMotions().get(0).getVotes().get(0).getName()), "a vote by name");
        for (TextButton b : buttons(t("motion_put"))) {
            assertTrue(b.isDisabled(), "one motion a month: every put is off");
        }
        assertTrue(shown.contains(t("motion_this_month")), "and the reason is given");
        assertSound("committee after a motion");
    }

    // ================================================================================================ training

    private TrainingRules rules() {
        return TrainingRules.of(application.getSession().database());
    }

    @Test
    void theTrainingScreenShowsTheTrainerThePlanTheNoteAndFits() {
        Club mine = game.getCurrentClub();
        Person trainer = StaffRoles.trainerOf(game, mine);
        assertNotNull(trainer, "Preston have a trainer");
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.TRAINING);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.format("training_title", mine.getName())), "the title");
        assertTrue(shown.contains(trainer.getLastname()), "the trainer by name");
        assertTrue(shown.contains(t("training_plan")), "the plan");
        assertTrue(shown.contains(t("trainer_note_heading")), "the trainer's note heading");
        String note = Training.latestNote(game, mine, rules());
        assertTrue(shown.contains(note != null ? note : t("trainer_note_none")), "the note, or that there is none");
        assertTrue(shown.contains(t("training_reports")), "the reports");
        long boxes = visible(stage().getRoot(), VisSelectBox.class).size();
        assertTrue(boxes >= clubDays() + 1, "an activity a day Monday to Saturday and the intensity: " + boxes);
        assertNotNull(button("training_save"));
        assertNotNull(button("training_use_era"));
        assertNotNull(button("training_trainer_dismiss"), "he may be given notice");
        assertSound("training");
    }

    private static int clubDays() {
        return com.rndmodgames.futtoboru.data.ClubTraining.DAYS;
    }

    @Test
    void aTemplateIsOneButtonTheChosenOneIsOffAndPressingAnotherMovesIt() {
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        List<TrainingRules.Template> templates = rules.templates();
        assertTrue(templates.size() >= 2, "the era's templates");
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.TRAINING);
        String first = t("training_template_" + templates.get(0).id().replace('-', '_'));
        String second = t("training_template_" + templates.get(1).id().replace('-', '_'));
        assertEquals(1, buttons(first).size());
        assertEquals(1, buttons(second).size());
        pressAndFrame(buttons(first).get(0));
        assertEquals(templates.get(0).id(), Training.of(mine).getTemplate());
        assertTrue(buttons(first).get(0).isDisabled(), "the chosen template is off");
        assertFalse(buttons(second).get(0).isDisabled());
        pressAndFrame(buttons(second).get(0));
        assertEquals(templates.get(1).id(), Training.of(mine).getTemplate(), "the next one is chosen");
        assertTrue(buttons(second).get(0).isDisabled());
        assertFalse(buttons(first).get(0).isDisabled());
        pressAndFrame(button("training_save")); // his own plan
        assertTrue(Training.of(mine).isChosen(), "Save keeps the plan as his own");
        pressAndFrame(button("training_use_era"));
        assertFalse(Training.of(mine).isChosen(), "the era's week again");
        assertSound("training templates");
    }

    /** one day for the staff posts and the trainer systems, as the day loop does them */
    private void passDays(int n) {
        LocalDateTime day = game.getGameDate();
        for (int i = 0; i < n; i++) {
            day = day.plusDays(1);
            game.setGameDate(day);
            StaffRoles.ensure(game, day, application.random());
            TrainerHiring.daily(game, day, application.random());
        }
    }

    @Test
    void theTrainersPostFromNoticeThroughTheAdvertAndTheApplicantsToTheEngagement() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        Person old = StaffRoles.trainerOf(game, mine);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.TRAINING);

        // notice: asked first; Cancel changes nothing
        pressAndFrame(button("training_trainer_dismiss"));
        assertTrue(dialogOpen());
        pressAndFrame(button("cancel"));
        assertNull(TrainerHiring.searchOf(game, mine), "cancelled: no notice given");
        pressAndFrame(button("training_trainer_dismiss"));
        answerYes("training_trainer_dismiss_yes");
        TrainerSearch search = TrainerHiring.searchOf(game, mine);
        assertNotNull(search, "notice given: a search is open");
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.format("training_trainer_notice",
                (old.getName() + " " + old.getLastname()).trim(),
                com.rndmodgames.localization.GameFormat.mediumDate(search.getNoticeEnds().toLocalDate()))),
                "the screen says he serves his notice: " + shown);
        assertNull(button("training_trainer_dismiss"), "no second notice");

        // the advert: costs money, asks first
        String advertise = LanguageModLoader.format("training_trainer_advertise",
                Money.format(Shortlists.pounds(TrainerHiring.ADVERT_PENCE)));
        assertEquals(1, buttons(advertise).size(), "the advert's button names its price");
        BigDecimal before = mine.getClubBalance();
        pressAndFrame(buttons(advertise).get(0));
        assertTrue(dialogOpen(), "the price is asked first");
        assertEquals(0, before.compareTo(mine.getClubBalance()), "nothing paid before the answer");
        answerYes("confirm_spend_yes");
        assertNotNull(search.getAdvertised(), "advertised");
        assertTrue(mine.getClubBalance().compareTo(before) < 0, "the advert was paid for");
        assertTrue(buttons(advertise).isEmpty(), "advertised once");
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.format("training_trainer_applicants_due",
                com.rndmodgames.localization.GameFormat.mediumDate(search.getApplicantsDue().toLocalDate()))),
                "when the applicants come");

        // the applicants arrive; the screen lists them, each with an Engage button
        passDays((int) java.time.temporal.ChronoUnit.DAYS.between(game.getGameDate(), search.getApplicantsDue()));
        assertTrue(search.isApplicantsIn());
        open(GameScreenId.HOME);
        open(GameScreenId.TRAINING);
        shown = text(stage().getRoot());
        assertTrue(shown.contains(t("training_trainer_applicants")), "the applicants' section");
        List<TextButton> engage = buttons(t("training_trainer_engage"));
        assertEquals(search.getApplicants().size(), engage.size(), "an Engage button for each applicant");
        assertFalse(engage.isEmpty());
        assertSound("the applicants");

        // engage: the committee votes; the answer is on the screen
        TextButton chosen = null;
        for (TextButton b : engage) {
            if (!b.isDisabled()) {
                chosen = b;
                break;
            }
        }
        assertNotNull(chosen, "an applicant may be engaged");
        pressAndFrame(chosen);
        shown = text(stage().getRoot());
        boolean engaged = search.getEngaged() != null;
        String answer = LanguageModLoader.format(engaged ? "training_trainer_result_engaged"
                : "training_trainer_result_voted_down", 0, 0);
        String word = answer.substring(0, Math.min(answer.length(), 12));
        assertTrue(shown.contains(word), "the committee's answer on the screen: " + shown);
        if (engaged) {
            for (TextButton b : buttons(t("training_trainer_engage"))) {
                assertTrue(b.isDisabled(), "no second engagement");
            }
        }
        assertSound("the engagement");
    }

    @Test
    void anEmptyPostCanBeAdvertisedAtOnce() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        TrainerHiring.dismiss(game, mine, game.getGameDate());
        passDays(TrainerHiring.NOTICE_DAYS + 1);
        assertNull(StaffRoles.trainerOf(game, mine), "the post is empty");
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.TRAINING);
        assertTrue(text(stage().getRoot()).contains(t("training_trainer_none")), "the screen says there is no trainer");
        assertTrue(text(stage().getRoot()).contains(t("training_trainer_vacant")), "the vacancy is said");
        assertEquals(1, buttons(LanguageModLoader.format("training_trainer_advertise",
                Money.format(Shortlists.pounds(TrainerHiring.ADVERT_PENCE)))).size(), "and the advert is offered");
        assertSound("an empty post");
    }
}
