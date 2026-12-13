package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.recruitment.FairOffer;
import com.rndmodgames.futtoboru.engine.recruitment.Pase;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-31: what the signing negotiation page says about the terms in the form: the man's view and the club's view as a
 * word with stars (D46), the consequence note under "Offer these terms", and the era's form of the deal. The man's view
 * and the note are {@link FairOffer#termsRead}, the band of the very rule
 * {@link com.rndmodgames.futtoboru.engine.recruitment.Signings#decide} answers by (his two ends of wants), so the note
 * and the answer cannot disagree; the club's view is the committee's own preview of the wage
 * ({@link TermsReadout#risk}) and the means the vote reads ({@link NegotiationView#means}). Reads only, no draw. The
 * words are placeholders (D30).
 */
public final class SigningNote {

    /** the club's view: its stars, and the why line under them */
    public record ClubRead(int stars, String why) {
    }

    private SigningNote() {
    }

    /** @return 1..5: how he takes these terms (the band's stars: 5 = whatever he wants) */
    public static int manStars(FairOffer.Read read) {
        return Math.max(1, Math.min(5, read.odds().halves() / 2));
    }

    /** @return the man's view of the terms: a word and its stars */
    public static String manView(FairOffer.Read read) {
        int s = manStars(read);
        return PerceptionStars.withText(LanguageModLoader.getValue(MAN_VIEW[s - 1]), PerceptionStars.whole(s));
    }

    /* Keys named in full, one per star, so LanguageBundleKeysTest can check them. */
    private static final String[] MAN_VIEW = {
        "uxp31_man_view_1", "uxp31_man_view_2", "uxp31_man_view_3", "uxp31_man_view_4", "uxp31_man_view_5"
    };
    private static final String[] CLUB_VIEW = {
        "uxp31_club_view_1", "uxp31_club_view_2", "uxp31_club_view_3", "uxp31_club_view_4", "uxp31_club_view_5"
    };

    private static String noteKey(FairOffer.Odds odds) {
        switch (odds) {
            case SURE: return "uxp31_note_sure";
            case LIKELY: return "uxp31_note_likely";
            case UNLIKELY: return "uxp31_note_unlikely";
            case REFUSE: return "uxp31_note_refuse";
            default: return "uxp31_note_close";
        }
    }

    /** @return his club's (the buyer's committee) view of these terms: stars and why */
    public static ClubRead clubRead(SaveGame save, Club club, Offer draft) {
        NegotiationView.Means m = NegotiationView.means(save, club, draft.isPaid() ? draft.getWeeklyPence() : 0);
        int means = m == null ? 5 : "negotiation_means_beyond".equals(m.key()) ? 1 : "negotiation_means_tight".equals(m.key()) ? 3 : 5;
        if (!draft.isPaid()) {
            return new ClubRead(means, LanguageModLoader.getValue(means == 5 ? "uxp31_club_why_amateur" : "uxp31_club_why_amateur_tight"));
        }
        int vote = Math.max(1, TermsReadout.risk(Committee.previewSigning(save, club, Shortlists.pounds(draft.getWeeklyPence())))
                .halves() / 2);
        int stars = Math.min(vote, means);
        String reason = NegotiationView.voteReasonKey(save, club, draft.getWeeklyPence());
        String why = reason != null
                ? LanguageModLoader.format(reason, BookMoney.careerText(Committee.bandWeekly(club)))
                : LanguageModLoader.getValue(stars >= 4 ? "uxp31_club_why_fine" : "uxp31_club_why_tight");
        return new ClubRead(stars, why);
    }

    /** @return the club's view as a word and its stars */
    public static String clubView(ClubRead read) {
        return PerceptionStars.withText(LanguageModLoader.getValue(CLUB_VIEW[Math.max(1, Math.min(5, read.stars())) - 1]),
                PerceptionStars.whole(read.stars()));
    }

    /** @return the consequence note of "Offer these terms": his likely answer, and the club's vote when it is in doubt */
    public static String note(String name, FairOffer.Read read, ClubRead club) {
        String text = LanguageModLoader.format(noteKey(read.odds()), name);
        if (club.stars() <= 2) {
            text += " " + LanguageModLoader.getValue("uxp31_note_vote");
        }
        return text;
    }

    /**
     * @return the language key of the era's form of the deal, read from the dated per-country rules: an amateur
     *         registration where no professional may be signed, a pase where the seller's market holds its men by it,
     *         a contract with a fee for a man held by a club, a contract with a registration for a free man
     */
    public static String eraFormKey(SaveGame save, Club buyer, Club seller, LocalDate day) {
        if (!Registrations.professionalsAllowed(save, buyer, day)) {
            return "uxp31_form_amateur";
        }
        if (seller != null) {
            return Pase.holds(save, seller, day) ? "uxp31_form_pase" : "uxp31_form_fee";
        }
        return "uxp31_form_free";
    }

    /** @return the era's form, in words, with the wait before he may play (when the rules set one) */
    public static String eraForm(SaveGame save, Club buyer, Club seller, LocalDate day) {
        String text = LanguageModLoader.getValue(eraFormKey(save, buyer, seller, day));
        int wait = Registrations.professionalsAllowed(save, buyer, day) ? Registrations.newcomerWaitDays(save, buyer, day) : 0;
        return wait > 0 ? text + " " + LanguageModLoader.format("uxp31_form_wait", Integer.toString(wait)) : text;
    }
}
