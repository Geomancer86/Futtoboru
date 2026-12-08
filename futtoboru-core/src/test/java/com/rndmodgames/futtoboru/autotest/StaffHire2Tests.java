package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.jobs.StaffHire;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * STAFF-HIRE-2 (D31): the poorest club of 1965 Argentina and of 1965-66 England can hire a trainer on day one (the
 * short list always holds a man within the committee's band), and a refusal names the reason and the wage it would pay.
 */
@Tag("slow")
class StaffHire2Tests extends BaseTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static Club poorest(Career1965 run, String country) {
        Club poor = null;
        BigDecimal low = null;
        for (Club c : run.game.getAllClubs()) {
            if (c.getCountry() == null || !country.equals(c.getCountry().getDataId()) || c.getId() == null) {
                continue;
            }
            BigDecimal band = BookMoney.toPounds(c, Committee.bandWeekly(c));
            if (low == null || band.compareTo(low) < 0) {
                low = band;
                poor = c;
            }
        }
        assertNotNull(poor);
        return poor;
    }

    private static void hiresOnDayOne(Career1965 run, String country) {
        Club poor = poorest(run, country);
        LocalDateTime today = run.game.getGameDate();
        Profession trainer = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        poor.setStaffId(trainer.getId(), null);
        assertNull(StaffPosts.holderOf(run.game, poor, Profession.TRAINER));
        List<StaffHire.Candidate> men = StaffHire.candidates(run.game, poor, Profession.TRAINER, today, run.app.random());
        assertFalse(men.isEmpty(), country + ": a short list");
        assertTrue(men.stream().anyMatch(StaffHire.Candidate::committeeAgrees), country + ": a man the committee pays");
        assertTrue(men.stream().anyMatch(c -> BookMoney.toBooks(poor,
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(c.askPence()))
                .compareTo(Committee.bandWeekly(poor)) <= 0), country + ": a man within the band, vote or no vote");
        StaffHire.Candidate pick = men.stream().filter(StaffHire.Candidate::committeeAgrees).findFirst().get();
        assertEquals(TrainerHiring.Result.ENGAGED,
                StaffHire.hire(run.game, poor, Profession.TRAINER, pick.id(), today).result());
    }

    @Test
    void thePoorestArgentineClubHiresATrainerOnDayOne() {
        hiresOnDayOne(Career1965.start("1965", "argentina", "river-plate-buenos-aires", List.of("argentina"), false),
                "argentina");
    }

    @Test
    void thePoorestEnglishLeagueClubHiresATrainerOnDayOne() {
        hiresOnDayOne(Career1965.start(), "england");
    }

    @Test
    void aRefusalNamesTheReasonAndTheWage() {
        Career1965 run = Career1965.start("1888-89", "england", "preston-north-end", List.of("england"), false);
        Club club = run.game.getCurrentClub(); // the 1888 secretary: the committee votes the wage
        club.getCommittee().setWageBandPence(600000); // a wide band first: the short list is drawn
        LocalDateTime today = run.game.getGameDate();
        Profession trainer = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        club.setStaffId(trainer.getId(), null);
        List<StaffHire.Candidate> men = StaffHire.candidates(run.game, club, Profession.TRAINER, today, run.app.random());
        assertFalse(men.isEmpty());
        club.getCommittee().setWageBandPence(6); // then a band no ask fits
        TrainerHiring.Outcome out = StaffHire.hire(run.game, club, Profession.TRAINER, men.get(0).id(), today);
        assertEquals(TrainerHiring.Result.VOTED_DOWN, out.result());
        String text = TrainerHiring.refusalText(run.game, club, Profession.TRAINER, men.get(0).id(), out);
        assertFalse(text.contains("staff_hire_") || text.contains("{"), text);
        assertTrue(text.contains(BookMoney.careerText(out.vote().bandWeekly())), "the wage it would pay: " + text);
    }
}
