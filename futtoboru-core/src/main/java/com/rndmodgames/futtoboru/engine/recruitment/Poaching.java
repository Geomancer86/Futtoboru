package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.WageCap;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-07 (D28 Q11, design §6.3): in the close season, while men move freely between seasons (before retain and
 * transfer, 1893), AI clubs "visit in disguise" the player's professionals. Each Monday an AI club approaches one of
 * the player's best men at {@link #POACH_A_WEEK} (one approach open at a time): a news letter, and
 * {@link #ANSWER_DAYS} days for the secretary to counter-offer ({@link #counter}, voted on above the committee's band)
 * or let him go. On the day the man decides by a seeded draw on {@code fork("recruit:poach:answer:<id>")}: a counter
 * at least the rival's wage keeps him {@link #STAYS_IF_MATCHED} of the time, else the better the rival's terms the
 * likelier he goes. A man who goes signs a second registration in the season, which waits for the FA Council's consent
 * ({@link Registrations}); he plays for the player's club until then. The rival repays the retaining fees (the
 * rule's sourced example). Placeholders (D30 A3).
 * <p>
 * RULE-FEE: from retain and transfer (1893, {@link TransferFees}) the approach also offers his club a fee; he goes
 * only if his club accepts it ({@link #letGo}, or {@link #askFee} that the rival meets), and the fee passes at the
 * move. Before 1893 the approach carries no fee and nothing here changes.
 */
public final class Poaching {

    public static final String MSG_APPROACH = "RECRUIT_APPROACH";
    public static final String MSG_OUTCOME = "RECRUIT_APPROACH_OUTCOME";

    static final double POACH_A_WEEK = 0.02;
    /** SQD-03: an AI club looking for men approaches one a week with this chance (placeholder, D30) */
    static final double AI_APPROACH_A_WEEK = 0.03;
    /** a settled approach between AI clubs is kept this long (a consented move reads its terms) */
    static final int PRUNE_DAYS = 40;
    public static final int ANSWER_DAYS = 7;
    /** the rival offers his wage times 1.15 to 1.5 */
    static final double RAISE_MIN = 1.15;
    static final double RAISE_SPAN = 0.35;
    /** the rival looks at this many of the best men */
    static final int LOOKS_AT = 5;
    static final double STAYS_IF_MATCHED = 0.9;
    static final double GOES_BASE = 0.25;
    static final double GOES_PER_RAISE = 1.5;
    static final double GOES_MAX = 0.9;

    private Poaching() {
    }

    /** @return true on days approaches can be made (the close season, no retain and transfer yet) */
    public static boolean season(LocalDate day) {
        return ContractCalendar.isCloseSeason(day) && Registrations.freeBetweenSeasons(day);
    }

    /**
     * FIX-1211a (D80): the same for {@code club}'s country: its close season and its own rules (no pase in force: an
     * Argentine club of 1965 has no poaching season, its men are held by the pase).
     */
    public static boolean season(Club club, LocalDate day) {
        return ContractCalendar.isCloseSeason(day) && Registrations.freeBetweenSeasons(Registrations.countryOf(club), day);
    }

    /** The day: approaches due are decided; on Mondays of the poaching season new ones are made. */
    static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        resolve(game, now, root);
        CrossBorderFees.daily(game, now); // ECO-10: instalments and delayed payments of fees across moneys
        OutlawLeagues.daily(game, now.toLocalDate()); // TRF-14: the Pact of Lima amnesty on its day
        LocalDate day = now.toLocalDate();
        if (day.getDayOfWeek() == DayOfWeek.MONDAY) {
            if (season(game.getCurrentClub(), day)) {
                approach(game, now, root);
            }
            approachesBetweenClubs(game, now, root);
            if (!game.isCommitteeInCharge()) { // FIX-START-HOLIDAY (D31): the open market opens with the desk day
                AiOffers.weekly(game, now, root); // GP-01c: open-market bids, the player's men included
            }
        }
        prune(game, day);
    }

    /**
     * SQD-03 (D31): on Mondays an AI club looking for men approaches a man of another club, by the same approach the
     * player's men get: any man in the poaching season, and in any month a man his club lists as open to offers
     * ({@link OpenToOffers}, read with the rival's own judges, {@link ClubJudges}). One approach open at a time for a
     * rival, a man or the player's club; stream {@code recruit:poach:ai:<club>:<day>}. An AI club answers by
     * {@link BetterTerms#answerCall} (or lets a listed man go), the man decides on the day as always.
     */
    static void approachesBetweenClubs(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        List<Club> clubs = ContractManager.uniqueClubs(game);
        int poolSeason = CandidatePools.poolSeason(game, day);
        for (Club rival : clubs) {
            if (rival.getId() == null || Shortlists.isHuman(game, rival) || rivalBusy(game, rival)) {
                continue;
            }
            if (TransferDeadline.passed(game, rival, day)) {
                continue; // TRF-06: past its league's transfer deadline the club stops buying for the run-in
            }
            if (TransferWindow.closed(game, rival, day)) {
                continue; // ARGD-07: its signing window is closed (the Nacional)
            }
            RandomSource rng = root.fork("recruit:poach:ai:" + CandidateSources.clubKey(rival) + ":" + day);
            boolean dorado = OutlawLeagues.outsideFifa(rival, day); // TRF-14: El Dorado looks more, all year
            if (rng.nextDouble() >= AI_APPROACH_A_WEEK * OutlawLeagues.approachScale(rival, day)) {
                continue;
            }
            boolean full = rival.getPlayers().size() >= ContractManager.bandOf(game, rival, poolSeason).getSquadSize();
            List<Player> spare = OpenToOffers.listed(rival);
            if (full && spare.isEmpty()) {
                continue; // no room for another man, and none to replace
            }
            List<Player> men = new ArrayList<>();
            Map<Long, Club> homes = new HashMap<>();
            List<Club> others = new ArrayList<>();
            for (Club own : clubs) {
                if (own.getId() != null && !own.getId().equals(rival.getId())) {
                    others.add(own);
                }
            }
            if (others.isEmpty()) {
                continue;
            }
            Club browsed = season(rival, day) || dorado ? others.get(rng.nextInt(others.size())) : null;
            for (Club own : others) {
                for (Player p : own.getPlayers()) {
                    // POL-08 (D31): the check the Abroad list shows; a fee refusal is answered by his club (answerAsClub)
                    SellWilling.Result sale = (own == browsed || OpenToOffers.isOpen(own, p))
                            ? SellWilling.check(game, rival, own, p, day) : null;
                    if (sale != null && (sale.willing() || sale.reason() == SellWilling.Reason.FEE_REFUSED)) { // TRF-10/18: never a move a gate refuses
                        men.add(p);
                        homes.put(p.getId(), own);
                    }
                }
            }
            if (men.isEmpty()) {
                continue;
            }
            ClubJudges judges = ClubJudges.of(game, rival, root);
            // SQD-03b: a club looks only at men it could pay (at the least a rival offers), not the whole market
            men.removeIf(m -> !canPay(game, rival, (int) Math.ceil(Math.max(1,
                    ContractBand.shillings(homes.get(m.getId()).getContractForPlayer(m.getId()).getWeeklyWage()))
                    * RAISE_MIN), day));
            // GP-01a (D31): the asking price the player's screens show: never a man his club will not sell, nor one
            // whose price the club cannot pay (no fee asked: unchanged)
            men.removeIf(m -> !AskingPrice.aiMayBuy(game, rival, homes.get(m.getId()), m, day));
            if (men.isEmpty()) {
                continue;
            }
            // RG-10 (D31): the talk it has heard about a man, read through its own judges, lifts its interest in him
            java.util.function.ToDoubleFunction<Player> interest =
                    com.rndmodgames.futtoboru.engine.regen.HypeEffects.withTalk(game, rival, judges::ability, root);
            men.sort(Comparator.comparingDouble((Player p) -> -interest.applyAsDouble(p)).thenComparing(Player::getId));
            Player p = men.get(rng.nextInt(Math.min(LOOKS_AT, men.size())));
            if (full) {
                // SQD-03b: a full club replaces a man it lists, and only by one its judges rate better
                double weakest = Double.MAX_VALUE;
                for (Player s : spare) {
                    weakest = Math.min(weakest, judges.ability(s));
                }
                if (judges.ability(p) <= weakest) {
                    continue;
                }
            }
            Club own = homes.get(p.getId());
            int wage = ContractBand.shillings(own.getContractForPlayer(p.getId()).getWeeklyWage());
            // TRF-09: his wage is in his club's money; the rival offers in its own (the same number in one money)
            int offered = TransferMoney.shillings(own, rival,
                    (int) Math.ceil(Math.max(1, wage) * (RAISE_MIN + RAISE_SPAN * rng.nextDouble())));
            if (!canPay(game, rival, offered, day)) {
                continue;
            }
            if (TransferGates.crossBorder(own, rival) && MarketVerdict.wontLeave(MarketVerdict.of(p, own, rival,
                    TransferMoney.pence(rival, own, offered * 12), Math.max(12, wage * 12), day))) {
                continue; // TRF-18 (D31): the verdict the player's market shows: he will not leave home
            }
            boolean human = Shortlists.isHuman(game, own);
            if (human && !open(game, own).isEmpty()) {
                continue; // one approach at a time to the player's club
            }
            Integer fee = fee(game, rival, own, p, offered * 12, day, root);
            if (fee != null && fee < 0) {
                continue; // RULE-FEE: it could not pay a fee for him on top of his wage
            }
            Approach a = make(game, rival, own, p, offered * 12, now, fee);
            if (!human) {
                answerAsClub(game, a, own, p, now);
            }
        }
    }

    /** @return true when the rival has an approach open (one at a time) */
    private static boolean rivalBusy(SaveGame game, Club rival) {
        for (Approach a : game.getApproaches()) {
            if (a.isOpen() && rival.getId().equals(a.getClub())) {
                return true;
            }
        }
        return false;
    }

    /** @return true when a rival may approach him: a professional, not pending a registration, not already approached */
    private static boolean approachable(SaveGame game, Club own, Player p) {
        return onMarket(game, own, p) && spareable(game, own, p);
    }

    /** POL-08: a professional, not lent, not pending a registration, not already approached */
    static boolean onMarket(SaveGame game, Club own, Player p) {
        PlayerContract c = p != null && p.getId() != null ? own.getContractForPlayer(p.getId()) : null;
        if (c == null || c.isAmateur() || c.isOnLoan() || p.getRegistrationDue() != null // TRF-07: not a lent man
                || Registrations.pendingOf(game, p.getId()) != null) {
            return false;
        }
        for (Approach a : game.getApproaches()) {
            if (a.isOpen() && p.getId().equals(a.getPlayer())) {
                return false;
            }
        }
        return true;
    }

    /** POL-08: his club can spare him (the player's club decides for itself) */
    static boolean spareable(SaveGame game, Club own, Player p) {
        return Shortlists.isHuman(game, own) || canLose(own, p);
    }

    /** POL-08: a fee is asked of this approach (retain-and-transfer on both sides, and no outlaw no-clearance move) */
    static boolean feeAsked(SaveGame game, Club rival, Club own, LocalDate day) {
        return TransferFees.retainAndTransfer(game, own, day) && TransferFees.retainAndTransfer(game, rival, day)
                && !OutlawLeagues.noFee(own, rival, day);
    }

    /** @return true when his club can spare him: eleven men stay and its shape can still be fielded */
    static boolean canLose(Club own, Player p) {
        if (own.getPlayers().size() <= MidSeasonRelease.MIN_MEN) {
            return false;
        }
        List<Player> rest = new ArrayList<>(own.getPlayers());
        ContractManager.removeSame(rest, p);
        return com.rndmodgames.futtoboru.engine.team.ClubShape.canField(com.rndmodgames.futtoboru.engine.team.ClubShape.of(own), rest); // POS-b: its own shape
    }

    /**
     * FIX-COUNCIL-REFUND (D31): true when a club that agreed to let {@code p} go can still keep its word on the day he
     * is registered: {@link #canLose}, or a side of the era's usual shape without him. Wrexham (1965, twenty men) agreed
     * a fee, picked another shape for Saturday, and the Council then refused the move because that shape was a man short.
     */
    static boolean canStillLose(SaveGame game, Club own, Player p) {
        if (canLose(own, p)) {
            return true;
        }
        if (own.getPlayers().size() <= MidSeasonRelease.MIN_MEN) {
            return false;
        }
        List<Player> rest = new ArrayList<>(own.getPlayers());
        ContractManager.removeSame(rest, p);
        return com.rndmodgames.futtoboru.engine.team.ClubShape.canField(
                com.rndmodgames.futtoboru.engine.team.ClubShape.eraShape(game, own), rest);
    }

    /**
     * RULE-FEE: the fee a rival offers for a man it offers {@code weeklyPence}: null before retain and transfer (no
     * fee, and no draw), -1 when it cannot pay one.
     */
    static Integer fee(Club rival, Player p, int weeklyPence, LocalDate day, RandomSource root) {
        return fee(null, rival, null, p, weeklyPence, day, root);
    }

    static Integer fee(SaveGame game, Club rival, Club own, Player p, int weeklyPence, LocalDate day,
            RandomSource root) {
        // ARG-PLAY-3: no fee where either club's body is strictly amateur (no transfer fees under amateurism)
        // TRF-14: a club outside FIFA takes a man from a FIFA body with no clearance, so with no fee (El Dorado)
        if (!feeAsked(game, rival, own, day)) {
            return null;
        }
        // TRF-05: a listed man whose appeal was heard goes at the tribunal's fee, no draw
        com.rndmodgames.futtoboru.data.PlayerContract held = own != null && p.getId() != null
                ? own.getContractForPlayer(p.getId()) : null;
        // GP-01b: an AI club's offer is read from the man's asking price and meets the same haggle as the player's bid
        Integer asked = game != null && own != null && (held == null || held.getTribunalFeePence() == null)
                ? OpenBid.aiFee(game, rival, own, p, day, root) : null;
        if (asked != null && own != null && game != null) {
            if (asked < 0) {
                return -1;
            }
            if (TransferMoney.crossed(rival, own) && TransferFees.overCap(rival, own, asked, day)) {
                return -1;
            }
            return TransferFees.affords(rival, weeklyPence, asked) ? asked : -1;
        }
        int fee = held != null && held.getTribunalFeePence() != null ? held.getTribunalFeePence()
                : TransferFees.openingFeePence(rival, p.getId(),
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.enginePence(rival, weeklyPence), day, root);
        if (TransferMoney.crossed(rival, own) && TransferFees.overCap(rival, own, fee, day)) {
            return -1; // TRF-09: across moneys the limit is read in its owner's money; no offer above it
        }
        return TransferFees.affords(rival, weeklyPence, fee) ? fee : -1;
    }

    /**
     * An AI club's answer to the call: a listed man is let go (from 1893, the fee accepted), any other is offered
     * better terms to stay (from 1893 his club refuses the fee: he cannot go without its consent).
     */
    static void answerAsClub(SaveGame game, Approach a, Club own, Player p, LocalDateTime now) {
        if (OpenToOffers.isOpen(own, p)) {
            letGo(a);
        } else if (a.getFeePence() != null) {
            refuseFee(a);
        } else {
            BetterTerms.answerCall(game, own, p, TransferMoney.pence(game.getClubById(a.getClub()), own, a.getOfferedPence()), now);
        }
    }

    /** Settled approaches between two AI clubs are forgotten after a while (the player's own stay for the screen). */
    private static void prune(SaveGame game, LocalDate day) {
        game.getApproaches().removeIf(a -> !a.isOpen() && a.getMade() != null
                && a.getMade().toLocalDate().plusDays(PRUNE_DAYS).isBefore(day) && !a.feeOwing()
                && !Shortlists.isHuman(game, game.getClubById(a.getOwnClub())));
    }

    /** @return the open approach of a letter, or null */
    public static Approach ofLetter(SaveGame game, Long letter) {
        for (Approach a : game.getApproaches()) {
            if (letter != null && letter.equals(a.getLetter())) {
                return a;
            }
        }
        return null;
    }

    /** @return the open approaches to the club's men */
    public static List<Approach> open(SaveGame game, Club club) {
        List<Approach> out = new ArrayList<>();
        for (Approach a : game.getApproaches()) {
            if (a.isOpen() && club != null && club.getId() != null && club.getId().equals(a.getOwnClub())) {
                out.add(a);
            }
        }
        return out;
    }

    static void approach(SaveGame game, LocalDateTime now, RandomSource root) {
        Club mine = game.getCurrentClub();
        if (mine == null || mine.getId() == null || !open(game, mine).isEmpty()) {
            return;
        }
        LocalDate day = now.toLocalDate();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || club.getId().equals(mine.getId())) {
                continue;
            }
            if (TransferWindow.closed(game, club, mine, day)) {
                continue; // ARGD-07: no approach while either club's window is closed
            }
            RandomSource rng = root.fork("recruit:poach:" + CandidateSources.clubKey(club) + ":" + day);
            if (rng.nextDouble() >= POACH_A_WEEK) {
                continue;
            }
            List<Player> men = new ArrayList<>();
            for (Player p : mine.getPlayers()) {
                PlayerContract c = p != null && p.getId() != null ? mine.getContractForPlayer(p.getId()) : null;
                if (c != null && !c.isAmateur() && p.getRegistrationDue() == null
                        && Registrations.pendingOf(game, p.getId()) == null
                        && TransferGates.allowed(p, mine, club, day)) { // TRF-10: the three gates, as AI clubs
                    men.add(p);
                }
            }
            if (men.isEmpty()) {
                return;
            }
            // SCT-03: the rival's best as its own judges saw them (its matches against the club, its trips)
            ClubJudges judges = ClubJudges.of(game, club, root);
            men.sort(Comparator.comparing((Player p) -> !OpenToOffers.isOpen(mine, p)) // SQD-03: the circular first
                    .thenComparingDouble((Player p) -> -judges.ability(p)).thenComparing(Player::getId));
            Player p = men.get(rng.nextInt(Math.min(LOOKS_AT, men.size())));
            int wage = ContractBand.shillings(mine.getContractForPlayer(p.getId()).getWeeklyWage());
            int offered = TransferMoney.shillings(mine, club, // TRF-09: in the rival's money
                    (int) Math.ceil(Math.max(1, wage) * (RAISE_MIN + RAISE_SPAN * rng.nextDouble())));
            if (!canPay(game, club, offered, day)) {
                continue; // S-02: a club that could never pay him does not ask
            }
            Integer fee = fee(game, club, mine, p, offered * 12, day, root);
            if (fee != null && fee < 0) {
                continue; // RULE-FEE: nor one that could not pay the fee for him
            }
            make(game, club, mine, p, offered * 12, now, fee);
            return; // one approach at a time
        }
    }

    /**
     * S-02: a rival approaches only with a wage its band would pay (up to {@link Signings#AI_STRETCH} over its top)
     * and a season of it in hand ({@link Signings#affords}), within its means (FIX-AIMONEY); before, small clubs took the player's League men at League
     * wages and fell into debt (G-12a: clubs outside the League roughly break even).
     */
    static boolean canPay(SaveGame game, Club club, int weeklyShillings, LocalDate day) {
        ContractBand band = ContractManager.bandOf(game, club, CandidatePools.poolSeason(game, day));
        int cap = WageCap.clampShillings((int) Math.floor(ContractBand.shillings(band.getSeasonWageMax())
                * Signings.AI_STRETCH), Signings.wageCap(game, club, day)); // RULE-WAGE: and the maximum wage
        return weeklyShillings <= cap && Signings.affords(club, weeklyShillings * 12)
                // FIX-AIMONEY: and a wage its committee would pass: within the club's means (ground and books)
                && Committee.previewSigning(game, club, Shortlists.pounds(weeklyShillings * 12)).approved();
    }

    /** A rival's approach to one of the player's men, with its news letter. */
    static Approach make(SaveGame game, Club rival, Club mine, Player p, int offeredPence, LocalDateTime now) {
        return make(game, rival, mine, p, offeredPence, now, null);
    }

    /** The same, with the fee offered his club (RULE-FEE, from 1893; null: no fee). */
    static Approach make(SaveGame game, Club rival, Club mine, Player p, int offeredPence, LocalDateTime now,
            Integer feePence) {
        Approach a = new Approach(rival.getId(), mine.getId(), p.getId(), offeredPence, now,
                now.toLocalDate().plusDays(ANSWER_DAYS).atStartOfDay());
        a.setId(game.getIdAllocator().nextId());
        a.setFeePence(feePence);
        game.getApproaches().add(a);
        if (!Shortlists.isHuman(game, mine)) {
            return a; // SQD-03: an AI club's man; no letter, its club answers by answerAsClub
        }
        PlayerContract c = mine.getContractForPlayer(p.getId());
        String name = CandidateSources.name(p.getPerson());
        Message m = Signings.postAbout(game, mine, now, MSG_APPROACH,
                LanguageModLoader.format("poach_title", name, rival.getName()),
                LanguageModLoader.format("poach_body", LetterTokens.player(p, name), LetterTokens.club(rival),
                        Signings.money(TransferMoney.pence(rival, mine, offeredPence)), // TRF-09: in our money
                        Signings.money(c != null ? Signings.pence(c.getWeeklyWage()) : 0),
                        GameFormat.mediumDate(a.getDue().toLocalDate()))
                        + (feePence != null ? "\n\n" + feeLetterLines(rival, mine, feePence, now.toLocalDate()) : ""),
                p, rival);
        a.setLetter(m.getId());
        return a;
    }

    /**
     * The secretary's counter-offer: a weekly wage (pence) for the rest of the engagement. Above the committee's band
     * it is voted on first (the vote by letter).
     *
     * @return {@link Signings#SENT}, {@link Signings#VOTED_DOWN} or {@link Signings#GONE} (the approach is closed)
     */
    public static String counter(SaveGame game, Approach a, int weeklyPence, LocalDateTime now) {
        Club own = a != null ? game.getClubById(a.getOwnClub()) : null;
        Player p = own != null ? Registrations.findMan(game, a.getPlayer()) : null;
        if (a == null || !a.isOpen() || own == null || p == null) {
            return Signings.GONE;
        }
        if (WageCap.over(Shortlists.pounds(weeklyPence), Signings.wageCap(game, own, now != null ? now.toLocalDate() : null))) {
            return Signings.OVER_CAP; // RULE-WAGE: the League's maximum wage
        }
        Committee.WageDecision vote = Committee.approveWage(game, own, Shortlists.pounds(weeklyPence));
        if (vote.voted() && Shortlists.isHuman(game, own)) {
            Signings.post(game, own, now, Signings.MSG_VOTE,
                    LanguageModLoader.format("signing_vote_title", CandidateSources.name(p.getPerson())),
                    LanguageModLoader.format(vote.approved() ? "signing_vote_yes_body" : "signing_vote_no_body",
                            LetterTokens.player(p, CandidateSources.name(p.getPerson())), Signings.money(weeklyPence),
                            com.rndmodgames.futtoboru.engine.finances.BookMoney.text(own, vote.bandWeekly()), vote.yes(), vote.no()));
        }
        if (!vote.approved()) {
            // PT-FIX-RECRUIT: a vote that refuses the stretch must not leave the secretary empty-handed: he counters
            // at the wage he may agree alone (the band), when that is more than the man earns and any earlier counter
            PlayerContract held = own.getContractForPlayer(p.getId());
            int now0 = held != null ? Signings.pence(held.getWeeklyWage()) : 0;
            int band = Signings.pence(vote.bandWeekly());
            if (band > now0 && (a.getCounterPence() == null || band > a.getCounterPence())) {
                a.setCounterPence(band);
                a.setReleased(false);
                return Signings.SENT_BAND;
            }
            return Signings.VOTED_DOWN;
        }
        a.setCounterPence(weeklyPence);
        a.setReleased(false);
        return Signings.SENT;
    }

    /** BUG-05: the answer to a counter-offer, in words (what the row and the toast say). */
    public static String counterAnswer(String result, int weeklyPence) {
        if (Signings.SENT.equals(result)) {
            return LanguageModLoader.format("poach_counter_result_sent", Signings.money(weeklyPence));
        }
        if (Signings.SENT_BAND.equals(result)) {
            return LanguageModLoader.format("poach_counter_result_band", Signings.money(weeklyPence));
        }
        if (Signings.VOTED_DOWN.equals(result)) {
            return LanguageModLoader.format("poach_counter_result_voted_down", Signings.money(weeklyPence));
        }
        if (Signings.OVER_CAP.equals(result)) {
            return LanguageModLoader.getValue("signing_result_over_cap");
        }
        return LanguageModLoader.getValue("poach_counter_result_gone");
    }

    /** The secretary lets him go: he leaves on the day (from 1893: the fee offered is accepted). */
    public static void letGo(Approach a) {
        if (a != null && a.isOpen()) {
            a.setReleased(true);
            a.setCounterPence(null);
            a.setAskedFeePence(null);
        }
    }

    /** RULE-FEE: the fee letter's lines: the fee offered and the rule, and the limit when one is in force. */
    static String feeLetterLines(Club rival, int feePence, LocalDate day) {
        return feeLetterLines(rival, null, feePence, day);
    }

    /** TRF-09: the same for the club approached: a fee across moneys in its own money, with the original and rate */
    static String feeLetterLines(Club rival, Club own, int feePence, LocalDate day) {
        String lines = LanguageModLoader.format("fee_offer_body", rival.getName(),
                TransferMoney.sellerText(rival, own, feePence, day));
        String why = TransferMoney.whyLine(rival, own, feePence, day);
        if (why != null) {
            lines += " " + why;
        }
        String terms = own != null ? CrossBorderFees.termsLine(rival, own, feePence, day) : null; // ECO-10
        if (terms != null) {
            lines += " " + terms;
        }
        String cap = TransferFees.capLine(day);
        return cap != null ? lines + " " + cap : lines;
    }

    /**
     * RULE-FEE: the secretary asks a higher fee. Above the League's limit it is refused and nothing is sent; else the
     * rival answers on the day: it pays up to {@link TransferFees#RIVAL_STRETCH} times its offer and he goes, or it
     * withdraws and he stays.
     *
     * @return {@link TransferFees#ASKED}, {@link TransferFees#OVER_CAP}, {@link TransferFees#NO_FEE} (before 1893)
     *         or {@link Signings#GONE}
     */
    public static String askFee(Approach a, int feePence, LocalDate day) {
        return askFee(null, a, feePence, day);
    }

    /** TRF-09: the same, the limit read in its owner's money when the fee crosses moneys ({@code game} finds the clubs) */
    public static String askFee(SaveGame game, Approach a, int feePence, LocalDate day) {
        if (a == null || !a.isOpen()) {
            return Signings.GONE;
        }
        if (a.getFeePence() == null) {
            return TransferFees.NO_FEE;
        }
        if (game != null ? TransferFees.overCap(game.getClubById(a.getClub()), game.getClubById(a.getOwnClub()),
                feePence, day) : TransferFees.overCap(feePence, day)) {
            return TransferFees.OVER_CAP;
        }
        a.setAskedFeePence(feePence);
        a.setReleased(false);
        a.setCounterPence(null);
        return TransferFees.ASKED;
    }

    /** RULE-FEE: the answer to "ask more", in words (the limit named when it refused). */
    public static String askAnswer(String result, int feePence, LocalDate day) {
        return askAnswer(result, Signings.money(feePence), day);
    }

    /** TRF-09: the same with the fee already in words (in the approached club's money) */
    public static String askAnswer(String result, String feeText, LocalDate day) {
        if (TransferFees.ASKED.equals(result)) {
            return LanguageModLoader.format("fee_ask_result_sent", feeText);
        }
        if (TransferFees.OVER_CAP.equals(result)) {
            String cap = TransferFees.capLine(day);
            return LanguageModLoader.getValue("fee_ask_result_over_cap") + (cap != null ? " " + cap : "");
        }
        return LanguageModLoader.getValue("poach_counter_result_gone");
    }

    /** RULE-FEE: his club refuses the fee: he stays (he cannot go without its consent). */
    public static void refuseFee(Approach a) {
        if (a != null && a.isOpen() && a.getFeePence() != null) {
            a.setStatus(Approach.STAYED);
            a.setReleased(false);
            a.setAskedFeePence(null);
        }
    }

    /** RULE-FEE: the rival meets an asked fee within its stretch, the League's limit and its means. */
    static boolean rivalMeets(Approach a, Club rival, LocalDate day) {
        return rivalMeets(a, rival, null, day);
    }

    /** TRF-09: the same, the limit read in its owner's money when the fee crosses moneys */
    static boolean rivalMeets(Approach a, Club rival, Club own, LocalDate day) {
        int ask = a.getAskedFeePence();
        boolean over = own != null ? TransferFees.overCap(rival, own, ask, day) : TransferFees.overCap(ask, day);
        return ask <= Math.floor(a.getFeePence() * TransferFees.RIVAL_STRETCH) && !over
                && TransferFees.affords(rival, a.getOfferedPence(), ask);
    }

    /** @return the chance he goes */
    static double goes(Approach a, int currentPence) {
        return goes(a, a.getOfferedPence(), currentPence);
    }

    /** TRF-09: the same with the rival's offer read in his club's money ({@code offeredPence}) */
    static double goes(Approach a, int offeredPence, int currentPence) {
        if (a.isReleased()) {
            return 1;
        }
        return goes(offeredPence, keep(a, currentPence));
    }

    /** TRF-18: the chance he goes for {@code offeredPence} (his money) when staying keeps him {@code keepPence} */
    static double goes(int offeredPence, int keepPence) {
        if (keepPence >= offeredPence) {
            return 1 - STAYS_IF_MATCHED;
        }
        double ratio = offeredPence / (double) Math.max(12, keepPence);
        return Math.max(0.05, Math.min(GOES_MAX, GOES_BASE + (ratio - 1) * GOES_PER_RAISE));
    }

    static void resolve(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        for (Approach a : new ArrayList<>(game.getApproaches())) {
            if (!a.isOpen() || a.getDue() == null || a.getDue().toLocalDate().isAfter(today)) {
                continue;
            }
            if (a.isOffer()) {
                AiOffers.due(game, a, now); // GP-01c: a bid the secretary let go is accepted, else it lapses
                continue;
            }
            Club own = game.getClubById(a.getOwnClub());
            Club rival = game.getClubById(a.getClub());
            Player p = Registrations.findMan(game, a.getPlayer());
            PlayerContract c = own != null && p != null ? own.getContractForPlayer(p.getId()) : null;
            if (own == null || rival == null || p == null || c == null || !own.getPlayers().contains(p)) {
                a.setStatus(Approach.STAYED);
                continue;
            }
            int current = Signings.pence(c.getWeeklyWage());
            // TRF-10: a rule that changed since the approach (a body closing its doors) stops the move abroad
            String feeWhy = TransferGates.refusal(p, own, rival, today);
            if (feeWhy == null && TransferWindow.closed(game, rival, own, today)) {
                feeWhy = LanguageModLoader.getValue(Signings.WHY_WINDOW); // ARGD-07: no move while the window is closed
            }
            if (feeWhy == null && a.getFeePence() != null && !a.isReleased()) {
                // RULE-FEE: retain and transfer: he goes only with his club's consent to a fee
                if (a.getAskedFeePence() != null && rivalMeets(a, rival, own, today)) {
                    a.setFeePence(a.getAskedFeePence());
                    a.setReleased(true);
                } else {
                    feeWhy = a.getAskedFeePence() != null
                            ? LanguageModLoader.format("fee_withdrawn_body", rival.getName(),
                                    TransferMoney.sellerText(rival, own, a.getAskedFeePence(), today))
                            : LanguageModLoader.getValue("fee_refused_body");
                }
            }
            int offeredInHis = TransferMoney.pence(rival, own, a.getOfferedPence()); // TRF-09: in his money
            double chance = goes(a, offeredInHis, current);
            String abroadWhy = null;
            if (feeWhy == null && TransferGates.crossBorder(own, rival)) {
                // TRF-11: abroad, the man weighs language and distance as well as the wage (no extra draw)
                ForeignAnswer.Answer fa = ForeignAnswer.of(p, rival, own, offeredInHis, keep(a, current), today);
                chance = fa.weigh(chance);
                abroadWhy = fa.why();
            }
            boolean go = feeWhy == null
                    && root.fork("recruit:poach:answer:" + a.getId()).nextDouble() < chance;
            if (go && !Shortlists.isHuman(game, own) && !canLose(own, p)) {
                go = false; // an AI club never falls under eleven men or a side it can field
            }
            String name = CandidateSources.name(p.getPerson());
            String nameT = LetterTokens.player(p, name); // LINK-ALL-01: the letter's names are links
            String rivalT = LetterTokens.club(rival);
            String body;
            if (!go) {
                a.setStatus(Approach.STAYED);
                if (a.getCounterPence() != null && a.getCounterPence() > current) {
                    c.setWeeklyWage(Shortlists.pounds(a.getCounterPence()));
                }
                body = LanguageModLoader.format("poach_stayed_body", nameT, rivalT, terms(c))
                        + (feeWhy != null ? " " + feeWhy : "");
            } else {
                a.setStatus(Approach.LEFT);
                int season = CandidatePools.poolSeason(game, today);
                boolean consent = Registrations.rule(RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, today,
                        true, rival) != null;
                Registration r = new Registration(p.getId(), rival.getId(), season, now);
                r.setProfessional(true);
                r.setFromClub(own.getId());
                if (consent) {
                    r.setConsent(true);
                    r.setApproval(today.plusDays(Registrations.COUNCIL_DAYS).atStartOfDay());
                    game.getRegistrations().add(r);
                    body = LanguageModLoader.format("poach_left_council_body", nameT, rivalT,
                            GameFormat.mediumDate(r.getApproval().toLocalDate()));
                } else {
                    r.setApproval(now);
                    r.setStatus(Registration.APPROVED);
                    game.getRegistrations().add(r);
                    body = LanguageModLoader.format("poach_left_body", nameT, rivalT);
                    String outlaw = OutlawLeagues.outlawLine(own, rival, today); // TRF-14: read before the move
                    move(game, own, rival, p, r, now);
                    if (outlaw != null) {
                        body += " " + outlaw;
                    }
                }
            }
            if (go && a.getFeePence() != null) {
                body += " " + LanguageModLoader.format("fee_agreed_body",
                        TransferMoney.sellerText(rival, own, a.getFeePence(), today));
                String why = TransferMoney.whyLine(rival, own, a.getFeePence(), today); // TRF-09
                if (why != null) {
                    body += " " + why;
                }
                String terms = CrossBorderFees.termsLine(rival, own, a.getFeePence(), today); // ECO-10
                if (terms != null) {
                    body += " " + terms;
                }
                String share = TransferTerms.shareLine(rival, own, today, a.getFeePence()); // TRF-08, ARGD-07
                if (share != null) {
                    body += " " + share;
                }
            }
            if (abroadWhy != null) {
                body += " " + abroadWhy; // TRF-11: why he went abroad, or would not
            }
            if (Shortlists.isHuman(game, own)) {
                Signings.postAbout(game, own, now, MSG_OUTCOME, LanguageModLoader.format("poach_outcome_title", name), body,
                        p, rival);
            } else if (Shortlists.isHuman(game, rival)) {
                // TRF-11: the player's own approach abroad: the answer comes to the buyer
                Signings.postAbout(game, rival, now, MSG_OUTCOME, LanguageModLoader.format("poach_outcome_title", name),
                        LanguageModLoader.format(go ? "trf11_bought_left" : "trf11_bought_stayed", nameT,
                                rivalT, LetterTokens.club(own)) + (feeWhy != null ? " " + feeWhy : "")
                                + (abroadWhy != null ? " " + abroadWhy : ""), p, own);
            }
        }
    }

    /** @return what he keeps by staying: his wage, or his club's counter-offer above it */
    static int keep(Approach a, int currentPence) {
        return a.getCounterPence() != null ? Math.max(a.getCounterPence(), currentPence) : currentPence;
    }

    // ------------------------------------------------------------------------------------------------ TRF-11 abroad

    /** TRF-11: the result of the player's own approach abroad */
    public static final String ABROAD_SENT = "abroad-sent";
    public static final String ABROAD_REFUSED = "abroad-refused";
    public static final String ABROAD_BUSY = "abroad-busy";
    public static final String ABROAD_CANNOT_PAY = "abroad-cannot-pay";

    /** TRF-11: one man the player's club may approach abroad, with his club and the gates' and his answer's lines. */
    public record AbroadMan(Player man, Club club, String country, ForeignAnswer.Answer answer,
            SellWilling.Result sale) {

        /** @return TRF-18: the market's verdict on him (eligibility, willingness) as our club would approach him */
        public MarketVerdict.Verdict verdict(Club mine, LocalDate day) {
            return MarketVerdict.target(man, club, mine, day);
        }
    }

    /**
     * TRF-18: the fee our approach to a man abroad would carry, as {@link #approachAbroad} draws it (the same stream,
     * so no other moves): null for none (before retain and transfer, or amateurs), -1 when we could not pay it.
     */
    public static Integer abroadFee(SaveGame game, Club mine, Club own, Player p, LocalDate day, RandomSource root) {
        int wage = ContractBand.shillings(own.getContractForPlayer(p.getId()).getWeeklyWage());
        int offered = TransferMoney.shillings(own, mine, (int) Math.ceil(Math.max(1, wage) * RAISE_MIN));
        return fee(game, mine, own, p, offered * 12, day, root);
    }

    /**
     * TRF-11 (TRANSFERS_ABROAD 8, Q9): the men of clubs in other countries the club may approach: professionals his
     * club could spare, not lent, not pending, not already approached, and only where the three gates pass on the day
     * (residency, TRF-12, inside the entry gate). Best first by the club's own judges; at most {@code limit}.
     */
    public static List<AbroadMan> abroad(SaveGame game, Club mine, LocalDate day, RandomSource root, int limit) {
        return abroad(game, mine, day, root, limit, false);
    }

    /**
     * POL-08: the same, with {@code willingOnly} the men whose club would not sell ({@link SellWilling}) are left out
     * before the limit is cut, so the list is not mostly refusals.
     */
    public static List<AbroadMan> abroad(SaveGame game, Club mine, LocalDate day, RandomSource root, int limit,
            boolean willingOnly) {
        List<AbroadMan> out = new ArrayList<>();
        if (game == null || mine == null || mine.getId() == null || day == null) {
            return out;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || club.getId().equals(mine.getId()) || !TransferGates.crossBorder(club, mine)
                    || !LeagueDetail.hasMen(game, club)) { // LD-12: a Scores/Names level lists nobody
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (approachable(game, club, p) && TransferGates.allowed(p, club, mine, day)) {
                    int wage = ContractBand.shillings(club.getContractForPlayer(p.getId()).getWeeklyWage());
                    int offer = (int) Math.ceil(Math.max(1, wage) * RAISE_MIN) * 12;
                    SellWilling.Result sale = SellWilling.check(game, mine, club, p, day);
                    if (willingOnly && !sale.willing()) {
                        continue;
                    }
                    out.add(new AbroadMan(p, club, ContractCalendar.countryOf(club),
                            ForeignAnswer.of(p, mine, club, offer, Math.max(12, wage * 12), day), sale));
                }
            }
        }
        ClubJudges judges = ClubJudges.of(game, mine, root);
        out.sort(Comparator.comparingDouble((AbroadMan m) -> -judges.ability(m.man()))
                .thenComparing(m -> m.man().getId()));
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    /** LD-12: the language key of the Abroad list's line for a league abroad with no men in this world */
    public static final String ABROAD_NO_MEN = "ld12_abroad_no_men";

    /**
     * LD-12 (LEAGUE_DETAIL 3.6): why the Abroad list holds nobody from some leagues: one line per league abroad whose
     * detail holds no men (Scores, Names or Off): the manifest leagues shown as background scores, then the leagues
     * (else countries) of clubs abroad skipped for their level; in that order, each name once.
     */
    public static List<String> abroadNoMen(SaveGame game, Club mine) {
        java.util.Set<String> where = new java.util.LinkedHashSet<>();
        if (game == null || mine == null) {
            return List.of();
        }
        for (String id : com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.running(game)) {
            where.add(LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.entry(id).textKey()));
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || club.getId().equals(mine.getId()) || !TransferGates.crossBorder(club, mine)
                    || LeagueDetail.hasMen(game, club)) {
                continue;
            }
            com.rndmodgames.futtoboru.data.League league = Leagues.of(game, club);
            String name = league != null && league.getName() != null ? league.getName()
                    : club.getCountry() != null && club.getCountry().getCommonName() != null
                            ? club.getCountry().getCommonName() : club.getName();
            if (name != null) {
                where.add(name);
            }
        }
        List<String> out = new ArrayList<>();
        for (String w : where) {
            out.add(LanguageModLoader.format(ABROAD_NO_MEN, w));
        }
        return out;
    }

    /**
     * TRF-11 (D31): the player's club approaches a man abroad by the same approach AI clubs make: his wage times
     * {@link #RAISE_MIN} in our money, a fee from 1893, the gates checked first; his club answers at once
     * ({@link #answerAsClub}), the man on the day ({@link #resolve}, the answer letter to us).
     *
     * @return {@link #ABROAD_SENT}, {@link #ABROAD_REFUSED} (his club will not sell), {@link #ABROAD_BUSY},
     *         {@link #ABROAD_CANNOT_PAY}, a gate's why line, or {@link Signings#GONE}
     */
    public static String approachAbroad(SaveGame game, Club mine, Club own, Player p, LocalDateTime now,
            RandomSource root) {
        LocalDate day = now.toLocalDate();
        if (game == null || mine == null || own == null || p == null || !TransferGates.crossBorder(own, mine)) {
            return Signings.GONE;
        }
        // POL-08: the check the Abroad list shows; a fee refusal is answered by his club below, as AI clubs get it
        SellWilling.Result sale = SellWilling.check(game, mine, own, p, day);
        if (sale.reason() == SellWilling.Reason.NOT_ON_MARKET || sale.reason() == SellWilling.Reason.CANNOT_SPARE) {
            return Signings.GONE;
        }
        if (sale.reason() == SellWilling.Reason.GATE) {
            return sale.why();
        }
        if (rivalBusy(game, mine)) {
            return ABROAD_BUSY;
        }
        int wage = ContractBand.shillings(own.getContractForPlayer(p.getId()).getWeeklyWage());
        int offered = TransferMoney.shillings(own, mine, (int) Math.ceil(Math.max(1, wage) * RAISE_MIN));
        if (!canPay(game, mine, offered, day)) {
            return ABROAD_CANNOT_PAY;
        }
        Integer fee = fee(game, mine, own, p, offered * 12, day, root);
        if (fee != null && fee < 0) {
            return ABROAD_CANNOT_PAY;
        }
        Approach a = make(game, mine, own, p, offered * 12, now, fee);
        answerAsClub(game, a, own, p, now);
        return a.isOpen() || Approach.LEFT.equals(a.getStatus()) ? ABROAD_SENT : ABROAD_REFUSED;
    }

    /** TRF-11: the result of {@link #approachAbroad} in words */
    public static String abroadAnswer(String result, String name, LocalDate due) {
        if (ABROAD_SENT.equals(result)) {
            return LanguageModLoader.format("trf11_result_sent", name, GameFormat.mediumDate(due));
        }
        if (ABROAD_REFUSED.equals(result)) {
            return LanguageModLoader.format("trf11_result_refused", name);
        }
        if (ABROAD_BUSY.equals(result)) {
            return LanguageModLoader.getValue("trf11_result_busy");
        }
        if (ABROAD_CANNOT_PAY.equals(result)) {
            return LanguageModLoader.format("trf11_result_cannot_pay", name);
        }
        if (Signings.GONE.equals(result)) {
            return LanguageModLoader.getValue("poach_counter_result_gone");
        }
        return result; // a gate's why line
    }

    /**
     * He moves from {@code from} to {@code to} (a consented or free move after an approach): off the old club's squad,
     * sheet and books, onto the new club's on the terms the rival offered, which repays the retaining fees.
     */
    static void move(SaveGame game, Club from, Club to, Player p, Registration r, LocalDateTime now) {
        Approach a = null;
        for (Approach x : game.getApproaches()) {
            if (p.getId().equals(x.getPlayer()) && to.getId().equals(x.getClub()) && from.getId().equals(x.getOwnClub())) {
                a = x;
            }
        }
        PlayerContract old = from.getContractForPlayer(p.getId());
        from.getPlayers().remove(p);
        if (old != null) {
            from.getPlayerContracts().remove(old);
        }
        if (from.getTeamSheet() != null) {
            TeamSheets.standing(from);
        }
        // FIX-DISMISS: a man registered in April whose move the council approves after the 1 May rollover is engaged
        // for the running season (his old club re-engaged him for it), not for the one that has ended
        int season = Math.max(r.getSeason() != null ? r.getSeason() : ContractCalendar.seasonOf(now.toLocalDate()),
                CandidatePools.poolSeason(game, now.toLocalDate()));
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(to.getId());
        c.setSeason(ContractCalendar.contractSeason(to, season, now.toLocalDate())); // FIX-CAL-COUNTRY
        c.setStartDate(now);
        c.setEndDate(ContractCalendar.seasonEnd(to, c.getSeason()));
        c.setContractLengthMonths((int) Math.max(1, ChronoUnit.MONTHS.between(now, c.getEndDate())));
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(a != null ? Shortlists.pounds(a.getOfferedPence())
                : old != null ? TransferMoney.convert(from, to, old.getWeeklyWage()) : BigDecimal.ZERO);
        // TRF-09: terms carried over are turned into the new club's money (ECO-11: terms are book money)
        c.setSummerWage(old != null ? TransferMoney.convert(from, to, old.getSummerWage()) : BigDecimal.ZERO);
        c.setIsActive(true);
        // TRF-04: the era's term for him at his new club (one season before the multi-season era)
        com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.apply(c, to, p, now.toLocalDate());
        Residency.arrive(p, from, to, now.toLocalDate()); // TRF-12: a move abroad starts his residency clock
        StateFootball.turnedPro(p, to, true, now.toLocalDate()); // TRF-15: a strict amateur paid abroad is lost
        OutlawLeagues.outlaw(p, from, to, now.toLocalDate()); // TRF-14: an El Dorado move makes him an outlaw
        to.getPlayers().add(p);
        to.addPlayerContract(c);
        com.rndmodgames.futtoboru.engine.records.Career.manSigned(game, to);
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(to.getId());
            p.getPerson().setPreviousClubId(from.getId());
        }
        if (a != null && a.getFeePence() != null && a.getFeePence() > 0) {
            // RULE-FEE: the transfer fee his club accepted passes at the move
            if (TransferMoney.crossed(to, from)) {
                // TRF-09 / ECO-10: set in the seller's money, recorded in US$, each payment converted on its day,
                // one memo on both ledgers; instalments and exchange-control delays paid later by the daily step
                CrossBorderFees.settle(game, a, to, from, p, now);
            } else {
                Shortlists.book(to, a.getFeePence(), now);
                Shortlists.receive(from, a.getFeePence(), now);
            }
            // TRF-08: the man's share of the fee, paid by the buyer (none before the market names one)
            TransferTerms.book(to, from, p, c, a.getFeePence(), now); // ARGD-07: or the seller, by its law
        }
        int fee = Registrations.retainingFeePence(Registrations.countryOf(to), now.toLocalDate());
        if (fee > 0) {
            Shortlists.book(to, fee, now);
            Shortlists.receive(from, fee, now);
        }
    }

    private static String terms(PlayerContract c) {
        return Signings.money(Signings.pence(c.getWeeklyWage()));
    }
}
