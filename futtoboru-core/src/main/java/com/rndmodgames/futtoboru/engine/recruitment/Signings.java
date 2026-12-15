package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.WageCap;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.TurnProfessional;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PlayerProfessionAssigner;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-07 (docs/design/RECRUITMENT_AND_TRIALS.md §6): offers and signings, for every club (D31). A club puts terms to a
 * man of its shortlist ({@link #send}): amateur (expenses) or professional (a weekly wage, summer pay or none, a job
 * found, a signing-on present). A wage above the committee's band goes to the committee's vote first (G-05
 * {@link Committee#approveWage}; the player gets the vote by letter). The man answers by letter in 1-3 days: he
 * accepts, refuses with a reason, or asks for more. His wants are seeded per man ({@link #wants}); the club's standing
 * and the distance from home raise what he asks. A man who accepts joins the squad with a G-04 engagement, leaves the
 * pools and the shortlists, and is registered by the season's rules ({@link Registrations}). AI clubs short of men
 * offer to the best man of their list each Monday by the same path; the player's men are approached in the close
 * season before 1893 ({@link Poaching}).
 *
 * <p>Randomness: {@code fork("recruit:wants:<man>")}, {@code fork("recruit:offer:<club>:<man>:<round>")} (answer day
 * and answer), {@code fork("recruit:ai-sign:<club>:<day>")}. All numbers are placeholders (D30 A3).
 */
public final class Signings {

    public static final String MSG_OFFER = "RECRUIT_OFFER_ANSWER";
    public static final String MSG_VOTE = "RECRUIT_COMMITTEE_VOTE";

    // results of send()
    public static final String SENT = "sent";
    public static final String GONE = "gone";
    /** a counter-offer the committee voted down, sent instead at the wage the secretary may agree alone */
    public static final String SENT_BAND = "sent_band";
    public static final String TOO_YOUNG = "too_young";
    public static final String WAITING = "waiting";
    public static final String NO_PROFESSIONALS = "no_professionals";
    /** ARG-PLAY-3 (D71 Q4): the club's body is strictly amateur: no paid terms */
    public static final String AMATEUR_BODY = "amateur_body";
    public static final String VOTED_DOWN = "voted_down";
    /** RULE-WAGE: a wage above the League's maximum wage; nothing sent */
    public static final String OVER_CAP = "over_cap";
    /** TRF-08: more on signing than the club's market allows; nothing sent */
    public static final String SIGNING_ON_OVER_CAP = "signing_on_over_cap";
    /** TRF-10: a man registered with a club abroad whose move the three gates refuse; nothing sent */
    public static final String GATE = "gate";
    /** ARGD-07: the club's (or the man's club's) signing window is closed ({@link TransferWindow}) */
    public static final String WINDOW_CLOSED = "window_closed";

    // refusal reasons (bundle keys signing_reason_<id>)
    public static final String REASON_WAGE = "wage";
    public static final String REASON_FAR = "far";
    public static final String REASON_SMALL_CLUB = "small_club";
    public static final String REASON_HAGGLED = "haggled";
    public static final String REASON_GENTLEMAN = "gentleman";
    public static final String REASON_WANTS_WAGE = "wants_wage";
    public static final String REASON_SFA_BAN = "sfa_ban";
    public static final String REASON_ENGAGED = "engaged";
    /** TRF-08: less money on signing than he expects ({@link Offer#getSigningOnWantedPence()} names it) */
    public static final String REASON_SIGNING_ON = "signing_on";

    /** Jobs a club can find a man (bundle keys signing_job_<id>) and their weekly wage in pence (placeholders). */
    public static final List<String> JOBS = List.of("mill", "works", "pub", "shop");
    static final int[] JOB_PENCE = { 216, 240, 180, 168 };

    /** D28 Q9: the youngest a man may sign */
    public static final int MIN_AGE = CandidatePools.MIN_AGE;
    static final int ANSWER_MIN_DAYS = 1;
    static final int ANSWER_MAX_DAYS = 3;
    /** a man's wish for a job found, and what a found job is worth to him (a share of its year's wage) */
    static final double JOB_WISH = 0.5;
    static final double JOB_WORTH_WISHED = 0.6;
    static final double JOB_WORTH = 0.15;
    /** a Scot offered professional terms before 1893 fears the SFA's ban this often */
    static final double SFA_FEAR = 0.3;
    /** an offer this far below what he wants gets "ask for more", lower a refusal */
    static final double ASK_FLOOR = 0.75;
    /** an amateur at heart takes amateur terms near home this often; any other man this often (young and local) */
    static final double GENTLEMAN_ACCEPTS = 0.85;
    static final double AMATEUR_TERMS_ACCEPTED = 0.3;
    /** the least a professional asks a week in shillings (a club with no wage band) */
    static final int MIN_ASK_SHILLINGS = 10;
    /** what the club's standing adds to what he asks: a League club nothing, another club, an amateur club */
    static final double STANDING_OTHER = 1.1;
    static final double STANDING_AMATEUR = 1.25;
    /** ALL-01e: an Alliance club, between a League club and any other (placeholder, D30) */
    static final double STANDING_ALLIANCE = 1.05;
    /** what a move adds: from another region (times how much he minds), a Scot coming south */
    static final double MOVE = 0.15;
    static final double SCOT_SOUTH = 0.1;
    /** an AI club over its band offers up to this much more when a man asks */
    static final double AI_STRETCH = 1.25;
    /** an AI club signs from its list while it has fewer men than its band's minimum squad plus this (placeholder) */
    static final int AI_OVER_MINIMUM = 2;
    /** an AI club withdraws an open offer, or a reply it never followed, after this many days (R-07w, placeholder) */
    static final int AI_STALE_DAYS = 14;
    /** AIP-02: an AI club strengthens its side while it has fewer than its squad size plus this many men (placeholder) */
    static final int AI_IMPROVE_ROOM = 6;
    /** AIP-02: ... and has signed fewer than this many men this season (placeholder, D30; aims at 2-5 a season) */
    static final int AI_SIGNINGS_A_SEASON = 5;
    /**
     * AIP-02: how much better (ability, 0-1) its judges must rate a man than the weakest regular of his line
     * (placeholder, D30). FIX-RED-SLOW-1210: 0.01 -> 0.005. ENGREV-17 (ba91caa6b, 9 Dec) took the gatemen's expected loss
     * off every gate forecast, so the AI's forecasts now match the takings it books; its money and its weekly lists moved
     * and the seeded 1888 run's League clubs fell to 1.92 men a season (23 of 24 needed), below AIP-02's 2-5 aim; the
     * forecast change kept as right, the margin recalibrated to the aim (seed 1: 1.92 and 2.25 men a club, 2.08 a
     * season; AI debt within FIX-AIDEBT's caps).
     */
    static final double AI_IMPROVE_MARGIN = 0.005;

    private Signings() {
    }

    // ------------------------------------------------------------------------------------------------ wants

    /** A man's seeded wants: greed (times his asking wage), a job found, how he minds a move, rounds he haggles. */
    public record Wants(double greed, boolean job, double home, int patience) {
    }

    public static Wants wants(Player p, RandomSource root) {
        RandomSource r = root.fork("recruit:wants:" + p.getId());
        double greed = 0.9 + 0.4 * r.nextDouble();
        boolean job = r.nextDouble() < JOB_WISH;
        double home = r.nextDouble();
        int patience = 1 + r.nextInt(3);
        return new Wants(greed, job, home, patience);
    }

    /** @return true for a man who plays for the love of it (an amateur of the pools): he signs no professional form */
    public static boolean gentleman(SaveGame game, Player p) {
        if (p.isGentlemanAmateur()) {
            return true; // AMATEUR-PRO-2: he stays one once in a squad
        }
        Candidate c = Perception.candidateOf(game, p);
        return c != null && "amateur".equals(c.getSourceKind());
    }

    /** 1.0 for a man of the club's region; more for one who must move (and a Scot coming south) */
    static double distance(SaveGame game, Club club, Player p, Wants w) {
        PoolRegion own = CandidatePools.regionOf(game, club);
        Candidate c = Perception.candidateOf(game, p);
        String region = c != null ? c.getRegion() : null;
        if (region == null && p.getPerson() != null && p.getPerson().getPreviousClubId() != null) {
            Club late = game.getClubById(p.getPerson().getPreviousClubId());
            PoolRegion r = late != null ? CandidatePools.regionOf(game, late) : null;
            region = r != null ? r.dataId() : null;
        }
        if (own != null && own.dataId().equals(region)) {
            return 1.0;
        }
        double d = 1.0 + MOVE * w.home();
        if (Registrations.isScottish(game, p) && (own == null || !com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoachSource(own.country()))) {
            d += SCOT_SOUTH;
        }
        return d;
    }

    static double standing(SaveGame game, Club club, int season) {
        String s = ContractManager.standingOf(game, club, season);
        if (ContractBand.AMATEUR.equals(s)) {
            return STANDING_AMATEUR;
        }
        if (ContractBand.ALLIANCE.equals(s)) {
            return STANDING_ALLIANCE;
        }
        return ContractBand.OTHER.equals(s) ? STANDING_OTHER : 1.0;
    }

    /** @return the weekly wage (whole shillings) he wants from this club for the season */
    public static int wantedShillings(SaveGame game, Club club, Player p, LocalDate day, RandomSource root) {
        return wantedShillings(game, club, p, day, wants(p, root));
    }

    /** SIGN-UX-02: {@link #wantedShillings} for given wants (the fair-offer band tries the extremes of his hidden wants) */
    static int wantedShillings(SaveGame game, Club club, Player p, LocalDate day, Wants w) {
        int season = CandidatePools.poolSeason(game, day);
        ContractBand band = ContractManager.bandOf(game, club, season);
        int asking = Math.max(MIN_ASK_SHILLINGS, ContractBand.shillings(ContractTerms.askingWage(p, band, day)));
        int wanted = (int) Math.ceil(asking * w.greed() * standing(game, club, season) * distance(game, club, p, w));
        // RULE-WAGE: no man asks a League club for more than it may pay him
        return WageCap.clampShillings(wanted, WageCap.forClub(game, club, season));
    }

    /** RULE-WAGE: the League's maximum wage binding {@code club} for an offer made on {@code day}, or null. */
    public static BigDecimal wageCap(SaveGame game, Club club, LocalDate day) {
        return game == null || club == null || day == null ? null
                : WageCap.forClub(game, club, CandidatePools.poolSeason(game, day));
    }

    // ------------------------------------------------------------------------------------------------ offers

    /** Default terms for the form: professional at the middle of the club's band (if it pays), else amateur. */
    public static Offer draft(SaveGame game, Club club, Player p, LocalDateTime now) {
        LocalDate day = now.toLocalDate();
        ContractBand band = ContractManager.bandOf(game, club, CandidatePools.poolSeason(game, day));
        boolean pro = Registrations.professionalsAllowed(game, club, day) && band.getSeasonWageMax().signum() > 0;
        Offer o = new Offer(club.getId(), p.getId(), pro ? Offer.PROFESSIONAL : Offer.AMATEUR);
        int mid = (ContractBand.shillings(band.getSeasonWageMin()) + ContractBand.shillings(band.getSeasonWageMax())) / 2;
        o.setWeeklyPence(Math.max(MIN_ASK_SHILLINGS, mid) * 12);
        o.setExpensesPence(pence(band.getAmateurExpenses()));
        return o;
    }

    /** The form's terms after a last offer: what he asked for on the same terms, else {@link #draft}. */
    public static Offer redraft(SaveGame game, Club club, Player p, Offer last, LocalDateTime now) {
        Offer o = draft(game, club, p, now);
        if (last != null && Offer.ASKED.equals(last.getStatus()) && last.getAskedPence() != null) {
            o.setKind(last.getKind());
            o.setWeeklyPence(last.getAskedPence());
            o.setSummerPence(last.getSummerPence());
            o.setJob(last.getJob());
            o.setJobPence(last.getJobPence());
            o.setSigningOnPence(last.getSigningOnPence());
        } else if (last != null && REASON_SIGNING_ON.equals(last.getReason()) && last.getSigningOnWantedPence() != null) {
            // TRF-08: refused for the money on signing: the same terms with the sum he named
            o.setKind(last.getKind());
            o.setWeeklyPence(last.getWeeklyPence());
            o.setSummerPence(last.getSummerPence());
            o.setJob(last.getJob());
            o.setJobPence(last.getJobPence());
            o.setSigningOnPence(TransferTerms.clamp(club, now.toLocalDate(), last.getSigningOnWantedPence()));
        }
        return o;
    }

    /** Steps the form's terms: the kind, a wage (whole shillings), summer pay on/off, a job found, signing-on. */
    public static void setKind(Offer o, boolean professional) {
        o.setKind(professional ? Offer.PROFESSIONAL : Offer.AMATEUR);
    }

    /** AMATEUR-PRO: the form's terms as a semi-professional's (a smaller wage, no summer pay). */
    public static void setSemiProfessional(Offer o) {
        o.setKind(Offer.SEMI_PROFESSIONAL);
        o.setSummerPence(0);
    }

    public static void stepWage(Offer o, int shillings) {
        o.setWeeklyPence(Math.max(12, o.getWeeklyPence() + shillings * 12));
        if (o.getSummerPence() > 0 && !o.isSemiProfessional()) {
            o.setSummerPence(summerOf(o.getWeeklyPence()));
        }
    }

    public static void stepExpenses(Offer o, int pence) {
        o.setExpensesPence(Math.max(0, o.getExpensesPence() + pence));
    }

    public static void stepSigningOn(Offer o, int shillings) {
        o.setSigningOnPence(Math.max(0, o.getSigningOnPence() + shillings * 12));
    }

    /** TRF-08: the same, never past the limit binding the club on {@code day} (none: as above). */
    public static void stepSigningOn(Offer o, int shillings, Club club, LocalDate day) {
        stepSigningOn(o, shillings);
        o.setSigningOnPence(TransferTerms.clamp(club, day, o.getSigningOnPence()));
    }

    public static void toggleSummer(Offer o) {
        if (o.isSemiProfessional()) {
            return; // a semi-professional has no summer pay
        }
        o.setSummerPence(o.getSummerPence() > 0 ? 0 : summerOf(o.getWeeklyPence()));
    }

    /** No job, then each of {@link #JOBS} in turn. */
    public static void nextJob(Offer o) {
        int i = o.getJob() == null ? 0 : JOBS.indexOf(o.getJob()) + 1;
        if (i >= JOBS.size()) {
            o.setJob(null);
            o.setJobPence(0);
        } else {
            o.setJob(JOBS.get(i));
            o.setJobPence(JOB_PENCE[i]);
        }
    }

    /** summer pay: about 45% of the season wage, whole shillings (Holt 1888: 20s on 45s) */
    static int summerOf(int weeklyPence) {
        return Math.max(12, (int) Math.round(weeklyPence / 12.0 * SUMMER_SHARE) * 12);
    }

    static final double SUMMER_SHARE = 0.45;

    /** @return the club's open offer to the man, or null */
    public static Offer openOffer(SaveGame game, Long club, Long player) {
        for (Offer o : game.getOffers()) {
            if (o.isOpen() && club != null && club.equals(o.getClub()) && player != null && player.equals(o.getPlayer())) {
                return o;
            }
        }
        return null;
    }

    /**
     * R-07w: the club takes back its open offer to the man (the player's Withdraw, an AI club's stale offer). Nothing is
     * owed; the man answers nothing and is free to hear other clubs, and the club may put new terms (a later round).
     *
     * @return true when an open offer was withdrawn
     */
    public static boolean withdraw(SaveGame game, Club club, Long player) {
        Offer o = club != null ? openOffer(game, club.getId(), player) : null;
        if (o == null) {
            return false;
        }
        o.setStatus(Offer.WITHDRAWN);
        o.setDue(null);
        return true;
    }

    /** @return the club's last offer to the man (any status), or null */
    public static Offer lastOffer(SaveGame game, Long club, Long player) {
        Offer last = null;
        for (Offer o : game.getOffers()) {
            if (club != null && club.equals(o.getClub()) && player != null && player.equals(o.getPlayer())) {
                last = o;
            }
        }
        return last;
    }

    /**
     * Puts the terms to the man. A professional wage above the committee's band is voted on first (the player's club
     * gets the vote by letter); voted down, the offer is not sent.
     *
     * @return {@link #SENT}, or why not ({@link #GONE}, {@link #TOO_YOUNG}, {@link #WAITING},
     *         {@link #NO_PROFESSIONALS}, {@link #VOTED_DOWN})
     */
    public static String send(SaveGame game, Club club, Offer offer, LocalDateTime now, RandomSource root) {
        Player p = Shortlists.man(game, offer.getPlayer());
        if (p == null || p.getPerson() == null) {
            return GONE;
        }
        LocalDate day = now.toLocalDate();
        if (p.getPerson().getCurrentClubId() != null && bidRoute(whyNot(game, club, p, day))) {
            return GONE; // SIGN-FIX: another club's man is bid for, not offered terms (he would sit in two squads)
        }
        if (p.getPerson().getBirthDate() != null && CandidatePools.age(p.getPerson(), now) < MIN_AGE) {
            return TOO_YOUNG;
        }
        if (openOffer(game, club.getId(), p.getId()) != null) {
            return WAITING;
        }
        if (offer.isPaid() && com.rndmodgames.futtoboru.engine.era.Amateurism.strict(game, club, day)) {
            return AMATEUR_BODY; // ARG-PLAY-3: the body is strictly amateur (no wages)
        }
        if (offer.isPaid() && !Registrations.professionalsAllowed(Registrations.countryOf(club), day)) {
            return NO_PROFESSIONALS; // FIX-1211a (D80): by the club's own country's rules
        }
        if (offer.isPaid() && WageCap.over(Shortlists.pounds(offer.getWeeklyPence()), wageCap(game, club, day))) {
            return OVER_CAP; // RULE-WAGE: the League's rule, before any vote; nothing is stored
        }
        if (offer.isPaid() && TransferTerms.overCap(club, day, offer.getSigningOnPence())) {
            return SIGNING_ON_OVER_CAP; // TRF-08: the signing-on limit, before any vote; nothing is stored
        }
        if (gateRefuses(game, club, p, day)) {
            return GATE; // TRF-10: the three gates of a move abroad (a free man at home never asks them)
        }
        if (windowClosed(game, club, p, day)) {
            return WINDOW_CLOSED; // ARGD-07: no signing while the window is closed (the AFA's Nacional)
        }
        Offer last = lastOffer(game, club.getId(), p.getId());
        offer.setClub(club.getId());
        offer.setId(game.getIdAllocator().nextId());
        offer.setRound(last != null ? last.getRound() + 1 : 1);
        offer.setMade(now);
        if (!offer.isPaid()) {
            offer.setWeeklyPence(0);
            offer.setSummerPence(0);
            offer.setJob(null);
            offer.setJobPence(0);
            offer.setSigningOnPence(0);
        } else {
            offer.setExpensesPence(0);
            if (offer.isSemiProfessional()) {
                offer.setSummerPence(0);
            }
            // FIX-RED: an offer sent before the committee's first day (a new game's day one) went to a vote of nobody,
            // an automatic 0-1; the committee is made here as its first day would make it (same seeded members)
            if (root != null && game.getGameDate() != null) {
                com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(game, club, root);
            }
            BigDecimal weekly = Shortlists.pounds(offer.getWeeklyPence());
            Committee.WageDecision vote = Committee.approveSigning(game, club, weekly); // FIX-DISMISS: money in hand
            if (vote.voted() && Shortlists.isHuman(game, club)) {
                String body = vote.shortOfMoney()
                        ? LanguageModLoader.format(vote.approved() ? "signing_vote_money_yes_body" : "signing_vote_money_no_body",
                                LetterTokens.player(p, CandidateSources.name(p.getPerson())), money(club.getId(), offer.getWeeklyPence()),
                                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO),
                                vote.yes(), vote.no(), com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, needed(club, weekly)))
                        : LanguageModLoader.format(vote.approved() ? "signing_vote_yes_body" : "signing_vote_no_body",
                                LetterTokens.player(p, CandidateSources.name(p.getPerson())), money(club.getId(), offer.getWeeklyPence()),
                                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, vote.bandWeekly()), vote.yes(), vote.no());
                post(game, club, now, MSG_VOTE, LanguageModLoader.format("signing_vote_title",
                        CandidateSources.name(p.getPerson())), body);
            }
            if (!vote.approved()) {
                offer.setStatus(Offer.VOTED_DOWN);
                game.getOffers().add(offer);
                return VOTED_DOWN;
            }
        }
        // CAREER-11: an interpreter's fee is charged now (an AI club takes one when it can pay)
        com.rndmodgames.futtoboru.engine.career.CareerLanguages.settle(game, club, offer, p.getPerson(), Shortlists.isHuman(game, club), now);
        RandomSource rng = root.fork("recruit:offer:" + club.getId() + ":" + p.getId() + ":" + offer.getRound());
        offer.setDue(day.plusDays(rng.nextInt(ANSWER_MIN_DAYS, ANSWER_MAX_DAYS + 1)).atStartOfDay());
        offer.setStatus(Offer.SENT);
        game.getOffers().add(offer);
        return SENT;
    }

    /** TRF-10: true when the man is held by a club abroad and the three gates refuse his move to {@code club} */
    static boolean gateRefuses(SaveGame game, Club club, Player p, LocalDate day) {
        Long held = Registrations.registeredElsewhere(game, p, club, CandidatePools.poolSeason(game, day));
        Club from = held != null ? game.getClubById(held) : null;
        return from != null && (!TransferGates.allowed(p, from, club, day)
                || Pase.blocks(game, from, club, p, day)); // ARG-RULES: his club's pase, sold or released first
    }

    /** ARGD-07: true when the club's window, or that of the club holding the man, is closed on {@code day} */
    static boolean windowClosed(SaveGame game, Club club, Player p, LocalDate day) {
        Long held = p != null ? Registrations.registeredElsewhere(game, p, club, CandidatePools.poolSeason(game, day))
                : null;
        return TransferWindow.closed(game, club, held != null ? game.getClubById(held) : null, day);
    }

    // ------------------------------------------------------------------------------------------------ why not (WHYNOT)

    /** WHYNOT: bundle keys for why the club cannot make this man an offer now (read-only, see {@link #whyNot}). */
    public static final String WHY_GONE = "signing_why_gone";
    public static final String WHY_OWN = "signing_why_own";
    public static final String WHY_TOO_YOUNG = "signing_why_too_young";
    public static final String WHY_WAITING = "signing_why_waiting";
    public static final String WHY_ELSEWHERE = "signing_why_elsewhere";
    public static final String WHY_PASE = "signing_why_pase";
    public static final String WHY_WINDOW = "signing_why_window";
    public static final String WHY_NO_PROFESSIONALS = "signing_why_no_professionals";

    /**
     * WHYNOT (2026-12-03 playtest, "say quickly why I cannot sign them"): in one plain line, why {@code club} cannot
     * offer this man terms now, or null when it may. Read-only: it surfaces the very checks {@link #send} already
     * makes (too young, an offer already out) and the FA registration rules ({@link Registrations}) so the player
     * reads the reason beside the greyed action instead of a bare "no". No eligibility is changed here.
     *
     * @return a bundle key ({@code WHY_*}), or null when the club may make him an offer
     */
    public static String whyNot(SaveGame game, Club club, Player man, LocalDate day) {
        if (game == null || club == null || man == null || man.getId() == null || man.getPerson() == null) {
            return WHY_GONE;
        }
        if (club.getPlayers().contains(man) || club.getContractForPlayer(man.getId()) != null) {
            return WHY_OWN; // already engaged to us: there is no offer to make
        }
        if (man.getPerson().getBirthDate() != null && CandidatePools.age(man.getPerson(), day.atStartOfDay()) < MIN_AGE) {
            return WHY_TOO_YOUNG;
        }
        if (openOffer(game, club.getId(), man.getId()) != null) {
            return WHY_WAITING;
        }
        Long held = Registrations.registeredElsewhere(game, man, club, CandidatePools.poolSeason(game, day));
        if (TransferWindow.closed(game, club, held != null ? game.getClubById(held) : null, day)) {
            return WHY_WINDOW; // ARGD-07: no signings during the competition that closes the window
        }
        if (held != null && Pase.blocks(game, game.getClubById(held), club, man, day)) {
            return WHY_PASE; // ARG-RULES: the club owns his pase
        }
        if (held != null) {
            return WHY_ELSEWHERE; // another club's registered man this season: an approach, not an offer form
        }
        return null;
    }

    /** SIGN-FIX-01/02: true when {@code why} (from {@link #whyNot}) says he is another club's man: the way in is a bid */
    public static boolean bidRoute(String why) {
        return WHY_ELSEWHERE.equals(why) || WHY_PASE.equals(why);
    }

    /**
     * WHYNOT: when the club may sign the man but only as an amateur, because professionals are not engaged yet (the era
     * rule), the one line that says so, so "offer him a job" (a found day-job, part of professional terms) reads its
     * reason. Null once professionals are allowed. Read-only.
     */
    public static String whyNoProfessional(LocalDate day) {
        return Registrations.professionalsAllowed(day) ? null : WHY_NO_PROFESSIONALS;
    }

    /** FIX-1211a (D80): {@link #whyNoProfessional(LocalDate)} by {@code club}'s own country's rules */
    public static String whyNoProfessional(Club club, LocalDate day) {
        return Registrations.professionalsAllowed(Registrations.countryOf(club), day) ? null : WHY_NO_PROFESSIONALS;
    }

    /** His answer to an offer (status, reason, the wage he asks). */
    public record Answer(String status, String reason, Integer askedPence, Integer signingOnWantedPence) {
        public Answer(String status, String reason, Integer askedPence) {
            this(status, reason, askedPence, null);
        }
    }

    /**
     * What he answers (no state changed): see the class comment. Same seed, same terms, same round: same answer.
     */
    public static Answer decide(SaveGame game, Club club, Offer o, Player p, LocalDate day, RandomSource root) {
        RandomSource rng = root.fork("recruit:offer:" + club.getId() + ":" + p.getId() + ":" + o.getRound());
        rng.nextInt(ANSWER_MIN_DAYS, ANSWER_MAX_DAYS + 1); // the answer day (drawn at send)
        double u = rng.nextDouble();
        double fear = rng.nextDouble();
        Wants w = wants(p, root);
        int season = CandidatePools.poolSeason(game, day);
        double dist = distance(game, club, p, w);
        double stand = standing(game, club, season);
        boolean gentleman = gentleman(game, p);
        // CAREER-11: no tongue between the secretary and the man: his terms count less, unless help was taken
        double talks = com.rndmodgames.futtoboru.engine.career.CareerLanguages.talksFactor(game, club, p.getPerson(), o.getGoBetween());
        if (ScotchProfessors.barred(club, p, day)) {
            return new Answer(Offer.REFUSED, REASON_SFA_BAN, null); // SCOT-PRO: the SFA bars him from Scottish clubs
        }
        if (!o.isPaid()) {
            ContractBand band = ContractManager.bandOf(game, club, season);
            double chance;
            if (gentleman) {
                chance = GENTLEMAN_ACCEPTS - (dist - 1) * 2;
                int usual = pence(band.getAmateurExpenses());
                if (usual > 0 && o.getExpensesPence() < usual) {
                    chance -= 0.3 * (usual - o.getExpensesPence()) / (double) usual;
                }
            } else {
                chance = dist <= 1.0 && ContractTerms.age(p, day) < 21 ? AMATEUR_TERMS_ACCEPTED : 0.05;
            }
            // RG-17: the schoolmaster's letter adds to his picking the club that wrote (the boy turned candidate)
            chance += com.rndmodgames.futtoboru.engine.regen.BoyPromotion.bonus(Perception.candidateOf(game, p), club);
            if (u < chance * talks) {
                return new Answer(Offer.ACCEPTED, null, null);
            }
            return new Answer(Offer.REFUSED, gentleman ? REASON_FAR : REASON_WANTS_WAGE, null);
        }
        if (gentleman) {
            return new Answer(Offer.REFUSED, REASON_GENTLEMAN, null);
        }
        if (Registrations.scottishBan(day) && Registrations.isScottish(game, p) && fear < SFA_FEAR) {
            return new Answer(Offer.REFUSED, REASON_SFA_BAN, null);
        }
        int want = wantedShillings(game, club, p, day, root);
        if (o.isSemiProfessional()) {
            want = Math.max(1, (int) Math.ceil(want * TurnProfessional.SEMI_SHARE));
        }
        double jobYear = o.getJob() != null ? o.getJobPence() / 12.0 * 52 * (w.job() ? JOB_WORTH_WISHED : JOB_WORTH) : 0;
        double extras = o.getSummerPence() / 12.0 * ContractCalendar.SUMMER_WEEKS + jobYear + o.getSigningOnPence() / 12.0;
        double worth = o.getWeeklyPence() / 12.0 * ContractCalendar.SEASON_WEEKS + extras;
        double wanted = want * (double) ContractCalendar.SEASON_WEEKS;
        double r = worth / wanted * talks
                + com.rndmodgames.futtoboru.engine.regen.BoyPromotion.bonus(Perception.candidateOf(game, p), club); // RG-17
        if (r >= 1 - 0.1 * u) {
            // TRF-08: terms that suit him otherwise, but less on signing than he expects: he says so (no term before
            // the club's market names a signing-on limit: nothing changes)
            int signOn = TransferTerms.expectedPence(club, p, day, want, root);
            if (signOn > 0 && o.getSigningOnPence() < signOn) {
                return new Answer(Offer.REFUSED, REASON_SIGNING_ON, null, signOn);
            }
            return new Answer(Offer.ACCEPTED, null, null);
        }
        if (r >= ASK_FLOOR && o.getRound() <= w.patience()) {
            int asked = (int) Math.ceil((wanted - extras) / ContractCalendar.SEASON_WEEKS);
            asked = Math.max(asked, o.getWeeklyPence() / 12 + 1);
            return new Answer(Offer.ASKED, null, asked * 12);
        }
        String reason = o.getRound() > w.patience() ? REASON_HAGGLED
                : dist > 1.1 ? REASON_FAR : stand > 1.05 ? REASON_SMALL_CLUB : REASON_WAGE;
        return new Answer(Offer.REFUSED, reason, null);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * R-07's day for every club, after R-05's sources: registrations due today (so a man approved today plays today),
     * offers answered, close-season approaches, and on Mondays the AI clubs' offers.
     */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null) {
            return;
        }
        Registrations.daily(game, now, root);
        Trials.daily(game, now); // SCT-02: a trial whose friendly was called off lapses
        answerDue(game, now, root);
        BidTalks.daily(game, now); // SIGN-FIX: a fee agreed whose terms were not put lapses
        Poaching.daily(game, now, root);
        ScotchProfessors.daily(game, now, root); // SCOT-PRO: men sent north for a Scot before 1893
        AmateurismoMarron.daily(game, now, root); // ARG-PLAY-3: money or a job under the table (amateur bodies)
        if (now.getDayOfWeek() == DayOfWeek.MONDAY) {
            withdrawStale(game, now);
            WatchTrips.daily(game, now, root);
            aiOffers(game, now, root);
            TurnProfessional.aiDaily(game, now, root); // AMATEUR-PRO (D31): AI clubs put paid terms to their amateurs
            BetterTerms.aiDaily(game, now, root); // AIP-03 (D31): AI clubs reward a deserving regular by the same raise
            OpenToOffers.aiDaily(game, now); // SQD-03 (D31): AI clubs list a surplus man; rivals approach through Poaching
        }
        BriefDesk.daily(game, now, root); // BRIEF-02: the recruitment desk works the open signing briefs
        keepEleven(game, now, root); // FIX-SCOTREG (D31): after the day's moves, no club is left under eleven men
    }

    /**
     * ENGREV-15: the letter's body key: "short of a side" only when the club really had fewer men than a side
     * (MidSeasonRelease.MIN_MEN); with more men it lacked a line to field its shape.
     */
    public static String keptBodyKey(int menBefore) {
        return menBefore < com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease.MIN_MEN
                ? "scotreg_kept_eleven_body" : "engrev15_kept_shape_body";
    }

    /** FIX-SCOTREG: the player's club's letter when its committee engaged local men to keep eleven */
    public static final String MSG_KEPT_ELEVEN = "KEPT_ELEVEN";

    /**
     * FIX-SCOTREG (D31): every club left under eleven registered men (or without a 2-3-5) by the day's moves engages
     * local men up to eleven ({@link ContractManager#keepEleven}); the player's club is told by its committee, with
     * the why line.
     */
    static void keepEleven(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        for (Club club : ContractManager.uniqueClubs(game)) {
            int before = club.getPlayers() != null ? club.getPlayers().size() : 0;
            List<Player> men = ContractManager.keepEleven(game, club, day, root);
            if (!men.isEmpty()) {
                com.rndmodgames.futtoboru.system.Log.info(com.rndmodgames.futtoboru.system.Log.ENGINE_GAME, "Signings",
                        club.getName() + " had " + before + " men on " + day + ": " + men.size() + " local men engaged");
            }
            if (men.isEmpty() || !Shortlists.isHuman(game, club)) {
                continue;
            }
            StringBuilder names = new StringBuilder();
            for (Player p : men) {
                names.append(names.length() > 0 ? ", " : "").append(CandidateSources.name(p.getPerson()));
            }
            Message m = post(game, club, now, MSG_KEPT_ELEVEN,
                    LanguageModLoader.format("scotreg_kept_eleven_title", club.getName()),
                    LanguageModLoader.format(keptBodyKey(before), club.getName(), Integer.toString(before),
                            Integer.toString(men.size()), names.toString())
                            + "\n\n" + LanguageModLoader.getValue("scotreg_kept_eleven_why"));
            m.setActionScreen(GameScreenId.MAIN_SQUAD);
        }
    }

    /** Every offer due today is answered, in (due, id) order: the first acceptance wins the man. */
    static void answerDue(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        List<Offer> due = new ArrayList<>();
        for (Offer o : game.getOffers()) {
            if (o.isOpen() && o.getDue() != null && !o.getDue().toLocalDate().isAfter(today)) {
                due.add(o);
            }
        }
        due.sort(Comparator.comparing(Offer::getDue).thenComparing(Offer::getId,
                Comparator.nullsLast(Comparator.naturalOrder())));
        for (Offer o : due) {
            Club club = game.getClubById(o.getClub());
            Player p = Shortlists.man(game, o.getPlayer());
            if (club == null) {
                o.setStatus(Offer.REFUSED);
                continue;
            }
            LocalDate reopens = TransferWindow.reopens(game, club, today);
            if (reopens != null && p != null) {
                o.setDue(reopens.atStartOfDay()); // ARGD-07: no signing while the window is closed: he answers after
                continue;
            }
            Answer a = p == null ? new Answer(Offer.REFUSED, REASON_ENGAGED, null)
                    : decide(game, club, o, p, today, root);
            o.setStatus(a.status());
            o.setReason(a.reason());
            o.setAskedPence(a.askedPence());
            o.setSigningOnWantedPence(a.signingOnWantedPence());
            Registration reg = null;
            if (Offer.ACCEPTED.equals(a.status())) {
                reg = sign(game, club, o, p, now, root);
            }
            if (Shortlists.isHuman(game, club)) {
                answerLetter(game, club, o, p, reg, now);
            }
        }
    }

    /**
     * He signs: a G-04 engagement for the season (to 30 April), off the pools and the free agents into the squad, the
     * signing-on present booked, registered by the rules.
     */
    static Registration sign(SaveGame game, Club club, Offer o, Player p, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        int season = CandidatePools.poolSeason(game, day);
        Long from = Registrations.registeredElsewhere(game, p, club, season);
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(club.getId());
        c.setSeason(ContractCalendar.contractSeason(club, season, day)); // FIX-CAL-COUNTRY
        c.setStartDate(now);
        c.setEndDate(ContractCalendar.seasonEnd(club, c.getSeason()));
        c.setContractLengthMonths((int) Math.max(1, ChronoUnit.MONTHS.between(now, c.getEndDate())));
        if (o.isPaid()) {
            c.setContractType(o.isSemiProfessional() ? ContractType.SEMI_PROFESSIONAL : ContractType.PROFESSIONAL);
            BigDecimal cap = WageCap.forClub(game, club, season); // RULE-WAGE: a safety net (send refuses above it)
            c.setWeeklyWage(WageCap.clamp(Shortlists.pounds(o.getWeeklyPence()), cap));
            c.setSummerWage(WageCap.clamp(Shortlists.pounds(o.getSummerPence()), cap));
            c.setSigningBonus(Shortlists.pounds(o.getSigningOnPence()));
            c.setJobFound(o.getJob());
            c.setJobWage(Shortlists.pounds(o.getJobPence()));
        } else {
            c.setContractType(ContractType.AMATEUR);
            c.setWeeklyWage(BigDecimal.ZERO);
            c.setSummerWage(BigDecimal.ZERO);
            c.setWeeklyExpenses(Shortlists.pounds(o.getExpensesPence()));
        }
        c.setIsActive(true);
        // TRF-04: the era's term for him (one season before the multi-season era), every club alike
        com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.apply(c, club, p, day);
        Residency.arrive(game, p, from != null ? game.getClubById(from) : null, club, day); // TRF-12/13
        StateFootball.turnedPro(p, club, o.isPaid(), day); // TRF-15: a strict amateur paid abroad is lost to his side
        club.getPlayers().add(p);
        club.addPlayerContract(c);
        com.rndmodgames.futtoboru.engine.injuries.InjuryManager.overOnJoining(p, now);
        com.rndmodgames.futtoboru.engine.records.Career.manSigned(game, club);
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(club.getId());
        }
        PlayerProfessionAssigner.assignProfession(p, club, c.getContractType(),
                root.fork("recruit:profession:" + club.getId() + ":" + p.getId()));
        if (p.getPosition() == null) {
            PositionAssigner.fillMissing(club.getPlayers(), com.rndmodgames.futtoboru.engine.team.ClubShape.of(game, club));
        }
        // ECO-11: the signing-on present is in the club's own money already
        Shortlists.pay(club, Shortlists.pounds(o.getSigningOnPence()), now,
                com.rndmodgames.futtoboru.data.ClubExpenses::setAdministrativeExpenses);
        if (gentleman(game, p)) {
            p.setGentlemanAmateur(true); // AMATEUR-PRO-2: kept after the candidate record goes
        }
        // registered while still a candidate (the residence rule asks where he is from)
        Registration reg = Registrations.register(game, club, p, o.isPaid(), from, now);
        // R-04: what the club knew of him is kept; he leaves the pools and the free agents
        Candidate cand = Perception.candidateOf(game, p);
        if (cand != null) {
            game.getCandidates().remove(cand);
        }
        game.getFreeAgents().removeIf(x -> x == p || (x != null && p.getId().equals(x.getId())));
        Shortlists.prune(game);
        return reg;
    }

    /** A signing the FA Council would not register: off the squad and the books, back to the free agents. */
    static void release(SaveGame game, Club club, Player p) {
        club.getPlayers().remove(p);
        PlayerContract c = club.getContractForPlayer(p.getId());
        if (c != null) {
            club.getPlayerContracts().remove(c);
        }
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(null);
            p.getPerson().setPreviousClubId(club.getId());
        }
        if (!game.getFreeAgents().contains(p)) {
            game.getFreeAgents().add(p);
        }
        if (club.getTeamSheet() != null) {
            TeamSheets.standing(club);
        }
    }

    /**
     * R-07w (D31): an AI secretary does not leave terms lying: an offer still open, or a reply asking for more that he
     * never followed, after {@link #AI_STALE_DAYS} days is withdrawn (the man is free, the club looks to another).
     */
    static void withdrawStale(SaveGame game, LocalDateTime now) {
        for (Offer o : game.getOffers()) {
            Club club = game.getClubById(o.getClub());
            if (club == null || Shortlists.isHuman(game, club) || o.getMade() == null
                    || !(o.isOpen() || Offer.ASKED.equals(o.getStatus()))
                    || ChronoUnit.DAYS.between(o.getMade(), now) < AI_STALE_DAYS) {
                continue;
            }
            o.setStatus(Offer.WITHDRAWN);
            o.setDue(null);
        }
    }

    /**
     * Each Monday an AI club with no offer out puts terms to a man of its list (by its judges' estimate of his ability,
     * SCT-03; one who asked for more gets what he asked, within {@link #AI_STRETCH} of the band):
     * <ul>
     * <li>to fill: below its band's minimum squad plus {@link #AI_OVER_MINIMUM} (at most its squad size), the best man;
     * <li>AIP-02, to strengthen: otherwise, while it has money beyond its reserve ({@link #inCredit}), has fewer than its squad
     * size plus {@link #AI_IMPROVE_ROOM} men and signed fewer than {@link #AI_SIGNINGS_A_SEASON} this season, the best man its judges rate above the weakest
     * regular of his line ({@link #weakestRegulars}) by {@link #AI_IMPROVE_MARGIN}.
     * </ul>
     * Professional at what he would want (by the band's share of professionals, summer pay by its share, a job found at
     * a club outside the League) when it can carry the wage ({@link #carries}), else amateur; AIP-02: terms it can only
     * make amateur (no money in hand, or the band's share) go to the best man of the list who
     * would take them ({@link #takesAmateurTerms}) when the best would not. A list with nobody worth an offer sends the
     * trainer to see a man ({@link #scout}), else puts an advert in ({@link CandidateSources#aiAdvertFor}).
     */
    static void aiOffers(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        int season = CandidatePools.poolSeason(game, day);
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club)) {
                continue;
            }
            if (TransferDeadline.passed(game, club, day)) {
                continue; // TRF-06: past its league's transfer deadline a man signed could not play: it stops buying
            }
            if (TransferWindow.closed(game, club, day)) {
                continue; // ARGD-07: its window is closed (the Nacional): no signing
            }
            ContractBand band = ContractManager.bandOf(game, club, season);
            int target = Math.min(band.getSquadSize(), band.getMinimumSquad() + AI_OVER_MINIMUM);
            int size = club.getPlayers().size();
            boolean fill = size < target;
            // FIX-START-HOLIDAY (D31): before the desk day an AI club only fills its squad; strengthening waits for it
            if (!fill && (game.isCommitteeInCharge() || size >= band.getSquadSize() + AI_IMPROVE_ROOM || !inCredit(club)
                    || signedThisSeason(game, club, season) >= AI_SIGNINGS_A_SEASON)) {
                continue;
            }
            if (hasOpenOffer(game, club)) {
                continue;
            }
            ClubJudges judges = ClubJudges.of(game, club, root); // SCT-03: its own judges' estimates, not the truth
            Map<Position.Line, Double> weakest = fill ? null : weakestRegulars(club, judges::ability);
            // RG-10 (D31): the talk it has heard about a man, read through its own judges, lifts its interest in him
            List<Player> ranked = ranked(game, club,
                    com.rndmodgames.futtoboru.engine.regen.HypeEffects.withTalk(game, club, judges::ability, root),
                    weakest, now);
            // POS-c (D31): in a modern era a club short of a place of its shape (a centre back) looks for one first
            ranked = com.rndmodgames.futtoboru.engine.positions.PlaceNeeds.gapFirst(ranked, club,
                    com.rndmodgames.futtoboru.engine.positions.PlaceNeeds.shortPlace(club,
                            com.rndmodgames.futtoboru.engine.team.ClubShape.of(game, club), day), day);
            if (ranked.isEmpty()) {
                // AIP-02: nobody worth an offer: the trainer goes to see a man of the list, else an advert for one
                if (inCredit(club) && (fill || !scout(game, club, judges, now, root))) {
                    CandidateSources.aiAdvertFor(game, club, fill ? null : weakestLine(weakest), now, root);
                }
                continue;
            }
            Player best = ranked.get(0);
            RandomSource rng = root.fork("recruit:ai-sign:" + club.getId() + ":" + day);
            Offer last = lastOffer(game, club.getId(), best.getId());
            boolean pro = Registrations.professionalsAllowed(game, club, day) && band.getSeasonWageMax().signum() > 0
                    && (last != null ? last.isProfessional() : rng.nextDouble() < band.getProfessionalShare())
                    && !gentleman(game, best)
                    // FIX-LINDEBT2 (D31): last year's books carry no wage: the committee asks him as an amateur
                    && !com.rndmodgames.futtoboru.engine.contracts.StartingTerms.booksBare(club, season, day);
            int s = 0;
            if (pro) {
                s = last != null && last.getAskedPence() != null ? last.getAskedPence() / 12
                        : wantedShillings(game, club, best, day, root);
                int cap = WageCap.clampShillings((int) Math.floor(ContractBand.shillings(band.getSeasonWageMax()) * AI_STRETCH),
                        wageCap(game, club, day)); // RULE-WAGE: never past the League's maximum wage (D31)
                if (s > cap) {
                    // more than the club will ever pay: it gives him up
                    Offer no = new Offer(club.getId(), best.getId(), Offer.PROFESSIONAL);
                    no.setStatus(Offer.REFUSED);
                    no.setReason(REASON_WAGE);
                    no.setRound(last != null ? last.getRound() + 1 : 1);
                    game.getOffers().add(no);
                    continue;
                }
                // S-02: a wage it cannot pay from money in hand: it asks an amateur instead; FIX-AIMONEY: so too a wage
                // its committee would vote down (beyond the club's means), as the secretary knows
                pro = carries(game, club, s);
            }
            if (!pro) {
                best = amateurChoice(game, club, best, ranked, now);
            }
            if (Trials.aiTrial(game, club, best, now, root, judges)
                    || WatchTrips.trainerWatches(game, club, best, now, root, judges)) {
                continue; // SCT-02/SCT-01 (D31): a trial in a friendly, else the trainer goes; the offer follows
            }
            TrialDays.aiDay(game, club, best, now, root, judges); // R-06b (D31): a trial day on its ground, then the offer
            Offer o = new Offer(club.getId(), best.getId(), pro ? Offer.PROFESSIONAL : Offer.AMATEUR);
            if (pro) {
                o.setWeeklyPence(s * 12);
                if (rng.nextDouble() < band.getSummerPayShare()) {
                    o.setSummerPence(pence(ContractTerms.summerFor(Shortlists.pounds(s * 12), band)));
                }
                if (!ContractBand.LEAGUE.equals(band.getStanding())) {
                    int j = rng.nextInt(JOBS.size());
                    o.setJob(JOBS.get(j));
                    o.setJobPence(JOB_PENCE[j]);
                }
                // TRF-08 (D31): the money on signing he expects, within the limit, when the club has it in hand
                int signOn = TransferTerms.expectedPence(club, best, day, s, root);
                if (signOn > 0 && com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club)
                        .subtract(Shortlists.pounds(signOn)).compareTo(needed(club, Shortlists.pounds(s * 12))) >= 0) {
                    o.setSigningOnPence(signOn);
                }
            } else {
                o.setExpensesPence(pence(band.getAmateurExpenses()));
            }
            send(game, club, o, now, root);
        }
    }

    /**
     * AIP-02: the men of the club's list it may put terms to, best first by its judges' estimate (then id): of age,
     * never refused nor voted down; with {@code weakest} (to strengthen) only those above the weakest regular of their
     * line by {@link #AI_IMPROVE_MARGIN}.
     */
    static List<Player> ranked(SaveGame game, Club club, ToDoubleFunction<Player> judges,
            Map<Position.Line, Double> weakest, LocalDateTime now) {
        List<Player> men = new ArrayList<>();
        Map<Long, Double> ability = new HashMap<>();
        for (ShortlistEntry e : Shortlists.listed(game, club)) {
            Player p = Shortlists.man(game, e.getPlayer());
            if (!eligible(game, club, p, now) || ability.containsKey(p.getId())) {
                continue;
            }
            double a = judges.applyAsDouble(p);
            if (weakest != null && a <= weakest.getOrDefault(line(p), Double.NEGATIVE_INFINITY) + AI_IMPROVE_MARGIN) {
                continue; // no better than the man the club already plays there
            }
            ability.put(p.getId(), a);
            men.add(p);
        }
        men.sort(Comparator.comparing((Player p) -> -ability.get(p.getId())).thenComparing(Player::getId));
        return men;
    }

    /** a man of the list the club may still put terms to: of age, never refused nor voted down */
    static boolean eligible(SaveGame game, Club club, Player p, LocalDateTime now) {
        if (p == null || p.getId() == null || p.getPerson() == null
                || (p.getPerson().getBirthDate() != null && CandidatePools.age(p.getPerson(), now) < MIN_AGE)) {
            return false;
        }
        Offer last = lastOffer(game, club.getId(), p.getId());
        return last == null || Offer.ASKED.equals(last.getStatus()); // else he refused, or the committee would not pay
    }

    /**
     * AIP-02: a club looking to strengthen with no man on its list known to be better sends its trainer to see the
     * first man of the list he has not seen (one trip at a time, {@link WatchTrips#trainerWatches}).
     *
     * @return true when a trip is out
     */
    static boolean scout(SaveGame game, Club club, ClubJudges judges, LocalDateTime now, RandomSource root) {
        for (ShortlistEntry e : Shortlists.listed(game, club)) {
            Player p = Shortlists.man(game, e.getPlayer());
            if (eligible(game, club, p, now) && WatchTrips.trainerWatches(game, club, p, now, root, judges)) {
                return true;
            }
        }
        return false;
    }

    /** the regulars of each line in a 2-3-5 (goal, backs, half-backs, forwards) */
    static final Map<Position.Line, Integer> LINE_SLOTS = Map.of(Position.Line.GOAL, 1, Position.Line.BACK, 2,
            Position.Line.HALF, 3, Position.Line.FORWARD, 5);

    /**
     * AIP-02: per line, the judges' estimate of the club's weakest regular there (the last of its best men in the
     * line's slots); a line it cannot fill from its own men is absent (any man there strengthens it).
     */
    static Map<Position.Line, Double> weakestRegulars(Club club, ToDoubleFunction<Player> judges) {
        Map<Position.Line, List<Double>> byLine = new EnumMap<>(Position.Line.class);
        for (Player p : club.getPlayers()) {
            if (p != null) {
                byLine.computeIfAbsent(line(p), k -> new ArrayList<>()).add(judges.applyAsDouble(p));
            }
        }
        Map<Position.Line, Double> out = new EnumMap<>(Position.Line.class);
        com.rndmodgames.futtoboru.data.TeamShape shape = com.rndmodgames.futtoboru.engine.team.ClubShape.of(club);
        for (Map.Entry<Position.Line, List<Double>> e : byLine.entrySet()) {
            // POS-c: a modern shape's own lines (a 4-2-4: four backs, two halves); the old shapes keep the 2-3-5 count
            int slots = shape.modern() ? Math.max(1, shape.count(e.getKey())) : LINE_SLOTS.getOrDefault(e.getKey(), 1);
            List<Double> v = e.getValue();
            if (v.size() >= slots) {
                v.sort(Comparator.reverseOrder());
                out.put(e.getKey(), v.get(slots - 1));
            }
        }
        return out;
    }

    /** AIP-02: the line to advertise for: the first the club cannot fill, else the one with the weakest regular */
    static Position.Line weakestLine(Map<Position.Line, Double> weakest) {
        Position.Line out = null;
        for (Position.Line l : Position.Line.values()) {
            Double v = weakest.get(l);
            if (v == null) {
                return l;
            }
            if (out == null || v < weakest.get(out)) {
                out = l;
            }
        }
        return out;
    }

    /** a man with no position counts as a forward (the line with the most places) */
    static Position.Line line(Player p) {
        return p.getPosition() != null ? p.getPosition().getLine() : Position.Line.FORWARD;
    }

    /**
     * AIP-02: whether a man would take amateur terms from the club, as its secretary can tell: an amateur at heart, or
     * a young man of the club's own district ({@link #decide}'s {@link #AMATEUR_TERMS_ACCEPTED} case).
     */
    static boolean takesAmateurTerms(SaveGame game, Club club, Player p, LocalDateTime now) {
        if (gentleman(game, p)) {
            return true;
        }
        return distance(game, club, p, LOCAL_ONLY) <= 1.0 && ContractTerms.age(p, now.toLocalDate()) < 21;
    }

    /**
     * AIP-02: the man to put amateur terms to: {@code best} when he would take them, else the first of {@code ranked}
     * who would (no use asking a man who wants wages to play for his expenses), else {@code best} all the same.
     */
    static Player amateurChoice(SaveGame game, Club club, Player best, List<Player> ranked, LocalDateTime now) {
        if (takesAmateurTerms(game, club, best, now)) {
            return best;
        }
        for (Player p : ranked) {
            if (takesAmateurTerms(game, club, p, now)) {
                return p;
            }
        }
        return best;
    }

    /**
     * S-02 and FIX-AIMONEY: an AI club puts a wage of {@code shillings} a week only with it in hand
     * ({@link #affords}) and its committee's vote sure to pass it ({@code Committee.previewSigning}).
     */
    static boolean carries(SaveGame game, Club club, int shillings) {
        return affords(club, shillings * 12)
                && Committee.previewSigning(game, club, Shortlists.pounds(shillings * 12)).approved();
    }

    /** wants that add nothing to a move: {@link #distance} is then 1.0 only for a man of the club's own region */
    private static final Wants LOCAL_ONLY = new Wants(1, false, 1, 1);

    /**
     * AIP-02: money in hand beyond S-02's reserve ({@link #RESERVE_WEEKS} weeks of the wage bill): only then does a club
     * spend on strengthening (fares, papers, a man it does not need), so more signings never put it in debt.
     */
    static boolean inCredit(Club club) {
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balanceBooks(club); // ECO-11
        return balance.signum() > 0 && balance.compareTo(
                ContractTerms.wageBill(club, false).multiply(BigDecimal.valueOf(RESERVE_WEEKS))) > 0;
    }

    /** AIP-02: the men this club signed through an offer this season (the close season counts with the next) */
    static int signedThisSeason(SaveGame game, Club club, int season) {
        int n = 0;
        for (Offer o : game.getOffers()) {
            if (Offer.ACCEPTED.equals(o.getStatus()) && club.getId().equals(o.getClub()) && o.getMade() != null
                    && CandidatePools.poolSeason(game, o.getMade().toLocalDate()) == season) {
                n++;
            }
        }
        return n;
    }

    /**
     * S-02: an AI club takes on a professional only with his season's wage in hand
     * ({@link ContractCalendar#SEASON_WEEKS} weeks of it) on top of {@link #RESERVE_WEEKS} weeks of the wage bill it
     * already pays; without it the AI signings put most clubs outside the League in debt (G-12a: they roughly break
     * even). Placeholder rule (D30 A3).
     */
    public static boolean affords(Club club, int weeklyPence) {
        return shortfall(club, Shortlists.pounds(weeklyPence)) <= 0;
    }

    /** @return the money in hand that S-02 asks for a new man at {@code weekly} (the club's money): his season's wage and the reserve */
    public static BigDecimal needed(Club club, BigDecimal weekly) {
        return needed(club, weekly, null);
    }

    /**
     * ENG65MB-01: as {@link #needed(Club, BigDecimal)} on {@code day}: a man engaged in January is paid the playing
     * weeks left of the season, not all of them (his season's wage in hand asked solvent clubs for twice what he costs).
     * From the retained list's opening and in the close season the next season is whole.
     */
    public static BigDecimal needed(Club club, BigDecimal weekly, java.time.LocalDate day) {
        BigDecimal wage = weekly.multiply(BigDecimal.valueOf(weeksToPay(club, day)));
        int reserve = RESERVE_WEEKS;
        if (day != null && com.rndmodgames.futtoboru.engine.finances.BookMoney.balanceBooks(club).compareTo(wage) >= 0) {
            // a club that holds his whole wage is solvent: it keeps a week of its bill in hand, not a month (the month's
            // reserve refused 126 of 296 clubs in January, balances of 60-240 on a bill of 60-90 a week, on a 6 a week man)
            reserve = SOLVENT_RESERVE_WEEKS;
        }
        return wage.add(ContractTerms.wageBill(club, false).multiply(BigDecimal.valueOf(reserve)));
    }

    /** ENG65MB-01: weeks of its bill a club keeps in hand once it holds the new man's wage (placeholder, D30) */
    static final int SOLVENT_RESERVE_WEEKS = 1;

    /** ENG65MB-01: the playing weeks a man engaged on {@code day} is paid before his engagement ends (no day: all of them) */
    static int weeksToPay(Club club, java.time.LocalDate day) {
        if (day == null || ContractCalendar.isCloseSeason(club, day)) {
            return ContractCalendar.SEASON_WEEKS;
        }
        int season = ContractCalendar.seasonOf(club, day);
        if (!day.isBefore(ContractCalendar.retainedListOpens(club, season))) {
            return ContractCalendar.SEASON_WEEKS;
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(day, ContractCalendar.seasonEnd(club, season).toLocalDate());
        return (int) Math.max(RESERVE_WEEKS, Math.min(ContractCalendar.SEASON_WEEKS, (days + 6) / 7));
    }

    /**
     * FIX-DISMISS: how short of {@link #needed} the club's balance is, as a share of it: 0 when it {@link #affords}
     * the man, 1 with nothing in hand, above 1 in debt. The committee weighs it in its vote on a new man's wage
     * ({@code Committee.approveSigning}), so the player's club keeps the same money rule as the AI's.
     */
    public static double shortfall(Club club, BigDecimal weekly) {
        return shortfall(club, weekly, null);
    }

    /** ENG65MB-01: {@link #shortfall(Club, BigDecimal)} for a man engaged on {@code day} (the weeks left of the season) */
    public static double shortfall(Club club, BigDecimal weekly, java.time.LocalDate day) {
        if (club == null || weekly == null || weekly.signum() <= 0) {
            return 0;
        }
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balanceBooks(club); // ECO-11
        BigDecimal needed = needed(club, weekly, day);
        if (balance.compareTo(needed) >= 0 || needed.signum() <= 0) {
            return 0;
        }
        return needed.subtract(balance).divide(needed, 4, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** weeks of its current wage bill an AI club keeps in hand before it takes on a professional (placeholder) */
    static final int RESERVE_WEEKS = 4;

    static boolean hasOpenOffer(SaveGame game, Club club) {
        for (Offer o : game.getOffers()) {
            if (o.isOpen() && club.getId().equals(o.getClub())) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static void answerLetter(SaveGame game, Club club, Offer o, Player p, Registration reg, LocalDateTime now) {
        String name = p != null ? CandidateSources.name(p.getPerson()) : "?";
        String title = LanguageModLoader.format("signing_answer_title", name);
        String body;
        if (Offer.ACCEPTED.equals(o.getStatus())) {
            // SIGN-FOLLOW: the man and the club are links in the letter (LINK-ALL)
            body = LanguageModLoader.format("signing_answer_accepted_body", p != null ? LetterTokens.player(p, name) : name,
                    LetterTokens.club(club), terms(o),
                    Registrations.whenText(reg));
        } else if (Offer.ASKED.equals(o.getStatus())) {
            body = LanguageModLoader.format("signing_answer_asked_body", p != null ? LetterTokens.player(p, name) : name, money(o.getClub(), o.getAskedPence()), terms(o));
        } else {
            body = LanguageModLoader.format("signing_answer_refused_body", p != null ? LetterTokens.player(p, name) : name,
                    reasonText(o));
        }
        post(game, club, now, MSG_OFFER, title, body);
    }

    /** "45s a week, 20s in summer, a job at the mill, £2 on signing" style text of an offer */
    public static String terms(Offer o) {
        if (!o.isPaid()) {
            return LanguageModLoader.format("signing_terms_amateur", money(o.getClub(), o.getExpensesPence()));
        }
        StringBuilder b = new StringBuilder(LanguageModLoader.format(
                o.isSemiProfessional() ? "signing_terms_semi_wage" : "signing_terms_wage", money(o.getClub(), o.getWeeklyPence())));
        if (o.getSummerPence() > 0) {
            b.append(LanguageModLoader.format("signing_terms_summer", money(o.getClub(), o.getSummerPence())));
        }
        if (o.getJob() != null) {
            b.append(LanguageModLoader.format("signing_terms_job", LanguageModLoader.getValue(jobKey(o.getJob())),
                    money(o.getClub(), o.getJobPence())));
        }
        if (o.getSigningOnPence() > 0) {
            b.append(LanguageModLoader.format("signing_terms_signing_on", money(o.getClub(), o.getSigningOnPence())));
        }
        return b.toString();
    }

    /** What the offer's status reads on the Shortlist ("answer by 3 Sep", "asks 45s", "refused: ...") */
    public static String status(Offer o) {
        if (o == null) {
            return "";
        }
        switch (o.getStatus()) {
            case Offer.SENT:
                return LanguageModLoader.format("signing_status_sent", GameFormat.mediumDate(o.getDue().toLocalDate()));
            case Offer.ASKED:
                return LanguageModLoader.format("signing_status_asked", money(o.getClub(), o.getAskedPence()));
            case Offer.VOTED_DOWN:
                return LanguageModLoader.getValue("signing_status_voted_down");
            case Offer.WITHDRAWN:
                return LanguageModLoader.getValue("offer_withdraw_status");
            case Offer.REFUSED:
                return LanguageModLoader.format("signing_status_refused", reasonText(o));
            default:
                return LanguageModLoader.getValue("signing_status_accepted");
        }
    }

    /** bundle key prefixes: a refusal reason, a job found, a send result */
    static final String REASON_KEY = "signing_reason_";
    static final String JOB_KEY = "signing_job_";
    static final String RESULT_KEY = "signing_result_";

    /** The refusal's reason line; TRF-08: a refusal for the money on signing names the sum ("he wants £10 to sign"). */
    public static String reasonText(Offer o) {
        if (REASON_SIGNING_ON.equals(o.getReason()) && o.getSigningOnWantedPence() != null) {
            return LanguageModLoader.format("trf08_reason_signing_on_sum", money(o.getSigningOnWantedPence()));
        }
        return LanguageModLoader.getValue(reasonKey(o.getReason()));
    }

    public static String reasonKey(String reason) {
        return REASON_KEY + (reason != null ? reason : REASON_ENGAGED); // WHY-AUDIT: never a missing key
    }

    public static String jobKey(String job) {
        return JOB_KEY + job;
    }

    public static String resultKey(String result) {
        return RESULT_KEY + result;
    }

    public static String money(Integer pence) {
        return Money.format(Shortlists.pounds(pence != null ? pence : 0));
    }

    /** ECO-11: terms pence of the club {@code clubId} (its own money's 1/240) as money text in that money */
    public static String money(Long clubId, Integer pence) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.termsText(clubId,
                Shortlists.pounds(pence != null ? pence : 0));
    }

    public static int pence(BigDecimal pounds) {
        return pounds == null ? 0 : pounds.multiply(BigDecimal.valueOf(240)).setScale(0, java.math.RoundingMode.HALF_UP)
                .intValue();
    }

    /** POL-25: as {@link #post}, recording the man and the club the letter is about so the inbox links their names */
    public static Message postAbout(SaveGame game, Club club, LocalDateTime now, String type, String title, String body,
            Player man, Club other) {
        Message m = post(game, club, now, type, title, body);
        com.rndmodgames.futtoboru.engine.messages.Mentions.club(
                com.rndmodgames.futtoboru.engine.messages.Mentions.player(m, man), other);
        return m;
    }

    /** an inbox letter (recruitment) for the player's club, opening the Shortlist */
    public static Message post(SaveGame game, Club club, LocalDateTime now, String type, String title, String body) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        LetterTokens.set(m, body); // LINK-ALL-01: marked names become links
        m.setMessageTime(now);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
        return m;
    }
}
