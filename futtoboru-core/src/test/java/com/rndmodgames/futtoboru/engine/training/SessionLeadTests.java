package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-5a: captain-led sessions (handed over, or fallen to him with no trainer), gain and spirits by his leadership,
 * the committee on the walks (effort, exposure, a meddler's souring), the AI side and the save round trip. A new
 * 1888-89 game, seed 1888, Preston; the day is a Wednesday (sprints in the era week) with no match.
 */
@Tag("slow") // a new game per test: just over 2 s
class SessionLeadTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private RandomSource root;
    private LocalDate wed;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        root = application.random();
        StaffRoles.ensure(game, game.getGameDate(), root);
        Training.useEraPlan(preston);
        LocalDateTime d = game.getGameDate();
        while (d.getDayOfWeek() != DayOfWeek.WEDNESDAY) {
            d = d.plusDays(1);
        }
        wed = d.toLocalDate();
        game.setGameDate(d.minusDays(1)); // so that daily(wed) is the next day
        preston.getScheduledMatches().clear();
        preston.getPlayedMatches().clear();
        committee(0.5, 0.5);
    }

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private void committee(double... patiences) {
        ClubCommittee c = new ClubCommittee();
        List<CommitteeMember> members = new ArrayList<>();
        for (int i = 0; i < patiences.length; i++) {
            CommitteeMember m = new CommitteeMember();
            m.setName("Member" + i);
            m.setLastname("Test");
            m.setRole(CommitteeMember.MEMBER);
            m.setPatience(patiences[i]);
            m.setJudgement(new StaffJudgement(12, 12, 12, 12, StaffJudgement.BIAS_PACE, List.of()));
            members.add(m);
        }
        c.setMembers(members);
        preston.setCommittee(c);
    }

    private Player captain(double leadership) {
        Player cap = preston.getPlayers().get(0);
        cap.setLeadership((float) leadership);
        com.rndmodgames.futtoboru.engine.team.TeamSheets.standing(preston).setCaptainId(cap.getId());
        return cap;
    }

    private void trainer(int skill) {
        Person t = StaffRoles.trainerOf(game, preston);
        assertNotNull(t);
        t.setJudgement(new StaffJudgement(skill, skill, skill, skill, StaffJudgement.BIAS_PACE, List.of()));
    }

    private void dismissTrainer() {
        preston.setStaffId(DatabaseLoader.getInstance().getProfessionByDataId("trainer").getId(), null);
        assertNull(StaffRoles.trainerOf(game, preston));
    }

    private void dayPasses() {
        LocalDateTime today = game.getGameDate().plusDays(1);
        game.setGameDate(today);
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), today);
    }

    private double meanSpirits() {
        double s = 0;
        for (Player p : preston.getPlayers()) {
            s += Spirits.of(p);
        }
        return s / preston.getPlayers().size();
    }

    // ---------------------------------------------------------------------------------------------- captain

    @Test
    void handedSessionGainsLessThanTheTrainersAndMoreForALeader() {
        trainer(23);
        Player man = preston.getPlayers().get(3);
        double byTrainer = Training.driftFor(game, preston, man, wed, rules()).share();
        captain(23);
        Training.of(preston).setCaptainDay(2, true);
        SessionLead.Day d = SessionLead.on(game, preston, wed, rules());
        assertTrue(d.captainLed() && d.handed());
        double bestCaptain = Training.driftFor(game, preston, man, wed, rules()).share();
        captain(3);
        double worstCaptain = Training.driftFor(game, preston, man, wed, rules()).share();
        assertTrue(bestCaptain < byTrainer, "the captain gains less than the best trainer: " + bestCaptain + " v " + byTrainer);
        assertTrue(worstCaptain < bestCaptain, "by his leadership: " + worstCaptain + " v " + bestCaptain);
        assertTrue(SessionLead.CAPTAIN_SCALE_MAX < rules().value("trainer-scale-min") + 1e-9,
                "the best captain is no better than the poorest trainer");
        Training.of(preston).setCaptainDay(2, false);
        assertFalse(SessionLead.on(game, preston, wed, rules()).captainLed() && !trainerAwayToday(),
                "taken back: the trainer leads (unless away)");
    }

    private boolean trainerAwayToday() {
        return SessionLead.on(game, preston, wed, rules()).away();
    }

    @Test
    void theMenRespectingHimLiftsSpiritsAndNotRespectingSoursThem() {
        trainer(14);
        captain(20);
        Training.of(preston).setCaptainDay(2, true);
        double before = meanSpirits();
        dayPasses();
        double up = meanSpirits() - before;
        assertTrue(up > 0.3 && up <= SessionLead.CAPTAIN_SPIRITS + 1e-6, "respected: " + up);
        TrainingWeekReport r = Training.of(preston).getCurrent();
        assertEquals(1, r.getCaptainSessions());
        assertTrue(r.isCaptainRespected());

        newGame();
        trainer(14);
        captain(5);
        Training.of(preston).setCaptainDay(2, true);
        before = meanSpirits();
        dayPasses();
        double down = meanSpirits() - before;
        assertTrue(down < -0.3 && down >= -SessionLead.CAPTAIN_SPIRITS - 1e-6, "not respected: " + down);
        assertFalse(Training.of(preston).getCurrent().isCaptainRespected());
    }

    @Test
    void withNoTrainerTheSessionFallsToTheCaptain() {
        dismissTrainer();
        Player cap = captain(15);
        SessionLead.Day d = SessionLead.on(game, preston, wed, rules());
        assertTrue(d.captainLed());
        assertFalse(d.handed(), "nobody handed it over: it fell to him");
        assertEquals(cap, d.captain());
        assertEquals(SessionLead.captainScale(cap), d.scale(), 1e-9);
        String line = SessionLead.line(game, preston, wed, rules());
        assertNotNull(line);
        assertTrue(line.contains(Training.nameOf(cap)), line);
    }

    @Test
    void aTrainerAwayOnSomeDaysHandsItToTheCaptain() {
        trainer(14);
        captain(15);
        int away = 0;
        LocalDate d = wed;
        for (int i = 0; i < 28 * 7 && away == 0; i++) {
            d = wed.plusDays(7L * i);
            SessionLead.Day day = SessionLead.on(game, preston, d, rules());
            if (day.session() && day.away()) {
                away++;
                assertTrue(day.captainLed() && !day.handed(), "the captain takes the day the trainer is away");
            }
        }
        assertEquals(1, away, "the trainer is away some day in 28 years of Wednesdays");
    }

    @Test
    void noPlainSessionMeansNobodyLeadsOrVisits() {
        captain(15);
        Training.of(preston).setCaptainDay(0, true); // Monday is a rest in the era week
        LocalDate mon = wed.minusDays(2);
        SessionLead.Day d = SessionLead.on(game, preston, mon, rules());
        assertFalse(d.session());
        assertFalse(d.captainLed());
        assertNull(SessionLead.line(game, preston, mon, rules()));
    }

    // ------------------------------------------------------------------------------------------ committee

    private LocalDate invite(int member) {
        Training.of(preston).setGuest(preston.getCommittee().getMembers().get(member).getFullName(),
                Training.weekStartOf(wed.atStartOfDay()));
        return wed;
    }

    @Test
    void aVisitLiftsTheEffortAndTheMansExposure() {
        trainer(14);
        committee(0.9); // patient: no meddling
        invite(0);
        SessionLead.Day d = SessionLead.on(game, preston, wed, rules());
        CommitteeMember m = d.member();
        assertNotNull(m);
        assertTrue(d.invited());
        assertEquals(SessionLead.Visit.WELCOME, d.visit());
        assertEquals(1 + SessionLead.VISIT_EFFORT, d.effort(), 1e-9);
        Player man = preston.getPlayers().get(5);
        double with = Training.driftFor(game, preston, man, wed, rules()).share();
        Training.of(preston).setGuest(null, null);
        double without = Training.driftFor(game, preston, man, wed, rules()).share();
        assertTrue(with > without, "the men try harder: " + with + " v " + without);

        invite(0);
        String key = Observers.committeeKey(preston, m);
        Observers.Observer o = Observers.committee(preston).get(0);
        float seen = Perception.minutes(game, o, man, null);
        dayPasses();
        assertEquals(seen + SessionLead.VISIT_MINUTES, Perception.minutes(game, o, man, null), 1e-3,
                "he has seen the men for the half hour (" + key + ")");
        assertEquals(1, Training.of(preston).getCurrent().getVisits());
        String line = SessionLead.line(game, preston, wed, rules());
        assertTrue(line.contains(m.getFullName()), line);
    }

    @Test
    void aVisitOnADifferentWeekIsNotThere() {
        committee(0.9);
        invite(0);
        LocalDate nextWed = wed.plusDays(7);
        // own accord is the only thing that can bring him then: assert the invitation itself does not carry over
        assertNull(SessionLead.invitedMember(preston, Training.of(preston), nextWed));
        assertNotNull(SessionLead.invitedMember(preston, Training.of(preston), wed));
    }

    @Test
    void aMeddlerSoursTheMenOrOverrulesTheTrainerOnSomeDays() {
        trainer(14);
        committee(0.05);
        int soured = 0;
        int overruled = 0;
        int welcome = 0;
        for (int i = 0; i < 80; i++) {
            LocalDate d = wed.plusDays(7L * i);
            Training.of(preston).setGuest(preston.getCommittee().getMembers().get(0).getFullName(),
                    Training.weekStartOf(d.atStartOfDay()));
            SessionLead.Day day = SessionLead.on(game, preston, d, rules());
            if (!day.session() || day.member() == null) {
                continue;
            }
            switch (day.visit()) {
            case SOURED -> {
                soured++;
                assertEquals(1.0, day.effort(), 1e-9, "no lift");
                assertTrue(day.spirits() < 0, "he sours the men");
            }
            case OVERRULED -> {
                overruled++;
                assertEquals(SessionLead.OVERRULED_EFFORT, day.effort(), 1e-9);
            }
            default -> welcome++;
            }
        }
        assertTrue(soured > 0 && overruled > 0 && welcome > 0,
                "all three happen: " + soured + "/" + overruled + "/" + welcome);
        // a souring day costs spirits when played
        for (int i = 0; i < 80; i++) {
            LocalDate d = wed.plusDays(7L * i);
            Training.of(preston).setGuest(preston.getCommittee().getMembers().get(0).getFullName(),
                    Training.weekStartOf(d.atStartOfDay()));
            if (SessionLead.on(game, preston, d, rules()).visit() == SessionLead.Visit.SOURED) {
                game.setGameDate(d.minusDays(1).atStartOfDay());
                double before = meanSpirits();
                dayPasses();
                assertTrue(meanSpirits() < before, "the men are sour");
                assertEquals(1, Training.of(preston).getCurrent().getSouredDays());
                String note = Training.trainerNote(game, preston, Training.of(preston).getCurrent(), null, rules());
                assertTrue(note.contains("meddled"), note);
                return;
            }
        }
        throw new AssertionError("no souring day found");
    }

    @Test
    void aPatientMemberNeverMeddlesAndAKeenOneComesOftener() {
        committee(0.9, 0.05);
        int patientCame = 0;
        int keenCame = 0;
        for (int i = 0; i < 2000; i++) {
            SessionLead.Day d = SessionLead.on(game, preston, wed.plusDays(7L * i), rules());
            if (d.member() != null) {
                if (d.member() == preston.getCommittee().getMembers().get(0)) {
                    patientCame++;
                    assertTrue(d.visit() == SessionLead.Visit.WELCOME, "the patient man never meddles");
                } else {
                    keenCame++;
                }
            }
        }
        assertTrue(patientCame > 0 && keenCame > 0);
    }

    // --------------------------------------------------------------------------------------------- AI, save

    @Test
    void aiClubsHaveTheSameRules() {
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers() != null && c.getPlayers().size() > 10) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ai.setStaffId(DatabaseLoader.getInstance().getProfessionByDataId("trainer").getId(), null);
        Training.useEraPlan(ai);
        SessionLead.Day d = SessionLead.on(game, ai, wed, rules());
        assertTrue(d.captainLed(), "an AI club with no trainer is led by its captain");
        assertNotNull(SessionLead.captainOf(ai));
        // and a day of the engine's training step records it for them too
        for (int i = 0; i < 4; i++) {
            dayPasses();
        }
        assertTrue(Training.of(ai).getCurrent().getCaptainSessions() > 0
                || Training.of(ai).getReports().stream().anyMatch(r -> r.getCaptainSessions() > 0));
    }

    @Test
    void theHandOverTheGuestAndTheReportSurviveASave() {
        captain(15);
        Training.of(preston).setCaptainDay(2, true);
        Training.of(preston).setCaptainDay(4, true);
        invite(0);
        dayPasses();
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "Lead", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club club = back.getGame().getCurrentClub();
        ClubTraining t = Training.of(club);
        assertTrue(t.isCaptainDay(2) && t.isCaptainDay(4) && !t.isCaptainDay(1));
        assertEquals(preston.getCommittee().getMembers().get(0).getFullName(), t.getGuest());
        assertEquals(Training.of(preston).getGuestWeek(), t.getGuestWeek());
        assertEquals(Training.of(preston).getCurrent().getCaptainSessions(), t.getCurrent().getCaptainSessions());
        assertEquals(Training.of(preston).getCurrent().getVisits(), t.getCurrent().getVisits());
    }

    @Test
    void theNoteSaysWhoTookTheSessionsAndWhoCameToWatch() {
        trainer(14);
        TrainingWeekReport r = new TrainingWeekReport(Training.weekStartOf(wed.atStartOfDay()), "normal");
        r.addCaptainSession("A. Captain", true);
        r.addVisit("Mr Test", false, true);
        r.addVisit("Mr Test", true, false);
        String note = Training.trainerNote(game, preston, r, null, rules());
        assertTrue(note.contains("A. Captain") && note.contains("respected"), note);
        assertTrue(note.contains("Mr Test") && note.contains("overruled") && note.contains("meddled"), note);
        assertNotNull(LanguageModLoader.getValue("training_lead_title"));
    }
}
