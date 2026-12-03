package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.data.recruitment.WatchTrip;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REC-READ (D57 Q-G5): the recruitment flow read as steps: 1 find him (Candidates, Add), 2 have him watched (a man
 * sent, or a trial day), 3 try him in a friendly, 4 make an offer. Each man's line says why he is listed and what the
 * next step is. Reads only: no draw, nothing stored; AI clubs are untouched (they never see this).
 */
public final class RecruitmentSteps {

    /** the four steps, in order */
    public static final int FIND = 1;
    public static final int WATCH = 2;
    public static final int TRIAL = 3;
    public static final int OFFER = 4;
    public static final int STEPS = 4;

    private RecruitmentSteps() {
    }

    /**
     * What the club knows of a man: on its shortlist, a man on his way to watch him, watched already (a whole match by
     * one of ours, or a trial day), a trial in a friendly open or played, and the status of the last offer (null for
     * none).
     */
    public record State(boolean listed, boolean watching, boolean watched, boolean trialOpen, boolean trialled,
            String offerStatus) {
    }

    /** The step he is at (1..4) and the bundle key of what to do next. */
    public record Next(int step, String key) {
    }

    /** @return where the man stands and what to do next */
    public static Next next(State s) {
        if (!s.listed()) {
            return new Next(FIND, "rec_read_next_add");
        }
        String offer = s.offerStatus();
        if (offer != null) {
            switch (offer) {
                case Offer.SENT:
                    return new Next(OFFER, "rec_read_next_wait_offer");
                case Offer.ACCEPTED:
                    return new Next(OFFER, "rec_read_next_signed");
                case Offer.ASKED:
                    return new Next(OFFER, "rec_read_next_asked");
                case Offer.VOTED_DOWN:
                    return new Next(OFFER, "rec_read_next_voted_down");
                case Offer.REFUSED:
                    return new Next(OFFER, "rec_read_next_refused");
                default:
                    break; // withdrawn: as if never offered
            }
        }
        if (s.trialOpen()) {
            return new Next(TRIAL, "rec_read_next_wait_trial");
        }
        if (s.trialled()) {
            return new Next(OFFER, "rec_read_next_offer");
        }
        if (s.watching()) {
            return new Next(WATCH, "rec_read_next_wait_watch");
        }
        if (s.watched()) {
            return new Next(TRIAL, "rec_read_next_trial");
        }
        return new Next(WATCH, "rec_read_next_watch");
    }

    /** @return the bundle key of why a shortlisted man is there, by how he came */
    public static String whyListedKey(String source) {
        if (source == null) {
            return "rec_read_why_own";
        }
        switch (source) {
            case ShortlistEntry.LETTER:
                return "rec_read_why_letter";
            case ShortlistEntry.ADVERT:
                return "rec_read_why_advert";
            case ShortlistEntry.TIP:
                return "rec_read_why_tip";
            case ShortlistEntry.AGENT:
                return "rec_read_why_agent";
            case ShortlistEntry.RELEASED:
                return "rec_read_why_released";
            case ShortlistEntry.LOCAL:
                return "rec_read_why_local";
            default:
                return "rec_read_why_own";
        }
    }

    /** @return the bundle key of why a man is among the Candidates: our pick, the committee's man, a tip or the pool */
    public static String whyCandidateKey(boolean recommended, boolean favoured, boolean tipped) {
        return recommended ? "rec_read_why_recommended" : favoured ? "rec_read_why_favoured"
                : tipped ? "rec_read_why_tipped" : "rec_read_why_pool";
    }

    /** @return the state of this club's dealings with the man, read from the save */
    public static State state(SaveGame save, Club club, Player man, boolean listed, LocalDateTime today) {
        if (save == null || club == null || man == null || man.getId() == null) {
            return new State(listed, false, false, false, false, null);
        }
        boolean watching = com.rndmodgames.futtoboru.engine.recruitment.WatchTrips.pending(save, club.getId(),
                man.getId()) != null;
        boolean watched = false;
        for (WatchTrip t : save.getWatchTrips()) {
            if (t.isDone() && club.getId().equals(t.getClub()) && man.getId().equals(t.getPlayer())) {
                watched = true;
            }
        }
        TrialDay day = TrialDays.latest(save, club.getId(), man.getId());
        watched |= day != null;
        boolean trialOpen = Trials.open(save, club.getId(), man.getId()) != null;
        Trial last = Trials.latest(save, club.getId(), man.getId());
        boolean trialled = last != null && last.isPlayed();
        Offer offer = Signings.lastOffer(save, club.getId(), man.getId());
        return new State(listed, watching, watched, trialOpen, trialled, offer != null ? offer.getStatus() : null);
    }

    /** "Step 2 of 4. Next: have him watched." */
    public static String line(Next n) {
        return LanguageModLoader.format("rec_read_step", n.step(), STEPS, LanguageModLoader.getValue(n.key()));
    }

    /** "He wrote asking for a trial. Step 2 of 4. Next: ..." */
    public static String line(String whyKey, Next n) {
        return LanguageModLoader.getValue(whyKey) + " " + line(n);
    }
}
