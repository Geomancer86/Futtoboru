package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.TransferBudget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-01b (Council FUT-05, producer Q-4: the open market): a club bids a fee for any registered man of another club,
 * and the seller answers by one set of haggle rules for the player and the AI alike: the bid meets the asking price
 * ({@link AskingPrice}) and is accepted (unless the club will not sell), or falls short and the seller accepts, counters
 * once with a figure between, or refuses, by how far below the ask it is and by its money (placeholders, D30). An
 * accepted fee moves the registration by the existing transfer path ({@link Poaching#move}); the answer comes as a
 * letter with its why in period words.
 */
public final class OpenBid {

    /** a bid at this share of the asking price or more is accepted (placeholder) */
    static final double ACCEPT_AT = 0.95;
    /** a bid below this share of the asking price is refused outright (placeholder) */
    static final double REFUSE_BELOW = 0.65;
    /** a seller short of money takes this much less (placeholder) */
    static final double NEEDY_EASE = 0.10;
    /** a seller with money to spare asks this much more (placeholder) */
    static final double FLUSH_STIFF = 0.05;
    /** a seller with this many times the price in hand is flush (placeholder) */
    static final int FLUSH_TIMES = 10;
    /** the counter sits this far from the bid towards the asking price (placeholder) */
    static final double COUNTER_SHARE = 0.7;
    /** an AI club opens at this share of the price at the least, up to the price (placeholder) */
    static final double AI_OPEN_FROM = 0.85;

    private static final int PENCE_A_POUND = 240;
    static final String KEY = "gp01b_";

    /** how a seller answered */
    public enum Outcome {
        ACCEPTED, COUNTER, REFUSED, WILL_NOT_SELL, NO_FEE, CANNOT_PAY, BARRED, GONE, OVER_BUDGET
    }

    /** the seller's mood on the day: reads its money against the price */
    public enum Mood {
        NEEDY, STEADY, FLUSH
    }

    /**
     * An answer.
     *
     * @param outcome the answer
     * @param counter the seller's figure (engine pence) for {@link Outcome#COUNTER}, else null
     * @param fee     the agreed fee for {@link Outcome#ACCEPTED}, else null
     * @param why     the line saying it, in period words
     */
    public record Answer(Outcome outcome, Integer counter, Integer fee, String why) {
        /** the line as plain text (LINK-ALL-02: the builder may mark names in it; the letter keeps the marks) */
        @Override
        public String why() {
            return LetterTokens.strip(why);
        }

        /** the line with its link marks, for {@link LetterTokens#set} */
        public String marked() {
            return why;
        }
    }

    private OpenBid() {
    }

    // ------------------------------------------------------------------------------------------------ the haggle

    /** @return the seller's mood: needy when its balance is short of the price, flush with {@link #FLUSH_TIMES} times it */
    public static Mood mood(Club seller, int askPence, LocalDate day) {
        BigDecimal price = BookMoney.toBooks(seller, Shortlists.pounds(askPence), day);
        BigDecimal balance = BookMoney.balanceBooks(seller);
        if (balance.compareTo(price) < 0) {
            return Mood.NEEDY;
        }
        return balance.compareTo(price.multiply(BigDecimal.valueOf(FLUSH_TIMES))) >= 0 ? Mood.FLUSH : Mood.STEADY;
    }

    /** the share of the price a seller of this mood accepts */
    static double acceptAt(Mood m) {
        return ACCEPT_AT + (m == Mood.NEEDY ? -NEEDY_EASE : m == Mood.FLUSH ? FLUSH_STIFF : 0);
    }

    /** the share of the price below which a seller of this mood refuses outright */
    static double refuseBelow(Mood m) {
        return REFUSE_BELOW + (m == Mood.NEEDY ? -NEEDY_EASE : m == Mood.FLUSH ? FLUSH_STIFF : 0);
    }

    /**
     * The haggle, pure: {@code offer} against {@code ask} (engine pence) for a seller of {@code mood}.
     *
     * @return {@link Outcome#ACCEPTED}, {@link Outcome#COUNTER} (counter in {@code counterOut[0]}) or {@link Outcome#REFUSED}
     */
    public static Outcome haggle(int ask, int offer, Mood mood, int[] counterOut) {
        double ratio = offer / (double) Math.max(1, ask);
        if (ratio >= acceptAt(mood)) {
            return Outcome.ACCEPTED;
        }
        if (ratio < refuseBelow(mood)) {
            return Outcome.REFUSED;
        }
        long pounds = Math.round((offer + (ask - offer) * COUNTER_SHARE) / PENCE_A_POUND);
        int counter = (int) Math.min(ask, Math.max(offer + PENCE_A_POUND, pounds * PENCE_A_POUND));
        if (counterOut != null) {
            counterOut[0] = counter;
        }
        return Outcome.COUNTER;
    }

    /**
     * The fee an AI club offers for a man of {@code own}: it opens at {@link #AI_OPEN_FROM} to the whole of his asking
     * price and meets the seller's haggle once (a counter it takes). The draw is on its own stream. Null when no
     * fee is asked, -1 when the seller refuses.
     */
    static Integer aiFee(SaveGame game, Club rival, Club own, Player p, LocalDate day, RandomSource root) {
        AskingPrice.Ask ask = AskingPrice.of(game, own, p, day);
        if (ask.pence() == null) {
            return null;
        }
        int offer = aiOpening(ask.pence(), rival, p, day, root);
        int[] counter = new int[1];
        Outcome o = haggle(ask.pence(), offer, mood(own, ask.pence(), day), counter);
        return o == Outcome.ACCEPTED ? offer : o == Outcome.COUNTER ? TransferFees.clamp(counter[0], day) : -1;
    }

    /**
     * GP-01c: an AI club's opening figure for a man asked at {@code askPence}: {@link #AI_OPEN_FROM} to the whole of
     * it, whole pounds, within the day's limit; stream {@code recruit:fee:<club>:<man>:<day>} (the one {@link #aiFee}
     * draws).
     */
    static int aiOpening(int askPence, Club rival, Player p, LocalDate day, RandomSource root) {
        RandomSource rng = root.fork("recruit:fee:" + CandidateSources.clubKey(rival) + ":" + p.getId() + ":" + day);
        double share = AI_OPEN_FROM + (1 - AI_OPEN_FROM) * rng.nextDouble();
        int offer = (int) Math.max(1, Math.round(askPence * share / PENCE_A_POUND)) * PENCE_A_POUND;
        return TransferFees.clamp(offer, day);
    }

    // ------------------------------------------------------------------------------------------------ the bid

    /**
     * The player's club bids {@code offerPence} for {@code man} of {@code seller}. {@code counterPence} is the figure
     * the seller countered with on an earlier bid (null on the first): a seller counters once, so a bid at that figure
     * or more is then accepted and any other refused. An accepted fee moves the man and passes the money; every answer
     * is posted as a letter to the buyer.
     */
    public static Answer bid(SaveGame game, Club buyer, Club seller, Player man, int offerPence, Integer counterPence,
            LocalDateTime now) {
        LocalDate day = now.toLocalDate();
        if (game == null || buyer == null || seller == null || man == null || man.getId() == null
                || seller.getContractForPlayer(man.getId()) == null || !seller.getPlayers().contains(man)
                || buyer.getId().equals(seller.getId())) {
            return new Answer(Outcome.GONE, null, null, LanguageModLoader.getValue("poach_counter_result_gone"));
        }
        String name = CandidateSources.name(man.getPerson());
        // SIGN-E2E (D31): his move to another club is agreed and waits for its registration (the Council's consent):
        // a second fee would be agreed and paid for the same man, and the later move found him gone
        Registration agreed = Registrations.pendingOf(game, man.getId());
        if (agreed != null && !buyer.getId().equals(agreed.getClub())) {
            Club other = game.getClubById(agreed.getClub());
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.GONE, null, null,
                    LanguageModLoader.format(KEY + "agreed_elsewhere", LetterTokens.player(man, name),
                            other != null ? LetterTokens.club(other) : "?"))); // SIGN-FOLLOW: links
        }
        AskingPrice.Ask ask = AskingPrice.answer(game, seller, man, now);
        if (ask.pence() == null) {
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.NO_FEE, null, null, ask.why()));
        }
        if (ask.willNotSell()) {
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.WILL_NOT_SELL, null, null, ask.why()));
        }
        String gate = TransferGates.refusal(man, seller, buyer, day);
        if (gate == null && TransferWindow.closed(game, buyer, seller, day)) {
            gate = LanguageModLoader.getValue(Signings.WHY_WINDOW); // ARGD-07: no signing while the window is closed
        }
        if (gate != null) {
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.BARRED, null, null, gate));
        }
        if (!Poaching.canLose(seller, man) && !Shortlists.isHuman(game, seller)) {
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.WILL_NOT_SELL, null, null,
                    LanguageModLoader.format(KEY + "cannot_spare", LetterTokens.club(seller))));
        }
        if (TransferFees.overCap(buyer, seller, offerPence, day)) {
            String cap = TransferFees.capLine(day);
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.BARRED, null, null,
                    LanguageModLoader.getValue("fee_ask_result_over_cap") + (cap != null ? " " + cap : "")));
        }
        int wage = ContractBand.shillings(seller.getContractForPlayer(man.getId()).getWeeklyWage());
        int offered = TransferMoney.shillings(seller, buyer, (int) Math.ceil(Math.max(1, wage) * Poaching.RAISE_MIN));
        if (!Poaching.canPay(game, buyer, offered, day) || !TransferFees.affords(buyer, offered * 12, offerPence)) {
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.CANNOT_PAY, null, null,
                    LanguageModLoader.format(KEY + "cannot_pay", LetterTokens.player(man, name))));
        }
        // GP-09b: the chairman holds the purse; a bid far past it is not made (an accepted counter is settled the same way)
        GameData budgetData = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null;
        if (TransferBudget.verdict(game, buyer, Shortlists.pounds(offerPence), budgetData) == TransferBudget.Verdict.REFUSE) {
            return reply(game, buyer, seller, man, now, name, new Answer(Outcome.OVER_BUDGET, null, null,
                    LanguageModLoader.format(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.wording(game, buyer, KEY + "over_budget"), LetterTokens.club(buyer), LetterTokens.player(man, name))));
        }
        String money = TransferMoney.sellerText(buyer, seller, offerPence, day);
        String sellerT = LetterTokens.club(seller); // LINK-ALL-02
        String manT = LetterTokens.player(man, name);
        int[] counter = new int[1];
        Outcome o;
        if (counterPence != null) {
            o = offerPence >= counterPence ? Outcome.ACCEPTED : Outcome.REFUSED;
        } else {
            o = haggle(ask.pence(), offerPence, mood(seller, ask.pence(), day), counter);
        }
        Answer a;
        if (o == Outcome.ACCEPTED) {
            // SIGN-FIX decision 7: the fee is agreed, nothing moves yet: his personal terms follow (no silent 1.15x wage)
            BidTalks.agree(game, buyer, man, offerPence, now);
            a = new Answer(o, null, offerPence, LanguageModLoader.format("signfix_fee_agreed", sellerT, manT, money,
                    GameFormat.mediumDate(day.plusDays(BidTalks.TERMS_DAYS))));
        } else if (o == Outcome.COUNTER) {
            a = new Answer(o, counter[0], null, LanguageModLoader.format(KEY + "counter", sellerT, manT, money,
                    TransferMoney.sellerText(buyer, seller, counter[0], day)));
        } else {
            a = new Answer(o, null, null, LanguageModLoader.format(
                    counterPence != null ? KEY + "refused_after_counter" : KEY + "refused", sellerT, manT, money));
        }
        return reply(game, buyer, seller, man, now, name, a);
    }

    // ------------------------------------------------------------------------------------------------ the terms

    /** his answer to the terms: {@code status} is {@link Offer#ACCEPTED}, {@link Offer#ASKED} or {@link Offer#REFUSED} */
    public record TermsAnswer(String status, Integer askedPence, String why, boolean closed) {
    }

    /**
     * SIGN-FIX decision 7: the terms after an agreed fee. {@code terms} (a paid offer: the wage, summer pay, signing-on)
     * go to the man by {@link Signings#decide}, the logic every free signing and every AI club's bid answer by. He
     * accepts: the fee is paid, the registration made and he moves. He asks for more: the talk stays open with his
     * figure. He refuses: the fee agreement ends and nothing is paid. A wage the club cannot carry is not put at all.
     */
    public static TermsAnswer terms(SaveGame game, Club buyer, Player man, Offer terms, LocalDateTime now,
            RandomSource root) {
        BidTalk talk = BidTalks.agreed(game, buyer, man);
        Club seller = man != null && man.getPerson() != null && game != null
                ? game.getClubById(man.getPerson().getCurrentClubId()) : null;
        if (talk == null || seller == null || seller.getContractForPlayer(man.getId()) == null
                || !seller.getPlayers().contains(man)) {
            return new TermsAnswer(Offer.REFUSED, null, LanguageModLoader.getValue("poach_counter_result_gone"), true);
        }
        LocalDate day = now.toLocalDate();
        String name = CandidateSources.name(man.getPerson());
        terms.setKind(Offer.PROFESSIONAL);
        terms.setClub(buyer.getId());
        terms.setPlayer(man.getId());
        terms.setRound(talk.getRound() + 1);
        java.math.BigDecimal weekly = Shortlists.pounds(terms.getWeeklyPence());
        if (com.rndmodgames.futtoboru.engine.contracts.WageCap.over(weekly, Signings.wageCap(game, buyer, day))) {
            return new TermsAnswer(Offer.REFUSED, null, LanguageModLoader.getValue("signing_result_over_cap"), false);
        }
        int shillings = Math.max(1, terms.getWeeklyPence() / 12);
        if (!Poaching.canPay(game, buyer, shillings, day)
                || !TransferFees.affords(buyer, terms.getWeeklyPence(), talk.getFee())) {
            return new TermsAnswer(Offer.REFUSED, null,
                    LanguageModLoader.format(KEY + "cannot_pay", LetterTokens.player(man, name)), false);
        }
        Signings.Answer a = Signings.decide(game, buyer, terms, man, day, root);
        if (Offer.REFUSED.equals(a.status()) && Signings.REASON_SIGNING_ON.equals(a.reason())
                && a.signingOnWantedPence() != null) {
            terms.setSigningOnPence(TransferTerms.clamp(buyer, day, a.signingOnWantedPence())); // the sum he names
            a = Signings.decide(game, buyer, terms, man, day, root);
        }
        talk.setRound(terms.getRound());
        if (Offer.ACCEPTED.equals(a.status())) {
            complete(game, buyer, seller, man, terms.getWeeklyPence(), talk.getFee(), now);
            Shortlists.pay(buyer, Shortlists.pounds(terms.getSigningOnPence()), now,
                    com.rndmodgames.futtoboru.data.ClubExpenses::setAdministrativeExpenses);
            talk.setDone(true);
            talk.setSigningOnPaid(terms.getSigningOnPence());
            talk.setTermsAnswer(LanguageModLoader.format("signfix_terms_done", name, Signings.terms(terms)));
            Signings.postAbout(game, buyer, now, Poaching.MSG_OUTCOME, LanguageModLoader.format("signfix_title_done", name),
                    talk.getTermsAnswer(), man, seller);
            return new TermsAnswer(Offer.ACCEPTED, null, talk.getTermsAnswer(), true);
        }
        if (Offer.ASKED.equals(a.status())) {
            talk.setAskedPence(a.askedPence());
            talk.setWagePence(a.askedPence());
            talk.setTermsAnswer(LanguageModLoader.format("signing_answer_asked_body", name,
                    Signings.money(a.askedPence()), Signings.terms(terms)));
            return new TermsAnswer(Offer.ASKED, a.askedPence(), talk.getTermsAnswer(), false);
        }
        terms.setReason(a.reason());
        String why = LanguageModLoader.format("signing_answer_refused_body", name, Signings.reasonText(terms));
        talk.setTermsAnswer(why);
        game.getBidTalks().remove(talk); // he will not come: the fee agreement ends, no money moved
        Signings.postAbout(game, buyer, now, Poaching.MSG_OUTCOME, LanguageModLoader.format("signfix_title_refused", name),
                why, man, seller);
        return new TermsAnswer(Offer.REFUSED, null, why, true);
    }

    /** the letter to the buyer (when it is the player's club), and the answer back */
    private static Answer reply(SaveGame game, Club buyer, Club seller, Player man, LocalDateTime now, String name,
            Answer a) {
        if (Shortlists.isHuman(game, buyer)) {
            Signings.postAbout(game, buyer, now, Poaching.MSG_OUTCOME,
                    LanguageModLoader.format(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.wording(game, buyer,
                            KEY + "title_" + a.outcome().name().toLowerCase(java.util.Locale.ROOT)), name),
                    a.marked(), man, seller);
        }
        return a;
    }

    /** the fee is agreed: the registration is made and the man moves by the existing transfer path (consent: council) */
    static void complete(SaveGame game, Club buyer, Club seller, Player p, int weeklyOfferedPence, int fee,
            LocalDateTime now) {
        Approach a = Poaching.make(game, buyer, seller, p, weeklyOfferedPence, now, fee);
        register(game, a, buyer, seller, p, now);
    }

    /**
     * GP-01c: an agreed approach {@code a} (wage and fee on it) is closed as gone and the registration made: he moves
     * at once, or when the FA Council consents where its consent is the rule.
     *
     * @return true when he moved at once, false when he waits for the council
     */
    static boolean register(SaveGame game, Approach a, Club buyer, Club seller, Player p, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (a.getFeePence() != null && a.getFeePence() > 0) { // GP-09b: the buyer's purse is spent, the seller's gets a share back
            TransferBudget.settle(game, buyer, seller, Shortlists.pounds(a.getFeePence()),
                    DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null);
        }
        a.setStatus(Approach.LEFT);
        a.setReleased(true);
        int season = CandidatePools.poolSeason(game, today);
        boolean consent = Registrations.rule(RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, today, true, buyer) != null;
        Registration r = new Registration(p.getId(), buyer.getId(), season, now);
        r.setProfessional(true);
        r.setFromClub(seller.getId());
        if (consent) {
            r.setConsent(true);
            r.setApproval(today.plusDays(Registrations.COUNCIL_DAYS).atStartOfDay());
            game.getRegistrations().add(r);
            return false;
        }
        r.setApproval(now);
        r.setStatus(Registration.APPROVED);
        game.getRegistrations().add(r);
        Poaching.move(game, seller, buyer, p, r, now);
        return true;
    }

    /**
     * FIX-COUNCIL-REFUND (D31): the Council refused the registration {@code r} of a man whose fee was agreed here: he
     * stays, so both clubs' purses are as they were, the signing-on present comes back and the talks are over (the
     * Signing view said "done" for ever). The fee itself passes only at the move. An approach that never went through
     * {@link #register} (a close-season one) spent no purse and gets none back. Every club alike.
     */
    static void refused(SaveGame game, Registration r, Club buyer, Club seller, Player p, LocalDateTime now) {
        BidTalk talk = BidTalks.find(game, buyer, p);
        boolean mine = talk != null && talk.isDone();
        Approach a = null;
        for (Approach x : game.getApproaches()) {
            if (p.getId().equals(x.getPlayer()) && buyer.getId().equals(x.getClub())
                    && seller.getId().equals(x.getOwnClub()) && Approach.LEFT.equals(x.getStatus())) {
                a = x;
            }
        }
        if (a != null && a.getFeePence() != null && a.getFeePence() > 0 && (mine || a.isOffer())) {
            TransferBudget.unsettle(game, buyer, seller, Shortlists.pounds(a.getFeePence()), r.getSigned(),
                    DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null);
        }
        if (mine) {
            if (talk.getSigningOnPaid() != null && talk.getSigningOnPaid() > 0) {
                Shortlists.receiveBooks(buyer, Shortlists.pounds(talk.getSigningOnPaid()), now, null);
            }
            game.getBidTalks().remove(talk);
        }
    }

    /** @return {@code pence} stepped by {@code percent} of {@code ask}, whole pounds, at least a pound */
    public static int step(int pence, int ask, int percent) {
        long pounds = Math.round((pence + ask * percent / 100.0) / PENCE_A_POUND);
        return (int) Math.max(1, pounds) * PENCE_A_POUND;
    }
}
