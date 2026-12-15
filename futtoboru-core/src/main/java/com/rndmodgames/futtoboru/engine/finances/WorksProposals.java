package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECO-ARG-B (D41): the socios' wish to put a month's surplus into the stands, the sede and the sports sections
 * ({@link MemberClubs#works}). An AI club spends it by the rule; the player's club gets a letter and nothing is spent
 * without his word: accept, a smaller sum (half), or keep it in the bank, which the socios take amiss (placeholder).
 * An offer left unanswered lapses at the next month's close as a refusal without the grumble.
 */
public final class WorksProposals {

    public static final String MSG_WORKS = "SOCIOS_WORKS";
    public static final String ACCEPT = "accept";
    public static final String SMALLER = "smaller";
    public static final String KEEP = "keep";
    /** mood the socios lose when the secretary keeps the surplus in the bank (placeholder, D30) */
    public static final int KEEP_MOOD = -2;

    private WorksProposals() {
    }

    /** Books the works at once (an AI club): off the balance, as an other-expenses record. */
    static void spend(Club club, BigDecimal booked, LocalDateTime now) {
        Shortlists.pay(club, booked, now, ClubExpenses::setOtherExpenses);
    }

    /** Puts the proposal to the player's club: the offer is held and a letter written. */
    static void propose(Club club, BigDecimal offer, LocalDateTime now, MessageManager messages) {
        ClubMembership m = club.getMembership();
        Message letter = new Message();
        letter.setCategory(MessageCategory.LEAGUE);
        letter.setMessageType(MSG_WORKS);
        letter.setPriority(MessagePriority.NORMAL);
        // FIX-JUJ-B (JUJ-02): MessageManager drops a letter whose type and title repeat, so the club's second and every
        // later works letter vanished and its offer pointed at no letter; the month makes each title its own
        letter.setTitle(LanguageModLoader.format("works_title", club.getName()) + " ("
                + now.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale.ENGLISH)) + ")");
        letter.setPlainTextMessage(LanguageModLoader.format("works_body", BookMoney.text(club, offer),
                BookMoney.text(club, offer.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP)))
                + "\n" + LanguageModLoader.getValue("works_why"));
        letter.setMessageTime(now);
        letter.setIsRead(false);
        letter.setIsDeleted(false);
        letter.setActionData(club.getId());
        if (messages != null) {
            messages.deliverMessage(letter);
        }
        m.setWorksOffer(offer, letter.getId() != null ? letter.getId() : -1L);
    }

    /** An unanswered offer lapses: the money stays in the bank. */
    static void lapse(Club club) {
        ClubMembership m = club.getMembership();
        if (m != null) {
            m.setWorksOffer(null, null);
        }
    }

    /**
     * The secretary's answer to the open offer.
     *
     * @param choice {@link #ACCEPT} (the whole sum), {@link #SMALLER} (half) or {@link #KEEP}
     * @return the money spent (zero when none), or null when there was no open offer
     */
    public static BigDecimal answer(Club club, String choice, LocalDateTime now) {
        ClubMembership m = club != null ? club.getMembership() : null;
        if (m == null || m.getWorksOffer() == null) {
            return null;
        }
        BigDecimal offer = m.getWorksOffer();
        m.setWorksOffer(null, null);
        BigDecimal paid = ACCEPT.equals(choice) ? offer
                : SMALLER.equals(choice) ? offer.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        paid = paid.min(club.getClubBalance() != null ? club.getClubBalance().max(BigDecimal.ZERO) : BigDecimal.ZERO);
        if (paid.signum() > 0) {
            spend(club, paid, now);
            m.setDividendBase(club.getClubBalance());
        } else if (KEEP.equals(choice)) {
            SupportersMood s = Supporters.of(club);
            s.setMood(Math.max(0, Math.min(100, s.getMood() + KEEP_MOOD)));
        }
        return paid;
    }

    /** @return the club a works letter came to, or null */
    public static Club ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_WORKS.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return true once the letter's offer is answered or lapsed */
    public static boolean answered(SaveGame game, Message letter) {
        Club club = ofLetter(game, letter);
        ClubMembership m = club != null ? club.getMembership() : null;
        return m == null || m.getWorksOffer() == null || letter.getId() == null
                || !letter.getId().equals(m.getWorksLetter());
    }

    /** @return the offer's sum for the buttons' notes, in the club's money */
    public static String sum(Club club, BigDecimal money) {
        return BookMoney.text(club, money);
    }
}
