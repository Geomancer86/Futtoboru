package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * AMATEUR-PRO: a club offers paid terms to a man of its own squad who is on amateur terms (expenses only), among them
 * the reserves {@link StartingTerms} put on expenses. Two forms: professional (a weekly wage and summer pay) and
 * semi-professional ({@link #SEMI_SHARE} of the professional wage, no summer pay, the man keeps his day work).
 *
 * <p>One function, {@link #offer}, for the player's club (the button on his page) and the AI clubs
 * ({@link #aiDaily}, D31). It goes through the rules of any offer: the registration of professionals is in force
 * ({@link Registrations#professionalsAllowed}); the wage goes to {@link Committee#approveSigning} (the band, the
 * club's means, {@link StartingTerms#engagingMeans}, and the money in hand, FIX-AIMONEY; the player's club gets the
 * vote by letter); and the man answers by
 * the same odds as a retained man ({@link ContractTerms#odds}). A man who accepts is registered as a professional
 * ({@link Registrations#register}; the FA's wait keeps him out of the side until it is approved). A man who refuses
 * is not asked again for {@link #COOLDOWN_DAYS} days.
 *
 * <p>Sources: Everton's 1888 terms (45s a week for two matches a week, 20s in summer) are the professional pay of
 * docs/data/history/RECRUITMENT_1888-1900.md 4.2; no source gives a semi-professional form or match fee for 1888,
 * so it is a placeholder (D30, listed in docs/STATUS.md): the numbers here are all placeholders.
 */
public final class TurnProfessional {

    public static final String PROFESSIONAL = "professional";
    public static final String SEMI_PROFESSIONAL = "semi-professional";

    // results of offer()
    public static final String ACCEPTED = "accepted";
    public static final String REFUSED = "refused";
    public static final String VOTED_DOWN = Signings.VOTED_DOWN;
    public static final String NOT_AMATEUR = "turnpro_not_amateur";
    public static final String NO_PROFESSIONALS = "turnpro_no_professionals";
    public static final String TOO_SOON = "turnpro_too_soon";
    /** ARG-PLAY-3 (D71 Q4): the club's governing body is strictly amateur */
    public static final String AMATEUR_BODY = "turnpro_amateur_body";
    public static final String IN_RETAINED_LIST = "turnpro_retained";
    /** a gentleman amateur refuses pay on principle (AMATEUR-PRO-2) */
    public static final String GENTLEMAN = "turnpro_gentleman";

    /** bundle key prefix of a refusal reason ({@link ContractTerms.Odds#cause}) */
    static final String REFUSED_KEY = "turnpro_refused_";

    /** a semi-professional's wage as a share of a professional's (placeholder, D30) */
    public static final double SEMI_SHARE = 0.5;
    /** days before the same amateur is put paid terms again after a refusal (placeholder) */
    public static final int COOLDOWN_DAYS = 7;
    /** an AI club turns one amateur professional a week at most, with this chance (placeholder) */
    static final double AI_CHANCE = 0.25;
    /** an AI club has this many professionals at least per amateur it keeps below its band's professional share */
    static final double AI_SHARE_SLACK = 0.0;

    private TurnProfessional() {
    }

    /** The terms put to him: the form, the weekly wage and the summer pay (pounds) */
    public record Terms(String kind, BigDecimal weekly, BigDecimal summer) {
        public boolean semi() {
            return SEMI_PROFESSIONAL.equals(kind);
        }
    }

    /** What came of the offer: a result code and, on a refusal, the reason code of {@link ContractTerms.Odds#cause} */
    public record Result(String code, String reason, int yes, int no) {
        public boolean accepted() {
            return ACCEPTED.equals(code);
        }
    }

    /** His forecast for the button: the vote as it stands, and his chance (0-1) at the terms drafted */
    public record Forecast(Terms terms, Committee.WageDecision vote, double chance) {
    }

    // ------------------------------------------------------------------------------------------------- terms

    /** @return the bundle key saying why he cannot be offered paid terms now, or null when he can */
    public static String whyNot(SaveGame game, Club club, Player p, LocalDate day) {
        if (game == null || club == null || p == null || p.getId() == null || day == null
                || !club.getPlayers().contains(p)) {
            return NOT_AMATEUR;
        }
        PlayerContract c = club.getContractForPlayer(p.getId());
        if (c == null || !c.isAmateur() || !Boolean.TRUE.equals(c.getIsActive())) {
            return NOT_AMATEUR;
        }
        if (com.rndmodgames.futtoboru.engine.era.Amateurism.strict(game, club, day)) {
            return AMATEUR_BODY; // ARG-PLAY-3 (D71 Q4): a strictly amateur body: members only
        }
        if (!Registrations.professionalsAllowed(Registrations.countryOf(club), day)) {
            return NO_PROFESSIONALS; // FIX-1211a (D80): by the club's own country's rules
        }
        if (Signings.gentleman(game, p)) {
            return GENTLEMAN;
        }
        if (c.getRetain() != null) {
            return IN_RETAINED_LIST; // his terms for next season are the retained list's business
        }
        if (c.getProApproach() != null && ChronoUnit.DAYS.between(c.getProApproach().toLocalDate(), day) < COOLDOWN_DAYS) {
            return TOO_SOON;
        }
        return null;
    }

    /** The band's terms for him: what he asks within the band ({@link ContractTerms#askingWage}), summer pay by the band. */
    public static Terms draft(SaveGame game, Club club, Player p, String kind, LocalDate day) {
        ContractBand band = bandOf(game, club, day);
        BigDecimal asking = ContractTerms.askingWage(p, band, day);
        if (SEMI_PROFESSIONAL.equals(kind)) {
            return new Terms(kind, semiOf(asking), BigDecimal.ZERO);
        }
        return new Terms(PROFESSIONAL, asking, ContractTerms.summerFor(asking, band));
    }

    /** A semi-professional's wage for a professional's: {@link #SEMI_SHARE} of it, whole shillings, at least one. */
    static BigDecimal semiOf(BigDecimal professional) {
        if (professional == null || professional.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return ContractBand.ofShillings(Math.max(1,
                (int) Math.round(ContractBand.shillings(professional) * SEMI_SHARE)));
    }

    /** Whether the offer is a paid one he can weigh: a wage above nothing. */
    private static boolean paid(Terms t) {
        return t != null && t.weekly() != null && t.weekly().signum() > 0;
    }

    /** What the man would ask of this club in this form (a professional's asking wage, or the semi's share of it) */
    private static BigDecimal asking(SaveGame game, Club club, Player p, String kind, LocalDate day) {
        BigDecimal asking = ContractTerms.askingWage(p, bandOf(game, club, day), day);
        return SEMI_PROFESSIONAL.equals(kind) ? semiOf(asking) : asking;
    }

    private static ContractBand bandOf(SaveGame game, Club club, LocalDate day) {
        return ContractManager.bandOf(game, club, ContractCalendar.seasonOf(day));
    }

    /** His odds at the terms: the retained man's answer, with the pay he would have for a professional as the baseline. */
    public static ContractTerms.Odds odds(SaveGame game, Club club, Player p, Terms t, LocalDate day) {
        PlayerContract baseline = new PlayerContract();
        baseline.setContractType(t.semi() ? ContractType.SEMI_PROFESSIONAL : ContractType.PROFESSIONAL);
        BigDecimal ask = asking(game, club, p, t.kind(), day);
        baseline.setSummerWage(t.semi() ? BigDecimal.ZERO
                : ContractTerms.summerFor(ask, bandOf(game, club, day)));
        return ContractTerms.odds(baseline, t.weekly(), t.summer(), ask, ContractTerms.age(p, day),
                ContractTerms.standingOf(game, club, p, day));
    }

    /** For the button: the committee's vote as it would go today and his chance, nothing made or stored. */
    public static Forecast forecast(SaveGame game, Club club, Player p, String kind, LocalDate day) {
        Terms t = draft(game, club, p, kind, day);
        Committee.WageDecision vote = Committee.previewTurn(game, club, t.weekly());
        return new Forecast(t, vote, odds(game, club, p, t, day).chance());
    }

    // ------------------------------------------------------------------------------------------------- offer

    /** {@link #offer(SaveGame, Club, Player, Terms, LocalDateTime, RandomSource)} at the drafted terms. */
    public static Result offer(SaveGame game, Club club, Player p, String kind, LocalDateTime now, RandomSource root) {
        return offer(game, club, p, draft(game, club, p, kind, now.toLocalDate()), now, root);
    }

    /**
     * Puts paid terms to the amateur: the rules in the class comment. A wage over the band or the club's means is
     * voted on first (voted down: nothing changes, he is not asked). The answer is a seeded draw on
     * {@code root.fork("turnpro:<club>:<man>:<day>")}. Accepted, his engagement becomes the paid one at once (same
     * dates), expenses end, his day work ends (professional) or stays (semi), and the FA registers him.
     */
    public static Result offer(SaveGame game, Club club, Player p, Terms t, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        String why = whyNot(game, club, p, day);
        if (why != null) {
            return new Result(why, null, 0, 0);
        }
        if (!paid(t)) {
            return new Result(NOT_AMATEUR, null, 0, 0);
        }
        PlayerContract c = club.getContractForPlayer(p.getId());
        // FIX-AIMONEY (D31): paid terms are a new wage, voted as a signing is: the means and the money in hand
        Committee.WageDecision vote = Committee.approveTurn(game, club, t.weekly());
        if (vote.voted() && Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, Signings.MSG_VOTE,
                    LanguageModLoader.format("signing_vote_title", CandidateSources.name(p.getPerson())),
                    LanguageModLoader.format(vote.approved() ? "signing_vote_yes_body" : "signing_vote_no_body",
                            LetterTokens.player(p, CandidateSources.name(p.getPerson())), com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(t.weekly()),
                            com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(vote.bandWeekly()), vote.yes(), vote.no()));
        }
        if (!vote.approved()) {
            return new Result(VOTED_DOWN, null, vote.yes(), vote.no());
        }
        c.setProApproach(now);
        ContractTerms.Odds odds = odds(game, club, p, t, day);
        RandomSource rng = root.fork("turnpro:" + club.getId() + ":" + p.getId() + ":" + day);
        if (!ContractTerms.accepts(odds.chance(), rng)) {
            return new Result(REFUSED, odds.cause(), vote.yes(), vote.no());
        }
        engage(game, club, p, c, t, now);
        return new Result(ACCEPTED, null, vote.yes(), vote.no());
    }

    private static void engage(SaveGame game, Club club, Player p, PlayerContract c, Terms t, LocalDateTime now) {
        c.setContractType(t.semi() ? ContractType.SEMI_PROFESSIONAL : ContractType.PROFESSIONAL);
        // RULE-WAGE: a League club pays no more than the maximum wage (the drafted terms already stop there)
        BigDecimal cap = Signings.wageCap(game, club, now.toLocalDate());
        c.setWeeklyWage(WageCap.clamp(t.weekly(), cap));
        c.setSummerWage(WageCap.clamp(t.summer(), cap));
        c.setWeeklyExpenses(BigDecimal.ZERO);
        c.setTurnedPaid(now);
        if (!t.semi()) {
            p.setPlayerProfession(null); // a professional has no day work
        }
        Registrations.register(game, club, p, true, null, now, true);
        if (Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, Signings.MSG_OFFER,
                    LanguageModLoader.format("turnpro_letter_title", CandidateSources.name(p.getPerson())),
                    LanguageModLoader.format("turnpro_letter_body", LetterTokens.player(p, CandidateSources.name(p.getPerson())),
                            terms(t)));
        }
    }

    /** "semi-professional, 12s a week" / "professional, 25s a week, 11s in summer" */
    public static String terms(Terms t) {
        String wage = LanguageModLoader.format(t.semi() ? "signing_terms_semi_wage" : "signing_terms_wage",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(t.weekly()));
        return t.summer() != null && t.summer().signum() > 0
                ? wage + LanguageModLoader.format("signing_terms_summer", com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(t.summer())) : wage;
    }

    /** The answer in words (the dialog's text). */
    public static String answer(Result r, Terms t) {
        switch (r.code()) {
            case ACCEPTED:
                return LanguageModLoader.format("turnpro_result_accepted", terms(t));
            case REFUSED:
                return LanguageModLoader.getValue(REFUSED_KEY + (r.reason() != null ? r.reason() : "elsewhere"));
            case VOTED_DOWN:
                return LanguageModLoader.format("terms_result_voted_down", com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(t.weekly()));
            default:
                return LanguageModLoader.getValue(r.code());
        }
    }

    // ------------------------------------------------------------------------------------------------- AI

    /**
     * D31: each Monday an AI club whose professionals fall short of its band's share of the squad puts paid terms to
     * its best amateur (by ability): professional when it can carry the season's wage ({@link Signings#affords}),
     * else semi-professional. One man a week at most, by {@link #AI_CHANCE}. The same function as the player's.
     */
    /**
     * FIX-ALLIANCE-AM (D31): true when the data's {@code amateur} band of the season being prepared on {@code day}
     * ({@link SeasonCalendar#dataSeasonOf}: from 1 April in England) lists the club. A club that enters the world with
     * that season's squad (Oxford University and Corinthians on 1 April 1889) still reads the closing season's band
     * for April, which does not name it; its committee does not put its amateurs on wages in those weeks.
     */
    static boolean amateurNextSeason(Club club, LocalDate day) {
        if (club == null || club.getDataId() == null || day == null) {
            return false;
        }
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        int season = SeasonCalendar.dataSeasonOf(day, country);
        return ContractBand.AMATEUR.equals(ContractBand.forStanding(
                DatabaseLoader.getInstance().getContractBands(season), club.getDataId(), ContractBand.OTHER).getStanding());
    }

    public static void aiDaily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        LocalDate day = now.toLocalDate();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club)) {
                continue;
            }
            ContractBand band = bandOf(game, club, day);
            if (band.getSeasonWageMax().signum() <= 0) {
                continue; // a club of amateurs pays nobody
            }
            if (amateurNextSeason(club, day)) {
                continue; // FIX-ALLIANCE-AM: nor does one the season being prepared lists as amateurs
            }
            int men = club.getPlayers().size();
            int paidMen = 0;
            Player best = null;
            double bestAbility = -1;
            for (Player p : club.getPlayers()) {
                PlayerContract c = p.getId() != null ? club.getContractForPlayer(p.getId()) : null;
                if (c == null) {
                    continue;
                }
                if (!c.isAmateur()) {
                    paidMen++;
                } else if (whyNot(game, club, p, day) == null) {
                    double a = ContractTerms.ability(p);
                    if (a > bestAbility || (a == bestAbility && best != null && p.getId() < best.getId())) {
                        best = p;
                        bestAbility = a;
                    }
                }
            }
            if (best == null || men == 0 || paidMen >= band.getProfessionalShare() * men - AI_SHARE_SLACK) {
                continue;
            }
            RandomSource rng = root.fork("turnpro-ai:" + club.getId() + ":" + day);
            if (rng.nextDouble() >= AI_CHANCE) {
                continue;
            }
            Terms pro = draft(game, club, best, PROFESSIONAL, day);
            Terms put = Signings.affords(club, Signings.pence(pro.weekly())) ? pro
                    : draft(game, club, best, SEMI_PROFESSIONAL, day);
            // FIX-AIMONEY: the secretary knows his committee: no terms it would vote down (beyond the club's means
            // or the money in hand), so a club in debt turns nobody paid
            if (paid(put) && !Committee.previewTurn(game, club, put.weekly()).approved()) {
                put = put.semi() ? null : draft(game, club, best, SEMI_PROFESSIONAL, day);
                if (put != null && !Committee.previewTurn(game, club, put.weekly()).approved()) {
                    put = null;
                }
            }
            if (paid(put)) {
                offer(game, club, best, put, now, root);
            }
        }
    }
}
