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

    /** FC-01b (placeholders, D30): a counter asks this much more or less than the offer. */
    static final double ASK_MORE = 1.2;
    static final double ASK_LESS = 0.8;
    /** The visitors' own figure times these is the fair range of a counter. */
    static final double FAIR_HIGH = 1.3;
    static final double FAIR_LOW = 0.7;
    /** The chance a club gives up its ground when asked to. */
    static final double GROUND_CHANCE = 0.4;
    /** An AI club counters an offer more than this far under (or over, as host) its figure. */
    static final double AI_PICKY = 0.9;

    public static final String REFUSED_PAY = "fixture_counter_refused_pay";
    public static final String REFUSED_TRAVEL = "fixture_counter_refused_travel";
    public static final String REFUSED_GROUND = "fixture_counter_refused_ground";

    private FixtureOffers() {
    }

    /** The stream name of the offer {@code from} makes for {@code day}. */
    public static String streamName(Club from, LocalDate day) {
        return "fixture-offer:" + from.getId() + ":" + day;
    }

    /** The terms the visitors ask on {@code day}: their economy's figures, moved by a seeded factor. */
    public static FriendlyTerms termsFor(SaveGame game, Club visitor, LocalDate day, RandomSource random) {
        return termsFor(game, visitor, null, day, random);
    }

    /** ECO65-PH3: as above at the ground of {@code home} (null = the visitors' figure alone) */
    public static FriendlyTerms termsFor(SaveGame game, Club visitor, Club home, LocalDate day, RandomSource random) {
        var economy = ClubEconomies.of(game, visitor, day);
        int guarantee = (int) Math.round(economy.guaranteeAt(home, visitor) * (JITTER_LOW + JITTER_SPAN * random.nextDouble()));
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
        FriendlyTerms terms = termsFor(game, visitor, fromHome ? from : to, day, root.fork(streamName(from, day)));
        Match match = new Match();
        match.setId(game.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(fromHome ? from.getId() : to.getId());
        match.setAwayClubId(fromHome ? to.getId() : from.getId());
        match.setProposeDateTime(game.getGameDate());
        // ECO-14: AI offers light a weekday friendly the same way; POL-KICKOFF-LIGHT (D31): an afternoon one is set
        // at the time with the best gate whose light should hold
        match.setMatchDateTime(com.rndmodgames.futtoboru.engine.grounds.KickOffLight.aiKickOff(atmosphere(),
                fromHome ? from : to, day));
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

    /** POL-KICKOFF-LIGHT: the darkness law's table of the loaded data; null without a database (no law known). */
    static com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra atmosphere() {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        return db != null && db.getGameData() != null ? db.getGameData().atmosphere() : null;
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

    /** True when the recipient may still send the one counter of the open offer of {@code matchId}. */
    public static boolean canCounter(SaveGame game, Long matchId) {
        FixtureOffer o = of(game, matchId);
        return o != null && o.isOpen() && o.getCounterState() == null;
    }

    /** True while a counter waits for the sender's answer. */
    public static boolean counterPending(SaveGame game, Long matchId) {
        FixtureOffer o = of(game, matchId);
        return o != null && o.isOpen() && o.isCounterPending();
    }

    /** True when {@code asker} is the visiting club of {@code match}. */
    public static boolean isVisitor(Match match, Club asker) {
        return asker != null && asker.getId() != null && asker.getId().equals(match.getAwayClubId());
    }

    /** The terms {@code asker} asks in a plain counter: better for the asker than the offer by one step. */
    public static FriendlyTerms askTerms(Match match, Club asker) {
        FriendlyTerms t = match.getFriendlyTerms() != null ? match.getFriendlyTerms() : new FriendlyTerms(0, 0);
        double f = isVisitor(match, asker) ? ASK_MORE : ASK_LESS;
        return new FriendlyTerms((int) Math.round(t.getGuaranteeShillings() * f),
                (int) Math.round(t.getSharePercent() * f));
    }

    /**
     * FC-01b: the recipient's one counter: other terms, or (with {@code askGround}) the sender's ground. Only an
     * open offer not countered before takes one; the sender answers from the next day ({@link #resolveCounter}).
     *
     * @return true when the counter was sent
     */
    public static boolean counter(SaveGame game, Long matchId, FriendlyTerms terms, boolean askGround) {
        if (!canCounter(game, matchId)) {
            return false;
        }
        FixtureOffer o = of(game, matchId);
        o.setCounterTerms(terms);
        o.setCounterGround(askGround);
        o.setCounterSent(game.getGameDate());
        o.setCounterState(FixtureOffer.COUNTER_PENDING);
        o.setCounterReason(null);
        return true;
    }

    /** True when a counter on {@code matchId} was sent before {@code today} and is not yet answered. */
    public static boolean counterDue(SaveGame game, Long matchId, LocalDate today) {
        FixtureOffer o = of(game, matchId);
        return o != null && o.isOpen() && o.isCounterPending() && o.getCounterSent() != null
                && o.getCounterSent().toLocalDate().isBefore(today);
    }

    /** The fair range's verdict on asked terms: null when fair, else the bundle key of the refusal. */
    static String termsVerdict(FriendlyTerms figure, FriendlyTerms asked, boolean askerIsVisitor) {
        if (askerIsVisitor) {
            boolean greedy = asked.getGuaranteeShillings() > figure.getGuaranteeShillings() * FAIR_HIGH
                    || asked.getSharePercent() > figure.getSharePercent() * FAIR_HIGH;
            return greedy ? REFUSED_PAY : null;
        }
        boolean low = asked.getGuaranteeShillings() < figure.getGuaranteeShillings() * FAIR_LOW
                || asked.getSharePercent() < figure.getSharePercent() * FAIR_LOW;
        return low ? REFUSED_TRAVEL : null;
    }

    /** The visiting club's own figures, the yardstick of a fair counter. */
    static FriendlyTerms figureOf(SaveGame game, Club visitor, LocalDate day) {
        return figureOf(game, visitor, null, day);
    }

    /** ECO65-PH3: the figure at the ground of {@code home} (null = the visitors' own) */
    static FriendlyTerms figureOf(SaveGame game, Club visitor, Club home, LocalDate day) {
        var economy = ClubEconomies.of(game, visitor, day);
        return new FriendlyTerms((int) Math.round(economy.guaranteeAt(home, visitor)),
                (int) Math.round(economy.getFriendlyGateShare() * 100));
    }

    /**
     * FC-01b: the sender's answer to the counter, for the player's club and for AI clubs alike (D31). A fair counter
     * is taken and the match changed; a greedy one is refused with the reason. The ground is a seeded draw on
     * {@code fork("fixture-counter:<match>")}.
     *
     * @return null when the counter was accepted, else the bundle key of the refusal
     */
    public static String resolveCounter(SaveGame game, RandomSource root, Match match) {
        FixtureOffer o = of(game, match.getId());
        if (o == null || o.getCounterTerms() == null) {
            return null;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        Club sender = game.getClubById(o.getFromClubId());
        Club asker = game.getClubById(o.getToClubId());
        String refusal;
        if (o.isCounterGround()) {
            RandomSource random = root.fork("fixture-counter:" + match.getId());
            refusal = random.nextDouble() < GROUND_CHANCE ? null : REFUSED_GROUND;
            if (refusal == null) {
                match.setHomeClubId(asker.getId());
                match.setAwayClubId(sender.getId());
                match.setFriendlyTerms(termsFor(game, sender, asker, day,
                        root.fork("fixture-counter:" + match.getId() + ":terms")));
                o.setTerms(match.getFriendlyTerms());
            }
        } else {
            boolean visitor = isVisitor(match, asker);
            refusal = termsVerdict(figureOf(game, visitor ? asker : sender, visitor ? sender : asker, day), o.getCounterTerms(), visitor);
            if (refusal == null) {
                match.setFriendlyTerms(o.getCounterTerms());
                o.setTerms(o.getCounterTerms());
            }
        }
        o.setCounterState(refusal == null ? FixtureOffer.COUNTER_ACCEPTED : FixtureOffer.COUNTER_REFUSED);
        o.setCounterReason(refusal);
        Log.info(Log.ENGINE_SCHEDULING, "FixtureOffers", sender.getName() + (refusal == null ? " agree to"
                : " refuse (" + refusal + ")") + " the counter of " + asker.getName() + " for " + day);
        return refusal;
    }

    /**
     * FC-01b (D31): an AI recipient that finds the terms poor counters, through the same {@link #counter} and
     * {@link #resolveCounter} as the manager; it takes the first offer if the counter is refused. Called on the day
     * the offer is written, so the sender answers at once (no letters between AI clubs).
     */
    public static void aiCounters(SaveGame game, RandomSource root, Match match) {
        FixtureOffer o = of(game, match.getId());
        Club to = o != null ? game.getClubById(o.getToClubId()) : null;
        if (to == null || match.getFriendlyTerms() == null) {
            return;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        boolean visitor = isVisitor(match, to);
        FriendlyTerms offered = match.getFriendlyTerms();
        FriendlyTerms figure = figureOf(game, visitor ? to : game.getClubById(o.getFromClubId()),
                visitor ? game.getClubById(o.getFromClubId()) : to, day);
        boolean poor = visitor ? offered.getGuaranteeShillings() < figure.getGuaranteeShillings() * AI_PICKY
                : offered.getGuaranteeShillings() > figure.getGuaranteeShillings() / AI_PICKY;
        if (!poor) {
            return;
        }
        // a quarter of the visitors overreach (placeholder, D30)
        boolean overreach = root.fork("fixture-counter:" + match.getId() + ":ai").nextDouble() < 0.25;
        FriendlyTerms asked = askTerms(match, to);
        if (overreach && visitor) {
            asked = new FriendlyTerms((int) Math.round(offered.getGuaranteeShillings() * 1.5),
                    (int) Math.round(offered.getSharePercent() * 1.5));
        }
        if (counter(game, match.getId(), asked, false)) {
            resolveCounter(game, root, match);
        }
    }

    /**
     * SEEN-M1: a short note on the offer letter when the guarantee rests on an economy the data does not source (none
     * with the "Show record marks" switch off); the visitors' economy is the one the sum is read from.
     */
    public static String guaranteeNote(com.rndmodgames.futtoboru.system.SaveGame game, Match match,
            com.rndmodgames.futtoboru.data.Club visitor) {
        if (!com.rndmodgames.futtoboru.ui.RecordMarks.enabled() || match == null || match.getMatchDateTime() == null
                || !com.rndmodgames.futtoboru.engine.finances.FinanceEstimates.friendlyGuarantee(game, visitor,
                        match.getMatchDateTime().toLocalDate())) {
            return "";
        }
        return " " + LanguageModLoader.getValue("fixture_offer_guarantee_estimated");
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
