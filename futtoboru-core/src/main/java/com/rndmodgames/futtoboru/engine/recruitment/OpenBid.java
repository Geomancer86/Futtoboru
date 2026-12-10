package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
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
                    LanguageModLoader.format(KEY + "agreed_elsewhere", name, other != null ? other.getName() : "?")));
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
                    LanguageModLoader.format(KEY + "over_budget", LetterTokens.club(buyer), LetterTokens.player(man, name))));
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
            complete(game, buyer, seller, man, offered * 12, offerPence, now);
            a = new Answer(o, null, offerPence, LanguageModLoader.format(KEY + "accepted", sellerT, manT, money));
        } else if (o == Outcome.COUNTER) {
            a = new Answer(o, counter[0], null, LanguageModLoader.format(KEY + "counter", sellerT, manT, money,
                    TransferMoney.sellerText(buyer, seller, counter[0], day)));
        } else {
            a = new Answer(o, null, null, LanguageModLoader.format(
                    counterPence != null ? KEY + "refused_after_counter" : KEY + "refused", sellerT, manT, money));
        }
        return reply(game, buyer, seller, man, now, name, a);
    }

    /** the letter to the buyer (when it is the player's club), and the answer back */
    private static Answer reply(SaveGame game, Club buyer, Club seller, Player man, LocalDateTime now, String name,
            Answer a) {
        if (Shortlists.isHuman(game, buyer)) {
            Signings.postAbout(game, buyer, now, Poaching.MSG_OUTCOME,
                    LanguageModLoader.format(KEY + "title_" + a.outcome().name().toLowerCase(java.util.Locale.ROOT), name),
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
        boolean consent = Registrations.rule(RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, today, true) != null;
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

    /** @return {@code pence} stepped by {@code percent} of {@code ask}, whole pounds, at least a pound */
    public static int step(int pence, int ask, int percent) {
        long pounds = Math.round((pence + ask * percent / 100.0) / PENCE_A_POUND);
        return (int) Math.max(1, pounds) * PENCE_A_POUND;
    }
}
