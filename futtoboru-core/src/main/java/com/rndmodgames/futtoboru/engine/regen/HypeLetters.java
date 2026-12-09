package com.rndmodgames.futtoboru.engine.regen;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-9 (D75): the club's own staff say it to the secretary in a short letter when they raise "the next X" about one of
 * the club's own young men (the voice named, a word and its stars; the staff's talk stays inside the club). The AI
 * clubs hear their staff through {@code Hype.reading}; they have no letters.
 */
public final class HypeLetters {

    public static final String MSG_TYPE = "HYPE_STAFF";

    private HypeLetters() {
    }

    /** Mondays, after the hype step: one letter per own-staff claim raised today for the player's club. */
    public static List<Message> weekly(SaveGame game, LocalDateTime today, MessageManager messages) {
        List<Message> out = new ArrayList<>();
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY || game.getCurrentClub() == null
                || !Hype.enabled(game)) {
            return out;
        }
        for (HypeClaim c : HypeLines.staffRaisedOn(game, game.getCurrentClub(), today.toLocalDate())) {
            String[] words = HypeLines.staffLetter(game, c, LanguageModLoader::getValue, GameOptions.showStars());
            if (words == null) {
                continue;
            }
            Message m = new Message();
            m.setCategory(MessageCategory.MATCH);
            m.setMessageType(MSG_TYPE);
            m.setPriority(MessagePriority.LOW);
            m.setTitle(words[0]);
            m.setPlainTextMessage(words[1]);
            m.setMessageTime(today);
            m.setIsRead(false);
            m.setIsDeleted(false);
            out.add(m);
            if (messages != null) {
                messages.deliverMessage(m);
            }
        }
        return out;
    }
}
