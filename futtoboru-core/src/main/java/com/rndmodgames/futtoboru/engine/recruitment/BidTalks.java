package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Iterator;

import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SIGN-FIX-03/04: the player's talks with other clubs over a man, in the save ({@link BidTalk}): the bid form's figure
 * and the seller's answers, then, once a fee is agreed, the personal terms still owed ({@link OpenBid#terms}). Also
 * the one "waiting for an answer" line every screen shows beside the man.
 */
public final class BidTalks {

    /** days the secretary has to put terms to a man whose club agreed the fee (placeholder, D30) */
    public static final int TERMS_DAYS = 7;

    private BidTalks() {
    }

    /** @return the talks of {@code buyer} over {@code man}, or null */
    public static BidTalk find(SaveGame game, Club buyer, Player man) {
        if (game == null || buyer == null || man == null || buyer.getId() == null || man.getId() == null) {
            return null;
        }
        for (BidTalk t : game.getBidTalks()) {
            if (buyer.getId().equals(t.getBuyer()) && man.getId().equals(t.getMan())) {
                return t;
            }
        }
        return null;
    }

    /** @return the talks of {@code buyer} over {@code man}, made when there are none */
    public static BidTalk of(SaveGame game, Club buyer, Player man) {
        BidTalk t = find(game, buyer, man);
        if (t == null) {
            t = new BidTalk(buyer.getId(), man.getId());
            game.getBidTalks().add(t);
        }
        return t;
    }

    /** @return the talks while his club's fee is agreed and his terms are owed, else null */
    public static BidTalk agreed(SaveGame game, Club buyer, Player man) {
        BidTalk t = find(game, buyer, man);
        return t != null && t.awaitsTerms() ? t : null;
    }

    /** @return true when any club of the player's has a fee agreed for {@code man} and owes him terms */
    public static boolean owesTerms(SaveGame game, Long man) {
        if (game == null || man == null) {
            return false;
        }
        for (BidTalk t : game.getBidTalks()) {
            if (man.equals(t.getMan()) && t.awaitsTerms()) {
                return true;
            }
        }
        return false;
    }

    /** the fee is agreed: the terms with the man are owed until {@link #TERMS_DAYS} days on */
    static void agree(SaveGame game, Club buyer, Player man, int fee, LocalDateTime now) {
        BidTalk t = of(game, buyer, man);
        t.setFee(fee);
        t.setDone(false);
        t.setWalked(false);
        t.setRound(0);
        t.setAskedPence(null);
        t.setWagePence(null);
        t.setTermsAnswer(null);
        t.setTermsDue(now.toLocalDate().plusDays(TERMS_DAYS).atStartOfDay());
    }

    /** @return the one line saying a bid or terms wait for an answer and when it is due, or null (words, D46) */
    public static String pendingLine(SaveGame game, Club club, Player man) {
        if (game == null || club == null || man == null || !Shortlists.isHuman(game, club)) {
            return null;
        }
        BidTalk t = agreed(game, club, man);
        if (t != null && t.getTermsDue() != null) {
            return LanguageModLoader.format("signfix_pending_terms", GameFormat.mediumDate(t.getTermsDue().toLocalDate()));
        }
        Offer o = Signings.openOffer(game, club.getId(), man.getId());
        if (o != null && Offer.SENT.equals(o.getStatus()) && o.getDue() != null) {
            return LanguageModLoader.format("signfix_pending_offer", GameFormat.mediumDate(o.getDue().toLocalDate()));
        }
        return null;
    }

    /** the day: a fee agreement whose terms were not put by its day lapses (no money moved), with a letter */
    public static void daily(SaveGame game, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        for (Iterator<BidTalk> it = game.getBidTalks().iterator(); it.hasNext();) {
            BidTalk t = it.next();
            if (!t.awaitsTerms() || t.getTermsDue() == null || !t.getTermsDue().toLocalDate().isBefore(today)) {
                continue;
            }
            it.remove();
            Club buyer = game.getClubById(t.getBuyer());
            Player man = Shortlists.man(game, t.getMan());
            if (buyer != null && man != null && Shortlists.isHuman(game, buyer)) {
                String name = CandidateSources.name(man.getPerson());
                Signings.postAbout(game, buyer, now, Poaching.MSG_OUTCOME,
                        LanguageModLoader.format("signfix_title_lapsed", name),
                        LanguageModLoader.format("signfix_lapsed", name), man, null);
            }
        }
    }
}
