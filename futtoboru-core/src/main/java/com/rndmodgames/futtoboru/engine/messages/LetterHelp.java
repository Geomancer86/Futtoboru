package com.rndmodgames.futtoboru.engine.messages;

import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * GP-16: the one-time help line of a letter kind. The first time the secretary opens a letter of a kind (its message
 * type) in a career, the letter carries a short line in period voice: what it is, and "If you do nothing: ..." (what
 * the game does with it left alone). After that the kind shows no help. The lines are one data file
 * ({@code help/letter_help.json}, spec {@code letter_help}: {@code letter} = the message type, {@code text} = a bundle
 * key; a row may instead give {@code kindPrefix} and an optional {@code kindSuffix}, for a family of kinds built at
 * runtime); the kinds already shown are saved with the career ({@link SaveGame#getSeenLetterKinds()}).
 */
public final class LetterHelp {

    private LetterHelp() {
    }

    /** @return the bundle key of the help line of a letter kind, or null when the kind has none */
    public static String textKey(GameData data, String messageType) {
        if (data == null || messageType == null) {
            return null;
        }
        List<DataRecord> rows = data.records("letter_help", null);
        for (DataRecord r : rows) {
            if (messageType.equals(r.str("letter"))) {
                return r.str("text"); // an exact kind wins over a prefix row
            }
        }
        for (DataRecord r : rows) {
            String prefix = r.str("kindPrefix");
            if (prefix != null && messageType.startsWith(prefix)
                    && (r.str("kindSuffix") == null || messageType.endsWith(r.str("kindSuffix")))) {
                return r.str("text"); // QOL-B3a: a runtime-built family (PRESEASON_*, COUNCIL_INVITE)
            }
        }
        return null;
    }

    /**
     * The secretary opens a letter: the bundle key of its help line when this is the first letter of its kind he has
     * opened in this career (the kind is then marked seen), else null.
     */
    public static String take(GameData data, SaveGame game, Message letter) {
        if (game == null || letter == null || letter.getMessageType() == null) {
            return null;
        }
        List<String> seen = game.getSeenLetterKinds();
        if (seen.contains(letter.getMessageType())) {
            return null;
        }
        String key = textKey(data, letter.getMessageType());
        if (key != null) {
            seen.add(letter.getMessageType());
        }
        return key;
    }
}
