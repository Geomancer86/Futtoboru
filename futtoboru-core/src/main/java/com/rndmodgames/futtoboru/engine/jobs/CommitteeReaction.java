package com.rndmodgames.futtoboru.engine.jobs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-06: a secretary's own committee reacts when another club approaches him ({@link JobOffer#isApproach()}). By
 * his standing with them (committee confidence), his fame and the club's means ({@link Committee#previewWage}) it will
 * <b>match</b> (a letter offering the wage the other club named), <b>grumble</b> (confidence dips a little when he
 * kept the approach to himself and the paper reported it) or <b>wish him well</b> (a weak or poor committee lets him
 * go). The paper hears of an approach with a chance that grows with his fame ({@link #LEAK_BASE}); a leak sets the
 * reaction off. He may instead show the letter to the committee ({@link #show}): that earns a little trust and may
 * bring a counter-offer. Declining punishes nothing. The same rule lets an AI club counter for the secretary another
 * club approaches ({@link #aiCounters}). Draw-free except the paper's hearing (a stream per offer); every number is a
 * placeholder (D30).
 */
public final class CommitteeReaction {

    public static final String MATCH = "match";
    public static final String GRUMBLE = "grumble";
    public static final String WISH_WELL = "wish_well";

    /** the letter types */
    public static final String MSG_TYPE = "COMMITTEE_APPROACH";

    /** confidence at which a committee will match another club's wage, placeholder (D30) */
    static final int MATCH_CONFIDENCE = 60;
    /** below this confidence a committee lets him go, placeholder (D30) */
    static final int WISH_BELOW = 40;
    /** fame a committee must think worth the wage, placeholder (D30) */
    static final int MATCH_FAME = 50;
    /** confidence a committee needs to answer a shown letter with a counter-offer anyway, placeholder (D30) */
    static final int COUNTER_CONFIDENCE = 50;
    /** confidence lost when he kept it to himself and the paper printed it, placeholder (D30) */
    static final int GRUMBLE_COST = 3;
    /** confidence earned by showing the letter openly, placeholder (D30) */
    static final int SHOW_TRUST = 2;
    /** the chance the paper hears of an approach, plus a little per point of fame, placeholder (D30) */
    static final double LEAK_BASE = 0.25;
    static final double LEAK_PER_FAME = 0.005;
    /** the five words of confidence as stars */
    static final double[] CUTS = { 20, 40, 60, 80 };

    private CommitteeReaction() {
    }

    /** the weekly wage (pounds) of a monthly figure */
    static BigDecimal weekly(BigDecimal monthly) {
        return monthly == null ? BigDecimal.ZERO
                : monthly.multiply(BigDecimal.valueOf(12)).divide(BigDecimal.valueOf(52), 2, RoundingMode.HALF_UP);
    }

    /** whether {@code club} could pay {@code monthly} to a man (its means and its committee's band) */
    static boolean affordable(SaveGame game, Club club, BigDecimal monthly) {
        // ECO-11: a salary in pounds, weighed in the club's own money
        return Committee.previewWage(game, club,
                com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, weekly(monthly)), true).approved();
    }

    /**
     * What {@code club}'s committee makes of its man {@code man} being offered {@code monthly} elsewhere: {@link #MATCH}
     * (it has the confidence in him, he is known, and the club can pay), {@link #WISH_WELL} (little confidence, or the
     * club cannot pay and does not rate him highly), else {@link #GRUMBLE}. Null when the club has no committee.
     */
    public static String stateOf(SaveGame game, Club club, Person man, BigDecimal monthly) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || man == null || game == null) {
            return null;
        }
        int confidence = c.getConfidence();
        boolean pays = affordable(game, club, monthly);
        if (confidence >= MATCH_CONFIDENCE && man.getReputation() >= MATCH_FAME && pays) {
            return MATCH;
        }
        if (confidence < WISH_BELOW || (!pays && confidence < MATCH_CONFIDENCE)) {
            return WISH_WELL;
        }
        return GRUMBLE;
    }

    /** an AI club's committee counters for the secretary another club approaches (same rule), so he stays */
    static boolean aiCounters(SaveGame game, Club home, Person man, BigDecimal monthly) {
        return MATCH.equals(stateOf(game, home, man, monthly));
    }

    /**
     * The approach letter has gone to the player: the paper may hear of it, and then his committee reacts at once.
     *
     * @param offering the club that wrote
     */
    static void made(SaveGame game, RandomSource root, Club offering, JobOffer offer) {
        Person owner = game != null ? game.getOwner() : null;
        Club own = game != null ? game.getCurrentClub() : null;
        if (offer == null || owner == null || own == null || own == offering || offer.getId() == null) {
            return;
        }
        double chance = LEAK_BASE + LEAK_PER_FAME * owner.getReputation();
        if (root.fork("approach-leak:" + offer.getId()).nextDouble() < chance) {
            offer.setReported(true);
            react(game, own, owner, offering, offer, false);
        }
    }

    /**
     * He shows the letter to his committee: a little trust, and the reaction comes (a counter-offer when it matches,
     * or when it grumbles but has the confidence and the means); one reaction per offer.
     *
     * @return false when the offer is not a live approach, or already shown
     */
    static boolean show(SaveGame game, Club offering, JobOffer offer) {
        Person owner = game != null ? game.getOwner() : null;
        Club own = game != null ? game.getCurrentClub() : null;
        if (offer == null || !offer.isApproach() || offer.isShown() || owner == null || own == null || own == offering) {
            return false;
        }
        offer.setShown(true);
        ClubCommittee c = own.getCommittee();
        if (c != null) {
            c.setConfidence(Math.min(100, c.getConfidence() + SHOW_TRUST));
        }
        if (offer.getReaction() == null) {
            react(game, own, owner, offering, offer, true);
        }
        return true;
    }

    static void react(SaveGame game, Club own, Person owner, Club offering, JobOffer offer, boolean shown) {
        String state = stateOf(game, own, owner, offer.getSalary());
        if (state == null) {
            return;
        }
        offer.setReaction(state);
        ClubCommittee c = own.getCommittee();
        String body;
        switch (state) {
        case MATCH:
            body = LanguageModLoader.format("career06_letter_match", offering.getName(), Money.format(offer.getSalary()));
            break;
        case WISH_WELL:
            body = LanguageModLoader.format("career06_letter_wish_well", offering.getName());
            break;
        default:
            if (shown) {
                if (c.getConfidence() >= COUNTER_CONFIDENCE && affordable(game, own, offer.getSalary())) {
                    body = LanguageModLoader.format("career06_letter_counter", offering.getName(),
                            Money.format(offer.getSalary()));
                } else {
                    body = LanguageModLoader.format("career06_letter_grumble_shown", offering.getName());
                }
            } else {
                c.setConfidence(Math.max(0, c.getConfidence() - GRUMBLE_COST));
                body = LanguageModLoader.format("career06_letter_grumble", offering.getName());
            }
            break;
        }
        letter(game, LanguageModLoader.format("career06_title", offering.getName()),
                body + "\n" + reactionWhy(game, offer));
    }

    /** his standing with the committee in words and, where the dial shows them, stars (D46) */
    public static String standingWords(int confidence) {
        String word = LanguageModLoader.getValue(Committee.confidenceKey(confidence));
        return PerceptionStars.withText(word, PerceptionStars.onScale(confidence, CUTS));
    }

    /** the "why" line of the committee's reaction (what it weighed), or "" when it has not reacted */
    public static String reactionWhy(SaveGame game, JobOffer offer) {
        Club own = game != null ? game.getCurrentClub() : null;
        ClubCommittee c = own != null ? own.getCommittee() : null;
        if (offer == null || offer.getReaction() == null || c == null) {
            return "";
        }
        String key = MATCH.equals(offer.getReaction()) ? "career06_why_match"
                : GRUMBLE.equals(offer.getReaction()) ? "career06_why_grumble" : "career06_why_wish_well";
        return LanguageModLoader.format(key, standingWords(c.getConfidence()), own.getName());
    }

    /** the short headline of the committee's reaction ("The committee will match it.") */
    public static String reactionHeadline(JobOffer offer) {
        String r = offer != null ? offer.getReaction() : null;
        return LanguageModLoader.getValue(MATCH.equals(r) ? "career06_reaction_match"
                : GRUMBLE.equals(r) ? "career06_reaction_grumble" : "career06_reaction_wish_well");
    }

    private static void letter(SaveGame game, String title, String text) {
        Message message = new Message();
        message.setId(game.getIdAllocator().nextId());
        message.setMessageTime(game.getGameDate());
        message.setCategory(MessageCategory.JOB);
        message.setPriority(MessagePriority.NORMAL);
        message.setMessageType(MSG_TYPE);
        message.setTitle(title);
        message.setPlainTextMessage(text);
        message.setIsRead(false);
        message.setIsDeleted(false);
        if (game.getAllMessages() == null) {
            game.setAllMessages(new ArrayList<>());
        }
        game.getAllMessages().add(message);
    }
}
