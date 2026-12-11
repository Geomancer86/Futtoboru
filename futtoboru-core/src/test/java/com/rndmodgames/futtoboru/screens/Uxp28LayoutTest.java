package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.OfferStatus;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.contracts.SigningProposalScreenTable;
import com.rndmodgames.futtoboru.tables.jobs.NegotiationScreenTable;
import com.rndmodgames.futtoboru.tables.season.AnnualMeetingScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-28, headless: the annual meeting (the motion that concerns the club with its stake and why, the primary that
 * walks from the questions to the terms, the club and the member as links), the job negotiation (the primary "Offer
 * these terms" with a note from the very rule the club answers by, the club's and his view as words with stars, the
 * club a link, walk away) and the committee's proposed signings (the primary and its note follow the struck men, the
 * men as links, an empty state) in the 1888 save, Liverpool 1965 and Boca 1965 at 1920x1080, 2560x1440, 3840x2160 and
 * 1280x720.
 */
@Tag("slow")
class Uxp28LayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private void use(String where, int width) {
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        StringBuilder gaps = new StringBuilder();
        int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
        if (width == 1920 || width == 3840) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use + "% gaps" + gaps);
        } else if (width == 2560) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use + "% gaps" + gaps);
        }
    }

    private void noRawKeys(String where) {
        assertFalse(text(stage().getRoot()).contains("uxp28_"), where + ": a raw key");
    }

    private void common(String where, int[] size) {
        noRawKeys(where);
        assertFits(where);
        noErrors(where);
        use(where, size[0]);
    }

    // ------------------------------------------------------------------------------------------ annual meeting

    private String member(Club own) {
        if (own.getCommittee() == null || own.getCommittee().getMembers().isEmpty()) {
            return "";
        }
        return own.getCommittee().getMembers().get(0).getFullName();
    }

    private void holdMeeting(String vote) {
        Club own = game.getCurrentClub();
        game.getAnnualMeetings().removeIf(r -> own.getId().equals(r.getClubId()));
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(own.getId());
        r.setSeasonYear(game.getGameDate().getYear());
        r.setHeld(game.getGameDate());
        r.setPlace(5);
        r.setLeagueSize(12);
        r.setTargetPosition(6);
        r.setVote(vote);
        r.setVotesFor(9);
        r.setReengaged(true);
        r.getQuestions().add(new AnnualMeetingRecord.Question(AnnualMeeting.GATES, member(own), "member", new BigDecimal("1000")));
        r.getQuestions().add(new AnnualMeetingRecord.Question(AnnualMeeting.PLAYER_WAGES, member(own), "member", new BigDecimal("900")));
        game.getAnnualMeetings().add(r);
    }

    private void meetingPass(String who) {
        Club own = game.getCurrentClub();
        for (String vote : new String[] { AnnualMeetingRecord.VOTE_REELECTED, AnnualMeetingRecord.VOTE_OUT }) {
            holdMeeting(vote);
            for (int[] size : WINDOWS) {
                String where = who + " meeting " + vote + " " + size[0] + "x" + size[1];
                application.getSession().navigation().reset();
                openScreen(size[0], size[1]);
                screen.menuManager.setActiveMainScreen(GameScreenId.ANNUAL_MEETING);
                frame();
                VisTextButton primary = find(AnnualMeetingScreenTable.PRIMARY_NAME);
                assertNotNull(primary, where + ": the primary");
                assertTrue(primary.getText().toString().contains("2"), where + ": it says to answer the questions: " + primary.getText());
                assertNotNull(find(AnnualMeetingScreenTable.WHY_NAME), where + ": why");
                assertNotNull(find(AnnualMeetingScreenTable.MOTION_NAME), where + ": the motion");
                Actor votes = find(AnnualMeetingScreenTable.VOTES_NAME);
                assertNotNull(votes, where + ": the votes");
                assertTrue(text(votes).contains("9"), where + ": votes for");
                assertTrue(visible(stage().getRoot(), EntityLink.class).stream().anyMatch(l -> l.getText().toString().equals(own.getName())),
                        where + ": the club is a link");
                common(where, size);
                if (size[0] == 1920) {
                    press(primary); // no answers yet: it takes him to the questions and stays
                    frame();
                    assertEquals(GameScreenId.ANNUAL_MEETING, current(), where);
                    for (com.badlogic.gdx.scenes.scene2d.ui.TextButton b : buttons(LanguageModLoader.getValue("agm_screen_answer_0"))) {
                        b.setChecked(true);
                    }
                    frame();
                    assertEquals(LanguageModLoader.getValue("agm_screen_accept"), primary.getText().toString(), where + ": now it accepts");
                }
            }
        }
        game.getAnnualMeetings().removeIf(r -> own.getId().equals(r.getClubId()));
    }

    // ------------------------------------------------------------------------------------------ negotiation

    private JobOffer offer(Club own) {
        JobOpening opening = new JobOpening();
        opening.setId(game.getIdAllocator().nextId());
        opening.setClubId(own.getId());
        opening.setSalary(new BigDecimal("10.00"));
        opening.setContractLengthMonths(12);
        game.getActiveJobOpenings().add(opening);
        JobOffer offer = new JobOffer();
        offer.setId(game.getIdAllocator().nextId());
        offer.setJobOpeningId(opening.getId());
        offer.setStatus(OfferStatus.PENDING);
        offer.setSalary(new BigDecimal("10.00"));
        offer.setContractLengthMonths(12);
        offer.setNegotiationRound(0);
        offer.setOfferDate(game.getGameDate());
        offer.setExpirationDate(game.getGameDate().plusDays(30));
        return offer;
    }

    private void negotiationPass(String who) {
        Club own = game.getCurrentClub();
        for (int[] size : WINDOWS) {
            String where = who + " negotiation " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            JobOffer offer = offer(own);
            screen.menuManager.setCurrentNegotiationOffer(offer);
            screen.menuManager.setActiveMainScreen(GameScreenId.NEGOTIATION);
            frame();
            VisTextButton primary = find(NegotiationScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary");
            assertEquals(LanguageModLoader.getValue("uxp28_job_offer"), primary.getText().toString(), where);
            assertNotNull(find(NegotiationScreenTable.WALK_NAME), where + ": walk away");
            Actor note = find(NegotiationScreenTable.NOTE_NAME);
            assertNotNull(note, where + ": the consequence note");
            assertTrue(text(note).startsWith(LanguageModLoader.format("uxp28_job_note_take", "", 12).substring(0, 20)),
                    where + ": the unchanged terms are taken: " + text(note));
            assertTrue(text(find(NegotiationScreenTable.CLUB_VIEW_NAME)).length() > 3, where + ": the club's view");
            assertTrue(text(find(NegotiationScreenTable.OWN_VIEW_NAME)).length() > 3, where + ": his view");
            assertTrue(visible(stage().getRoot(), EntityLink.class).stream().anyMatch(l -> l.getText().toString().equals(own.getName())),
                    where + ": the club is a link");
            // asking far above the advertised pay: the note says the club refuses, as the rule will
            VisTextField salary = find(NegotiationScreenTable.SALARY_NAME);
            assertNotNull(salary, where + ": the pay field");
            salary.setText("40");
            ((NegotiationScreenTable) find(NegotiationScreenTable.TABLE_NAME)).refreshViews();
            frame();
            assertTrue(text(find(NegotiationScreenTable.NOTE_NAME)).startsWith(
                    LanguageModLoader.format("uxp28_job_note_refuse", "", 0).substring(0, 20)), where + ": " + text(find(NegotiationScreenTable.NOTE_NAME)));
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            game.getActiveJobOpenings().removeIf(o -> offer.getJobOpeningId().equals(o.getId()));
        }
    }

    // ------------------------------------------------------------------------------------------ proposal

    private void proposalPass(String who) {
        Club own = game.getCurrentClub();
        for (int[] size : WINDOWS) {
            String where = who + " proposal (none) " + size[0] + "x" + size[1];
            game.setProposedSignings(null);
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setActiveMainScreen(GameScreenId.SIGNING_PROPOSAL);
            frame();
            assertNotNull(find(EmptyState.NAME), where + ": the empty state");
            assertNull(find(SigningProposalScreenTable.PRIMARY_NAME), where);
            noRawKeys(where);
        }
        List<Player> men = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != own && c.getPlayers() != null) {
                for (Player p : c.getPlayers()) {
                    if (men.size() < 2 && p.getId() != null) {
                        men.add(p);
                    }
                }
            }
        }
        assertEquals(2, men.size());
        for (int[] size : WINDOWS) {
            String where = who + " proposal " + size[0] + "x" + size[1];
            SigningProposal proposal = new SigningProposal();
            proposal.setClub(own.getId());
            proposal.setSeason(game.getGameDate().getYear());
            proposal.setReplyBy(LocalDateTime.of(game.getGameDate().getYear(), 12, 28, 0, 0));
            for (Player p : men) {
                if (game.getFreeAgents().stream().noneMatch(f -> p.getId().equals(f.getId()))) {
                    game.getFreeAgents().add(p);
                }
                proposal.getPlayers().add(p.getId());
                proposal.getLines().add(p.getPerson().getName() + ", Forward (1 pound a week)");
            }
            game.setProposedSignings(proposal);
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setActiveMainScreen(GameScreenId.SIGNING_PROPOSAL);
            frame();
            VisTextButton primary = find(SigningProposalScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary");
            assertEquals(LanguageModLoader.format("uxp28_prop_sign", 2), primary.getText().toString(), where);
            assertTrue(text(find(SigningProposalScreenTable.NOTE_NAME)).contains("2"), where + ": the note");
            assertTrue(visible(stage().getRoot(), EntityLink.class).size() >= 2, where + ": the men are links");
            VisCheckBox strike = visible(stage().getRoot(), VisCheckBox.class).get(0);
            strike.setChecked(true);
            frame();
            assertEquals(LanguageModLoader.format("uxp28_prop_sign", 1), primary.getText().toString(), where + ": a struck man is not signed");
            strike.setChecked(false);
            frame();
            common(where, size);
        }
        game.setProposedSignings(null);
    }

    private void all(String who) {
        meetingPass(who);
        negotiationPass(who);
        proposalPass(who);
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        all("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        all("1965 Argentina");
    }

    @Test
    void autumn1888() {
        all("1888");
    }
}
