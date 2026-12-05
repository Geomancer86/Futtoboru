package com.rndmodgames.futtoboru.engine.discipline;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.CommitteeMotion.MemberVote;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.engine.training.TrainingMethods;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DIS-03: the club's rule book, a posted scale of fines ({@link #SOFT}, {@link #FAIR}, {@link #STRICT}) for the
 * offences of {@link DisciplineCases}: lateness, missing training, drink (more when the club has the temperance rule of
 * TRN-03a and he broke it) and insolence to the trainer or committee. The secretary changes the scale by a committee
 * motion ({@link CommitteeMotion#RULES_STRICTER} / {@link CommitteeMotion#RULES_SOFTER}, voted by name in
 * {@code Motions}); a club that never voted has the scale its committee's character gives it (strict men, strict
 * book), so an AI club keeps its own rule book and applies it by the same code (D31). A man's third offence in a
 * football year is not fined: the committee hears it ({@link #hear}) and suspends him, lists him open to offers or
 * releases him. The men take the rule to heart weekly ({@link #weeklySpirits}). Every number is a placeholder (D30);
 * the sourced shape is a fixed small sum (5s to 20s, Queen's Park 1878 20s for disorderly conduct, VICES_HEALTH_1888-92
 * finding 7), the committee's discretion and a month's suspension for drink.
 */
public final class RuleBook {

    public static final String SOFT = "soft";
    public static final String FAIR = "fair";
    public static final String STRICT = "strict";
    public static final String[] SCALES = { SOFT, FAIR, STRICT };

    /** the committee decisions of a third offence */
    public static final String SUSPEND = "suspend";
    public static final String LIST = "list";
    public static final String RELEASE = "release";

    /** offences in a football year at which the committee hears the case (placeholder) */
    public static final int HEARD_AT = 3;
    /** a mean generosity below this gives a strict book, above {@link #SOFT_ABOVE} a soft one (placeholders) */
    static final double STRICT_BELOW = 0.42;
    static final double SOFT_ABOVE = 0.58;
    /** the fine in pounds per scale: late, absence, drink, insolence (5s = 0.25) */
    private static final double[][] FINES = {
            { 0.10, 0.10, 0.25, 0.25 }, // soft
            { 0.25, 0.25, 0.50, 0.50 }, // fair
            { 0.50, 0.50, 1.00, 1.00 } }; // strict
    /** extra pounds when a man breaks the temperance rule (placeholder) */
    static final double TEMPERANCE_EXTRA = 0.25;
    /** weekly spirits: strict souring, fair and settled calming (placeholders) */
    static final double STRICT_SPIRITS = -0.5;
    static final double FAIR_SPIRITS = 0.3;
    static final double CHANGE_SPIRITS = -0.3;
    /** a month after a change the men are settled */
    static final int SETTLE_DAYS = 28;
    /** chances of an offence per scale (soft lets drink spread, strict keeps the men careful; placeholders) */
    static final double[] RATE = { 1.3, 1.0, 0.7 };
    static final double[] DRINK_WEIGHT = { 1.6, 1.0, 0.6 };
    /** the stars' cuts on the weekly figure (strict .. fair) */
    private static final double[] MOOD_CUTS = { -0.4, -0.1, 0.1, 0.25 };

    private RuleBook() {
    }

    // ------------------------------------------------------------------------------------------------ the scale

    /** @return the scale posted at the club: the voted one, else by the committee's character (fair without one) */
    public static String scaleOf(Club club) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null) {
            return FAIR;
        }
        if (c.getRuleScale() != null) {
            return c.getRuleScale();
        }
        return byCharacter(c);
    }

    /** @return true when the secretary has put the scale to a vote (else it is the committee's own) */
    public static boolean isVoted(Club club) {
        return club != null && club.getCommittee() != null && club.getCommittee().getRuleScale() != null;
    }

    static String byCharacter(ClubCommittee c) {
        if (c.getMembers().isEmpty()) {
            return FAIR;
        }
        double sum = 0;
        for (CommitteeMember m : c.getMembers()) {
            sum += m.getGenerosity();
        }
        double mean = sum / c.getMembers().size();
        return mean < STRICT_BELOW ? STRICT : mean > SOFT_ABOVE ? SOFT : FAIR;
    }

    static int index(String scale) {
        return STRICT.equals(scale) ? 2 : SOFT.equals(scale) ? 0 : 1;
    }

    /** @return the scale one step stricter or softer than {@code scale}, or null at the end of the range */
    public static String step(String scale, boolean stricter) {
        int i = index(scale) + (stricter ? 1 : -1);
        return i < 0 || i > 2 ? null : SCALES[i];
    }

    /** @return the bundle key naming an offence kind in the posted scale */
    public static String kindKey(String kind) {
        return switch (kind) {
            case DisciplineCases.LATE_TRAIN -> "rules_kind_late-train";
            case DisciplineCases.DRINK -> "rules_kind_drink";
            case DisciplineCases.INSOLENCE -> "rules_kind_insolence";
            default -> "rules_kind_absence";
        };
    }

    /** @return the bundle key naming a scale */
    public static String scaleKey(String scale) {
        return "rules_scale_" + scale;
    }

    // ------------------------------------------------------------------------------------------------ the fines

    /** @return the fine in pounds the posted scale gives for that offence kind of {@link DisciplineCases} */
    public static BigDecimal fineFor(Club club, String kind) {
        double f = FINES[index(scaleOf(club))][column(kind)];
        if (DisciplineCases.DRINK.equals(kind) && temperance(club)) {
            f += TEMPERANCE_EXTRA;
        }
        return BigDecimal.valueOf(f).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static int column(String kind) {
        return DisciplineCases.LATE_TRAIN.equals(kind) ? 0 : DisciplineCases.DRINK.equals(kind) ? 2
                : DisciplineCases.INSOLENCE.equals(kind) ? 3 : 1;
    }

    /** @return true when the club has set the temperance rule for its men (TRN-03a) */
    public static boolean temperance(Club club) {
        return club != null && club.getTraining() != null && "temperance".equals(
                TrainingMethods.methodOf(club, TrainingMethods.DRINK, 1888).id());
    }

    /** @return the scale's multiplier on the chance a man offends (soft books let the trouble spread) */
    public static double rate(Club club) {
        return RATE[index(scaleOf(club))];
    }

    /** @return the scale's multiplier on the weight of drink among the offences */
    public static double drinkWeight(Club club) {
        return DRINK_WEIGHT[index(scaleOf(club))];
    }

    // ------------------------------------------------------------------------------------------------ the men

    /** @return how many offences a man of the club has on the books in the football year of {@code day}, this one included */
    public static int offencesThisYear(SaveGame game, Player p, LocalDateTime day) {
        int year = CommitteeManager.seasonOf(game, day);
        int n = 0;
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (p.getId().equals(c.getPlayerId()) && c.getOffenceDate() != null
                    && CommitteeManager.seasonOf(game, c.getOffenceDate()) == year) {
                n++;
            }
        }
        return n;
    }

    /** @return true when a rule was changed less than a month ago */
    public static boolean unsettled(Club club, LocalDateTime today) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        return c != null && c.getRuleChangedOn() != null
                && c.getRuleChangedOn().plusDays(SETTLE_DAYS).isAfter(today);
    }

    /** @return the weekly spirits of every man of the club for its rule book (strict sours, a fair voted rule calms) */
    public static double weeklySpirits(Club club, LocalDateTime today) {
        String scale = scaleOf(club);
        double d = STRICT.equals(scale) ? STRICT_SPIRITS : FAIR.equals(scale) && isVoted(club) ? FAIR_SPIRITS : 0;
        return unsettled(club, today) ? d + CHANGE_SPIRITS : d;
    }

    /** Mondays (called by {@link Spirits#weekly}): the men take the club's rule to heart. */
    public static void weekly(Club club, LocalDateTime today) {
        double d = weeklySpirits(club, today);
        if (d == 0 || club == null || club.getPlayers() == null) {
            return;
        }
        for (Player p : club.getPlayers()) {
            if (p != null) {
                Spirits.shift(p, Temperament.swing(p, d)); // VH-3a: a hot head takes a strict book harder
            }
        }
    }

    /** @return the bundle key of how the men take the rule book, in words */
    public static String moodKey(Club club, LocalDateTime today) {
        double d = weeklySpirits(club, today);
        return d <= -0.4 ? "rules_mood_sour" : d < 0 ? "rules_mood_uneasy" : d > 0.1 ? "rules_mood_calm"
                : SOFT.equals(scaleOf(club)) ? "rules_mood_lax" : "rules_mood_even";
    }

    /** @return the stars for the same judgement (the secretary knows his own men: exact, D46) */
    public static PerceptionStars.Rating moodStars(Club club, LocalDateTime today) {
        return PerceptionStars.onScale(weeklySpirits(club, today), MOOD_CUTS);
    }

    /** @return the bundle key of why the men feel so about the rule book (the why line) */
    public static String whyKey(Club club, LocalDateTime today) {
        if (unsettled(club, today)) {
            return "rules_why_changed";
        }
        String scale = scaleOf(club);
        return STRICT.equals(scale) ? "rules_why_strict" : SOFT.equals(scale) ? "rules_why_soft"
                : isVoted(club) ? "rules_why_fair" : "rules_why_unposted";
    }

    // ------------------------------------------------------------------------------------------------ the committee

    /**
     * The committee hears a man's third offence of the year (no draw): each member votes by his generosity, his office
     * and the book's character; a majority for "no more of it" lists the man open to offers, all of them release him
     * (when the squad can spare him and the club can pay it); otherwise he is suspended for the next match.
     *
     * @return the votes by name, kept in {@code votes}; the decision is on the case
     */
    public static List<MemberVote> hear(SaveGame game, Club club, DisciplineCase c, Player p, LocalDateTime today,
            boolean managed) {
        List<MemberVote> votes = new ArrayList<>();
        ClubCommittee com = club.getCommittee();
        double low = Spirits.of(p) < DisciplineCases.rules().get("low-spirits-below") ? -0.15 : 0.0;
        boolean drink = DisciplineCases.DRINK.equals(c.getKind());
        if (com != null) {
            for (CommitteeMember m : com.getMembers()) {
                double hard = 0.5 - m.getGenerosity() + (drink ? 0.1 : 0) + (temperance(club) && drink ? 0.1 : 0)
                        + low + (CommitteeMember.PRESIDENT.equals(m.getRole()) ? -0.05 : 0);
                boolean yes = hard >= 0.1;
                votes.add(new MemberVote(m.getFullName(), m.getRole(), yes, yes ? "rules_reason_enough" : "rules_reason_mend"));
            }
        }
        int yes = 0;
        for (MemberVote v : votes) {
            yes += v.isYes() ? 1 : 0;
        }
        String decision = SUSPEND;
        if (!votes.isEmpty() && yes > votes.size() - yes) {
            decision = LIST;
            if (yes == votes.size() && MidSeasonRelease.whyNot(club, p) == null
                    && MidSeasonRelease.release(game, club, p, today, managed)) {
                decision = RELEASE;
            }
        }
        if (LIST.equals(decision) && !OpenToOffers.set(club, p, true)) {
            decision = SUSPEND;
        }
        if (!RELEASE.equals(decision)) {
            p.setSuspendedUntil(DisciplineCases.nextMatchDay(club, today));
        }
        Spirits.shift(p, Temperament.swing(p, DisciplineCases.rules().get("out-spirits"))); // VH-3a
        c.setDecision(decision);
        return votes;
    }

    // ------------------------------------------------------------------------------------------------ the motion

    /** @return the scale the motion would post (one step), or null when the book is at the end of its range */
    public static String targetOf(Club club, String kind) {
        return step(scaleOf(club), CommitteeMotion.RULES_STRICTER.equals(kind));
    }

    /** A carried rule motion posts the new scale. @return true when it was done */
    public static boolean post(Club club, String kind, LocalDateTime now) {
        String to = targetOf(club, kind);
        if (to == null || club.getCommittee() == null) {
            return false;
        }
        club.getCommittee().setRuleScale(to);
        club.getCommittee().setRuleChangedOn(now);
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the AI secretary

    /** offences in {@link #SETTLE_DAYS} days at which an AI secretary tables a stricter book (placeholder) */
    static final int SPREAD_AT = 3;
    /** mean spirits below this under a strict book make an AI secretary table a softer one (placeholder) */
    static final double SUNK_BELOW = 40.0;

    /**
     * D31/DIS-03b: the motion an AI secretary tables on his own rule book, or null. Stricter when offences have spread
     * (three or more in the last {@link #SETTLE_DAYS} days, or a third-offence hearing in them) and the book is not
     * yet strict; softer when the book is strict and the squad's mean spirits have sunk below {@link #SUNK_BELOW}.
     * Never within a month of the last change. Draws nothing; the vote is {@code Motions.put}'s, by name.
     */
    public static String aiProposal(SaveGame game, Club club, LocalDateTime now) {
        if (game == null || club == null || club.getCommittee() == null || club.getPlayers() == null || now == null
                || unsettled(club, now)) {
            return null;
        }
        LocalDateTime since = now.minusDays(SETTLE_DAYS);
        int recent = 0;
        boolean heard = false;
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (c.getOffenceDate() == null || c.getOffenceDate().isBefore(since) || c.getOffenceDate().isAfter(now)
                    || !isOfClub(club, c)) {
                continue;
            }
            recent++;
            heard |= c.getDecision() != null;
        }
        String scale = scaleOf(club);
        if ((recent >= SPREAD_AT || heard) && !STRICT.equals(scale)) {
            return CommitteeMotion.RULES_STRICTER;
        }
        if (STRICT.equals(scale) && Spirits.mean(club.getPlayers()) < SUNK_BELOW) {
            return CommitteeMotion.RULES_SOFTER;
        }
        return null;
    }

    private static boolean isOfClub(Club club, DisciplineCase c) {
        if (c.getClubId() != null) {
            return c.getClubId().equals(club.getId());
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getId().equals(c.getPlayerId())) {
                return true;
            }
        }
        return false;
    }

    /** @return true when the kind is a rule-book motion */
    public static boolean isRuleKind(String kind) {
        return CommitteeMotion.RULES_STRICTER.equals(kind) || CommitteeMotion.RULES_SOFTER.equals(kind);
    }

}
