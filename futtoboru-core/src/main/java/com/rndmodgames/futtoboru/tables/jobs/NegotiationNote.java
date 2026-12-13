package com.rndmodgames.futtoboru.tables.jobs;

import java.math.BigDecimal;

import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-28: what the job negotiation page says about the terms in the fields: the club's view and his own as a word with
 * stars (D46), and the consequence note under the primary button. The verdict is {@link JobManager#counterRefusal},
 * the very rule the button runs, so the note and the answer cannot disagree. Reads only, no draw. The bands are
 * placeholders (D30), cut on the club's own tolerance.
 */
public final class NegotiationNote {

    private static final String[] CLUB_WORDS = { "uxp28_job_club_view_1", "uxp28_job_club_view_2", "uxp28_job_club_view_3",
            "uxp28_job_club_view_4", "uxp28_job_club_view_5" };
    private static final String[] OWN_WORDS = { "uxp28_job_own_view_1", "uxp28_job_own_view_2", "uxp28_job_own_view_3",
            "uxp28_job_own_view_4", "uxp28_job_own_view_5" };

    private NegotiationNote() {
    }

    /** @return 1..5: how gladly the club takes this pay against the one it advertised (5 = at or under it) */
    public static int clubStars(BigDecimal advertised, BigDecimal salary) {
        double r = ratio(advertised, salary);
        double tol = JobConstants.AI_NEGOTIATION_TOLERANCE;
        return r <= 1.0 ? 5 : r <= 1.0 + tol / 2 ? 4 : r <= 1.0 + tol ? 3 : r <= 1.0 + tol * 2 ? 2 : 1;
    }

    /** @return 1..5: how well this pay rewards him against the advertised one (1 = well under it) */
    public static int ownStars(BigDecimal advertised, BigDecimal salary) {
        double r = ratio(advertised, salary);
        double tol = JobConstants.AI_NEGOTIATION_TOLERANCE;
        return r < 1.0 - tol ? 1 : r < 1.0 ? 2 : r < 1.0 + tol / 2 ? 3 : r < 1.0 + tol ? 4 : 5;
    }

    private static double ratio(BigDecimal advertised, BigDecimal salary) {
        if (advertised == null || advertised.signum() <= 0 || salary == null) {
            return 1.0;
        }
        return salary.divide(advertised, 4, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** The club's view of these terms: a word and its stars. */
    public static String clubView(BigDecimal advertised, BigDecimal salary) {
        int s = clubStars(advertised, salary);
        return PerceptionStars.withText(LanguageModLoader.getValue(CLUB_WORDS[s - 1]), PerceptionStars.whole(s));
    }

    /** His own view of these terms: a word and its stars. */
    public static String ownView(BigDecimal advertised, BigDecimal salary) {
        int s = ownStars(advertised, salary);
        return PerceptionStars.withText(LanguageModLoader.getValue(OWN_WORDS[s - 1]), PerceptionStars.whole(s));
    }

    /**
     * The consequence note of "Offer these terms": the club takes them (and what he is then paid), or refuses and why,
     * with the rounds that would be left.
     */
    public static String note(JobOpening opening, JobOffer offer, BigDecimal salary, int months) {
        String refusal = JobManager.counterRefusal(JobManager.advertisedSalary(opening, offer),
                JobManager.advertisedLength(opening, offer), salary, months);
        if (refusal == null) {
            return LanguageModLoader.format("uxp28_job_note_take", Money.format(salary), months);
        }
        int left = Math.max(0, JobConstants.MAX_NEGOTIATION_ROUNDS - offer.getNegotiationRound() - 1);
        return LanguageModLoader.format("uxp28_job_note_refuse", LanguageModLoader.getValue(refusal), left);
    }
}
