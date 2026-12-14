package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.contracts.AiWageTrim;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PAR-RESCUE (FUT-07 card 33, D31: the player gets the AI's tools). A club in debt over its means has two tools: a
 * members' appeal ({@link #appeal}: a share of the debt paid in at once, at a cost in the members' trust) and a request
 * to its men to take less ({@link AiWageTrim#carryOut}: each may refuse, those who take it lose spirits, those who
 * refuse lose more). An AI club picks both on the first Monday of a month ({@link AiDebtRelief}, {@link AiWageTrim});
 * the player's club gets a letter (at most one a month, under WK-02's ask cap) and chooses appeal, ask the men, or
 * do nothing; {@link #choose} is the one path under every one of them, so the same club gets the same money, trust
 * and morale whoever pulls the lever. Draw-free; the numbers are placeholders (D30).
 */
public final class DebtRescue {

    public static final String MSG_LETTER = "DEBT_RESCUE";

    /** placeholder (D30): the share of its debt the members' appeal brings in */
    public static final double APPEAL_SHARE = AiDebtRelief.APPEAL_SHARE;
    /** placeholder (D30): what an appeal costs in the trust of each socios bloc (0..1 scale) */
    public static final double TRUST_COST = -0.05;
    /** placeholder (D30): days the letter waits for an answer; unanswered it is "do nothing" */
    public static final int REPLY_DAYS = 10;
    /** the letter comes at most once in this many days */
    public static final int GAP_DAYS = 30;

    /** bundle key prefixes (the rest of the key is the choice's name; the key test cannot read it) */
    public static final String BUTTON_PREFIX = "par_rescue_button_";
    public static final String DONE_PREFIX = "par_rescue_done_";

    /** @return a bundle key made of a prefix and a choice (none: {@link Choice#NONE}) */
    public static String key(String prefix, Choice choice) {
        return prefix + (choice != null ? choice : Choice.NONE).name().toLowerCase(java.util.Locale.ROOT);
    }

    static final String OPEN = "rescue/open";
    static final String REPLY_BY = "rescue/replyBy";
    static final String LAST = "rescue/last";
    static final String ANSWER = "rescue/answer";

    /** what the secretary may choose */
    public enum Choice {
        APPEAL, TRIM, NONE;

        public static Choice of(String name) {
            for (Choice c : values()) {
                if (c.name().equals(name)) {
                    return c;
                }
            }
            return null;
        }
    }

    /** the two tools as they stand today: the appeal's sum (zero without members) and the men's cut (null: none) */
    public record Offer(BigDecimal appeal, AiWageTrim.Cut cut) {
        public boolean canAppeal() {
            return appeal.signum() > 0;
        }
    }

    /** what a choice did: money in, trust shift, men who took less and men who refused, the weekly saving */
    public record Outcome(BigDecimal money, double trust, int took, int refused, BigDecimal saving) {
    }

    private DebtRescue() {
    }

    // -------------------------------------------------------------------------------------------------- the tools

    /** @return true when the club has socios to appeal to */
    public static boolean hasMembers(Club club) {
        return club != null && club.getMembership() != null && club.getMembership().getSocios() > 0;
    }

    /** @return the sum a members' appeal would bring in (zero without members or debt), in the club's books */
    public static BigDecimal appealSum(Club club) {
        if (!hasMembers(club)) {
            return BigDecimal.ZERO;
        }
        return BudgetManager.debt(club).multiply(BigDecimal.valueOf(APPEAL_SHARE)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * The members' appeal: the sum is booked and every socios bloc trusts the committee less. The one path of the AI
     * and the player.
     *
     * @return the sum paid in, or null when nothing was paid
     */
    public static BigDecimal appeal(SaveGame game, Club club, LocalDateTime now) {
        BigDecimal paid = appealSum(club);
        if (paid.signum() <= 0) {
            return null;
        }
        Guarantors.book(club, paid, now);
        ClubBoardElection.shiftTrust(game, club, TRUST_COST);
        return paid;
    }

    /** @return both tools as they stand for a club over its means, or null when it is not (the AI's test too) */
    public static Offer offer(SaveGame game, Club club, int season, LocalDate day) {
        if (!AiWageTrim.overMeans(game, club, season, day)) {
            return null;
        }
        return new Offer(appealSum(club), AiWageTrim.plan(game, club, season, day));
    }

    /** The one path of a choice: {@code NONE} does nothing. */
    public static Outcome choose(SaveGame game, Club club, Choice choice, int season, LocalDate day) {
        BigDecimal money = BigDecimal.ZERO;
        double trust = 0;
        int took = 0;
        int refused = 0;
        BigDecimal saving = BigDecimal.ZERO;
        if (choice == Choice.APPEAL) {
            BigDecimal paid = appeal(game, club, day.atStartOfDay());
            if (paid != null) {
                money = paid;
                trust = TRUST_COST;
            }
        } else if (choice == Choice.TRIM) {
            AiWageTrim.Cut cut = AiWageTrim.carryOut(game, club, season, day);
            if (cut != null) {
                took = cut.cutCount();
                refused = cut.refuseCount();
                saving = cut.saving();
            }
        }
        return new Outcome(money, trust, took, refused, saving);
    }

    // -------------------------------------------------------------------------------------------------- the letter

    /** Each day: an unanswered letter past its day lapses to "do nothing"; an over-means club gets a letter. */
    public static void daily(SaveGame game, LocalDate today, MessageManager messages) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (mine == null || today == null) {
            return;
        }
        if (open(game) && LocalDate.parse(game.getBlocs().get(REPLY_BY)).isBefore(today)) {
            close(game, Choice.NONE);
        }
        if (open(game) || !TeamSheets.isManaged(mine, game)) {
            return;
        }
        String last = game.getBlocs().get(LAST);
        if (last != null && !LocalDate.parse(last).plusDays(GAP_DAYS).isBefore(today)) {
            return;
        }
        int season = ContractCalendar.seasonOf(today);
        Offer offer = offer(game, mine, season, today);
        if (offer != null && offer.cut() != null) {
            write(game, mine, offer, today, messages);
        }
    }

    static Message write(SaveGame game, Club club, Offer offer, LocalDate today, MessageManager messages) {
        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MSG_LETTER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("par_rescue_title", club.getName()));
        LocalDate by = today.plusDays(REPLY_DAYS);
        LetterTokens.set(m, LanguageModLoader.format("par_rescue_body", LetterTokens.club(club),
                RoleTitles.shown(game, club), BookMoney.text(club, BudgetManager.debt(club)), men(offer.cut()),
                GameFormat.mediumDate(by)));
        m.setMessageTime(today.atTime(9, 0));
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setActionData(club.getId());
        ReplyMarks.mark(m, by);
        if (messages != null) {
            messages.deliverMessage(m);
        }
        game.getBlocs().put(OPEN, String.valueOf(m.getId()));
        game.getBlocs().put(REPLY_BY, by.toString());
        game.getBlocs().put(LAST, today.toString());
        return m;
    }

    /** the men the committee would ask, named (the first three, then a count) */
    static String men(AiWageTrim.Cut cut) {
        StringBuilder sb = new StringBuilder();
        List<AiWageTrim.Man> men = cut.men();
        for (int i = 0; i < Math.min(3, men.size()); i++) {
            Player p = men.get(i).player();
            String name = p != null && p.getPerson() != null ? p.getPerson().getName() + " " + p.getPerson().getLastname()
                    : "?";
            sb.append(i > 0 ? ", " : "").append(p != null ? LetterTokens.player(p, name) : name);
        }
        if (men.size() > 3) {
            sb.append(LanguageModLoader.format("par_rescue_and_more", men.size() - 3));
        }
        return sb.toString();
    }

    private static boolean open(SaveGame game) {
        return game.getBlocs().containsKey(OPEN) && game.getBlocs().containsKey(REPLY_BY);
    }

    private static void close(SaveGame game, Choice answer) {
        game.getBlocs().remove(OPEN);
        game.getBlocs().remove(REPLY_BY);
        game.getBlocs().put(ANSWER, answer.name());
    }

    /** The secretary's answer on the open letter; false when it is not open (answered or lapsed). */
    public static boolean answer(SaveGame game, Message letter, Choice choice, LocalDate day) {
        Club club = ofLetter(game, letter);
        if (club == null || answered(game, letter) || choice == null) {
            return false;
        }
        choose(game, club, choice, ContractCalendar.seasonOf(day), day);
        close(game, choice);
        return true;
    }

    /** @return the club the letter came to, or null when it is not a rescue letter */
    public static Club ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_LETTER.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return true once the letter is answered or lapsed */
    public static boolean answered(SaveGame game, Message letter) {
        return letter.getId() == null || !String.valueOf(letter.getId()).equals(game.getBlocs().get(OPEN));
    }

    /** @return the choice last made (null: none yet), for the settled line */
    public static Choice lastAnswer(SaveGame game) {
        return Choice.of(game.getBlocs().get(ANSWER));
    }

    // -------------------------------------------------------------------------------------------------- the words

    /** the button's note: what it brings and what it costs, with its why */
    public static String note(Club club, Offer offer, Choice choice) {
        return switch (choice) {
            case APPEAL -> offer.canAppeal()
                    ? LanguageModLoader.format("par_rescue_note_appeal", BookMoney.text(club, offer.appeal()))
                    : LanguageModLoader.getValue("par_rescue_note_appeal_none");
            case TRIM -> offer.cut() == null ? LanguageModLoader.getValue("par_rescue_note_trim_none")
                    : LanguageModLoader.format("par_rescue_note_trim", offer.cut().cutCount() + offer.cut().refuseCount(),
                            BookMoney.text(club, offer.cut().saving()), offer.cut().refuseCount());
            case NONE -> LanguageModLoader.getValue("par_rescue_note_none");
        };
    }
}
