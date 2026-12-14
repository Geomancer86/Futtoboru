package com.rndmodgames.futtoboru.engine.committee;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.CommitteeMotion.MemberVote;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.recruitment.Advert;
import com.rndmodgames.futtoboru.data.recruitment.Newspaper;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.contracts.WageRelief;
import com.rndmodgames.futtoboru.engine.discipline.RuleBook;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.messages.PressRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.training.AwayVenues;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * COM-01: a motion put to the committee, one a month. The secretary asks for a wider wage band, money for an advert
 * in the papers, or money for a week away before a cup tie; the committee votes man by man and the vote is kept by
 * name in the minute book ({@link ClubCommittee#getMotions()}). A carried motion works through the systems that
 * already exist: the band ({@link ClubCommittee#setWageBandPence}), {@link CandidateSources#placeAdvert},
 * {@link Training#bookSpecialWeek}. Weights are placeholders (D30).
 *
 * <p>The vote draws nothing, like {@link Committee#approveWage}: each man's seeded generosity, the confidence in the
 * secretary, the purse and his office decide it, so the player can read it beforehand ({@link #forecast}). The only
 * draws are the AI secretaries' ({@link #aiMonthly}, the stream {@code committee-motion:<club>:<year-month>}), who
 * put motions through the same {@link #put} (D31). GRD-01a: a close-season ground work ({@link GroundWorks}) is a motion
 * too, one of {@link GroundWorks#KINDS}; a carried one is paid at once and built by its date.
 */
public final class Motions {

    public static final List<String> KINDS = List.of(CommitteeMotion.WAGE_BAND, CommitteeMotion.ADVERT,
            CommitteeMotion.WEEK_AWAY, CommitteeMotion.ADMISSION, CommitteeMotion.TRAINER_WAGE,
            CommitteeMotion.FAMOUS_FRIENDLY);

    /** A man votes yes at this score. */
    static final double YES_AT = 0.5;
    /** The band widens by this share of itself. */
    static final double BAND_WIDEN = 0.25;
    /** The band may be widened this many times a season. */
    static final int BANDS_A_SEASON = 2;
    /** A year of the cost in hand makes a purse "full" (times the cost). */
    static final int FULL_PURSE_TIMES = 4;
    /** What a kind costs in the members' eyes (permanent: harder; placeholders). */
    static final double HARD_BAND = 0.1;
    static final double HARD_ADVERT = 0.0;
    static final double HARD_WEEK = 0.05;
    /** a ground work binds the club for good (placeholder) */
    static final double HARD_GROUND = 0.1;
    /** MEANS-01: more for wages binds the season's books (placeholder) */
    static final double HARD_MEANS = 0.05;
    /** MEANS-01: how much each stature word above the middle eases more for wages (placeholder) */
    static final double MEANS_STANDING = 0.05;
    /** AI secretaries put a motion on this day of the month, with this chance. */
    public static final int AI_DAY = 8;
    static final double AI_CHANCE = 0.35;

    private Motions() {
    }

    /** @return the bundle key naming a kind of motion */
    public static String kindKey(String kind) {
        if (GroundWorks.isKind(kind)) {
            return GroundWorks.nameKey(kind);
        }
        if (RuleBook.isRuleKind(kind)) {
            return "motion_kind_" + kind;
        }
        if (isPressKind(kind) || CommitteeMotion.SACK_TRAINER.equals(kind)
                || CommitteeMotion.FRIENDLY_ABROAD.equals(kind) || CommitteeMotion.BAN_DRINK.equals(kind)) {
            return "motion_kind_" + kind; // PRESS-01
        }
        if (CommitteeMotion.WAGE_MEANS.equals(kind)) {
            return "motion_kind_wage_means"; // MEANS-01
        }
        return CommitteeMotion.ADVERT.equals(kind) ? "motion_kind_advert"
                : CommitteeMotion.WEEK_AWAY.equals(kind) ? "motion_kind_week_away" : "motion_kind_wage_band";
    }

    /** PRESS-01: one of the three motions of the press-relations card (admission, trainer's wage, famous friendly) */
    static boolean isPressKind(String kind) {
        return CommitteeMotion.ADMISSION.equals(kind) || CommitteeMotion.TRAINER_WAGE.equals(kind)
                || CommitteeMotion.FAMOUS_FRIENDLY.equals(kind);
    }

    /** the numbers of the new motions (placeholder data, D30) */
    private static PressRules numbers() {
        return PressRules.current();
    }

    private static boolean carriedThisSeason(SaveGame game, ClubCommittee c, String kind, LocalDateTime now) {
        for (CommitteeMotion m : c.getMotions()) {
            if (kind.equals(m.getKind()) && m.isPassed()
                    && java.util.Objects.equals(m.getSeasonYear(), CommitteeManager.seasonOf(game, now))) {
                return true;
            }
        }
        return false;
    }

    /** @return the money in pence the motion asks the club to pay once (0 for the band) */
    public static int costOf(SaveGame game, Club club, String kind, LocalDateTime now) {
        if (GroundWorks.isKind(kind)) {
            return GroundWorks.priced(game, kind).costPence();
        }
        if (CommitteeMotion.FAMOUS_FRIENDLY.equals(kind)) {
            return (int) Math.round(numbers().getInt(PressRules.FAMOUS_GUARANTEE) // ENGREV-13/21: 1888 pounds, carried to the career's price level
                    * com.rndmodgames.futtoboru.system.newgame.Inflation.costFactor(game, now.toLocalDate()).doubleValue());
        }
        if (CommitteeMotion.ADVERT.equals(kind)) {
            Newspaper paper = cheapestPaper(game, club, now);
            return paper != null ? paper.costPence() : 0;
        }
        if (CommitteeMotion.WEEK_AWAY.equals(kind)) {
            Training.Quote q = Training.quote(club, AwayVenues.INN, now, rules());
            return q != null ? q.totalPence() : 0;
        }
        return 0;
    }

    /** @return the bundle key of why this motion cannot be put now, or null when it can */
    public static String whyNot(SaveGame game, Club club, String kind, LocalDateTime now) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || c.getMembers().isEmpty() || now == null) {
            return "motion_no_committee";
        }
        for (CommitteeMotion m : c.getMotions()) {
            if (!m.isBooking() && !m.isTabled() && m.getPutOn() != null && m.getPutOn().getYear() == now.getYear()
                    && m.getPutOn().getMonthValue() == now.getMonthValue()) {
                return "motion_this_month";
            }
        }
        if (RuleBook.isRuleKind(kind)) {
            return RuleBook.targetOf(club, kind) == null ? "motion_rules_end" : null; // DIS-03
        }
        if (GroundWorks.isKind(kind)) {
            return GroundWorks.whyNot(club, kind, now);
        }
        if (CommitteeMotion.ADMISSION.equals(kind)) {
            return c.getAdmissionPercent() >= numbers().getInt(PressRules.ADMISSION_MAX) ? "motion_admission_top" : null;
        }
        if (CommitteeMotion.TRAINER_WAGE.equals(kind)) {
            if (game == null || !game.getTrainerWages().containsKey(String.valueOf(club.getId()))) {
                return "motion_no_trainer";
            }
            return carriedThisSeason(game, c, kind, now) ? "motion_trainer_enough" : null;
        }
        if (CommitteeMotion.FAMOUS_FRIENDLY.equals(kind)) {
            if (carriedThisSeason(game, c, kind, now)) {
                return "motion_famous_enough";
            }
            if (FamousFriendlies.plan(game, club, now, numbers().getInt(PressRules.FAMOUS_NOTICE_DAYS)) == null) {
                return "motion_no_famous";
            }
            BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
            return FamousFriendlies.affordable(game, club, balance, Shortlists.pounds(costOf(game, club, kind, now)))
                    ? null : "motion_no_money";
        }
        if (CommitteeMotion.WAGE_MEANS.equals(kind)) {
            return whyNotMeans(game, club, c, now); // MEANS-01
        }
        if (CommitteeMotion.WAGE_BAND.equals(kind)) {
            int carried = 0;
            for (CommitteeMotion m : c.getMotions()) {
                if (CommitteeMotion.WAGE_BAND.equals(m.getKind()) && m.isPassed()
                        && java.util.Objects.equals(m.getSeasonYear(), CommitteeManager.seasonOf(game, now))) {
                    carried++;
                }
            }
            return carried >= BANDS_A_SEASON ? "motion_band_enough" : null;
        }
        if (CommitteeMotion.ADVERT.equals(kind)) {
            Newspaper paper = cheapestPaper(game, club, now);
            if (paper == null) {
                return "motion_no_paper";
            }
            return CandidateSources.canAfford(club, paper.costPence()) ? null : "motion_no_money";
        }
        if (CommitteeMotion.WEEK_AWAY.equals(kind)) {
            TrainingRules.Week week = cheapestWeek();
            Match tie = Training.bookableTie(club, now.toLocalDate(), rules());
            if (week == null || tie == null) {
                return "motion_no_tie";
            }
            if (Training.bookedFor(club, tie) != null) {
                return "motion_week_booked";
            }
            BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
            return balance.compareTo(Shortlists.pounds(costOf(game, club, kind, now))) >= 0 ? null : "motion_no_money";
        }
        return "motion_no_committee";
    }

    /**
     * MEANS-01 rule 3: "more for wages" may be asked once a month (the one motion a month), at most
     * {@link WageRelief#GRANTS_A_SEASON} carried a season, by a club whose wages have a limit to raise and whose bank
     * still lends (the facility pays for it, so a club past its limit is refused before the vote).
     */
    static String whyNotMeans(SaveGame game, Club club, ClubCommittee c, LocalDateTime now) {
        int carried = 0;
        for (CommitteeMotion m : c.getMotions()) {
            if (CommitteeMotion.WAGE_MEANS.equals(m.getKind()) && m.isPassed()
                    && java.util.Objects.equals(m.getSeasonYear(), CommitteeManager.seasonOf(game, now))) {
                carried++;
            }
        }
        if (carried >= WageRelief.GRANTS_A_SEASON) {
            return "motion_means_enough";
        }
        if (game == null || StartingTerms.engagingMeans(game, club, ContractCalendar.seasonOf(now.toLocalDate()),
                now.toLocalDate()) == null) {
            return "motion_means_no_limit";
        }
        BigDecimal limit = club.getBudget() != null ? club.getBudget().getFacilityLimit() : null;
        if (limit == null || limit.signum() <= 0
                || com.rndmodgames.futtoboru.engine.finances.BudgetManager.debt(club).compareTo(limit) >= 0) {
            return "motion_means_no_facility";
        }
        return null;
    }

    /**
     * MEANS-01: an AI secretary asks for more for wages by the same rule when his squad is below the band's size and
     * the wages left would not carry one more man at the band's maximum, with the club out of debt.
     */
    static boolean aiWantsMeans(SaveGame game, Club club, LocalDateTime now) {
        java.time.LocalDate day = now.toLocalDate();
        int season = ContractCalendar.seasonOf(day);
        com.rndmodgames.futtoboru.data.ContractBand band = ContractManager.bandOf(game, club, season);
        BigDecimal means = StartingTerms.engagingMeans(game, club, season, day);
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        if (means == null || band.getSeasonWageMax() == null || balance.signum() < 0
                || club.getPlayers().size() >= band.getSquadSize()) {
            return false;
        }
        BigDecimal room = means.subtract(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false));
        return room.compareTo(band.getSeasonWageMax()) < 0;
    }

    /**
     * TR-4b: a booking above the cost band goes to the committee: the vote is by name, kept in the minute book (not
     * the one motion a month), and a carried one books the week. The tally draws nothing, as for any motion.
     *
     * @return true when carried and booked
     */
    public static boolean putBooking(SaveGame game, Club club, String weekId, Match tie, LocalDateTime now,
            TrainingRules rules) {
        Training.Quote q = Training.quote(club, weekId, now, rules);
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (q == null || c == null || c.getMembers().isEmpty()) {
            return false;
        }
        CommitteeMotion motion = new CommitteeMotion();
        motion.setKind(CommitteeMotion.WEEK_AWAY);
        motion.setDetail(weekId);
        motion.setMatchId(tie != null ? tie.getId() : null);
        motion.setPutOn(now);
        motion.setSeasonYear(CommitteeManager.seasonOf(game, now));
        motion.setCostPence(q.totalPence());
        motion.getVotes().addAll(tally(club, CommitteeMotion.WEEK_AWAY, q.totalPence()));
        int yes = 0;
        for (MemberVote v : motion.getVotes()) {
            yes += v.isYes() ? 1 : 0;
        }
        motion.setPassed(yes > motion.getVotes().size() - yes);
        if (motion.isPassed() && Training.bookSpecialWeek(game, club, weekId, now, rules) != Training.Booking.BOOKED) {
            motion.setPassed(false);
        }
        c.addMotion(motion);
        return motion.isPassed();
    }

    /** @return how the committee leans on a booking of that cost today, in words (the same tally as the vote) */
    public static String forecastBooking(Club club, int costPence) {
        int margin = 0;
        for (MemberVote v : tally(club, CommitteeMotion.WEEK_AWAY, costPence)) {
            margin += v.isYes() ? 1 : -1;
        }
        return margin >= 2 ? "motion_forecast_likely" : margin == 1 ? "motion_forecast_narrow_yes"
                : margin >= -1 ? "motion_forecast_narrow_no" : "motion_forecast_unlikely";
    }

    /** @return true when a booking for that tie was already put to the committee (an AI club does not ask twice) */
    public static boolean askedFor(Club club, Match tie) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || tie == null || tie.getId() == null) {
            return false;
        }
        for (CommitteeMotion m : c.getMotions()) {
            if (m.isBooking() && tie.getId().equals(m.getMatchId())) {
                return true;
            }
        }
        return false;
    }

    /** The cheapest paper the club may advertise in today (founded, no advert of its own still running there). */
    static Newspaper cheapestPaper(SaveGame game, Club club, LocalDateTime now) {
        Newspaper best = null;
        for (Newspaper p : CandidateSources.newspapers(now)) {
            if (club != null && club.getId() != null && game != null
                    && CandidateSources.running(game, club, p.dataId(), now) == null
                    && (best == null || p.costPence() < best.costPence())) {
                best = p;
            }
        }
        return best;
    }

    /** RF-02: the training rules (the committee package still looks the database up statically). */
    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private static TrainingRules.Week cheapestWeek() {
        TrainingRules.Week best = null;
        for (TrainingRules.Week w : rules().weeks()) {
            if (best == null || w.costPence() < best.costPence()) {
                best = w;
            }
        }
        return best;
    }

    /**
     * Every member's vote on a motion now (nothing is changed): his seeded generosity, the confidence in the
     * secretary, the purse after the cost, his office and what the kind of motion binds the club to; he votes yes at
     * {@link #YES_AT}, and the reason he gives is the factor that weighed most with him.
     */
    public static List<MemberVote> tally(Club club, String kind, int costPence) {
        List<MemberVote> votes = new ArrayList<>();
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null) {
            return votes;
        }
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        BigDecimal cost = Shortlists.pounds(costPence);
        double mood = (c.getConfidence() - 50) / 100.0;
        double money;
        if (costPence <= 0) {
            money = balance.signum() < 0 ? -0.25 : 0;
        } else if (balance.subtract(cost).signum() < 0) {
            money = -0.25;
        } else {
            money = balance.compareTo(cost.multiply(BigDecimal.valueOf(FULL_PURSE_TIMES))) >= 0 ? 0.1 : -0.05;
        }
        double hard = CommitteeMotion.WAGE_MEANS.equals(kind) ? meansHard(club)
                : CommitteeMotion.WAGE_BAND.equals(kind) ? HARD_BAND
                : GroundWorks.isKind(kind) ? HARD_GROUND
                : CommitteeMotion.WEEK_AWAY.equals(kind) ? HARD_WEEK
                : CommitteeMotion.ADMISSION.equals(kind) ? numbers().get(PressRules.HARD_ADMISSION)
                : CommitteeMotion.TRAINER_WAGE.equals(kind) ? numbers().get(PressRules.HARD_TRAINER)
                : CommitteeMotion.FAMOUS_FRIENDLY.equals(kind) ? numbers().get(PressRules.HARD_FAMOUS) : HARD_ADVERT;
        boolean rules = RuleBook.isRuleKind(kind);
        for (CommitteeMember m : c.getMembers()) {
            // DIS-03: on the rule book a close-fisted man wants the firmer hand and an open-handed one the softer
            double gen = (m.getGenerosity() - 0.5) * (CommitteeMotion.RULES_STRICTER.equals(kind) ? -1 : 1);
            double office = (CommitteeMember.TREASURER.equals(m.getRole()) ? -0.1
                    : CommitteeMember.PRESIDENT.equals(m.getRole()) ? 0.05 : 0) - hard;
            double score = 0.5 + gen + mood + money + office;
            boolean yes = score >= YES_AT;
            double[] parts = { gen, mood, money, office };
            int at = 0;
            for (int i = 1; i < parts.length; i++) {
                if (yes ? parts[i] > parts[at] : parts[i] < parts[at]) {
                    at = i;
                }
            }
            votes.add(new MemberVote(m.getFullName(), m.getRole(), yes,
                    rules && at == 0 ? "motion_reason_" + kind + (yes ? "_yes" : "_no") : reason(at, yes)));
        }
        return votes;
    }

    /**
     * MEANS-01: what more for wages weighs with the members: {@link #HARD_MEANS}, eased for a club of standing (its
     * stature, D60 P6: a great name's committee finds the money) and stiffened for a parish side; placeholders (D30).
     */
    static double meansHard(Club club) {
        double hard = HARD_MEANS;
        if (com.rndmodgames.futtoboru.engine.club.ClubStature.pointsOrNull(club) != null) {
            hard -= MEANS_STANDING * (com.rndmodgames.futtoboru.engine.club.ClubStature.of(club) - 3);
        }
        return hard;
    }

    private static String reason(int factor, boolean yes) {
        switch (factor) {
        case 0:
            return yes ? "motion_reason_open_handed" : "motion_reason_close_fisted";
        case 1:
            return yes ? "motion_reason_trusts" : "motion_reason_uneasy";
        case 2:
            return yes ? "motion_reason_purse_full" : "motion_reason_purse_thin";
        default:
            return yes ? "motion_reason_for_the_club" : "motion_reason_the_ledger";
        }
    }

    /** @return the bundle key of how the committee leans on this motion today, in words (the same tally as the vote) */
    public static String forecast(SaveGame game, Club club, String kind, LocalDateTime now) {
        int margin = 0;
        for (MemberVote v : tally(club, kind, costOf(game, club, kind, now))) {
            margin += v.isYes() ? 1 : -1;
        }
        return margin >= 2 ? "motion_forecast_likely" : margin == 1 ? "motion_forecast_narrow_yes"
                : margin >= -1 ? "motion_forecast_narrow_no" : "motion_forecast_unlikely";
    }

    /**
     * Puts a motion: the committee votes, the minute is kept, and a carried motion takes effect.
     *
     * @return the motion with its votes, or null when it cannot be put ({@link #whyNot})
     */
    public static CommitteeMotion put(SaveGame game, Club club, String kind, LocalDateTime now, RandomSource root) {
        if (game == null || whyNot(game, club, kind, now) != null) {
            return null;
        }
        ClubCommittee c = club.getCommittee();
        CommitteeMotion motion = new CommitteeMotion();
        motion.setKind(kind);
        motion.setPutOn(now);
        motion.setSeasonYear(CommitteeManager.seasonOf(game, now));
        motion.setCostPence(costOf(game, club, kind, now));
        motion.getVotes().addAll(tally(club, kind, motion.getCostPence()));
        int yes = 0;
        for (MemberVote v : motion.getVotes()) {
            yes += v.isYes() ? 1 : 0;
        }
        motion.setPassed(yes > motion.getVotes().size() - yes);
        if (motion.isPassed() && !carryOut(game, club, c, motion, now, root)) {
            motion.setPassed(false); // it could not be done after all: the minute says it fell
        }
        c.addMotion(motion);
        return motion;
    }

    private static boolean carryOut(SaveGame game, Club club, ClubCommittee c, CommitteeMotion motion,
            LocalDateTime now, RandomSource root) {
        String kind = motion.getKind();
        if (RuleBook.isRuleKind(kind)) {
            return RuleBook.post(club, kind, now);
        }
        if (GroundWorks.isKind(kind)) {
            return GroundWorks.start(club, kind, now);
        }
        if (CommitteeMotion.ADMISSION.equals(kind)) {
            int pct = Math.min(numbers().getInt(PressRules.ADMISSION_MAX),
                    c.getAdmissionPercent() + numbers().getInt(PressRules.ADMISSION_STEP));
            c.setAdmissionPercent(pct);
            SupportersMood s = Supporters.of(club); // a dearer gate is not liked on the terraces
            s.setMood(Math.max(0, Math.min(100, s.getMood() + numbers().getInt(PressRules.ADMISSION_MOOD))));
            return true;
        }
        if (CommitteeMotion.TRAINER_WAGE.equals(kind)) {
            String id = String.valueOf(club.getId());
            Integer wage = game.getTrainerWages().get(id);
            if (wage == null) {
                return false;
            }
            game.getTrainerWages().put(id,
                    wage + Math.max(1, (int) Math.round(wage * numbers().get(PressRules.TRAINER_RISE) / 100.0)));
            return true;
        }
        if (CommitteeMotion.FAMOUS_FRIENDLY.equals(kind)) {
            Match friendly = FamousFriendlies.arrange(game, club, now, numbers().getInt(PressRules.FAMOUS_NOTICE_DAYS),
                    motion.getCostPence());
            if (friendly == null) {
                return false;
            }
            motion.setMatchId(friendly.getId());
            return true;
        }
        if (CommitteeMotion.WAGE_MEANS.equals(kind)) {
            WageRelief.grant(club, ContractCalendar.seasonOf(now.toLocalDate())); // MEANS-01: on the facility
            return true;
        }
        if (CommitteeMotion.WAGE_BAND.equals(kind)) {
            int band = c.getWageBandPence() != null ? c.getWageBandPence() : Committee.DEFAULT_BAND_PENCE;
            c.setWageBandPence(band + Math.max(1, (int) Math.round(band * BAND_WIDEN)));
            return true;
        }
        if (CommitteeMotion.ADVERT.equals(kind)) {
            Newspaper paper = cheapestPaper(game, club, now);
            return paper != null && root != null
                    && CandidateSources.placeAdvert(game, club, paper.dataId(), Advert.ANY, now, root) != null;
        }
        return Training.bookSpecialWeek(game, club, AwayVenues.INN, now, rules()) == Training.Booking.BOOKED;
    }

    /**
     * D31: on the {@link #AI_DAY}th of each month every AI secretary may put a motion (chance {@link #AI_CHANCE}, the
     * kind drawn from those he may put), on the stream {@code committee-motion:<club>:<year-month>}.
     *
     * @return the motions put
     */
    public static int aiMonthly(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || now.getDayOfMonth() != AI_DAY) {
            return 0;
        }
        int put = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getCommittee() == null || TeamSheets.isManaged(club, game)) {
                continue;
            }
            String rules = RuleBook.aiProposal(game, club, now); // DIS-03b: his own rule book, same put and vote by name
            if (rules != null && put(game, club, rules, now, root) != null) {
                put++;
                continue;
            }
            // MEANS-01: short of wages for the men it needs, he asks for more by the player's rule (no draw)
            if (whyNot(game, club, CommitteeMotion.WAGE_MEANS, now) == null && aiWantsMeans(game, club, now)
                    && put(game, club, CommitteeMotion.WAGE_MEANS, now, root) != null) {
                put++;
                continue;
            }
            RandomSource rng = root.fork("committee-motion:" + CommitteeManager.key(club) + ":" + now.getYear() + "-"
                    + now.getMonthValue());
            if (rng.nextDouble() >= AI_CHANCE) {
                continue;
            }
            List<String> may = new ArrayList<>();
            for (String kind : KINDS) {
                if (whyNot(game, club, kind, now) == null) {
                    may.add(kind);
                }
            }
            if (!may.isEmpty() && put(game, club, may.get(rng.nextInt(may.size())), now, root) != null) {
                put++;
            }
        }
        GroundWorks.aiMonthly(game, now, root); // GRD-01a: its own stream, so the motions above draw as before
        return put;
    }
}
