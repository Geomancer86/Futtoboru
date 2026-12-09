package com.rndmodgames.futtoboru.engine.jobs;

import org.junit.jupiter.api.Tag;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.OfferStatus;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.contracts.TurnProfessional;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.engine.morale.Words;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionArranger;
import com.rndmodgames.futtoboru.engine.temporal.FixtureOffers;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WHY-AUDIT (VISION "Playable" point 3): every refusal the player can meet answers with a reason, not a bare "no".
 * The table {@link #PATHS} lists each path and the bundle keys of its reason text; the driven tests walk the real
 * refusals (a man's answer, the FA Council, a counter-offer, a job application, the Registrations page) and check
 * the text the player reads. AI clubs use the same engine results (D31), so they need no text of their own.
 */
@Tag("slow")
class WhyAuditTest extends JobGameTestBase {

    /** path of a refusal -> bundle keys that carry its reason (each must be in all four bundles, with words). */
    static final Map<String, List<String>> PATHS = new LinkedHashMap<>();

    static {
        PATHS.put("signing: man refuses", List.of("signing_reason_wage", "signing_reason_far", "signing_reason_small_club",
                "signing_reason_haggled", "signing_reason_gentleman", "signing_reason_wants_wage", "signing_reason_sfa_ban",
                "signing_reason_engaged"));
        PATHS.put("signing: committee votes the wage down", List.of("signing_vote_no_body", "signing_vote_money_no_body",
                "signing_status_voted_down", "regs_of_voted_down_why"));
        PATHS.put("registrations: FA Council withholds consent", List.of("signing_council_why_second",
                "signing_council_why_spare"));
        PATHS.put("poaching: counter voted down", List.of("poach_counter_result_voted_down"));
        PATHS.put("better terms: raise voted down", List.of("terms_result_voted_down"));
        PATHS.put("trainer: wage voted down", List.of("training_trainer_result_voted_down"));
        PATHS.put("turn professional: he refuses", List.of("turnpro_refused_wage", "turnpro_refused_summer",
                "turnpro_refused_spirits", "turnpro_refused_place", "turnpro_refused_crowd", "turnpro_refused_elsewhere"));
        PATHS.put("motions: cannot be put", List.of("motion_no_committee", "motion_this_month", "motion_band_enough",
                "motion_no_paper", "motion_no_money", "motion_no_tie", "motion_week_booked", "motion_ground_none",
                "motion_ground_season", "motion_ground_building", "motion_ground_full", "motion_ground_loan_have",
                "motion_ground_loan_limit"));
        PATHS.put("motions: lost vote (by name)", List.of("motion_reason_close_fisted", "motion_reason_uneasy",
                "motion_reason_purse_thin", "motion_reason_the_ledger", "motion_minute_lost"));
        PATHS.put("friendlies: exhibition cannot be arranged", ExhibitionRefusals.keys());
        PATHS.put("friendlies: friendly cannot be arranged or is declined", FriendlyReasons.keys());
        PATHS.put("friendlies: counter-offer refused", List.of(FixtureOffers.REFUSED_PAY, FixtureOffers.REFUSED_TRAVEL,
                FixtureOffers.REFUSED_GROUND));
        PATHS.put("trials: cannot be offered", List.of("trial_none", "trial_taken", "trial_own_man"));
        PATHS.put("cup entry: club cannot enter or is cut", List.of("msg_cup_entry_cut", "msg_cup_entry_none"));
        PATHS.put("league: re-election rejected", List.of("msg_reelection_apply_why", "reelection_factor_record",
                "reelection_factor_gates", "reelection_factor_strength", "reelection_factor_money"));
        PATHS.put("jobs: application turned down", List.of("job_refused_standing", "job_refused_dismissed",
                "job_refused_match", "job_refused_filled"));
        PATHS.put("jobs: counter-offer refused", List.of("jobs_counter_why_salary", "jobs_counter_why_length"));
        PATHS.put("availability: why he is not in the side", AvailabilityReasons.keys());
    }

    /** the enum-driven tables: a new refusal in the enum cannot be added without its key. */
    private static final class ExhibitionRefusals {
        static List<String> keys() {
            List<String> out = new ArrayList<>();
            for (ExhibitionArranger.Refusal r : ExhibitionArranger.Refusal.values()) {
                if (r.key != null) {
                    out.add(r.key);
                }
            }
            return out;
        }
    }

    private static final class FriendlyReasons {
        static List<String> keys() {
            List<String> out = new ArrayList<>();
            for (FriendlyArranger.Reason r : FriendlyArranger.Reason.values()) {
                if (r.key != null) {
                    out.add(r.key);
                }
            }
            return out;
        }
    }

    private static final class AvailabilityReasons {
        static List<String> keys() {
            List<String> out = new ArrayList<>();
            for (Availability.Reason r : Availability.Reason.values()) {
                out.add(r.labelKey());
            }
            return out;
        }
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** a reason is words: not blank, not the key echoed back, at least three words */
    private static void assertWords(String what, String text) {
        assertNotNull(text, what);
        assertTrue(text.trim().split("\\s+").length >= 3, what + " reads as a bare word: '" + text + "'");
        assertFalse(text.contains("???") || text.contains("{"), what + " has an unresolved part: '" + text + "'");
    }

    @Test
    void everyRefusalPathHasItsReasonKeysInAllBundles() throws IOException {
        for (Map.Entry<String, List<String>> path : PATHS.entrySet()) {
            assertFalse(path.getValue().isEmpty(), path.getKey());
            for (String key : path.getValue()) {
                LanguageBundleKeysTest.assertKeyInAllBundles(key);
                assertFalse(text(key).equals(key), path.getKey() + ": " + key);
            }
        }
    }

    @Test
    void aManWhoRefusesTellsWhy() {
        Club preston = game.getCurrentClub();
        Club other = game.getAllClubs().stream().filter(c -> c != preston && !c.getPlayers().isEmpty()).findFirst()
                .orElseThrow();
        LocalDateTime now = game.getGameDate();
        int refused = 0;
        for (Player p : new ArrayList<>(other.getPlayers())) {
            Offer o = new Offer();
            o.setClub(preston.getId());
            o.setPlayer(p.getId());
            o.setKind("professional");
            o.setWeeklyPence(12);
            o.setRound(1);
            o.setMade(now);
            Signings.Answer a = Signings.decide(game, preston, o, p, now.toLocalDate(), Futtoboru.randomOf(application));
            if (!Offer.REFUSED.equals(a.status())) {
                continue;
            }
            refused++;
            assertNotNull(a.reason(), "a refusal without a reason");
            o.setStatus(Offer.REFUSED);
            o.setReason(a.reason());
            String status = Signings.status(o);
            assertTrue(status.contains(text(Signings.reasonKey(a.reason()))), status);
            assertWords("refused status", status);
        }
        assertTrue(refused > 0, "no refusal driven");
    }

    @Test
    void aWageVotedDownShowsItsReasonOnTheShortlistAndTheRegistrationsPage() {
        Club preston = game.getCurrentClub();
        assertTrue(game.getCandidates().size() > 1, "no candidates to offer to");
        Player p = game.getCandidates().get(0).getPlayer();
        Player q = game.getCandidates().get(1).getPlayer();
        Offer down = new Offer();
        down.setId(900001L);
        down.setClub(preston.getId());
        down.setPlayer(p.getId());
        down.setKind("professional");
        down.setWeeklyPence(900);
        down.setStatus(Offer.VOTED_DOWN);
        down.setMade(game.getGameDate());
        Offer refused = new Offer();
        refused.setId(900002L);
        refused.setClub(preston.getId());
        refused.setPlayer(q.getId());
        refused.setKind("professional");
        refused.setWeeklyPence(100);
        refused.setStatus(Offer.REFUSED);
        refused.setReason(Signings.REASON_WAGE);
        refused.setMade(game.getGameDate());
        game.getOffers().add(down);
        game.getOffers().add(refused);
        assertWords("voted down status", Signings.status(down));

        List<RegistrationsData.Row> rows = RegistrationsData.rows(game, preston, RegistrationsData.Section.OFFERS,
                game.getGameDate());
        int seen = 0;
        for (RegistrationsData.Row row : rows) {
            if (row.stateKey().equals("regs_of_voted_down") || row.stateKey().equals("regs_of_refused")) {
                seen++;
                assertNotNull(row.whyKey(), row.stateKey() + " row without a reason");
                String shown = LanguageModLoader.format(row.stateKey(), "-", "-", text(row.whyKey()));
                assertTrue(shown.contains(text(row.whyKey())), shown);
                assertWords("registrations row", shown);
            }
        }
        assertEquals(2, seen);
    }

    @Test
    void theFaCouncilRefusalLetterGivesTheReason() {
        Club preston = game.getCurrentClub();
        Club other = game.getAllClubs().stream().filter(c -> c != preston && !c.getPlayers().isEmpty()).findFirst()
                .orElseThrow();
        Player p = other.getPlayers().get(0);
        for (String why : List.of(Registrations.COUNCIL_WHY_SECOND, Registrations.COUNCIL_WHY_SPARE)) {
            int before = game.getAllMessages().size();
            Registrations.councilLetter(game, preston, other, p, why, game.getGameDate());
            Message m = game.getAllMessages().get(before);
            assertTrue(m.getPlainTextMessage().contains(text(why)), m.getPlainTextMessage());
        }
        int before = game.getAllMessages().size();
        Registrations.councilLetter(game, preston, other, p, null, game.getGameDate());
        assertFalse(game.getAllMessages().get(before).getPlainTextMessage().contains(text(Registrations.COUNCIL_WHY_SECOND)));
    }

    @Test
    void aCounterOfferTheClubRefusesSaysWhichTermWasTooMuch() {
        becomeJobSeeker();
        jobs.applyForJob(owner, opening("bolton-wanderers", manager));
        JobOffer offer = jobs.getPlayerOffers(owner).get(0);
        JobOffer greedy = jobs.submitCounterOffer(offer, offer.getSalary().multiply(new BigDecimal("3")),
                offer.getContractLengthMonths());
        assertEquals(OfferStatus.REJECTED, greedy.getStatus());
        assertEquals("jobs_counter_why_salary", jobs.lastCounterWhy());
        assertWords("counter refused", LanguageModLoader.format("jobs_counter_rejected_text", "terms",
                text(jobs.lastCounterWhy())));
        JobOffer longer = jobs.submitCounterOffer(offer, offer.getSalary(), 240);
        if (offer.getNegotiationRound() <= JobConstants.MAX_NEGOTIATION_ROUNDS && longer != null
                && longer.getStatus() == OfferStatus.REJECTED) {
            assertEquals("jobs_counter_why_length", jobs.lastCounterWhy());
        }
    }

    private List<Message> refusalLetters() {
        return game.getAllMessages().stream().filter(m -> JobManager.MSG_REFUSED_STANDING.equals(m.getMessageType()))
                .collect(Collectors.toList());
    }

    @Test
    void aJobApplicationTurnedDownIsAnsweredWithALetterAndItsReason() {
        becomeJobSeeker();
        owner.setReputation(50);
        // want of standing
        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        CommitteeManager.ensure(game, bolton, Futtoboru.randomOf(application)).setStanding("leading");
        JobApplication a = jobs.applyForJob(owner, opening("bolton-wanderers", manager));
        assertEquals(ApplicationStatus.REJECTED, a.getStatus());
        assertEquals(1, refusalLetters().size());
        assertTrue(refusalLetters().get(0).getPlainTextMessage().contains("standing"));

        // a secretary the committee dismissed is not taken back
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        CommitteeManager.ensure(game, derby, Futtoboru.randomOf(application)).setStanding("small");
        derby.getCommittee().getDismissedIds().add(owner.getId());
        JobApplication d = jobs.applyForJob(owner, opening("derby-county", manager));
        assertEquals(ApplicationStatus.REJECTED, d.getStatus());
        assertEquals(2, refusalLetters().size(), "a dismissed man's refusal was silent");
        assertEquals(LanguageModLoader.format("job_refused_dismissed", derby.getName()),
                refusalLetters().get(1).getPlainTextMessage());
    }

    @Test
    void everyWhyNotKeyAClubCanMeetResolvesToWords() throws IOException {
        Club preston = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        LocalDate day = now.toLocalDate();
        List<String> keys = new ArrayList<>();
        for (Player p : new ArrayList<>(preston.getPlayers())) {
            keys.add(BetterTerms.whyNot(preston, p, day));
            keys.add(OpenToOffers.whyNot(preston, p));
            keys.add(MidSeasonRelease.whyNot(preston, p));
            keys.add(TurnProfessional.whyNot(game, preston, p, day));
            keys.add(Words.whyNot(game, preston, p, now));
            keys.add(Words.whyNotPromise(game, preston, p, now));
            keys.add(TrialDays.whyNot(game, preston, p, now));
            keys.add(Signings.whyNot(game, preston, p, day)); // WHYNOT: own man -> already ours
        }
        // a man who is not ours is refused on every page with a reason too
        Player stranger = game.getAllClubs().stream().filter(c -> c != preston && !c.getPlayers().isEmpty())
                .map(c -> c.getPlayers().get(0)).findFirst().orElseThrow();
        keys.add(BetterTerms.whyNot(preston, stranger, day));
        keys.add(OpenToOffers.whyNot(preston, stranger));
        keys.add(MidSeasonRelease.whyNot(preston, stranger));
        keys.add(TurnProfessional.whyNot(game, preston, stranger, day));
        keys.add(TrialDays.whyNot(game, preston, stranger, now));
        keys.add(Signings.whyNot(game, preston, stranger, day)); // WHYNOT: another club's registered man
        int refusals = 0;
        for (String key : keys) {
            if (key != null) {
                refusals++;
                LanguageBundleKeysTest.assertKeyInAllBundles(key);
                assertWords(key, text(key));
            }
        }
        assertTrue(refusals > 0, "no refusal driven");
    }

    @Test
    void aMotionThatCannotBePutSaysWhy() throws IOException {
        Club preston = game.getCurrentClub();
        CommitteeManager.ensure(game, preston, Futtoboru.randomOf(application));
        preston.getCommittee().getMotions().clear();
        preston.setClubBalance(BigDecimal.ZERO);
        LocalDateTime now = game.getGameDate();
        for (String kind : List.of(com.rndmodgames.futtoboru.data.CommitteeMotion.WAGE_BAND,
                com.rndmodgames.futtoboru.data.CommitteeMotion.ADVERT,
                com.rndmodgames.futtoboru.data.CommitteeMotion.WEEK_AWAY)) {
            String why = Motions.whyNot(game, preston, kind, now);
            if (why != null) {
                LanguageBundleKeysTest.assertKeyInAllBundles(why);
                assertWords(why, text(why));
            }
        }
        assertTrue(Motions.put(game, preston, com.rndmodgames.futtoboru.data.CommitteeMotion.WAGE_BAND, now,
                Futtoboru.randomOf(application)) != null);
        String second = Motions.whyNot(game, preston, com.rndmodgames.futtoboru.data.CommitteeMotion.ADVERT,
                now.plusDays(3));
        assertEquals("motion_this_month", second);
        assertWords(second, text(second));
    }

    @Test
    void theTrainerVoteTextNamesTheBand() {
        String shown = LanguageModLoader.format("training_trainer_result_voted_down", 1, 4, "40s");
        assertTrue(shown.contains("40s"), shown);
        assertWords("trainer voted down", shown);
    }
}
