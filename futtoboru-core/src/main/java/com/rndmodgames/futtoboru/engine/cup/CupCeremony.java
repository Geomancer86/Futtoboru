package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CUP65-08: the cup's ceremony for the player's club: the line of a semi-final or final in its draw letter, the
 * score and runner-up in the cup's close, and the winners' letter. All words are keys (fragment FIX-CUP65-C); no
 * cup, round or year is named here (D80).
 */
public final class CupCeremony {

    /** The winners' letter to the player's club. */
    public static final String MSG_WON = "CUP_WON";

    private CupCeremony() {
    }

    /** @return true when {@code roundName} (from {@link CupRounds#name}) is the final */
    public static boolean isFinal(String roundName) {
        return roundName != null && roundName.equals(LanguageModLoader.getValue("msg_round_final"));
    }

    /** @return true when {@code roundName} is the semi-final */
    public static boolean isSemiFinal(String roundName) {
        return roundName != null && roundName.equals(LanguageModLoader.getValue("msg_round_semi_final"));
    }

    /**
     * The paragraph a semi-final or final adds to the draw letter: what it is, when and where, and one press line.
     *
     * @return the text, or null for any other round
     */
    public static String stageText(String roundName, String cupName, Club mine, Club opponent, LocalDateTime date,
            Club homeClub) {
        return stageText(roundName, cupName, mine, opponent, date, homeClub, null);
    }

    /** R88-01: {@code neutralGround} (a neutral tie's ground name) replaces the home club's ground, in the final too */
    public static String stageText(String roundName, String cupName, Club mine, Club opponent, LocalDateTime date,
            Club homeClub, String neutralGround) {
        boolean fin = isFinal(roundName);
        if (!fin && !isSemiFinal(roundName)) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        text.append(LanguageModLoader.format(fin ? "msg_cup_stage_final" : "msg_cup_stage_semi", cupName,
                LetterTokens.club(mine), LetterTokens.club(opponent)));
        if (date != null) {
            text.append(' ').append(LanguageModLoader.format("msg_cup_stage_date", GameFormat.mediumDate(date.toLocalDate())));
        }
        String ground = neutralGround != null ? neutralGround
                : !fin && homeClub != null && homeClub.getStadium() != null ? homeClub.getStadium().getName() : null;
        if (ground != null && !ground.isEmpty()) {
            text.append(' ').append(LanguageModLoader.format("msg_cup_stage_ground", ground));
        }
        text.append("\n\n").append(LanguageModLoader.format(fin ? "msg_cup_press_final" : "msg_cup_press_semi",
                LetterTokens.club(mine)));
        return text.toString();
    }

    /** @return "A 2-1 B" from the winner's side: the final's score in its words (null without a score) */
    public static String scoreLine(Match finalMatch, Club winner, Club runnerUp) {
        if (finalMatch == null || winner == null || runnerUp == null || finalMatch.getHomeGoals() == null
                || finalMatch.getAwayGoals() == null) {
            return null;
        }
        boolean winnerHome = winner.getId() != null && winner.getId().equals(finalMatch.getHomeClubId());
        int w = winnerHome ? finalMatch.getHomeGoals() : finalMatch.getAwayGoals();
        int l = winnerHome ? finalMatch.getAwayGoals() : finalMatch.getHomeGoals();
        return LanguageModLoader.format("msg_cup_score_line", LetterTokens.club(winner), w, l, LetterTokens.club(runnerUp));
    }

    /** The winners' letter: the trophy, the score, the honour entered, one press line. */
    public static Message wonLetter(String cupName, Club winner, Club runnerUp, String score) {
        Message m = new Message();
        m.setCategory(MessageCategory.CUP);
        m.setMessageType(MSG_WON);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("msg_cup_won_title", cupName));
        StringBuilder text = new StringBuilder();
        text.append(LanguageModLoader.format("msg_cup_won_text", cupName, LetterTokens.club(winner)));
        if (score != null) {
            text.append("\n\n").append(score);
        } else if (runnerUp != null) {
            text.append("\n\n").append(LanguageModLoader.format("msg_cup_won_runner_up", LetterTokens.club(runnerUp)));
        }
        text.append("\n\n").append(LanguageModLoader.format("msg_cup_won_honour", cupName));
        text.append("\n\n").append(LanguageModLoader.format("msg_cup_press_won", LetterTokens.club(winner)));
        LetterTokens.set(m, text.toString());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
