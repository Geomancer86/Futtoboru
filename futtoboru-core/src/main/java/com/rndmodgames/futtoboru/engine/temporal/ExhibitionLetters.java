package com.rndmodgames.futtoboru.engine.temporal;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Kind;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * E-05 S11 (MATCH_ERA_ATMOSPHERE.md 3.7): the letters of a lamp-lit exhibition night, English first in the four
 * bundles: the offer an AI club writes, the acceptance, the refusal, the secretary's report on the lamps, and the
 * night's report with the gate and the hire. Only the manager's own club gets a letter; an AI club's night is booked
 * and played the same but not written about.
 */
public final class ExhibitionLetters {

    public static final String OFFERED_AI = "EXHIBITION_OFFERED_AI";
    public static final String ACCEPTED = "EXHIBITION_ACCEPTED";
    public static final String DECLINED_COST = "EXHIBITION_DECLINED_COST";
    public static final String FAILED_FLICKER = "EXHIBITION_FAILED_FLICKER";
    public static final String FAILED_PARTIAL = "EXHIBITION_FAILED_PARTIAL";
    public static final String FAILED_TOTAL = "EXHIBITION_FAILED_TOTAL";
    public static final String REPORT = "EXHIBITION_REPORT";

    /** Pence in a shilling. */
    private static final int PENCE_A_SHILLING = 12;

    private ExhibitionLetters() {
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static String fill(String pattern, Object... args) {
        return FriendlyArranger.fill(pattern, args);
    }

    /** The name of the lamps of {@code match} ("Wells lights"), or the kind id when the data lacks it. */
    static String kindName(GameData data, Match match) {
        ExhibitionPlan plan = match.getExhibition();
        if (plan == null) {
            return "";
        }
        Kind kind = data != null ? data.exhibitions().kind(plan.getKindId()) : null;
        return kind != null ? kind.name() : plan.getKindId();
    }

    /** The line an AI club's invitation carries when its friendly is a night under the lamps ("" when it is not). */
    public static String offerLine(GameData data, Match match, Club from) {
        if (match == null || match.getExhibition() == null) {
            return "";
        }
        return "\n" + fill(text("exhibition_offered_ai"), from.getName(), kindName(data, match),
                FriendlyArranger.formatDate(match.getMatchDateTime()));
    }

    private static Message letter(String type, String title, String body, Match match) {
        Message message = new Message();
        message.setCategory(MessageCategory.MATCH);
        message.setMessageType(type);
        message.setPriority(MessagePriority.NORMAL);
        message.setActionData(match.getId());
        message.setTitle(title);
        message.setPlainTextMessage(body);
        message.setIsRead(false);
        message.setIsDeleted(false);
        return message;
    }

    private static boolean mine(SaveGame game, Match match) {
        Club manager = game != null ? game.getCurrentClub() : null;
        return manager != null && manager.getId() != null && (manager.getId().equals(match.getHomeClubId())
                || manager.getId().equals(match.getAwayClubId()));
    }

    /** The night was accepted: the host's deposit is booked, and the manager is told when it is his match. */
    public static void accepted(SaveGame game, GameData data, MessageManager messages, Match match, Club opponent) {
        if (messages == null || match.getExhibition() == null || !mine(game, match)) {
            return;
        }
        ExhibitionPlan plan = match.getExhibition();
        String date = FriendlyArranger.formatDate(match.getMatchDateTime());
        messages.deliverMessage(letter(ACCEPTED,
                fill(text("exhibition_accepted_title"), opponent.getName(), date),
                fill(text("exhibition_accepted_body"), opponent.getName(), kindName(data, match), date,
                        Money.format(pounds(plan.getDepositPaidShillings()))),
                match));
    }

    /** The visitors would not come for a night under the lamps; nothing was booked. */
    public static void declined(SaveGame game, GameData data, MessageManager messages, Match match, Club opponent) {
        if (messages == null || match.getExhibition() == null || !mine(game, match)) {
            return;
        }
        String date = FriendlyArranger.formatDate(match.getMatchDateTime());
        messages.deliverMessage(letter(DECLINED_COST,
                fill(text("exhibition_declined_cost_title"), opponent.getName(), date),
                fill(text("exhibition_declined_cost_body"), opponent.getName(), date,
                        Money.format(pounds(match.getExhibition().getHireShillings()))),
                match));
    }

    static BigDecimal pounds(int shillings) {
        return BigDecimal.valueOf(shillings).divide(BigDecimal.valueOf(20), 2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * After the night is recorded: the host pays the rest of the hire (the deposit was booked at acceptance), and the
     * manager of either club gets the secretary's word on the lamps (when they failed) and the night's report.
     */
    public static void afterMatch(SaveGame game, GameData data, MessageManager messages, Match match, Club home,
            Club away) {
        ExhibitionPlan plan = match.getExhibition();
        if (plan == null) {
            return;
        }
        int rest = Math.max(0, plan.getHireShillings() - plan.getDepositPaidShillings());
        if (rest > 0) {
            Shortlists.book(home, rest * PENCE_A_SHILLING, match.getMatchDateTime());
            plan.setDepositPaidShillings(plan.getHireShillings());
        }
        if (messages == null || !mine(game, match)) {
            return;
        }
        String score = home.getName() + " " + match.getHomeGoals() + "-" + match.getAwayGoals() + " " + away.getName();
        int spectators = match.getAttendance() != null ? match.getAttendance() : 0;
        String date = FriendlyArranger.formatDate(match.getMatchDateTime());
        String kind = kindName(data, match);
        switch (plan.getFailure()) {
            case FLICKER:
                messages.deliverMessage(letter(FAILED_FLICKER, fill(text("exhibition_failed_flicker_title"), kind),
                        fill(text("exhibition_failed_flicker_body"), plan.getFailureMinute(), score, spectators),
                        match));
                break;
            case PARTIAL:
                messages.deliverMessage(letter(FAILED_PARTIAL, fill(text("exhibition_failed_partial_title"), kind),
                        fill(text("exhibition_failed_partial_body"), plan.getFailureMinute(), score, spectators),
                        match));
                break;
            case TOTAL:
                messages.deliverMessage(letter(FAILED_TOTAL, fill(text("exhibition_failed_total_title"), kind),
                        fill(text("exhibition_failed_total_body"), plan.abandonAtMinute(), score, spectators), match));
                break;
            default:
                break;
        }
        BigDecimal gate = BigDecimal.ZERO;
        if (home.getMatchIncomes() != null) {
            for (MatchIncome income : home.getMatchIncomes()) {
                if (income != null && match.getId() != null && match.getId().equals(income.getMatchId())
                        && income.getTicketRevenue() != null) {
                    gate = gate.add(income.getTicketRevenue());
                }
            }
        }
        messages.deliverMessage(letter(REPORT, fill(text("exhibition_report_title"), home.getName(), away.getName()),
                fill(text("exhibition_report_body"), score, spectators, com.rndmodgames.futtoboru.engine.finances.BookMoney.text(home, gate),
                        Money.format(pounds(plan.getHireShillings())), kind, date),
                match));
    }

    /** True when {@code match} is the first exhibition of its season that was played (the press line's test). */
    public static boolean firstOfSeason(SaveGame game, Match match) {
        if (match == null || match.getExhibition() == null || match.getMatchDateTime() == null) {
            return false;
        }
        int season = ExhibitionArranger.seasonOf(match.getMatchDateTime().toLocalDate());
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m != null && m != match && m.getExhibition() != null && m.getMatchDateTime() != null
                        && !java.util.Objects.equals(m.getId(), match.getId())) {
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    if (ExhibitionArranger.seasonOf(d) == season && m.getMatchDateTime().isBefore(match.getMatchDateTime())) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
