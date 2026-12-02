package com.rndmodgames.futtoboru.engine.temporal;

import java.time.LocalDate;
import java.util.Iterator;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FC-01a: fixture offers by letter. A club writes to another with a date, a ground and terms (a guarantee or a
 * share of the gate for the visitors). One function, {@link #send}, makes every offer, the player's club or an AI
 * club as sender or recipient (D31); {@link FriendlyArranger#settle} answers it, the manager from the inbox, an AI
 * club by {@link #aiAccepts}. The terms are drawn from {@code fork("fixture-offer:<club>:<day>")} so the other
 * streams do not move. The jitter around the visitors' own figures is a placeholder (D30).
 */
public final class FixtureOffers {

    /** Offers kept on record once answered; the oldest go first. */
    static final int KEEP_ANSWERED = 40;
    /** The terms offered are the visitors' figures times a factor between these (placeholder, D30). */
    static final double JITTER_LOW = 0.8;
    static final double JITTER_SPAN = 0.4;

    private FixtureOffers() {
    }

    /** The stream name of the offer {@code from} makes for {@code day}. */
    public static String streamName(Club from, LocalDate day) {
        return "fixture-offer:" + from.getId() + ":" + day;
    }

    /** The terms the visitors ask on {@code day}: their economy's figures, moved by a seeded factor. */
    public static FriendlyTerms termsFor(SaveGame game, Club visitor, LocalDate day, RandomSource random) {
        var economy = ClubEconomies.of(game, visitor, day);
        int guarantee = (int) Math.round(economy.getFriendlyGuarantee() * (JITTER_LOW + JITTER_SPAN * random.nextDouble()));
        int share = (int) Math.round(economy.getFriendlyGateShare() * 100
                * (JITTER_LOW + JITTER_SPAN * random.nextDouble()));
        return new FriendlyTerms(Math.max(0, guarantee), Math.max(0, share));
    }

    /**
     * Writes the offer: a friendly for {@code day} proposed by {@code from} to {@code to}, with terms and an offer
     * record, in the sender's proposed list. {@code fromHome} is the ground. The letter is the caller's.
     */
    public static Match send(SaveGame game, RandomSource root, Club from, Club to, LocalDate day, boolean fromHome) {
        Club visitor = fromHome ? to : from;
        FriendlyTerms terms = termsFor(game, visitor, day, root.fork(streamName(from, day)));
        Match match = new Match();
        match.setId(game.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(fromHome ? from.getId() : to.getId());
        match.setAwayClubId(fromHome ? to.getId() : from.getId());
        match.setProposeDateTime(game.getGameDate());
        match.setMatchDateTime(day.atTime(FriendlyArranger.KICK_OFF_HOUR, 0));
        match.setIsProposed(true);
        match.setIsAccepted(false);
        match.setFriendlyTerms(terms);
        GateBook.fix(game, match); // FC-01c: the forecast, fixed at the offer
        from.getProposedMatches().add(match);
        FixtureOffer offer = new FixtureOffer();
        offer.setMatchId(match.getId());
        offer.setFromClubId(from.getId());
        offer.setToClubId(to.getId());
        offer.setTerms(terms);
        offer.setSent(game.getGameDate());
        LocalDate by = ReplyMarks.invitationReplyBy(match.getMatchDateTime());
        offer.setAnswerBy(by == null ? null : by.atTime(23, 59, 59));
        game.getFixtureOffers().add(offer);
        Log.info(Log.ENGINE_SCHEDULING, "FixtureOffers", from.getName() + " offer " + to.getName() + " a friendly on "
                + day + (fromHome ? " at their ground" : " at yours") + ", " + describe(terms));
        return match;
    }

    /**
     * An AI club's answer to an offer (placeholder rule, D30): it takes any offer for a day it is free; the
     * counter-offers of FC-01b will refuse a greedy one.
     */
    public static boolean aiAccepts(Club recipient, Match match) {
        return !FriendlyArranger.hasMatchOn(recipient, match.getMatchDateTime().toLocalDate(), match);
    }

    /** The offer of {@code matchId}, or null. */
    public static FixtureOffer of(SaveGame game, Long matchId) {
        for (FixtureOffer o : game.getFixtureOffers()) {
            if (o != null && matchId != null && matchId.equals(o.getMatchId())) {
                return o;
            }
        }
        return null;
    }

    /** Ends the offer of {@code matchId} with {@code status} (accepted, declined or lapsed) and trims old records. */
    public static void close(SaveGame game, Long matchId, String status) {
        FixtureOffer o = of(game, matchId);
        if (o != null && o.isOpen()) {
            o.setStatus(status);
        }
        int answered = 0;
        for (FixtureOffer x : game.getFixtureOffers()) {
            if (!x.isOpen()) {
                answered++;
            }
        }
        for (Iterator<FixtureOffer> it = game.getFixtureOffers().iterator(); it.hasNext() && answered > KEEP_ANSWERED;) {
            if (!it.next().isOpen()) {
                it.remove();
                answered--;
            }
        }
    }

    /** Marks as lapsed every open offer whose last day of answer is before {@code today}. */
    public static int lapse(SaveGame game, LocalDate today) {
        int n = 0;
        for (FixtureOffer o : game.getFixtureOffers()) {
            if (o.isOpen() && o.getAnswerBy() != null && today.isAfter(o.getAnswerBy().toLocalDate())) {
                o.setStatus(FixtureOffer.LAPSED);
                n++;
            }
        }
        return n;
    }

    /** The terms as text, from the language bundle ("a guarantee of £5.00"). */
    public static String describe(FriendlyTerms terms) {
        if (terms == null) {
            return "";
        }
        String guarantee = Money.format(terms.guaranteePounds());
        if (terms.getSharePercent() <= 0) {
            return FriendlyArranger.fill(LanguageModLoader.getValue("fixture_offer_terms_guarantee"), guarantee);
        }
        if (terms.getGuaranteeShillings() <= 0) {
            return FriendlyArranger.fill(LanguageModLoader.getValue("fixture_offer_terms_share"),
                    terms.getSharePercent());
        }
        return FriendlyArranger.fill(LanguageModLoader.getValue("fixture_offer_terms_both"), guarantee,
                terms.getSharePercent());
    }
}
