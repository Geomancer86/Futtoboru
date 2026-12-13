package com.rndmodgames.futtoboru.engine.club;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ClubNames;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CLUB-RENAME-LIVE: a club whose dated rename ({@code nameHistory}, read by {@link ClubNames}) falls during play takes
 * the name in force. On the first of each month every club (the player's and the AI's) is resolved for the year of the
 * day; a changed name is applied, the old one kept on the club for past years, and a news item goes out (a letter when
 * it is the player's own club; the news only for clubs of his country). Data only: no club is named in code.
 */
public final class ClubRenames {

    public static final String MSG_TYPE = "CLUB_RENAMED";

    private ClubRenames() {
    }

    /** Applies the names in force on {@code today}; sends one message per renamed club through {@code out}. */
    public static List<Club> daily(SaveGame game, GameData data, LocalDateTime today, Consumer<Message> out) {
        List<Club> renamed = new ArrayList<>();
        if (game == null || data == null || today == null || today.getDayOfMonth() != 1) {
            return renamed;
        }
        int year = today.getYear();
        Club mine = game.getCurrentClub();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || club.getDataId() == null || club.getName() == null) {
                continue;
            }
            DataRecord record = data.get(GameData.CLUB, club.getDataId());
            if (record == null) {
                continue;
            }
            String inForce = ClubNames.nameIn(data, record, year);
            if (inForce == null || inForce.equals(club.getName())) {
                continue;
            }
            String old = club.getName();
            club.rememberFormerName(year - 1, old);
            club.setName(inForce);
            renamed.add(club);
            boolean own = club == mine;
            boolean sameCountry = mine != null && mine.getCountry() != null && club.getCountry() == mine.getCountry();
            if (out != null && (own || sameCountry)) {
                out.accept(message(own, club, old, inForce));
            }
        }
        return renamed;
    }

    private static Message message(boolean own, Club club, String old, String now) {
        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MSG_TYPE);
        m.setPriority(own ? MessagePriority.URGENT : MessagePriority.NORMAL);
        if (own) {
            m.setTitle(LanguageModLoader.getValue("club_renamed_own_title"));
            LetterTokens.set(m, LanguageModLoader.format("club_renamed_own_body", old, LetterTokens.club(club, now)));
        } else {
            m.setTitle(LanguageModLoader.getValue("club_renamed_title"));
            LetterTokens.set(m, LanguageModLoader.format("club_renamed_body", old, LetterTokens.club(club, now)));
        }
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
